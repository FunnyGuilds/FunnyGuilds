package net.dzikoysk.funnyguilds.region

import com.dzikoysk.sqiffy.definition.DataType.INT
import com.dzikoysk.sqiffy.definition.DataType.UUID_TYPE
import com.dzikoysk.sqiffy.definition.Definition
import com.dzikoysk.sqiffy.definition.DefinitionVersion
import com.dzikoysk.sqiffy.definition.Property
import net.dzikoysk.funnyguilds.FunnyGuildsVersion.V_6_0_0
import net.dzikoysk.funnyguilds.server.entity.BlockPosition

@Definition(
    infrastructurePackage = "net.dzikoysk.funnyguilds.region._infra",
    versions = [
        DefinitionVersion(
            version = V_6_0_0,
            name = "guild_regions",
            properties = [
                Property(name = "guildId", type = UUID_TYPE),
                Property(name = "worldId", type = UUID_TYPE),
                Property(name = "minX", type = INT),
                Property(name = "maxX", type = INT),
                Property(name = "minZ", type = INT),
                Property(name = "maxZ", type = INT),
            ]
        )
    ]
)
internal object RegionDefinition

internal operator fun Region.contains(position: BlockPosition): Boolean =
    worldId == position.worldId && position.x in minX..maxX && position.z in minZ..maxZ
