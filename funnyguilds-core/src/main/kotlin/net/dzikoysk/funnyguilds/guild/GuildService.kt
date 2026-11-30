package net.dzikoysk.funnyguilds.guild

import com.dzikoysk.sqiffy.transaction.TransactionManager
import net.dzikoysk.funnyguilds.FunnyComponent
import net.dzikoysk.funnyguilds.guild.model.Guild
import net.dzikoysk.funnyguilds.guild.model.GuildId
import net.dzikoysk.funnyguilds.guild.model.GuildName
import net.dzikoysk.funnyguilds.guild.model.GuildRepository
import net.dzikoysk.funnyguilds.guild.model.MembershipRepository
import net.dzikoysk.funnyguilds.guild.model.MembershipRole
import net.dzikoysk.funnyguilds.user.model.UserId

class GuildService(
    private val guildRepository: GuildRepository,
    private val membershipRepository: MembershipRepository,
    private val transactionManager: TransactionManager
) : FunnyComponent {

    fun createGuild(name: GuildName, owner: UserId): Guild =
        transactionManager.transaction { transaction ->
            val guild = guildRepository.createGuild(name, transaction)
            membershipRepository.createMembership(
                guildId = GuildId(guild.id),
                userId = owner,
                role = MembershipRole.OWNER,
                transaction = transaction
            )
            guild
        }

    fun getGuild(userId: UserId): Guild? =
        membershipRepository.findMembershipByUser(userId)
            ?.let { guildRepository.findGuildById(GuildId(it.guildId)) }

    fun getGuild(guildId: GuildId): Guild? =
        guildRepository.findGuildById(guildId)

    fun getGuild(name: GuildName): Guild? =
        guildRepository.findGuildByName(name)

}
