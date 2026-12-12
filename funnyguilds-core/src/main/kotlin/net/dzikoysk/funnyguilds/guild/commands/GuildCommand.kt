package net.dzikoysk.funnyguilds.guild.commands

import net.dzikoysk.funnyguilds.guild.GuildError
import net.dzikoysk.funnyguilds.guild.MAX_GUILD_NAME_LENGTH
import net.dzikoysk.funnyguilds.server.command.FunnyCommandContext
import net.dzikoysk.funnyguilds.server.command.FunnyCommandEntry
import net.dzikoysk.funnyguilds.server.entity.FunnyPlayer
import panda.std.Result

internal fun guildCommand(
    players: GuildCommandPlayers,
    pattern: String,
    vararg aliases: String,
    permission: String = pattern.substringBefore(' '),
    command: FunnyCommandContext.(FunnyPlayer) -> Result<String, GuildError>
): FunnyCommandEntry =
    FunnyCommandEntry(pattern, "funnyguilds.commands.$permission", aliases.toList()) {
        val player = caller
        if (player == null || !players.hasProfile(player)) {
            sendMessage("You need a player profile to use this command.")
            return@FunnyCommandEntry
        }

        sendMessage(command(player).orElseGet(GuildError::message))
    }

private fun GuildError.message(): String =
    when (this) {
        GuildError.InvalidName -> "Guild names must have between 1 and $MAX_GUILD_NAME_LENGTH characters."
        is GuildError.NameTaken -> "Guild with name ${name.value} already exists!"
        is GuildError.GuildNotFound -> "Guild ${name.value} was not found."
        is GuildError.CreationCancelled -> message
        GuildError.NestedOperation -> "Cannot change a guild inside another guild operation."
        GuildError.AlreadyMember -> "That player already belongs to a guild."
        GuildError.NotMember -> "You do not belong to a guild."
        is GuildError.MissingInvitation -> "You have no invitation to $guildName."
        GuildError.OwnerCannotLeave -> "Transfer ownership or delete your guild before leaving."
        GuildError.OwnerRequired -> "Only the guild owner can do that."
        GuildError.ManagerRequired -> "Only the guild owner and deputies can do that."
        GuildError.NotInYourGuild -> "That player is not a member of your guild."
        GuildError.CannotKick -> "You cannot kick this member."
        GuildError.CannotTargetSelf -> "Choose another guild member."
        is GuildError.MissingProfile -> "Player $name has no profile."
        is GuildError.PlayerNotFound -> "Player $name was not found."
        is GuildError.AmbiguousPlayer -> "Multiple offline profiles match $name. Ask the player to join the server."
    }
