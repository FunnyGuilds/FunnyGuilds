package net.dzikoysk.funnyguilds.guild.member

import com.dzikoysk.sqiffy.transaction.Transaction
import net.dzikoysk.funnyguilds.guild.Guild
import net.dzikoysk.funnyguilds.guild.GuildId
import net.dzikoysk.funnyguilds.user.UserId

internal interface InvitationRepository {

    fun findInvitations(userId: UserId): List<Guild>

    fun createInvitation(userId: UserId, guildId: GuildId, transaction: Transaction)

    fun deleteInvitation(userId: UserId, guildId: GuildId, transaction: Transaction): Boolean

    fun deleteInvitations(userId: UserId, transaction: Transaction)

}
