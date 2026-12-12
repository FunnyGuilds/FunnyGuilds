package net.dzikoysk.funnyguilds.guild

import net.dzikoysk.funnyguilds.IntegrationTestSpecification
import net.dzikoysk.funnyguilds.guild.model.GuildName
import net.dzikoysk.funnyguilds.guild.model.MembershipRole
import net.dzikoysk.funnyguilds.guild.model.SqlMembershipRepository
import net.dzikoysk.funnyguilds.server.entity.FakePlayer
import net.dzikoysk.funnyguilds.user.model.UserId.Companion.toUserId
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import java.sql.SQLException
import java.util.UUID

internal class GuildIntegrationTest : IntegrationTestSpecification() {

    @Test
    fun `should create guild`() {
        // given: a player with user profile and guild name
        val player = createFakePlayerWithUserProfile()
        val guildName = "MONKE"

        // when: the player creates a guild using command
        val context = server.callCommand(player, "create $guildName")

        // then: guild should be created
        assertThat(context.messages).hasSize(1)
        assertThat(context.messages.first()).contains(guildName)

        val userGuild = funnyGuilds.getComponent<GuildService>().getGuild(player.toUserId())
        assertThat(userGuild).isNotNull
        assertThat(userGuild?.name).isEqualTo(guildName)

        val membership = SqlMembershipRepository(funnyGuilds.database).findMembershipByUser(player.toUserId())
        assertThat(membership?.role).isEqualTo(MembershipRole.OWNER)

        val storedRole = funnyGuilds.database.getJdbi().withHandle<String, Exception> { handle ->
            handle.createQuery("SELECT role FROM guild_memberships").mapTo(String::class.java).one()
        }
        assertThat(storedRole).isEqualTo("OWNER")
        val claims = funnyGuilds.database.getJdbi().withHandle<Int, Exception> { handle ->
            handle.createQuery("SELECT COUNT(*) FROM guild_regions").mapTo(Int::class.javaObjectType).one()
        }
        assertThat(claims).isZero()
    }

    @Test
    fun `should roll back guild creation when assigning the owner fails`() {
        // given: an owner without a persisted user profile
        val guildService = funnyGuilds.getComponent<GuildService>()
        val name = GuildName("NO_OWNER")
        val owner = FakePlayer()

        // when: the membership insert violates its foreign key
        assertThatThrownBy { guildService.createGuild(name, owner.toUserId(), owner.position) }
            .hasRootCauseInstanceOf(SQLException::class.java)
            .hasStackTraceContaining("FOREIGN KEY constraint failed")

        // then: the guild insert is rolled back
        assertThat(guildService.getGuild(name)).isNull()
    }

    @Test
    fun `should enforce a unique guild name and one membership`() {
        val owner = createFakePlayerWithUserProfile("Owner")
        val other = createFakePlayerWithUserProfile("Other")
        val guildService = funnyGuilds.getComponent<GuildService>()

        assertThat(server.callCommand(owner, "create").messages).containsExactly("Usage: /create {name}")
        server.callCommand(owner, "create Raven")
        assertThatThrownBy { guildService.createGuild(GuildName("raven"), other.toUserId(), other.position) }
            .isInstanceOf(GuildException::class.java)
            .hasMessageContaining("already exists")
        assertThatThrownBy { guildService.createGuild(GuildName("Other"), owner.toUserId(), owner.position) }
            .isInstanceOf(GuildException::class.java)
            .hasMessageContaining("already belongs")
    }

    @Test
    fun `should enforce guild name and membership constraints in SQLite after restart`() {
        // given: a persisted guild
        val owner = createFakePlayerWithUserProfile("Owner")
        server.callCommand(owner, "create Raven")
        restart()

        // then: direct writes cannot bypass the service rules
        funnyGuilds.database.getJdbi().useHandle<Exception> { handle ->
            assertThatThrownBy {
                handle.execute("INSERT INTO guilds (id, name, nameKey) VALUES (?, ?, ?)", UUID.randomUUID().toString(), "raven", "raven")
            }.hasStackTraceContaining("UNIQUE constraint failed: guilds.nameKey")
            assertThatThrownBy {
                handle.execute("INSERT INTO guild_memberships SELECT guildId, userId, 'MEMBER' FROM guild_memberships")
            }.hasStackTraceContaining("UNIQUE constraint failed: guild_memberships.userId")
        }
    }

    @Test
    fun `should match Polish guild names without changing their spelling`() {
        val owner = createFakePlayerWithUserProfile("Owner")
        val other = createFakePlayerWithUserProfile("Other")
        server.callCommand(owner, "create Łódź")
        server.callCommand(owner, "invite Other")

        assertThat(server.callCommand(other, "create łódź").messages).containsExactly("Guild with name łódź already exists!")
        assertThat(server.callCommand(other, "join łódź").messages).containsExactly("Joined Łódź.")
    }

}
