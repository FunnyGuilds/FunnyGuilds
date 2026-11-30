package net.dzikoysk.funnyguilds.region.model

import com.dzikoysk.sqiffy.SqiffyDatabase
import com.dzikoysk.sqiffy.definition.Constraint
import com.dzikoysk.sqiffy.definition.ConstraintType.PRIMARY_KEY
import com.dzikoysk.sqiffy.definition.DataType.INT
import com.dzikoysk.sqiffy.definition.DataType.UUID_TYPE
import com.dzikoysk.sqiffy.definition.Definition
import com.dzikoysk.sqiffy.definition.DefinitionVersion
import com.dzikoysk.sqiffy.definition.Index
import com.dzikoysk.sqiffy.definition.IndexType.INDEX
import com.dzikoysk.sqiffy.definition.Property
import com.dzikoysk.sqiffy.dsl.Row
import com.dzikoysk.sqiffy.dsl.and
import com.dzikoysk.sqiffy.dsl.eq
import com.dzikoysk.sqiffy.dsl.greaterThanOrEq
import com.dzikoysk.sqiffy.dsl.lessThanOrEq
import com.dzikoysk.sqiffy.transaction.Transaction
import net.dzikoysk.funnyguilds.FunnyGuildsVersion.V_6_0_0
import net.dzikoysk.funnyguilds.guild.model.GuildId
import net.dzikoysk.funnyguilds.server.entity.BlockPosition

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
        ],
        constraints = [Constraint(type = PRIMARY_KEY, on = ["guildId"], name = "pk_guild_regions_guildId")],
        indices = [Index(type = INDEX, name = "idx_guild_regions_world_x", columns = ["worldId", "minX", "maxX"])]
    )
])
object RegionDefinition

class SqlRegionRepository(private val database: SqiffyDatabase<*>) {

    fun findRegion(position: BlockPosition): Region? =
        database.select(RegionTable)
            .where {
                and(
                    RegionTable.worldId eq position.worldId,
                    RegionTable.minX lessThanOrEq position.x,
                    RegionTable.maxX greaterThanOrEq position.x,
                    RegionTable.minZ lessThanOrEq position.z,
                    RegionTable.maxZ greaterThanOrEq position.z
                )
            }
            .limit(1)
            .map(Row::toRegion)
            .firstOrNull()

    fun overlaps(region: Region, transaction: Transaction): Boolean =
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

    fun createRegion(region: Region, transaction: Transaction) {
        database.with(transaction).insert(RegionTable).values(region).execute()
    }

    fun deleteRegion(guildId: GuildId, transaction: Transaction) {
        database.with(transaction).delete(RegionTable)
            .where { RegionTable.guildId eq guildId.value }
            .execute()
    }

}
