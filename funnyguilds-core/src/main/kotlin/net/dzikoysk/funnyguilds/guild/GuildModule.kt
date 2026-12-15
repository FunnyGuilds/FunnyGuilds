package net.dzikoysk.funnyguilds.guild

import net.dzikoysk.funnyguilds.FunnyGuilds
import net.dzikoysk.funnyguilds.FunnyModule
import net.dzikoysk.funnyguilds.InitContext
import net.dzikoysk.funnyguilds.guild.commands.CreateGuildCommand
import net.dzikoysk.funnyguilds.guild.commands.DeleteGuildCommand
import net.dzikoysk.funnyguilds.guild.commands.DeputyCommand
import net.dzikoysk.funnyguilds.guild.commands.GuildCommandPlayers
import net.dzikoysk.funnyguilds.guild.commands.GuildInfoCommand
import net.dzikoysk.funnyguilds.guild.commands.InviteCommand
import net.dzikoysk.funnyguilds.guild.commands.JoinGuildCommand
import net.dzikoysk.funnyguilds.guild.commands.KickCommand
import net.dzikoysk.funnyguilds.guild.commands.LeaderCommand
import net.dzikoysk.funnyguilds.guild.commands.LeaveGuildCommand
import net.dzikoysk.funnyguilds.guild.model.SqlGuildRepository
import net.dzikoysk.funnyguilds.guild.model.SqlInvitationRepository
import net.dzikoysk.funnyguilds.guild.model.SqlMembershipRepository
import net.dzikoysk.funnyguilds.server.ServerContext
import net.dzikoysk.funnyguilds.user.UserService

class GuildModule : FunnyModule {

    override fun onLoad(initContext: InitContext) {
        initContext.migrations.add("migrations/guilds/index.txt")
    }

    override fun onEnable(context: ServerContext, funnyGuilds: FunnyGuilds) {
        val guildService = GuildService(
            guildRepository = SqlGuildRepository(funnyGuilds.database),
            membershipRepository = SqlMembershipRepository(funnyGuilds.database),
            invitationRepository = SqlInvitationRepository(funnyGuilds.database),
            transactionManager = funnyGuilds.database,
            server = context
        )

        funnyGuilds.registerComponent(guildService)

        val players = GuildCommandPlayers(funnyGuilds.getComponent<UserService>(), context)
        context.registerCommand(CreateGuildCommand(guildService, players))
        context.registerCommand(GuildInfoCommand(guildService, players))
        context.registerCommand(InviteCommand(guildService, players))
        context.registerCommand(JoinGuildCommand(guildService, players))
        context.registerCommand(LeaveGuildCommand(guildService, players))
        context.registerCommand(KickCommand(guildService, players))
        context.registerCommand(DeputyCommand(guildService, players))
        context.registerCommand(LeaderCommand(guildService, players))
        context.registerCommand(DeleteGuildCommand(guildService, players))
    }

}
