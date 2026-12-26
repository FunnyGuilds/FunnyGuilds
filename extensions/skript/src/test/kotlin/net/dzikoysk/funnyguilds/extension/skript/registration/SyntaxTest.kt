package net.dzikoysk.funnyguilds.extension.skript.registration

import ch.njol.skript.lang.Expression
import ch.njol.skript.lang.SkriptParser.ParseResult
import ch.njol.util.Kleenean
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.spyk
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.bukkit.Bukkit
import org.bukkit.event.Event
import org.junit.jupiter.api.Test
import org.skriptlang.skript.Skript
import org.skriptlang.skript.bukkit.lang.eventvalue.EventValueRegistry
import org.skriptlang.skript.registration.SyntaxRegistry

class SyntaxTest {
    private val skript = Skript.of(SyntaxTest::class.java, "Skript")
    private val syntax: Syntax

    init {
        skript.storeRegistry(EventValueRegistry::class.java, EventValueRegistry.empty(skript))
        syntax = Syntax(skript.registerAddon(SyntaxTest::class.java, "Example"))
    }

    @Test
    fun `an omitted optional input preserves the index of the next expression`() {
        val pattern = "label [%-string%] for %string%"
        syntax.value<String>(pattern) { "${value<String>(0) ?: "default"}: ${value<String>(1)}" }

        val event = mockk<Event>()
        val input = mockk<Expression<String>> { every { getSingle(event) } returns "first" andThen "second" }
        val inputs = arrayOf(null, input)
        val expression = skript.syntaxRegistry().syntaxes(SyntaxRegistry.EXPRESSION).single().instance()
        assertThat(expression.init(inputs, 0, Kleenean.FALSE, ParseResult(pattern, inputs))).isTrue()
        assertThat(expression.getSingle(event)).isEqualTo("default: first")
        assertThat(expression.getSingle(event)).isEqualTo("default: second")
    }

    @Test
    fun `effects reject asynchronous execution before evaluating inputs`() {
        val changes = mutableListOf<Any?>()
        val pattern = "record %string%"
        syntax.effect(pattern) { changes.add(this[0]) }
        val event = mockk<Event>()
        val input = mockk<Expression<String>> { every { getSingle(event) } returns "value" }
        val inputs = arrayOf(input)
        val effect = spyk(skript.syntaxRegistry().syntaxes(SyntaxRegistry.EFFECT).single().instance())
        every { effect.error(any<String>()) } returns Unit
        assertThat(effect.init(inputs, 0, Kleenean.FALSE, ParseResult(pattern, inputs))).isTrue()

        mockkStatic(Bukkit::class) {
            every { Bukkit.isPrimaryThread() } returns false
            effect.run(event)
            verify(exactly = 0) { input.getSingle(event) }
            assertThat(changes).isEmpty()

            every { Bukkit.isPrimaryThread() } returns true
            effect.run(event)
            assertThat(changes).containsExactly("value")
            verify(exactly = 1) { effect.error(any<String>()) }
        }
    }
}
