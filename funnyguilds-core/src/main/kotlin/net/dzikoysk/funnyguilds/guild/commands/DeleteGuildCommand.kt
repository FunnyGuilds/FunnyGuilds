package net.dzikoysk.funnyguilds.guild.commands

import net.dzikoysk.funnyguilds.guild.GuildService
import net.dzikoysk.funnyguilds.server.command.FunnyCommandEntry
import net.dzikoysk.funnyguilds.server.command.FunnyCommandFactory
import net.dzikoysk.funnyguilds.user.UserId.Companion.toUserId
import panda.std.asSuccess

internal class DeleteGuildCommand(
    private val guildService: GuildService,
    private val players: GuildCommandPlayers
) : FunnyCommandFactory {

    override fun create(): FunnyCommandEntry =
        guildCommand(players, "delete [confirm]", "usun") { player ->
            if (getArgumentOrNull("confirm") != "confirm") {
                return@guildCommand "Use /delete confirm to delete your guild.".asSuccess()
            }

            guildService.deleteGuild(player.toUserId())
                .map { guild -> "Deleted guild ${guild.name}." }
        }

}
