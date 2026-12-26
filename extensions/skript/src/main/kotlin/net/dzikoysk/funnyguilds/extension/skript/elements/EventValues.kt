package net.dzikoysk.funnyguilds.extension.skript.elements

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
import net.dzikoysk.funnyguilds.extension.skript.domain.delta
import net.dzikoysk.funnyguilds.extension.skript.domain.online
import net.dzikoysk.funnyguilds.extension.skript.registration.Syntax
import net.dzikoysk.funnyguilds.guild.Guild
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer
import org.bukkit.Location
import org.bukkit.block.Block
import org.bukkit.entity.Player

internal fun Syntax.eventValues() {
    defaultValue<FunnyEvent, Player> { doer.getOrNull()?.online() }
    defaultValue<GuildRoleChangeEvent, Player> { actor?.online() }
    defaultValue<GuildEvent, Guild> { guild }
    defaultValue<GuildRoleChangeEvent, Guild> { guild }
    defaultValue<FunnyEvent, FunnyEvent.EventCause> { eventCause }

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
