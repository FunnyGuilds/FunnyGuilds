package net.dzikoysk.funnyguilds.user

import net.dzikoysk.funnyguilds.FunnyGuilds
import net.dzikoysk.funnyguilds.FunnyModule
import net.dzikoysk.funnyguilds.InitContext
import net.dzikoysk.funnyguilds.server.ServerContext
import net.dzikoysk.funnyguilds.server.event.FunnyEventPriority.NORMAL
import net.dzikoysk.funnyguilds.server.event.FunnyJoinEvent
import net.dzikoysk.funnyguilds.server.registerListener
import net.dzikoysk.funnyguilds.user.model.SqlUserRepository
import net.dzikoysk.funnyguilds.user.model.UserId.Companion.toUserId

class UserModule : FunnyModule {

    override fun onLoad(initContext: InitContext) {
        initContext.migrations.add("migrations/users/index.txt")
    }

    override fun onEnable(context: ServerContext, funnyGuilds: FunnyGuilds) {
        val userService = UserService(
            userRepository = SqlUserRepository(funnyGuilds.database)
        )

        funnyGuilds.registerComponent(userService)

        context.registerListener(NORMAL) { event: FunnyJoinEvent ->
            val player = event.player
            userService.syncProfile(player.toUserId(), player.name)
        }
    }

}
