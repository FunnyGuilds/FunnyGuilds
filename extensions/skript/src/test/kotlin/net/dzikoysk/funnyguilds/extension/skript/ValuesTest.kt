package net.dzikoysk.funnyguilds.extension.skript

import ch.njol.yggdrasil.Fields
import io.mockk.every
import io.mockk.mockk
import java.io.StreamCorruptedException
import java.util.ServiceLoader
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import net.dzikoysk.funnyguilds.FunnyGuilds
import net.dzikoysk.funnyguilds.config.sections.items.GuildItemSet
import net.dzikoysk.funnyguilds.config.sections.items.ItemsConfiguration
import net.dzikoysk.funnyguilds.data.DataModel
import net.dzikoysk.funnyguilds.event.FunnyEvent.EventCause
import net.dzikoysk.funnyguilds.extension.skript.domain.activeGuild
import net.dzikoysk.funnyguilds.extension.skript.domain.creationSet
import net.dzikoysk.funnyguilds.extension.skript.domain.guild
import net.dzikoysk.funnyguilds.extension.skript.elements.CauseSerializer
import net.dzikoysk.funnyguilds.extension.skript.elements.GuildSerializer
import net.dzikoysk.funnyguilds.feature.hooks.SkriptIntegration
import net.dzikoysk.funnyguilds.guild.Guild
import net.dzikoysk.funnyguilds.guild.GuildManager
import net.dzikoysk.funnyguilds.guild.Region
import net.dzikoysk.funnyguilds.guild.RegionManager
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.bukkit.Location
import org.junit.jupiter.api.Test

class ValuesTest {
    private val manager = GuildManager(mockk())
    private val plugin = mockk<FunnyGuilds> { every { guildManager } returns manager }

    @Test
    fun `the module provides a single dynamically discoverable integration`() {
        assertThat(ServiceLoader.load(SkriptIntegration::class.java).toList()).singleElement()
            .isInstanceOf(FunnyGuildsAddon::class.java)
    }

    @Test
    fun `explicit guild name wins over a matching tag and missing inputs stay empty`() {
        val first = manager.addGuild(Guild("Foxes", "FOX"))
        val second = manager.addGuild(Guild("FOX", "OWL"))
        assertThat(plugin.guild("FOX")).isSameAs(second)
        assertThat(plugin.guild("OWL")).isSameAs(second)
        assertThat(plugin.guild(first)).isSameAs(first)
        assertThat(plugin.guild("missing")).isNull()
        assertThat(plugin.guild(null)).isNull()
    }

    @Test
    fun `a region can be removed while a chat handler looks up a guild by location`() {
        val regions = RegionManager(mockk())
        every { plugin.regionManager } returns regions
        val location = Location(null, 8.0, 64.0, 8.0)
        val region = mockk<Region> {
            every { name } returns "Foxes"
            every { firstCorner } returns location
            every { secondCorner } returns location
        }
        regions.addRegion(region)
        every { region.isIn(location) } answers {
            // Force the update to happen while the lookup is iterating this chunk.
            CompletableFuture.runAsync { regions.removeRegion(region) }.get(5, TimeUnit.SECONDS)
            false
        }

        assertThat(plugin.guild(location)).isNull()
        assertThat(regions.regions).isEmpty()
    }

    @Test
    fun `a pre-event listener can invalidate a pending rename or retag`() {
        val guild = manager.addGuild(Guild("Foxes", "FOX"))
        manager.addGuild(Guild("Owls", "OWL"))
        val model = mockk<DataModel>()
        assertThat(manager.renameGuild(model, guild, "Foxes", "owls")).isFalse()
        assertThat(manager.retagGuild(guild, "FOX", "owl")).isFalse()
        assertThat(manager.renameGuild(model, guild, "Foxes", "Cats")).isTrue()
        assertThat(manager.renameGuild(model, guild, "Foxes", "Dogs")).isFalse()
        assertThat(guild.name).isEqualTo("Cats")
        manager.removeGuild(guild)
        assertThat(manager.retagGuild(guild, "FOX", "CAT")).isFalse()
        assertThat(guild.tag).isEqualTo("FOX")
    }

    @Test
    fun `stored guilds survive renames but never resolve to a replacement with the same name`() {
        val guild = manager.addGuild(Guild("Foxes", "FOX"))
        val serializer = GuildSerializer(plugin)
        val fields = serializer.serialize(guild)
        guild.name = "Owls"
        assertThat(serializer.deserialize(Guild::class.java, fields)).isSameAs(guild)
        manager.removeGuild(guild)
        val replacement = manager.addGuild(Guild("Owls", "FOX"))
        assertThat(plugin.activeGuild(guild)).isNull()
        assertThat(plugin.activeGuild("Owls")).isSameAs(replacement)
        assertThatThrownBy { serializer.deserialize(Guild::class.java, fields) }.isInstanceOf(StreamCorruptedException::class.java)
    }

    @Test
    fun `causes round trip and invalid storage is rejected`() {
        val serializer = CauseSerializer()
        EventCause.entries.forEach { cause ->
            assertThat(serializer.deserialize(EventCause::class.java, serializer.serialize(cause))).isEqualTo(cause)
        }
        assertThat(serializer.deserialize(EventCause::class.java, Fields.singletonObject("cause", "user"))).isEqualTo(EventCause.USER)
        assertThatThrownBy { serializer.deserialize(EventCause::class.java, Fields.singletonObject("cause", "invalid")) }
            .isInstanceOf(StreamCorruptedException::class.java)
    }

    @Test
    fun `permissioned creation set follows priority with a live fallback to the default`() {
        val items = mockk<ItemsConfiguration>()
        val default = GuildItemSet()
        val vip = GuildItemSet().apply { permission = "vip" }
        val premium = GuildItemSet().apply { permission = "premium" }
        every { items.setsSortedByPriority } returns listOf(premium, vip, default)
        assertThat(items.creationSet(false)).isSameAs(default)
        assertThat(items.creationSet(true)).isSameAs(premium)
        every { items.setsSortedByPriority } returns listOf(default)
        assertThat(items.creationSet(true)).isSameAs(default)
    }
}
