# FunnyGuilds for Skript

The [English reference](../../docs/src/content/docs/en/skript.mdx) and
[Polish reference](../../docs/src/content/docs/skript.mdx) cover installation,
script examples and all operations. This module is part of the FunnyGuilds jar.
Only install that jar and Skript on the server.

## Compatibility inventory

The baseline is [FunnySkAddon master at c780c59](https://github.com/FunnyGuilds/FunnySkAddon/tree/c780c59659043d7d28b2cb8d2d09593f1b1c6ac4).
It has 157 documented features plus two value types. The counts below describe
the public capabilities of that revision. Spelling alternatives count once.

| Category | Count | What script authors can do |
|---|---:|---|
| Guild checks | 9 | Check existence, ban, build lock, attack protection, location in a region, heart protection, guild PvP, global ally PvP and bilateral ally PvP. |
| Player checks | 7 | Check guild membership, a specific guild, leadership, deputy status, any region, a specific region and build permission. |
| Guild effects | 16 | Add/remove members and deputies, set owner, home, enlargement, name and tag, set/add/remove lives and validity, delete a guild. |
| Player effects | 16 | Assign a guild and set/add/remove points, kills, deaths, assists and logouts. |
| Guild expressions | 30 | List and find guilds, translate a tag into a name, read identity, leadership, members, deputies, online subsets, allies, PvP, lives, creation, expiration, time left, region geometry, occupants, home, heart and ranking. |
| Player expressions | 9 | Find membership or the guild under a player, read five counters, KDR and position. |
| Leaderboards | 2 | Get the guild or offline player at a one-based position in a default or named ranking. |
| Configuration | 10 | Get normal and VIP creation items, levels and money, and items for joining, enlarging, extending validity and teleporting home. |
| Guild events | 35 | Observe lifecycle, ban, naming, chat, economy, region, combat, heart, role, membership, invitations and alliances. |
| Rank events | 6 | Observe each of the five counters and the combined combat points result. |
| Event expressions | 17 | Read actor, affected player, guild, ally, member, cause, delta, blocks, location, message, channel, receivers, name, tag, lives, reason and duration. |
| Types | 2 | Display, store and retrieve guilds and event causes. |

### Migration decisions

- `guild pre rename` and `guild pre tag change` provide two additional veto
  points. `guild pre chat` and `guild chat` refer to distinct phases.
- The `change` expression follows the actual rank event, including assists
  and logouts. Time in an event is a signed millisecond count. `validity time`
  is a non-negative Skript timespan. `chat type` returns its channel name as
  text. Event lists support multiple results.
- Use `guild {_g} exists` to check registration and `delete guild {_g}` for
  intentional deletion. Ordinary variable checks and deletion belong to Skript.
  Stale references cannot change a guild. Unknown inputs do not create users.
- A transfer checks both events before removing the old membership. Only a
  member can become leader or deputy. A guild owner cannot be transferred.
  Out-of-range levels and invalid names or tags are ignored.
- `/funnyguilds skript` replaces the standalone information command. Version
  checks, update notifications, metrics and message configuration belong to
  FunnyGuilds. No second update poll, telemetry identifier, old permission
  namespace, developer mode or migration of the old plugin config is required.
  Back up old variables before migration. There is no bulk rewrite of stored
  values or guarantee that malformed old records can be recovered.

## Registration and API choices

The target is [Skript 2.17.2](https://github.com/SkriptLang/Skript/releases/tag/2.17.2).
The following links refer to that release, so a change in the current development
branch cannot silently change the contract described here.

1. `:extensions:skript` compiles against `:plugin` and the external Skript API.
   The plugin has a runtime-only dependency on the module. The plugin's
   `SkriptIntegration` interface contains only host and JDK types. The normal
   `HookManager` presence, enablement and `disabled-hooks` checks run before
   `SkriptHook` uses `ServiceLoader` with the host class loader. The service
   descriptor and its provider must survive Shadow minimization.
2. The provider registers once during startup through
   [`Skript.instance()` and `registerAddon`](https://github.com/SkriptLang/Skript/blob/2.17.2/src/main/java/org/skriptlang/skript/Skript.java).
   It also supplies live version and addon data to the host command. The
   command owns authorization and translated output. Host code must never
   reference a Skript class, including in an exposed method signature.
3. Use the addon's [syntax registry](https://github.com/SkriptLang/Skript/blob/2.17.2/src/main/java/org/skriptlang/skript/registration/SyntaxRegistry.java)
   and [builder suppliers](https://github.com/SkriptLang/Skript/blob/2.17.2/src/main/java/org/skriptlang/skript/registration/SyntaxInfo.java).
   Each successfully parsed statement gets its own inputs and negation state.
   Evaluate inputs at execution time. Keep optional input slots intact. Check
   for deferred object literals before evaluating expressions. Group aliases in
   the same registration. Use inferred priority unless expressions overlap.
   Guild location properties use Skript's property priority so `guild at`
   can consume the full location expression before a property matches. Check new
   patterns against Skript's own syntax, especially `set` and `delete`. Variables
   can change type between calls. Shared rank properties select the guild or
   player at execution time so the registration order cannot change the result.
4. Bind Bukkit classes through
   [`BukkitSyntaxInfos.Event`](https://github.com/SkriptLang/Skript/blob/2.17.2/src/main/java/org/skriptlang/skript/bukkit/registration/BukkitSyntaxInfos.java)
   and `SimpleEvent`. Register default values through the addon's
   [`EventValueRegistry`](https://github.com/SkriptLang/Skript/blob/2.17.2/src/main/java/org/skriptlang/skript/bukkit/lang/eventvalue/EventValueRegistry.java).
   Additional fields check both parser context and runtime event type.
   Do not wrap or independently re-fire the underlying event.
5. Skript's [class registry](https://github.com/SkriptLang/Skript/blob/2.17.2/src/main/java/ch/njol/skript/registrations/Classes.java)
   handles type parsing, display and serialization. Store a guild UUID and
   resolve it against the current manager. Read the current configuration on
   every lookup. Copy mutable items and locations before passing them to a script.
   Define each type's display name in `funnyguilds/skript/default.lang` and load
   the addon's language file before registering the classes.

### Where to make changes

`FunnyGuildsAddon` wires the following packages together at startup:

- [`registration`](src/main/kotlin/net/dzikoysk/funnyguilds/extension/skript/registration)
  contains `Syntax`, the builders for expressions, conditions, effects and
  events, and the adapters that resolve arguments for each invocation. It
  takes a `SkriptAddon` and has no dependency on the FunnyGuilds plugin API.
- [`elements`](src/main/kotlin/net/dzikoysk/funnyguilds/extension/skript/elements)
  defines the patterns, event bindings, types and serializers. Add syntax
  to the corresponding `Syntax` extension function here. A single value uses
  `value<T>` and returns `null` when absent. A list uses `values<T>` and
  returns an empty collection. Pass the plugin to declarations that need it.
- [`domain`](src/main/kotlin/net/dzikoysk/funnyguilds/extension/skript/domain)
  handles lookups, validation, mutations and event sequencing. Keep these
  operations independent of Skript so they can be tested directly.

For example, `elements/MembershipEffects.kt` resolves the arguments for
`set ... owner to ...`. `domain/Membership.kt` checks membership, dispatches
the cancellable event and rechecks membership before changing the owner.

## Verification

Run from the repository root:

```sh
./gradlew :extensions:skript:test
./gradlew :plugin:test --tests '*SkriptHookTest' --tests '*FunnyGuildsCommandTest'
./gradlew build
```

The module uses JUnit Jupiter and MockK. `SyntaxTest` exercises the registration
API without the plugin. `RegistryTest` creates `Skript.of(...)`,
registers an addon and exercises real syntax and event value registries,
suppliers, parser context, pattern compilation and evaluation. It supplies
the type table normally installed by the server. Other tests cover lookups,
configuration fallback, variable serialization, signed deltas, listener
overrides, cancellation and reentrant membership changes.

Skript's [own JUnit runner](https://github.com/SkriptLang/Skript/blob/2.17.2/src/main/java/ch/njol/skript/Skript.java)
uses JUnit 4 and searches Skript's own test jar. It does not discover Jupiter
tests in an addon. Headless checks do not establish which syntax wins during
full script loading alongside a particular set of addons.

### Disposable Paper tests

Use an isolated, empty Paper test installation with the applicable license
already accepted. Bind to loopback, use a supported JDK, and install Skript
2.17.2 and the `FunnyGuilds*.jar` from `plugin/build/libs/`. Never run this
mode on a production server: the fixtures change guild and player data, and
Skript stops the server on completion.

Run the following command from the server directory for each step below.
Keep only that step's script in `tests/`. Archive `test_results.json` between
runs. Each result must list the expected names in `succeeded`, an empty
`failed` map and `docsFailed: false`. Check the log for exceptions too.

```sh
java -Dskript.testing.enabled=true -Dskript.testing.junit=false \
  -Dskript.testing.dir=tests -Dskript.testing.results=test_results.json \
  -jar paper.jar --nogui
```

1. **Empty server.** Copy [`funnyguilds.sk`](src/test/skript/funnyguilds.sk)
   to `tests/`. Expect `FunnyGuilds guild lookup` and `FunnyGuilds values`.
   This also parses examples using native Skript syntax alongside addon syntax.
2. **Saved game data.** Stop the server before copying [the fixture data](src/test/fixtures/data)
   into `plugins/FunnyGuilds/data/`, preserving the `guilds`, `regions` and
   `users` subdirectories. Keep the default flat storage and regions enabled.
   Run [`changes.sk`](src/test/fixtures/changes.sk). Expect `FunnyGuilds guild changes`,
   `FunnyGuilds member changes`, `FunnyGuilds player changes` and `FunnyGuilds save variables`.
   These cover `/fg skript` output in the log, guild and player statistics,
   membership, vetoes, renaming, region lookup and validity. The script leaves
   a renamed guild and two Skript variables for the next step.
3. **Restart.** Keep the same world, game data and Skript variables. Replace
   `changes.sk` with [`restart.sk`](src/test/fixtures/restart.sk). Expect
   `FunnyGuilds restore variables`. This checks the stored cause, guild UUID
   lookup after a rename, and the absence of the old guild record.

The [Skript test mode](https://github.com/SkriptLang/Skript/blob/2.17.2/src/main/java/ch/njol/skript/test/runner/TestMode.java)
fixtures run without connected players. For manual server acceptance, additionally verify:

- Start without Skript, with `disabled-hooks: [Skript]`, and with Skript
  enabled. Only the last case should register syntax. `/fg skript` should
  report the proper state and deny non-admins.
- Check `guild pre chat` vetoes delivery and `guild chat` fires once on an
  allowed message.
- Save a guild variable, delete the guild and reuse the name. The old
  variable must never resolve to the new guild.
