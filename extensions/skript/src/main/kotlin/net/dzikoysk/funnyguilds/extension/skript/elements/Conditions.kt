package net.dzikoysk.funnyguilds.extension.skript.elements

import kotlin.jvm.optionals.getOrNull
import net.dzikoysk.funnyguilds.FunnyGuilds
import net.dzikoysk.funnyguilds.extension.skript.domain.activeGuild
import net.dzikoysk.funnyguilds.extension.skript.domain.guild
import net.dzikoysk.funnyguilds.extension.skript.domain.user
import net.dzikoysk.funnyguilds.extension.skript.registration.Syntax
import net.dzikoysk.funnyguilds.feature.protection.GuildProtectionPermission
import net.dzikoysk.funnyguilds.feature.protection.ProtectionSystem
import net.dzikoysk.funnyguilds.guild.Guild
import org.bukkit.Location
import org.bukkit.entity.Player

private const val USER = "[player] %offlineplayer%"
private const val ONLINE = "[player] %player%"
private const val NOT = "is(n't| not)"
private const val CANNOT = "(can't|cannot|can not)"

internal fun Syntax.conditions(plugin: FunnyGuilds) {
    condition("$USER has guild", "$USER (does not|doesn't) have guild") { plugin.user(this[0])?.hasGuild() == true }
    condition("$USER is deputy", "$USER $NOT deputy") { plugin.user(this[0])?.isDeputy == true }
    condition("$USER is [guild( |-)]owner", "$USER $NOT [guild( |-)]owner") { plugin.user(this[0])?.isOwner == true }
    condition("$USER is in guild %object%", "$USER $NOT in guild %object%") {
        val guild = plugin.guild(this[1]) ?: return@condition false
        plugin.user(this[0])?.guild?.getOrNull() == guild
    }
    condition("$ONLINE is in any guild region", "$ONLINE $NOT in any guild region") {
        value<Player>()?.let { plugin.regionManager.isInRegion(it.location) } == true
    }
    condition("$ONLINE is in guild %object% region", "$ONLINE $NOT in guild %object% region") {
        plugin.guild(this[1]).contains(value<Player>()?.location)
    }
    val build = "(build|place blocks) at %location%"
    condition("%player% can $build", "%player% $CANNOT $build") {
        val player = value<Player>() ?: return@condition false
        val location = value<Location>(1) ?: return@condition false
        ProtectionSystem.isProtected(player, location, event, GuildProtectionPermission.BLOCK_PLACE, true).isEmpty
    }
    condition("region at %location% is protected", "region at %location% $NOT protected") {
        value<Location>()?.let(ProtectionSystem::isGuildHeartProtectedRegion) == true
    }
    condition("allies pvp is (enabled|on)", "allies pvp is (disabled|off)") { plugin.pluginConfiguration.damageAlly }
    val pair = "%guild%['s] (allies|ally) pvp with %guild% is"
    condition("$pair (enabled|on)", "$pair (disabled|off)") {
        val first = plugin.guild(this[0]) ?: return@condition false
        val second = plugin.guild(this[1]) ?: return@condition false
        first.hasAllyPvPEnabled(second) && second.hasAllyPvPEnabled(first)
    }
    val explicit = listOf("guild %guild/string%", "%object%['s] guild", "guild at %location/block%")
    for (source in explicit) {
        condition("$source [does] exist[s]", "$source does(n't| not) exist[s]") { plugin.activeGuild(this[0]) != null }
    }
    condition("%guild/string% [does] exist[s]", "%guild/string% does(n't| not) exist[s]", ::acceptsBareGuild) {
        plugin.activeGuild(this[0]) != null
    }
    for (source in explicit + "%guild/string%") {
        condition("$source is banned", "$source $NOT banned") { plugin.guild(this[0])?.isBanned == true }
        condition("$source can build", "$source $CANNOT build") { plugin.guild(this[0])?.canBuild() == true }
        condition("$source can be attacked", "$source $CANNOT be attacked") { plugin.guild(this[0])?.canBeAttacked() == true }
        condition("$source['s] pvp is (enabled|on)", "$source['s] pvp is (disabled|off)") {
            plugin.guild(this[0])?.hasPvPEnabled() == true
        }
        val region = "in $source['s] region"
        condition("[location] %location% is $region", "[location] %location% $NOT $region") {
            plugin.guild(this[1]).contains(value<Location>())
        }
    }
}

private fun Guild?.contains(location: Location?) =
    location != null && this?.region?.getOrNull()?.isIn(location) == true
