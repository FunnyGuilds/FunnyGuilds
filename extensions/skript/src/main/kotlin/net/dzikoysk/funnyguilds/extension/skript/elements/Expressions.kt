package net.dzikoysk.funnyguilds.extension.skript.elements

import ch.njol.skript.expressions.base.PropertyExpression
import ch.njol.skript.util.Date
import ch.njol.skript.util.Timespan
import java.time.Duration
import java.time.Instant
import kotlin.jvm.optionals.getOrNull
import net.dzikoysk.funnyguilds.FunnyGuilds
import net.dzikoysk.funnyguilds.extension.skript.domain.Stat
import net.dzikoysk.funnyguilds.extension.skript.domain.asInt
import net.dzikoysk.funnyguilds.extension.skript.domain.guild
import net.dzikoysk.funnyguilds.extension.skript.domain.offline
import net.dzikoysk.funnyguilds.extension.skript.domain.online
import net.dzikoysk.funnyguilds.extension.skript.domain.user
import net.dzikoysk.funnyguilds.extension.skript.registration.Arguments
import net.dzikoysk.funnyguilds.extension.skript.registration.Syntax
import net.dzikoysk.funnyguilds.guild.Guild
import net.dzikoysk.funnyguilds.guild.GuildRank
import net.dzikoysk.funnyguilds.rank.DefaultTops
import net.dzikoysk.funnyguilds.user.User
import net.dzikoysk.funnyguilds.user.UserRank
import org.bukkit.Location
import org.bukkit.OfflinePlayer
import org.bukkit.entity.Player

internal fun Syntax.guildExpressions(plugin: FunnyGuilds) {
    values<Guild>("[all] guilds [list]") { plugin.guildManager.guilds }
    value<Guild>("guild (from|with) name %string%") { value<String>()?.let { plugin.guildManager.findByName(it).getOrNull() } }
    value<Guild>("guild (from|with) tag %string%") { value<String>()?.let { plugin.guildManager.findByTag(it).getOrNull() } }
    value<String>("guild name (from|with) tag %string%") {
        value<String>()?.let { plugin.guildManager.findByTag(it).getOrNull()?.name }
    }
    value<Guild>("guild at %offlineplayer%['s] location") { plugin.guild(value<OfflinePlayer>()?.player?.location) }
    value<Guild>("guild at [location] %location/block%") { plugin.guild(this[0]) }
    value<Guild>("guild in position %number% [of [%-string%] (top|rank|ranking)]") {
        val position = value<Number>()?.asInt() ?: return@value null
        plugin.guildRankManager.getGuild(value<String>(1) ?: DefaultTops.GUILD_AVG_POINTS_TOP, position).getOrNull()
    }

    value<String>(*guildProperties("name")) { plugin.guild(this[0])?.name }
    value<String>(*guildProperties("tag")) { plugin.guild(this[0])?.tag }
    value<Boolean>(*guildProperties("pvp [[is] enabled]")) { plugin.guild(this[0])?.hasPvPEnabled() }
    value<Number>(*guildProperties("lives [(amount|count)]")) { plugin.guild(this[0])?.lives }
    value<OfflinePlayer>(*guildProperties("(owner|leader)")) { plugin.guild(this[0])?.owner?.offline() }
    values<Guild>(*guildProperties("allies")) { plugin.guild(this[0])?.allies.orEmpty() }
    values<OfflinePlayer>(*guildProperties("members")) { plugin.guild(this[0])?.members.orEmpty().map(User::offline) }
    values<OfflinePlayer>(*guildProperties("deputies")) { plugin.guild(this[0])?.deputies.orEmpty().map(User::offline) }
    values<Player>(*guildProperties("online members")) {
        plugin.guild(this[0])?.getOnlineMembers(false).orEmpty().mapNotNull(User::online)
    }
    values<Player>(*guildProperties("online deputies")) {
        plugin.guild(this[0])?.deputies.orEmpty().filterNot(User::isVanished).mapNotNull(User::online)
    }

    value<Date>(*guildProperties("born [date]")) { plugin.guild(this[0])?.born?.let { Date(it.toEpochMilli()) } }
    value<Date>(*guildProperties("validity date")) { plugin.guild(this[0])?.validity?.let { Date(it.toEpochMilli()) } }
    value<Timespan>(*guildProperties("validity time")) {
        plugin.guild(this[0])?.validity?.let { Timespan(Duration.between(Instant.now(), it).toMillis().coerceAtLeast(0)) }
    }

    // Let "guild at" consume the whole location in "guild at {_g}'s home location".
    fun locationProperty(property: String, read: Guild.() -> Location?) {
        value<Location>(*guildProperties(property), priority = PropertyExpression.DEFAULT_PRIORITY) {
            plugin.guild(this[0])?.read()
        }
    }
    locationProperty("(home|base) [location]") { home.getOrNull()?.clone() }
    locationProperty("(endercrystal|core) [location]") { enderCrystal.getOrNull()?.clone() }
    locationProperty("[region] (upper|up) (bound|point) [location]") { region.getOrNull()?.upperCorner }
    locationProperty("[region] (lower|down) (bound|point) [location]") { region.getOrNull()?.lowerCorner }
    value<Number>(*guildProperties("[region] enlarge (level|lvl)")) { plugin.guild(this[0])?.region?.getOrNull()?.enlargementLevel }
    value<Number>(*guildProperties("[region] area")) {
        plugin.guild(this[0])?.region?.getOrNull()?.run { (upperX - lowerX).toLong() * (upperZ - lowerZ) }
    }
    values<Player>("players in %object%['s] [guild] region") {
        val region = plugin.guild(this[0])?.region?.getOrNull() ?: return@values emptyList()
        region.world.players.filter { region.isIn(it.location) }
    }
}

internal fun Syntax.playerExpressions(plugin: FunnyGuilds) {
    // Skript variables are untyped when a script is parsed. Register each shared property once
    // and dispatch on its actual value, otherwise registry iteration order decides whose rank wins.
    fun rankProperty(
        property: String,
        player: Arguments.(UserRank) -> Number,
        guild: Arguments.(GuildRank) -> Number
    ) {
        value<Number>("%object%['s] guild['s] $property") {
            plugin.guild(this[0])?.rank?.let { guild(it) } ?: 0
        }
        value<Number>("%offlineplayer/guild/string%['s] $property") {
            when (val source = this[0]) {
                is OfflinePlayer -> plugin.user(source)?.rank?.let { player(it) }
                else -> plugin.guild(source)?.rank?.let { guild(it) }
            } ?: 0
        }
    }

    value<Guild>("$PLAYER guild") { plugin.guild(this[0]) }
    val rank = "[(rank|ranking)]"
    val amount = "[(amount|count)]"
    rankProperty("$rank points $amount", { it.points }, { it.averagePoints })
    rankProperty("$rank kills $amount", { it.kills }, { it.averageKills })
    rankProperty("$rank deaths $amount", { it.deaths }, { it.averageDeaths })
    rankProperty("$rank (kdr|kills to deaths ratio)", { it.kdr }, { it.kdr })
    rankProperty("[(top|rank|ranking)] position [of %-string%]",
        { it.getPosition(value<String>(1) ?: DefaultTops.USER_POINTS_TOP) },
        { it.getPosition(value<String>(1) ?: DefaultTops.GUILD_AVG_POINTS_TOP) })
    for (stat in listOf(Stat.ASSIST, Stat.LOGOUT)) {
        value<Number>("$PLAYER_RANK ${stat.plural} [(amount|count)]") {
            plugin.user(this[0])?.rank?.let(stat.read) ?: 0
        }
    }
    value<OfflinePlayer>("player in position %number% [of [%-string%] (top|rank|ranking)]") {
        val position = value<Number>()?.asInt() ?: return@value null
        plugin.userRankManager.getUser(value<String>(1) ?: DefaultTops.USER_POINTS_TOP, position).getOrNull()?.offline()
    }
}
