package net.dzikoysk.funnyguilds.feature.hooks

import java.util.ServiceLoader
import net.dzikoysk.funnyguilds.FunnyGuilds
import net.dzikoysk.funnyguilds.feature.hooks.PluginHook.HookInitResult

/** Host-facing contract. No Skript types may cross the optional dependency boundary. */
interface SkriptIntegration {
    fun register(plugin: FunnyGuilds)
    val version: String
    val addons: List<String>
}

internal class SkriptHook(private val plugin: FunnyGuilds) : PluginHook {
    var integration: SkriptIntegration? = null
        private set

    override fun getName() = "Skript"

    override fun init(): HookInitResult {
        if (plugin.server.pluginManager.getPlugin("FunnySkAddon") != null) {
            plugin.logger.warning("Remove FunnySkAddon and restart to enable the built-in Skript integration.")
            return HookInitResult.UNUSED
        }

        // Defer provider loading until HookManager has checked Skript and disabled-hooks.
        val provider = ServiceLoader.load(SkriptIntegration::class.java, javaClass.classLoader)
            .findFirst().orElseThrow { IllegalStateException("Missing bundled Skript extension") }
        provider.register(plugin)
        integration = provider
        return HookInitResult.SUCCESS
    }
}
