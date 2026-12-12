package net.dzikoysk.funnyguilds.guild

import com.dzikoysk.sqiffy.definition.DataType.TEXT
import com.dzikoysk.sqiffy.definition.DataType.UUID_TYPE
import com.dzikoysk.sqiffy.definition.DataType.VARCHAR
import com.dzikoysk.sqiffy.definition.Definition
import com.dzikoysk.sqiffy.definition.DefinitionVersion
import com.dzikoysk.sqiffy.definition.Property
import net.dzikoysk.funnyguilds.FunnyGuildsVersion.V_6_0_0
import panda.std.Result
import panda.std.asError
import panda.std.asSuccess
import java.util.UUID

internal const val MAX_GUILD_NAME_LENGTH = 64

@Definition(
    infrastructurePackage = "net.dzikoysk.funnyguilds.guild._infra",
    versions = [
        DefinitionVersion(
            version = V_6_0_0,
            name = "guilds",
            properties = [
                Property(name = "id", type = UUID_TYPE),
                Property(name = "name", type = VARCHAR, details = "64"),
                Property(name = "nameKey", type = TEXT),
            ]
        )
    ]
)
internal object GuildDefinition

@JvmInline
value class GuildId(val value: UUID)

@JvmInline
value class GuildName private constructor(val value: String) {

    val key: String
        get() = value.lowercase()

    companion object {
        fun parse(value: String): Result<GuildName, GuildError> =
            if (value.isBlank() || value.length > MAX_GUILD_NAME_LENGTH) {
                GuildError.InvalidName.asError()
            } else {
                GuildName(value).asSuccess()
            }
    }

}
