package net.dzikoysk.funnyguilds.extension.skript

import ch.njol.skript.util.Date
import ch.njol.skript.util.Timespan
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
import net.dzikoysk.funnyguilds.guild.GuildUtils
import org.bukkit.Location

internal fun Syntax.guildEffects() {
    membershipEffects()
    fun Arguments.deleteGuild() {
        val target = plugin.activeGuild(this[0]) ?: return
        if (handle(GuildDeleteEvent(CONSOLE, null, target)) && plugin.guildManager.isCurrent(target)) {
            plugin.guildManager.deleteGuild(plugin, target)
        }
    }
    effect("delete %object%['s] guild", "delete guild %object%") { deleteGuild() }
    effect("delete %guild/string%", accepts = ::acceptsBareGuild) { deleteGuild() }

    effect("set %object%['s] [guild] (home|base) location to %location%") {
        val target = plugin.activeGuild(this[0]) ?: return@effect
        val home = value<Location>(1)?.clone() ?: return@effect
        if (handle(GuildBaseChangeEvent(CONSOLE, null, target, home))) target.setHome(home)
    }
    effect("set enlarge [(level|lvl)] of %object%['s] [guild] to %number%") {
        val target = plugin.activeGuild(this[0]) ?: return@effect
        val region = target.region.getOrNull() ?: return@effect
        val level = value<Number>(1)?.asInt() ?: return@effect
        if (level !in 0..plugin.pluginConfiguration.maxEnlargementLevel || !handle(GuildEnlargeEvent(CONSOLE, null, target))) return@effect
        if (plugin.guildManager.isCurrent(target) && target.region.getOrNull() === region) {
            plugin.regionManager.changeRegionEnlargement(region, level)
        }
    }
    effect("set %object%['s] guild name to %string%", "set %guild/string%['s] name to %string%") {
        val target = plugin.activeGuild(this[0]) ?: return@effect
        plugin.rename(target, value<String>(1) ?: return@effect)
    }
    effect("set %object%['s] guild tag to %string%", "set %guild/string%['s] tag to %string%") {
        val target = plugin.activeGuild(this[0]) ?: return@effect
        plugin.retag(target, value<String>(1) ?: return@effect)
    }
    effect("set [(number|amount) of] %object%['s] [guild] lives to %number%") {
        plugin.activeGuild(this[0])?.changeLives(value<Number>(1)?.asInt()?.toLong() ?: return@effect)
    }
    effect("add %number% (life|live[s]) to %object%['s] [guild]") {
        val guild = plugin.activeGuild(this[1]) ?: return@effect
        guild.changeLives(guild.lives.toLong() + (value<Number>()?.asInt() ?: return@effect))
    }
    effect("remove %number% (life|live[s]) from %object%['s] [guild]") {
        val guild = plugin.activeGuild(this[1]) ?: return@effect
        guild.changeLives(guild.lives.toLong() - (value<Number>()?.asInt() ?: return@effect))
    }
    val expiry = "(expiration|validity) [(date|time)]"
    effect("set $expiry of %object%['s] [guild] to %date%") {
        plugin.activeGuild(this[0])?.expireAt(value<Date>(1)?.toInstant() ?: return@effect)
    }
    effect("add %timespan% to %object%['s] [guild] $expiry") {
        val span = value<Timespan>() ?: return@effect
        plugin.activeGuild(this[1])?.shiftValidity(span.getAs(Timespan.TimePeriod.MILLISECOND))
    }
    effect("remove %timespan% from %object%['s] [guild] $expiry") {
        val span = value<Timespan>() ?: return@effect
        plugin.activeGuild(this[1])?.shiftValidity(-span.getAs(Timespan.TimePeriod.MILLISECOND))
    }
}

internal fun Guild.changeLives(next: Long) {
    val amount = next.asInt() ?: return
    val event = GuildLivesChangeEvent(CONSOLE, null, this, amount)
    if (handle(event)) lives = event.newLives
}

internal fun Guild.shiftValidity(millis: Long) {
    val timestamp = try {
        Math.addExact(validity.toEpochMilli(), millis)
    } catch (_: ArithmeticException) {
        return
    }
    expireAt(Instant.ofEpochMilli(timestamp))
}

internal fun Guild.expireAt(target: Instant) {
    val duration = Duration.between(validity, target)
    if (handle(GuildExtendValidityEvent(CONSOLE, null, this, duration))) validity = target
}

private fun FunnyGuilds.rename(guild: Guild, name: String) {
    val config = pluginConfiguration
    if (name.length !in config.createNameMinLength..config.createNameLength || !config.nameRegex.matches(name)) return
    if (config.checkForRestrictedGuildNames && !GuildUtils.validateName(config, name)) return
    if (guildManager.nameExists(name)) return
    val old = guild.name
    if (!handle(GuildPreRenameEvent(CONSOLE, null, guild, old, name))) return
    if (!guildManager.renameGuild(dataModel, guild, old, name)) return
    handle(GuildRenameEvent(CONSOLE, null, guild, old, name))
}

private fun FunnyGuilds.retag(guild: Guild, tag: String) {
    val config = pluginConfiguration
    if (tag.length !in config.createTagMinLength..config.createTagLength || !config.tagRegex.matches(tag)) return
    if (config.checkForRestrictedGuildNames && !GuildUtils.validateTag(config, tag)) return
    if (guildManager.tagExists(tag)) return
    val old = guild.tag
    if (!handle(GuildPreTagChangeEvent(CONSOLE, null, guild, old, tag))) return
    if (!guildManager.retagGuild(guild, old, tag)) return
    handle(GuildTagChangeEvent(CONSOLE, null, guild, old, tag))
}
