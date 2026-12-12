package net.dzikoysk.funnyguilds.region

import com.dzikoysk.sqiffy.transaction.TransactionManager
import net.dzikoysk.funnyguilds.FunnyComponent
import net.dzikoysk.funnyguilds.data.afterCommit
import net.dzikoysk.funnyguilds.guild.GuildId
import net.dzikoysk.funnyguilds.server.entity.BlockPosition

class RegionService internal constructor(
    private val regionRepository: RegionRepository,
    private val transactionManager: TransactionManager,
    private val radius: Int
) : FunnyComponent {

    private val regions = regionRepository.findRegions().associateBy { it.guildId }.toMutableMap()

    fun getRegion(position: BlockPosition): Region? =
        regions.values.firstOrNull { position in it }

    internal fun createRegion(guildId: GuildId, position: BlockPosition): Boolean {
        val region = Region(
            guildId = guildId.value,
            worldId = position.worldId,
            minX = position.x - radius,
            maxX = position.x + radius,
            minZ = position.z - radius,
            maxZ = position.z + radius
        )

        // Jdbi joins the guild creation transaction while listeners run on the same thread.
        return transactionManager.transaction { transaction ->
            if (regionRepository.overlaps(region, transaction)) {
                return@transaction false
            }

            regionRepository.save(region, transaction)
            transaction.afterCommit { regions[region.guildId] = region }
            true
        }
    }

    internal fun evictRegion(guildId: GuildId) {
        regions.remove(guildId.value)
    }

}
