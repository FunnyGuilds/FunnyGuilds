package net.dzikoysk.funnyguilds.extension.skript

import kotlin.jvm.optionals.getOrNull
import net.dzikoysk.funnyguilds.event.FunnyEvent
import net.dzikoysk.funnyguilds.event.guild.GuildBanEvent
import net.dzikoysk.funnyguilds.event.guild.GuildBaseChangeEvent
import net.dzikoysk.funnyguilds.event.guild.GuildChatEvent
import net.dzikoysk.funnyguilds.event.guild.GuildEntityExplodeEvent
import net.dzikoysk.funnyguilds.event.guild.GuildEvent
import net.dzikoysk.funnyguilds.event.guild.GuildExtendValidityEvent
import net.dzikoysk.funnyguilds.event.guild.GuildHeartLivesChangeEvent
import net.dzikoysk.funnyguilds.event.guild.GuildLifeGainEvent
import net.dzikoysk.funnyguilds.event.guild.GuildLivesChangeEvent
import net.dzikoysk.funnyguilds.event.guild.GuildMoveEvent
import net.dzikoysk.funnyguilds.event.guild.GuildPreChatEvent
import net.dzikoysk.funnyguilds.event.guild.GuildPreRenameEvent
import net.dzikoysk.funnyguilds.event.guild.GuildPreTagChangeEvent
import net.dzikoysk.funnyguilds.event.guild.GuildRenameEvent
import net.dzikoysk.funnyguilds.event.guild.GuildRoleChangeEvent
import net.dzikoysk.funnyguilds.event.guild.GuildTagChangeEvent
import net.dzikoysk.funnyguilds.event.guild.ally.GuildAllyEvent
import net.dzikoysk.funnyguilds.event.guild.member.GuildMemberEvent
import net.dzikoysk.funnyguilds.event.rank.AbstractRankEvent
import net.dzikoysk.funnyguilds.guild.Guild
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer
import org.bukkit.Location
import org.bukkit.block.Block
import org.bukkit.entity.Player
import org.bukkit.event.Event
import org.skriptlang.skript.bukkit.lang.eventvalue.EventValue
import org.skriptlang.skript.bukkit.lang.eventvalue.EventValueRegistry

internal fun registerDefaults(registry: EventValueRegistry) {
    registry.register(EventValue.simple(FunnyEvent::class.java, Player::class.java) { it.doer.getOrNull()?.online() })
    registry.register(EventValue.simple(GuildRoleChangeEvent::class.java, Player::class.java) { it.actor?.online() })
    registry.register(EventValue.simple(GuildEvent::class.java, Guild::class.java, GuildEvent::getGuild))
    registry.register(EventValue.simple(GuildRoleChangeEvent::class.java, Guild::class.java, GuildRoleChangeEvent::getGuild))
    registry.register(EventValue.simple(FunnyEvent::class.java, FunnyEvent.EventCause::class.java, FunnyEvent::getEventCause))
}

private inline fun <reified E : Event, reified T : Any> Syntax.field(
    pattern: String,
    crossinline read: E.() -> T?
) = value<T>(pattern, events = listOf(E::class.java)) { (event as E).read() }

internal fun Syntax.eventValues() {
    field<FunnyEvent, FunnyEvent.EventCause>("[event-]cause") { eventCause }
    value<Player>("doer", events = listOf(FunnyEvent::class.java, GuildRoleChangeEvent::class.java)) {
        when (val e = event) {
            is FunnyEvent -> e.doer.getOrNull()?.online()
            is GuildRoleChangeEvent -> e.actor?.online()
            else -> null
        }
    }
    field<GuildRoleChangeEvent, Guild>("[event-]guild") { guild }
    field<GuildEvent, Guild>("[(event|created|deleted|banned|unbanned|moved|renamed|retaged|retagged|enlarged|entered|leaved|left)( |-)]guild") { guild }
    field<GuildTagChangeEvent, Guild>("guild with changed tag") { guild }
    field<GuildAllyEvent, Guild>("(allied( |-)guild|ally)") { alliedGuild }
    field<GuildMemberEvent, Player>("member") { member.online() }
    field<GuildBanEvent, String>("reason") { reason }
    field<GuildBanEvent, Number>("time") { time.toMillis() }
    field<GuildExtendValidityEvent, Number>("[extend( |-)]time") { extendTime.toMillis() }
    field<GuildMoveEvent, Location>("[new( |-)]location") { newLocation.clone() }
    field<GuildBaseChangeEvent, Location>("[new( |-)][base( |-)]location") { newBaseLocation.clone() }
    val lives = listOf(GuildLivesChangeEvent::class.java, GuildHeartLivesChangeEvent::class.java, GuildLifeGainEvent::class.java)
    value<Number>("[new( |-)]lives", events = lives) {
        when (val e = event) {
            is GuildLivesChangeEvent -> e.newLives
            is GuildHeartLivesChangeEvent -> e.newHeartLives
            is GuildLifeGainEvent -> e.livesAfter
            else -> null
        }
    }
    values<Block>("[affected( |-)]blocks", events = listOf(GuildEntityExplodeEvent::class.java)) {
        (event as GuildEntityExplodeEvent).affectedBlocks
    }

    for (state in listOf("old", "new")) {
        value<String>("$state( |-)name", events = listOf(GuildRenameEvent::class.java, GuildPreRenameEvent::class.java)) {
            when (val e = event) {
                is GuildRenameEvent -> if (state == "old") e.oldName else e.newName
                is GuildPreRenameEvent -> if (state == "old") e.oldName else e.newName
                else -> null
            }
        }
        value<String>("$state( |-)tag", events = listOf(GuildTagChangeEvent::class.java, GuildPreTagChangeEvent::class.java)) {
            when (val e = event) {
                is GuildTagChangeEvent -> if (state == "old") e.oldTag else e.newTag
                is GuildPreTagChangeEvent -> if (state == "old") e.oldTag else e.newTag
                else -> null
            }
        }
    }

    val chat = listOf(GuildPreChatEvent::class.java, GuildChatEvent::class.java)
    value<String>("[chat( |-)]message", events = chat) {
        val input = when (val e = event) {
            is GuildPreChatEvent -> e.inputMessage
            is GuildChatEvent -> e.inputMessage
            else -> return@value null
        }
        PlainTextComponentSerializer.plainText().serialize(input)
    }
    value<String>("[chat( |-)]type", events = chat) {
        when (val e = event) {
            is GuildPreChatEvent -> e.type.name
            is GuildChatEvent -> e.type.name
            else -> null
        }
    }
    values<Guild>("[message( |-)]receivers", events = chat) {
        when (val e = event) {
            is GuildPreChatEvent -> e.receivers
            is GuildChatEvent -> e.receivers
            else -> emptyList()
        }
    }

    field<AbstractRankEvent, Player>("affected( |-)player") { affected.online() }
    value<Number>("[(rank|ranking)] change", events = rankEvents.values.toList()) { (event as AbstractRankEvent).delta() }
    for ((stat, type) in rankEvents) {
        val events = listOf(type)
        value<Number>("[(rank|ranking)] $stat( |-)change", events = events) { (event as AbstractRankEvent).delta() }
        value<Player>("$stat( |-)change( |-)(player|doer)", events = events) { (event as FunnyEvent).doer.getOrNull()?.online() }
        value<Player>("$stat( |-)change( |-)affected( |-)player", events = events) { (event as AbstractRankEvent).affected.online() }
    }
}
