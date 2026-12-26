package net.dzikoysk.funnyguilds.feature.command.admin;

import net.dzikoysk.funnycommands.stereotypes.FunnyCommand;
import net.dzikoysk.funnyguilds.event.SimpleEventHandler;
import net.dzikoysk.funnyguilds.event.guild.GuildPreTagChangeEvent;
import net.dzikoysk.funnyguilds.event.guild.GuildTagChangeEvent;
import net.dzikoysk.funnyguilds.feature.command.AbstractFunnyCommand;
import net.dzikoysk.funnyguilds.feature.command.GuildValidation;
import net.dzikoysk.funnyguilds.guild.Guild;
import net.dzikoysk.funnyguilds.shared.formatter.FunnyFormatter;
import net.dzikoysk.funnyguilds.user.User;
import org.bukkit.command.CommandSender;
import static net.dzikoysk.funnyguilds.feature.command.DefaultValidation.when;

public final class TagCommand extends AbstractFunnyCommand {

    @FunnyCommand(
            name = "${admin.tag.name}",
            permission = "funnyguilds.admin",
            completer = "guilds:3",
            acceptsExceeded = true
    )
    public void execute(CommandSender sender, String[] args) {
        when(args.length < 2, config -> config.generalNoTagGiven);
        Guild guild = GuildValidation.requireGuildByTag(args[0]);

        String tag = args[1];
        when(this.guildManager.tagExists(tag), config -> config.createTagExists);

        User admin = AdminUtils.getAdminUser(sender);

        String oldTag = guild.getTag();
        if (!SimpleEventHandler.handle(new GuildPreTagChangeEvent(AdminUtils.getCause(admin), admin, guild, oldTag, tag))) {
            return;
        }

        if (!this.guildManager.retagGuild(guild, oldTag, tag)) {
            return;
        }

        FunnyFormatter formatter = new FunnyFormatter()
                .register("{OLD_TAG}", oldTag)
                .register("{TAG}", guild.getTag());

        this.messageService.getMessage(config -> config.adminTagChanged)
                .with(formatter)
                .receiver(sender)
                .send();
        SimpleEventHandler.handle(new GuildTagChangeEvent(AdminUtils.getCause(admin), admin, guild, oldTag, tag));
    }

}
