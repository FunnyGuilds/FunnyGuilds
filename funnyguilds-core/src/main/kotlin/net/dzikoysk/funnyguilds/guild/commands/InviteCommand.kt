package net.dzikoysk.funnyguilds.guild.commands

import net.dzikoysk.funnyguilds.guild.MembersService
import net.dzikoysk.funnyguilds.server.command.FunnyCommandEntry
import net.dzikoysk.funnyguilds.server.command.FunnyCommandFactory
import net.dzikoysk.funnyguilds.user.model.UserId.Companion.toUserId

internal class InviteCommand(
    private val membersService: MembersService,
    private val players: GuildCommandPlayers
) : FunnyCommandFactory {

    override fun create(): FunnyCommandEntry =
        guildCommand(players, "invite {player}", "zapros") { player ->
            val target = players.requireTarget(getArgument("player"))
            val (guild, invited) = membersService.toggleInvitation(player.toUserId(), target.id)
            if (invited) {
                sendMessage("Invited ${target.name} to ${guild.name}.")
                target.online?.sendMessage("You were invited to ${guild.name}. Use /join ${guild.name}.")
            } else {
                sendMessage("Revoked the invitation for ${target.name}.")
            }
        }

}
