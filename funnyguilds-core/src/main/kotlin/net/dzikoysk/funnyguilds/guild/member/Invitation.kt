package net.dzikoysk.funnyguilds.guild.member

import com.dzikoysk.sqiffy.definition.DataType.UUID_TYPE
import com.dzikoysk.sqiffy.definition.Definition
import com.dzikoysk.sqiffy.definition.DefinitionVersion
import com.dzikoysk.sqiffy.definition.Property
import net.dzikoysk.funnyguilds.FunnyGuildsVersion.V_6_0_0
import net.dzikoysk.funnyguilds.guild.Guild

@Definition(
    infrastructurePackage = "net.dzikoysk.funnyguilds.guild.member._infra",
    versions = [
        DefinitionVersion(
            version = V_6_0_0,
            name = "guild_invitations",
            properties = [
                Property(name = "userId", type = UUID_TYPE),
                Property(name = "guildId", type = UUID_TYPE),
            ]
        )
    ]
)
internal object InvitationDefinition

data class InvitationChange(val guild: Guild, val invited: Boolean)
