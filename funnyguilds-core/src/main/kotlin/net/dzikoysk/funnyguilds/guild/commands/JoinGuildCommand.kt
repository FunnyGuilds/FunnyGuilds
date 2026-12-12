package net.dzikoysk.funnyguilds.guild.commands

import net.dzikoysk.funnyguilds.guild.GuildName
import net.dzikoysk.funnyguilds.guild.member.MembersService
import net.dzikoysk.funnyguilds.server.command.FunnyCommandEntry
import net.dzikoysk.funnyguilds.server.command.FunnyCommandFactory
import net.dzikoysk.funnyguilds.user.UserId.Companion.toUserId
import panda.std.asSuccess

internal class JoinGuildCommand(
    private val membersService: MembersService,
    private val players: GuildCommandPlayers
) : FunnyCommandFactory {

    override fun create(): FunnyCommandEntry =
        guildCommand(players, "join [name]", "dolacz") { player ->
            val name = getArgumentOrNull("name")
            if (name == null) {
                val invitations = membersService.getInvitations(player.toUserId())
                return@guildCommand when {
                    invitations.isEmpty() -> "You have no guild invitations.".asSuccess()
                    else -> "Guild invitations: ${invitations.joinToString { it.name }}".asSuccess()
                }
            }

            GuildName.parse(name)
                .flatMap { membersService.join(player.toUserId(), it) }
                .map { guild -> "Joined ${guild.name}." }
        }

}
