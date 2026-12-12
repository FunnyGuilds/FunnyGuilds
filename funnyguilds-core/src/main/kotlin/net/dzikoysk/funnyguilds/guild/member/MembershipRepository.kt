package net.dzikoysk.funnyguilds.guild.member

import com.dzikoysk.sqiffy.transaction.Transaction
import net.dzikoysk.funnyguilds.guild.GuildId
import net.dzikoysk.funnyguilds.user.UserId

internal interface MembershipRepository {

    fun findGuildIds(): Map<UserId, GuildId>

    fun save(membership: Membership, transaction: Transaction)

    fun findMembershipByUser(userId: UserId, transaction: Transaction): Membership?

    fun findMembers(guildId: GuildId): List<GuildMember>

    fun updateRole(membership: Membership, role: MembershipRole, transaction: Transaction)

    fun deleteMembership(membership: Membership, transaction: Transaction)

}
