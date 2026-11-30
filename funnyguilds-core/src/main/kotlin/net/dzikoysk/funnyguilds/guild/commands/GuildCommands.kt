package net.dzikoysk.funnyguilds.guild.commands

import net.dzikoysk.funnyguilds.guild.GuildException
import net.dzikoysk.funnyguilds.guild.GuildService
import net.dzikoysk.funnyguilds.guild.model.GuildId
import net.dzikoysk.funnyguilds.guild.model.GuildName
import net.dzikoysk.funnyguilds.server.ServerContext
import net.dzikoysk.funnyguilds.server.command.FunnyCommandContext
import net.dzikoysk.funnyguilds.server.command.FunnyCommandEntry
import net.dzikoysk.funnyguilds.server.entity.FunnyPlayer
import net.dzikoysk.funnyguilds.user.UserService
import net.dzikoysk.funnyguilds.user.model.User
import net.dzikoysk.funnyguilds.user.model.UserId
import net.dzikoysk.funnyguilds.user.model.UserId.Companion.toUserId

internal fun guildCommand(
    pattern: String,
    userService: UserService,
    permission: String = "funnyguilds.commands.${pattern.substringBefore(" ")}",
    aliases: List<String> = emptyList(),
    command: FunnyCommandContext.(FunnyPlayer) -> Unit
): FunnyCommandEntry =
    FunnyCommandEntry(pattern, permission, aliases) {
        val player = caller
        if (player == null || userService.getUser(player.toUserId()) == null) {
            sendMessage("You must be a player with user profile to execute this command!")
            return@FunnyCommandEntry
        }

        try {
            command(player)
        } catch (failure: GuildException) {
            sendMessage(requireNotNull(failure.message))
        }
    }

internal fun ServerContext.registerGuildCommands(guildService: GuildService, userService: UserService) {
    registerCommand(guildCommand("info [name]", userService) { player ->
        val name = getArgumentOrNull("name")
        val guild = when (name) {
            null -> guildService.getGuild(player.toUserId()) ?: throw GuildException("You do not belong to a guild.")
            else -> guildService.getGuild(GuildName(name)) ?: throw GuildException("Guild $name was not found.")
        }

        val members = guildService.getMembers(GuildId(guild.id))
            .sortedBy { it.role }
            .joinToString { membership ->
                val member = userService.getUser(UserId(membership.userId))
                "${member?.name ?: membership.userId} (${membership.role.name.lowercase()})"
            }
        sendMessage("${guild.name}: $members")
    })

    registerCommand(guildCommand("invite {player}", userService, aliases = listOf("zapros")) { player ->
        val target = requireUser(userService, getArgument("player"))
        val (guild, invited) = guildService.toggleInvitation(player.toUserId(), UserId(target.id))
        if (invited) {
            sendMessage("Invited ${target.name} to ${guild.name}.")
            getOnlinePlayers().firstOrNull { it.uniqueId == target.id }
                ?.sendMessage("You were invited to ${guild.name}. Use /join ${guild.name}.")
        } else {
            sendMessage("Revoked the invitation for ${target.name}.")
        }
    })

    registerCommand(guildCommand("join [name]", userService, aliases = listOf("dolacz")) { player ->
        val name = getArgumentOrNull("name")
        if (name == null) {
            val invitations = guildService.getInvitations(player.toUserId())
            sendMessage(
                if (invitations.isEmpty()) "You have no guild invitations."
                else "Guild invitations: ${invitations.joinToString { it.name }}"
            )
        } else {
            val guild = guildService.join(player.toUserId(), GuildName(name))
            sendMessage("Joined ${guild.name}.")
        }
    })

    registerCommand(guildCommand("leave", userService, aliases = listOf("opusc")) { player ->
        val guild = guildService.leave(player.toUserId())
        sendMessage("Left ${guild.name}.")
    })

    registerCommand(guildCommand("gkick {player}", userService, "funnyguilds.commands.kick", listOf("wyrzuc")) { player ->
        val target = requireUser(userService, getArgument("player"))
        val guild = guildService.kick(player.toUserId(), UserId(target.id))
        sendMessage("Kicked ${target.name} from ${guild.name}.")
    })

    registerCommand(guildCommand("deputy {player}", userService, aliases = listOf("zastepca")) { player ->
        val target = requireUser(userService, getArgument("player"))
        val role = guildService.toggleDeputy(player.toUserId(), UserId(target.id))
        sendMessage("${target.name} is now a ${role.name.lowercase()}.")
    })

    registerCommand(guildCommand("leader {player}", userService, aliases = listOf("lider")) { player ->
        val target = requireUser(userService, getArgument("player"))
        guildService.transferOwnership(player.toUserId(), UserId(target.id))
        sendMessage("${target.name} is now the guild owner.")
    })

    registerCommand(guildCommand("delete [confirm]", userService, aliases = listOf("usun")) { player ->
        if (getArgumentOrNull("confirm") != "confirm") {
            sendMessage("Use /delete confirm to delete your guild.")
            return@guildCommand
        }

        val guild = guildService.deleteGuild(player.toUserId())
        sendMessage("Deleted guild ${guild.name}.")
    })
}

private fun ServerContext.requireUser(userService: UserService, name: String): User {
    val onlineUser = findOnlinePlayer(name)?.let { userService.getUser(it.toUserId()) }
    if (onlineUser != null) {
        return onlineUser
    }

    val matches = userService.getUsersByName(name)
    return when (matches.size) {
        0 -> throw GuildException("Player $name was not found.")
        1 -> matches.single()
        else -> throw GuildException("Multiple offline profiles match $name. Ask the player to join the server.")
    }
}
