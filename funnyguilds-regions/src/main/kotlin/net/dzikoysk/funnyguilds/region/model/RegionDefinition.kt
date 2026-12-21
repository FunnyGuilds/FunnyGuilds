package net.dzikoysk.funnyguilds.region.model

import com.dzikoysk.sqiffy.SqiffyDatabase
import com.dzikoysk.sqiffy.definition.DataType.INT
import com.dzikoysk.sqiffy.definition.DataType.UUID_TYPE
import com.dzikoysk.sqiffy.definition.Definition
import com.dzikoysk.sqiffy.definition.DefinitionVersion
import com.dzikoysk.sqiffy.definition.Property
import com.dzikoysk.sqiffy.dsl.Row
import com.dzikoysk.sqiffy.dsl.and
import com.dzikoysk.sqiffy.dsl.eq
import com.dzikoysk.sqiffy.dsl.greaterThanOrEq
import com.dzikoysk.sqiffy.dsl.lessThanOrEq
import com.dzikoysk.sqiffy.transaction.Transaction
import net.dzikoysk.funnyguilds.FunnyGuildsVersion.V_6_0_0

@Definition([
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
])
object RegionDefinition

interface RegionRepository {

    fun findRegions(): List<Region>

    fun overlaps(region: Region, transaction: Transaction): Boolean

    fun createRegion(region: Region, transaction: Transaction)

}

class SqlRegionRepository(private val database: SqiffyDatabase<*>) : RegionRepository {

    override fun findRegions(): List<Region> =
        database.select(RegionTable)
            .map(Row::toRegion)
            .toList()

    override fun overlaps(region: Region, transaction: Transaction): Boolean =
        database.with(transaction).select(RegionTable)
            .where {
                and(
                    RegionTable.worldId eq region.worldId,
                    RegionTable.minX lessThanOrEq region.maxX,
                    RegionTable.maxX greaterThanOrEq region.minX,
                    RegionTable.minZ lessThanOrEq region.maxZ,
                    RegionTable.maxZ greaterThanOrEq region.minZ
                )
            }
            .exists()

    override fun createRegion(region: Region, transaction: Transaction) {
        database.with(transaction).insert(RegionTable).values(region).execute()
    }

}
