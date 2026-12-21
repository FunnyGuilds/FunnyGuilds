package net.dzikoysk.funnyguilds.guild.event

import net.dzikoysk.funnyguilds.guild.model.Guild
import net.dzikoysk.funnyguilds.server.entity.BlockPosition
import net.dzikoysk.funnyguilds.server.event.CancellableEvent

/** Cancelling rolls back guild creation. */
class GuildCreateEvent internal constructor(
    guild: Guild,
    val position: BlockPosition
) : GuildEvent(guild), CancellableEvent {

    override var cancelled: Boolean = false
        set(value) {
            field = field || value
        }

    var cancellationMessage: String = "Guild creation was cancelled."

}
