CREATE TABLE guilds (
    id TEXT PRIMARY KEY NOT NULL,
    name TEXT NOT NULL,
    nameKey TEXT NOT NULL UNIQUE
);

CREATE TABLE guild_memberships (
    guildId TEXT NOT NULL REFERENCES guilds(id) ON DELETE CASCADE,
    userId TEXT PRIMARY KEY NOT NULL REFERENCES users(id),
    role TEXT NOT NULL
);

CREATE INDEX idx_memberships_guild ON guild_memberships(guildId);
CREATE UNIQUE INDEX uk_guild_owner ON guild_memberships(guildId) WHERE role = 'OWNER';

CREATE TABLE guild_invitations (
    userId TEXT NOT NULL REFERENCES users(id),
    guildId TEXT NOT NULL REFERENCES guilds(id) ON DELETE CASCADE,
    PRIMARY KEY (userId, guildId)
);
