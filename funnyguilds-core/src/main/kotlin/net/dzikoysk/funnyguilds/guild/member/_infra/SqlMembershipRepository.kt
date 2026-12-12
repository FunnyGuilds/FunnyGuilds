package net.dzikoysk.funnyguilds.guild.member._infra

import com.dzikoysk.sqiffy.SqiffyDatabase
import com.dzikoysk.sqiffy.dsl.and
import com.dzikoysk.sqiffy.dsl.eq
import com.dzikoysk.sqiffy.transaction.Transaction
import net.dzikoysk.funnyguilds.guild.GuildId
import net.dzikoysk.funnyguilds.guild.member.GuildMember
import net.dzikoysk.funnyguilds.guild.member.Membership
import net.dzikoysk.funnyguilds.guild.member.MembershipRepository
import net.dzikoysk.funnyguilds.guild.member.MembershipRole
import net.dzikoysk.funnyguilds.guild.member.toMembership
import net.dzikoysk.funnyguilds.user.UserId
import net.dzikoysk.funnyguilds.user._infra.UserTable

internal class SqlMembershipRepository(private val database: SqiffyDatabase<*>) : MembershipRepository {

    override fun save(membership: Membership, transaction: Transaction) {
        database(transaction)
            .insert(MembershipTable)
            .values(membership)
            .execute()
    }

    override fun findMembershipByUser(userId: UserId, transaction: Transaction): Membership? =
        database(transaction)
            .select(MembershipTable)
            .where { MembershipTable.userId eq userId.value }
            .map { it.toMembership() }
            .firstOrNull()

    override fun findGuildIds(): Map<UserId, GuildId> =
        database
            .select(MembershipTable)
            .slice(MembershipTable.userId, MembershipTable.guildId)
            .map { UserId(it[MembershipTable.userId]) to GuildId(it[MembershipTable.guildId]) }
            .toMap()

    override fun findMembers(guildId: GuildId): List<GuildMember> =
        database
            .select(MembershipTable)
            .innerJoin(MembershipTable.userId, UserTable.id)
            .slice(UserTable.name, MembershipTable.role)
            .where { MembershipTable.guildId eq guildId.value }
            .map { GuildMember(it[UserTable.name], it[MembershipTable.role]) }
            .toList()

    override fun updateRole(membership: Membership, role: MembershipRole, transaction: Transaction) {
        database(transaction)
            .update(MembershipTable) { it[MembershipTable.role] = role }
            .where { MembershipTable.userId eq membership.userId }
            .execute()
    }

    override fun deleteMembership(membership: Membership, transaction: Transaction) {
        database(transaction)
            .delete(MembershipTable)
            .where {
                and(
                    MembershipTable.guildId eq membership.guildId,
                    MembershipTable.userId eq membership.userId
                )
            }
            .execute()
    }

}
