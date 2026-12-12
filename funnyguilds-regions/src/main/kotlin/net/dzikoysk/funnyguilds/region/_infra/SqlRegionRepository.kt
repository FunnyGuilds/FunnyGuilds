package net.dzikoysk.funnyguilds.region._infra

import com.dzikoysk.sqiffy.SqiffyDatabase
import com.dzikoysk.sqiffy.dsl.and
import com.dzikoysk.sqiffy.dsl.eq
import com.dzikoysk.sqiffy.dsl.greaterThanOrEq
import com.dzikoysk.sqiffy.dsl.lessThanOrEq
import com.dzikoysk.sqiffy.transaction.Transaction
import net.dzikoysk.funnyguilds.region.Region
import net.dzikoysk.funnyguilds.region.RegionRepository
import net.dzikoysk.funnyguilds.region.toRegion

internal class SqlRegionRepository(private val database: SqiffyDatabase<*>) : RegionRepository {

    override fun findRegions(): List<Region> =
        database
            .select(RegionTable)
            .map { it.toRegion() }
            .toList()

    override fun overlaps(region: Region, transaction: Transaction): Boolean =
        database(transaction)
            .select(RegionTable)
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

    override fun save(region: Region, transaction: Transaction) {
        database(transaction)
            .insert(RegionTable)
            .values(region)
            .execute()
    }

}
