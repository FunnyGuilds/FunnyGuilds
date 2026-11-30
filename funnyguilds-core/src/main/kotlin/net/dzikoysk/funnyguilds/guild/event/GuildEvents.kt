package net.dzikoysk.funnyguilds.guild.event

import com.dzikoysk.sqiffy.transaction.Transaction
import net.dzikoysk.funnyguilds.guild.model.Guild
import net.dzikoysk.funnyguilds.server.entity.BlockPosition
import net.dzikoysk.funnyguilds.server.event.CancellableEvent
import net.dzikoysk.funnyguilds.server.event.FunnyEvent

/** Fired inside the creation transaction. A listener can cancel it or use the same transaction. */
data class GuildCreateEvent(
    val guild: Guild,
    val position: BlockPosition,
    val transaction: Transaction
) : CancellableEvent {
    override var cancelled: Boolean = false
        set(value) {
            field = field || value
        }

    var cancellationMessage: String = "Guild creation was cancelled."
}

/** Fired inside the deletion transaction before the guild is removed. */
data class GuildDeleteEvent(val guild: Guild, val transaction: Transaction) : FunnyEvent
