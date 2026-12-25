# What servers and addons can call in 5.x

This is the interface inventory for the [5.x baseline][five]. Use it with [gameplay](gameplay.md) and [systems](systems.md). The unit counted is a **registration**, regardless of aliases, argument variants, conditional enablement or subcommands inside the handler. Source wins over examples in the [command guide][guide].

## 53 command registrations

There are **27 user handlers, 25 admin handlers including the root, and one bundled extension command**. Compare the [registry][registry], [defaults][defaults], [player handlers][players], [admin handlers][admins] and [panel][panel]. A disabled user entry is omitted, enlargement also depends on configured items, and extensions have their own settings. The admin defaults are configurable full strings. Preserve alias/permission checks, player vs console binding, validation/localized errors and completion for guilds, allies, members, invitees, incoming invites, players, stat operations and item types. There is no registered `/top` or `/ranking`.

The node column omits `funnyguilds.`. The guild check column abbreviates `command.*` permissions. These are separate checks. A blank guild check here means no such annotation, not unrestricted execution. `P` means a related command exists in the [6.x prototype][sixcommands], with **partial** parity only. `-` means no corresponding registration there.

| ID | 5.x default and aliases | Node | Guild check | Behavior and variants | 6.x |
|---|---|---|---|---|---|
| U01 | `/funnyguilds`, `/fg` | See below | | Version, help, maintenance and diagnostics | - |
| U02 | `/gildia`, `/gildie`, `/g` | `guild` | | Guild command help | - |
| U03 | `/zaloz <tag> <name>` | `create` | | Validate, charge and found guild | P: `/create <name>` |
| U04 | `/usun` | `delete` | `delete` | Request disbanding | P: `/delete` |
| U05 | `/potwierdz` | `delete` | `delete` | Confirm a pending deletion | P: `/delete confirm` works without a prior request. Restore pending confirmation bound to actor and guild. |
| U06 | `/zapros <player>` or `/zapros * [radius]` | `invite` | `invite` | Toggle invitation or batch nearby users; configurable token, case, range 10 by default, maximum 50 | P: `/invite <player>` |
| U07 | `/dolacz [tag]` | `join` | | List invitations or accept one, check capacity/items, expire competing invitations | P: `/join [name]` |
| U08 | `/opusc` | `leave` | `leave` | Leave guild | P: `/leave` |
| U09 | `/wyrzuc <player>` | `kick` | `kick` | Remove a member | P: `/gkick <player>` |
| U10 | `/lider <player>`, `/zalozyciel` | `leader` | Owner | Transfer leadership | P: `/leader <player>` |
| U11 | `/zastepca <player>` | `deputy` | `deputy` | Grant/revoke deputy | P: `/deputy <player>` |
| U12 | `/przedluz [period]` | `validity` | `extend-validity` | Default or configured duration; renewal quote and purchase | - |
| U13 | `/przedmioty` | `items` | | Eligible set and progress in GUI or chat | - |
| U14 | `/info [tag]` | `info` | | Named guild or player's own guild; console supplies tag | P: `/info [name]` rejects console. Restore explicit console lookup. |
| U15 | `/gracz [player]` | `playerinfo` | | Named player or self; guild, rank, combat stats and gain/loss prediction relative to viewer | - |
| U16 | `/baza` | `base` | `base` | Paid/delayed home travel | - |
| U17 | `/ustawbaze`, `/ustawdom` | `setbase` | `set-base` | Set guild home | - |
| U18 | `/powieksz` | `enlarge` | `enlarge` | Purchase next expansion | - |
| U19 | `/ucieczka`, `/escape` | `escape` | | Escape foreign territory | - |
| U20 | `/tnt` | `tnt` | | Show TNT availability | - |
| U21 | `/sojusz [tag]` | `ally` | `ally` | List incoming offers, propose, revoke or accept | - |
| U22 | `/rozwiaz [tag]` | `break` | `ally` | List allies or end alliance | - |
| U23 | `/wojna <tag> [zakoncz\|end]` | `war` | `war` | Declare or withdraw own declaration; keywords configurable | - |
| U24 | `/kupzycie`, `/wykup`, `/buylife`, `/wykupzycie` | `buylife` | `buy-life` | Buy a guild life | - |
| U25 | `/pvp [tag]`, `/ustawpvp` | `pvp` | `pvp` | Toggle intra-guild or specific allied PvP | - |
| U26 | `/rankreset`, `/resetrank` | `rankreset` | | Player only. Check and consume `rank-reset-needed-items` (one diamond by default); restore points to `rank-start` (1000), retain counters | - |
| U27 | `/statsreset`, `/resetstats` | `statsreset` | | Player only. Check and consume `stats-reset-needed-items` (one diamond by default); restore starting points and zero kills, deaths, assists and logouts | - |
| X01 | `/panel` (`guild-panel.panel`) | `panel` | Member | Open guild management; check each action again | - |

Both [reset handlers][players] send before/after values and use [rank setters][user-rank] that clamp negative values to zero and mark the user changed. Neither initiates its own immediate SQL save or a rank-change event. Verify insufficient items, unchanged counters on rank-only reset, and restart after the next save.

U01 dispatches by first argument ([handler][fg], [diagnostic selector][bin]):

- Empty/unrecognized: version. `help`: help. `check` or `update`: force a version check. The root annotation has no permission requirement, but the [version service][version] requires `funnyguilds.admin` even for a forced check.
- `reload` or `rl`: `funnyguilds.reload`; report partial success if the previous items snapshot was retained.
- `save-all`: `funnyguilds.admin`; save data and invitations. In a write-through system redefine this explicitly as a checkpoint/health operation or document retirement.
- `funnybin`: `funnyguilds.admin`; defaults to config and log. `config`, `log`, `bundle <files...>` select inputs. `custom` constructs a task without returning it, so it falls through to help. Treat this as a defect. Require preview, redaction and explicit consent before any future upload.

All 25 admin registrations below check `funnyguilds.admin`. None appears in the 6.x guild command registry. Names below include the default root. `op` in the last five rows is `set`, `add` or `remove`, case-insensitive.

| ID | Default | Operation |
|---|---|---|
| A01 | `/ga` | Admin help |
| A02 | `/ga dodaj <tag> <player>` | Add a guildless user directly |
| A03 | `/ga usun <tag>` | Delete the guild by tag |
| A04 | `/ga wyrzuc <player>` | Remove a non-owner from their guild |
| A05 | `/ga nazwa <tag> <name>` | Rename guild and associated region |
| A06 | `/ga tag <tag> <new-tag>` | Retag a guild |
| A07 | `/ga lider <tag> <player>` | Transfer leadership to a member |
| A08 | `/ga zastepca <tag> <player>` | Toggle a member's deputy status |
| A09 | `/ga przedluz <tag> <duration>` | Extend validity, subject to ban/time checks |
| A10 | `/ga enabled` | Toggle the runtime guilds-enabled flag |
| A11 | `/ga ban <tag> <duration> <reason...>` | Timed guild ban with reason |
| A12 | `/ga unban <tag>` | Lift ban |
| A13 | `/ga items <player> <type> [set]` | Give online player items; `guild` accepts a set name or resolves eligibility. Other types: `base`, `join`, `enlarge`, `validity`, `rankReset`, `statsReset`, `firstGuildReward` |
| A14 | `/ga tp <tag>` | Teleport caller to **region center** ([handler][tp]) |
| A15 | `/ga baza <player>` | Teleport online player to **their guild home** |
| A16 | `/ga przenies <tag>` | Relocate region to admin position, with spacing checks |
| A17 | `/ga ochrona <tag> yyyy/MM/dd HH:mm:ss` | Set protection deadline, interpreted in system time zone ([handler][protection]) |
| A18 | `/ga tnt <tag> <duration>` | Set timed TNT bypass |
| A19 | `/ga zycia <tag> <lives>` | Set guild lives |
| A20 | `/ga spy` | Toggle guild chat monitoring for caller |
| A21 | `/ga points <op> <player> <amount>` | Change points via event-adjustable delta |
| A22 | `/ga kills <op> <player> <amount>` | Change kills |
| A23 | `/ga deaths <op> <player> <amount>` | Change deaths |
| A24 | `/ga logouts <op> <player> <amount>` | Change combat logouts |
| A25 | `/ga assists <op> <player> <amount>` | Change assists |

**Migration trap:** the [6.x registry][sixmodule] installs nine commands. It uses `funnyguilds.commands.<action>` with `kick` for `gkick`, and [defaults them to true][sixplugin]. The two deletion rows above map to one command. A Polish alias does not preserve old tag semantics, permission denies, confirmation state or costs. Choose a server-wide compatibility profile during import. Resolve old explicit denies before enabling new default grants; flag collisions and test console, aliases and command completion. Keep stable action IDs independent of displayed names.

## Permission surfaces

- [Server declarations][plugin]: `funnyguilds.*` groups `player` (default true), `admin` and `vip` (operator defaults). The 26 player nodes are the distinct player/extension nodes above. `admin` includes `reload`, `admin.build`, `admin.interact`, `admin.teleport`, `admin.notification` and a **false** child `admin.disabledummy`. Distinguish bypassing protection/interaction/teleport, receiving movement information and suppressing the dummy.
- VIP children are `vip.items`, `vip.rank`, `vip.base`, `vip.baseTeleportTime`. The latter two affect base cost/time. Do not equate historical declarations with a live requirement: the [item settings][items] use configurable nodes including `funnyguilds.items.vip` and `funnyguilds.items.admin.bypass`. Also check `funnyguilds.ranking.exempt` and `funnyguilds.bypass.rank-ip-protect-guild` in their respective enabled modes.
- [15 guild command keys][cp]: the 13 different `command.*` checks in the table plus `manage-permissions` and `view-audit`. Check ownership separately. Preserve the difference between delegated grants, role defaults, member overrides and integration decisions.
- [10 protection keys][pp], prefixed `protection.`: `block-break`, `block-place`, `block-ignite`, `bucket-fill`, `bucket-empty`, `hanging-place`, `hanging-break`, `entity-place`, `open-container`, `use-mechanism`.
- [Eight typed keys][gp]: `user.position` (display component), `member.list.priority` (integer), and `guild.chat`, `ally.chat`, `global.chat` each with `.use` and `.see`. Registration of a key alone does not establish an enforcement site. Preserve custom namespaces and value types.

## 45 concrete event classes

Inventory from the [event tree][events] plus the [permission events][pe]. The following list uses exact class names and excludes abstract bases. Test the **call site** as well as the class: some handlers act on cancellation, some adjust values and some only notify. The [common base][base] supports a cancellation message and optional actor with `ADMIN`, `CONSOLE`, `SYSTEM`, `USER`, `COMBAT` or `UNKNOWN` cause. The role notification has its own base. Proposed 6.x contracts should explicitly name the execution phase and allowed result.

| Family | Classes | Contract to preserve or clarify |
|---|---|---|
| Identity and lifetime (9) | `GuildPreCreateEvent`, `GuildCreateEvent`, `GuildPreRenameEvent`, `GuildRenameEvent`, `GuildPreTagChangeEvent`, `GuildTagChangeEvent`, `GuildDeleteEvent`, `GuildBanEvent`, `GuildUnbanEvent` | Separate veto from outcome; include admin, expiry and conquest deletion. The 6.x prototype's cancellable create and non-cancellable delete have different semantics. |
| Membership (8) | `GuildMemberInviteEvent`, `GuildMemberRevokeInviteEvent`, `GuildMemberAcceptInviteEvent`, `GuildMemberJoinEvent`, `GuildMemberKickEvent`, `GuildMemberLeaveEvent`, `GuildMemberLeaderEvent`, `GuildMemberDeputyEvent` | Distinguish acceptance from admission, voluntary from forced actions. |
| Roles and decisions (3) | `GuildRoleChangeEvent`, `GuildPermissionCheckEvent`, `GuildPermissionProtectionCheckEvent` | Committed policy before/after; permission checks supply a typed result or error, and explicitly reject direct cancellation. |
| Territory and renewal (7) | `GuildBaseChangeEvent`, `GuildMoveEvent`, `GuildEnlargeEvent`, `GuildExtendValidityEvent`, `GuildRegionEnterEvent`, `GuildRegionLeaveEvent`, `GuildEntityExplodeEvent` | Distinguish immediate movement/explosion decisions from persistent actions. |
| Alliances (4) | `GuildSendAllyInvitationEvent`, `GuildRevokeAllyInvitationEvent`, `GuildAcceptAllyInvitationEvent`, `GuildBreakAllyEvent` | Retain direction and both guild IDs. |
| Hearts, war and lives (6) | `GuildHeartInteractEvent`, `GuildHeartLivesChangeEvent`, `GuildLivesChangeEvent`, `GuildBuyLifeEvent`, `GuildLifeGainEvent`, `GuildWarWinEvent` | Keep interaction, heart health, guild lives, cost, gain reason and win outcome distinct. |
| Chat (2) | `GuildPreChatEvent`, `GuildChatEvent` | Preserve channel, sender, formatting/recipient controls and asynchronous context. |
| Ranking (6) | `AssistsChangeEvent`, `CombatPointsChangeEvent`, `DeathsChangeEvent`, `KillsChangeEvent`, `LogoutsChangeEvent`, `PointsChangeEvent` | Separate combat calculation from individual mutable deltas and admin edits. |

## What addon authors can reach

The [developer guide][api] describes a subset of the [plugin entry point][entry]. This is a migration inventory of capabilities, including publicly reachable internals. It does not promise binary compatibility with every public Java method.

| 5.x surface | Existing use | Recommended 6.x replacement |
|---|---|---|
| Singleton, version, logger, plugin data folder, enable/disable, reload, task scheduling and dynamic listeners | Bootstrap, config access, conditional listeners and lifecycle | Versioned host registration, scoped services, validated config snapshots, cancellable subscriptions |
| User, guild and region managers; membership and invitation lists | UUID/name/player/tag and batch lookups, existence, guild membership, location/nearby queries, mutable registration and removal | Read-only snapshots with explicit freshness and async queries; typed commands with an actor for every write |
| Rank managers, tops, damage manager | Register custom user/guild tops, enumerate/recalculate, track combat | Typed statistic and leaderboard providers with bounded reads and immutable combat facts |
| Guild permission checker, roles, membership, base, diplomacy, purchases and audit services | Stored decision plus source, event-aware decision, overrides and delegation, transactions initiated by GUI or commands | Shared use cases and policy providers; audit subscribed to committed actions |
| Item set service, requirement checker and item config | Resolve eligibility, count custom items and quote requirements | Versioned requirement/price provider with revalidation and payment receipts |
| [Extensions API][extensions], panel, role-name input, GUI helpers | Startup command IDs, aliases, configured extension settings, per-session panel access, purchase callbacks, views and audit pages | Separate command/GUI contributions; session-bound tokens, rechecked server-side actions and portable view data |
| Messages; basic, time, user, guild, rank and tablist placeholders; optional renderer, nametag and dummy | Localization, formatting, replacement, per-viewer presentation and external expansions | Namespaced pure resolvers, cached views, target-specific rendering and optional bridges |
| Server/NMS, entity helper, injector, database, data model, persistence and invitation handlers | Platform operations, direct dependencies and storage internals | Private adapters; expose capability intents, import/export and health. No raw database, platform handle or dependency container in the portable addon API. |

**Parity gate:** for each row record `ported`, `replaced` with an operator migration, `unavailable on target` with a diagnostic, or `retired` with explicit approval. Test a valid path, a denied path, stale/repeated requests and the missing-dependency case. A public event name, manifest entry or empty module is insufficient evidence of behavior.

[five]: https://github.com/FunnyGuilds/FunnyGuilds/tree/327ed32cd9d09da6bcf20252b78f3a296fdc3009
[registry]: https://github.com/FunnyGuilds/FunnyGuilds/blob/327ed32cd9d09da6bcf20252b78f3a296fdc3009/plugin/src/main/java/net/dzikoysk/funnyguilds/feature/command/FunnyCommandsConfiguration.java
[defaults]: https://github.com/FunnyGuilds/FunnyGuilds/blob/327ed32cd9d09da6bcf20252b78f3a296fdc3009/plugin/src/main/java/net/dzikoysk/funnyguilds/config/sections/CommandsConfiguration.java
[guide]: https://github.com/FunnyGuilds/FunnyGuilds/blob/327ed32cd9d09da6bcf20252b78f3a296fdc3009/docs/src/content/docs/en/commands.mdx
[players]: https://github.com/FunnyGuilds/FunnyGuilds/tree/327ed32cd9d09da6bcf20252b78f3a296fdc3009/plugin/src/main/java/net/dzikoysk/funnyguilds/feature/command/user
[admins]: https://github.com/FunnyGuilds/FunnyGuilds/tree/327ed32cd9d09da6bcf20252b78f3a296fdc3009/plugin/src/main/java/net/dzikoysk/funnyguilds/feature/command/admin
[panel]: https://github.com/FunnyGuilds/FunnyGuilds/tree/327ed32cd9d09da6bcf20252b78f3a296fdc3009/extensions/guild-panel/src/main/java/net/dzikoysk/funnyguilds/feature/panel
[fg]: https://github.com/FunnyGuilds/FunnyGuilds/blob/327ed32cd9d09da6bcf20252b78f3a296fdc3009/plugin/src/main/java/net/dzikoysk/funnyguilds/feature/command/user/FunnyGuildsCommand.java
[version]: https://github.com/FunnyGuilds/FunnyGuilds/blob/327ed32cd9d09da6bcf20252b78f3a296fdc3009/plugin/src/main/java/net/dzikoysk/funnyguilds/FunnyGuildsVersion.java
[bin]: https://github.com/FunnyGuilds/FunnyGuilds/blob/327ed32cd9d09da6bcf20252b78f3a296fdc3009/plugin/src/main/java/net/dzikoysk/funnyguilds/telemetry/FunnybinAsyncTask.java
[tp]: https://github.com/FunnyGuilds/FunnyGuilds/blob/327ed32cd9d09da6bcf20252b78f3a296fdc3009/plugin/src/main/java/net/dzikoysk/funnyguilds/feature/command/admin/TeleportCommand.java
[protection]: https://github.com/FunnyGuilds/FunnyGuilds/blob/327ed32cd9d09da6bcf20252b78f3a296fdc3009/plugin/src/main/java/net/dzikoysk/funnyguilds/feature/command/admin/ProtectionCommand.java
[plugin]: https://github.com/FunnyGuilds/FunnyGuilds/blob/327ed32cd9d09da6bcf20252b78f3a296fdc3009/plugin/src/main/resources/plugin.yml
[items]: https://github.com/FunnyGuilds/FunnyGuilds/blob/327ed32cd9d09da6bcf20252b78f3a296fdc3009/plugin/src/main/java/net/dzikoysk/funnyguilds/config/sections/items/ItemsConfiguration.java
[cp]: https://github.com/FunnyGuilds/FunnyGuilds/blob/327ed32cd9d09da6bcf20252b78f3a296fdc3009/plugin/src/main/java/net/dzikoysk/funnyguilds/feature/command/GuildCommandPermission.java
[pp]: https://github.com/FunnyGuilds/FunnyGuilds/blob/327ed32cd9d09da6bcf20252b78f3a296fdc3009/plugin/src/main/java/net/dzikoysk/funnyguilds/feature/protection/GuildProtectionPermission.java
[gp]: https://github.com/FunnyGuilds/FunnyGuilds/blob/327ed32cd9d09da6bcf20252b78f3a296fdc3009/plugin/src/main/java/net/dzikoysk/funnyguilds/guild/permission/GenericGuildPermissions.java
[events]: https://github.com/FunnyGuilds/FunnyGuilds/tree/327ed32cd9d09da6bcf20252b78f3a296fdc3009/plugin/src/main/java/net/dzikoysk/funnyguilds/event
[pe]: https://github.com/FunnyGuilds/FunnyGuilds/tree/327ed32cd9d09da6bcf20252b78f3a296fdc3009/plugin/src/main/java/net/dzikoysk/funnyguilds/guild/permission/event
[base]: https://github.com/FunnyGuilds/FunnyGuilds/blob/327ed32cd9d09da6bcf20252b78f3a296fdc3009/plugin/src/main/java/net/dzikoysk/funnyguilds/event/FunnyEvent.java
[api]: https://github.com/FunnyGuilds/FunnyGuilds/blob/327ed32cd9d09da6bcf20252b78f3a296fdc3009/docs/src/content/docs/en/api.mdx
[entry]: https://github.com/FunnyGuilds/FunnyGuilds/blob/327ed32cd9d09da6bcf20252b78f3a296fdc3009/plugin/src/main/java/net/dzikoysk/funnyguilds/FunnyGuilds.java
[user-rank]: https://github.com/FunnyGuilds/FunnyGuilds/blob/327ed32cd9d09da6bcf20252b78f3a296fdc3009/plugin/src/main/java/net/dzikoysk/funnyguilds/user/UserRank.java
[extensions]: https://github.com/FunnyGuilds/FunnyGuilds/tree/327ed32cd9d09da6bcf20252b78f3a296fdc3009/extensions/api/src/main/java/net/dzikoysk/funnyguilds
[sixcommands]: https://github.com/FunnyGuilds/FunnyGuilds/tree/7e9518953cd6ce74508a23b2a626988084d4eb21/funnyguilds-core/src/main/kotlin/net/dzikoysk/funnyguilds/guild/commands
[sixmodule]: https://github.com/FunnyGuilds/FunnyGuilds/blob/7e9518953cd6ce74508a23b2a626988084d4eb21/funnyguilds-core/src/main/kotlin/net/dzikoysk/funnyguilds/guild/GuildModule.kt
[sixplugin]: https://github.com/FunnyGuilds/FunnyGuilds/blob/7e9518953cd6ce74508a23b2a626988084d4eb21/funnyguilds-targets/spigot-server/core/src/main/resources/plugin.yml
