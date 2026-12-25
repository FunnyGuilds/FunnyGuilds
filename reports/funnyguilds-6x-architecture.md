# Build 6.x around recoverable guild state

Build on the **Kotlin 6.x prototype**, using the pinned **5.x implementation as the behavioral and migration baseline**. I recommend a modular host on each server, a Java-friendly addon API, platform adapters that route work to the correct thread, and SQL as the source of truth. First prove that two servers can agree on who may edit a guild's land, even during disconnects and restarts.

## Preserve the shipped behavior deliberately

The [5.x baseline](https://github.com/FunnyGuilds/FunnyGuilds/tree/327ed32cd9d09da6bcf20252b78f3a296fdc3009) has **53 command registrations and 45 concrete event classes**, alongside guild creation, territory, roles, the panel, diplomacy, war, rankings and integrations ([interface inventory](interfaces.md)). The [6.x prototype](https://github.com/FunnyGuilds/FunnyGuilds/tree/7e9518953cd6ce74508a23b2a626988084d4eb21) registers nine commands and has a fake server, SQLite schema and optional regions.

Running `./gradlew test` at the pinned commits produced **228 passes on 5.x** and **29 passes on 6.x**, with no failures. The 5.x suite skipped eight disabled MySQL and MariaDB migration tests. Live-server behavior, performance, cross-server recovery and migration to 6.x remain unverified.

Keep deputy roles, custom roles, overrides, delegation and panel workflows in the migration plan. Explicitly classify each command, permission, event and placeholder as ported, replaced, target-unavailable or retired. Preserve explicit permission denies during import. Some 5.x behavior is unsafe or conflicts with its documentation, so each discrepancy needs an intentional compatibility or correction decision ([gameplay](gameplay.md), [placeholders](placeholders.md)).

The [historical review](history.md) identified **20 distinct closed issues**: ten in the 6.x milestone and twelve that referenced the [architecture RFC](https://github.com/FunnyGuilds/FunnyGuilds/issues/2226), with two overlaps. Treat the RFC as a proposal and check decisions against the code. For example, an earlier maintainer comment ruled out a built-in permissions system, yet the pinned 5.x code includes custom roles and individual overrides.

## Make decisions local and durable changes recoverable

Use one authoritative database per realm. The proposed backends are **SQLite for one process** and **PostgreSQL for a shared deployment**, subject to driver, migration and operational validation. In [#809](https://github.com/FunnyGuilds/FunnyGuilds/issues/809), servers sharing MySQL missed membership changes and guild deletions. To prevent that failure, commit each change, its receipt and an ordered delivery record in one transaction. Each server independently replays those records into an immutable local view of permissions and claims ([storage design](storage.md)).

If a server cannot verify access in a managed world, deny sensitive actions. For example, before confirming a kick, require every server responsible for that guild's land to block new edits under the old membership. If one server is unreachable, the kick may have to wait. The game tick must remain free to continue.

Run immediate event decisions inline from that view. Put SQL and expensive pure work on bounded workers; apply world and player effects on their owning schedulers with session, revision and lifecycle checks. External payments and inventory effects require receipts, compensation and reconciliation for uncertain outcomes. Qualify Paper first and Folia separately; [#2671](https://github.com/FunnyGuilds/FunnyGuilds/issues/2671) remains an open support request ([concurrency design](concurrency.md)).

For example, the prototype already checks block protection without a query. Its region scan and separate mutable membership map still need a coherent spatial index. Commands and profile creation still call SQL on their caller's thread. Fix these paths before multiplying the number of modules. Use the same break decision in Fabric and NeoForge experiments, with a separate native adapter for each. A host should only advertise a protected world once it covers all required vetoes and has an independent maintenance guard ([architecture](architecture.md)).

## Prove the first milestone across two processes

Deliver **create, invite, join, protect, revoke and delete** on two independent servers. Test competing admissions and claims, dropped notifications, replay after disconnect, revocation barriers, crashes around commit and restart from empty caches. Add real Paper event and ownership tests, bounded-queue fault tests, and an offline 5.x import rehearsal with backups and conflict reports. Existing fake-server tests do not establish these guarantees.

## Reading map

- [Gameplay](gameplay.md) - guild, territory, panel and payment parity.
- [Systems](systems.md) - combat, ranking, presentation, hooks and operations.
- [Interfaces](interfaces.md) - commands, permissions, events and addon migration.
- [Placeholders](placeholders.md) - registered symbols, scopes and discrepancies.
- [History](history.md) - issue decisions and evidence boundaries.
- [Concurrency](concurrency.md) - ownership, hot paths and runtime gates.
- [Storage](storage.md) - consistency, recovery, migration and network tests.
- [Architecture](architecture.md) - Kotlin modules, addon API, platform contracts and rollout.
