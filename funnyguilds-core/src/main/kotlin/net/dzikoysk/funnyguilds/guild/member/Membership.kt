package net.dzikoysk.funnyguilds.guild.member

import com.dzikoysk.sqiffy.definition.DataType.UUID_TYPE
import com.dzikoysk.sqiffy.definition.DataType.VARCHAR
import com.dzikoysk.sqiffy.definition.Definition
import com.dzikoysk.sqiffy.definition.DefinitionVersion
import com.dzikoysk.sqiffy.definition.Property
import net.dzikoysk.funnyguilds.FunnyGuildsVersion.V_6_0_0

@Definition(
    infrastructurePackage = "net.dzikoysk.funnyguilds.guild.member._infra",
    versions = [
        DefinitionVersion(
            version = V_6_0_0,
            name = "guild_memberships",
            properties = [
                Property(name = "guildId", type = UUID_TYPE),
                Property(name = "userId", type = UUID_TYPE),
                Property(name = "role", type = VARCHAR, details = "16", mappedTo = MembershipRole::class),
            ]
        )
    ]
)
internal object MembershipDefinition

enum class MembershipRole {
    OWNER,
    DEPUTY,
    MEMBER;

    internal fun canManageMembers(): Boolean =
        this == OWNER || this == DEPUTY

    internal fun canKick(target: MembershipRole): Boolean =
        when (this) {
            OWNER -> target != OWNER
            DEPUTY -> target == MEMBER
            MEMBER -> false
        }

}

data class GuildMember(val name: String, val role: MembershipRole)
