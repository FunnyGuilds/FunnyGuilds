# Build FunnyGuilds 6.x around portable rules and explicit ownership

**Recommendation:** run one modular Kotlin/JVM application inside each server. Let several instances share a transactional database. Keep game objects and their scheduling in the host adapter. A player command, an admin action, an addon and a panel click all submit the same typed operation. A block event asks a local, immutable policy view for an immediate decision.

This is a proposal for the [existing 6.x branch][six]. It assumes the team wants 5.x gameplay compatibility, optional features, third-party Kotlin and Java addons, and one guild network spanning different hosts. It does not assume that servers share a writable Minecraft world, that every host offers the same hooks, or that a network backend has already been selected.

## What exists today and what to change first

| At `7e951895` | Keep | Change before expanding |
|---|---|---|
| [Kotlin build][build] and [module graph][settings] | Kotlin/JVM, Java 25 baseline for the prototype, fake server, real migrations and integration tests | The `spigot-server` target [compiles against Paper 26.3][paperbuild]. Name and qualify artifacts by what actually runs. Rank and PlaceholderAPI are build scaffolding. |
| [Module lifecycle][host] and [module interface][module] | Composition at startup and module-owned migrations | The mutable concrete-class registry, exposed database and list order couple modules. Resolve declared dependencies once, inject contracts, freeze registrations, track started resources and close in reverse order on partial failure. |
| [ServerContext][context], [player API][player], [Spigot wrapper][wrapper] | A separate host boundary, typed positions and fake commands | A portable-looking player still reads live location, checks permissions and sends directly. Replace it with immutable observations plus opaque, expiring routes for effects. No generic `runSync` contract. |
| [Profiles][profile] and [nine guild commands][guildmodule] | UUIDs, distinct offline-name ambiguity handling, typed errors, explicit user and membership services | Profile lookup and commands call SQL inline. Introduce async admission, a pending login state and an owner-routed responder. Do not retain the command context while work is pending. |
| [Guild transactions][tx], [guild operations][guild] and [events][events] | Name/membership constraints, rollback on rejected claim, callbacks after commit, nested-write tests | A shared `writing` Boolean cannot distinguish concurrent unrelated requests from recursive writes. Use scoped command context, explicit transaction participants and SQL concurrency control. Separate internal atomic work from external observers. |
| [Members][members] and [regions][region] | Registration of optional claims and immediate protection without SQL | Mutable maps publish separately; lookup scans all regions. Build a single versioned policy view, indexed by realm, world and spatial cell. Make unavailable distinct from unclaimed. |
| [Tests][tests] | 29 tests passed in six suites using `./gradlew test` on the reviewed prototype, including rollback, restart, guild name and membership constraints, ambiguous offline names, permissions and SQL-free protection | Extend the fake host to simulate different owners, refusal, retirement, reordering and tick budgets. Add real two-process, driver and dedicated-server tests. The 29 tests do not exercise live Folia or the proposed network. |

Two particularly useful regression constraints are [rollback after later listener cancellation][regiontests] and [no reentrant guild writes][eventtests]. Preserve the outcomes while changing the mechanism. Today [region creation][region] relies on joining a database transaction on the same thread during event dispatch. Introducing a suspension or scheduling that listener elsewhere can separate the claim from its guild. Make the unit of work an explicit private dependency before adding concurrency.

## Dependency direction

```text
Paper/Folia plugin       Fabric mod       NeoForge mod       deterministic fake
       |                     |                  |                   |
       +----------- target bootstraps and native adapters -----------+
                                  |
                      runtime and feature assembly
                       /             |             \
         public addon contracts   use cases    private service ports
                                   |               |
                          domain rules/values   SQL, delivery, effects
```

Dependencies in source point inward: rules use values only, use cases depend on rules and interfaces, adapters implement interfaces, and bootstraps select implementations. No domain module imports a game API, SQL framework, command library, scheduler or concrete hook. No addon needs the runtime jar to compile. Enforce these edges with build dependency checks and a test that loads portable code without any server classes.

**Why one application per server?** Guild membership, policy, claim reservation and payment often change together. One transaction can enforce those invariants. Separating them into services would require distributed coordination on the most sensitive paths. A dedicated command service remains a later option if external writers, untrusted hosts or saturation justify it. Preserve the command boundary so that decision can change. Avoid full event sourcing initially: the database stores current state, the change log supports delivery, and the audit log serves human history with its own retention.

### Suggested modules and data ownership

These are source and dependency boundaries. Start with packages inside a few projects, extracting separate artifacts for public APIs, adapters and independently installable features. Do not require a separate jar or process for each row.

| Boundary | Owns | Imports and extension points |
|---|---|---|
| `api` and optional feature APIs | IDs, immutable records, operation receipts, errors, service versions and capabilities | JVM types only. Provide a Kotlin convenience layer over the same contracts. |
| `runtime` | Dependency resolution, settings generations, clocks, readiness, admission limits, worker lifetimes, diagnostics, subscription cleanup | API and internal ports. Imports no specific target. |
| `identity` | Player identity, name resolution, session epoch and presence routes | Identity store and session signals. Keep viewer visibility separate from network presence. |
| `guilds` | Lifecycle, identity, invitations, membership, owner transfer, validity, moderation and invariants | Identity IDs and transaction ports. Membership is part of the guild consistency boundary. |
| `policy` | Built-in and custom roles, overrides, delegation, permission registry and explanation | Membership facts, typed grant providers, host permission evidence. Required for protected play. |
| `territories` | Claim geometry, reservations, spatial index, spacing, home and world routes | Guild IDs, spatial store and placement policy. Distinguish an FG claim from a host's scheduling region. |
| `protection` | Instant decisions for interaction, movement, PvP, TNT and multi-block changes | Published territory, membership, relation and policy facts. No repository handle. |
| `travel` and `hearts` | Base, escape, respawn, countdown, heart visuals/interactions, placement and cleanup intents | Entity, world and optional transfer/effect ports. Heart logic consumes IDs, separate from rendering. |
| `diplomacy` and `conquest` | Alliance invitations, directional declarations and PvP; war state, protection, lives, victories and rewards | Guild facts, optional territory/heart requirement, replaceable conquest rule. Keep diplomacy usable without conquest. |
| `requirements` and `purchases` | Eligibility, quotes, reservations, renewal/enlargement, charge/compensation and reward receipts | Optional score, economy, item and level providers. A configured requirement missing its provider blocks purchase. |
| `combat` and `ranking` | Damage history and accepted combat facts; scoring strategies, statistics, leaderboards and exports | Optional guild/relation facts. Pure scoring rules, durable score store, disposable top indexes. Allow standalone rankings. |
| `chat`, `messages`, `placeholders` | Audience routing, template keys, localized structured text, typed variables and aliases | Permission/visibility facts and read-only views. Keep chat delivery independent of tab refresh. |
| `commands`, `panel`, `audit` | Input grammars and completion, session-bound views, action history and admin tools | Same use cases for every entry. Durable audit rows accompany relevant commits; optional UI reads them. |
| `display` and `hooks:*` | Tablist, dummy, nametags, holograms, map overlays, external placeholders, economy, editing and regional bridges | Small capability-specific providers. Version-dependent packets stay in the target. |
| `storage:*`, `delivery`, `importer` | SQL adapters, shared unit of work, migrations, outbox, projection publication, retry and offline conversion | Implement private interfaces. Domain modules own the meaning of records; adapter code owns SQL mapping. |
| `targets:*` and `testkit` | Lifecycle, native registration, event translation, scheduler ownership, item codecs, inventory, world and messaging effects | Assemble requested profile. The fake target must sometimes reject a request or retire a player. |

**Profiles to prove modularity:** start a guild-only server without claims, pricing, rankings, GUI or packet hooks; start standalone rankings without guild tables; start a classic 5.x profile with territories, PvP, panel, hearts and presentation; start a network member with only supported display features. A host serving managed worlds must load every safety-critical policy needed by that realm. A lobby may be read-only. Missing critical protection is a startup/readiness failure, never an implicit switch to unprotected mode.

### Atomic composition without a circular dependency

For `CreateGuild`, the assembly selects a creation workflow. It accepts pure eligibility rules and optional built-in transaction participants for owner membership, claim, audit and handoff to payments. Each participant declares the keys it may change before locks are taken. The coordinator computes one lock set and supplies one restricted unit of work. A late rejection aborts all writes. An optional claim module can therefore contribute to creation without guild rules importing its SQL or asking an unknown listener to join a transaction.

The same pattern covers deletion with relations, expiry, cooldowns and world cleanup. Keep module-owned schema constraints active when a UI is disabled. Refuse to disable a required participant while dependent claims, pending payments or unresolved effects exist. Provide an explicit drain/archive migration when retiring persisted features.

## Redesign the public API around timing guarantees

The [5.x surface](interfaces.md) combines mutable managers, cancellable events, plugin internals and player objects. Split those responsibilities. The following signatures are illustrative contracts, not released classes:

```text
GuildViews.local(ref)                           -> Known(snapshot, revision, age) | Absent(revision) | Unavailable(reason)
GuildQueries.find(ref, minimumRevision)          -> CompletionStage<Lookup<GuildSnapshot>>
GuildActions.submit(actor, requestId, command)   -> CompletionStage<Outcome>
Operations.status(actor, requestId)              -> CompletionStage<Receipt>
Protection.decide(observation, view)             -> Pass | Deny(reason)
Changes.subscribe(filter, delivery, consumer)    -> Subscription
```

- **Stable public types:** explicit realm, guild, player, session, world and request IDs. Return immutable copied collections, timestamps, version and reason codes with structured localization arguments. No Bukkit or mod types, mutable entity, generated SQL row, transaction, Kotlin continuation or implementation exception crosses this interface. Expose JVM-friendly constructors/builders and Java collections. Publish a small versioned API separately; add optional Kotlin suspending adapters.
- **Queries:** a known negative requires coverage. Specify viewer access, freshness, page limits and order. A query with a minimum revision can wait on a worker, use the primary or return unavailable. Prevent information leaks through search, tab completion, ranking, vanished players and audit exports.
- **Commands:** give each intent a stable ID. A repeat of the same transport request is idempotent. Convert a toggle to `SetDeputy(true, expectedVersion)` or `RevokeInvite(invitationId)` before retrying. Outcomes include committed revision, rejected reason, conflict with current version, busy/retry hint, unavailable capability and pending/uncertain receipt. Completion of a submission can mean pending. Only the terminal receipt proves success. Cancelling a UI waiter does not undo a commit.
- **Execution:** dispatch completion away from the tick and database connection, on a bounded notification executor. Document that a completion has **no game ownership**. [Java's completion semantics][future] allow dependent actions on the completing thread. Addons request effects through routes. A universal worker dispatcher is unsafe for host access. For Kotlin internals use lifecycle-owned scopes and explicit admission; [limited parallelism][coroutines] does not serialize a logical operation across suspension points.
- **Compatibility:** align Java and Kotlin examples and compile a small independent addon in both languages in CI. Check binary compatibility on minor releases, keep new methods additive through versioned subinterfaces, document deprecation windows and test against the previous client jar. Offer a limited 5.x bridge for lookup snapshots, aliases and notifications only where timing matches. A legacy synchronous setter or post-event veto needs an explicit migration path.

| Hook phase | When and where | What can an addon do? | Failure rule |
|---|---|---|---|
| Native event decision | Inline on callback owner before return | Inspect immutable facts; apply previously validated, bounded policy. A pass never overrides another plugin's cancellation. | Missing safety facts deny. Never wait for an addon, SQL or a different owner. |
| Command preparation | Before committing, outside locks | Validate a proposal or return a typed adjustment, quote or refusal under a deadline. Host evidences actor, owner and current versions. | Veto, timeout or unknown required provider aborts before charge. Revalidate gathered facts. |
| Transaction | Inside a short SQL unit | Only host-controlled deterministic participants, no public listeners. Recheck all invariants, write effects and audit atomically. | Roll back on failure, retry only safe transactions. |
| Committed notification | After commit, delivered from ordered changes | Observe immutable `GuildCreated`, `MemberRemoved`, `ClaimChanged`, `ScoreChanged`, etc. Request new commands with causation ID and loop limit. | A listener cannot veto history. Local best-effort subscriptions differ from durable, at-least-once deliveries needing deduplication. |
| Owner effect | When entity/location owner is available | Target adapter applies a typed request after validating generation, session, expected state and deadline. | Report applied, superseded, retired, rejected, failed or uncertain. Reconcile valuable effects. |

For example, the old `GuildPreCreateEvent` becomes a preparation hook, protected creation participates in the internal workflow, and the external `GuildCreated` is an immutable committed fact. Rank delta overrides must resolve **before** the score transaction with validated ranges and a pinned policy revision. Region entry vetoes must return before movement completes. A later notification can only describe the final outcome.

## Addons should be replaceable without sharing internals

1. A descriptor declares an ID, version, supported API range, required and optional feature APIs, provided capabilities, conflict keys, settings schema, delivery needs and relevant platform versions. Load built-ins through a fixed assembly; let external plugins/mods register through a small host entry point during a defined startup phase. Share one host API identity. Do not load arbitrary code from configuration.
2. Resolve a directed dependency graph before opening gameplay. Reject cycles, duplicate IDs, missing required capabilities and ambiguous exclusive providers. Show the exact dependency path. Make optional UI providers independently skippable. Classify dependencies as local cosmetic, realm policy or data owner; realm policy providers require matching versions/settings on all writers.
3. Use constructor injection and scoped registration. A module gets only the authorized contracts, its own validated settings, namespaced data and subscriptions. Reserve namespaces for commands, permissions, placeholders, metrics, tables and messages. Give addons a scoped store or their own database without access to the core transaction. In-process addons are trusted code; class isolation and timeouts cannot stop a blocking callback or sandbox malicious code.
4. On startup provision schemas, restore projections, attach listeners under a closed readiness gate, then admit traffic. Publish a validated settings generation atomically. Stage network rule changes and require compatible readers before activation. Keep the prior valid generation on error. Use restarts for structural changes. Shutdown closes admission, invalidates the epoch, cancels replaceable work, releases subscriptions and lets durable work resume from receipts.
5. Budget and measure each provider. For hot events prefer compiled policy data to arbitrary code. Never rely on interrupting a slow listener once it is executing on a tick. Quarantine faulty cosmetics with diagnostics. A required policy/provider failure denies the dependent action. Circuit breaking cannot create free purchases.

| Addon example | Contract and dependency | Proof of separation |
|---|---|---|
| Custom admission fee or minimum score | `EligibilityRule`, `QuoteProvider`, `PaymentProvider` with stated recovery guarantees | Remove the economy provider: free guild profile starts; a paid profile refuses unsafe requests. |
| Custom roles and delegated grants | Namespaced typed permission keys, defaults, explanation and policy compiler | Unknown keys survive import and grant nothing. A deputy cannot grant powers they do not have. |
| Alternate conquest or heart | `ConquestRule`, `HeartInteraction`, `HeartRenderer` | Change presentation without changing life accounting. Disable conquest while retaining ordinary guilds. |
| Leaderboard, season, or territory-free combat | `CombatFact`, `ScoringRule`, `LeaderboardDefinition` and stable ties | Replay scored fixtures on fake and real targets; optional guild aggregation can be absent. |
| Placeholder, map or external bot | Scoped read models, localized resolver, authorized asynchronous commands and durable subscription | No game API on a remote reader. Duplicate notifications cannot issue duplicate rewards. |
| Inventory panel, tablist or hologram | View models, session tokens, renderer capabilities and display ownership | A stale click is rejected after role loss. Missing display support leaves chat commands available. |
| Server-specific integration | Provider for external regions, economy, transfer, permissions or item conversion | Native dependencies live only in the matching target addon. Server startup reports unsupported combinations. |

## One decision, four server environments

For [#2671][folia], implement the owner model from the first vertical slice. Qualify Paper first, then Folia independently. Keep **gameplay claim**, **scheduling region** and **network world owner** separate. A guild can span many scheduling regions. The scheduler cannot coordinate two JVMs; SQL cannot tell the plugin which thread owns a live entity.

| Target | Immediate block-break bridge | Deferred effects and qualification |
|---|---|---|
| Paper | The [current bridge][bridge] pre-cancels protected checks and considers all replaced blocks on multi-place. Feed one immutable observation into the policy. | Owner routes execute on the normal server tick for game state. Test tick cost, busy rejection and burst recovery. |
| Folia | Same policy, simultaneous owner callbacks, no assumption of main-thread exclusivity. Preserve prior denial. | Use [entity, location, global and async schedulers][schedulers] by ownership. Test retirement, movement, split/merge and hot battles. Unsupported display/packet hooks stay disabled. Enable the manifest flag only after qualification. |
| Fabric candidate | On [Fabric API 26.3][fabricbreak], `PlayerBlockBreakEvents.BEFORE` is server-side; return false to deny. `AFTER` observes success. | Route effects on the verified logical server context. [UseBlockCallback][fabricuse] observes interaction before the spectator check; it alone cannot establish the complete placement footprint. Demonstrate multi-place, modded blocks and client correction separately. |
| NeoForge candidate | [26.3.x `BreakBlockEvent`][neobreak] can fire on both sides and arrive cancelled. Make the logical server authoritative, preserve earlier cancellation and test client notification. | Translate [single and multi-place snapshots][neoplace] into the same footprint contract. Separate [parallel mod lifecycle][neoevents] from gameplay. Verify server-only deployment and mod compatibility. |

Use the fake host to run each scenario twice: one serialized tick owner and many independently stepped owners. In real adapters validate native ordering, cancellation and **actual world outcome**. A successful break test does not qualify buckets, hoppers, pistons, TNT, machines, modded inventory transfers or fake players. Where a host lacks complete protection hooks, refuse that protected profile and expose a narrower supported feature set.

**Capability contract:** declare support for observation, immediate veto, final outcome, complete footprint, inventory mutation, safe teleport, terrain edit, visibility, chat, UI, packet visuals and economy separately. Represent items by namespaced IDs plus explicitly supported metadata/components. Preserve unknown data for migration and reject unsafe conversions. Distinguish text from click/hover actions; render a plain fallback where needed. A server-only profile must be tested with an unmodified client before making a compatibility claim. No Fabric or NeoForge build was run here.

## Implementation sequence and exits

The [source inventories](funnyguilds-6x-architecture.md) are the migration backlog. This crosswalk distinguishes prototype coverage from planned work. "Absent" means the reviewed 6.x tree has no corresponding feature implementation. A scaffold or dependency entry does not count.

| 5.x requirement groups | 6.x starting point | First acceptance case for the responsible module |
|---|---|---|
| GP-01, GP-03, GP-11, GP-13; U03-U11, U14 | Partial profiles, name-only guild identity, invites, membership, three roles and deletion. No pending-confirmation requirement, automatic expiry or ban workflow. | `guilds`: import a tagged guild, transfer ownership, deny stale confirmation, verify kick on both servers after reconnect. |
| GP-02, GP-05; U12-U13, U18, U24 | Item sets, requirements, charges and renewals absent | `purchases`: change a slot or the quote mid-purchase. Recover a crash after a debit without charging again. |
| GP-04, GP-14; X01 | Role checks are hardcoded. Delegation, panel and audit absent. | `policy` and `panel`: verify the same denied action through GUI, command and API; revoke a grant while the menu remains open. |
| GP-06, GP-09, GP-10, GP-12, GP-15; U16-U20 | Optional square, membership-based break and place only. No home travel, hearts or full environmental matrix. | `territories`, `protection`, `travel`: test each GP-12 row, border behavior, world changes, disabled regions, delayed refund and invasions during lag. |
| GP-07, GP-08; U21-U25 | Diplomacy, PvP consent and conquest absent | `diplomacy`, `conquest`: withdraw one of two declarations, then race two final heart hits and prove one result. |
| SYS-RANK, SYS-COMBAT; U15, U26-U27, A21-A25 | Rank project has no implementation | `combat` and `ranking`: replay a death/assist fixture with relationship and cooldown changes, verify reset boundaries, tie order, totals and localization. |
| SYS-COMM, SYS-PRESENT, SYS-PLACE; PH-01-PH-06 | Simple string responses only. Channels, language system, shared placeholder services and displays absent. | `chat`, `messages`, `display`: two viewers with different visibility and language settings see the correct data; no stale ally receives private messages. |
| SYS-PACKET, SYS-HOOK | PlaceholderAPI project and target metadata only | `targets` and `hooks`: start with each dependency absent, then validate real provider behavior, cleanup and supported capability matrix on each build. |
| SYS-OPS; U01-U02 and A01-A20 | Basic module startup, SQLite, regions configuration and profile synchronization. Classic administration, import and maintenance commands absent. | `runtime` and `importer`: dry-run both source formats plus invitations, test partial configuration failure, restore and readiness on migration failure. |

| Stage | Deliverable | Required exit evidence |
|---|---|---|
| 0. Freeze contracts | Record 5.x workflows, fixtures and compatibility choices. Map [gameplay](gameplay.md), [systems](systems.md), [interfaces](interfaces.md) and [placeholders](placeholders.md) to feature owners. | Golden command, permission, boundary and localization examples. Identify deliberate fixes and every unsupported feature. Keep the 29 existing tests passing. |
| 1. Local slice | Refactor 6.x create, invite, join, protect, kick and delete. Split owner capture, typed commands, explicit write unit, coherent view and effects. Start with no payment. | SQL-free immediate checks; no command or join I/O on tick owners; rollback and stale-session tests. A small Java addon reads a guild and observes the committed join. |
| 2. Shared slice | Shared backend, two real processes, receipts, versioned delivery, admission barrier, migration rehearsal | Reproduce and solve #809; simultaneous duplicate claims, last slot and revocation tests; disconnect/replay, old boot and crash recovery. See [storage](storage.md). |
| 3. Host proof | Paper and Folia canaries for the same slice. In parallel spike Fabric and NeoForge break/placement and player routing before freezing the port API. | [Concurrency gates](concurrency.md) and target capability results with exact builds. No owner violation or unsafe allow. Publish a tested subset, explicitly flag gaps. |
| 4. Classic gameplay | Policies and moderation, territory matrix, reservations, prices, effects, homes, diplomacy and wars. Build the offline importer alongside each feature. | Payment fault injection, safe disconnect handling, spatial and conquest races, restart, backup and restore, and denied panel paths. |
| 5. Remaining systems and ecosystem | Scoring, chat, displays, translations, hooks and panel, addon examples and stable API | Differential tests against 5.x for every intended behavior. Server-specific support matrix, addon compatibility checks, operator migration notes and load results. |

**Decisions to ratify before a public release:** preserve a classic profile with tags and deputies; model deputy as a built-in role and ownership as an invariant. Allow tagless mode only with unambiguous ID/name resolution and fallback templates. Preserve established gameplay where safe, fix item loss, unsafe cancellation and silent permission widening explicitly. Prove a single shared backend first. Treat unavailable protection as a reason to block affected actions, even when that delays an administrative change. Put exact supported versions, economy guarantees, maximum data size and measured load in release criteria.

[six]: https://github.com/FunnyGuilds/FunnyGuilds/tree/7e9518953cd6ce74508a23b2a626988084d4eb21
[build]: https://github.com/FunnyGuilds/FunnyGuilds/blob/7e9518953cd6ce74508a23b2a626988084d4eb21/build.gradle.kts
[settings]: https://github.com/FunnyGuilds/FunnyGuilds/blob/7e9518953cd6ce74508a23b2a626988084d4eb21/settings.gradle.kts
[paperbuild]: https://github.com/FunnyGuilds/FunnyGuilds/blob/7e9518953cd6ce74508a23b2a626988084d4eb21/funnyguilds-targets/spigot-server/core/build.gradle.kts
[host]: https://github.com/FunnyGuilds/FunnyGuilds/blob/7e9518953cd6ce74508a23b2a626988084d4eb21/funnyguilds-core/src/main/kotlin/net/dzikoysk/funnyguilds/FunnyGuilds.kt
[module]: https://github.com/FunnyGuilds/FunnyGuilds/blob/7e9518953cd6ce74508a23b2a626988084d4eb21/funnyguilds-core/src/main/kotlin/net/dzikoysk/funnyguilds/FunnyModule.kt
[context]: https://github.com/FunnyGuilds/FunnyGuilds/blob/7e9518953cd6ce74508a23b2a626988084d4eb21/funnyguilds-server-api/src/main/kotlin/net/dzikoysk/funnyguilds/server/ServerContext.kt
[player]: https://github.com/FunnyGuilds/FunnyGuilds/blob/7e9518953cd6ce74508a23b2a626988084d4eb21/funnyguilds-server-api/src/main/kotlin/net/dzikoysk/funnyguilds/server/entity/PlayerApi.kt
[wrapper]: https://github.com/FunnyGuilds/FunnyGuilds/blob/7e9518953cd6ce74508a23b2a626988084d4eb21/funnyguilds-targets/spigot-server/core/src/main/kotlin/net/dzikoysk/funnyguilds/server/spigot/entity/SpigotPlayer.kt
[profile]: https://github.com/FunnyGuilds/FunnyGuilds/blob/7e9518953cd6ce74508a23b2a626988084d4eb21/funnyguilds-core/src/main/kotlin/net/dzikoysk/funnyguilds/user/UserModule.kt
[guildmodule]: https://github.com/FunnyGuilds/FunnyGuilds/blob/7e9518953cd6ce74508a23b2a626988084d4eb21/funnyguilds-core/src/main/kotlin/net/dzikoysk/funnyguilds/guild/GuildModule.kt
[tx]: https://github.com/FunnyGuilds/FunnyGuilds/blob/7e9518953cd6ce74508a23b2a626988084d4eb21/funnyguilds-core/src/main/kotlin/net/dzikoysk/funnyguilds/guild/GuildTransactions.kt
[guild]: https://github.com/FunnyGuilds/FunnyGuilds/blob/7e9518953cd6ce74508a23b2a626988084d4eb21/funnyguilds-core/src/main/kotlin/net/dzikoysk/funnyguilds/guild/GuildService.kt
[events]: https://github.com/FunnyGuilds/FunnyGuilds/tree/7e9518953cd6ce74508a23b2a626988084d4eb21/funnyguilds-core/src/main/kotlin/net/dzikoysk/funnyguilds/guild/event
[members]: https://github.com/FunnyGuilds/FunnyGuilds/blob/7e9518953cd6ce74508a23b2a626988084d4eb21/funnyguilds-core/src/main/kotlin/net/dzikoysk/funnyguilds/guild/MembersService.kt
[region]: https://github.com/FunnyGuilds/FunnyGuilds/blob/7e9518953cd6ce74508a23b2a626988084d4eb21/funnyguilds-regions/src/main/kotlin/net/dzikoysk/funnyguilds/region/RegionService.kt
[tests]: https://github.com/FunnyGuilds/FunnyGuilds/tree/7e9518953cd6ce74508a23b2a626988084d4eb21/funnyguilds-tests/src/test/kotlin/net/dzikoysk/funnyguilds
[regiontests]: https://github.com/FunnyGuilds/FunnyGuilds/blob/7e9518953cd6ce74508a23b2a626988084d4eb21/funnyguilds-tests/src/test/kotlin/net/dzikoysk/funnyguilds/region/RegionIntegrationTest.kt
[eventtests]: https://github.com/FunnyGuilds/FunnyGuilds/blob/7e9518953cd6ce74508a23b2a626988084d4eb21/funnyguilds-tests/src/test/kotlin/net/dzikoysk/funnyguilds/guild/GuildEventIntegrationTest.kt
[future]: https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/concurrent/CompletableFuture.html
[coroutines]: https://github.com/Kotlin/kotlinx.coroutines/blob/master/kotlinx-coroutines-core/common/src/CoroutineDispatcher.kt
[folia]: https://github.com/FunnyGuilds/FunnyGuilds/issues/2671
[bridge]: https://github.com/FunnyGuilds/FunnyGuilds/blob/7e9518953cd6ce74508a23b2a626988084d4eb21/funnyguilds-targets/spigot-server/core/src/main/kotlin/net/dzikoysk/funnyguilds/server/spigot/SpigotServerContext.kt
[schedulers]: https://docs.papermc.io/paper/dev/folia-support/
[fabricbreak]: https://github.com/FabricMC/fabric-api/blob/d70742fc2078992e3848a3a4263267896c09a4a0/fabric-events-interaction-v0/src/main/java/net/fabricmc/fabric/api/event/player/PlayerBlockBreakEvents.java
[fabricuse]: https://github.com/FabricMC/fabric-api/blob/d70742fc2078992e3848a3a4263267896c09a4a0/fabric-events-interaction-v0/src/main/java/net/fabricmc/fabric/api/event/player/UseBlockCallback.java
[neobreak]: https://github.com/neoforged/NeoForge/blob/4dfee609dfebecf1200c29d5ef34674714955fb4/src/main/java/net/neoforged/neoforge/event/level/block/BreakBlockEvent.java
[neoplace]: https://github.com/neoforged/NeoForge/blob/4dfee609dfebecf1200c29d5ef34674714955fb4/src/main/java/net/neoforged/neoforge/event/level/BlockEvent.java
[neoevents]: https://github.com/neoforged/documentation/blob/main/docs/concepts/events.md
