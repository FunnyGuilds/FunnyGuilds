package net.dzikoysk.funnyguilds.user._infra

import com.dzikoysk.sqiffy.SqiffyDatabase
import com.dzikoysk.sqiffy.dsl.eq
import net.dzikoysk.funnyguilds.user.User
import net.dzikoysk.funnyguilds.user.UserId
import net.dzikoysk.funnyguilds.user.UserRepository
import net.dzikoysk.funnyguilds.user.toUser
import net.dzikoysk.funnyguilds.user.userNameKey

internal class SqlUserRepository(private val database: SqiffyDatabase<*>) : UserRepository {

    override fun save(user: User) {
        database
            .insert(UserTable)
            .values(user)
            .execute()
    }

    override fun findUserById(id: UserId): User? =
        database
            .select(UserTable)
            .where { UserTable.id eq id.value }
            .map { it.toUser() }
            .firstOrNull()

    override fun findUsersByName(name: String): List<User> =
        database
            .select(UserTable)
            .where { UserTable.nameKey eq userNameKey(name) }
            .map { it.toUser() }
            .toList()

    override fun updateName(id: UserId, name: String) {
        database
            .update(UserTable) {
                it[UserTable.name] = name
                it[UserTable.nameKey] = userNameKey(name)
            }
            .where { UserTable.id eq id.value }
            .execute()
    }

}
