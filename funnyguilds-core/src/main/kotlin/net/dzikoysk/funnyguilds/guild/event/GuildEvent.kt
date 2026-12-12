package net.dzikoysk.funnyguilds.guild.event

import net.dzikoysk.funnyguilds.guild.model.Guild
import net.dzikoysk.funnyguilds.server.event.TransactionalEvent
import org.slf4j.LoggerFactory

private typealias RegisterCallback = (() -> Unit) -> Unit

sealed class GuildEvent(val guild: Guild) : TransactionalEvent {

    private var afterCommit: RegisterCallback? = null
    private var afterRollback: RegisterCallback? = null

    override fun onCommit(action: () -> Unit) =
        register(afterCommit, action)

    override fun onRollback(action: () -> Unit) =
        register(afterRollback, action)

    internal fun <T> dispatch(
        afterCommit: RegisterCallback,
        afterRollback: RegisterCallback,
        call: () -> T
    ): T {
        this.afterCommit = afterCommit
        this.afterRollback = afterRollback
        try {
            return call()
        } finally {
            this.afterCommit = null
            this.afterRollback = null
        }
    }

    private fun register(callback: RegisterCallback?, action: () -> Unit) {
        checkNotNull(callback) { "Register callbacks during event dispatch." }
        callback {
            try {
                action()
            } catch (failure: Exception) {
                LoggerFactory.getLogger(javaClass).error("Guild event callback failed", failure)
            }
        }
    }

}
