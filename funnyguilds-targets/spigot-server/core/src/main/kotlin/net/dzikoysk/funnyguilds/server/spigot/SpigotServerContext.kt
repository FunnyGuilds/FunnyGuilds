package net.dzikoysk.funnyguilds.server.spigot

import net.dzikoysk.funnyguilds.server.ServerContext
import net.dzikoysk.funnyguilds.server.command.FunnyCommandEntry
import net.dzikoysk.funnyguilds.server.entity.FunnyPlayer
import net.dzikoysk.funnyguilds.server.event.FunnyBlockChangeEvent
import net.dzikoysk.funnyguilds.server.event.FunnyEvent
import net.dzikoysk.funnyguilds.server.event.FunnyEventDispatcher
import net.dzikoysk.funnyguilds.server.event.FunnyEventPriority
import net.dzikoysk.funnyguilds.server.event.FunnyJoinEvent
import net.dzikoysk.funnyguilds.server.spigot.command.SpigotCommandContext
import net.dzikoysk.funnyguilds.server.spigot.entity.SpigotPlayer
import net.dzikoysk.funnyguilds.server.spigot.entity.toBlockPosition
import org.bukkit.Server
import org.bukkit.block.Block
import org.bukkit.command.CommandSender
import org.bukkit.command.defaults.BukkitCommand
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.block.BlockBreakEvent
import org.bukkit.event.block.BlockMultiPlaceEvent
import org.bukkit.event.block.BlockPlaceEvent
import org.bukkit.event.player.PlayerJoinEvent
import org.bukkit.plugin.Plugin
import kotlin.reflect.KClass

class SpigotServerContext(private val plugin: Plugin, private val server: Server) : ServerContext, Listener {

    private val events = FunnyEventDispatcher()

    override fun getOnlinePlayers(): Collection<FunnyPlayer> =
        server.onlinePlayers.map { SpigotPlayer(it) }

    override fun findOnlinePlayer(name: String): FunnyPlayer? =
        server.getPlayerExact(name)?.let(::SpigotPlayer)

    override fun <EVENT : FunnyEvent> registerListener(eventType: KClass<EVENT>, priority: FunnyEventPriority, listener: (EVENT) -> Unit) {
        events.register(eventType, priority, listener)
    }

    override fun <EVENT : FunnyEvent> callEvent(event: EVENT): EVENT =
        events.call(event)

    @EventHandler
    fun onJoin(event: PlayerJoinEvent) {
        callEvent(FunnyJoinEvent(SpigotPlayer(event.player)))
    }

    // Paper catches listener failures. Keep both block events cancelled until the protection check succeeds.
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    fun onBlockBreak(event: BlockBreakEvent) {
        event.isCancelled = true
        event.isCancelled = isBlockChangeCancelled(event.player, event.block)
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    fun onBlockPlace(event: BlockPlaceEvent) {
        event.isCancelled = true
        event.isCancelled = when (event) {
            is BlockMultiPlaceEvent -> event.replacedBlockStates.any { isBlockChangeCancelled(event.player, it.block) }
            else -> isBlockChangeCancelled(event.player, event.blockPlaced)
        }
    }

    private fun isBlockChangeCancelled(player: Player, block: Block): Boolean =
        callEvent(FunnyBlockChangeEvent(SpigotPlayer(player), block.location.toBlockPosition())).cancelled

    override fun registerCommand(entry: FunnyCommandEntry) {
        val bukkitCommand = object : BukkitCommand(entry.name) {

            init {
                setPermission(entry.permission)
                setAliases(entry.aliases)
            }

            override fun execute(sender: CommandSender, alias: String, args: Array<out String>): Boolean {
                if (!plugin.isEnabled) {
                    sender.sendMessage("FunnyGuilds is disabled.")
                    return true
                }
                if (!testPermission(sender)) {
                    return true
                }

                entry.execute(
                    SpigotCommandContext(
                        sender = sender,
                        args = args.toList(),
                        entry = entry
                    )
                )

                return true
            }
        }

        server.commandMap.register(plugin.name.lowercase(), bukkitCommand)
    }

}
