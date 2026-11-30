package net.dzikoysk.funnyguilds.guild.model

import com.dzikoysk.sqiffy.SqiffyDatabase
import com.dzikoysk.sqiffy.definition.Constraint
import com.dzikoysk.sqiffy.definition.ConstraintType.FOREIGN_KEY
import com.dzikoysk.sqiffy.definition.ConstraintType.PRIMARY_KEY
import com.dzikoysk.sqiffy.definition.DataType.UUID_TYPE
import com.dzikoysk.sqiffy.definition.Definition
import com.dzikoysk.sqiffy.definition.DefinitionVersion
import com.dzikoysk.sqiffy.definition.Property
import com.dzikoysk.sqiffy.dsl.and
import com.dzikoysk.sqiffy.dsl.eq
import com.dzikoysk.sqiffy.transaction.Transaction
import net.dzikoysk.funnyguilds.FunnyGuildsVersion.V_6_0_0
import net.dzikoysk.funnyguilds.user.model.UserDefinition
import net.dzikoysk.funnyguilds.user.model.UserId

@Definition([
    DefinitionVersion(
        version = V_6_0_0,
        name = "guild_invitations",
        properties = [
            Property(name = "userId", type = UUID_TYPE),
            Property(name = "guildId", type = UUID_TYPE),
        ],
        constraints = [
            Constraint(type = PRIMARY_KEY, on = ["userId", "guildId"], name = "pk_guild_invitations"),
            Constraint(type = FOREIGN_KEY, on = ["userId"], name = "fk_guild_invitations_userId", referenced = UserDefinition::class, references = "id"),
            Constraint(type = FOREIGN_KEY, on = ["guildId"], name = "fk_guild_invitations_guildId", referenced = GuildDefinition::class, references = "id")
        ]
    )
])
object InvitationDefinition

class SqlInvitationRepository(private val database: SqiffyDatabase<*>) {

    fun findInvitations(userId: UserId): List<GuildId> =
        database.select(InvitationTable)
            .where { InvitationTable.userId eq userId.value }
            .map { GuildId(it[InvitationTable.guildId]) }
            .toList()

    fun hasInvitation(userId: UserId, guildId: GuildId, transaction: Transaction): Boolean =
        database.with(transaction).select(InvitationTable)
            .where { and(InvitationTable.userId eq userId.value, InvitationTable.guildId eq guildId.value) }
            .exists()

    fun createInvitation(userId: UserId, guildId: GuildId, transaction: Transaction) {
        database.with(transaction).insert(InvitationTable)
            .values(Invitation(userId = userId.value, guildId = guildId.value))
            .execute()
    }

    fun deleteInvitation(userId: UserId, guildId: GuildId, transaction: Transaction): Boolean =
        database.with(transaction).delete(InvitationTable)
            .where { and(InvitationTable.userId eq userId.value, InvitationTable.guildId eq guildId.value) }
            .execute() > 0

    fun deleteInvitations(userId: UserId, transaction: Transaction) {
        database.with(transaction).delete(InvitationTable)
            .where { InvitationTable.userId eq userId.value }
            .execute()
    }

    fun deleteInvitations(guildId: GuildId, transaction: Transaction) {
        database.with(transaction).delete(InvitationTable)
            .where { InvitationTable.guildId eq guildId.value }
            .execute()
    }

}
