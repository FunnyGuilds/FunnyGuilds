package net.dzikoysk.funnyguilds.guild.commands

import net.dzikoysk.funnyguilds.guild.MembersService
import net.dzikoysk.funnyguilds.server.command.FunnyCommandEntry
import net.dzikoysk.funnyguilds.server.command.FunnyCommandFactory
import net.dzikoysk.funnyguilds.user.model.UserId.Companion.toUserId

internal class LeaveGuildCommand(
    private val membersService: MembersService,
    private val players: GuildCommandPlayers
) : FunnyCommandFactory {

    override fun create(): FunnyCommandEntry =
        guildCommand(players, "leave", "opusc") { player ->
            val guild = membersService.leave(player.toUserId())
            sendMessage("Left ${guild.name}.")
        }

}
