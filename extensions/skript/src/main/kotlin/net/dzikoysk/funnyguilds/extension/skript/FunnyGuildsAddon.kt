package net.dzikoysk.funnyguilds.extension.skript

import ch.njol.skript.Skript
import ch.njol.skript.registrations.Classes
import net.dzikoysk.funnyguilds.FunnyGuilds
import net.dzikoysk.funnyguilds.extension.skript.elements.conditions
import net.dzikoysk.funnyguilds.extension.skript.elements.eventValues
import net.dzikoysk.funnyguilds.extension.skript.elements.events
import net.dzikoysk.funnyguilds.extension.skript.elements.guildEffects
import net.dzikoysk.funnyguilds.extension.skript.elements.guildExpressions
import net.dzikoysk.funnyguilds.extension.skript.elements.membershipEffects
import net.dzikoysk.funnyguilds.extension.skript.elements.playerExpressions
import net.dzikoysk.funnyguilds.extension.skript.elements.rankEffects
import net.dzikoysk.funnyguilds.extension.skript.elements.registerTypes
import net.dzikoysk.funnyguilds.extension.skript.elements.requirements
import net.dzikoysk.funnyguilds.extension.skript.registration.Syntax
import net.dzikoysk.funnyguilds.feature.hooks.SkriptIntegration
import org.skriptlang.skript.addon.SkriptAddon

/** Loaded through the host's service contract only during server startup. */
class FunnyGuildsAddon : SkriptIntegration {
    override val version get() = Skript.getVersion().toString()
    override val addons get() = Skript.instance().addons().map { it.name() }.sorted()

    override fun register(plugin: FunnyGuilds) {
        check(Skript.getVersion().compareTo(2, 17, 2) >= 0) { "FunnyGuilds requires Skript 2.17.2 or newer" }
        check(Skript.isAcceptRegistrations()) { "Restart the server to register FunnyGuilds syntax" }
        for (code in listOf("guild", "cause")) {
            check(Classes.getClassInfoNoError(code) == null) { "Another Skript addon already provides '$code'" }
        }

        val addon = Skript.instance().registerAddon(plugin.javaClass, plugin.name)
        addon.localizer().setSourceDirectories("funnyguilds/skript", null)
        registerTypes(plugin)
        registerSyntax(plugin, addon)
    }

    internal fun registerSyntax(plugin: FunnyGuilds, addon: SkriptAddon) {
        with(Syntax(addon)) {
            events()
            eventValues()
            guildExpressions(plugin)
            playerExpressions(plugin)
            requirements(plugin)
            conditions(plugin)
            membershipEffects(plugin)
            guildEffects(plugin)
            rankEffects(plugin)
        }
    }
}
