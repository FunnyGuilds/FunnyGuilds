package net.dzikoysk.funnyguilds.feature.hooks

import net.dzikoysk.funnyguilds.FunnyGuilds
import net.dzikoysk.funnyguilds.FunnyGuildsLogger
import net.dzikoysk.funnyguilds.config.PluginConfiguration
import org.bukkit.Bukkit
import org.bukkit.Server
import org.bukkit.plugin.Plugin
import org.bukkit.plugin.PluginManager
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.mockStatic
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`

class SkriptHookTest {
    private val host = mock(FunnyGuilds::class.java)
    private val plugins = mock(PluginManager::class.java)
    private val config = mock(PluginConfiguration::class.java)
    private val skript = mock(Plugin::class.java)

    init {
        val server = mock(Server::class.java)
        `when`(server.pluginManager).thenReturn(plugins)
        `when`(host.server).thenReturn(server)
        `when`(host.pluginConfiguration).thenReturn(config)
        config.disabledHooks = emptySet()
    }

    private fun startHooks(): HookManager {
        val hooks = HookManager(host)
        mockStatic(FunnyGuilds::class.java).use { fg ->
            fg.`when`<FunnyGuildsLogger> { FunnyGuilds.getPluginLogger() }.thenReturn(mock(FunnyGuildsLogger::class.java))
            mockStatic(Bukkit::class.java).use { bukkit ->
                bukkit.`when`<PluginManager> { Bukkit.getPluginManager() }.thenReturn(plugins)
                hooks.setupHooks()
                hooks.init()
            }
        }
        return hooks
    }

    @Test
    fun `missing Skript does not attempt extension initialization`() {
        assertTrue(startHooks().skript.isEmpty)
        verify(plugins, never()).getPlugin("FunnySkAddon")
    }

    @Test
    fun `disabled hooks are checked before looking up the provider`() {
        `when`(plugins.getPlugin("Skript")).thenReturn(skript)
        `when`(skript.isEnabled).thenReturn(true)
        config.disabledHooks = setOf("sKRIPt")
        assertTrue(startHooks().skript.isEmpty)
        verify(plugins, never()).getPlugin("FunnySkAddon")
    }

    @Test
    fun `an installed standalone addon prevents double registration`() {
        `when`(plugins.getPlugin("Skript")).thenReturn(skript)
        `when`(skript.isEnabled).thenReturn(true)
        `when`(plugins.getPlugin("FunnySkAddon")).thenReturn(mock(Plugin::class.java))
        `when`(host.logger).thenReturn(mock(java.util.logging.Logger::class.java))
        assertTrue(startHooks().skript.isEmpty)
        verify(host.logger).warning("Remove FunnySkAddon and restart to enable the built-in Skript integration.")
    }
}
