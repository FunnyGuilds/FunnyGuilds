package net.dzikoysk.funnyguilds.guild.model

import com.dzikoysk.sqiffy.SqiffyDatabase
import com.dzikoysk.sqiffy.definition.DataType.UUID_TYPE
import com.dzikoysk.sqiffy.definition.DataType.VARCHAR
import com.dzikoysk.sqiffy.definition.Definition
import com.dzikoysk.sqiffy.definition.DefinitionVersion
import com.dzikoysk.sqiffy.definition.Property
import com.dzikoysk.sqiffy.dsl.Row
import com.dzikoysk.sqiffy.dsl.and
import com.dzikoysk.sqiffy.dsl.eq
import com.dzikoysk.sqiffy.transaction.NoTransaction
import com.dzikoysk.sqiffy.transaction.Transaction
import net.dzikoysk.funnyguilds.FunnyGuildsVersion.V_6_0_0
import net.dzikoysk.funnyguilds.user.model.UserId
import net.dzikoysk.funnyguilds.user.model.UserTable

enum class MembershipRole {
    OWNER,
    DEPUTY,
    MEMBER
}

@Definition([
    DefinitionVersion(
        version = V_6_0_0,
        name = "guild_memberships",
        properties = [
            Property(name = "guildId", type = UUID_TYPE),
            Property(name = "userId", type = UUID_TYPE),
            Property(name = "role", type = VARCHAR, details = "16", mappedTo = MembershipRole::class),
        ]
    )
])
object MembershipDefinition

data class GuildMember(val name: String, val role: MembershipRole)

interface MembershipRepository {

    fun findGuildIds(): Map<UserId, GuildId>

    fun createMembership(
        guildId: GuildId,
        userId: UserId,
        role: MembershipRole,
        transaction: Transaction
    ): Membership

    fun findMembershipByUser(userId: UserId, transaction: Transaction = NoTransaction): Membership?

    fun findMembers(guildId: GuildId): List<GuildMember>

    fun updateRole(membership: Membership, role: MembershipRole, transaction: Transaction)

    fun deleteMembership(membership: Membership, transaction: Transaction)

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

    override fun findGuildIds(): Map<UserId, GuildId> =
        database.select(MembershipTable)
            .slice(MembershipTable.userId, MembershipTable.guildId)
            .map { UserId(it[MembershipTable.userId]) to GuildId(it[MembershipTable.guildId]) }
            .toMap()

    override fun findMembers(guildId: GuildId): List<GuildMember> =
        database.select(MembershipTable)
            .innerJoin(MembershipTable.userId, UserTable.id)
            .slice(UserTable.name, MembershipTable.role)
            .where { MembershipTable.guildId eq guildId.value }
            .map { GuildMember(it[UserTable.name], it[MembershipTable.role]) }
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

}
