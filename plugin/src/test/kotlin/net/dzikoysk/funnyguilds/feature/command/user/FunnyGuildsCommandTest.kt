package net.dzikoysk.funnyguilds.feature.command.user

import dev.peri.yetanothermessageslibrary.message.Sendable
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.verify
import java.util.Optional
import java.util.function.Consumer
import java.util.function.Function
import net.dzikoysk.funnyguilds.FunnyGuilds
import net.dzikoysk.funnyguilds.config.message.FunnyMessageDispatcher
import net.dzikoysk.funnyguilds.config.message.MessageConfiguration
import net.dzikoysk.funnyguilds.config.message.MessageService
import net.dzikoysk.funnyguilds.feature.command.InternalValidationException
import net.dzikoysk.funnyguilds.feature.hooks.SkriptIntegration
import org.bukkit.command.CommandSender
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class FunnyGuildsCommandTest {
    private val sender = mockk<CommandSender>()
    private val messages = MessageConfiguration()
    private val selected = mutableListOf<Function<MessageConfiguration, Sendable?>>()
    private val dispatcher = mockk<FunnyMessageDispatcher>()
    private val service = mockk<MessageService>()
    private val host = mockk<FunnyGuilds>(relaxUnitFun = true)
    private val command = FunnyGuildsCommand().apply {
        plugin = host
        server = mockk()
        messageService = service
    }

    init {
        every { service.getMessage(capture(selected)) } returns dispatcher
        every { dispatcher.receiver(sender) } returns dispatcher
        every { dispatcher.with(any<String>(), any<Any>()) } returns dispatcher
        every { dispatcher.send() } returns dispatcher
        every { host.messageService } returns service
    }

    private fun assertMessages(vararg expected: Sendable) {
        assertEquals(expected.toList(), selected.map { it.apply(messages) })
        verify(exactly = expected.size) { dispatcher.send() }
    }

    @Test
    fun `skript diagnostics check permission before looking up the integration`() {
        every { sender.hasPermission("funnyguilds.admin") } returns false

        assertThrows(InternalValidationException::class.java) {
            command.execute(sender, arrayOf("skript"))
        }

        verify(exactly = 0) { host.skriptIntegration }
    }

    @Test
    fun `skript diagnostics use the host messages with and without a provider`() {
        val integration = mockk<SkriptIntegration> {
            every { version } returns "2.17.2"
            every { addons } returns listOf("FunnyGuilds", "Other")
        }
        every { sender.hasPermission("funnyguilds.admin") } returns true
        every { host.skriptIntegration } returns Optional.empty() andThen Optional.of(integration)
        every { host.version.fullVersion } returns "5.x"
        every { command.server.version } returns "Paper"
        every { command.server.pluginManager.plugins } returns emptyArray()

        command.execute(sender, arrayOf("skript"))
        command.execute(sender, arrayOf("SKRIPT"))

        assertMessages(messages.skriptUnavailable, messages.skriptInfo)
        verify {
            dispatcher.with("{SKRIPT}", "2.17.2")
            dispatcher.with("{ADDONS}", "FunnyGuilds, Other")
        }
    }

    private fun reload() {
        every { host.dataPersistenceHandler } returns mockk(relaxUnitFun = true)
        every { host.dynamicListenerManager } returns mockk(relaxUnitFun = true)
        FunnyGuildsCommand.ReloadAsyncTask(host, sender).execute()
    }

    @Test
    fun `valid reload reports the usual completion message`() {
        reload()

        assertMessages(messages.reloadTime)
        verify { dispatcher.with("{TIME}", any<Any>()) }
        verify(exactly = 0) { dispatcher.with("{ERROR}", any<Any>()) }
    }

    @Test
    fun `rejected items config followed by successful reload reports partial completion`() {
        val itemsError = "items.yml.guild-item-library.key.material: Invalid material: TYPO"
        every { host.reloadConfiguration(any()) } answers { firstArg<Consumer<String>>().accept(itemsError) }

        reload()

        assertMessages(messages.reloadItemsError, messages.reloadItemsPartial)
        verify(exactly = 2) { dispatcher.with("{ERROR}", itemsError) }
        verify { dispatcher.with("{TIME}", any<Any>()) }
    }

    @Test
    fun `failed reload step suppresses the completion message`() {
        every { host.dataPersistenceHandler.reloadHandler() } throws IllegalStateException("boom")
        mockkStatic(FunnyGuilds::class) {
            every { FunnyGuilds.getPluginLogger() } returns mockk(relaxUnitFun = true)
            FunnyGuildsCommand.ReloadAsyncTask(host, sender).execute()
        }

        assertMessages()
    }
}
