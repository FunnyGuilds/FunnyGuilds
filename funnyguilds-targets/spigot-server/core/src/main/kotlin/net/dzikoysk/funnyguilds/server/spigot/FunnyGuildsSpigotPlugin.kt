package net.dzikoysk.funnyguilds.server.spigot

import net.dzikoysk.funnyguilds.FunnyGuilds
import net.dzikoysk.funnyguilds.data.openDatabase
import net.dzikoysk.funnyguilds.guild.GuildModule
import net.dzikoysk.funnyguilds.region.RegionsConfig
import net.dzikoysk.funnyguilds.region.RegionsModule
import net.dzikoysk.funnyguilds.user.UserModule
import org.bukkit.configuration.file.YamlConfiguration
import org.bukkit.plugin.java.JavaPlugin
import java.io.File
import java.nio.file.Files

class FunnyGuildsSpigotPlugin : JavaPlugin() {

    private lateinit var funnyGuilds: FunnyGuilds
    private lateinit var serverContext: SpigotServerContext

    override fun onLoad() {
        val directory = Files.createDirectories(dataFolder.toPath())
        val regionsFile = File(dataFolder, "regions.yml")
        if (!regionsFile.exists()) {
            saveResource("regions.yml", false)
        }
        val regions = YamlConfiguration().also { it.load(regionsFile) }
        require(!regions.contains("enabled") || regions.isBoolean("enabled")) {
            "regions.yml: enabled must be true or false."
        }
        require(!regions.contains("radius") || regions.isInt("radius")) {
            "regions.yml: radius must be a whole number."
        }
        val regionsConfig = RegionsConfig(
            enabled = regions.getBoolean("enabled"),
            radius = regions.getInt("radius", 50)
        )
        this.serverContext = SpigotServerContext(this, server)
        val funnyGuilds = FunnyGuilds(
            database = openDatabase(directory.resolve("funnyguilds.db")),
            modules = listOf(
                UserModule(),
                GuildModule(),
                RegionsModule(regionsConfig)
            ),
        )

        funnyGuilds.getServerPlugin().onLoad(serverContext)
        this.funnyGuilds = funnyGuilds
    }

    override fun onEnable() {
        check(::funnyGuilds.isInitialized) { "FunnyGuilds failed to load. Check the earlier startup error." }
        this.funnyGuilds.getServerPlugin().onEnable(serverContext)
        server.pluginManager.registerEvents(serverContext, this)
    }

    override fun onDisable() {
        if (::funnyGuilds.isInitialized) {
            this.funnyGuilds.getServerPlugin().onDisable(serverContext)
        }
    }

}
