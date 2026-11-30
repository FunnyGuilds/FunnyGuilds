package net.dzikoysk.funnyguilds.guild

import com.dzikoysk.sqiffy.transaction.Transaction
import com.dzikoysk.sqiffy.transaction.TransactionManager
import net.dzikoysk.funnyguilds.FunnyComponent
import net.dzikoysk.funnyguilds.guild.event.GuildCreateEvent
import net.dzikoysk.funnyguilds.guild.event.GuildDeleteEvent
import net.dzikoysk.funnyguilds.guild.model.Guild
import net.dzikoysk.funnyguilds.guild.model.GuildId
import net.dzikoysk.funnyguilds.guild.model.GuildName
import net.dzikoysk.funnyguilds.guild.model.GuildRepository
import net.dzikoysk.funnyguilds.guild.model.Membership
import net.dzikoysk.funnyguilds.guild.model.MembershipRepository
import net.dzikoysk.funnyguilds.guild.model.MembershipRole
import net.dzikoysk.funnyguilds.guild.model.MembershipRole.DEPUTY
import net.dzikoysk.funnyguilds.guild.model.MembershipRole.MEMBER
import net.dzikoysk.funnyguilds.guild.model.MembershipRole.OWNER
import net.dzikoysk.funnyguilds.guild.model.SqlInvitationRepository
import net.dzikoysk.funnyguilds.server.ServerContext
import net.dzikoysk.funnyguilds.server.entity.BlockPosition
import net.dzikoysk.funnyguilds.user.model.UserId

class GuildService(
    private val guildRepository: GuildRepository,
    private val membershipRepository: MembershipRepository,
    private val invitationRepository: SqlInvitationRepository,
    private val transactionManager: TransactionManager,
    private val server: ServerContext
) : FunnyComponent {

    fun createGuild(name: GuildName, owner: UserId, position: BlockPosition): Guild =
        transactionManager.transaction { transaction ->
            requireGuildless(owner, transaction)
            if (guildRepository.findGuildByName(name, transaction) != null) {
                throw GuildException("Guild with name ${name.value} already exists!")
            }

            val guild = guildRepository.createGuild(name, transaction)
            membershipRepository.createMembership(GuildId(guild.id), owner, OWNER, transaction)
            invitationRepository.deleteInvitations(owner, transaction)

            val event = GuildCreateEvent(guild, position, transaction)
            server.callEvent(event)
            if (event.cancelled) {
                throw GuildException(event.cancellationMessage)
            }

            guild
        }

    fun getGuild(userId: UserId): Guild? =
        getGuildId(userId)?.let(::getGuild)

    fun getGuildId(userId: UserId): GuildId? =
        membershipRepository.findMembershipByUser(userId)
            ?.let { GuildId(it.guildId) }

    fun getGuild(guildId: GuildId): Guild? =
        guildRepository.findGuildById(guildId)

    fun getGuild(name: GuildName): Guild? =
        guildRepository.findGuildByName(name)

    fun getMembers(guildId: GuildId): List<Membership> =
        membershipRepository.findMembershipsByGuild(guildId)

    fun getInvitations(userId: UserId): List<Guild> =
        invitationRepository.findInvitations(userId).mapNotNull(::getGuild)

    fun toggleInvitation(actor: UserId, target: UserId): Pair<Guild, Boolean> =
        transactionManager.transaction { transaction ->
            val member = requireMembership(actor, transaction)
            requireManager(member)
            requireGuildless(target, transaction)

            val guildId = GuildId(member.guildId)
            val invited = !invitationRepository.deleteInvitation(target, guildId, transaction)
            if (invited) {
                invitationRepository.createInvitation(target, guildId, transaction)
            }
            requireGuild(guildId, transaction) to invited
        }

    fun join(userId: UserId, name: GuildName): Guild =
        transactionManager.transaction { transaction ->
            requireGuildless(userId, transaction)
            val guild = guildRepository.findGuildByName(name, transaction)
                ?: throw GuildException("Guild ${name.value} was not found.")
            val guildId = GuildId(guild.id)
            if (!invitationRepository.hasInvitation(userId, guildId, transaction)) {
                throw GuildException("You have no invitation to ${guild.name}.")
            }

            membershipRepository.createMembership(guildId, userId, MEMBER, transaction)
            invitationRepository.deleteInvitations(userId, transaction)
            guild
        }

    fun leave(userId: UserId): Guild =
        transactionManager.transaction { transaction ->
            val member = requireMembership(userId, transaction)
            if (member.role == OWNER) {
                throw GuildException("Transfer ownership or delete your guild before leaving.")
            }

            membershipRepository.deleteMembership(member, transaction)
            requireGuild(GuildId(member.guildId), transaction)
        }

    fun kick(actor: UserId, target: UserId): Guild =
        transactionManager.transaction { transaction ->
            val member = requireMembership(actor, transaction)
            requireManager(member)
            val targetMember = requireGuildMember(member, target, transaction)
            if (member.userId == targetMember.userId || targetMember.role == OWNER ||
                (member.role == DEPUTY && targetMember.role == DEPUTY)
            ) {
                throw GuildException("You cannot kick this member.")
            }

            membershipRepository.deleteMembership(targetMember, transaction)
            requireGuild(GuildId(member.guildId), transaction)
        }

    fun toggleDeputy(actor: UserId, target: UserId): MembershipRole =
        transactionManager.transaction { transaction ->
            val owner = requireOwner(actor, transaction)
            val member = requireOtherMember(owner, target, transaction)
            val role = if (member.role == DEPUTY) MEMBER else DEPUTY
            membershipRepository.updateRole(member, role, transaction)
            role
        }

    fun transferOwnership(actor: UserId, target: UserId) {
        transactionManager.transaction { transaction ->
            val owner = requireOwner(actor, transaction)
            val member = requireOtherMember(owner, target, transaction)
            membershipRepository.updateRole(owner, MEMBER, transaction)
            membershipRepository.updateRole(member, OWNER, transaction)
        }
    }

    fun deleteGuild(actor: UserId): Guild =
        transactionManager.transaction { transaction ->
            val owner = requireOwner(actor, transaction)
            val guildId = GuildId(owner.guildId)
            val guild = requireGuild(guildId, transaction)

            server.callEvent(GuildDeleteEvent(guild, transaction))
            invitationRepository.deleteInvitations(guildId, transaction)
            membershipRepository.deleteMemberships(guildId, transaction)
            guildRepository.deleteGuild(guildId, transaction)
            guild
        }

    private fun requireGuild(id: GuildId, transaction: Transaction): Guild =
        guildRepository.findGuildById(id, transaction) ?: throw GuildException("Guild was not found.")

    private fun requireGuildless(userId: UserId, transaction: Transaction) {
        if (membershipRepository.findMembershipByUser(userId, transaction) != null) {
            throw GuildException("That player already belongs to a guild.")
        }
    }

    private fun requireMembership(userId: UserId, transaction: Transaction): Membership =
        membershipRepository.findMembershipByUser(userId, transaction)
            ?: throw GuildException("You do not belong to a guild.")

    private fun requireOwner(userId: UserId, transaction: Transaction): Membership =
        requireMembership(userId, transaction).also {
            if (it.role != OWNER) {
                throw GuildException("Only the guild owner can do that.")
            }
        }

    private fun requireManager(membership: Membership) {
        if (membership.role == MEMBER) {
            throw GuildException("Only the guild owner and deputies can do that.")
        }
    }

    private fun requireGuildMember(actor: Membership, target: UserId, transaction: Transaction): Membership =
        membershipRepository.findMembershipByUser(target, transaction)
            ?.takeIf { it.guildId == actor.guildId }
            ?: throw GuildException("That player is not a member of your guild.")

    private fun requireOtherMember(actor: Membership, target: UserId, transaction: Transaction): Membership =
        requireGuildMember(actor, target, transaction).also {
            if (it.userId == actor.userId) {
                throw GuildException("Choose another guild member.")
            }
        }

}
