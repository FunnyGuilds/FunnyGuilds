package net.dzikoysk.funnyguilds.extension.skript.elements

import ch.njol.skript.lang.Expression
import ch.njol.skript.lang.Literal
import ch.njol.skript.lang.Variable
import net.dzikoysk.funnyguilds.extension.skript.domain.Stat
import net.dzikoysk.funnyguilds.guild.Guild

internal const val PLAYER = "%offlineplayer%['s]"
internal const val PLAYER_RANK = "$PLAYER [(rank|ranking)]"
internal val Stat.plural get() = name.lowercase() + "s"

/** Player and location sources require the explicit guild keyword. */
internal fun guildProperties(property: String) = arrayOf(
    "%object%['s] guild['s] $property",
    "%guild/string%['s] $property"
)

// Plain variable existence and deletion belong to Skript, regardless of the runtime value.
internal fun acceptsBareGuild(input: Expression<*>): Boolean {
    val source = input.source
    return source !is Variable<*> && (source.returnType == Guild::class.java || source is Literal<*>)
}
