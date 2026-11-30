package net.dzikoysk.funnyguilds

import com.dzikoysk.sqiffy.Slf4JSqiffyLogger
import com.dzikoysk.sqiffy.Sqiffy
import com.dzikoysk.sqiffy.shared.H2Mode.MYSQL
import com.dzikoysk.sqiffy.shared.createH2DataSource
import net.dzikoysk.funnyguilds.guild.GuildModule
import net.dzikoysk.funnyguilds.server.FakeServerContext
import net.dzikoysk.funnyguilds.user.model.UserId.Companion.toUserId
import net.dzikoysk.funnyguilds.user.UserModule
import net.dzikoysk.funnyguilds.user.UserService
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.io.TempDir
import org.slf4j.LoggerFactory
import java.nio.file.Path
import net.dzikoysk.funnyguilds.server.entity.FakePlayer as FakePlayer

internal sealed class FakeFunnyGuildsRunner {

    lateinit var server: FakeServerContext
    lateinit var funnyGuilds: FunnyGuilds

    @BeforeEach
    fun setup(@TempDir tempDir: Path) {
        this.server = FakeServerContext()

        this.funnyGuilds = FunnyGuilds(
            database = Sqiffy.createDatabase(
                dataSource = createH2DataSource(MYSQL, tempDir.resolve("test-database")),
                logger = Slf4JSqiffyLogger(LoggerFactory.getLogger(Sqiffy::class.java))
            ),
            modules = listOf(
                UserModule(),
                GuildModule()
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
        val player = FakePlayer(name ?: "FakePlayer")
        funnyGuilds.getComponent<UserService>().createUser(player.toUserId(), player.name)
        return player
    }

}
