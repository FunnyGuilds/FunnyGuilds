package net.dzikoysk.funnyguilds.guild.commands

import net.dzikoysk.funnyguilds.guild.member.MembersService
import net.dzikoysk.funnyguilds.server.command.FunnyCommandEntry
import net.dzikoysk.funnyguilds.server.command.FunnyCommandFactory
import net.dzikoysk.funnyguilds.user.UserId.Companion.toUserId

internal class DeputyCommand(
    private val membersService: MembersService,
    private val players: GuildCommandPlayers
) : FunnyCommandFactory {

    override fun create(): FunnyCommandEntry =
        guildCommand(players, "deputy {player}", "zastepca") { player ->
            players.findTarget(getArgument("player")).flatMap { target ->
                membersService.toggleDeputy(player.toUserId(), target.id)
                    .map { role -> "${target.name} is now a ${role.name.lowercase()}." }
            }
        }

}
