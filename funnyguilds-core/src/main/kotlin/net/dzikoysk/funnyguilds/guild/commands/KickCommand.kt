package net.dzikoysk.funnyguilds.guild.commands

import net.dzikoysk.funnyguilds.guild.MembersService
import net.dzikoysk.funnyguilds.server.command.FunnyCommandEntry
import net.dzikoysk.funnyguilds.server.command.FunnyCommandFactory
import net.dzikoysk.funnyguilds.user.model.UserId.Companion.toUserId

internal class KickCommand(
    private val membersService: MembersService,
    private val players: GuildCommandPlayers
) : FunnyCommandFactory {

    override fun create(): FunnyCommandEntry =
        guildCommand(players, "gkick {player}", "wyrzuc", permission = "kick") { player ->
            val target = players.requireTarget(getArgument("player"))
            val guild = membersService.kick(player.toUserId(), target.id)
            sendMessage("Kicked ${target.name} from ${guild.name}.")
        }

}
