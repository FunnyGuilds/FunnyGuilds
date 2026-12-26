package net.dzikoysk.funnyguilds.extension.skript.domain

import java.time.Duration
import java.time.Instant
import kotlin.jvm.optionals.getOrNull
import net.dzikoysk.funnyguilds.FunnyGuilds
import net.dzikoysk.funnyguilds.event.FunnyEvent.EventCause.CONSOLE
import net.dzikoysk.funnyguilds.event.SimpleEventHandler.handle
import net.dzikoysk.funnyguilds.event.guild.GuildBaseChangeEvent
import net.dzikoysk.funnyguilds.event.guild.GuildDeleteEvent
import net.dzikoysk.funnyguilds.event.guild.GuildEnlargeEvent
import net.dzikoysk.funnyguilds.event.guild.GuildExtendValidityEvent
import net.dzikoysk.funnyguilds.event.guild.GuildLivesChangeEvent
import net.dzikoysk.funnyguilds.event.guild.GuildPreRenameEvent
import net.dzikoysk.funnyguilds.event.guild.GuildPreTagChangeEvent
import net.dzikoysk.funnyguilds.event.guild.GuildRenameEvent
import net.dzikoysk.funnyguilds.event.guild.GuildTagChangeEvent
import net.dzikoysk.funnyguilds.guild.Guild
import net.dzikoysk.funnyguilds.guild.GuildManager
import net.dzikoysk.funnyguilds.guild.GuildUtils
import org.bukkit.Location

internal fun FunnyGuilds.deleteGuild(guild: Guild) {
    if (handle(GuildDeleteEvent(CONSOLE, null, guild)) && guildManager.isCurrent(guild)) {
        guildManager.deleteGuild(this, guild)
    }
}

internal fun Guild.changeHome(location: Location) {
    val home = location.clone()
    if (handle(GuildBaseChangeEvent(CONSOLE, null, this, home))) setHome(home)
}

internal fun FunnyGuilds.changeEnlargement(guild: Guild, level: Int) {
    val region = guild.region.getOrNull() ?: return
    if (level !in 0..pluginConfiguration.maxEnlargementLevel || !handle(GuildEnlargeEvent(CONSOLE, null, guild))) return
    if (guildManager.isCurrent(guild) && guild.region.getOrNull() === region) {
        regionManager.changeRegionEnlargement(region, level)
    }
}

internal fun Guild.changeLives(next: Long) {
    val amount = next.asInt() ?: return
    val event = GuildLivesChangeEvent(CONSOLE, null, this, amount)
    if (handle(event)) lives = event.newLives
}

internal fun GuildManager.shiftValidity(guild: Guild, millis: Long) {
    val timestamp = try {
        Math.addExact(guild.validity.toEpochMilli(), millis)
    } catch (_: ArithmeticException) {
        return
    }
    expireAt(guild, Instant.ofEpochMilli(timestamp))
}

internal fun GuildManager.expireAt(guild: Guild, target: Instant) {
    val previous = guild.validity
    val duration = Duration.between(previous, target)
    if (!handle(GuildExtendValidityEvent(CONSOLE, null, guild, duration))) return
    if (isCurrent(guild) && guild.validity == previous) guild.validity = target
}

internal fun FunnyGuilds.rename(guild: Guild, name: String) {
    val config = pluginConfiguration
    if (name.length !in config.createNameMinLength..config.createNameLength || !config.nameRegex.matches(name)) return
    if (config.checkForRestrictedGuildNames && !GuildUtils.validateName(config, name)) return
    if (guildManager.nameExists(name)) return
    val old = guild.name
    if (!handle(GuildPreRenameEvent(CONSOLE, null, guild, old, name))) return
    if (!guildManager.renameGuild(dataModel, guild, old, name)) return
    handle(GuildRenameEvent(CONSOLE, null, guild, old, name))
}

internal fun FunnyGuilds.retag(guild: Guild, tag: String) {
    val config = pluginConfiguration
    if (tag.length !in config.createTagMinLength..config.createTagLength || !config.tagRegex.matches(tag)) return
    if (config.checkForRestrictedGuildNames && !GuildUtils.validateTag(config, tag)) return
    if (guildManager.tagExists(tag)) return
    val old = guild.tag
    if (!handle(GuildPreTagChangeEvent(CONSOLE, null, guild, old, tag))) return
    if (!guildManager.retagGuild(guild, old, tag)) return
    handle(GuildTagChangeEvent(CONSOLE, null, guild, old, tag))
}
