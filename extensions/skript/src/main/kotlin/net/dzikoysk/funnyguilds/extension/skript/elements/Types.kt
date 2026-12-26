package net.dzikoysk.funnyguilds.extension.skript.elements

import ch.njol.skript.classes.ClassInfo
import ch.njol.skript.classes.Parser
import ch.njol.skript.classes.Serializer
import ch.njol.skript.lang.ParseContext
import ch.njol.skript.registrations.Classes
import ch.njol.yggdrasil.Fields
import java.io.StreamCorruptedException
import java.util.UUID
import kotlin.jvm.optionals.getOrNull
import net.dzikoysk.funnyguilds.FunnyGuilds
import net.dzikoysk.funnyguilds.event.FunnyEvent.EventCause
import net.dzikoysk.funnyguilds.guild.Guild

internal fun registerTypes(plugin: FunnyGuilds) {
    Classes.registerClass(
        ClassInfo(Guild::class.java, "guild")
            .user("guilds?").name("Guild").since("5.0.1")
            .description("A FunnyGuilds guild. Persistent variables follow its UUID across renames.")
            .examples("set {homeGuild} to guild with tag \"FOX\"")
            .parser(object : Parser<Guild>() {
                override fun parse(input: String, context: ParseContext) = plugin.guildManager.findByName(input).getOrNull()
                override fun toString(value: Guild, flags: Int) = value.name
                override fun toVariableNameString(value: Guild) = value.name
            })
            .serializer(GuildSerializer(plugin))
    )
    Classes.registerClass(
        ClassInfo(EventCause::class.java, "cause")
            .user("causes?").name("FunnyGuilds cause").since("5.0.1")
            .description("Origin of an action: ADMIN, CONSOLE, SYSTEM, USER, COMBAT or UNKNOWN.")
            .examples("send \"%cause%\" to console")
            .parser(object : Parser<EventCause>() {
                override fun canParse(context: ParseContext) = context == ParseContext.PARSE || context == ParseContext.COMMAND
                override fun parse(input: String, context: ParseContext) = parseCause(input)
                override fun toString(value: EventCause, flags: Int) = value.name
                override fun toVariableNameString(value: EventCause) = value.name
            })
            .serializer(CauseSerializer())
    )
}

private fun parseCause(text: String) = EventCause.entries.firstOrNull { it.name.equals(text, ignoreCase = true) }

internal class GuildSerializer(private val plugin: FunnyGuilds) : Serializer<Guild>() {
    override fun mustSyncDeserialization() = true
    override fun canBeInstantiated() = false
    override fun serialize(value: Guild): Fields = Fields.singletonObject("uuid", value.uuid)

    override fun <E : Guild> deserialize(type: Class<E>, fields: Fields): E {
        val uuid = fields.getObject("uuid", UUID::class.java) ?: throw StreamCorruptedException("Missing guild UUID")
        val guild = plugin.guildManager.findByUuid(uuid).orElseThrow { StreamCorruptedException("Unknown guild $uuid") }
        return type.cast(guild)
    }
}

internal class CauseSerializer : Serializer<EventCause>() {
    override fun mustSyncDeserialization() = false
    override fun canBeInstantiated() = false
    override fun serialize(value: EventCause): Fields = Fields.singletonObject("cause", value.name)

    override fun <E : EventCause> deserialize(type: Class<E>, fields: Fields): E {
        val text = fields.getObject("cause", String::class.java) ?: throw StreamCorruptedException("Missing event cause")
        return type.cast(parseCause(text) ?: throw StreamCorruptedException("Unknown event cause $text"))
    }
}
