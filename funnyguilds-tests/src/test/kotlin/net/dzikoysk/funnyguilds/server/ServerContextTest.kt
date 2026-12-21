package net.dzikoysk.funnyguilds.server

import net.dzikoysk.funnyguilds.server.command.FunnyCommand
import net.dzikoysk.funnyguilds.server.command.FunnyCommandEntry
import net.dzikoysk.funnyguilds.server.entity.FakePlayer
import net.dzikoysk.funnyguilds.server.event.FunnyBlockChangeEvent
import net.dzikoysk.funnyguilds.server.event.FunnyEventPriority.HIGH
import net.dzikoysk.funnyguilds.server.event.FunnyEventPriority.LOW
import net.dzikoysk.funnyguilds.server.event.FunnyJoinEvent
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

internal class ServerContextTest {

    @Test
    fun `should dispatch event listeners by type and priority`() {
        val server = FakeServerContext()
        val player = FakePlayer()
        val calls = mutableListOf<String>()
        server.registerListener(HIGH) { _: FunnyJoinEvent -> calls.add("high") }
        server.registerListener(LOW) { _: FunnyBlockChangeEvent -> calls.add("block") }
        server.registerListener(LOW) { _: FunnyJoinEvent -> calls.add("low") }

        val event = FunnyJoinEvent(player)
        assertThat(server.callEvent(event)).isSameAs(event)

        assertThat(calls).containsExactly("low", "high")
        assertThat(server.findOnlinePlayer(player.name.lowercase())).isEqualTo(player)
    }

    @Test
    fun `should check command permissions and arguments using a fake server`() {
        val server = FakeServerContext()
        val player = FakePlayer()
        server.registerCommand {
            FunnyCommandEntry("echo {message}", "test.echo", aliases = listOf("say")) {
                sendMessage(getArgument("message"))
            }
        }

        assertThat(server.callCommand(player, "echo hello").messages).containsExactly("You do not have permission to use this command.")
        player.permissions.add("test.echo")
        assertThat(server.callCommand(player, "echo").messages).containsExactly("Usage: /echo {message}")
        assertThat(server.callCommand(player, "say hello").messages).containsExactly("hello")
        server.registerCommand("repeat {message}", "test.echo", FunnyCommand { context ->
            context.sendMessage(context.getArgument("message"))
        })
        assertThat(server.callCommand(player, "repeat").messages).containsExactly("Usage: /repeat {message}")
    }

}
