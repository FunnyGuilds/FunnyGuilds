package net.dzikoysk.funnyguilds.region

import net.dzikoysk.funnyguilds.FunnyGuilds
import net.dzikoysk.funnyguilds.FunnyModule
import net.dzikoysk.funnyguilds.InitContext
import net.dzikoysk.funnyguilds.guild.MembersService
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
        initContext.migrations.add("migrations/regions/index.txt")
    }

    override fun onEnable(context: ServerContext, funnyGuilds: FunnyGuilds) {
        if (!config.enabled) {
            return
        }

        val regionService = RegionService(
            regionRepository = SqlRegionRepository(funnyGuilds.database),
            transactionManager = funnyGuilds.database,
            radius = config.radius
        )
        funnyGuilds.registerComponent(regionService)

        context.registerListener(NORMAL, regionService::onGuildCreate)
        context.registerListener(NORMAL, regionService::onGuildDelete)

        val membersService = funnyGuilds.getComponent<MembersService>()
        context.registerListener(NORMAL) { event: FunnyBlockChangeEvent ->
            if (event.cancelled) {
                return@registerListener
            }
            val region = regionService.getRegion(event.position) ?: return@registerListener
            event.cancelled = membersService.getGuildId(event.player.toUserId())?.value != region.guildId
        }
    }

}
