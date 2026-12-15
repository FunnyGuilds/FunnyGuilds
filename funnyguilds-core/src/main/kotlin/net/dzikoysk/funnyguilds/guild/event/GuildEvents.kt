package net.dzikoysk.funnyguilds.guild.event

import net.dzikoysk.funnyguilds.data.EventCallbacks
import net.dzikoysk.funnyguilds.guild.model.Guild
import net.dzikoysk.funnyguilds.server.entity.BlockPosition
import net.dzikoysk.funnyguilds.server.event.CancellableEvent
import net.dzikoysk.funnyguilds.server.event.TransactionalEvent

/** Cancelling rolls back guild creation. */
class GuildCreateEvent internal constructor(
    val guild: Guild,
    val position: BlockPosition,
    callbacks: EventCallbacks
) : TransactionalEvent by callbacks, CancellableEvent {

    override var cancelled: Boolean = false
        set(value) {
            field = field || value
        }

    var cancellationMessage: String = "Guild creation was cancelled."
}

/** Fired before the guild is removed. */
class GuildDeleteEvent internal constructor(
    val guild: Guild,
    callbacks: EventCallbacks
) : TransactionalEvent by callbacks
