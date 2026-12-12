package net.dzikoysk.funnyguilds.guild.commands

import net.dzikoysk.funnyguilds.guild.GuildError
import net.dzikoysk.funnyguilds.server.ServerContext
import net.dzikoysk.funnyguilds.server.entity.FunnyPlayer
import net.dzikoysk.funnyguilds.user.UserId
import net.dzikoysk.funnyguilds.user.UserId.Companion.toUserId
import net.dzikoysk.funnyguilds.user.UserService
import panda.std.Result
import panda.std.asError
import panda.std.asSuccess

internal class GuildCommandPlayers(
    private val userService: UserService,
    private val server: ServerContext
) {

    fun hasProfile(player: FunnyPlayer): Boolean =
        userService.getUser(player.toUserId()) != null

    fun findTarget(name: String): Result<Target, GuildError> {
        val online = server.findOnlinePlayer(name)
        if (online != null) {
            val user = userService.getUser(online.toUserId())
                ?: return GuildError.MissingProfile(name).asError()
            return Target(UserId(user.id), user.name, online).asSuccess()
        }

        val matches = userService.getUsersByName(name)
        return when (matches.size) {
            0 -> GuildError.PlayerNotFound(name).asError()
            1 -> matches.single().let { Target(UserId(it.id), it.name, null).asSuccess() }
            else -> GuildError.AmbiguousPlayer(name).asError()
        }
    }

    data class Target(val id: UserId, val name: String, val online: FunnyPlayer?)

}
