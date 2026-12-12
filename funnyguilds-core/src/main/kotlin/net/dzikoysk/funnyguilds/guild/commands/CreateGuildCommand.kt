package net.dzikoysk.funnyguilds.guild.commands

import net.dzikoysk.funnyguilds.guild.GuildName
import net.dzikoysk.funnyguilds.guild.GuildService
import net.dzikoysk.funnyguilds.server.command.FunnyCommandEntry
import net.dzikoysk.funnyguilds.server.command.FunnyCommandFactory
import net.dzikoysk.funnyguilds.user.UserId.Companion.toUserId

internal class CreateGuildCommand(
    private val guildService: GuildService,
    private val players: GuildCommandPlayers
) : FunnyCommandFactory {

    override fun create(): FunnyCommandEntry =
        guildCommand(players, "create {name}", "zaloz") { player ->
            GuildName.parse(getArgument("name"))
                .flatMap { name -> guildService.createGuild(name, player.toUserId(), player.position) }
                .map { guild -> "Created guild ${guild.name}!" }
        }

}
