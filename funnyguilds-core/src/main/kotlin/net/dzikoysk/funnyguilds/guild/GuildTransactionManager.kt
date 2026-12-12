package net.dzikoysk.funnyguilds.guild

import com.dzikoysk.sqiffy.transaction.Transaction
import com.dzikoysk.sqiffy.transaction.TransactionManager
import net.dzikoysk.funnyguilds.data.markRollbackOnly
import panda.std.Result
import panda.std.asError

internal class GuildTransactionManager(private val database: TransactionManager) {

    private var writing = false

    fun <T> transaction(block: (Transaction) -> Result<T, GuildError>): Result<T, GuildError> {
        // Reject commands from listeners before joining the operation that fired the event.
        if (writing) {
            return GuildError.NestedOperation.asError()
        }

        return database.transaction { transaction ->
            writing = true
            val result = try {
                block(transaction)
            } finally {
                writing = false
            }

            result.onError { transaction.markRollbackOnly() }
        }
    }

}
