package net.dzikoysk.funnyguilds.region

import net.dzikoysk.funnyguilds.IntegrationTestSpecification
import net.dzikoysk.funnyguilds.guild.GuildError
import net.dzikoysk.funnyguilds.guild.GuildName
import net.dzikoysk.funnyguilds.guild.GuildService
import net.dzikoysk.funnyguilds.guild.event.GuildCreateEvent
import net.dzikoysk.funnyguilds.guild.event.GuildDeleteEvent
import net.dzikoysk.funnyguilds.guild.member.MembersService
import net.dzikoysk.funnyguilds.server.event.FunnyBlockChangeEvent
import net.dzikoysk.funnyguilds.server.event.FunnyEventPriority.HIGHEST
import net.dzikoysk.funnyguilds.server.event.FunnyEventPriority.LOW
import net.dzikoysk.funnyguilds.server.event.FunnyJoinEvent
import net.dzikoysk.funnyguilds.server.registerListener
import net.dzikoysk.funnyguilds.user.UserId.Companion.toUserId
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.jdbi.v3.core.statement.SqlLogger
import org.jdbi.v3.core.statement.StatementContext
import org.junit.jupiter.api.Test
import java.util.UUID

internal class RegionIntegrationTest : IntegrationTestSpecification() {

    override val regionsConfig = RegionsConfig(enabled = true, radius = 10)

    @Test
    fun `should claim and protect the guild region in its own world`() {
        val owner = createFakePlayerWithUserProfile("Owner")
        val member = createFakePlayerWithUserProfile("Member")
        val visitor = createFakePlayerWithUserProfile("Visitor")
        val edge = owner.position.copy(x = 10)

        server.callCommand(owner, "create Raven")
        server.callCommand(owner, "invite Member")
        server.callCommand(member, "join Raven")

        val guild = funnyGuilds.getComponent<GuildService>().getGuild(owner.toUserId())
        val regions = funnyGuilds.getComponent<RegionService>()
        assertThat(regions.getRegion(edge)?.guildId).isEqualTo(guild?.id)
        assertThat(regions.getRegion(edge.copy(x = 11))).isNull()

        assertThat(server.callEvent(FunnyBlockChangeEvent(visitor, edge)).cancelled).isTrue()
        assertThat(server.callEvent(FunnyBlockChangeEvent(member, edge)).cancelled).isFalse()
        assertThat(server.callEvent(FunnyBlockChangeEvent(visitor, edge.copy(worldId = UUID.randomUUID()))).cancelled).isFalse()
    }

    @Test
    fun `should roll back an overlapping guild and retain valid claims on restart`() {
        val owner = createFakePlayerWithUserProfile("Owner")
        val other = createFakePlayerWithUserProfile("Other")
        other.position = owner.position.copy(x = 20)
        server.callCommand(owner, "create Raven")

        // A later listener cannot undo a rejection after the region has declined the claim.
        server.registerListener(HIGHEST) { event: GuildCreateEvent -> event.cancelled = false }
        assertThat(server.callCommand(other, "create Eagle").messages)
            .containsExactly("That region overlaps another guild's region.")
        assertThat(funnyGuilds.getComponent<GuildService>().getGuild(GuildName.parse("Eagle").get())).isNull()
        assertThat(funnyGuilds.getComponent<GuildService>().getGuild(other.toUserId())).isNull()

        other.position = owner.position.copy(worldId = UUID.randomUUID())
        assertThat(server.callCommand(other, "create Eagle").messages).containsExactly("Created guild Eagle!")

        restart()
        server.callEvent(FunnyJoinEvent(owner))
        val regions = funnyGuilds.getComponent<RegionService>()
        val guilds = funnyGuilds.getComponent<GuildService>()
        val raven = requireNotNull(guilds.getGuild(GuildName.parse("Raven").get()))
        val eagle = requireNotNull(guilds.getGuild(GuildName.parse("Eagle").get()))
        assertThat(regions.getRegion(owner.position)?.guildId).isEqualTo(raven.id)
        assertThat(regions.getRegion(other.position)?.guildId).isEqualTo(eagle.id)
    }

    @Test
    fun `should remove a saved claim when deleting a guild with regions disabled`() {
        val owner = createFakePlayerWithUserProfile("Owner")
        val visitor = createFakePlayerWithUserProfile("Visitor")
        server.callCommand(owner, "create Raven")

        restart(RegionsConfig(enabled = false))
        server.callEvent(FunnyJoinEvent(owner))
        assertThat(server.callEvent(FunnyBlockChangeEvent(visitor, owner.position)).cancelled).isFalse()
        assertThat(server.callCommand(owner, "delete confirm").messages).containsExactly("Deleted guild Raven.")

        restart()
        server.callEvent(FunnyJoinEvent(owner))
        assertThat(funnyGuilds.getComponent<RegionService>().getRegion(owner.position)).isNull()
        assertThat(server.callCommand(owner, "create Raven").messages).containsExactly("Created guild Raven!")
    }

    @Test
    fun `should roll back a region written before a later listener cancels creation`() {
        val owner = createFakePlayerWithUserProfile("Owner")
        val calls = mutableListOf<String>()
        server.registerListener(HIGHEST) { event: GuildCreateEvent ->
            event.onCommit { calls.add("commit") }
            event.onRollback { calls.add("rollback") }
            event.cancelled = true
        }

        assertThat(server.callCommand(owner, "create Raven").messages).containsExactly("Guild creation was cancelled.")
        assertThat(calls).containsExactly("rollback")
        assertThat(funnyGuilds.getComponent<RegionService>().getRegion(owner.position)).isNull()
        assertThat(funnyGuilds.getComponent<GuildService>().getGuild(owner.toUserId())).isNull()

        restart()
        assertThat(funnyGuilds.getComponent<RegionService>().getRegion(owner.position)).isNull()
        assertThat(funnyGuilds.getComponent<GuildService>().getGuild(GuildName.parse("Raven").get())).isNull()
    }

    @Test
    fun `should protect blocks from committed membership changes without querying the database`() {
        val owner = createFakePlayerWithUserProfile("Owner")
        val guest = createFakePlayerWithUserProfile("Guest")
        server.callCommand(owner, "create Raven")
        server.callCommand(owner, "invite Guest")
        server.callCommand(guest, "join Raven")
        restart()
        server.callEvent(FunnyJoinEvent(owner))
        server.callEvent(FunnyJoinEvent(guest))

        var queries = 0
        funnyGuilds.database.getJdbi().setSqlLogger(object : SqlLogger {
            override fun logBeforeExecution(context: StatementContext) {
                queries++
            }
        })

        fun checkProtection(cancelled: Boolean) {
            val before = queries
            val change = server.callEvent(FunnyBlockChangeEvent(guest, owner.position))
            assertThat(change.cancelled).isEqualTo(cancelled)
            assertThat(queries).isEqualTo(before)
        }

        checkProtection(false)
        server.callCommand(owner, "gkick Guest")
        checkProtection(true)
        server.callCommand(owner, "invite Guest")
        server.callCommand(guest, "join Raven")
        checkProtection(false)
        server.callCommand(guest, "leave")
        checkProtection(true)
        server.callCommand(owner, "delete confirm")
        checkProtection(false)
    }

    @Test
    fun `should still protect a committed claim when an earlier callback fails`() {
        val owner = createFakePlayerWithUserProfile("Owner")
        server.registerListener(LOW) { event: GuildCreateEvent ->
            event.onCommit { error("Notification failed") }
        }

        assertThat(server.callCommand(owner, "create Raven").messages).containsExactly("Created guild Raven!")
        assertThat(funnyGuilds.getComponent<RegionService>().getRegion(owner.position)).isNotNull
    }

    @Test
    fun `should keep a claim protected when a later delete listener fails`() {
        val owner = createFakePlayerWithUserProfile("Owner")
        val visitor = createFakePlayerWithUserProfile("Visitor")
        server.callCommand(owner, "create Raven")
        val calls = mutableListOf<String>()
        server.registerListener(HIGHEST) { event: GuildDeleteEvent ->
            event.onCommit { calls.add("commit") }
            event.onRollback { calls.add("rollback") }
            error("Deletion interrupted")
        }

        assertThatThrownBy { server.callCommand(owner, "delete confirm") }
            .hasMessageContaining("Deletion interrupted")
        assertThat(calls).containsExactly("rollback")

        assertThat(server.callEvent(FunnyBlockChangeEvent(visitor, owner.position)).cancelled).isTrue()
        assertThat(server.callEvent(FunnyBlockChangeEvent(owner, owner.position)).cancelled).isFalse()
        restart()
        assertThat(server.callEvent(FunnyBlockChangeEvent(visitor, owner.position)).cancelled).isTrue()
    }

    @Test
    fun `should reject overlapping claims within the same transaction`() {
        val owner = createFakePlayerWithUserProfile("Owner")
        val other = createFakePlayerWithUserProfile("Other")
        val guilds = funnyGuilds.getComponent<GuildService>()

        val calls = mutableListOf<String>()
        server.registerListener(HIGHEST) { event: GuildCreateEvent ->
            event.onCommit { calls.add("commit ${event.guild.name}") }
            event.onRollback { calls.add("rollback ${event.guild.name}") }
        }

        val result = funnyGuilds.database.transaction {
            assertThat(guilds.createGuild(GuildName.parse("Raven").get(), owner.toUserId(), owner.position).isOk).isTrue()
            guilds.createGuild(GuildName.parse("Eagle").get(), other.toUserId(), other.position)
        }

        assertThat(result.error).isEqualTo(GuildError.CreationCancelled("That region overlaps another guild's region."))
        assertThat(calls).containsExactlyInAnyOrder("rollback Raven", "rollback Eagle")
        val members = funnyGuilds.getComponent<MembersService>()
        assertThat(members.getGuildId(owner.toUserId())).isNull()
        assertThat(members.getGuildId(other.toUserId())).isNull()
        assertThat(guilds.getGuild(GuildName.parse("Raven").get())).isNull()
        assertThat(guilds.getGuild(GuildName.parse("Eagle").get())).isNull()
        assertThat(funnyGuilds.getComponent<RegionService>().getRegion(owner.position)).isNull()
    }

    @Test
    fun `should not persist a rejected create command inside a guild listener`() {
        val owner = createFakePlayerWithUserProfile("Owner")
        val other = createFakePlayerWithUserProfile("Other")
        server.registerListener(HIGHEST) { event: GuildCreateEvent ->
            if (event.guild.name == "Raven") {
                assertThat(server.callCommand(other, "create Eagle").messages)
                    .containsExactly("Cannot change a guild inside another guild operation.")
            }
        }

        server.callCommand(owner, "create Raven")

        val guilds = funnyGuilds.getComponent<GuildService>()
        assertThat(guilds.getGuild(GuildName.parse("Raven").get())).isNotNull
        assertThat(guilds.getGuild(GuildName.parse("Eagle").get())).isNull()
        assertThat(guilds.getGuild(other.toUserId())).isNull()
    }

}
