package net.dzikoysk.funnyguilds.data

import com.dzikoysk.sqiffy.transaction.JdbiTransaction
import com.dzikoysk.sqiffy.transaction.Transaction
import org.jdbi.v3.core.Handle
import org.jdbi.v3.core.transaction.LocalTransactionHandler
import java.util.concurrent.ConcurrentHashMap

// Nested Sqiffy calls share a handle. Rolling it back immediately would enable
// auto-commit for the remaining statements in the enclosing transaction.
internal class ResultTransactionHandler : LocalTransactionHandler() {

    private val rollbackOnly = ConcurrentHashMap.newKeySet<Handle>()

    fun markRollbackOnly(handle: Handle) {
        rollbackOnly.add(handle)
    }

    override fun commit(handle: Handle) {
        if (handle in rollbackOnly) {
            handle.rollback()
        } else {
            super.commit(handle)
        }
    }

    override fun rollback(handle: Handle) {
        rollbackOnly.remove(handle)
        super.rollback(handle)
    }

}

internal fun Transaction.markRollbackOnly() {
    check(this is JdbiTransaction)
    val handler = handle.jdbi.transactionHandler
    check(handler is ResultTransactionHandler)
    handler.markRollbackOnly(handle)
}
