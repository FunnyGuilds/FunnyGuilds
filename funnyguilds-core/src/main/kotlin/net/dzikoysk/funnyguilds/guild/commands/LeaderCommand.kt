package net.dzikoysk.funnyguilds.guild.commands

import net.dzikoysk.funnyguilds.guild.member.MembersService
import net.dzikoysk.funnyguilds.server.command.FunnyCommandEntry
import net.dzikoysk.funnyguilds.server.command.FunnyCommandFactory
import net.dzikoysk.funnyguilds.user.UserId.Companion.toUserId

internal class LeaderCommand(
    private val membersService: MembersService,
    private val players: GuildCommandPlayers
) : FunnyCommandFactory {

    override fun create(): FunnyCommandEntry =
        guildCommand(players, "leader {player}", "lider") { player ->
            players.findTarget(getArgument("player")).flatMap { target ->
                membersService.transferOwnership(player.toUserId(), target.id)
                    .map { "${target.name} is now the guild owner." }
            }
        }

}
