package net.dzikoysk.funnyguilds.guild

sealed interface GuildError {

    data object InvalidName : GuildError
    data class NameTaken(val name: GuildName) : GuildError
    data class GuildNotFound(val name: GuildName) : GuildError
    data class CreationCancelled(val message: String) : GuildError
    data object NestedOperation : GuildError

    data object AlreadyMember : GuildError
    data object NotMember : GuildError
    data class MissingInvitation(val guildName: String) : GuildError
    data object OwnerCannotLeave : GuildError
    data object OwnerRequired : GuildError
    data object ManagerRequired : GuildError
    data object NotInYourGuild : GuildError
    data object CannotKick : GuildError
    data object CannotTargetSelf : GuildError

    data class MissingProfile(val name: String) : GuildError
    data class PlayerNotFound(val name: String) : GuildError
    data class AmbiguousPlayer(val name: String) : GuildError

}
