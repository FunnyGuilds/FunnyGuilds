package net.dzikoysk.funnyguilds.guild._infra

import com.dzikoysk.sqiffy.SqiffyDatabase
import com.dzikoysk.sqiffy.dsl.eq
import com.dzikoysk.sqiffy.transaction.Transaction
import net.dzikoysk.funnyguilds.guild.Guild
import net.dzikoysk.funnyguilds.guild.GuildId
import net.dzikoysk.funnyguilds.guild.GuildName
import net.dzikoysk.funnyguilds.guild.GuildRepository
import net.dzikoysk.funnyguilds.guild.toGuild

internal class SqlGuildRepository(private val database: SqiffyDatabase<*>) : GuildRepository {

    override fun save(guild: Guild, transaction: Transaction) {
        database(transaction)
            .insert(GuildTable)
            .values(guild)
            .execute()
    }

    override fun findGuildById(id: GuildId, transaction: Transaction): Guild? =
        database(transaction)
            .select(GuildTable)
            .where { GuildTable.id eq id.value }
            .map { it.toGuild() }
            .firstOrNull()

    override fun findGuildByName(name: GuildName, transaction: Transaction): Guild? =
        database(transaction)
            .select(GuildTable)
            .where { GuildTable.nameKey eq name.key }
            .map { it.toGuild() }
            .firstOrNull()

    override fun deleteGuild(id: GuildId, transaction: Transaction) {
        database(transaction)
            .delete(GuildTable)
            .where { GuildTable.id eq id.value }
            .execute()
    }

}
