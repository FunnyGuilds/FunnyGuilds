package net.dzikoysk.funnyguilds.guild

import com.dzikoysk.sqiffy.transaction.Transaction
import net.dzikoysk.funnyguilds.FunnyComponent
import net.dzikoysk.funnyguilds.data.afterCommit
import net.dzikoysk.funnyguilds.guild.model.Guild
import net.dzikoysk.funnyguilds.guild.model.GuildId
import net.dzikoysk.funnyguilds.guild.model.GuildMember
import net.dzikoysk.funnyguilds.guild.model.GuildName
import net.dzikoysk.funnyguilds.guild.model.GuildRepository
import net.dzikoysk.funnyguilds.guild.model.InvitationRepository
import net.dzikoysk.funnyguilds.guild.model.Membership
import net.dzikoysk.funnyguilds.guild.model.MembershipRepository
import net.dzikoysk.funnyguilds.guild.model.MembershipRole
import net.dzikoysk.funnyguilds.guild.model.MembershipRole.DEPUTY
import net.dzikoysk.funnyguilds.guild.model.MembershipRole.MEMBER
import net.dzikoysk.funnyguilds.guild.model.MembershipRole.OWNER
import net.dzikoysk.funnyguilds.guild.model.requireGuild
import net.dzikoysk.funnyguilds.user.model.UserId

class MembersService internal constructor(
    private val membershipRepository: MembershipRepository,
    private val invitationRepository: InvitationRepository,
    private val guildRepository: GuildRepository,
    private val transactions: GuildTransactions
) : FunnyComponent {

    private val guildIds = membershipRepository.findGuildIds().toMutableMap()

    fun getGuildId(userId: UserId): GuildId? =
        guildIds[userId]

    fun getMembers(guildId: GuildId): List<GuildMember> =
        membershipRepository.findMembers(guildId)

    fun getInvitations(userId: UserId): List<Guild> =
        invitationRepository.findInvitations(userId)

    fun toggleInvitation(actor: UserId, target: UserId): Pair<Guild, Boolean> =
        transactions.write { transaction ->
            val manager = requireManager(actor, transaction)
            requireGuildless(target, transaction)

            val guildId = GuildId(manager.guildId)
            val invited = !invitationRepository.deleteInvitation(target, guildId, transaction)
            if (invited) {
                invitationRepository.createInvitation(target, guildId, transaction)
            }
            guildRepository.requireGuild(guildId, transaction) to invited
        }

    fun join(userId: UserId, name: GuildName): Guild =
        transactions.write { transaction ->
            requireGuildless(userId, transaction)
            val guild = guildRepository.findGuildByName(name, transaction)
                ?: throw GuildException("Guild ${name.value} was not found.")
            val guildId = GuildId(guild.id)
            if (!invitationRepository.deleteInvitation(userId, guildId, transaction)) {
                throw GuildException("You have no invitation to ${guild.name}.")
            }

            addMember(guildId, userId, MEMBER, transaction)
            guild
        }

    fun leave(userId: UserId): Guild =
        transactions.write { transaction ->
            val member = requireMembership(userId, transaction)
            if (member.role == OWNER) {
                throw GuildException("Transfer ownership or delete your guild before leaving.")
            }

            removeMember(member, transaction)
        }

    fun kick(actor: UserId, target: UserId): Guild =
        transactions.write { transaction ->
            val manager = requireManager(actor, transaction)
            val member = requireGuildMember(manager, target, transaction)
            if (member.role == OWNER || (manager.role == DEPUTY && member.role == DEPUTY)) {
                throw GuildException("You cannot kick this member.")
            }

            removeMember(member, transaction)
        }

    fun toggleDeputy(actor: UserId, target: UserId): MembershipRole =
        transactions.write { transaction ->
            val owner = requireOwner(actor, transaction)
            val member = requireOtherMember(owner, target, transaction)
            val role = if (member.role == DEPUTY) MEMBER else DEPUTY
            membershipRepository.updateRole(member, role, transaction)
            role
        }

    fun transferOwnership(actor: UserId, target: UserId) {
        transactions.write { transaction ->
            val owner = requireOwner(actor, transaction)
            val member = requireOtherMember(owner, target, transaction)
            membershipRepository.updateRole(owner, MEMBER, transaction)
            membershipRepository.updateRole(member, OWNER, transaction)
        }
    }

    internal fun addOwner(guildId: GuildId, owner: UserId, transaction: Transaction) {
        addMember(guildId, owner, OWNER, transaction)
    }

    internal fun evictGuildMembers(guildId: GuildId, transaction: Transaction) {
        transaction.afterCommit { guildIds.values.removeAll { it == guildId } }
    }

    private fun addMember(guildId: GuildId, userId: UserId, role: MembershipRole, transaction: Transaction) {
        membershipRepository.createMembership(guildId, userId, role, transaction)
        invitationRepository.deleteInvitations(userId, transaction)
        transaction.afterCommit { guildIds[userId] = guildId }
    }

    private fun removeMember(member: Membership, transaction: Transaction): Guild {
        membershipRepository.deleteMembership(member, transaction)
        transaction.afterCommit { guildIds.remove(UserId(member.userId)) }
        return guildRepository.requireGuild(GuildId(member.guildId), transaction)
    }

    internal fun requireGuildless(userId: UserId, transaction: Transaction) {
        if (membershipRepository.findMembershipByUser(userId, transaction) != null) {
            throw GuildException("That player already belongs to a guild.")
        }
    }

    internal fun requireOwner(userId: UserId, transaction: Transaction): Membership {
        val member = requireMembership(userId, transaction)
        if (member.role != OWNER) {
            throw GuildException("Only the guild owner can do that.")
        }
        return member
    }

    private fun requireManager(userId: UserId, transaction: Transaction): Membership {
        val member = requireMembership(userId, transaction)
        if (member.role == MEMBER) {
            throw GuildException("Only the guild owner and deputies can do that.")
        }
        return member
    }

    private fun requireOtherMember(owner: Membership, target: UserId, transaction: Transaction): Membership {
        val member = requireGuildMember(owner, target, transaction)
        if (owner.userId == member.userId) {
            throw GuildException("Choose another guild member.")
        }
        return member
    }

    private fun requireMembership(userId: UserId, transaction: Transaction): Membership =
        membershipRepository.findMembershipByUser(userId, transaction)
            ?: throw GuildException("You do not belong to a guild.")

    private fun requireGuildMember(actor: Membership, target: UserId, transaction: Transaction): Membership =
        membershipRepository.findMembershipByUser(target, transaction)
            ?.takeIf { it.guildId == actor.guildId }
            ?: throw GuildException("That player is not a member of your guild.")

}
