package net.dzikoysk.funnyguilds.region

import net.dzikoysk.funnyguilds.FunnyGuilds
import net.dzikoysk.funnyguilds.FunnyModule
import net.dzikoysk.funnyguilds.InitContext
import net.dzikoysk.funnyguilds.guild.GuildService
import net.dzikoysk.funnyguilds.guild.event.GuildCreateEvent
import net.dzikoysk.funnyguilds.guild.event.GuildDeleteEvent
import net.dzikoysk.funnyguilds.guild.model.GuildId
import net.dzikoysk.funnyguilds.region.model.RegionDefinition
import net.dzikoysk.funnyguilds.region.model.SqlRegionRepository
import net.dzikoysk.funnyguilds.server.ServerContext
import net.dzikoysk.funnyguilds.server.event.FunnyBlockChangeEvent
import net.dzikoysk.funnyguilds.server.event.FunnyEventPriority.NORMAL
import net.dzikoysk.funnyguilds.server.registerListener
import net.dzikoysk.funnyguilds.user.model.UserId.Companion.toUserId

data class RegionsConfig(val enabled: Boolean = false, val radius: Int = 50) {
    init {
        require(radius in 1..30_000_000) { "Region radius must be between 1 and 30000000 blocks." }
    }
}

class RegionsModule(private val config: RegionsConfig = RegionsConfig()) : FunnyModule {

    override fun onLoad(initContext: InitContext) {
        initContext.definitions.add(RegionDefinition)
    }

    override fun onEnable(context: ServerContext, funnyGuilds: FunnyGuilds) {
        val regionService = RegionService(SqlRegionRepository(funnyGuilds.database), config.radius)
        funnyGuilds.registerComponent(regionService)

        context.registerListener(NORMAL) { event: GuildDeleteEvent ->
            regionService.deleteRegion(GuildId(event.guild.id), event.transaction)
        }

        if (!config.enabled) {
            return
        }

        val guildService = funnyGuilds.getComponent<GuildService>()
        context.registerListener(NORMAL) { event: GuildCreateEvent ->
            if (!event.cancelled) {
                regionService.createRegion(event)
            }
        }
        context.registerListener(NORMAL) { event: FunnyBlockChangeEvent ->
            if (event.cancelled) {
                return@registerListener
            }
            val region = regionService.getRegion(event.position) ?: return@registerListener
            event.cancelled = guildService.getGuildId(event.player.toUserId())?.value != region.guildId
        }
    }

}
