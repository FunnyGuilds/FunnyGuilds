package net.dzikoysk.funnyguilds.extension.skript

import kotlin.jvm.optionals.getOrNull
import net.dzikoysk.funnyguilds.FunnyGuilds
import net.dzikoysk.funnyguilds.event.FunnyEvent.EventCause.CONSOLE
import net.dzikoysk.funnyguilds.event.SimpleEventHandler.handle
import net.dzikoysk.funnyguilds.event.guild.member.GuildMemberDeputyEvent
import net.dzikoysk.funnyguilds.event.guild.member.GuildMemberJoinEvent
import net.dzikoysk.funnyguilds.event.guild.member.GuildMemberKickEvent
import net.dzikoysk.funnyguilds.event.guild.member.GuildMemberLeaderEvent
import net.dzikoysk.funnyguilds.event.guild.member.GuildMemberLeaveEvent
import net.dzikoysk.funnyguilds.feature.scoreboard.ScoreboardGlobalUpdateUserSyncTask
import net.dzikoysk.funnyguilds.guild.Guild
import net.dzikoysk.funnyguilds.guild.GuildManager
import net.dzikoysk.funnyguilds.user.User

internal fun Syntax.membershipEffects() {
    val target = "%object%['s] [guild]['s]"
    effect("set $PLAYER guild to %object%", "add %offlineplayer% to $target members") {
        val user = plugin.user(this[0]) ?: return@effect
        val destination = plugin.guild(this[1]) ?: return@effect
        if (plugin.guildManager.join(user, destination)) plugin.refresh(user)
    }
    effect("remove %offlineplayer% from $target members") {
        val user = plugin.user(this[0]) ?: return@effect
        val guild = plugin.activeGuild(this[1]) ?: return@effect
        if (guild.kick(user)) plugin.refresh(user)
    }
    effect("set $target owner to %offlineplayer%") {
        val guild = plugin.activeGuild(this[0]) ?: return@effect
        val user = plugin.user(this[1]) ?: return@effect
        if (!guild.canMove(user) || !handle(GuildMemberLeaderEvent(CONSOLE, null, guild, user)) || !guild.canMove(user)) return@effect
        guild.removeDeputy(user)
        guild.owner = user
    }
    effect("add %offlineplayer% to $target deputies") {
        plugin.activeGuild(this[1])?.deputy(plugin.user(this[0]) ?: return@effect, true)
    }
    effect("remove %offlineplayer% from $target deputies") {
        plugin.activeGuild(this[1])?.deputy(plugin.user(this[0]) ?: return@effect, false)
    }
}

private fun FunnyGuilds.refresh(user: User) {
    individualNameTagManager.ifPresent { scheduleFunnyTasks(ScoreboardGlobalUpdateUserSyncTask(it, user)) }
}

/** Give both guilds a veto before removing membership or the old role. */
internal fun GuildManager.join(user: User, destination: Guild): Boolean {
    val previous = user.guild.getOrNull()
    fun canTransfer() = user.guild.getOrNull() === previous && !user.isOwner &&
        (previous == null || isCurrent(previous) && previous.isMember(user)) &&
        isCurrent(destination) && !destination.isMember(user)

    if (previous == destination || !canTransfer()) return false
    if (previous != null && (!handle(GuildMemberLeaveEvent(CONSOLE, null, previous, user)) || !canTransfer())) return false
    if (!handle(GuildMemberJoinEvent(CONSOLE, null, destination, user)) || !canTransfer()) return false
    previous?.removeMember(user)
    destination.addMember(user)
    user.setGuild(destination)
    return true
}

private fun Guild.canMove(user: User) = user.guild.getOrNull() === this && isMember(user) && !isOwner(user)

internal fun Guild.kick(user: User): Boolean {
    if (!canMove(user) || !handle(GuildMemberKickEvent(CONSOLE, null, this, user)) || !canMove(user)) return false
    removeMember(user)
    user.removeGuild()
    return true
}

internal fun Guild.deputy(user: User, promote: Boolean) {
    if (!canMove(user) || isDeputy(user) == promote) return
    if (!handle(GuildMemberDeputyEvent(CONSOLE, null, this, user)) || !canMove(user)) return
    if (promote) addDeputy(user) else removeDeputy(user)
}
