package net.dzikoysk.funnyguilds.guild.commands

import net.dzikoysk.funnyguilds.guild.GuildService
import net.dzikoysk.funnyguilds.guild.model.GuildName
import net.dzikoysk.funnyguilds.server.command.FunnyCommandEntry
import net.dzikoysk.funnyguilds.server.command.FunnyCommandFactory
import net.dzikoysk.funnyguilds.user.model.UserId.Companion.toUserId

internal class CreateGuildCommand(
    private val guildService: GuildService,
    private val players: GuildCommandPlayers
) : FunnyCommandFactory {

    override fun create(): FunnyCommandEntry =
        guildCommand(players, "create {name}", "zaloz") { player ->
            val guild = guildService.createGuild(GuildName(getArgument("name")), player.toUserId(), player.position)
            sendMessage("Created guild ${guild.name}!")
        }

}
