package net.dzikoysk.funnyguilds.guild

import com.dzikoysk.sqiffy.transaction.Transaction
import net.dzikoysk.funnyguilds.FunnyComponent
import net.dzikoysk.funnyguilds.data.afterCommit
import net.dzikoysk.funnyguilds.data.afterRollback
import net.dzikoysk.funnyguilds.guild.event.GuildCreateEvent
import net.dzikoysk.funnyguilds.guild.event.GuildDeleteEvent
import net.dzikoysk.funnyguilds.guild.event.GuildEvent
import net.dzikoysk.funnyguilds.guild.member.MembersService
import net.dzikoysk.funnyguilds.server.ServerContext
import net.dzikoysk.funnyguilds.server.entity.BlockPosition
import net.dzikoysk.funnyguilds.user.UserId
import panda.std.Result
import panda.std.asError
import panda.std.asSuccess
import java.util.UUID

class GuildService internal constructor(
    private val guildRepository: GuildRepository,
    private val members: MembersService,
    private val transactionManager: GuildTransactionManager,
    private val server: ServerContext
) : FunnyComponent {

    fun createGuild(name: GuildName, owner: UserId, position: BlockPosition): Result<Guild, GuildError> =
        transactionManager.transaction { transaction ->
            if (members.hasMembership(owner, transaction)) {
                return@transaction GuildError.AlreadyMember.asError()
            }
            if (guildRepository.findGuildByName(name, transaction) != null) {
                return@transaction GuildError.NameTaken(name).asError()
            }

            val guild = Guild(
                id = UUID.randomUUID(),
                name = name.value,
                nameKey = name.key
            )
            guildRepository.save(guild, transaction)
            members.addOwner(GuildId(guild.id), owner, transaction)

            val event = transaction.publish(GuildCreateEvent(guild, position))
            if (event.cancelled) {
                return@transaction GuildError.CreationCancelled(event.cancellationMessage).asError()
            }

            guild.asSuccess()
        }

    fun getGuild(userId: UserId): Guild? =
        members.getGuildId(userId)?.let(::getGuild)

    fun getGuild(guildId: GuildId): Guild? =
        guildRepository.findGuildById(guildId)

    fun getGuild(name: GuildName): Guild? =
        guildRepository.findGuildByName(name)

    fun deleteGuild(actor: UserId): Result<Guild, GuildError> =
        transactionManager.transaction { transaction ->
            members.requireOwner(actor, transaction).map { owner ->
                val guildId = GuildId(owner.guildId)
                val guild = guildRepository.requireGuild(guildId, transaction)

                members.evictGuildMembers(guildId, transaction)
                transaction.publish(GuildDeleteEvent(guild))
                guildRepository.deleteGuild(guildId, transaction)
                guild
            }
        }

    private fun <E : GuildEvent> Transaction.publish(event: E): E =
        event.dispatch(::afterCommit, ::afterRollback) { server.callEvent(event) }

}
