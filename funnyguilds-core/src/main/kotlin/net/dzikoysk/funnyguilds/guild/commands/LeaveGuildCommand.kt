package net.dzikoysk.funnyguilds.guild.commands

import net.dzikoysk.funnyguilds.guild.member.MembersService
import net.dzikoysk.funnyguilds.server.command.FunnyCommandEntry
import net.dzikoysk.funnyguilds.server.command.FunnyCommandFactory
import net.dzikoysk.funnyguilds.user.UserId.Companion.toUserId

internal class LeaveGuildCommand(
    private val membersService: MembersService,
    private val players: GuildCommandPlayers
) : FunnyCommandFactory {

    override fun create(): FunnyCommandEntry =
        guildCommand(players, "leave", "opusc") { player ->
            membersService.leave(player.toUserId())
                .map { guild -> "Left ${guild.name}." }
        }

}
