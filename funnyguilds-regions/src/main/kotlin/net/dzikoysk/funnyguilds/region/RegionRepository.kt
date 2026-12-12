package net.dzikoysk.funnyguilds.region

import com.dzikoysk.sqiffy.transaction.Transaction

internal interface RegionRepository {

    fun findRegions(): List<Region>

    fun overlaps(region: Region, transaction: Transaction): Boolean

    fun save(region: Region, transaction: Transaction)

}
