package net.dzikoysk.funnyguilds.user

import com.dzikoysk.sqiffy.definition.DataType.TEXT
import com.dzikoysk.sqiffy.definition.DataType.UUID_TYPE
import com.dzikoysk.sqiffy.definition.DataType.VARCHAR
import com.dzikoysk.sqiffy.definition.Definition
import com.dzikoysk.sqiffy.definition.DefinitionVersion
import com.dzikoysk.sqiffy.definition.Property
import net.dzikoysk.funnyguilds.FunnyGuildsVersion.V_6_0_0
import net.dzikoysk.funnyguilds.server.entity.FunnyPlayer
import java.util.UUID

@Definition(
    infrastructurePackage = "net.dzikoysk.funnyguilds.user._infra",
    versions = [
        DefinitionVersion(
            version = V_6_0_0,
            name = "users",
            properties = [
                Property(name = "id", type = UUID_TYPE),
                Property(name = "name", type = VARCHAR, details = "48"),
                Property(name = "nameKey", type = TEXT),
            ]
        )
    ]
)
internal object UserDefinition

@JvmInline
value class UserId(val value: UUID) {

    companion object {
        fun FunnyPlayer.toUserId(): UserId =
            UserId(uniqueId)
    }

}

internal fun userNameKey(name: String): String =
    name.lowercase()
