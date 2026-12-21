package net.dzikoysk.funnyguilds.server.spigot.entity

import net.dzikoysk.funnyguilds.server.entity.BlockPosition
import net.dzikoysk.funnyguilds.server.entity.FunnyPlayer
import org.bukkit.Location
import org.bukkit.entity.Player
import java.util.UUID

class SpigotPlayer(val player: Player) : FunnyPlayer {

    override val uniqueId: UUID = player.uniqueId
    override val name: String = player.name
    override val position: BlockPosition
        get() = player.location.toBlockPosition()

    override fun sendMessage(message: String) {
        player.sendMessage(message)
    }

    override fun hasPermissions(permission: String): Boolean =
        player.hasPermission(permission)

}

internal fun Location.toBlockPosition(): BlockPosition =
    BlockPosition(requireNotNull(world).uid, blockX, blockY, blockZ)
