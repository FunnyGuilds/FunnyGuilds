package net.dzikoysk.funnyguilds.guild.member._infra

import com.dzikoysk.sqiffy.SqiffyDatabase
import com.dzikoysk.sqiffy.dsl.and
import com.dzikoysk.sqiffy.dsl.eq
import com.dzikoysk.sqiffy.transaction.Transaction
import net.dzikoysk.funnyguilds.guild.Guild
import net.dzikoysk.funnyguilds.guild.GuildId
import net.dzikoysk.funnyguilds.guild._infra.GuildTable
import net.dzikoysk.funnyguilds.guild.member.InvitationRepository
import net.dzikoysk.funnyguilds.guild.toGuild
import net.dzikoysk.funnyguilds.user.UserId

internal class SqlInvitationRepository(private val database: SqiffyDatabase<*>) : InvitationRepository {

    override fun findInvitations(userId: UserId): List<Guild> =
        database
            .select(InvitationTable)
            .innerJoin(InvitationTable.guildId, GuildTable.id)
            .slice(GuildTable.id, GuildTable.name, GuildTable.nameKey)
            .where { InvitationTable.userId eq userId.value }
            .map { it.toGuild() }
            .toList()

    override fun createInvitation(userId: UserId, guildId: GuildId, transaction: Transaction) {
        database(transaction)
            .insert(InvitationTable)
            .values(userId = userId.value, guildId = guildId.value)
            .execute()
    }

    override fun deleteInvitation(userId: UserId, guildId: GuildId, transaction: Transaction): Boolean =
        database(transaction)
            .delete(InvitationTable)
            .where { and(InvitationTable.userId eq userId.value, InvitationTable.guildId eq guildId.value) }
            .execute() > 0

    override fun deleteInvitations(userId: UserId, transaction: Transaction) {
        database(transaction)
            .delete(InvitationTable)
            .where { InvitationTable.userId eq userId.value }
            .execute()
    }

}
