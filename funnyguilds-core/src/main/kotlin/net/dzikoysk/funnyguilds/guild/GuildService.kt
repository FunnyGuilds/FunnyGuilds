package net.dzikoysk.funnyguilds.guild

import com.dzikoysk.sqiffy.transaction.Transaction
import net.dzikoysk.funnyguilds.FunnyComponent
import net.dzikoysk.funnyguilds.data.afterCommit
import net.dzikoysk.funnyguilds.data.afterRollback
import net.dzikoysk.funnyguilds.guild.event.GuildCreateEvent
import net.dzikoysk.funnyguilds.guild.event.GuildDeleteEvent
import net.dzikoysk.funnyguilds.guild.event.GuildEvent
import net.dzikoysk.funnyguilds.guild.model.Guild
import net.dzikoysk.funnyguilds.guild.model.GuildId
import net.dzikoysk.funnyguilds.guild.model.GuildName
import net.dzikoysk.funnyguilds.guild.model.GuildRepository
import net.dzikoysk.funnyguilds.guild.model.requireGuild
import net.dzikoysk.funnyguilds.server.ServerContext
import net.dzikoysk.funnyguilds.server.entity.BlockPosition
import net.dzikoysk.funnyguilds.user.model.UserId

class GuildService internal constructor(
    private val guildRepository: GuildRepository,
    private val members: MembersService,
    private val transactions: GuildTransactions,
    private val server: ServerContext
) : FunnyComponent {

    fun createGuild(name: GuildName, owner: UserId, position: BlockPosition): Guild =
        transactions.write { transaction ->
            members.requireGuildless(owner, transaction)
            if (guildRepository.findGuildByName(name, transaction) != null) {
                throw GuildException("Guild with name ${name.value} already exists!")
            }

            val guild = guildRepository.createGuild(name, transaction)
            members.addOwner(GuildId(guild.id), owner, transaction)

            val event = transaction.publish(GuildCreateEvent(guild, position))
            if (event.cancelled) {
                throw GuildException(event.cancellationMessage)
            }

            guild
        }

    fun getGuild(userId: UserId): Guild? =
        members.getGuildId(userId)?.let(::getGuild)

    fun getGuild(guildId: GuildId): Guild? =
        guildRepository.findGuildById(guildId)

    fun getGuild(name: GuildName): Guild? =
        guildRepository.findGuildByName(name)

    fun deleteGuild(actor: UserId): Guild =
        transactions.write { transaction ->
            val owner = members.requireOwner(actor, transaction)
            val guildId = GuildId(owner.guildId)
            val guild = guildRepository.requireGuild(guildId, transaction)

            members.evictGuildMembers(guildId, transaction)
            transaction.publish(GuildDeleteEvent(guild))
            guildRepository.deleteGuild(guildId, transaction)
            guild
        }

    private fun <E : GuildEvent> Transaction.publish(event: E): E =
        event.dispatch(::afterCommit, ::afterRollback) { server.callEvent(event) }

}
