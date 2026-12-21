package net.dzikoysk.funnyguilds

import net.dzikoysk.funnyguilds.data.openDatabase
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
import java.nio.file.Path

internal sealed class FakeFunnyGuildsRunner {

    lateinit var server: FakeServerContext
    lateinit var funnyGuilds: FunnyGuilds

    protected open val regionsConfig = RegionsConfig()
    private lateinit var databasePath: Path

    @BeforeEach
    fun setup(@TempDir tempDir: Path) {
        databasePath = tempDir.resolve("funnyguilds.db")
        start(regionsConfig)
    }

    protected fun restart(config: RegionsConfig = regionsConfig) {
        cleanup()
        start(config)
    }

    private fun start(config: RegionsConfig) {
        this.server = FakeServerContext()

        this.funnyGuilds = FunnyGuilds(
            database = openDatabase(databasePath),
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
