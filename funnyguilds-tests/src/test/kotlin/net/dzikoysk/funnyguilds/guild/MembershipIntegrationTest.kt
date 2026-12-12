package net.dzikoysk.funnyguilds.guild

import net.dzikoysk.funnyguilds.IntegrationTestSpecification
import net.dzikoysk.funnyguilds.guild.member.MembersService
import net.dzikoysk.funnyguilds.server.event.FunnyJoinEvent
import net.dzikoysk.funnyguilds.user.UserId.Companion.toUserId
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

internal class MembershipIntegrationTest : IntegrationTestSpecification() {

    @Test
    fun `should manage guild members and roles through commands after a restart`() {
        val owner = createFakePlayerWithUserProfile("Owner")
        val deputy = createFakePlayerWithUserProfile("Deputy")
        val member = createFakePlayerWithUserProfile("Member")
        val guest = createFakePlayerWithUserProfile("Guest")

        assertThat(server.callCommand(owner, "create Raven").messages).containsExactly("Created guild Raven!")
        assertThat(server.callCommand(guest, "join Raven").messages).containsExactly("You have no invitation to Raven.")
        server.callCommand(owner, "invite Deputy")
        server.callCommand(owner, "invite Guest")
        assertThat(server.callCommand(owner, "invite Guest").messages).containsExactly("Revoked the invitation for Guest.")
        server.callCommand(owner, "invite Guest")
        assertThat(server.callCommand(deputy, "join").messages).containsExactly("Guild invitations: Raven")
        assertThat(server.callCommand(deputy, "join Raven").messages).containsExactly("Joined Raven.")
        assertThat(server.callCommand(deputy, "invite Member").messages)
            .containsExactly("Only the guild owner and deputies can do that.")
        assertThat(server.callCommand(deputy, "gkick Owner").messages)
            .containsExactly("Only the guild owner and deputies can do that.")
        server.callCommand(owner, "deputy Deputy")
        server.callCommand(deputy, "invite Member")
        server.callCommand(member, "join Raven")

        restart()
        listOf(owner, deputy, member, guest).forEach { server.callEvent(FunnyJoinEvent(it)) }

        assertThat(server.callCommand(guest, "join").messages).containsExactly("Guild invitations: Raven")
        assertThat(server.callCommand(owner, "info").messages)
            .containsExactly("Raven: Owner (owner), Deputy (deputy), Member (member)")
        assertThat(server.callCommand(deputy, "gkick Owner").messages).containsExactly("You cannot kick this member.")
        assertThat(server.callCommand(owner, "leave").messages)
            .containsExactly("Transfer ownership or delete your guild before leaving.")
        assertThat(server.callCommand(deputy, "wyrzuc Member").messages).containsExactly("Kicked Member from Raven.")
        assertThat(server.callCommand(owner, "leader Deputy").messages).containsExactly("Deputy is now the guild owner.")
        assertThat(server.callCommand(owner, "leave").messages).containsExactly("Left Raven.")
        assertThat(server.callCommand(deputy, "delete").messages).containsExactly("Use /delete confirm to delete your guild.")
        assertThat(server.callCommand(deputy, "delete confirm").messages).containsExactly("Deleted guild Raven.")

        val guildService = funnyGuilds.getComponent<GuildService>()
        assertThat(guildService.getGuild(GuildName.parse("Raven").get())).isNull()
        assertThat(guildService.getGuild(deputy.toUserId())).isNull()
        assertThat(funnyGuilds.getComponent<MembersService>().getInvitations(guest.toUserId())).isEmpty()
    }

    @Test
    fun `should only let the owner change another guild member's role`() {
        val owner = createFakePlayerWithUserProfile("Owner")
        val deputy = createFakePlayerWithUserProfile("Deputy")
        server.callCommand(owner, "create Raven")
        server.callCommand(owner, "invite Deputy")
        server.callCommand(deputy, "join Raven")
        server.callCommand(owner, "deputy Deputy")

        for (command in listOf("leader", "deputy")) {
            assertThat(server.callCommand(deputy, "$command Owner").messages)
                .containsExactly("Only the guild owner can do that.")
            assertThat(server.callCommand(owner, "$command Owner").messages)
                .containsExactly("Choose another guild member.")
        }
        assertThat(server.callCommand(owner, "info").messages).containsExactly("Raven: Owner (owner), Deputy (deputy)")
    }

    @Test
    fun `should read pending membership changes without publishing them before commit`() {
        val owner = createFakePlayerWithUserProfile("Owner")
        val guest = createFakePlayerWithUserProfile("Guest")
        val members = funnyGuilds.getComponent<MembersService>()
        server.callCommand(owner, "create Raven")
        server.callCommand(owner, "invite Guest")

        val result = funnyGuilds.database.transaction {
            assertThat(members.join(guest.toUserId(), GuildName.parse("Raven").get()).isOk).isTrue()
            assertThat(members.getGuildId(guest.toUserId())).isNull()
            members.toggleInvitation(owner.toUserId(), guest.toUserId())
        }
        assertThat(result.error).isEqualTo(GuildError.AlreadyMember)

        assertThat(members.getGuildId(guest.toUserId())).isNull()
        assertThat(server.callCommand(guest, "join Raven").messages).containsExactly("Joined Raven.")
    }

    @Test
    fun `should only let managers kick lower ranked members of their own guild`() {
        val owner = createFakePlayerWithUserProfile("Owner")
        val deputy = createFakePlayerWithUserProfile("Deputy")
        val other = createFakePlayerWithUserProfile("Other")
        val outsider = createFakePlayerWithUserProfile("Outsider")
        server.callCommand(owner, "create Raven")
        server.callCommand(outsider, "create Eagle")
        for (player in listOf(deputy, other)) {
            server.callCommand(owner, "invite ${player.name}")
            server.callCommand(player, "join Raven")
            server.callCommand(owner, "deputy ${player.name}")
        }

        assertThat(server.callCommand(owner, "gkick Owner").messages).containsExactly("You cannot kick this member.")
        assertThat(server.callCommand(deputy, "gkick Deputy").messages).containsExactly("You cannot kick this member.")
        assertThat(server.callCommand(deputy, "gkick Other").messages).containsExactly("You cannot kick this member.")
        assertThat(server.callCommand(owner, "gkick Outsider").messages)
            .containsExactly("That player is not a member of your guild.")
        assertThat(server.callCommand(owner, "gkick Other").messages).containsExactly("Kicked Other from Raven.")
    }

    @Test
    fun `should check the kick permission for the Polish alias`() {
        val owner = createFakePlayerWithUserProfile("Owner")
        server.callCommand(owner, "create Raven")

        owner.permissions.clear()
        assertThat(server.callCommand(owner, "wyrzuc Owner").messages)
            .containsExactly("You do not have permission to use this command.")
        owner.permissions.add("funnyguilds.commands.kick")
        assertThat(server.callCommand(owner, "wyrzuc Owner").messages).containsExactly("You cannot kick this member.")
    }

    @Test
    fun `should clear other invitations on joining a guild or founding one`() {
        val owner = createFakePlayerWithUserProfile("Owner")
        val other = createFakePlayerWithUserProfile("Other")
        val guest = createFakePlayerWithUserProfile("Guest")
        server.callCommand(owner, "create Raven")
        server.callCommand(owner, "invite Other")
        server.callCommand(owner, "invite Guest")
        server.callCommand(other, "create Eagle")
        server.callCommand(other, "invite Guest")

        val members = funnyGuilds.getComponent<MembersService>()
        assertThat(members.getInvitations(other.toUserId())).isEmpty()
        assertThat(members.getInvitations(guest.toUserId()).map { it.name }).containsExactlyInAnyOrder("Raven", "Eagle")

        assertThat(server.callCommand(guest, "join eagle").messages).containsExactly("Joined Eagle.")
        assertThat(members.getInvitations(guest.toUserId())).isEmpty()
    }

    @Test
    fun `should distinguish ambiguous offline names and prefer the online player`() {
        val owner = createFakePlayerWithUserProfile("Owner")
        createFakePlayerWithUserProfile("Guest")
        val guest = createFakePlayerWithUserProfile("Guest")
        server.callCommand(owner, "create Raven")
        restart()
        server.callEvent(FunnyJoinEvent(owner))

        assertThat(server.callCommand(owner, "invite Guest").messages)
            .containsExactly("Multiple offline profiles match Guest. Ask the player to join the server.")
        server.callEvent(FunnyJoinEvent(guest))
        assertThat(server.callCommand(owner, "invite Guest").messages).containsExactly("Invited Guest to Raven.")
        assertThat(guest.messages).containsExactly("You were invited to Raven. Use /join Raven.")
        assertThat(server.callCommand(guest, "join Raven").messages).containsExactly("Joined Raven.")
    }

}
