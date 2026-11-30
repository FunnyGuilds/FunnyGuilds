package net.dzikoysk.funnyguilds.guild

import net.dzikoysk.funnyguilds.FunnyGuildsVersion.V_5_0_0
import net.dzikoysk.funnyguilds.IntegrationTestSpecification
import net.dzikoysk.funnyguilds.guild.model.GuildId
import net.dzikoysk.funnyguilds.guild.model.GuildName
import net.dzikoysk.funnyguilds.guild.model.MembershipRole
import net.dzikoysk.funnyguilds.guild.model.SqlMembershipRepository
import net.dzikoysk.funnyguilds.region.RegionService
import net.dzikoysk.funnyguilds.region.RegionsConfig
import net.dzikoysk.funnyguilds.server.entity.FakePlayer
import net.dzikoysk.funnyguilds.server.event.FunnyJoinEvent
import net.dzikoysk.funnyguilds.user.model.UserId.Companion.toUserId
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import java.sql.SQLIntegrityConstraintViolationException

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
        assertThat(funnyGuilds.getComponent<RegionService>().getRegion(player.position)).isNull()
    }

    @Test
    fun `should roll back guild creation when assigning the owner fails`() {
        // given: an owner without a persisted user profile
        val guildService = funnyGuilds.getComponent<GuildService>()
        val name = GuildName("NO_OWNER")
        val owner = FakePlayer()

        // when: the membership insert violates its foreign key
        assertThatThrownBy { guildService.createGuild(name, owner.toUserId(), owner.position) }
            .hasRootCauseInstanceOf(SQLIntegrityConstraintViolationException::class.java)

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
        server.callCommand(owner, "deputy Deputy")
        server.callCommand(deputy, "invite Member")
        server.callCommand(member, "join Raven")

        restart()
        listOf(owner, deputy, member, guest).forEach { server.callEvent(FunnyJoinEvent(it)) }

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
        assertThat(guildService.getGuild(GuildName("Raven"))).isNull()
        assertThat(guildService.getGuild(deputy.toUserId())).isNull()
        assertThat(guildService.getInvitations(guest.toUserId())).isEmpty()
    }

    @Test
    fun `should retry schema changes committed before the version was recorded`() {
        // given: committed schema and guild data without the migration version
        val owner = createFakePlayerWithUserProfile("Owner")
        server.callCommand(owner, "create Raven")
        funnyGuilds.database.getJdbi().useHandle<Exception> { handle ->
            handle.execute("DELETE FROM sqiffy_metadata")
        }

        // when: the application retries its migrations
        restart()

        // then: the guild and its owner are still present
        val guilds = funnyGuilds.getComponent<GuildService>()
        val guild = requireNotNull(guilds.getGuild(owner.toUserId()))
        assertThat(guild.name).isEqualTo("Raven")
        assertThat(guilds.getMembers(GuildId(guild.id)).single().role).isEqualTo(MembershipRole.OWNER)
    }

    @Test
    fun `should finish a partially applied migration`() {
        // Simulate an interruption after the region table and constraints were committed.
        funnyGuilds.database.getJdbi().useHandle<Exception> { handle ->
            handle.execute("DROP INDEX idx_guild_regions_world_x")
            handle.execute("UPDATE sqiffy_metadata SET `value` = ? WHERE `key` = 'version'", V_5_0_0)
        }

        restart(RegionsConfig(enabled = true))

        val owner = createFakePlayerWithUserProfile("Owner")
        assertThat(server.callCommand(owner, "create Raven").messages).containsExactly("Created guild Raven!")
        assertThat(funnyGuilds.getComponent<RegionService>().getRegion(owner.position)).isNotNull()
        funnyGuilds.database.getJdbi().useHandle<Exception> { handle ->
            val indexName = handle.createQuery("SELECT INDEX_NAME FROM INFORMATION_SCHEMA.INDEXES WHERE INDEX_NAME = 'IDX_GUILD_REGIONS_WORLD_X'")
                .mapTo(String::class.java).one()
            assertThat(indexName).isEqualTo("IDX_GUILD_REGIONS_WORLD_X")
        }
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
        assertThat(server.callCommand(guest, "join Raven").messages).containsExactly("Joined Raven.")
    }

}
