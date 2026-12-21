package net.dzikoysk.funnyguilds.region

import com.dzikoysk.sqiffy.transaction.TransactionManager
import net.dzikoysk.funnyguilds.FunnyComponent
import net.dzikoysk.funnyguilds.guild.event.GuildCreateEvent
import net.dzikoysk.funnyguilds.guild.event.GuildDeleteEvent
import net.dzikoysk.funnyguilds.region.model.Region
import net.dzikoysk.funnyguilds.region.model.RegionRepository
import net.dzikoysk.funnyguilds.server.entity.BlockPosition

class RegionService(
    private val regionRepository: RegionRepository,
    private val transactionManager: TransactionManager,
    private val radius: Int
) : FunnyComponent {

    private val regions = regionRepository.findRegions().associateBy { it.guildId }.toMutableMap()

    fun getRegion(position: BlockPosition): Region? =
        regions.values.firstOrNull {
            it.worldId == position.worldId && position.x in it.minX..it.maxX && position.z in it.minZ..it.maxZ
        }

    internal fun onGuildCreate(event: GuildCreateEvent) {
        if (event.cancelled) {
            return
        }

        val position = event.position
        val region = Region(
            guildId = event.guild.id,
            worldId = position.worldId,
            minX = position.x - radius,
            maxX = position.x + radius,
            minZ = position.z - radius,
            maxZ = position.z + radius
        )

        // Jdbi joins the guild creation transaction while listeners run on the same thread.
        transactionManager.transaction { transaction ->
            if (regionRepository.overlaps(region, transaction)) {
                event.cancelled = true
                event.cancellationMessage = "That region overlaps another guild's region."
                return@transaction
            }

            regionRepository.createRegion(region, transaction)
            event.onCommit { regions[region.guildId] = region }
        }
    }

    internal fun onGuildDelete(event: GuildDeleteEvent) {
        event.onCommit { regions.remove(event.guild.id) }
    }

}
