package net.dzikoysk.funnyguilds.guild.commands

import net.dzikoysk.funnyguilds.guild.MembersService
import net.dzikoysk.funnyguilds.server.command.FunnyCommandEntry
import net.dzikoysk.funnyguilds.server.command.FunnyCommandFactory
import net.dzikoysk.funnyguilds.user.model.UserId.Companion.toUserId

internal class DeputyCommand(
    private val membersService: MembersService,
    private val players: GuildCommandPlayers
) : FunnyCommandFactory {

    override fun create(): FunnyCommandEntry =
        guildCommand(players, "deputy {player}", "zastepca") { player ->
            val target = players.requireTarget(getArgument("player"))
            val role = membersService.toggleDeputy(player.toUserId(), target.id)
            sendMessage("${target.name} is now a ${role.name.lowercase()}.")
        }

}
