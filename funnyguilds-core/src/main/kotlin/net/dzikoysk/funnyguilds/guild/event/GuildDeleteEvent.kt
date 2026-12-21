package net.dzikoysk.funnyguilds.guild.event

import net.dzikoysk.funnyguilds.guild.model.Guild

/** Fired before the guild is removed. */
class GuildDeleteEvent internal constructor(guild: Guild) : GuildEvent(guild)
