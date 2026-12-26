package net.dzikoysk.funnyguilds.extension.skript.elements

import net.dzikoysk.funnyguilds.FunnyGuilds
import net.dzikoysk.funnyguilds.extension.skript.domain.Operation
import net.dzikoysk.funnyguilds.extension.skript.domain.Stat
import net.dzikoysk.funnyguilds.extension.skript.domain.asInt
import net.dzikoysk.funnyguilds.extension.skript.domain.user
import net.dzikoysk.funnyguilds.extension.skript.registration.Arguments
import net.dzikoysk.funnyguilds.extension.skript.registration.Syntax

internal fun Syntax.rankEffects(plugin: FunnyGuilds) {
    fun Arguments.changeRank(stat: Stat, operation: Operation, playerIndex: Int, amountIndex: Int) {
        val amount = value<Number>(amountIndex)?.asInt() ?: return
        val user = plugin.user(this[playerIndex]) ?: return
        stat.apply(user, operation, amount)
    }

    for (stat in Stat.entries) {
        val units = "%number% ${stat.name.lowercase()}[s]"
        effect("add $units to $PLAYER_RANK") { changeRank(stat, Operation.ADD, 1, 0) }
        effect("remove $units from $PLAYER_RANK") { changeRank(stat, Operation.REMOVE, 1, 0) }
        effect("set [(number|amount) of] $PLAYER_RANK ${stat.plural} to %number%") {
            changeRank(stat, Operation.SET, 0, 1)
        }
    }
}
