package net.dzikoysk.funnyguilds.guild.commands

import net.dzikoysk.funnyguilds.guild.GuildService
import net.dzikoysk.funnyguilds.server.command.FunnyCommandEntry
import net.dzikoysk.funnyguilds.server.command.FunnyCommandFactory
import net.dzikoysk.funnyguilds.user.model.UserId.Companion.toUserId

internal class DeleteGuildCommand(
    private val guildService: GuildService,
    private val players: GuildCommandPlayers
) : FunnyCommandFactory {

    override fun create(): FunnyCommandEntry =
        guildCommand(players, "delete [confirm]", "usun") { player ->
            if (getArgumentOrNull("confirm") != "confirm") {
                sendMessage("Use /delete confirm to delete your guild.")
                return@guildCommand
            }

            val guild = guildService.deleteGuild(player.toUserId())
            sendMessage("Deleted guild ${guild.name}.")
        }

}
