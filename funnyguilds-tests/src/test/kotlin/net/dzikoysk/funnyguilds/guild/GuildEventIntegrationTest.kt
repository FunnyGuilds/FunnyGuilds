package net.dzikoysk.funnyguilds.guild

import net.dzikoysk.funnyguilds.IntegrationTestSpecification
import net.dzikoysk.funnyguilds.data.afterCommit
import net.dzikoysk.funnyguilds.guild.event.GuildCreateEvent
import net.dzikoysk.funnyguilds.guild.event.GuildDeleteEvent
import net.dzikoysk.funnyguilds.guild.model.GuildName
import net.dzikoysk.funnyguilds.server.event.FunnyEventPriority.NORMAL
import net.dzikoysk.funnyguilds.server.event.TransactionalEvent
import net.dzikoysk.funnyguilds.server.registerListener
import net.dzikoysk.funnyguilds.user.model.UserId.Companion.toUserId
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
            guilds.createGuild(GuildName("Raven"), owner.toUserId(), owner.position)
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
                guilds.createGuild(GuildName("Raven"), owner.toUserId(), owner.position)
                assertThat(calls).isEmpty()
                error("Outer transaction failed")
            }
        }.hasMessageContaining("Outer transaction failed")

        assertThat(calls).containsExactly("rollback")
        assertThat(guilds.getGuild(GuildName("Raven"))).isNull()
    }

}
