package net.dzikoysk.funnyguilds.guild

import net.dzikoysk.funnyguilds.IntegrationTestSpecification
import net.dzikoysk.funnyguilds.guild.model.GuildName
import net.dzikoysk.funnyguilds.guild.model.MembershipRole
import net.dzikoysk.funnyguilds.guild.model.SqlMembershipRepository
import net.dzikoysk.funnyguilds.user.model.UserId
import net.dzikoysk.funnyguilds.user.model.UserId.Companion.toUserId
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import java.sql.SQLIntegrityConstraintViolationException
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
    }

    @Test
    fun `should roll back guild creation when assigning the owner fails`() {
        // given: an owner without a persisted user profile
        val guildService = funnyGuilds.getComponent<GuildService>()
        val name = GuildName("NO_OWNER")
        val owner = UserId(UUID.randomUUID())

        // when: the membership insert violates its foreign key
        assertThatThrownBy { guildService.createGuild(name, owner) }
            .hasRootCauseInstanceOf(SQLIntegrityConstraintViolationException::class.java)

        // then: the guild insert is rolled back
        assertThat(guildService.getGuild(name)).isNull()
    }

}
