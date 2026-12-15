package net.dzikoysk.funnyguilds.server.entity

import java.util.UUID

data class BlockPosition(val worldId: UUID, val x: Int, val y: Int, val z: Int)

interface FunnyPlayer {

    val uniqueId: UUID
    val name: String
    val position: BlockPosition

    fun sendMessage(message: String)

    fun hasPermissions(permission: String): Boolean

}
