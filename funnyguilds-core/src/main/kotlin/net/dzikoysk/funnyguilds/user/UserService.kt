package net.dzikoysk.funnyguilds.user

import net.dzikoysk.funnyguilds.FunnyComponent
import net.dzikoysk.funnyguilds.user.model.User
import net.dzikoysk.funnyguilds.user.model.UserId
import net.dzikoysk.funnyguilds.user.model.UserRepository

class UserService(
    private val userRepository: UserRepository
) : FunnyComponent {

    internal fun syncProfile(id: UserId, name: String) {
        when (val user = getUser(id)) {
            null -> createUser(id, name)
            else -> updateName(user, name)
        }
    }

    fun createUser(id: UserId, name: String): User =
        userRepository.createUser(id, name)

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
