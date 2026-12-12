package net.dzikoysk.funnyguilds.guild

import com.dzikoysk.sqiffy.transaction.NoTransaction
import com.dzikoysk.sqiffy.transaction.Transaction

internal interface GuildRepository {

    fun save(guild: Guild, transaction: Transaction)

    fun findGuildById(id: GuildId, transaction: Transaction = NoTransaction): Guild?

    fun findGuildByName(name: GuildName, transaction: Transaction = NoTransaction): Guild?

    fun deleteGuild(id: GuildId, transaction: Transaction)

}

internal fun GuildRepository.requireGuild(id: GuildId, transaction: Transaction): Guild =
    checkNotNull(findGuildById(id, transaction)) { "Membership references missing guild ${id.value}." }
