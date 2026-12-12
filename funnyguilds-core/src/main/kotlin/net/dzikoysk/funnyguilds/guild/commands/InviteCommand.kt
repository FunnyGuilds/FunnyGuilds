package net.dzikoysk.funnyguilds.guild.commands

import net.dzikoysk.funnyguilds.guild.member.MembersService
import net.dzikoysk.funnyguilds.server.command.FunnyCommandEntry
import net.dzikoysk.funnyguilds.server.command.FunnyCommandFactory
import net.dzikoysk.funnyguilds.user.UserId.Companion.toUserId

internal class InviteCommand(
    private val membersService: MembersService,
    private val players: GuildCommandPlayers
) : FunnyCommandFactory {

    override fun create(): FunnyCommandEntry =
        guildCommand(players, "invite {player}", "zapros") { player ->
            players.findTarget(getArgument("player")).flatMap { target ->
                membersService.toggleInvitation(player.toUserId(), target.id).map { (guild, invited) ->
                    if (invited) {
                        target.online?.sendMessage("You were invited to ${guild.name}. Use /join ${guild.name}.")
                        "Invited ${target.name} to ${guild.name}."
                    } else {
                        "Revoked the invitation for ${target.name}."
                    }
                }
            }
        }

}
