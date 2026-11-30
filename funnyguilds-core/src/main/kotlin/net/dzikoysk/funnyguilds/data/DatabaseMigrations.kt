package net.dzikoysk.funnyguilds.data

import com.dzikoysk.sqiffy.SqiffyDatabase
import com.dzikoysk.sqiffy.changelog.Changelog
import com.dzikoysk.sqiffy.migrator.SqiffyMigrator
import kotlin.reflect.KClass

internal fun SqiffyDatabase<*>.migrateTables(tables: List<KClass<*>>) {
    val changelog = generateChangeLog(tables = tables)
    val usesH2 = getJdbi().withHandle<Boolean, Exception> { it.connection.metaData.databaseProductName == "H2" }
    runMigrations(SqiffyMigrator(changeLog = if (usesH2) changelog.withRepeatableH2Ddl() else changelog))
}

private val addIfMissing = Regex("""^(CREATE (?:UNIQUE )?INDEX|ALTER TABLE `[^`]+` ADD CONSTRAINT) (?=`)""")

// H2 commits DDL before Sqiffy records the migration version.
private fun Changelog.withRepeatableH2Ddl(): Changelog =
    copy(
        enumChanges = emptyList(),
        functionChanges = emptyList(),
        // getAllChanges includes enum and function changes in execution order.
        schemeChanges = getAllChanges().map { version ->
            version.copy(changes = version.changes.map { change ->
                val query = change.query
                val repeatableQuery = when {
                    query.startsWith("CREATE TABLE IF NOT EXISTS ") -> query
                    addIfMissing.containsMatchIn(query) -> query.replaceFirst(addIfMissing, "$1 IF NOT EXISTS ")
                    else -> error("Unsupported H2 migration ${version.version}: ${change.description}")
                }
                change.copy(query = repeatableQuery)
            })
        }
    )
