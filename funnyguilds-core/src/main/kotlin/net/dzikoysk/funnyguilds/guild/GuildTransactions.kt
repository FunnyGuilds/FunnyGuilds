package net.dzikoysk.funnyguilds.guild

import com.dzikoysk.sqiffy.transaction.Transaction
import com.dzikoysk.sqiffy.transaction.TransactionManager

internal class GuildTransactions(private val transactionManager: TransactionManager) {

    private var writing = false

    // A listener can dispatch another command. Jdbi would reuse the transaction, even if
    // that command caught its own cancellation and returned normally.
    fun <T> write(action: (Transaction) -> T): T =
        transactionManager.transaction { transaction ->
            if (writing) {
                throw GuildException("Cannot change a guild inside another guild operation.")
            }
            writing = true
            try {
                action(transaction)
            } finally {
                writing = false
            }
        }

}
