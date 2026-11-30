package net.dzikoysk.funnyguilds.server.spigot

import com.dzikoysk.sqiffy.Slf4JSqiffyLogger
import com.dzikoysk.sqiffy.Sqiffy
import com.dzikoysk.sqiffy.shared.H2Mode.MYSQL
import com.dzikoysk.sqiffy.shared.createH2DataSource
import net.dzikoysk.funnyguilds.FunnyGuilds
import net.dzikoysk.funnyguilds.guild.GuildModule
import net.dzikoysk.funnyguilds.user.UserModule
import org.bukkit.plugin.java.JavaPlugin
import org.slf4j.LoggerFactory

class FunnyGuildsSpigotPlugin : JavaPlugin() {

    private lateinit var funnyGuilds: FunnyGuilds

    override fun onLoad() {
        this.funnyGuilds = FunnyGuilds(
            database = Sqiffy.createDatabase(
                dataSource = createH2DataSource(MYSQL),
                logger = Slf4JSqiffyLogger(LoggerFactory.getLogger(Sqiffy::class.java))
            ),
            modules = listOf(
                UserModule(),
                GuildModule()
            ),
        )

        this.funnyGuilds.getServerPlugin().onLoad(SpigotServerContext(this, server))
    }

    override fun onEnable() {
        this.funnyGuilds.getServerPlugin().onEnable(SpigotServerContext(this, server))
    }

    override fun onDisable() {
        this.funnyGuilds.getServerPlugin().onDisable(SpigotServerContext(this, server))
    }

}
