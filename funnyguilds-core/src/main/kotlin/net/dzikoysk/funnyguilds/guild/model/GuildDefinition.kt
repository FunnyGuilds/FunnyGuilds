package net.dzikoysk.funnyguilds.guild.model

import com.dzikoysk.sqiffy.SqiffyDatabase
import com.dzikoysk.sqiffy.definition.Constraint
import com.dzikoysk.sqiffy.definition.ConstraintType.PRIMARY_KEY
import com.dzikoysk.sqiffy.definition.DataType.UUID_TYPE
import com.dzikoysk.sqiffy.definition.DataType.VARCHAR
import com.dzikoysk.sqiffy.definition.Definition
import com.dzikoysk.sqiffy.definition.DefinitionVersion
import com.dzikoysk.sqiffy.definition.Index
import com.dzikoysk.sqiffy.definition.IndexType.UNIQUE_INDEX
import com.dzikoysk.sqiffy.definition.Property
import com.dzikoysk.sqiffy.dsl.Row
import com.dzikoysk.sqiffy.dsl.eq
import com.dzikoysk.sqiffy.transaction.NoTransaction
import com.dzikoysk.sqiffy.transaction.Transaction
import net.dzikoysk.funnyguilds.FunnyGuildsVersion.V_5_0_0
import net.dzikoysk.funnyguilds.FunnyGuildsVersion.V_6_0_0
import net.dzikoysk.funnyguilds.guild.GuildException
import java.util.UUID

private const val MAX_GUILD_NAME_LENGTH = 64

@Definition([
    DefinitionVersion(
        version = V_5_0_0,
        name = "guilds",
        properties = [
            Property(name = "id", type = UUID_TYPE),
            Property(name = "name", type = VARCHAR, details = "64"),
        ],
        constraints = [
            Constraint(type = PRIMARY_KEY, on = ["id"], name = "pk_guilds_id"),
        ]
    ),
    DefinitionVersion(
        version = V_6_0_0,
        indices = [Index(type = UNIQUE_INDEX, name = "uk_guilds_name", columns = ["name"])]
    )
])
object GuildDefinition

@JvmInline
value class GuildId(val value: UUID)

@JvmInline
value class GuildName(val value: String) {
    init {
        if (value.isBlank() || value.length > MAX_GUILD_NAME_LENGTH) {
            throw GuildException("Guild names must have between 1 and $MAX_GUILD_NAME_LENGTH characters.")
        }
    }
}

interface GuildRepository {

    fun createGuild(name: GuildName, transaction: Transaction = NoTransaction): Guild

    fun findGuildById(id: GuildId, transaction: Transaction = NoTransaction): Guild?

    fun findGuildByName(name: GuildName, transaction: Transaction = NoTransaction): Guild?

    fun deleteGuild(id: GuildId, transaction: Transaction)

}

class SqlGuildRepository(private val database: SqiffyDatabase<*>) : GuildRepository {

    override fun createGuild(name: GuildName, transaction: Transaction): Guild {
        val guild = Guild(id = UUID.randomUUID(), name = name.value)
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
        database.with(transaction).rawQuery(
            sql = "SELECT id, name FROM guilds WHERE LOWER(name) = LOWER(:name)",
            args = mapOf("name" to name.value)
        ) { Guild(id = UUID.fromString(it.getString("id")), name = it.getString("name")) }
            .firstOrNull()

    override fun deleteGuild(id: GuildId, transaction: Transaction) {
        database.with(transaction).delete(GuildTable)
            .where { GuildTable.id eq id.value }
            .execute()
    }

}
