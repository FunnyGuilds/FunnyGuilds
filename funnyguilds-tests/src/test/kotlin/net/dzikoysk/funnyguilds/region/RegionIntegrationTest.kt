package net.dzikoysk.funnyguilds.region

import net.dzikoysk.funnyguilds.IntegrationTestSpecification
import net.dzikoysk.funnyguilds.guild.GuildService
import net.dzikoysk.funnyguilds.guild.event.GuildCreateEvent
import net.dzikoysk.funnyguilds.guild.model.GuildName
import net.dzikoysk.funnyguilds.server.event.FunnyBlockChangeEvent
import net.dzikoysk.funnyguilds.server.event.FunnyEventPriority.HIGHEST
import net.dzikoysk.funnyguilds.server.event.FunnyJoinEvent
import net.dzikoysk.funnyguilds.server.registerListener
import net.dzikoysk.funnyguilds.user.model.UserId.Companion.toUserId
import org.assertj.core.api.Assertions.assertThat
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

        assertThat(FunnyBlockChangeEvent(visitor, edge).also(server::callEvent).cancelled).isTrue()
        assertThat(FunnyBlockChangeEvent(member, edge).also(server::callEvent).cancelled).isFalse()
        assertThat(FunnyBlockChangeEvent(visitor, edge.copy(worldId = UUID.randomUUID())).also(server::callEvent).cancelled).isFalse()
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
        assertThat(funnyGuilds.getComponent<GuildService>().getGuild(GuildName("Eagle"))).isNull()
        assertThat(funnyGuilds.getComponent<GuildService>().getGuild(other.toUserId())).isNull()

        other.position = owner.position.copy(worldId = UUID.randomUUID())
        assertThat(server.callCommand(other, "create Eagle").messages).containsExactly("Created guild Eagle!")

        restart()
        server.callEvent(FunnyJoinEvent(owner))
        val regions = funnyGuilds.getComponent<RegionService>()
        val guilds = funnyGuilds.getComponent<GuildService>()
        assertThat(regions.getRegion(owner.position)?.guildId).isEqualTo(guilds.getGuild(GuildName("Raven"))?.id)
        assertThat(regions.getRegion(other.position)?.guildId).isEqualTo(guilds.getGuild(GuildName("Eagle"))?.id)
    }

    @Test
    fun `should remove a saved claim when deleting a guild with regions disabled`() {
        val owner = createFakePlayerWithUserProfile("Owner")
        val visitor = createFakePlayerWithUserProfile("Visitor")
        server.callCommand(owner, "create Raven")

        restart(RegionsConfig(enabled = false))
        server.callEvent(FunnyJoinEvent(owner))
        assertThat(FunnyBlockChangeEvent(visitor, owner.position).also(server::callEvent).cancelled).isFalse()
        assertThat(server.callCommand(owner, "delete confirm").messages).containsExactly("Deleted guild Raven.")

        restart()
        server.callEvent(FunnyJoinEvent(owner))
        assertThat(funnyGuilds.getComponent<RegionService>().getRegion(owner.position)).isNull()
        assertThat(server.callCommand(owner, "create Raven").messages).containsExactly("Created guild Raven!")
    }

    @Test
    fun `should roll back a region written before a later listener cancels creation`() {
        val owner = createFakePlayerWithUserProfile("Owner")
        server.registerListener(HIGHEST) { event: GuildCreateEvent -> event.cancelled = true }

        assertThat(server.callCommand(owner, "create Raven").messages).containsExactly("Guild creation was cancelled.")
        assertThat(funnyGuilds.getComponent<RegionService>().getRegion(owner.position)).isNull()
        assertThat(funnyGuilds.getComponent<GuildService>().getGuild(owner.toUserId())).isNull()
    }

}
