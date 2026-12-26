package net.dzikoysk.funnyguilds.extension.skript.registration

import ch.njol.skript.lang.Expression
import ch.njol.skript.lang.util.SimpleEvent
import org.bukkit.event.Event
import org.skriptlang.skript.addon.SkriptAddon
import org.skriptlang.skript.bukkit.lang.eventvalue.EventValue
import org.skriptlang.skript.bukkit.lang.eventvalue.EventValueRegistry
import org.skriptlang.skript.bukkit.registration.BukkitSyntaxInfos
import org.skriptlang.skript.registration.DefaultSyntaxInfos
import org.skriptlang.skript.registration.SyntaxInfo
import org.skriptlang.skript.registration.SyntaxRegistry
import org.skriptlang.skript.util.Priority

/** Share declarations across scripts, but supply a fresh adapter for each parsed statement. */
internal class Syntax(addon: SkriptAddon) {
    private val registry = addon.syntaxRegistry()
    private val defaults = addon.registry(EventValueRegistry::class.java)

    inline fun <reified T : Any> value(
        vararg patterns: String,
        events: List<Class<out Event>> = emptyList(),
        priority: Priority? = null,
        crossinline read: Arguments.() -> T?
    ) = expression(T::class.javaObjectType, patterns, events, single = true, priority = priority) {
        read()?.let { arrayOf(it) } ?: emptyArray<T>()
    }

    inline fun <reified T : Any> values(
        vararg patterns: String,
        events: List<Class<out Event>> = emptyList(),
        crossinline read: Arguments.() -> Collection<T>
    ) = expression(T::class.javaObjectType, patterns, events, single = false) { read().toTypedArray() }

    private fun <T : Any> expression(
        result: Class<T>,
        patterns: Array<out String>,
        events: List<Class<out Event>>,
        single: Boolean,
        priority: Priority? = null,
        read: Arguments.() -> Array<T>
    ) {
        @Suppress("UNCHECKED_CAST")
        val type = RegisteredExpression::class.java as Class<RegisteredExpression<T>>
        val builder = DefaultSyntaxInfos.Expression.builder(type, result)
            .supplier { RegisteredExpression(result, single, events, patterns, read) }
            .addPatterns(*patterns)
        if (priority != null) builder.priority(priority)
        registry.register(SyntaxRegistry.EXPRESSION, builder.build())
    }

    fun condition(
        positive: String,
        negative: String,
        accepts: (Expression<*>) -> Boolean = { true },
        test: Arguments.() -> Boolean
    ) {
        val patterns = arrayOf(positive, negative)
        val info = SyntaxInfo.simple(RegisteredCondition::class.java,
            { RegisteredCondition(patterns, accepts, test) }, *patterns)
        registry.register(SyntaxRegistry.CONDITION, info)
    }

    fun effect(
        vararg patterns: String,
        accepts: (Expression<*>) -> Boolean = { true },
        run: Arguments.() -> Unit
    ) {
        val info = SyntaxInfo.simple(RegisteredEffect::class.java,
            { RegisteredEffect(patterns, accepts, run) }, *patterns)
        registry.register(SyntaxRegistry.EFFECT, info)
    }

    /** Reuse Bukkit's event object, including its cancellation state. */
    fun on(type: Class<out Event>, vararg patterns: String) {
        val name = type.simpleName.removeSuffix("Event").replace(Regex("(?<=[a-z])(?=[A-Z])"), " ")
        val info = BukkitSyntaxInfos.Event.builder(SimpleEvent::class.java, name)
            .supplier { SimpleEvent(name) }
            .addEvent(type)
            .addPatterns(*patterns)
            .addSince("5.0.1")
            .addDescription("Fires when FunnyGuilds dispatches ${type.simpleName}.")
            .build()
        registry.register(BukkitSyntaxInfos.Event.KEY, info)
    }

    inline fun <reified E : Event, reified T : Any> defaultValue(crossinline read: E.() -> T?) {
        defaults.register(EventValue.simple(E::class.java, T::class.javaObjectType) { it.read() })
    }

    inline fun <reified E : Event, reified T : Any> field(
        pattern: String,
        crossinline read: E.() -> T?
    ) = value<T>(pattern, events = listOf(E::class.java)) { (event as E).read() }
}
