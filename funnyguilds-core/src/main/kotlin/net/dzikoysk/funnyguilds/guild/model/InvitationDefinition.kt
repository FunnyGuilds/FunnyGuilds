package net.dzikoysk.funnyguilds.guild.model

import com.dzikoysk.sqiffy.SqiffyDatabase
import com.dzikoysk.sqiffy.definition.DataType.UUID_TYPE
import com.dzikoysk.sqiffy.definition.Definition
import com.dzikoysk.sqiffy.definition.DefinitionVersion
import com.dzikoysk.sqiffy.definition.Property
import com.dzikoysk.sqiffy.dsl.Row
import com.dzikoysk.sqiffy.dsl.and
import com.dzikoysk.sqiffy.dsl.eq
import com.dzikoysk.sqiffy.transaction.Transaction
import net.dzikoysk.funnyguilds.FunnyGuildsVersion.V_6_0_0
import net.dzikoysk.funnyguilds.user.model.UserId

@Definition([
    DefinitionVersion(
        version = V_6_0_0,
        name = "guild_invitations",
        properties = [
            Property(name = "userId", type = UUID_TYPE),
            Property(name = "guildId", type = UUID_TYPE),
        ]
    )
])
object InvitationDefinition

interface InvitationRepository {

    fun findInvitations(userId: UserId): List<Guild>

    fun createInvitation(userId: UserId, guildId: GuildId, transaction: Transaction)

    fun deleteInvitation(userId: UserId, guildId: GuildId, transaction: Transaction): Boolean

    fun deleteInvitations(userId: UserId, transaction: Transaction)

}

class SqlInvitationRepository(private val database: SqiffyDatabase<*>) : InvitationRepository {

    override fun findInvitations(userId: UserId): List<Guild> =
        database.select(InvitationTable)
            .innerJoin(InvitationTable.guildId, GuildTable.id)
            .slice(GuildTable.id, GuildTable.name, GuildTable.nameKey)
            .where { InvitationTable.userId eq userId.value }
            .map(Row::toGuild)
            .toList()

    override fun createInvitation(userId: UserId, guildId: GuildId, transaction: Transaction) {
        database.with(transaction).insert(InvitationTable)
            .values(Invitation(userId = userId.value, guildId = guildId.value))
            .execute()
    }

    override fun deleteInvitation(userId: UserId, guildId: GuildId, transaction: Transaction): Boolean =
        database.with(transaction).delete(InvitationTable)
            .where { and(InvitationTable.userId eq userId.value, InvitationTable.guildId eq guildId.value) }
            .execute() > 0

    override fun deleteInvitations(userId: UserId, transaction: Transaction) {
        database.with(transaction).delete(InvitationTable)
            .where { InvitationTable.userId eq userId.value }
            .execute()
    }

}
