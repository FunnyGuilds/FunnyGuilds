package net.dzikoysk.funnyguilds.guild.commands

import net.dzikoysk.funnyguilds.guild.GuildException
import net.dzikoysk.funnyguilds.guild.GuildService
import net.dzikoysk.funnyguilds.guild.MembersService
import net.dzikoysk.funnyguilds.guild.model.GuildId
import net.dzikoysk.funnyguilds.guild.model.GuildName
import net.dzikoysk.funnyguilds.server.command.FunnyCommandEntry
import net.dzikoysk.funnyguilds.server.command.FunnyCommandFactory
import net.dzikoysk.funnyguilds.user.model.UserId.Companion.toUserId

internal class GuildInfoCommand(
    private val guildService: GuildService,
    private val membersService: MembersService,
    private val players: GuildCommandPlayers
) : FunnyCommandFactory {

    override fun create(): FunnyCommandEntry =
        guildCommand(players, "info [name]") { player ->
            val name = getArgumentOrNull("name")
            val guild = when (name) {
                null -> guildService.getGuild(player.toUserId()) ?: throw GuildException("You do not belong to a guild.")
                else -> guildService.getGuild(GuildName(name)) ?: throw GuildException("Guild $name was not found.")
            }

            val members = membersService.getMembers(GuildId(guild.id))
                .sortedBy { it.role }
                .joinToString { "${it.name} (${it.role.name.lowercase()})" }
            sendMessage("${guild.name}: $members")
        }

}
