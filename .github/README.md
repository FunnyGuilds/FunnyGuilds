# FunnyGuilds 6.x

[Polski](README-PL.md) · [FunnyGuilds documentation](https://funnyguilds.dzikoysk.net/en/) · [Discord](https://discord.gg/CYvyq3u)

FunnyGuilds 6.x is the in-development rewrite. It currently creates player profiles on join and supports creating a guild with `/create <name>` (`funnyguilds.commands.create`).

## Development

Use Java 25 and Minecraft 26.3 on Paper. The development server and API are pinned to Paper build 270.

- Run `./gradlew build` to build the plugin and run the integration tests.
- Run `./gradlew :funnyguilds-targets:spigot-server:core:runServer` to start the development server.
- Use a fresh server directory for the rewrite. For released versions, see the [download page](https://funnyguilds.dzikoysk.net/en/download/).
