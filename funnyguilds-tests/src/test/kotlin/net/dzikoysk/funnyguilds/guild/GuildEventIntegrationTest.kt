package net.dzikoysk.funnyguilds.guild

import net.dzikoysk.funnyguilds.IntegrationTestSpecification
import net.dzikoysk.funnyguilds.data.afterCommit
import net.dzikoysk.funnyguilds.guild.event.GuildCreateEvent
import net.dzikoysk.funnyguilds.guild.event.GuildDeleteEvent
import net.dzikoysk.funnyguilds.guild.member.MembersService
import net.dzikoysk.funnyguilds.server.event.FunnyEventPriority.NORMAL
import net.dzikoysk.funnyguilds.server.event.FunnyJoinEvent
import net.dzikoysk.funnyguilds.server.event.TransactionalEvent
import net.dzikoysk.funnyguilds.server.registerListener
import net.dzikoysk.funnyguilds.user.UserId.Companion.toUserId
import net.dzikoysk.funnyguilds.user.UserService
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

internal class GuildEventIntegrationTest : IntegrationTestSpecification() {

    @Test
    fun `should defer guild event callbacks until the enclosing transaction commits`() {
        val owner = createFakePlayerWithUserProfile("Owner")
        val guilds = funnyGuilds.getComponent<GuildService>()
        val members = funnyGuilds.getComponent<MembersService>()
        val calls = mutableListOf<String>()
        server.registerListener(NORMAL) { event: TransactionalEvent ->
            event.onCommit { calls.add("commit") }
            event.onRollback { calls.add("rollback") }
        }
        server.registerListener(NORMAL) { event: GuildCreateEvent ->
            event.onCommit {
                assertThat(members.getGuildId(owner.toUserId())?.value).isEqualTo(event.guild.id)
                calls.add("created")
            }
        }
        server.registerListener(NORMAL) { event: GuildDeleteEvent ->
            event.onCommit {
                assertThat(members.getGuildId(owner.toUserId())).isNull()
                calls.add("deleted")
            }
        }

        funnyGuilds.database.transaction {
            guilds.createGuild(GuildName.parse("Raven").get(), owner.toUserId(), owner.position)
            assertThat(calls).isEmpty()
        }
        assertThat(calls).containsExactly("commit", "created")

        funnyGuilds.database.transaction {
            guilds.deleteGuild(owner.toUserId())
            assertThat(calls).containsExactly("commit", "created")
        }
        assertThat(calls).containsExactly("commit", "created", "commit", "deleted")
    }

    @Test
    fun `should run event and database callbacks in registration order`() {
        val owner = createFakePlayerWithUserProfile("Owner")
        val calls = mutableListOf<String>()
        server.registerListener(NORMAL) { event: GuildCreateEvent ->
            event.onCommit { calls.add("first") }
            funnyGuilds.database.transaction { transaction ->
                transaction.afterCommit { calls.add("second") }
            }
            event.onCommit { calls.add("third") }
        }

        server.callCommand(owner, "create Raven")

        assertThat(calls).containsExactly("first", "second", "third")
    }

    @Test
    fun `should roll back cancelled creation and preserve invitations`() {
        val owner = createFakePlayerWithUserProfile("Owner")
        val guest = createFakePlayerWithUserProfile("Guest")
        val guilds = funnyGuilds.getComponent<GuildService>()
        val members = funnyGuilds.getComponent<MembersService>()
        server.callCommand(owner, "create Raven")
        server.callCommand(owner, "invite Guest")
        server.registerListener(NORMAL) { event: GuildCreateEvent ->
            event.cancelled = true
            event.cancellationMessage = "Blocked"
        }

        val name = GuildName.parse("Eagle").get()
        val result = guilds.createGuild(name, guest.toUserId(), guest.position)

        assertThat(result.error).isEqualTo(GuildError.CreationCancelled("Blocked"))
        assertThat(guilds.getGuild(name)).isNull()
        assertThat(members.getGuildId(guest.toUserId())).isNull()
        assertThat(members.join(guest.toUserId(), GuildName.parse("Raven").get()).get().name).isEqualTo("Raven")
    }

    @Test
    fun `should roll back later writes even when a caller handles an error inside a transaction`() {
        val owner = createFakePlayerWithUserProfile("Owner")
        val guilds = funnyGuilds.getComponent<GuildService>()
        val members = funnyGuilds.getComponent<MembersService>()
        val name = GuildName.parse("Raven").get()
        val calls = mutableListOf<String>()
        server.registerListener(NORMAL) { event: GuildCreateEvent ->
            event.onCommit { calls.add("commit") }
            event.onRollback { calls.add("rollback") }
        }

        funnyGuilds.database.transaction {
            assertThat(guilds.createGuild(name, owner.toUserId(), owner.position).isOk).isTrue()
            assertThat(members.leave(owner.toUserId()).error).isEqualTo(GuildError.OwnerCannotLeave)
            assertThat(calls).isEmpty()
            server.callEvent(FunnyJoinEvent(owner.copy(name = "Renamed")))
        }

        assertThat(calls).containsExactly("rollback")
        assertThat(guilds.getGuild(name)).isNull()
        assertThat(members.getGuildId(owner.toUserId())).isNull()
        assertThat(funnyGuilds.getComponent<UserService>().getUser(owner.toUserId())?.name).isEqualTo("Owner")
    }

    @Test
    fun `should reject membership commands during guild creation`() {
        val owner = createFakePlayerWithUserProfile("Owner")
        val guest = createFakePlayerWithUserProfile("Guest")
        server.registerListener(NORMAL) { _: GuildCreateEvent ->
            assertThat(server.callCommand(owner, "invite Guest").messages)
                .containsExactly("Cannot change a guild inside another guild operation.")
        }

        assertThat(server.callCommand(owner, "create Raven").messages).containsExactly("Created guild Raven!")
        assertThat(funnyGuilds.getComponent<MembersService>().getInvitations(guest.toUserId())).isEmpty()
        assertThat(server.callCommand(owner, "invite Guest").messages).containsExactly("Invited Guest to Raven.")
    }

    @Test
    fun `should run only rollback callbacks when the enclosing transaction fails after creation`() {
        val owner = createFakePlayerWithUserProfile("Owner")
        val guilds = funnyGuilds.getComponent<GuildService>()
        val calls = mutableListOf<String>()
        server.registerListener(NORMAL) { event: GuildCreateEvent ->
            event.onCommit { calls.add("commit") }
            event.onRollback { calls.add("rollback") }
        }

        assertThatThrownBy {
            funnyGuilds.database.transaction {
                guilds.createGuild(GuildName.parse("Raven").get(), owner.toUserId(), owner.position)
                assertThat(calls).isEmpty()
                error("Outer transaction failed")
            }
        }.hasMessageContaining("Outer transaction failed")

        assertThat(calls).containsExactly("rollback")
        assertThat(guilds.getGuild(GuildName.parse("Raven").get())).isNull()
    }

}
