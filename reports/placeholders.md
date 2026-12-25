# FunnyGuilds 5.x placeholder crosswalk

Baseline: `327ed32cd9d09da6bcf20252b78f3a296fdc3009`. This inventories built-in registrations and dynamic rank patterns at startup, not arbitrary sets registered later by another plugin. Tables use uppercase names inside `{...}` unless stated otherwise. See [systems parity](systems.md) for acceptance targets and hook/version context.

## PH-01 - Scope, syntax and registration

- Tab cells/header/footer combine basic, time, user, the user's guild with `G-` prefix, rank patterns and external PlaceholderAPI replacements. The same basic/time/user/guild composition plus rank patterns backs the FG PlaceholderAPI expansion. Static replacements are literal uppercase tokens; rank-top regex is case-insensitive, while the position regex itself requires uppercase `POSITION`/`G-POSITION`. [Tab composition][tab-service], [tab renderer][tab-renderer], [formatter][formatter], [rank patterns][top], [position pattern][positions].
- PlaceholderAPI syntax is `%funnyguilds_<name>%`, e.g. `%funnyguilds_g-avg-points-format%` or `%funnyguilds_gtop-avg_points-1%`. Its implementation uppercases the identifier and wraps it in braces; a null player or player not known to FG yields empty. It does not expose every token used by every chat/command template. `%rel_funnyguilds_tag%` is the only implemented relational identifier: observer and target determine target guild's relationship-colored tag; invalid/null/unregistered participants or another identifier return empty. [PAPI implementation][papi].
- Guild-info messages and guild-facing integrations use the **same guild provider without `G-`**, e.g. `{AVG-POINTS-FORMAT}`, `{TAG}`. Player-info uses the **target** user's provider and local replacements. Passing a custom prefix/suffix/name modifier is possible in the provider API; rank patterns ignore those parameters and match their hard-coded braces. [Guild info][guild-info], [player info][player-info], [hologram][hologram], [dynmap][dynmap], [rank service][rank-service].
- Registered set IDs `funnyguilds_simple`, `funnyguilds_time`, `funnyguilds_player`, `funnyguilds_user`, `funnyguilds_guild`, `funnyguilds_members` identify provider sets, not extra public placeholder prefixes. The basic and guild services each have their own `funnyguilds_simple` set. [Bootstrap][bootstrap], [registration][static-service].

## PH-02 - Static registered symbols

All rows below are registered in the named service, subject to the scope above. A slash separates actual aliases, not optional syntax.

| Tab/PAPI symbol | Value / qualification |
|---|---|
| `TPS`, `USERS`, `GUILDS` | Formatted TPS, count of stored users, count of guilds. [Basic][basic] |
| `HOUR`, `MINUTE`, `SECOND`, `DAY_OF_MONTH`, `MONTH_NUMBER`, `YEAR` | Current time/date numeric fields; numeric values pass through digit padding. [Time][time] |
| `DAY_OF_WEEK`, `MONTH` | Localized full day/month name. [Time][time] |
| `PLAYER` / `NAME` | Target user's name. [User][user] |
| `PING`, `PING-FORMAT` | Ping and configured formatted ping. [User][user] |
| `WORLD` | Online player's world name; empty when unavailable. [User][user] |
| `ONLINE` | Number of online players the target player can see; zero without an online player. [User][user] |
| `HAS-GUILD` | Whether target user has a guild. [User][user] |
| `GUILD-POSITION` | Target user's role/position **within** their guild, not guild leaderboard position. [User][user], [role resolver][user-utils] |
| `POSITION` | User points-top position; documented as deprecated in favor of `POSITION-<type>`. [User][user], [docs][docs] |
| `POINTS`, `KILLS`, `DEATHS`, `ASSISTS`, `LOGOUTS`, `KDR`, `KDA` | User rank metrics; each also registers the exact `-FORMAT` variant. Raw floating ratios use two decimals. [User][user], [user formatting][user-format] |
| `WG-REGION`, `WG-REGIONS` | First region or comma-separated regions from WorldGuard; localized WG no-value if no hook/region. Requires an online player. [User][user] |
| `VAULT-MONEY` | Online player's economy balance with two decimals, or empty when no player, Vault hook or economy provider. [User][user] |
| `G-NAME` / `G-GUILD`, `G-TAG` | Guild name aliases and tag. Guildless fallback uses corresponding localized message. [Guild][guild] |
| `G-OWNER`, `G-DEPUTIES`, `G-DEPUTY` | Owner, deputy list, first deputy in stream; localized missing values. [Guild][guild] |
| `G-MEMBERS`, `G-MEMBERS-ONLINE`, `G-MEMBERS-ALL` | Online-name list, online count, all-member count. No-guild count fallback is zero. [Guild][guild] |
| `G-ALLIES`, `G-ALLIES-TAGS`, `G-ALLIES-ALL`, `G-ENEMIES`, `G-ENEMIES-TAGS`, `G-ENEMIES-ALL` | Names, tags, counts; empty relationship lists use localized no-value and absent counts use zero. [Guild][guild] |
| `G-REGION-SIZE`, `G-PVP` | Territory size or localized no-value; localized PvP status, off for absent guild. [Guild][guild] |
| `G-VALIDITY`, `G-VALIDITY-TIME`, `G-PROTECTION`, `G-PROTECTION-TIME` | Formatted expiry date and remaining duration; missing or expired time uses corresponding localized fallback. [Guild][guild], [guild formatting][guild-format] |
| `G-LIVES`, `G-WAR-MAX-LIVES`, `G-HEART-LIVES`, `G-HEART-LIVES-MAX` | Current lives, configured war max lives, current/max heart lives; zero with no guild. [Guild][guild] |
| `G-LIVES-SYMBOL`, `G-LIVES-SYMBOL-ALL` | Configured filled/empty/overflow lives display, or filled symbol repeated for all lives; absent guild uses lives no-value. [Guild][guild] |
| `G-WARS-WON`, `G-WARS-LOST`, `G-WAR-STREAK` | War totals/streak; each also has a `-FORMAT` variant. [Guild][guild] |
| `G-WARS-LAST` | Last opposing guild tag, or enemies no-value. [Guild][guild] |
| `G-POSITION` / `G-RANK` | Guild average-points-top position; absent or insufficient-member guild uses minimum-members no-value. [Guild][guild] |
| `G-POINTS`, `G-KILLS`, `G-DEATHS`, `G-ASSISTS`, `G-LOGOUTS`, `G-KDR`, `G-KDA` | Aggregate guild rank metrics, each with a `-FORMAT` variant. [Guild][guild] |
| `G-AVG-POINTS`, `G-AVG-KILLS`, `G-AVG-DEATHS`, `G-AVG-ASSISTS`, `G-AVG-LOGOUTS`, `G-AVG-KDR`, `G-AVG-KDA` | Average guild rank metrics, each with a `-FORMAT` variant. [Guild][guild] |

`G-MEMBER-<n>` is registered separately for each integer `1..maxMembersInGuild` **when the provider is created**, not as an unrestricted regex. It sorts online first, then configured member-list priority and case-insensitive name; its color reflects online state subject to `g-member-respect-vanish`; missing members/guild use localized `gMemberNoValue`. Reload changes to the maximum should be tested because the bootstrap constructs this provider once. [Guild][guild], [bootstrap][bootstrap].

## PH-03 - Dynamic rank patterns

| Pattern | Recognized behavior |
|---|---|
| `{PTOP-<type>-<n>}` | User top entry: colored user name plus configured top value display. Optional suffixes `-NAME`, `-UUID`, `-VALUE`; the regex also accepts `-TAG` but returns empty for a present player. |
| `{GTOP-<type>-<n>}` | Guild top entry: colored guild **tag** plus configured top value display. Optional suffixes `-NAME`, `-TAG`, `-VALUE`; regex also accepts `-UUID` but returns empty for a present guild. |
| `{POSITION-<type>}`, `{G-POSITION-<type>}` | Current user/guild position in a named top; no target user returns 0 for user, guildless/unranked returns minimum-members no-value. |

`<type>` is `[A-Za-z_]+`, `<n>` is digits and must parse as an integer >= 1. Invalid numeric index logs an error and leaves the match unchanged; nonexistent/empty top entries return localized player/guild top no-value. The built-in user types are `points`, `kills`, `deaths`, `assists`, `logouts`, `kdr`, `kda`; guild types additionally have `avg_points`, `avg_kills`, `avg_deaths`, `avg_assists`, `avg_logouts`, `avg_kdr`, `avg_kda`, `wars_won`, `war_streak`. Types must be enabled for useful recalculation, and extension-registered tops may add types. `-VALUE` is raw, not `-VALUE-FORMAT`; numeric floating values are printed to two decimals. [Top implementation][top], [positions][positions], [default tops][tops], [top configuration][top-config].

## PH-04 - Formatting, visibility and fallback

- Numeric `-FORMAT` names use `value-formatting` independently of top enablement. Unmatched/missing rules yield the plain number; guildless numeric values are neutral zero, including `0.00` for ratios. Top display templates use local `{VALUE}` / `{VALUE-FORMAT}`: type-specific top rules override global rules, absent type inherits, explicitly empty list or unmatched range returns plain value, and first matching range wins. [Formatting][value-format], [top config][top-config], [docs][docs].
- User top names use online/offline colors and `ptop-respect-vanish`; guild top tags use relationship color if enabled and applicable, otherwise online/offline color with `gtop-respect-vanish`. Individual member slots have their own vanish option. `ONLINE` uses the target player's `canSee`, not a global count. Guild-member list behavior and other visibility settings are distinct; do not treat all vanish switches as equivalent. [Top implementation][top], [guild][guild], [user][user], [user-utils][user-utils].
- Player-facing guild property fallback is provider-specific: names, dates, lists and positions use localized no-value messages; counts and numeric stats usually return zero; PvP returns off. PlaceholderAPI serializes rendered components to legacy section colors. Unknown identifiers for a known player are passed through as the wrapped unresolved `{IDENTIFIER}`, rather than necessarily returning empty. [Fallback][fallback], [guild][guild], [PAPI][papi].

## PH-05 - Contextual tokens are not general resolvers

These are examples of complete local families in the cited producers, not a claim that every language string receives them. A spelling may coincide with a general symbol while referring to a different object.

| Context | Local symbols and scope |
|---|---|
| Guild/ally/global chat | `{PLAYER}`, `{TAG}`, `{POS}`, `{MESSAGE}`; spy receives original prefixed message. `{POS}` is registered twice, configuration value first. Ordinary general chat is not automatically substituted. [Chat][chat] |
| Player info | `{PLAYER}`, `{POINTS}`, `{KILLS}`, `{DEATHS}`, `{ASSISTS}`, `{LOGOUTS}`, `{KDR}`, `{KDA}`, `{RANK}`, `{GUILD}`, `{TAG}`, `{POINTS-GAIN}`, `{POINTS-GAIN-FORMATTED}`, `{POINTS-LOSS}`, `{POINTS-LOSS-FORMATTED}`; plus target user provider. `{RANK}` here is player points position, not `G-RANK`. [Player info][player-info] |
| Combat/death | `{ATTACKER}`, `{VICTIM}`, `{ATTACKER-CHANGE}`, `{VICTIM-CHANGE}`, their `-FORMATTED` variants, `{WEAPON}`, `{WEAPON-NO-AMOUNT}`, `{ATTACKER-HEALTH}`, `{ATTACKER-HEARTS}`, `{ATTACKER-TAG}`, `{VICTIM-TAG}`, `{ASSISTS}`; assist-specific `{ASSIST-CHANGE}`, `{SHARE}` and nested entry `{PLAYER}`, `{CHANGE}`, `{SHARE}`. [Death][death] |
| Prediction | Attacker message: `{VICTIM}`, `{ATTACKER-CHANGE}`, `{ATTACKER-CHANGE-FORMATTED}`; victim message: `{ATTACKER}`, `{VICTIM-CHANGE}`, `{VICTIM-CHANGE-FORMATTED}`. [Damage][damage] |
| Nametag | `{REL_TAG}`, `{POS}` plus the simple **guild** provider `{NAME}`, `{GUILD}`, `{TAG}` and optional external normal/relational PAPI. Thus `{NAME}` in this formatter is the target guild's name, not the general user-provider name; relative target/viewer semantics differ from normal `G-TAG`. [Nametag][nametag], [guild][guild] |
| Top value display | `{VALUE}`, `{VALUE-FORMAT}` belong inside configured top value templates, not standalone registered user placeholders. [Formatting][value-format] |
| Rank/stat reset | `{LAST-RANK}`, `{CURRENT-RANK}`; `{LAST-POINTS}`, `{CURRENT-POINTS}`, `{LAST-DEATHS}`, `{CURRENT-DEATHS}`, `{LAST-KILLS}`, `{CURRENT-KILLS}`, `{LAST-ASSISTS}`, `{CURRENT-ASSISTS}`, `{LAST-LOGOUTS}`, `{CURRENT-LOGOUTS}` in the respective reset output. [Rank reset][rank-reset], [stats reset][stats-reset] |
| Items/requirements | `{PLAYER}`, `{SET}`, `{STATUS_COLOR}`, `{CURRENT}`, `{REQUIRED}`, `{ITEM}`, `{KEY}` only in the particular relevant requirement messages. [Items][items] |
| Update / diagnostic upload | `{VERSION_TYPE}`, `{CURRENT_VERSION}`, `{NEWEST_VERSION}`, `{GITHUB_LINK}`, `{DISCORD_LINK}`; diagnostic upload `{NUM}`, `{TOTAL}`, `{FILE}`, `{LINK}`. [Version][version], [upload][upload] |

The following index groups literal replacement keys by producer. Read each as `{KEY}`. A row is the union across a workflow; only the relevant subset is populated on a particular message. For example `OWNER` in invite feedback can mean the acting manager. Verify configured templates against their [command handlers][commands] and [message definitions][message-config]. The [feature sources][features] and [panel screens][panel] also build keys from maps and audit details.

| Producer | Contextual keys |
|---|---|
| Plugin version, reload and save | `VERSION`, `TIME`, `ERROR` |
| Create, name and tag validation | `GUILD`, `TAG`, `PLAYER`, `LENGTH`, `DISTANCE`, `BORDER-MIN-DISTANCE`, `ERROR`, `CURRENT`, `REQUIRED`, `STATUS_COLOR`, `ITEM`, `KEY` |
| Invite, join, kick, leave, disband and diplomacy | `PLAYER`, `OWNER`, `GUILD`, `TAG`, `GUILDS`, `AMOUNT`, `MAX_RANGE`, `RANGE` |
| Territory entry, escape, protection and TNT | `GUILD`, `TAG`, `PLAYER`, `TIME`, `PROTECTION_START`, `PROTECTION_END` |
| Renewal and enlargement | `DATE`, `ITEMS`, `LEVEL`, `MONEY`, `SIZE`, `TIME` |
| Buy life and war | `ATTACKED`, `ATTACKER`, `GUILD`, `HEART-LIVES`, `HEART-LIVES-MAX`, `LIVES`, `LOSER`, `MAX-LIVES`, `MONEY`, `PLAYER`, `STREAK`, `TAG`, `TIME`, `WINNER` |
| Admin guild and region commands | `ADMIN`, `PLAYER`, `GUILD`, `TAG`, `OLD_TAG`, `REGION`, `DISTANCE`, `TIME`, `VALIDITY`, `DATE`, `REASON`, `LIVES`, `ERROR` |
| Admin stat edits and item grants | `PLAYER`, `OPERATION`, `ERROR`, `ASSISTS`, `DEATHS`, `KILLS`, `LOGOUTS`, `POINTS`, `TYPE`, `SET`, `SETS`, `COUNT`, `COUNT_ADDED`, `COUNT_DROPPED` |
| Ban display and security alerts | `PLAYER`, `DATE`, `NEWLINE`, `REASON`; `CHEAT`, `NOTE`, `DISTANCE`, `BLOCKS` |
| Item display and requirement GUI | `ITEM`, `ITEM-NO-AMOUNT`, `ITEMS`, `ITEMS-NO-AMOUNT`; `INV`, `ENDER`, `MISSING`, `REQUIRED`, `TOTAL`, `SET`, `CURRENT`, `STATUS`, `STATUS_COLOR`, `LEVEL_LINE`, `MONEY_LINE`, `RANK_LINE` |
| Panel overview and navigation | `TAG`, `GUILD`, `OWNER`, `DEPUTIES`, `MEMBERS`, `ONLINE`, `ALLIES`, `LIVES`, `POINTS`, `RANK`, `BASE_COST`, `BASE_DELAY`, `EXPIRY`, `REMAINING`, `LEVEL`, `SIZE`, `PAGE`, `PAGES` |
| Panel relations, member and role editing | `ALLY`, `ALLY_TAG`, `PVP`, `ALLY_PVP`, `OUR_PVP`, `THEIR_PVP`, `ACTION`, `RELATION`, `TARGET`, `TARGET_TAG`, `DETAIL`, `EFFECTIVE`, `NAME`, `SETTING`, `SOURCE`, `VIEW` |
| Panel purchase and audit fields | `COST`, `DATE`, `LEVEL`, `MAX_LEVEL`, `MISSING`, `NEW_DATE`, `PERIOD`, `PRODUCT`, `RESULT`, `SIZE`, `STATUS`, `WAIT`, `ACTOR`, `CATEGORY`, `FILTER`, `STATE`, `ORIGIN`, `DESTINATION` and action-specific detail keys |

This covers built-in families. Arbitrary external keys, combinations created by templates and every localization string still require fixture-based validation.

## PH-06 - Documentation mismatches and dormant-looking definitions

- The English placeholder page describes `GUILD-POSITION` as guild top position, but code resolves the user's guild role. Use `G-POSITION` or `G-POSITION-<type>` for guild ranking. [Docs][docs], [user][user].
- Docs say `G-DEPUTY` is randomly picked; code calls `findFirst()` with no random selection. [Docs][docs], [guild][guild].
- Docs say a default guild top displays the guild name; code displays its tag. The tab-variable page calls `G-ALLIES` a count, but it is a list of names; count is `G-ALLIES-ALL`. [Docs][docs], [tab-variable docs][tab-vars], [top][top], [guild][guild].
- PAPI docs say anything in tablist **or chat** works as PAPI. Local guild-chat `{MESSAGE}`, `{POS}` and `{TAG}` are not registered by the tablist services; nor are nametag `{REL_TAG}` or player-info `{RANK}` as general PAPI identifiers. PAPI's relational `tag` is a separate supported path. [PAPI docs][papi-docs], [chat][chat], [tab-service][tab-service], [PAPI][papi].
- `BasicPlaceholdersService.ONLINE` defines `<online>` / `</online>`, but startup registers only `createSimplePlaceholders`, not that constant. Do not list those markers as active general placeholders based on the definition alone. [Basic][basic], [bootstrap][bootstrap].
- No additional unregistered *static names* were found in the pinned English general placeholder page; the concrete discrepancies above are semantic/scope issues. Other locale pages, dynamically constructed templates and third-party registrations were not exhaustively audited.

[bootstrap]: https://github.com/FunnyGuilds/FunnyGuilds/blob/327ed32cd9d09da6bcf20252b78f3a296fdc3009/plugin/src/main/java/net/dzikoysk/funnyguilds/FunnyGuilds.java
[basic]: https://github.com/FunnyGuilds/FunnyGuilds/blob/327ed32cd9d09da6bcf20252b78f3a296fdc3009/plugin/src/main/java/net/dzikoysk/funnyguilds/feature/placeholders/BasicPlaceholdersService.java
[time]: https://github.com/FunnyGuilds/FunnyGuilds/blob/327ed32cd9d09da6bcf20252b78f3a296fdc3009/plugin/src/main/java/net/dzikoysk/funnyguilds/feature/placeholders/TimePlaceholdersService.java
[user]: https://github.com/FunnyGuilds/FunnyGuilds/blob/327ed32cd9d09da6bcf20252b78f3a296fdc3009/plugin/src/main/java/net/dzikoysk/funnyguilds/user/placeholders/UserPlaceholdersService.java
[user-format]: https://github.com/FunnyGuilds/FunnyGuilds/blob/327ed32cd9d09da6bcf20252b78f3a296fdc3009/plugin/src/main/java/net/dzikoysk/funnyguilds/user/placeholders/UserPlaceholders.java
[user-utils]: https://github.com/FunnyGuilds/FunnyGuilds/blob/327ed32cd9d09da6bcf20252b78f3a296fdc3009/plugin/src/main/java/net/dzikoysk/funnyguilds/user/UserUtils.java
[guild]: https://github.com/FunnyGuilds/FunnyGuilds/blob/327ed32cd9d09da6bcf20252b78f3a296fdc3009/plugin/src/main/java/net/dzikoysk/funnyguilds/guild/placeholders/GuildPlaceholdersService.java
[guild-format]: https://github.com/FunnyGuilds/FunnyGuilds/blob/327ed32cd9d09da6bcf20252b78f3a296fdc3009/plugin/src/main/java/net/dzikoysk/funnyguilds/guild/placeholders/GuildPlaceholders.java
[static-service]: https://github.com/FunnyGuilds/FunnyGuilds/blob/327ed32cd9d09da6bcf20252b78f3a296fdc3009/plugin/src/main/java/net/dzikoysk/funnyguilds/feature/placeholders/StaticPlaceholdersService.java
[tab-service]: https://github.com/FunnyGuilds/FunnyGuilds/blob/327ed32cd9d09da6bcf20252b78f3a296fdc3009/plugin/src/main/java/net/dzikoysk/funnyguilds/feature/tablist/TablistPlaceholdersService.java
[tab-renderer]: https://github.com/FunnyGuilds/FunnyGuilds/blob/327ed32cd9d09da6bcf20252b78f3a296fdc3009/plugin/src/main/java/net/dzikoysk/funnyguilds/feature/tablist/TablistRenderer.java
[formatter]: https://github.com/FunnyGuilds/FunnyGuilds/blob/327ed32cd9d09da6bcf20252b78f3a296fdc3009/plugin/src/main/java/net/dzikoysk/funnyguilds/shared/formatter/FunnyFormatter.java
[top]: https://github.com/FunnyGuilds/FunnyGuilds/blob/327ed32cd9d09da6bcf20252b78f3a296fdc3009/plugin/src/main/java/net/dzikoysk/funnyguilds/rank/placeholders/TopPlaceholderReplacement.java
[positions]: https://github.com/FunnyGuilds/FunnyGuilds/blob/327ed32cd9d09da6bcf20252b78f3a296fdc3009/plugin/src/main/java/net/dzikoysk/funnyguilds/rank/placeholders/TopPositionPlaceholderReplacement.java
[rank-service]: https://github.com/FunnyGuilds/FunnyGuilds/blob/327ed32cd9d09da6bcf20252b78f3a296fdc3009/plugin/src/main/java/net/dzikoysk/funnyguilds/rank/placeholders/RankPlaceholdersService.java
[tops]: https://github.com/FunnyGuilds/FunnyGuilds/blob/327ed32cd9d09da6bcf20252b78f3a296fdc3009/plugin/src/main/java/net/dzikoysk/funnyguilds/rank/DefaultTops.java
[top-config]: https://github.com/FunnyGuilds/FunnyGuilds/blob/327ed32cd9d09da6bcf20252b78f3a296fdc3009/plugin/src/main/java/net/dzikoysk/funnyguilds/config/sections/TopConfiguration.java
[value-format]: https://github.com/FunnyGuilds/FunnyGuilds/blob/327ed32cd9d09da6bcf20252b78f3a296fdc3009/plugin/src/main/java/net/dzikoysk/funnyguilds/feature/placeholders/formatting/ValueFormatting.java
[fallback]: https://github.com/FunnyGuilds/FunnyGuilds/blob/327ed32cd9d09da6bcf20252b78f3a296fdc3009/plugin/src/main/java/net/dzikoysk/funnyguilds/feature/placeholders/placeholder/FallbackPlaceholder.java
[papi]: https://github.com/FunnyGuilds/FunnyGuilds/blob/327ed32cd9d09da6bcf20252b78f3a296fdc3009/plugin/src/main/java/net/dzikoysk/funnyguilds/feature/hooks/placeholderapi/PlaceholderAPIHook.java
[docs]: https://github.com/FunnyGuilds/FunnyGuilds/blob/327ed32cd9d09da6bcf20252b78f3a296fdc3009/docs/src/content/docs/en/placeholders.mdx
[tab-vars]: https://github.com/FunnyGuilds/FunnyGuilds/blob/327ed32cd9d09da6bcf20252b78f3a296fdc3009/docs/src/content/docs/en/tablist-variables.mdx
[papi-docs]: https://github.com/FunnyGuilds/FunnyGuilds/blob/327ed32cd9d09da6bcf20252b78f3a296fdc3009/docs/src/content/docs/en/placeholderapi.mdx
[chat]: https://github.com/FunnyGuilds/FunnyGuilds/blob/327ed32cd9d09da6bcf20252b78f3a296fdc3009/plugin/src/main/java/net/dzikoysk/funnyguilds/listener/PlayerChat.java
[death]: https://github.com/FunnyGuilds/FunnyGuilds/blob/327ed32cd9d09da6bcf20252b78f3a296fdc3009/plugin/src/main/java/net/dzikoysk/funnyguilds/listener/PlayerDeath.java
[damage]: https://github.com/FunnyGuilds/FunnyGuilds/blob/327ed32cd9d09da6bcf20252b78f3a296fdc3009/plugin/src/main/java/net/dzikoysk/funnyguilds/listener/EntityDamage.java
[nametag]: https://github.com/FunnyGuilds/FunnyGuilds/blob/327ed32cd9d09da6bcf20252b78f3a296fdc3009/plugin/src/main/java/net/dzikoysk/funnyguilds/feature/scoreboard/nametag/IndividualNameTag.java
[guild-info]: https://github.com/FunnyGuilds/FunnyGuilds/blob/327ed32cd9d09da6bcf20252b78f3a296fdc3009/plugin/src/main/java/net/dzikoysk/funnyguilds/feature/command/user/InfoCommand.java
[player-info]: https://github.com/FunnyGuilds/FunnyGuilds/blob/327ed32cd9d09da6bcf20252b78f3a296fdc3009/plugin/src/main/java/net/dzikoysk/funnyguilds/feature/command/user/PlayerInfoCommand.java
[rank-reset]: https://github.com/FunnyGuilds/FunnyGuilds/blob/327ed32cd9d09da6bcf20252b78f3a296fdc3009/plugin/src/main/java/net/dzikoysk/funnyguilds/feature/command/user/RankResetCommand.java
[stats-reset]: https://github.com/FunnyGuilds/FunnyGuilds/blob/327ed32cd9d09da6bcf20252b78f3a296fdc3009/plugin/src/main/java/net/dzikoysk/funnyguilds/feature/command/user/StatsResetCommand.java
[items]: https://github.com/FunnyGuilds/FunnyGuilds/blob/327ed32cd9d09da6bcf20252b78f3a296fdc3009/plugin/src/main/java/net/dzikoysk/funnyguilds/feature/command/user/ItemsCommand.java
[commands]: https://github.com/FunnyGuilds/FunnyGuilds/tree/327ed32cd9d09da6bcf20252b78f3a296fdc3009/plugin/src/main/java/net/dzikoysk/funnyguilds/feature/command
[features]: https://github.com/FunnyGuilds/FunnyGuilds/tree/327ed32cd9d09da6bcf20252b78f3a296fdc3009/plugin/src/main/java/net/dzikoysk/funnyguilds/feature
[panel]: https://github.com/FunnyGuilds/FunnyGuilds/tree/327ed32cd9d09da6bcf20252b78f3a296fdc3009/extensions/guild-panel/src/main/java/net/dzikoysk/funnyguilds/feature/panel
[message-config]: https://github.com/FunnyGuilds/FunnyGuilds/blob/327ed32cd9d09da6bcf20252b78f3a296fdc3009/plugin/src/main/java/net/dzikoysk/funnyguilds/config/message/MessageConfiguration.java
[hologram]: https://github.com/FunnyGuilds/FunnyGuilds/blob/327ed32cd9d09da6bcf20252b78f3a296fdc3009/plugin/src/main/java/net/dzikoysk/funnyguilds/feature/hooks/decentholograms/DecentHologramsHook.java
[dynmap]: https://github.com/FunnyGuilds/FunnyGuilds/blob/327ed32cd9d09da6bcf20252b78f3a296fdc3009/plugin/src/main/java/net/dzikoysk/funnyguilds/feature/hooks/dynmap/DynmapHook.java
[version]: https://github.com/FunnyGuilds/FunnyGuilds/blob/327ed32cd9d09da6bcf20252b78f3a296fdc3009/plugin/src/main/java/net/dzikoysk/funnyguilds/FunnyGuildsVersion.java
[upload]: https://github.com/FunnyGuilds/FunnyGuilds/blob/327ed32cd9d09da6bcf20252b78f3a296fdc3009/plugin/src/main/java/net/dzikoysk/funnyguilds/telemetry/FunnybinAsyncTask.java
