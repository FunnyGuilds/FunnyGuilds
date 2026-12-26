package net.dzikoysk.funnyguilds.extension.skript.elements

import net.dzikoysk.funnyguilds.FunnyGuilds
import net.dzikoysk.funnyguilds.extension.skript.domain.activeGuild
import net.dzikoysk.funnyguilds.extension.skript.domain.deputy
import net.dzikoysk.funnyguilds.extension.skript.domain.guild
import net.dzikoysk.funnyguilds.extension.skript.domain.join
import net.dzikoysk.funnyguilds.extension.skript.domain.kick
import net.dzikoysk.funnyguilds.extension.skript.domain.refreshNameTag
import net.dzikoysk.funnyguilds.extension.skript.domain.transferOwnership
import net.dzikoysk.funnyguilds.extension.skript.domain.user
import net.dzikoysk.funnyguilds.extension.skript.registration.Syntax

internal fun Syntax.membershipEffects(plugin: FunnyGuilds) {
    val target = "%object%['s] [guild]['s]"
    effect("set $PLAYER guild to %object%", "add %offlineplayer% to $target members") {
        val user = plugin.user(this[0]) ?: return@effect
        val destination = plugin.guild(this[1]) ?: return@effect
        if (plugin.guildManager.join(user, destination)) plugin.refreshNameTag(user)
    }
    effect("remove %offlineplayer% from $target members") {
        val user = plugin.user(this[0]) ?: return@effect
        val guild = plugin.activeGuild(this[1]) ?: return@effect
        if (guild.kick(user)) plugin.refreshNameTag(user)
    }
    effect("set $target owner to %offlineplayer%") {
        plugin.activeGuild(this[0])?.transferOwnership(plugin.user(this[1]) ?: return@effect)
    }
    effect("add %offlineplayer% to $target deputies") {
        plugin.activeGuild(this[1])?.deputy(plugin.user(this[0]) ?: return@effect, true)
    }
    effect("remove %offlineplayer% from $target deputies") {
        plugin.activeGuild(this[1])?.deputy(plugin.user(this[0]) ?: return@effect, false)
    }
}
