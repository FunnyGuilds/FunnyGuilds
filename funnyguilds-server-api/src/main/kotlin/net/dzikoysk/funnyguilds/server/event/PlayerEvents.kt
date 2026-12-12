package net.dzikoysk.funnyguilds.server.event

import net.dzikoysk.funnyguilds.server.entity.BlockPosition
import net.dzikoysk.funnyguilds.server.entity.FunnyPlayer

data class FunnyJoinEvent(val player: FunnyPlayer) : FunnyEvent

data class FunnyBlockChangeEvent(val player: FunnyPlayer, val position: BlockPosition) : CancellableEvent {
    override var cancelled: Boolean = false
}
