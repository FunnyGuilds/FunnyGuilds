package net.dzikoysk.funnyguilds.extension.skript

import ch.njol.skript.doc.Description
import ch.njol.skript.doc.Examples
import ch.njol.skript.doc.Name
import ch.njol.skript.doc.Since
import ch.njol.skript.lang.Condition
import ch.njol.skript.lang.Effect
import ch.njol.skript.lang.Expression
import ch.njol.skript.lang.Literal
import ch.njol.skript.lang.SkriptParser.ParseResult
import ch.njol.skript.lang.Variable
import ch.njol.skript.lang.util.SimpleExpression
import ch.njol.skript.util.LiteralUtils
import ch.njol.util.Kleenean
import net.dzikoysk.funnyguilds.FunnyGuilds
import net.dzikoysk.funnyguilds.guild.Guild
import org.bukkit.Bukkit
import org.bukkit.event.Event
import org.skriptlang.skript.registration.DefaultSyntaxInfos
import org.skriptlang.skript.registration.SyntaxInfo
import org.skriptlang.skript.registration.SyntaxRegistry

/** Expressions belong to one parsed statement. Their values must be resolved afresh on each invocation. */
internal class Arguments(val event: Event, private val inputs: Array<out Expression<*>?>) {
    operator fun get(index: Int): Any? = inputs.getOrNull(index)?.getSingle(event)
    inline fun <reified T> value(index: Int = 0): T? = get(index) as? T
}

// Plain variable existence and deletion belong to Skript, regardless of the runtime value.
internal fun acceptsBareGuild(input: Expression<*>): Boolean {
    val source = input.source
    return source !is Variable<*> && (source.returnType == Guild::class.java || source is Literal<*>)
}

// Skript can defer parsing %object% literals. Preserve null slots for omitted optional inputs.
private fun Array<out Expression<*>?>.resolveLiterals(): Array<Expression<*>?>? =
    Array<Expression<*>?>(size) { index ->
        val input = this[index] ?: return@Array null
        val resolved = LiteralUtils.defendExpression<Any>(input)
        if (LiteralUtils.hasUnparsedLiteral(resolved)) return null
        resolved
    }

internal class Syntax(val plugin: FunnyGuilds, val registry: SyntaxRegistry) {
    inline fun <reified T : Any> value(
        vararg patterns: String,
        events: List<Class<out Event>> = emptyList(),
        crossinline read: Arguments.() -> T?
    ) = expression(patterns, events, true) { read()?.let { arrayOf(it) } ?: emptyArray<T>() }

    inline fun <reified T : Any> values(
        vararg patterns: String,
        events: List<Class<out Event>> = emptyList(),
        crossinline read: Arguments.() -> Collection<T>
    ) = expression(patterns, events, false) { read().toTypedArray() }

    inline fun <reified T : Any> expression(
        patterns: Array<out String>,
        events: List<Class<out Event>>,
        single: Boolean,
        noinline read: Arguments.() -> Array<T>
    ) {
        @Suppress("UNCHECKED_CAST")
        val type = GuildExpression::class.java as Class<GuildExpression<T>>
        val result = T::class.javaObjectType
        val info = DefaultSyntaxInfos.Expression.builder(type, result)
            .supplier { GuildExpression(result, single, events, patterns, read) }
            .addPatterns(*patterns)
            .build()
        registry.register(SyntaxRegistry.EXPRESSION, info)
    }

    fun condition(
        positive: String,
        negative: String,
        accepts: (Expression<*>) -> Boolean = { true },
        test: Arguments.() -> Boolean
    ) {
        val patterns = arrayOf(positive, negative)
        registry.register(SyntaxRegistry.CONDITION, SyntaxInfo.simple(GuildCondition::class.java,
            { GuildCondition(patterns, accepts, test) }, *patterns))
    }

    fun effect(
        vararg patterns: String,
        accepts: (Expression<*>) -> Boolean = { true },
        run: Arguments.() -> Unit
    ) {
        registry.register(SyntaxRegistry.EFFECT, SyntaxInfo.simple(GuildEffect::class.java,
            { GuildEffect(patterns, accepts, run) }, *patterns))
    }
}

@Name("FunnyGuilds values")
@Description("Read guilds, members, regions, rankings, requirements or values from a FunnyGuilds event.")
@Examples("set {_guild} to guild with tag \"FOX\"", "set {_players::*} to player's guild online members")
@Since("5.0.1")
internal class GuildExpression<T : Any>(
    private val type: Class<T>,
    private val single: Boolean,
    private val events: List<Class<out Event>>,
    private val patterns: Array<out String>,
    private val read: Arguments.() -> Array<T>
) : SimpleExpression<T>() {
    private lateinit var inputs: Array<out Expression<*>?>
    private var pattern = 0

    override fun init(exprs: Array<out Expression<*>?>, matchedPattern: Int, delayed: Kleenean, result: ParseResult): Boolean {
        if (events.isNotEmpty() && events.none { parser.isCurrentEvent(it) }) return false
        inputs = exprs.resolveLiterals() ?: return false
        pattern = matchedPattern
        return true
    }

    override fun get(event: Event): Array<T>? {
        if (events.isNotEmpty() && events.none { it.isInstance(event) }) return null
        return Arguments(event, inputs).read()
    }
    override fun isSingle() = single
    override fun getReturnType() = type
    override fun toString(event: Event?, debug: Boolean) = patterns[pattern]
}

@Name("FunnyGuilds checks")
@Description("Check guild state, membership, region protection and PvP rules.")
@Examples("if player has guild:", "if player's guild is banned:")
@Since("5.0.1")
internal class GuildCondition(
    private val patterns: Array<String>,
    private val accepts: (Expression<*>) -> Boolean,
    private val test: Arguments.() -> Boolean
) : Condition() {
    private lateinit var inputs: Array<out Expression<*>?>

    override fun init(exprs: Array<out Expression<*>?>, matchedPattern: Int, delayed: Kleenean, result: ParseResult): Boolean {
        inputs = exprs.resolveLiterals() ?: return false
        if (inputs.firstOrNull()?.let(accepts) == false) return false
        isNegated = matchedPattern == 1
        return true
    }

    override fun check(event: Event) = Arguments(event, inputs).test() xor isNegated
    override fun toString(event: Event?, debug: Boolean) = patterns[if (isNegated) 1 else 0]
}

@Name("FunnyGuilds changes")
@Description("Change a guild or player rank on the server thread. Cancellable changes respect FunnyGuilds events.")
@Examples("add 1 kill to player", "add 1 day to player's guild validity")
@Since("5.0.1")
internal class GuildEffect(
    private val patterns: Array<out String>,
    private val accepts: (Expression<*>) -> Boolean,
    private val run: Arguments.() -> Unit
) : Effect() {
    private lateinit var inputs: Array<out Expression<*>?>
    private var pattern = 0

    override fun init(exprs: Array<out Expression<*>?>, matchedPattern: Int, delayed: Kleenean, result: ParseResult): Boolean {
        inputs = exprs.resolveLiterals() ?: return false
        if (!accepts(inputs.firstOrNull() ?: return false)) return false
        pattern = matchedPattern
        return true
    }

    override fun execute(event: Event) {
        if (!Bukkit.isPrimaryThread()) {
            error("FunnyGuilds changes require the server thread. Wait one tick before this effect.")
            return
        }
        Arguments(event, inputs).run()
    }

    override fun toString(event: Event?, debug: Boolean) = patterns[pattern]
}
