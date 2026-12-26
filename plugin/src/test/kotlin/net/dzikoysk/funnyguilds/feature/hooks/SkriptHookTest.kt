package net.dzikoysk.funnyguilds.feature.hooks

import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.verify
import java.util.logging.Logger
import net.dzikoysk.funnyguilds.FunnyGuilds
import net.dzikoysk.funnyguilds.config.PluginConfiguration
import org.bukkit.Bukkit
import org.bukkit.plugin.Plugin
import org.bukkit.plugin.PluginManager
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SkriptHookTest {
    private val plugins = mockk<PluginManager> { every { getPlugin(any()) } returns null }
    private val settings = mockk<PluginConfiguration>().apply { disabledHooks = emptySet() }
    private val skript = mockk<Plugin> { every { isEnabled } returns true }
    private val host = mockk<FunnyGuilds> {
        every { server.pluginManager } returns plugins
        every { pluginConfiguration } returns settings
    }

    private fun startHooks(): HookManager {
        val hooks = HookManager(host)
        mockkStatic(FunnyGuilds::class, Bukkit::class) {
            every { FunnyGuilds.getPluginLogger() } returns mockk(relaxUnitFun = true)
            every { Bukkit.getPluginManager() } returns plugins
            hooks.setupHooks()
            hooks.init()
        }
        return hooks
    }

    @Test
    fun `missing Skript does not attempt extension initialization`() {
        assertTrue(startHooks().skript.isEmpty)
        verify(exactly = 0) { plugins.getPlugin("FunnySkAddon") }
    }

    @Test
    fun `disabled hooks are checked before looking up the provider`() {
        every { plugins.getPlugin("Skript") } returns skript
        settings.disabledHooks = setOf("sKRIPt")
        assertTrue(startHooks().skript.isEmpty)
        verify(exactly = 0) { plugins.getPlugin("FunnySkAddon") }
    }

    @Test
    fun `an installed standalone addon prevents double registration`() {
        val logger = mockk<Logger>(relaxUnitFun = true)
        every { plugins.getPlugin("Skript") } returns skript
        every { plugins.getPlugin("FunnySkAddon") } returns mockk()
        every { host.logger } returns logger
        assertTrue(startHooks().skript.isEmpty)
        verify { logger.warning("Remove FunnySkAddon and restart to enable the built-in Skript integration.") }
    }
}
