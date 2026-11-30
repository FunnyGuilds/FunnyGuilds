package net.dzikoysk.funnyguilds.guild.commands

import net.dzikoysk.funnyguilds.guild.GuildService
import net.dzikoysk.funnyguilds.guild.model.GuildName
import net.dzikoysk.funnyguilds.server.command.FunnyCommandEntry
import net.dzikoysk.funnyguilds.server.command.FunnyCommandFactory
import net.dzikoysk.funnyguilds.user.UserService
import net.dzikoysk.funnyguilds.user.model.UserId.Companion.toUserId

const val CREATE_GUILD_PERMISSION = "funnyguilds.commands.create"

class CreateGuildCommand(
    private val commandName: String = "create",
    private val guildService: GuildService,
    private val userService: UserService
) : FunnyCommandFactory {

    override fun create(): FunnyCommandEntry =
        guildCommand("$commandName {name}", userService, CREATE_GUILD_PERMISSION, listOf("zaloz")) { player ->
            val guild = guildService.createGuild(GuildName(getArgument("name")), player.toUserId(), player.position)
            sendMessage("Created guild ${guild.name}!")
        }

}
