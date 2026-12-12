package net.dzikoysk.funnyguilds.guild.commands

import net.dzikoysk.funnyguilds.guild.Guild
import net.dzikoysk.funnyguilds.guild.GuildError
import net.dzikoysk.funnyguilds.guild.GuildId
import net.dzikoysk.funnyguilds.guild.GuildName
import net.dzikoysk.funnyguilds.guild.GuildService
import net.dzikoysk.funnyguilds.guild.member.MembersService
import net.dzikoysk.funnyguilds.server.command.FunnyCommandEntry
import net.dzikoysk.funnyguilds.server.command.FunnyCommandFactory
import net.dzikoysk.funnyguilds.user.UserId
import net.dzikoysk.funnyguilds.user.UserId.Companion.toUserId
import panda.std.Result
import panda.std.asError
import panda.std.asSuccess

internal class GuildInfoCommand(
    private val guildService: GuildService,
    private val membersService: MembersService,
    private val players: GuildCommandPlayers
) : FunnyCommandFactory {

    override fun create(): FunnyCommandEntry =
        guildCommand(players, "info [name]") { player ->
            findGuild(player.toUserId(), getArgumentOrNull("name")).map { guild ->
                val members = membersService.getMembers(GuildId(guild.id))
                    .sortedBy { it.role }
                    .joinToString { "${it.name} (${it.role.name.lowercase()})" }
                "${guild.name}: $members"
            }
        }

    private fun findGuild(userId: UserId, name: String?): Result<Guild, GuildError> =
        when (name) {
            null -> guildService.getGuild(userId)?.asSuccess() ?: GuildError.NotMember.asError()
            else -> GuildName.parse(name).flatMap {
                guildService.getGuild(it)?.asSuccess() ?: GuildError.GuildNotFound(it).asError()
            }
        }

}
