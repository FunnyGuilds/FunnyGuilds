package net.dzikoysk.funnyguilds.server

import net.dzikoysk.funnyguilds.server.command.FunnyCommand
import net.dzikoysk.funnyguilds.server.command.FunnyCommandEntry
import net.dzikoysk.funnyguilds.server.command.FunnyCommandFactory
import net.dzikoysk.funnyguilds.server.entity.FunnyPlayer
import net.dzikoysk.funnyguilds.server.event.FunnyEvent
import net.dzikoysk.funnyguilds.server.event.FunnyEventPriority
import kotlin.reflect.KClass

interface ServerContext {

    fun getOnlinePlayers(): Collection<FunnyPlayer>

    fun findOnlinePlayer(name: String): FunnyPlayer? =
        getOnlinePlayers().firstOrNull { it.name.equals(name, ignoreCase = true) }

    fun <EVENT : FunnyEvent> registerListener(eventType: KClass<EVENT>, priority: FunnyEventPriority, listener: (EVENT) -> Unit)

    fun <EVENT : FunnyEvent> callEvent(event: EVENT): EVENT

    fun registerCommand(entry: FunnyCommandEntry)

    fun registerCommand(pattern: String, permission: String, command: FunnyCommand) =
        registerCommand(FunnyCommandEntry(pattern, permission, command))

    fun registerCommand(commandFactory: FunnyCommandFactory) =
        registerCommand(commandFactory.create())

}

inline fun <reified EVENT : FunnyEvent> ServerContext.registerListener(priority: FunnyEventPriority, noinline listener: (EVENT) -> Unit) =
    registerListener(EVENT::class, priority, listener)
