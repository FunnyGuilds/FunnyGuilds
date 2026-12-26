package net.dzikoysk.funnyguilds.extension.skript.domain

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

internal fun FunnyGuilds.refreshNameTag(user: User) {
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

internal fun Guild.transferOwnership(user: User) {
    if (!canMove(user) || !handle(GuildMemberLeaderEvent(CONSOLE, null, this, user)) || !canMove(user)) return
    removeDeputy(user)
    owner = user
}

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
