package net.dzikoysk.funnyguilds.region

import com.dzikoysk.sqiffy.transaction.Transaction
import net.dzikoysk.funnyguilds.FunnyComponent
import net.dzikoysk.funnyguilds.guild.event.GuildCreateEvent
import net.dzikoysk.funnyguilds.guild.model.GuildId
import net.dzikoysk.funnyguilds.region.model.Region
import net.dzikoysk.funnyguilds.region.model.SqlRegionRepository
import net.dzikoysk.funnyguilds.server.entity.BlockPosition

class RegionService(
    private val regionRepository: SqlRegionRepository,
    private val radius: Int
) : FunnyComponent {

    fun getRegion(position: BlockPosition): Region? =
        regionRepository.findRegion(position)

    fun createRegion(event: GuildCreateEvent) {
        val position = event.position
        val region = Region(
            guildId = event.guild.id,
            worldId = position.worldId,
            minX = position.x - radius,
            maxX = position.x + radius,
            minZ = position.z - radius,
            maxZ = position.z + radius
        )
        if (regionRepository.overlaps(region, event.transaction)) {
            event.cancelled = true
            event.cancellationMessage = "That region overlaps another guild's region."
            return
        }
        regionRepository.createRegion(region, event.transaction)
    }

    fun deleteRegion(guildId: GuildId, transaction: Transaction) {
        regionRepository.deleteRegion(guildId, transaction)
    }

}
