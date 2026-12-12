package net.dzikoysk.funnyguilds.data

import com.dzikoysk.sqiffy.transaction.JdbiTransaction
import com.dzikoysk.sqiffy.transaction.Transaction
import net.dzikoysk.funnyguilds.server.event.TransactionalEvent
import org.slf4j.LoggerFactory

internal class EventCallbacks(transaction: Transaction) : TransactionalEvent {

    private val handle = requireNotNull((transaction as? JdbiTransaction)?.handle) {
        "Transactional events require an active database transaction."
    }

    override fun onCommit(action: () -> Unit) {
        handle.afterCommit { runCallback(action) }
    }

    override fun onRollback(action: () -> Unit) {
        handle.afterRollback { runCallback(action) }
    }

    private fun runCallback(action: () -> Unit) {
        try {
            action()
        } catch (failure: Exception) {
            LoggerFactory.getLogger(EventCallbacks::class.java).error("Transaction event callback failed", failure)
        }
    }

}
