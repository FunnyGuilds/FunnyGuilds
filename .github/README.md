# FunnyGuilds 6.x

[Polski](README-PL.md) · [FunnyGuilds documentation](https://funnyguilds.dzikoysk.net/en/) · [Discord](https://discord.gg/CYvyq3u)

FunnyGuilds 6.x is the in-development rewrite. Players get a profile on join. Guilds, roles, invitations, and claims are saved in the SQLite database at `plugins/FunnyGuilds/funnyguilds.db`. This version starts with a fresh SQLite database and leaves earlier 6.x H2 files untouched. It does not import their data.

## Guild commands

- `/create <name>` creates a guild. `/info [name]` shows its members and roles.
- Owners and deputies can use `/invite <player>` to invite someone or revoke the invitation. Players can use `/join [name]` to list or accept invitations and `/leave` to leave.
- Owners and deputies use `/gkick <player>` to remove members. Owners can also remove deputies, toggle the deputy role with `/deputy <player>`, transfer ownership with `/leader <player>`, or disband with `/delete confirm`.
- Command permissions use `funnyguilds.commands.<command>`, with `funnyguilds.commands.kick` for `/gkick`. They are granted by default and guild roles govern who can act.

To enable regions, set `enabled: true` in `plugins/FunnyGuilds/regions.yml` and restart. A new guild claims a square centered on its founder. The radius defaults to 50 blocks. Claims cannot overlap. Protection covers blocks placed or broken directly by players, and only guild members can do that inside their claim.

## Development

Use Java 25 and Minecraft 26.3 on Paper. The development server and API are pinned to Paper build 270.

- Run `./gradlew build` to build the plugin and run the integration tests.
- Run `./gradlew :funnyguilds-targets:spigot-server:core:runServer` to start the development server.
- Use a fresh server directory for the rewrite. For released versions, see the [download page](https://funnyguilds.dzikoysk.net/en/download/).
