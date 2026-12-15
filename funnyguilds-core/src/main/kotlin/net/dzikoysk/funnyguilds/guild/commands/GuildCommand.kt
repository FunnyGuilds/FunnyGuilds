package net.dzikoysk.funnyguilds.guild.commands

import net.dzikoysk.funnyguilds.guild.GuildException
import net.dzikoysk.funnyguilds.server.command.FunnyCommandContext
import net.dzikoysk.funnyguilds.server.command.FunnyCommandEntry
import net.dzikoysk.funnyguilds.server.entity.FunnyPlayer

internal fun guildCommand(
    players: GuildCommandPlayers,
    pattern: String,
    vararg aliases: String,
    permission: String = pattern.substringBefore(' '),
    command: FunnyCommandContext.(FunnyPlayer) -> Unit
): FunnyCommandEntry =
    FunnyCommandEntry(pattern, "funnyguilds.commands.$permission", aliases.toList()) {
        val player = caller
        if (player == null || !players.hasProfile(player)) {
            sendMessage("You need a player profile to use this command.")
            return@FunnyCommandEntry
        }

        try {
            command(player)
        } catch (failure: GuildException) {
            sendMessage(failure.message)
        }
    }
