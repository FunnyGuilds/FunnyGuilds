package net.dzikoysk.funnyguilds

import com.dzikoysk.sqiffy.Slf4JSqiffyLogger
import com.dzikoysk.sqiffy.Sqiffy
import com.dzikoysk.sqiffy.shared.H2Mode.MYSQL
import com.dzikoysk.sqiffy.shared.createH2DataSource
import net.dzikoysk.funnyguilds.guild.GuildModule
import net.dzikoysk.funnyguilds.region.RegionsConfig
import net.dzikoysk.funnyguilds.region.RegionsModule
import net.dzikoysk.funnyguilds.server.FakeServerContext
import net.dzikoysk.funnyguilds.server.entity.FakePlayer
import net.dzikoysk.funnyguilds.server.event.FunnyJoinEvent
import net.dzikoysk.funnyguilds.user.UserModule
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.io.TempDir
import org.slf4j.LoggerFactory
import java.nio.file.Path

internal sealed class FakeFunnyGuildsRunner {

    lateinit var server: FakeServerContext
    lateinit var funnyGuilds: FunnyGuilds

    protected open val regionsConfig = RegionsConfig()
    private lateinit var databasePath: Path

    @BeforeEach
    fun setup(@TempDir tempDir: Path) {
        databasePath = tempDir.resolve("test-database")
        start(regionsConfig)
    }

    protected fun restart(config: RegionsConfig = regionsConfig) {
        cleanup()
        start(config)
    }

    private fun start(config: RegionsConfig) {
        this.server = FakeServerContext()

        this.funnyGuilds = FunnyGuilds(
            database = Sqiffy.createDatabase(
                dataSource = createH2DataSource(MYSQL, databasePath),
                logger = Slf4JSqiffyLogger(LoggerFactory.getLogger(Sqiffy::class.java))
            ),
            modules = listOf(
                UserModule(),
                GuildModule(),
                RegionsModule(config)
            ),
        )

        val serverPlugin = this.funnyGuilds.getServerPlugin()
        serverPlugin.onLoad(server)
        serverPlugin.onEnable(server)
    }

    @AfterEach
    fun cleanup() {
        if (::funnyGuilds.isInitialized) {
            funnyGuilds.getServerPlugin().onDisable(server)
        }
    }

}

internal abstract class IntegrationTestSpecification : FakeFunnyGuildsRunner() {

    fun createFakePlayerWithUserProfile(name: String? = null): FakePlayer {
        val player = FakePlayer(name ?: "FakePlayer", permissions = mutableSetOf("*"))
        server.callEvent(FunnyJoinEvent(player))
        return player
    }

}
