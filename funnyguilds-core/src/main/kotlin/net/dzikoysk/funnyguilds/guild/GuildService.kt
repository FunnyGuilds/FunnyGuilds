package net.dzikoysk.funnyguilds.guild

import com.dzikoysk.sqiffy.transaction.Transaction
import com.dzikoysk.sqiffy.transaction.TransactionManager
import net.dzikoysk.funnyguilds.FunnyComponent
import net.dzikoysk.funnyguilds.data.EventCallbacks
import net.dzikoysk.funnyguilds.data.afterCommit
import net.dzikoysk.funnyguilds.guild.event.GuildCreateEvent
import net.dzikoysk.funnyguilds.guild.event.GuildDeleteEvent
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
import net.dzikoysk.funnyguilds.server.ServerContext
import net.dzikoysk.funnyguilds.server.entity.BlockPosition
import net.dzikoysk.funnyguilds.user.model.UserId

class GuildService(
    private val guildRepository: GuildRepository,
    private val membershipRepository: MembershipRepository,
    private val invitationRepository: InvitationRepository,
    private val transactionManager: TransactionManager,
    private val server: ServerContext
) : FunnyComponent {

    private val guildIds = membershipRepository.findGuildIds().toMutableMap()
    private var writing = false

    fun createGuild(name: GuildName, owner: UserId, position: BlockPosition): Guild =
        write { transaction, members ->
            members.requireGuildless(owner)
            if (guildRepository.findGuildByName(name, transaction) != null) {
                throw GuildException("Guild with name ${name.value} already exists!")
            }

            val guild = guildRepository.createGuild(name, transaction)
            addMember(GuildId(guild.id), owner, OWNER, transaction)

            val event = server.callEvent(GuildCreateEvent(guild, position, EventCallbacks(transaction)))
            if (event.cancelled) {
                throw GuildException(event.cancellationMessage)
            }

            guild
        }

    fun getGuild(userId: UserId): Guild? =
        getGuildId(userId)?.let(::getGuild)

    fun getGuildId(userId: UserId): GuildId? =
        guildIds[userId]

    fun getGuild(guildId: GuildId): Guild? =
        guildRepository.findGuildById(guildId)

    fun getGuild(name: GuildName): Guild? =
        guildRepository.findGuildByName(name)

    fun getMembers(guildId: GuildId): List<GuildMember> =
        membershipRepository.findMembers(guildId)

    fun getInvitations(userId: UserId): List<Guild> =
        invitationRepository.findInvitations(userId)

    fun toggleInvitation(actor: UserId, target: UserId): Pair<Guild, Boolean> =
        write { transaction, members ->
            val manager = members.requireManager(actor)
            members.requireGuildless(target)

            val guildId = GuildId(manager.guildId)
            val invited = !invitationRepository.deleteInvitation(target, guildId, transaction)
            if (invited) {
                invitationRepository.createInvitation(target, guildId, transaction)
            }
            requireGuild(guildId, transaction) to invited
        }

    fun join(userId: UserId, name: GuildName): Guild =
        write { transaction, members ->
            members.requireGuildless(userId)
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
        write { transaction, members ->
            val member = members.requireLeavingMember(userId)
            removeMember(member, transaction)
        }

    fun kick(actor: UserId, target: UserId): Guild =
        write { transaction, members ->
            val member = members.requireKickTarget(actor, target)
            removeMember(member, transaction)
        }

    fun toggleDeputy(actor: UserId, target: UserId): MembershipRole =
        write { transaction, members ->
            val owner = members.requireOwner(actor)
            val member = members.requireOtherMember(owner, target)
            val role = if (member.role == DEPUTY) MEMBER else DEPUTY
            membershipRepository.updateRole(member, role, transaction)
            role
        }

    fun transferOwnership(actor: UserId, target: UserId) {
        write { transaction, members ->
            val owner = members.requireOwner(actor)
            val member = members.requireOtherMember(owner, target)
            membershipRepository.updateRole(owner, MEMBER, transaction)
            membershipRepository.updateRole(member, OWNER, transaction)
        }
    }

    fun deleteGuild(actor: UserId): Guild =
        write { transaction, members ->
            val owner = members.requireOwner(actor)
            val guildId = GuildId(owner.guildId)
            val guild = requireGuild(guildId, transaction)

            transaction.afterCommit { guildIds.values.removeAll { it == guildId } }
            server.callEvent(GuildDeleteEvent(guild, EventCallbacks(transaction)))
            guildRepository.deleteGuild(guildId, transaction)
            guild
        }

    // A listener can dispatch another command. Jdbi would reuse the transaction, even if
    // that command caught its own cancellation and returned normally.
    private fun <T> write(action: (Transaction, MembershipRules) -> T): T =
        transactionManager.transaction { transaction ->
            if (writing) {
                throw GuildException("Cannot change a guild inside another guild operation.")
            }
            writing = true
            try {
                action(transaction, MembershipRules(membershipRepository, transaction))
            } finally {
                writing = false
            }
        }

    private fun addMember(guildId: GuildId, userId: UserId, role: MembershipRole, transaction: Transaction) {
        membershipRepository.createMembership(guildId, userId, role, transaction)
        invitationRepository.deleteInvitations(userId, transaction)
        transaction.afterCommit { guildIds[userId] = guildId }
    }

    private fun removeMember(member: Membership, transaction: Transaction): Guild {
        membershipRepository.deleteMembership(member, transaction)
        transaction.afterCommit { guildIds.remove(UserId(member.userId)) }
        return requireGuild(GuildId(member.guildId), transaction)
    }

    private fun requireGuild(id: GuildId, transaction: Transaction): Guild =
        guildRepository.findGuildById(id, transaction) ?: throw GuildException("Guild was not found.")

}
