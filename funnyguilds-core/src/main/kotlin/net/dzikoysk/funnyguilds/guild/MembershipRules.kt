package net.dzikoysk.funnyguilds.guild

import com.dzikoysk.sqiffy.transaction.Transaction
import net.dzikoysk.funnyguilds.guild.model.Membership
import net.dzikoysk.funnyguilds.guild.model.MembershipRepository
import net.dzikoysk.funnyguilds.guild.model.MembershipRole.DEPUTY
import net.dzikoysk.funnyguilds.guild.model.MembershipRole.MEMBER
import net.dzikoysk.funnyguilds.guild.model.MembershipRole.OWNER
import net.dzikoysk.funnyguilds.user.model.UserId

internal class MembershipRules(
    private val memberships: MembershipRepository,
    private val transaction: Transaction
) {

    fun requireGuildless(userId: UserId) {
        if (memberships.findMembershipByUser(userId, transaction) != null) {
            throw GuildException("That player already belongs to a guild.")
        }
    }

    fun requireOwner(userId: UserId): Membership {
        val member = requireMembership(userId)
        if (member.role != OWNER) {
            throw GuildException("Only the guild owner can do that.")
        }
        return member
    }

    fun requireManager(userId: UserId): Membership {
        val member = requireMembership(userId)
        if (member.role == MEMBER) {
            throw GuildException("Only the guild owner and deputies can do that.")
        }
        return member
    }

    fun requireLeavingMember(userId: UserId): Membership {
        val member = requireMembership(userId)
        if (member.role == OWNER) {
            throw GuildException("Transfer ownership or delete your guild before leaving.")
        }
        return member
    }

    fun requireKickTarget(actor: UserId, target: UserId): Membership {
        val manager = requireManager(actor)
        val member = requireGuildMember(manager, target)
        if (member.role == OWNER || (manager.role == DEPUTY && member.role == DEPUTY)) {
            throw GuildException("You cannot kick this member.")
        }
        return member
    }

    fun requireOtherMember(owner: Membership, target: UserId): Membership {
        val member = requireGuildMember(owner, target)
        if (owner.userId == member.userId) {
            throw GuildException("Choose another guild member.")
        }
        return member
    }

    private fun requireMembership(userId: UserId): Membership =
        memberships.findMembershipByUser(userId, transaction)
            ?: throw GuildException("You do not belong to a guild.")

    private fun requireGuildMember(actor: Membership, target: UserId): Membership =
        memberships.findMembershipByUser(target, transaction)
            ?.takeIf { it.guildId == actor.guildId }
            ?: throw GuildException("That player is not a member of your guild.")

}
