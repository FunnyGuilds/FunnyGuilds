package net.dzikoysk.funnyguilds.guild.model

import com.dzikoysk.sqiffy.SqiffyDatabase
import com.dzikoysk.sqiffy.definition.DataType.TEXT
import com.dzikoysk.sqiffy.definition.DataType.UUID_TYPE
import com.dzikoysk.sqiffy.definition.DataType.VARCHAR
import com.dzikoysk.sqiffy.definition.Definition
import com.dzikoysk.sqiffy.definition.DefinitionVersion
import com.dzikoysk.sqiffy.definition.Property
import com.dzikoysk.sqiffy.dsl.Row
import com.dzikoysk.sqiffy.dsl.eq
import com.dzikoysk.sqiffy.transaction.NoTransaction
import com.dzikoysk.sqiffy.transaction.Transaction
import net.dzikoysk.funnyguilds.FunnyGuildsVersion.V_6_0_0
import net.dzikoysk.funnyguilds.guild.GuildException
import java.util.UUID

private const val MAX_GUILD_NAME_LENGTH = 64

@Definition([
    DefinitionVersion(
        version = V_6_0_0,
        name = "guilds",
        properties = [
            Property(name = "id", type = UUID_TYPE),
            Property(name = "name", type = VARCHAR, details = "64"),
            Property(name = "nameKey", type = TEXT),
        ]
    )
])
object GuildDefinition

@JvmInline
value class GuildId(val value: UUID)

@JvmInline
value class GuildName(val value: String) {

    val key: String
        get() = value.lowercase()

    init {
        if (value.isBlank() || value.length > MAX_GUILD_NAME_LENGTH) {
            throw GuildException("Guild names must have between 1 and $MAX_GUILD_NAME_LENGTH characters.")
        }
    }
}

interface GuildRepository {

    fun createGuild(name: GuildName, transaction: Transaction): Guild

    fun findGuildById(id: GuildId, transaction: Transaction = NoTransaction): Guild?

    fun findGuildByName(name: GuildName, transaction: Transaction = NoTransaction): Guild?

    fun deleteGuild(id: GuildId, transaction: Transaction)

}

internal fun GuildRepository.requireGuild(id: GuildId, transaction: Transaction): Guild =
    findGuildById(id, transaction) ?: throw GuildException("Guild was not found.")

class SqlGuildRepository(private val database: SqiffyDatabase<*>) : GuildRepository {

    override fun createGuild(name: GuildName, transaction: Transaction): Guild {
        val guild = Guild(id = UUID.randomUUID(), name = name.value, nameKey = name.key)
        database.with(transaction)
            .insert(GuildTable)
            .values(guild)
            .execute()
        return guild
    }

    override fun findGuildById(id: GuildId, transaction: Transaction): Guild? =
        database.with(transaction).select(GuildTable)
            .where { GuildTable.id eq id.value }
            .map(Row::toGuild)
            .firstOrNull()

    override fun findGuildByName(name: GuildName, transaction: Transaction): Guild? =
        database.with(transaction).select(GuildTable)
            .where { GuildTable.nameKey eq name.key }
            .map(Row::toGuild)
            .firstOrNull()

    override fun deleteGuild(id: GuildId, transaction: Transaction) {
        database.with(transaction).delete(GuildTable)
            .where { GuildTable.id eq id.value }
            .execute()
    }

}
