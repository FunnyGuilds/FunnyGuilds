package net.dzikoysk.funnyguilds.guild.member

import com.dzikoysk.sqiffy.transaction.Transaction
import net.dzikoysk.funnyguilds.FunnyComponent
import net.dzikoysk.funnyguilds.data.afterCommit
import net.dzikoysk.funnyguilds.guild.Guild
import net.dzikoysk.funnyguilds.guild.GuildError
import net.dzikoysk.funnyguilds.guild.GuildId
import net.dzikoysk.funnyguilds.guild.GuildName
import net.dzikoysk.funnyguilds.guild.GuildRepository
import net.dzikoysk.funnyguilds.guild.GuildTransactionManager
import net.dzikoysk.funnyguilds.guild.member.MembershipRole.DEPUTY
import net.dzikoysk.funnyguilds.guild.member.MembershipRole.MEMBER
import net.dzikoysk.funnyguilds.guild.member.MembershipRole.OWNER
import net.dzikoysk.funnyguilds.guild.requireGuild
import net.dzikoysk.funnyguilds.user.UserId
import panda.std.Result
import panda.std.asError
import panda.std.asSuccess

class MembersService internal constructor(
    private val membershipRepository: MembershipRepository,
    private val invitationRepository: InvitationRepository,
    private val guildRepository: GuildRepository,
    private val transactionManager: GuildTransactionManager
) : FunnyComponent {

    private val guildIds = membershipRepository.findGuildIds().toMutableMap()

    fun getGuildId(userId: UserId): GuildId? =
        guildIds[userId]

    fun getMembers(guildId: GuildId): List<GuildMember> =
        membershipRepository.findMembers(guildId)

    fun getInvitations(userId: UserId): List<Guild> =
        invitationRepository.findInvitations(userId)

    fun toggleInvitation(actor: UserId, target: UserId): Result<InvitationChange, GuildError> =
        transactionManager.transaction { transaction ->
            requireManager(actor, transaction).flatMap { manager ->
                if (hasMembership(target, transaction)) {
                    return@flatMap GuildError.AlreadyMember.asError()
                }

                val guildId = GuildId(manager.guildId)
                val invited = !invitationRepository.deleteInvitation(target, guildId, transaction)
                if (invited) {
                    invitationRepository.createInvitation(target, guildId, transaction)
                }

                InvitationChange(
                    guild = guildRepository.requireGuild(guildId, transaction),
                    invited = invited
                ).asSuccess()
            }
        }

    fun join(userId: UserId, name: GuildName): Result<Guild, GuildError> =
        transactionManager.transaction { transaction ->
            if (hasMembership(userId, transaction)) {
                return@transaction GuildError.AlreadyMember.asError()
            }

            val guild = guildRepository.findGuildByName(name, transaction)
                ?: return@transaction GuildError.GuildNotFound(name).asError()
            val guildId = GuildId(guild.id)
            if (!invitationRepository.deleteInvitation(userId, guildId, transaction)) {
                return@transaction GuildError.MissingInvitation(guild.name).asError()
            }

            addMember(guildId, userId, MEMBER, transaction)
            guild.asSuccess()
        }

    fun leave(userId: UserId): Result<Guild, GuildError> =
        transactionManager.transaction { transaction ->
            requireMembership(userId, transaction)
                .filter({ it.role != OWNER }) { GuildError.OwnerCannotLeave }
                .map { removeMember(it, transaction) }
        }

    fun kick(actor: UserId, target: UserId): Result<Guild, GuildError> =
        transactionManager.transaction { transaction ->
            requireManager(actor, transaction).flatMap { manager ->
                val member = findGuildMember(manager, target, transaction)
                    ?: return@flatMap GuildError.NotInYourGuild.asError()
                if (!manager.role.canKick(member.role)) {
                    return@flatMap GuildError.CannotKick.asError()
                }

                removeMember(member, transaction).asSuccess()
            }
        }

    fun toggleDeputy(actor: UserId, target: UserId): Result<MembershipRole, GuildError> =
        changeRole(actor, target) { _, member, transaction ->
            val role = if (member.role == DEPUTY) MEMBER else DEPUTY
            membershipRepository.updateRole(member, role, transaction)
            role
        }

    fun transferOwnership(actor: UserId, target: UserId): Result<Unit, GuildError> =
        changeRole(actor, target) { owner, member, transaction ->
            membershipRepository.updateRole(owner, MEMBER, transaction)
            membershipRepository.updateRole(member, OWNER, transaction)
        }

    private fun <T : Any> changeRole(
        actor: UserId,
        target: UserId,
        change: (Membership, Membership, Transaction) -> T
    ): Result<T, GuildError> =
        transactionManager.transaction { transaction ->
            requireOwner(actor, transaction).flatMap { owner ->
                val member = findGuildMember(owner, target, transaction)
                    ?: return@flatMap GuildError.NotInYourGuild.asError()
                if (owner.userId == member.userId) {
                    return@flatMap GuildError.CannotTargetSelf.asError()
                }

                change(owner, member, transaction).asSuccess()
            }
        }

    internal fun addOwner(guildId: GuildId, owner: UserId, transaction: Transaction) {
        addMember(guildId, owner, OWNER, transaction)
    }

    internal fun evictGuildMembers(guildId: GuildId, transaction: Transaction) {
        transaction.afterCommit { guildIds.values.removeAll { it == guildId } }
    }

    private fun addMember(guildId: GuildId, userId: UserId, role: MembershipRole, transaction: Transaction) {
        val membership = Membership(
            guildId = guildId.value,
            userId = userId.value,
            role = role
        )
        membershipRepository.save(membership, transaction)
        invitationRepository.deleteInvitations(userId, transaction)
        transaction.afterCommit { guildIds[userId] = guildId }
    }

    private fun removeMember(member: Membership, transaction: Transaction): Guild {
        membershipRepository.deleteMembership(member, transaction)
        transaction.afterCommit { guildIds.remove(UserId(member.userId)) }
        return guildRepository.requireGuild(GuildId(member.guildId), transaction)
    }

    internal fun hasMembership(userId: UserId, transaction: Transaction): Boolean =
        membershipRepository.findMembershipByUser(userId, transaction) != null

    internal fun requireOwner(userId: UserId, transaction: Transaction): Result<Membership, GuildError> =
        requireMembership(userId, transaction)
            .filter({ it.role == OWNER }) { GuildError.OwnerRequired }

    private fun requireManager(userId: UserId, transaction: Transaction): Result<Membership, GuildError> =
        requireMembership(userId, transaction)
            .filter({ it.role.canManageMembers() }) { GuildError.ManagerRequired }

    private fun requireMembership(userId: UserId, transaction: Transaction): Result<Membership, GuildError> =
        membershipRepository.findMembershipByUser(userId, transaction)?.asSuccess()
            ?: GuildError.NotMember.asError()

    private fun findGuildMember(actor: Membership, target: UserId, transaction: Transaction): Membership? =
        membershipRepository.findMembershipByUser(target, transaction)
            ?.takeIf { it.guildId == actor.guildId }

}
