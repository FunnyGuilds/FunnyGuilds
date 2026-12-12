package net.dzikoysk.funnyguilds.user

internal interface UserRepository {

    fun save(user: User)

    fun findUserById(id: UserId): User?

    fun findUsersByName(name: String): List<User>

    fun updateName(id: UserId, name: String)

}
