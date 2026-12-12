package net.dzikoysk.funnyguilds.guild

import net.dzikoysk.funnyguilds.FunnyGuilds
import net.dzikoysk.funnyguilds.FunnyModule
import net.dzikoysk.funnyguilds.InitContext
import net.dzikoysk.funnyguilds.guild._infra.SqlGuildRepository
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
import net.dzikoysk.funnyguilds.guild.member.MembersService
import net.dzikoysk.funnyguilds.guild.member._infra.SqlInvitationRepository
import net.dzikoysk.funnyguilds.guild.member._infra.SqlMembershipRepository
import net.dzikoysk.funnyguilds.server.ServerContext
import net.dzikoysk.funnyguilds.user.UserService

class GuildModule : FunnyModule {

    override fun onLoad(initContext: InitContext) {
        initContext.migrations.add("migrations/guilds/index.txt")
    }

    override fun onEnable(context: ServerContext, funnyGuilds: FunnyGuilds) {
        val guildRepository = SqlGuildRepository(funnyGuilds.database)
        val transactionManager = GuildTransactionManager(funnyGuilds.database)
        val membersService = MembersService(
            membershipRepository = SqlMembershipRepository(funnyGuilds.database),
            invitationRepository = SqlInvitationRepository(funnyGuilds.database),
            guildRepository = guildRepository,
            transactionManager = transactionManager
        )
        val guildService = GuildService(
            guildRepository = guildRepository,
            members = membersService,
            transactionManager = transactionManager,
            server = context
        )

        funnyGuilds.registerComponent(membersService)
        funnyGuilds.registerComponent(guildService)

        val players = GuildCommandPlayers(funnyGuilds.getComponent<UserService>(), context)
        context.registerCommand(CreateGuildCommand(guildService, players))
        context.registerCommand(GuildInfoCommand(guildService, membersService, players))
        context.registerCommand(InviteCommand(membersService, players))
        context.registerCommand(JoinGuildCommand(membersService, players))
        context.registerCommand(LeaveGuildCommand(membersService, players))
        context.registerCommand(KickCommand(membersService, players))
        context.registerCommand(DeputyCommand(membersService, players))
        context.registerCommand(LeaderCommand(membersService, players))
        context.registerCommand(DeleteGuildCommand(guildService, players))
    }

}
