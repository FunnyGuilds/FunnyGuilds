package net.dzikoysk.funnyguilds.server

import net.dzikoysk.funnyguilds.server.command.FakeCommandContext
import net.dzikoysk.funnyguilds.server.command.FunnyCommandEntry
import net.dzikoysk.funnyguilds.server.entity.FunnyPlayer
import net.dzikoysk.funnyguilds.server.event.FunnyEvent
import net.dzikoysk.funnyguilds.server.event.FunnyEventDispatcher
import net.dzikoysk.funnyguilds.server.event.FunnyEventPriority
import net.dzikoysk.funnyguilds.server.event.FunnyJoinEvent
import java.util.UUID
import kotlin.reflect.KClass

class FakeServerContext : ServerContext {

    private val players = mutableMapOf<UUID, FunnyPlayer>()
    private val events = FunnyEventDispatcher()
    private val commands = mutableMapOf<String, FunnyCommandEntry>()

    override fun getOnlinePlayers(): Collection<FunnyPlayer> =
        players.values.toList()

    override fun <EVENT : FunnyEvent> registerListener(eventType: KClass<EVENT>, priority: FunnyEventPriority, listener: (EVENT) -> Unit) {
        events.register(eventType, priority, listener)
    }

    override fun <EVENT : FunnyEvent> callEvent(event: EVENT) {
        if (event is FunnyJoinEvent) {
            players[event.player.uniqueId] = event.player
        }
        events.call(event)
    }

    override fun registerCommand(entry: FunnyCommandEntry) {
        (listOf(entry.pattern.substringBefore(" ")) + entry.aliases).forEach { commands[it.lowercase()] = entry }
    }

    fun callCommand(user: FunnyPlayer, command: String): FakeCommandContext {
        val args = command.trim().removePrefix("/").split(Regex("\\s+"))
        val commandEntry = requireNotNull(commands[args.first().lowercase()]) { "Unknown command ${args.first()}" }
        val context = FakeCommandContext(
            commandPattern = commandEntry.pattern,
            caller = user,
            args = args.drop(1)
        )

        if (user.hasPermissions(commandEntry.permission)) {
            commandEntry.execute(context)
        } else {
            context.sendMessage("You do not have permission to use this command.")
        }
        return context
    }

}
