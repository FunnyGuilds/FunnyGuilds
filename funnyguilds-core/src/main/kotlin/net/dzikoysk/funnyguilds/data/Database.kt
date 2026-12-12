package net.dzikoysk.funnyguilds.data

import com.dzikoysk.sqiffy.Slf4JSqiffyLogger
import com.dzikoysk.sqiffy.Sqiffy
import com.dzikoysk.sqiffy.SqiffyDatabase
import com.dzikoysk.sqiffy.shared.createHikariDataSource
import com.dzikoysk.sqiffy.transaction.JdbiTransaction
import com.dzikoysk.sqiffy.transaction.NoTransaction
import com.dzikoysk.sqiffy.transaction.Transaction
import org.slf4j.LoggerFactory
import java.nio.file.Path

fun openDatabase(path: Path): SqiffyDatabase<*> =
    Sqiffy.createDatabase(
        dataSource = createHikariDataSource(
            driver = "org.sqlite.JDBC",
            url = "jdbc:sqlite:${path.toAbsolutePath()}?foreign_keys=on"
        ),
        logger = Slf4JSqiffyLogger(LoggerFactory.getLogger(Sqiffy::class.java))
    ).also { it.getJdbi().setTransactionHandler(ResultTransactionHandler()) }

fun Transaction.afterCommit(action: () -> Unit) {
    when (this) {
        is JdbiTransaction -> handle.afterCommit(action)
        NoTransaction -> action()
    }
}

internal fun Transaction.afterRollback(action: () -> Unit) {
    when (this) {
        is JdbiTransaction -> handle.afterRollback(action)
        NoTransaction -> Unit
    }
}
