package net.dzikoysk.funnyguilds.extension.skript.elements

import ch.njol.skript.util.Date
import ch.njol.skript.util.Timespan
import net.dzikoysk.funnyguilds.FunnyGuilds
import net.dzikoysk.funnyguilds.extension.skript.domain.activeGuild
import net.dzikoysk.funnyguilds.extension.skript.domain.asInt
import net.dzikoysk.funnyguilds.extension.skript.domain.changeEnlargement
import net.dzikoysk.funnyguilds.extension.skript.domain.changeHome
import net.dzikoysk.funnyguilds.extension.skript.domain.changeLives
import net.dzikoysk.funnyguilds.extension.skript.domain.deleteGuild
import net.dzikoysk.funnyguilds.extension.skript.domain.expireAt
import net.dzikoysk.funnyguilds.extension.skript.domain.rename
import net.dzikoysk.funnyguilds.extension.skript.domain.retag
import net.dzikoysk.funnyguilds.extension.skript.domain.shiftValidity
import net.dzikoysk.funnyguilds.extension.skript.registration.Syntax
import org.bukkit.Location

internal fun Syntax.guildEffects(plugin: FunnyGuilds) {
    effect("delete %object%['s] guild", "delete guild %object%") {
        plugin.activeGuild(this[0])?.let(plugin::deleteGuild)
    }
    effect("delete %guild/string%", accepts = ::acceptsBareGuild) {
        plugin.activeGuild(this[0])?.let(plugin::deleteGuild)
    }

    effect("set %object%['s] [guild] (home|base) location to %location%") {
        plugin.activeGuild(this[0])?.changeHome(value<Location>(1) ?: return@effect)
    }
    effect("set enlarge [(level|lvl)] of %object%['s] [guild] to %number%") {
        val target = plugin.activeGuild(this[0]) ?: return@effect
        plugin.changeEnlargement(target, value<Number>(1)?.asInt() ?: return@effect)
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
        val guild = plugin.activeGuild(this[0]) ?: return@effect
        plugin.guildManager.expireAt(guild, value<Date>(1)?.toInstant() ?: return@effect)
    }
    effect("add %timespan% to %object%['s] [guild] $expiry") {
        val span = value<Timespan>() ?: return@effect
        val guild = plugin.activeGuild(this[1]) ?: return@effect
        plugin.guildManager.shiftValidity(guild, span.getAs(Timespan.TimePeriod.MILLISECOND))
    }
    effect("remove %timespan% from %object%['s] [guild] $expiry") {
        val span = value<Timespan>() ?: return@effect
        val guild = plugin.activeGuild(this[1]) ?: return@effect
        plugin.guildManager.shiftValidity(guild, -span.getAs(Timespan.TimePeriod.MILLISECOND))
    }
}
