package net.dzikoysk.funnyguilds.extension.skript

import ch.njol.skript.lang.util.SimpleEvent
import net.dzikoysk.funnyguilds.event.guild.GuildBanEvent
import net.dzikoysk.funnyguilds.event.guild.GuildBaseChangeEvent
import net.dzikoysk.funnyguilds.event.guild.GuildBuyLifeEvent
import net.dzikoysk.funnyguilds.event.guild.GuildChatEvent
import net.dzikoysk.funnyguilds.event.guild.GuildCreateEvent
import net.dzikoysk.funnyguilds.event.guild.GuildDeleteEvent
import net.dzikoysk.funnyguilds.event.guild.GuildEnlargeEvent
import net.dzikoysk.funnyguilds.event.guild.GuildEntityExplodeEvent
import net.dzikoysk.funnyguilds.event.guild.GuildExtendValidityEvent
import net.dzikoysk.funnyguilds.event.guild.GuildHeartInteractEvent
import net.dzikoysk.funnyguilds.event.guild.GuildHeartLivesChangeEvent
import net.dzikoysk.funnyguilds.event.guild.GuildLifeGainEvent
import net.dzikoysk.funnyguilds.event.guild.GuildLivesChangeEvent
import net.dzikoysk.funnyguilds.event.guild.GuildMoveEvent
import net.dzikoysk.funnyguilds.event.guild.GuildPreChatEvent
import net.dzikoysk.funnyguilds.event.guild.GuildPreCreateEvent
import net.dzikoysk.funnyguilds.event.guild.GuildPreRenameEvent
import net.dzikoysk.funnyguilds.event.guild.GuildPreTagChangeEvent
import net.dzikoysk.funnyguilds.event.guild.GuildRegionEnterEvent
import net.dzikoysk.funnyguilds.event.guild.GuildRegionLeaveEvent
import net.dzikoysk.funnyguilds.event.guild.GuildRenameEvent
import net.dzikoysk.funnyguilds.event.guild.GuildRoleChangeEvent
import net.dzikoysk.funnyguilds.event.guild.GuildTagChangeEvent
import net.dzikoysk.funnyguilds.event.guild.GuildUnbanEvent
import net.dzikoysk.funnyguilds.event.guild.GuildWarWinEvent
import net.dzikoysk.funnyguilds.event.guild.ally.GuildAcceptAllyInvitationEvent
import net.dzikoysk.funnyguilds.event.guild.ally.GuildBreakAllyEvent
import net.dzikoysk.funnyguilds.event.guild.ally.GuildRevokeAllyInvitationEvent
import net.dzikoysk.funnyguilds.event.guild.ally.GuildSendAllyInvitationEvent
import net.dzikoysk.funnyguilds.event.guild.member.GuildMemberAcceptInviteEvent
import net.dzikoysk.funnyguilds.event.guild.member.GuildMemberDeputyEvent
import net.dzikoysk.funnyguilds.event.guild.member.GuildMemberInviteEvent
import net.dzikoysk.funnyguilds.event.guild.member.GuildMemberJoinEvent
import net.dzikoysk.funnyguilds.event.guild.member.GuildMemberKickEvent
import net.dzikoysk.funnyguilds.event.guild.member.GuildMemberLeaderEvent
import net.dzikoysk.funnyguilds.event.guild.member.GuildMemberLeaveEvent
import net.dzikoysk.funnyguilds.event.guild.member.GuildMemberRevokeInviteEvent
import net.dzikoysk.funnyguilds.event.rank.AssistsChangeEvent
import net.dzikoysk.funnyguilds.event.rank.CombatPointsChangeEvent
import net.dzikoysk.funnyguilds.event.rank.DeathsChangeEvent
import net.dzikoysk.funnyguilds.event.rank.KillsChangeEvent
import net.dzikoysk.funnyguilds.event.rank.LogoutsChangeEvent
import net.dzikoysk.funnyguilds.event.rank.PointsChangeEvent
import org.bukkit.event.Event
import org.skriptlang.skript.bukkit.registration.BukkitSyntaxInfos
import org.skriptlang.skript.registration.SyntaxRegistry

internal val rankEvents = mapOf(
    "points" to PointsChangeEvent::class.java,
    "kills" to KillsChangeEvent::class.java,
    "deaths" to DeathsChangeEvent::class.java,
    "assists" to AssistsChangeEvent::class.java,
    "logouts" to LogoutsChangeEvent::class.java
)

/** Reuse Bukkit's event object, including its cancellation state. No synthetic event dispatch. */
internal fun registerEvents(registry: SyntaxRegistry) {
    fun on(type: Class<out Event>, vararg patterns: String) {
        val name = type.simpleName.removeSuffix("Event").replace(Regex("(?<=[a-z])(?=[A-Z])"), " ")
        val info = BukkitSyntaxInfos.Event.builder(SimpleEvent::class.java, name)
            .supplier { SimpleEvent(name) }
            .addEvent(type)
            .addPatterns(*patterns)
            .addSince("5.0.1")
            .addDescription("Fires when FunnyGuilds dispatches ${type.simpleName}.")
            .build()
        registry.register(BukkitSyntaxInfos.Event.KEY, info)
    }

    on(GuildPreCreateEvent::class.java, "guild pre( |-)(create|creation)")
    on(GuildCreateEvent::class.java, "guild (create|creation)")
    on(GuildDeleteEvent::class.java, "guild (delete|deletion)")
    on(GuildBanEvent::class.java, "guild ban")
    on(GuildUnbanEvent::class.java, "guild unban")
    on(GuildPreRenameEvent::class.java, "guild pre( |-)rename")
    on(GuildRenameEvent::class.java, "guild rename")
    on(GuildPreTagChangeEvent::class.java, "guild pre( |-)tag change")
    on(GuildTagChangeEvent::class.java, "guild tag change")
    on(GuildPreChatEvent::class.java, "guild pre( |-)chat")
    on(GuildChatEvent::class.java, "guild chat")
    on(GuildRoleChangeEvent::class.java, "guild (role|rank) change")
    on(GuildMoveEvent::class.java, "guild move")
    on(GuildBaseChangeEvent::class.java, "guild base change")
    on(GuildRegionEnterEvent::class.java, "guild region enter")
    on(GuildRegionLeaveEvent::class.java, "guild region leave")
    on(GuildEnlargeEvent::class.java, "guild enlarge")
    on(GuildExtendValidityEvent::class.java, "guild extend validity")
    on(GuildEntityExplodeEvent::class.java, "guild entity explode")
    on(GuildHeartInteractEvent::class.java, "guild heart (interact|click)")
    on(GuildHeartLivesChangeEvent::class.java, "guild heart lives change")
    on(GuildLivesChangeEvent::class.java, "guild lives change")
    on(GuildLifeGainEvent::class.java, "guild life gain")
    on(GuildBuyLifeEvent::class.java, "guild (buy|purchase) life")
    on(GuildWarWinEvent::class.java, "guild war win")

    on(GuildSendAllyInvitationEvent::class.java, "guild send ally (invite|invitation)")
    on(GuildAcceptAllyInvitationEvent::class.java, "guild accept ally (invite|invitation)")
    on(GuildRevokeAllyInvitationEvent::class.java, "guild revoke ally (invite|invitation)")
    on(GuildBreakAllyEvent::class.java, "guild break ally")
    on(GuildMemberInviteEvent::class.java, "guild member (invite|invitation)")
    on(GuildMemberAcceptInviteEvent::class.java, "guild member accept (invite|invitation)")
    on(GuildMemberRevokeInviteEvent::class.java, "guild member revoke (invite|invitation)")
    on(GuildMemberJoinEvent::class.java, "guild member join")
    on(GuildMemberLeaveEvent::class.java, "guild member leave")
    on(GuildMemberKickEvent::class.java, "guild member kick")
    on(GuildMemberDeputyEvent::class.java, "guild member deputy")
    on(GuildMemberLeaderEvent::class.java, "guild (member|change) (leader|owner)")

    on(CombatPointsChangeEvent::class.java, "combat points change")
    rankEvents.forEach { (stat, type) -> on(type, "[player] [(rank|ranking)] $stat change") }
}
