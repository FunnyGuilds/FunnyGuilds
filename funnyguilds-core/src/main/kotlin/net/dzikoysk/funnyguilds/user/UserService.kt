package net.dzikoysk.funnyguilds.user

import net.dzikoysk.funnyguilds.FunnyComponent

class UserService internal constructor(
    private val userRepository: UserRepository
) : FunnyComponent {

    internal fun syncProfile(id: UserId, name: String) {
        when (val user = getUser(id)) {
            null -> createUser(id, name)
            else -> updateName(user, name)
        }
    }

    fun createUser(id: UserId, name: String): User {
        val user = User(id = id.value, name = name, nameKey = userNameKey(name))
        userRepository.save(user)
        return user
    }

    fun getUser(id: UserId): User? =
        userRepository.findUserById(id)

    fun getUsersByName(name: String): List<User> =
        userRepository.findUsersByName(name)

    fun updateName(user: User, name: String) {
        if (user.name != name) {
            userRepository.updateName(UserId(user.id), name)
        }
    }

}
