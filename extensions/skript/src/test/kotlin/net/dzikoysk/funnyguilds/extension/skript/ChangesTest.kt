package net.dzikoysk.funnyguilds.extension.skript

import java.time.Duration
import java.time.Instant
import java.util.UUID
import net.dzikoysk.funnyguilds.FunnyGuilds
import net.dzikoysk.funnyguilds.config.FunnyPattern
import net.dzikoysk.funnyguilds.config.PluginConfiguration
import net.dzikoysk.funnyguilds.event.FunnyEvent
import net.dzikoysk.funnyguilds.event.guild.GuildExtendValidityEvent
import net.dzikoysk.funnyguilds.event.guild.member.GuildMemberJoinEvent
import net.dzikoysk.funnyguilds.event.guild.member.GuildMemberKickEvent
import net.dzikoysk.funnyguilds.event.guild.member.GuildMemberLeaveEvent
import net.dzikoysk.funnyguilds.event.rank.AbstractRankEvent
import net.dzikoysk.funnyguilds.event.rank.KillsChangeEvent
import net.dzikoysk.funnyguilds.guild.Guild
import net.dzikoysk.funnyguilds.guild.GuildManager
import net.dzikoysk.funnyguilds.user.User
import net.dzikoysk.funnyguilds.user.UserManager
import org.assertj.core.api.Assertions.assertThat
import org.bukkit.Bukkit
import org.bukkit.plugin.PluginManager
import org.junit.jupiter.api.Test
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.doAnswer
import org.mockito.Mockito.mock
import org.mockito.Mockito.mockStatic
import org.mockito.Mockito.`when`

class ChangesTest {
    private val guilds = GuildManager(mock(PluginConfiguration::class.java))
    private val source = guilds.addGuild(Guild("Foxes", "FOX"))
    private val destination = guilds.addGuild(Guild("Owls", "OWL"))
    private val events = mutableListOf<FunnyEvent>()
    private var allow: (FunnyEvent) -> Boolean = { true }

    private fun withUser(block: (User) -> Unit) {
        val config = mock(PluginConfiguration::class.java)
        config.playerNameMaxLength = 16
        config.playerNameRegex = FunnyPattern("[a-zA-Z]+")
        val plugin = mock(FunnyGuilds::class.java)
        `when`(plugin.pluginConfiguration).thenReturn(config)
        mockStatic(FunnyGuilds::class.java).use { host ->
            host.`when`<FunnyGuilds> { FunnyGuilds.getInstance() }.thenReturn(plugin)
            val users = UserManager(config)
            source.owner = users.createFake(UUID.randomUUID(), "Leader")
            destination.owner = users.createFake(UUID.randomUUID(), "Other")
            val user = users.createFake(UUID.randomUUID(), "Player")
            val manager = mock(PluginManager::class.java)
            doAnswer { call ->
                val event = call.getArgument<FunnyEvent>(0)
                events += event
                if (!allow(event)) event.isCancelled = true
                null
            }.`when`(manager).callEvent(any(FunnyEvent::class.java))
            mockStatic(Bukkit::class.java).use { bukkit ->
                bukkit.`when`<Boolean> { Bukkit.isPrimaryThread() }.thenReturn(true)
                bukkit.`when`<PluginManager> { Bukkit.getPluginManager() }.thenReturn(manager)
                block(user)
            }
        }
    }

    @Test
    fun `all rank counters dispatch signed deltas and apply them once`() = withUser { user ->
        for (stat in Stat.entries) {
            stat.apply(user, Operation.SET, 20)
            stat.apply(user, Operation.ADD, 5)
            stat.apply(user, Operation.REMOVE, 7)
            stat.apply(user, Operation.SET, 3)
            assertThat(stat.read(user.rank)).isEqualTo(3)
            val changes = events.filterIsInstance<AbstractRankEvent>()
            assertThat(changes.map { it.delta() }).containsExactly(20, 5, -7, -15)
            assertThat(changes).allSatisfy { assertThat(it).isExactlyInstanceOf(rankEvents.getValue(stat.plural)) }
            assertThat(changes.map { it.affected }).containsOnly(user)
            assertThat(changes.map { it.eventCause }).containsOnly(FunnyEvent.EventCause.CONSOLE)
            events.clear()
        }
    }

    @Test
    fun `rank listeners can replace or cancel a delta`() = withUser { user ->
        allow = {
            (it as KillsChangeEvent).killsChange = 4
            true
        }
        Stat.KILL.apply(user, Operation.SET, 100)
        allow = { false }
        Stat.KILL.apply(user, Operation.REMOVE, 3)
        assertThat(user.rank.kills).isEqualTo(4)
    }

    @Test
    fun `invalid and overflowing changes cannot wrap a counter`() = withUser { user ->
        assertThat(Double.NaN.asInt()).isNull()
        assertThat(Long.MAX_VALUE.asInt()).isNull()
        Stat.POINT.apply(user, Operation.SET, Int.MAX_VALUE)
        Stat.POINT.apply(user, Operation.ADD, 1)
        Stat.POINT.apply(user, Operation.REMOVE, Int.MIN_VALUE)
        assertThat(user.rank.points).isEqualTo(Int.MAX_VALUE)
        assertThat(events).hasSize(2)
    }

    @Test
    fun `a cancelled join preserves the previous membership and role`() = withUser { user ->
        source.addMember(user)
        source.addDeputy(user)
        user.setGuild(source)
        allow = { it !is GuildMemberJoinEvent }
        assertThat(guilds.join(user, destination)).isFalse()
        assertThat(user.guild).contains(source)
        assertThat(source.isDeputy(user)).isTrue()
        assertThat(destination.members).doesNotContain(user)
        assertThat(events).hasSize(2)
        assertThat(events.first()).isInstanceOf(GuildMemberLeaveEvent::class.java)
        assertThat(events.last()).isInstanceOf(GuildMemberJoinEvent::class.java)
    }

    @Test
    fun `a destination deleted during the join event cannot take the member`() = withUser { user ->
        assertThat(guilds.join(user, source)).isTrue()
        source.deputy(user, true)
        allow = { event ->
            if (event is GuildMemberJoinEvent) guilds.removeGuild(destination)
            true
        }
        assertThat(guilds.join(user, destination)).isFalse()
        assertThat(user.guild).contains(source)
        assertThat(source.deputies).contains(user)
        assertThat(destination.members).doesNotContain(user)
        events.clear()
        assertThat(guilds.join(user, destination)).isFalse()
        assertThat(events).isEmpty()
    }

    @Test
    fun `a kick listener moving the user cannot leave a dangling guild membership`() = withUser { user ->
        assertThat(guilds.join(user, source)).isTrue()
        allow = { event ->
            if (event is GuildMemberKickEvent) guilds.join(user, destination)
            true
        }
        assertThat(source.kick(user)).isFalse()
        assertThat(user.guild).contains(destination)
        assertThat(destination.members).contains(user)
        assertThat(source.members).doesNotContain(user)
    }

    @Test
    fun `a cancelled leave stops transfer before join`() = withUser { user ->
        source.addMember(user)
        user.setGuild(source)
        allow = { false }
        assertThat(guilds.join(user, destination)).isFalse()
        assertThat(events.single()).isInstanceOf(GuildMemberLeaveEvent::class.java)
        assertThat(source.members).contains(user)
        assertThat(destination.members).doesNotContain(user)
    }

    @Test
    fun `moving a deputy updates both guilds and never moves an owner`() = withUser { user ->
        source.deputy(user, true)
        assertThat(source.deputies).isEmpty()
        assertThat(guilds.join(user, source)).isTrue()
        source.deputy(user, true)
        assertThat(source.deputies).contains(user)
        assertThat(guilds.join(user, destination)).isTrue()
        assertThat(source.deputies).isEmpty()
        assertThat(source.members).doesNotContain(user)
        assertThat(destination.members).contains(user)
        assertThat(user.guild).contains(destination)
        destination.owner = user
        assertThat(guilds.join(user, source)).isFalse()
        assertThat(destination.owner).isSameAs(user)
    }

    @Test
    fun `validity uses signed durations and cancellation leaves both fields untouched`() = withUser {
        val expiry = Instant.parse("2030-07-14T09:00:00Z")
        source.validity = expiry
        source.shiftValidity(-1500)
        assertThat((events.single() as GuildExtendValidityEvent).extendTime).isEqualTo(Duration.ofMillis(-1500))
        assertThat(source.validity).isEqualTo(expiry.minusMillis(1500))
        source.expireAt(expiry)
        source.changeLives(3)
        allow = { false }
        source.shiftValidity(2000)
        source.changeLives(2)
        assertThat(source.validity).isEqualTo(expiry)
        assertThat(source.lives).isEqualTo(3)
    }
}
