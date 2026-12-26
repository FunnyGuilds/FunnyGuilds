package net.dzikoysk.funnyguilds.extension.skript.domain

import kotlin.jvm.optionals.getOrNull
import net.dzikoysk.funnyguilds.FunnyGuilds
import net.dzikoysk.funnyguilds.config.sections.items.GuildItemSet
import net.dzikoysk.funnyguilds.config.sections.items.ItemsConfiguration
import net.dzikoysk.funnyguilds.guild.Guild
import net.dzikoysk.funnyguilds.guild.GuildManager
import net.dzikoysk.funnyguilds.user.User
import org.bukkit.Bukkit
import org.bukkit.Location
import org.bukkit.OfflinePlayer
import org.bukkit.block.Block

internal fun FunnyGuilds.user(source: Any?): User? =
    (source as? OfflinePlayer)?.let { userManager.findByPlayer(it).getOrNull() }

internal fun FunnyGuilds.guild(source: Any?): Guild? = when (source) {
    is Guild -> source
    is OfflinePlayer -> user(source)?.guild?.getOrNull()
    is Block -> guild(source.location)
    is Location -> regionManager.findRegionAtLocation(source).getOrNull()?.guild
    is String -> guildManager.findByName(source).or { guildManager.findByTag(source) }.getOrNull()
    else -> null
}

// A pre-create event can expose a readable guild before registration. Mutations require a live instance.
internal fun GuildManager.isCurrent(guild: Guild) = findByUuid(guild.uuid).getOrNull() === guild

internal fun FunnyGuilds.activeGuild(source: Any?) = guild(source)?.takeIf(guildManager::isCurrent)

internal fun User.offline() = Bukkit.getOfflinePlayer(uuid)
internal fun User.online() = Bukkit.getPlayer(uuid)

/** Legacy VIP means the highest-priority permissioned set, independent of the current player. */
internal fun ItemsConfiguration.creationSet(vip: Boolean): GuildItemSet {
    val sets = setsSortedByPriority
    if (vip) sets.firstOrNull { it.permission != null }?.let { return it }
    return sets.firstOrNull { it.permission == null } ?: GuildItemSet()
}

internal fun Number.asInt(): Int? = toDouble().takeIf { it in Int.MIN_VALUE.toDouble()..Int.MAX_VALUE.toDouble() }?.toInt()
