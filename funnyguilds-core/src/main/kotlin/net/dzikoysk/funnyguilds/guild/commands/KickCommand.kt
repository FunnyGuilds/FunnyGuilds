package net.dzikoysk.funnyguilds.guild.commands

import net.dzikoysk.funnyguilds.guild.member.MembersService
import net.dzikoysk.funnyguilds.server.command.FunnyCommandEntry
import net.dzikoysk.funnyguilds.server.command.FunnyCommandFactory
import net.dzikoysk.funnyguilds.user.UserId.Companion.toUserId

internal class KickCommand(
    private val membersService: MembersService,
    private val players: GuildCommandPlayers
) : FunnyCommandFactory {

    override fun create(): FunnyCommandEntry =
        guildCommand(players, "gkick {player}", "wyrzuc", permission = "kick") { player ->
            players.findTarget(getArgument("player")).flatMap { target ->
                membersService.kick(player.toUserId(), target.id)
                    .map { guild -> "Kicked ${target.name} from ${guild.name}." }
            }
        }

}
