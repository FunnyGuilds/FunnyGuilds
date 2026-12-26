package net.dzikoysk.funnyguilds.extension.skript.domain

import net.dzikoysk.funnyguilds.event.FunnyEvent.EventCause.CONSOLE
import net.dzikoysk.funnyguilds.event.SimpleEventHandler
import net.dzikoysk.funnyguilds.event.rank.AbstractRankEvent
import net.dzikoysk.funnyguilds.event.rank.AssistsChangeEvent
import net.dzikoysk.funnyguilds.event.rank.DeathsChangeEvent
import net.dzikoysk.funnyguilds.event.rank.KillsChangeEvent
import net.dzikoysk.funnyguilds.event.rank.LogoutsChangeEvent
import net.dzikoysk.funnyguilds.event.rank.PointsChangeEvent
import net.dzikoysk.funnyguilds.user.User
import net.dzikoysk.funnyguilds.user.UserRank

internal enum class Stat(
    val read: (UserRank) -> Int,
    private val write: (UserRank, Int) -> Unit,
    private val change: (User, Int) -> AbstractRankEvent
) {
    POINT(UserRank::getPoints, UserRank::setPoints, { user, delta -> PointsChangeEvent(CONSOLE, user, user, delta) }),
    KILL(UserRank::getKills, UserRank::setKills, { user, delta -> KillsChangeEvent(CONSOLE, user, user, delta) }),
    DEATH(UserRank::getDeaths, UserRank::setDeaths, { user, delta -> DeathsChangeEvent(CONSOLE, user, user, delta) }),
    ASSIST(UserRank::getAssists, UserRank::setAssists, { user, delta -> AssistsChangeEvent(CONSOLE, user, user, delta) }),
    LOGOUT(UserRank::getLogouts, UserRank::setLogouts, { user, delta -> LogoutsChangeEvent(CONSOLE, user, user, delta) });

    fun apply(user: User, operation: Operation, amount: Int) {
        val delta = operation.delta(read(user.rank), amount) ?: return
        val event = change(user, delta)
        if (!SimpleEventHandler.handle(event)) return
        // Listeners can modify the delta or change the rank while handling the event.
        val adjusted = event.delta() ?: return
        val next = read(user.rank).toLong() + adjusted
        write(user.rank, next.coerceIn(0, Int.MAX_VALUE.toLong()).toInt())
    }
}

internal fun AbstractRankEvent.delta(): Int? = when (this) {
    is PointsChangeEvent -> pointsChange
    is KillsChangeEvent -> killsChange
    is DeathsChangeEvent -> deathsChange
    is AssistsChangeEvent -> assistsChange
    is LogoutsChangeEvent -> logoutsChange
    else -> null
}

internal enum class Operation {
    SET, ADD, REMOVE;

    fun delta(current: Int, amount: Int): Int? = when (this) {
        SET -> (amount.toLong() - current).asInt()
        ADD -> amount
        REMOVE -> (-amount.toLong()).asInt()
    }
}
