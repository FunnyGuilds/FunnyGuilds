package net.dzikoysk.funnyguilds.guild.commands

import net.dzikoysk.funnyguilds.guild.GuildException
import net.dzikoysk.funnyguilds.server.ServerContext
import net.dzikoysk.funnyguilds.server.entity.FunnyPlayer
import net.dzikoysk.funnyguilds.user.UserService
import net.dzikoysk.funnyguilds.user.model.UserId
import net.dzikoysk.funnyguilds.user.model.UserId.Companion.toUserId

internal class GuildCommandPlayers(
    private val userService: UserService,
    private val server: ServerContext
) {

    fun hasProfile(player: FunnyPlayer): Boolean =
        userService.getUser(player.toUserId()) != null

    fun requireTarget(name: String): Target {
        val online = server.findOnlinePlayer(name)
        if (online != null) {
            val user = userService.getUser(online.toUserId()) ?: throw GuildException("Player $name has no profile.")
            return Target(UserId(user.id), user.name, online)
        }

        val matches = userService.getUsersByName(name)
        return when (matches.size) {
            0 -> throw GuildException("Player $name was not found.")
            1 -> matches.single().let { Target(UserId(it.id), it.name, null) }
            else -> throw GuildException("Multiple offline profiles match $name. Ask the player to join the server.")
        }
    }

    data class Target(val id: UserId, val name: String, val online: FunnyPlayer?)

}
