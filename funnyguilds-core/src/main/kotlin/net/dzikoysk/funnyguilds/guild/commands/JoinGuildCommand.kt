package net.dzikoysk.funnyguilds.guild.commands

import net.dzikoysk.funnyguilds.guild.MembersService
import net.dzikoysk.funnyguilds.guild.model.GuildName
import net.dzikoysk.funnyguilds.server.command.FunnyCommandEntry
import net.dzikoysk.funnyguilds.server.command.FunnyCommandFactory
import net.dzikoysk.funnyguilds.user.model.UserId.Companion.toUserId

internal class JoinGuildCommand(
    private val membersService: MembersService,
    private val players: GuildCommandPlayers
) : FunnyCommandFactory {

    override fun create(): FunnyCommandEntry =
        guildCommand(players, "join [name]", "dolacz") { player ->
            val name = getArgumentOrNull("name")
            if (name == null) {
                val invitations = membersService.getInvitations(player.toUserId())
                sendMessage(
                    if (invitations.isEmpty()) "You have no guild invitations."
                    else "Guild invitations: ${invitations.joinToString { it.name }}"
                )
            } else {
                val guild = membersService.join(player.toUserId(), GuildName(name))
                sendMessage("Joined ${guild.name}.")
            }
        }

}
