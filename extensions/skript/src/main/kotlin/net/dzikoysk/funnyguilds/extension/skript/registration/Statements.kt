package net.dzikoysk.funnyguilds.extension.skript.registration

import ch.njol.skript.doc.Description
import ch.njol.skript.doc.Examples
import ch.njol.skript.doc.Name
import ch.njol.skript.doc.Since
import ch.njol.skript.lang.Condition
import ch.njol.skript.lang.Effect
import ch.njol.skript.lang.Expression
import ch.njol.skript.lang.SkriptParser.ParseResult
import ch.njol.skript.lang.util.SimpleExpression
import ch.njol.skript.util.LiteralUtils
import ch.njol.util.Kleenean
import org.bukkit.Bukkit
import org.bukkit.event.Event

/** Expressions belong to one parsed statement. Their values must be resolved afresh on each invocation. */
internal class Arguments(val event: Event, private val inputs: Array<out Expression<*>?>) {
    operator fun get(index: Int): Any? = inputs.getOrNull(index)?.getSingle(event)
    inline fun <reified T> value(index: Int = 0): T? = get(index) as? T
}

// Skript can defer parsing %object% literals. Preserve null slots for omitted optional inputs.
private fun Array<out Expression<*>?>.resolveLiterals(): Array<Expression<*>?>? =
    Array<Expression<*>?>(size) { index ->
        val input = this[index] ?: return@Array null
        val resolved = LiteralUtils.defendExpression<Any>(input)
        if (LiteralUtils.hasUnparsedLiteral(resolved)) return null
        resolved
    }

@Name("FunnyGuilds values")
@Description("Read guilds, members, regions, rankings, requirements or values from a FunnyGuilds event.")
@Examples("set {_guild} to guild with tag \"FOX\"", "set {_players::*} to player's guild online members")
@Since("5.0.1")
internal class RegisteredExpression<T : Any>(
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
internal class RegisteredCondition(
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
internal class RegisteredEffect(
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
