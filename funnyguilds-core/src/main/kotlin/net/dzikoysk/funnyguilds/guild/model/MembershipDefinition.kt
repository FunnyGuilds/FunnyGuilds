package net.dzikoysk.funnyguilds.guild.model

import com.dzikoysk.sqiffy.SqiffyDatabase
import com.dzikoysk.sqiffy.definition.Constraint
import com.dzikoysk.sqiffy.definition.ConstraintType.FOREIGN_KEY
import com.dzikoysk.sqiffy.definition.ConstraintType.PRIMARY_KEY
import com.dzikoysk.sqiffy.definition.DataType.UUID_TYPE
import com.dzikoysk.sqiffy.definition.DataType.VARCHAR
import com.dzikoysk.sqiffy.definition.Definition
import com.dzikoysk.sqiffy.definition.DefinitionVersion
import com.dzikoysk.sqiffy.definition.Index
import com.dzikoysk.sqiffy.definition.IndexType.INDEX
import com.dzikoysk.sqiffy.definition.Property
import com.dzikoysk.sqiffy.dsl.Row
import com.dzikoysk.sqiffy.dsl.and
import com.dzikoysk.sqiffy.dsl.eq
import com.dzikoysk.sqiffy.transaction.NoTransaction
import com.dzikoysk.sqiffy.transaction.Transaction
import net.dzikoysk.funnyguilds.FunnyGuildsVersion.V_5_0_0
import net.dzikoysk.funnyguilds.FunnyGuildsVersion.V_6_0_0
import net.dzikoysk.funnyguilds.user.model.UserDefinition
import net.dzikoysk.funnyguilds.user.model.UserId

enum class MembershipRole {
    OWNER,
    DEPUTY,
    MEMBER
}

@Definition([
    DefinitionVersion(
        version = V_5_0_0,
        name = "guild_memberships",
        properties = [
            Property(name = "guildId", type = UUID_TYPE),
            Property(name = "userId", type = UUID_TYPE),
            Property(name = "role", type = VARCHAR, details = "16", mappedTo = MembershipRole::class),
        ],
        constraints = [
            Constraint(type = FOREIGN_KEY, on = ["guildId"], name = "fk_guild_memberships_guildId", referenced = GuildDefinition::class, references = "id"),
            Constraint(type = FOREIGN_KEY, on = ["userId"], name = "fk_guild_memberships_userId", referenced = UserDefinition::class, references = "id")
        ]
    ),
    DefinitionVersion(
        version = V_6_0_0,
        constraints = [Constraint(type = PRIMARY_KEY, on = ["userId"], name = "pk_guild_memberships_userId")],
        indices = [Index(type = INDEX, name = "idx_guild_memberships_guildId", columns = ["guildId"])]
    )
])
object MembershipDefinition

interface MembershipRepository {

    fun createMembership(
        guildId: GuildId,
        userId: UserId,
        role: MembershipRole,
        transaction: Transaction = NoTransaction
    ): Membership

    fun findMembershipByUser(userId: UserId, transaction: Transaction = NoTransaction): Membership?

    fun findMembershipsByGuild(guildId: GuildId, transaction: Transaction = NoTransaction): List<Membership>

    fun updateRole(membership: Membership, role: MembershipRole, transaction: Transaction)

    fun deleteMembership(membership: Membership, transaction: Transaction = NoTransaction)

    fun deleteMemberships(guildId: GuildId, transaction: Transaction)

}

class SqlMembershipRepository(private val database: SqiffyDatabase<*>) : MembershipRepository {

    override fun createMembership(guildId: GuildId, userId: UserId, role: MembershipRole, transaction: Transaction): Membership {
        val membership = Membership(guildId = guildId.value, userId = userId.value, role = role)
        database.with(transaction)
            .insert(MembershipTable)
            .values(membership)
            .execute()
        return membership
    }

    override fun findMembershipByUser(userId: UserId, transaction: Transaction): Membership? =
        database.with(transaction).select(MembershipTable)
            .where { MembershipTable.userId eq userId.value }
            .map(Row::toMembership)
            .firstOrNull()

    override fun findMembershipsByGuild(guildId: GuildId, transaction: Transaction): List<Membership> =
        database.with(transaction).select(MembershipTable)
            .where { MembershipTable.guildId eq guildId.value }
            .map(Row::toMembership)
            .toList()

    override fun updateRole(membership: Membership, role: MembershipRole, transaction: Transaction) {
        database.with(transaction).update(MembershipTable) { it[MembershipTable.role] = role }
            .where { MembershipTable.userId eq membership.userId }
            .execute()
    }

    override fun deleteMembership(membership: Membership, transaction: Transaction) {
        database.with(transaction).delete(MembershipTable)
            .where {
                and(
                    MembershipTable.guildId eq membership.guildId,
                    MembershipTable.userId eq membership.userId
                )
            }
            .execute()
    }

    override fun deleteMemberships(guildId: GuildId, transaction: Transaction) {
        database.with(transaction).delete(MembershipTable)
            .where { MembershipTable.guildId eq guildId.value }
            .execute()
    }

}
