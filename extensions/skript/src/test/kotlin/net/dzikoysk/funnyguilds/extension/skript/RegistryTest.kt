package net.dzikoysk.funnyguilds.extension.skript

import ch.njol.skript.classes.ClassInfo
import ch.njol.skript.lang.Expression
import ch.njol.skript.lang.SkriptParser.ParseResult
import ch.njol.skript.lang.Variable
import ch.njol.skript.lang.parser.ParserInstance
import ch.njol.skript.patterns.PatternCompiler
import ch.njol.skript.registrations.Classes
import ch.njol.skript.util.Date
import ch.njol.skript.util.Timespan
import ch.njol.util.Kleenean
import java.util.Optional
import net.dzikoysk.funnyguilds.FunnyGuilds
import net.dzikoysk.funnyguilds.event.FunnyEvent.EventCause
import net.dzikoysk.funnyguilds.event.guild.GuildCreateEvent
import net.dzikoysk.funnyguilds.event.guild.GuildPreRenameEvent
import net.dzikoysk.funnyguilds.event.guild.GuildRenameEvent
import net.dzikoysk.funnyguilds.guild.Guild
import net.dzikoysk.funnyguilds.user.User
import net.dzikoysk.funnyguilds.user.UserManager
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatCode
import org.bukkit.Location
import org.bukkit.OfflinePlayer
import org.bukkit.block.Block
import org.bukkit.entity.Player
import org.bukkit.event.Event
import org.junit.jupiter.api.Test
import org.mockito.ArgumentMatchers.anyString
import org.mockito.Mockito.RETURNS_DEEP_STUBS
import org.mockito.Mockito.mock
import org.mockito.Mockito.mockStatic
import org.mockito.Mockito.`when`
import org.skriptlang.skript.Skript
import org.skriptlang.skript.bukkit.lang.eventvalue.EventValueRegistry
import org.skriptlang.skript.bukkit.registration.BukkitSyntaxInfos
import org.skriptlang.skript.registration.SyntaxRegistry

class RegistryTest {
    private val plugin = mock(FunnyGuilds::class.java)
    private val skript = Skript.of(RegistryTest::class.java, "Skript")
    private val registry = skript.syntaxRegistry()
    private val defaults = EventValueRegistry.empty(skript)

    init {
        skript.storeRegistry(EventValueRegistry::class.java, defaults)
        val addon = skript.registerAddon(FunnyGuilds::class.java, "FunnyGuilds")
        FunnyGuildsAddon().registerSyntax(plugin, addon)
    }

    @Test
    fun `registers and instantiates real syntax for every category`() {
        assertThat(registry.syntaxes(SyntaxRegistry.EXPRESSION)).isNotEmpty()
        assertThat(registry.syntaxes(SyntaxRegistry.CONDITION)).isNotEmpty()
        assertThat(registry.syntaxes(SyntaxRegistry.EFFECT)).isNotEmpty()
        val events = registry.syntaxes(BukkitSyntaxInfos.Event.KEY)
        assertThat(events).hasSize(43)
        assertThat(events.flatMap { it.events() }).contains(GuildCreateEvent::class.java)
        assertThat(defaults.elements()).hasSize(5)

        assertThat(registry.elements()).allSatisfy { info ->
            val instance = info.instance()
            assertThat(info.origin().name()).isEqualTo("FunnyGuilds")
            assertThat(instance).describedAs(info.patterns().toString()).isExactlyInstanceOf(info.type())
            assertThat(info.instance()).isNotSameAs(instance)
        }
    }

    @Test
    fun `name context is validated at parse time and values resolve on the actual event`() {
        val parser = ParserInstance.get()
        val info = registry.syntaxes(SyntaxRegistry.EXPRESSION).single { "new( |-)name" in it.patterns() }
        val match = requireNotNull(PatternCompiler.compile(info.patterns().first()).match("new name"))
        try {
            parser.setCurrentEvent("guild create", GuildCreateEvent::class.java)
            assertThat(info.instance().init(emptyArray(), 0, Kleenean.FALSE, match.toParseResult())).isFalse()
            parser.setCurrentEvent("guild pre rename", GuildPreRenameEvent::class.java)
            val expression = info.instance()
            assertThat(expression.init(emptyArray(), 0, Kleenean.FALSE, match.toParseResult())).isTrue()
            val pre = mock(GuildPreRenameEvent::class.java)
            val post = mock(GuildRenameEvent::class.java)
            `when`(pre.newName).thenReturn("Foxes")
            `when`(post.newName).thenReturn("Owls")
            assertThat(expression.getSingle(pre)).isEqualTo("Foxes")
            assertThat(expression.getSingle(post)).isEqualTo("Owls")
            assertThat(expression.getSingle(mock(GuildCreateEvent::class.java))).isNull()
        } finally {
            parser.deleteCurrentEvent()
        }
    }

    @Test
    fun `condition inversion is per instance and respects the latest value`() {
        val pattern = "%guild/string% is banned"
        val info = registry.syntaxes(SyntaxRegistry.CONDITION).single { pattern in it.patterns() }
        val guild = mock(Guild::class.java)
        val event = mock(Event::class.java)
        val source = mock(Expression::class.java)
        `when`(source.getSingle(event)).thenReturn(guild)
        val inputs = arrayOf(source)
        val positive = info.instance()
        val negative = info.instance()
        assertThat(positive.init(inputs, 0, Kleenean.FALSE, ParseResult(pattern, inputs))).isTrue()
        assertThat(negative.init(inputs, 1, Kleenean.FALSE, ParseResult(pattern, inputs))).isTrue()
        assertThat(positive.check(event)).isFalse()
        assertThat(negative.check(event)).isTrue()
        `when`(guild.isBanned).thenReturn(true)
        assertThat(positive.check(event)).isTrue()
        assertThat(negative.check(event)).isFalse()
    }

    @Test
    fun `one points expression dispatches on the current value of an untyped variable`() {
        val player = mock(OfflinePlayer::class.java)
        val user = mock(User::class.java, RETURNS_DEEP_STUBS)
        val guild = mock(Guild::class.java, RETURNS_DEEP_STUBS)
        val users = mock(UserManager::class.java)
        `when`(plugin.userManager).thenReturn(users)
        `when`(users.findByPlayer(player)).thenReturn(Optional.of(user))
        `when`(user.rank.points).thenReturn(500)
        `when`(guild.rank.averagePoints).thenReturn(750)

        val event = mock(Event::class.java)
        val source = mock(Expression::class.java)
        `when`(source.getSingle(event)).thenReturn(player, guild)
        val inputs = arrayOf(source)
        val pattern = "%offlineplayer/guild/string%['s] [(rank|ranking)] points [(amount|count)]"
        val expression = registry.syntaxes(SyntaxRegistry.EXPRESSION).single { pattern in it.patterns() }.instance()
        assertThat(expression.init(inputs, 0, Kleenean.FALSE, ParseResult(pattern, inputs))).isTrue()
        assertThat(expression.getSingle(event)).isEqualTo(500)
        assertThat(expression.getSingle(event)).isEqualTo(750)
    }

    @Test
    fun `compiles every registered pattern with headless class infos`() {
        val types = mapOf(
            "block" to Block::class.java,
            "cause" to EventCause::class.java,
            "date" to Date::class.java,
            "guild" to Guild::class.java,
            "location" to Location::class.java,
            "number" to Number::class.java,
            "object" to Any::class.java,
            "offlineplayer" to OfflinePlayer::class.java,
            "player" to Player::class.java,
            "string" to String::class.java,
            "timespan" to Timespan::class.java,
        ).mapValues { (code, type) -> ClassInfo(type, code) }
        // PatternCompiler resolves type codes through Skript's global registry, which Bukkit normally populates.
        mockStatic(Classes::class.java).use { classes ->
            classes.`when`<ClassInfo<*>> { Classes.getClassInfo(anyString()) }.thenAnswer { invocation ->
                val code = invocation.getArgument<String>(0)
                checkNotNull(types[code]) { "Unknown Skript type code: $code" }
            }
            val patterns = registry.elements().flatMap { it.patterns() }
            assertThat(patterns).isNotEmpty()
            patterns.forEach { pattern ->
                assertThatCode { PatternCompiler.compile(pattern) }.describedAs(pattern).doesNotThrowAnyException()
            }
        }
    }

    @Test
    fun `bare delete and exists leave variables to Skript even when the value is a guild`() {
        val pattern = "delete %guild/string%"
        val info = registry.syntaxes(SyntaxRegistry.EFFECT).single { pattern in it.patterns() }
        val variable = mock(Variable::class.java)
        `when`(variable.source).thenReturn(variable)
        val inputs = arrayOf(variable)
        assertThat(info.instance().init(inputs, 0, Kleenean.FALSE, ParseResult(pattern, inputs))).isFalse()
        val exists = "%guild/string% [does] exist[s]"
        val condition = registry.syntaxes(SyntaxRegistry.CONDITION).single { exists in it.patterns() }
        assertThat(condition.instance().init(inputs, 0, Kleenean.FALSE, ParseResult(exists, inputs))).isFalse()
    }

    @Test
    fun `matches and initializes the guild list expression`() {
        val pattern = "[all] guilds [list]"
        val info = registry.syntaxes(SyntaxRegistry.EXPRESSION).single { pattern in it.patterns() }
        val index = info.patterns().indexOf(pattern)
        val compiled = PatternCompiler.compile(pattern)
        val match = requireNotNull(compiled.match("all guilds list"))

        val expression = info.instance()
        assertThat(expression.init(match.expressions, index, Kleenean.FALSE, match.toParseResult())).isTrue()
        assertThat(expression.returnType).isEqualTo(Guild::class.java)
        assertThat(expression.isSingle).isFalse()
        assertThat(compiled.match("guilds")).isNotNull()
        assertThat(compiled.match("all guilds list now")).isNull()
    }
}
