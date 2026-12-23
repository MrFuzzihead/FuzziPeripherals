# Roadmap

Phased plan from the boilerplate to a first playable release. Each phase has a **definition of
done** and a **vertical slice** so progress is testable, not just a pile of classes.

**Current status:** Phases 0–4 are complete; Phase 5 is partially complete; Phase 6 is active
(W4b world-space validated); Phase 7 release
hardening has not started. Full five-mod replacement is not yet release-ready.

Effort: **S** < 1 day · **M** 1–3 days · **L** 1–2 weeks · **XL** > 2 weeks.

---

## Phase 0 — Planning and repo hygiene (current)

| # | Task | Effort | Status |
|---|---|---|---|
| 0.1 | Write the planning docs (this directory) | M | ✅ |
| 0.2 | Lock license posture (MIT + clean-room PPP) | S | ✅ |
| 0.3 | Lock target audience (standalone ComputerCraft add-on) | S | ✅ |
| 0.4 | Lock engine independence (no OP/OPA/OPI/P++/CCT dependency) | S | ✅ |
| 0.5 | Decide generic peripheral split (CC vs addon) | S | ✅ ([GENERIC-PERIPHERALS.md](GENERIC-PERIPHERALS.md)) |
| 0.6 | Decide world migration (Postea) | S | ✅ ([MIGRATION.md](MIGRATION.md)) |
| 0.7 | Update `README.md` and `mcmod.info` description | S | ✅ |
| 0.8 | Add `docs/` links to the repo README | S | ✅ |
| 0.9 | Create a GitHub milestone/project with these phases | S | ⏳ |
| 0.10 | Write the CC upstream API proposals (module publication, decorator, energy API, parity items) | S | ✅ ([CC-UPSTREAM.md](CC-UPSTREAM.md)) |
| 0.11 | Verify the CC provider-order and merge assumptions against the CC-Legacy source | S | ✅ ([CC-UPSTREAM.md §2, §8](CC-UPSTREAM.md)) |

**Done when:** the docs are merged, the license/scope/engine/migration decisions are recorded, and
the first vertical slice is agreed.

---

## Phase 1 — Foundation (P0, no gameplay yet) — ✅ complete

Goal: a mod that boots, registers a provider, exposes one trivial peripheral, and has tests.

### 1.1 Build and infrastructure

| # | Task | Effort | Status |
|---|---|---|---|
| 1.1.1 | Add the access transformer (`fuzziperipherals_at.cfg`) and set `accessTransformersFile` | S | ✅ |
| 1.1.2 | Add JUnit 5 + Mockito test dependencies and a `src/test/java` tree | S | ✅ |
| 1.1.3 | Add a `gameTest` source set + `gameTestServer` task (GTNH convention) | M | ✅ |
| 1.1.4 | Add a smoke-test hook (`-PsmokeTest`) that exits after FML load complete | S | ✅ |
| 1.1.5 | Add CI jobs: build+test, gameTest, smoke | S | ✅ |
| 1.1.6 | Add `NOTICE`/license headers for ported MIT code | S | ✅ |
| 1.1.7 | CC upstream spike: `preInit` provider vs chest/furnace/cable, then the `GenericCombinedPeripheral` merge, on stock CC | M | ✅ (landed in CC on `feature/addon-peripheral-api`; see [CC-UPSTREAM.md §10](CC-UPSTREAM.md)) |

### 1.2 Core framework

| # | Task | Effort | Status |
|---|---|---|---|
| 1.2.1 | `bootstrap/IModule` + `ModuleRegistry` (phased, duplicate-safe, `canLoad`) | M | ✅ |
| 1.2.2 | `Config` skeleton with categories and validation | M | ✅ |
| 1.2.3 | `CoreModule` registration in `FuzziPeripherals.preInit/init/postInit` | S | ✅ |
| 1.2.4 | `MainThread` helper (`issueMainThreadTask` + `MethodResult.task`) | S | ✅ |
| 1.2.5 | `AdapterRegistry`, `IPeripheralAdapter`, `@ScriptCallable`/`@Arg`/`@ReturnType` | L | ✅ |
| 1.2.6 | `MethodComposer` + `IndexedMethodMap` + `LuaMethod` execution | L | ✅ |
| 1.2.7 | `LuaTypeConverter` registry (ItemStack, FluidStack, UUID, enum, list/map) | L | ✅ |
| 1.2.8 | `FuzziPeripheralProvider` (claims only adapted tiles) + a decorator for already-resolved peripherals, both merging through CC's `GenericCombinedPeripheral` | M | ✅ |
| 1.2.9 | `DocRegistry` + `getAdvancedMethodsData()` | M | ✅ |
| 1.2.10 | `/fuzziperipherals modules|config|dump` command skeleton | M | ✅ |

### 1.3 Vertical slice

A `debug_peripheral` block whose adapter is registered through the engine, plus a unit test and a
game test that calls it from Lua.

**Done when:**

- `./gradlew build` passes (Spotless, Checkstyle, tests, coverage floor).
- A dedicated server boots with only CC + FuzziPeripherals and logs no errors.
- A computer can `peripheral.wrap("left").getSide()` on the debug block.
- `/fuzziperipherals modules` lists the core module.
- The smoke test exits with `FUZZIPERIPHERALS_SMOKE_TEST_OK`.
- `./gradlew gameTestServer` exits with `FUZZIPERIPHERALS_GAMETEST_OK`; see [PHASE-1-STATUS.md](PHASE-1-STATUS.md).

---

## Phase 2 — First playable vertical slice (P0) — ✅ implementation complete

Goal: the features that justify installing the mod.

| # | Task | Effort | Status |
|---|---|---|---|
| 2.1 | `peripheral_proxy` block (fallback path): target resolution, composite merge, attach/detach, target forwarding, refresh | L | ✅ closed by design — CC's full-block wired modem supersedes it; no proxy block will be built |
| 2.2 | Generic inventory/fluid/energy modules on the `preInit` provider and decorator | M | ✅ (inventory/fluid/CoFH RF/IC2 EU adapters landed; no proxy block) |
| 2.3 | `sensor` block + adapter (entities, players, blocks, sonic scan) | L | ✅ (block/adapter, lookups, player regions, name filtering and enter/leave events landed; two real computers sharing one sensor receive both events in the game test) |
| 2.4 | `sensor` turtle upgrade | M | ✅ (id 402, sensor block crafting item, shared adapter and NBT range) |
| 2.5 | Tool Host (Gripping) + Tool Manipulator (Manipulative) turtle upgrades | XL | ✅ (ids 400/401, 15-method manipulator, target probes) |
| 2.6 | `ToolHostPlayer`, bucket interaction, protection checks | L | ✅ (fake player, drops, buckets, protection and policy) |
| 2.7 | `computer_upgrade` item (computer, turtle, pocket recipes) | M | ✅ (in-place computer/turtle upgrade, inventory recipes, gold rollback) |
| 2.8 | `/fuzzip` docs mount + `docs` program + generated `docs/reference` (`verifyDocs`) | M | ✅ |
| 2.9 | `multiperipheral` program | S | ✅ |
| 2.10 | Game tests: sensor scan, manipulator dig/use, computer upgrade, real Lua dispatch | L | ✅ (generic inventory/machine, sensor, two-computer sensor event fan-out, computer upgrade, tool host/manipulator, docs/multiperipheral and real turtle Lua dispatch) |
| 2.11 | `/fuzziperipherals selftest` (world checks + restore) | M | ✅ (33 checks, scratch-area restore, command and direct invocation) |
| 2.12 | Generic `machine` adapter skeleton (vanilla furnace/brewing, claimed by our provider) | M | ✅ (furnace + brewing, native inventory preserved) |
| 2.13 | File CC upstream PRs (log provider exceptions, generic provider last, merge primitive, decorator, energy API, parity items) | S | ✅ (single PR on `feature/addon-peripheral-api`) |

**Vertical slice:** a computer with a chest and a sensor; a turtle with the Manipulator; a normal computer
upgraded in place. The decorator handles local composition and the full-block wired modem handles remote access; no proxy block is part of the slice.

**Done when:**

- A chest directly attached (and over a wired modem) keeps `inventory` methods and gains at least one
  adapter method, with no duplicate method names.
- Sensor `getPlayers()`/`getEntityIds("mob")`/`sonicScan()` work through a real computer.
- Manipulator `use()`/`dig()` respects block protection and returns the documented tuples.
- Computer upgrade keeps ID/label/on-state and works on a turtle with 7 gold.
- Every new peripheral has a `/fuzzip/docs` entry.
- `selftest` passes on a dedicated server.

---

## Phase 3 — Core content (P1)

| # | Task | Effort | Status |
|---|---|---|---|
| 3.1 | Enhanced `chat_box` + events + rate limit | M | ❌ not planned as a separate block; CC already ships the chat box. Upstream the missing policy in [CC-UPSTREAM.md §3.6](CC-UPSTREAM.md#36-chat-box-upstream-the-missing-policy-do-not-add-a-block) |
| 3.2 | `time_sensor` | S | ❌ redundant with base `os.time`/`os.day`/`os.date`/`os.epoch`; not planned |
| 3.3 | `environment_sensor` (+ turtle) | S | ✅ (block + id 410 turtle upgrade) |
| 3.4 | Vanilla note-block adapter | S | ✅ stateful `TileEntityNote` adapter landed; no new iron block. CC's speaker remains the arbitrary-sound surface. |
| 3.5 | `item_selector` + GUI + click events | M | ✅ implemented and supported — nine ghost display slots, custom renderer/TESR, GUI, 12-direction orientation, six Lua methods, two-argument `slot_click`, config defaults on, iron/glass-pane/redstone `IGI / GSG / IGI` recipe and automated coverage. |
| 3.6 | `player_interface` + permission card (+ PIM mode/events) | L | ✅ combined block, permission cards, remote main/equipment/ender/Baubles scopes, side transfer and local PIM events. |
| 3.7 | `interactive_sorter` + GUI | M | ❌ dropped — its transfer/analyze surface is covered by CC native inventory methods, our generic `transfer` adapter and the player-interface scopes. |
| 3.8 | `turtle_teleporter` + linker item | M | ✅ teleporter anchor, warp linker, capacity upgrade, named links, fuel/dimension cost, cooldown, safe arrival and validation. |
| 3.9 | Turtle upgrades: compass, XP, tank, ore dictionary, sign reader | L | 🚧 XP and Shears landed; compass/sign reader deferred, ore dictionary deferred. |
| 3.10 | Turtle upgrades: dispenser, feeder, gardener, chunk loader, resupply | L | ✅ feeder, gardener, dispenser and chunk loader landed; resupply dropped as redundant and balance-sensitive. |
| 3.11 | Config GUI | M | ✅ Forge mod-list config GUI generated from the live categories, with config reload on close. |
| 3.12 | `/fuzzip/examples/*.lua` for all of the above | M | ✅ bundled examples for the implemented blocks and turtle upgrades. |

**Done when:** the content catalogue’s P1 rows are implemented, each has a docs entry and an
example, and game tests cover the block interaction paths.

---

## Phase 4 — Integrations P1

| # | Task | Effort | Status |
|---|---|---|---|
| 4.1 | Vanilla module (sign, noteblock, beacon, furnace, brewing, spawner, jukebox, daylight, skull, flower pot, comparator) | L | ✅ sign, comparator, beacon, daylight sensor, spawner, jukebox, skull and flower-pot adapters; note block, furnace and brewing were already covered. Vanilla item and entity metadata providers landed. |
| 4.2 | Vanilla inventory/world inventory module | M | ✅ inventory slot helpers and adjacent pull/push methods; real adjacent-inventory coverage. |
| 4.3 | AE2 module + `me_bridge` block | L | ✅ owner-aware grid bridge, storage/crafting/energy/cell/CPU methods and real network coverage. |
| 4.4 | IC2 module (machines, energy, reactor, crops) | L | ✅ EU energy, standard/induction/blast/mass-fabricator machines, reactor/chamber, crop stats/actions, heat/kinetic and electric-item metadata landed. |
| 4.5 | Railcraft module (boilers, turbines, carts, fuel, ticket machine) | L | ✅ boilers/turbines, coke/blast/steam ovens, rolling machine, rock crusher, steam engines, anchors, BuildCraft triggers, sensor cart metadata, boiler-fuel/routing-ticket metadata and the Addons ticket-machine block landed. |
| 4.6 | Thaumcraft module (jars, essentia, nodes, arcane bore/ear, deconstructor) | L | ✅ aspect/essentia/node interfaces, jars, alembic, bore, ear, deconstructor, crucible, arcane furnace, centrifuge, thaumatorium, reservoirs, lamps, mirrors, warded blocks, research/wand devices, bellows, alchemy, tubes, infusion, vis relays, node infrastructure, item metadata and golem metadata landed. |
| 4.7 | Forestry module (bee housing, analyzers) | L | ✅ bee housing and breeding catalogue, powered machines, analyzer, moistener, raintank, worktable, farm, engine, individual item metadata and bee/butterfly entity metadata landed. |
| 4.8 | Binnie module (genetics, machines, Botany, Extra Trees, alveary) | L | ✅ cross-genus breeding catalogue, flower/genome and individual metadata, generic Binnie machine state, structure-safe alveary, Botany flower/soil state, Extra Trees wood metadata, gene/serum metadata and Extra Bees product metadata landed. |
| 4.9 | CoFH/TE module (energy, inventory, tile config, security, ender transport, lamp) | L | ✅ CoFH inventory/config/security/augment/transport, Thermal Expansion machines/dynamos/tesseracts/cache/tank/light and Thermal Dynamics ducts/attachments landed. |
| 4.10 | Integration game tests, one per mod | XL | ✅ per-mod game checks for AE2, IC2, Railcraft, Thaumcraft, Forestry, Binnie, CoFH/TE/TD and Baubles, plus a cross-module matrix asserting loaded/disabled state and representative adapter registration. |

**Done when:** each P1 module loads/skips cleanly, has a proxy-based game test, and logs its state
in `/fuzziperipherals modules`.

---

## Phase 5 — Remaining content and integrations (P2)

| # | Task | Effort | Status |
|---|---|---|---|
| 5.1 | `peripheral_rack` + modules + GUI | L | ✅ clean rack, `list`/`wrap`, module GUI and NBT persistence landed. |
| 5.2 | `resupply_station` | M | ❌ dropped — a chest/native inventory already covers the useful part; unlimited remote pulling is balance-sensitive. |
| 5.3 | `rf_charger` | M | ⏸ deferred — CC's RF battery `turtle.refuel` handler already covers normal charging; the block would only add passive adjacent charging. |
| 5.4 | `me_bridge` polish (crafting CPU, storage cells) | M | ✅ `getCraftingCPUs`, `getCells` and cell status/details landed with 4.3. |
| 5.5 | Forestry analyzers (bee/tree/butterfly) | M | ✅ general `TileAnalyzer` display/individual peripheral landed with 4.7; one Forestry analyzer block covers bee, tree and butterfly specimens. |
| 5.6 | Turtle upgrades: barrel, shears, chat, note block, speaker (if TTS), resupply | L | 🚧 shears landed; barrel/tank deferred; chat/note/ore-dictionary dropped or covered; TTS handled by native CC + FuzziTTS; resupply dropped. |
| 5.7 | Pocket upgrades: peripheral container | M | ✅ aggregate other pocket upgrades, `list`/`wrap`, recipe and NBT lifecycle landed. |
| 5.8 | BuildCraft module | M | ✅ pipe type/wire/gate/pluggable state, machine work/control modes, facade item metadata and robot sensor metadata landed. |
| 5.9 | MFR module | L | ✅ machine toggles, chunk loader, deep storage and Safari Net metadata landed. |
| 5.10 | EnderStorage module | S | ✅ frequency/colour adapter and chest game coverage. |
| 5.11 | Mystcraft module (version gate) | M | ✅ v2 writing desk/notebook, page actions, book/page metadata; v2 version gate landed. |
| 5.12 | ComputerCraft metadata module | S | ✅ computer/turtle/disk/printout metadata. |
| 5.13 | NEI documentation | M | ✅ resource/lang description pages for blocks and items, registered with NEI usage/recipe handlers. |
| 5.14 | Tinkers' Mechworks module | S | ✅ drawbridge extension and placement-direction state landed. |
| 5.15 | Ticket machine | S | ✅ Railcraft ticket machine block, GUI, adapter, recipe, NBT and real ticket-generation coverage landed. |
| 5.16 | Postea compatibility module skeleton + CCTweaks/PP mapping tests | M | ✅ Optional Postea 1.4.0 module, verified CCTweaks/OPA/P++ mappings, tile/item NBT transformers, stamped upgrade-id migration, config/status gates, exhaustive unit/game-test coverage, and compatibility docs landed |

**Done when:** the P2 catalogue is complete or every remaining item is deliberately deferred and
recorded, and the pack can remove the five old mods for a new world or accept the documented skips.

---

## Phase 6 — Wearables (P3)

| # | Task | Effort | Status |
|---|---|---|---|
| 6.1 | Terminal glasses + surfaces + drawables + sync | XL | ✅ W0-W5c, W3b and W4a validated; W4b world-space implemented and manually validated. See [`GLASSES-IMPLEMENTATION-PLAN.md`](GLASSES-IMPLEMENTATION-PLAN.md) |
| 6.2 | Wireless keyboard + GUI capture | L | ✅ W2 implemented and manually validated; W3b widget input manually validated |
| 6.3 | Glasses host (no production bridge) | L | ✅ W5a fixed-Computer host and W5b Pocket Computer binding validated; W5c Turtle binding/lifecycle validated |
| 6.4 | Glasses HUD features (P++ lessons) | L | ✅ W3a passive HUD and W3b interactive widgets validated; W4b world-space validated |
| 6.5 | Nano bots (entity control, avoid mixins) | XL | ⏸ Deferred spike; later partial lease/swarm in a separate entity-control track, no infection/mixins/remote OS input |
| 6.6 | Ridable turtle | L | ✅ upgrade 421, mount entity, renderer, input packet, passenger sync, fuel and Lua surface landed |
| 6.7 | FuzziPeripherals villager profession + trades | M | ⏸ deferred — P++ Computer Villager and AP Computer Scientist remain references |
| 6.8 | Motion-detector pocket upgrade | S | ✅ upgrade 21, item, recipe, movement/look/dimension/interaction events landed |
| 6.9 | ProjectRed Exploration tool upgrades | M | ❌ dropped — 15 dedicated upgrades are not worth the maintenance; Tool Manipulator covers generic tool use |
| 6.10 | Glasses surface persistence (opt-in sticky objects) | M | ⏸ later — surfaces remain ephemeral by default; versioned codec is ready for opt-in sticky objects |
| 6.11 | Computer-bound glasses host (Pocket Computer first; fixed Computer fallback) | L | ✅ W5a/W5b/W5c validated; Pocket, fixed Computer and Turtle hosts reuse the shared per-computer API |
| 6.12 | Glasses groups/frames and relative hierarchy (W4a) | L | ✅ W4a implemented and manually validated; W4b world-space validated |
| 6.12 | CC-Legacy per-computer API hook (`registerAPIFactory` or equivalent) | S | ✅ Per-computer `glasses` API factory landed and is used by the host |
| 6.13 | Neural host: item-hosted computer + Brain bauble bound to glasses (Option 3) | XL | 🚧 N1–N4 merged; N5 release hardening implemented/validated on `feature/neural-interface-n5` (final validation/release and manual validation pending). Phase-2 K0 neural module seam/storage and `neural.listModules`/`hasModule`/`getModule` implemented and manually validated (computer 34). K1 player-host neural control module (five safe self-control actions, automatic owner/wearer self-permission, action budget/cooldowns, deterministic cleanup) implemented/automated-validated on `feature/neural-modules-k1` (manual validation complete on computer 34). K2 physical `neural_control_chip`/`peripheral_bay` items (module IDs `fuzziperipherals:neural_control`/`fuzziperipherals:peripheral_bay`), owner-only Neural Module Bay GUI, physical Neural Control Chip requirement under `controlEnabled`, and Peripheral Bay fixed `list`/`wrap` hardware surface with explicit rack-registered block hardware and NBT preservation implemented on `feature/neural-modules-k2` (automated validation covered; manual validation pending on computer 34). K3 mob hosts and advanced neural control expansion implemented on `feature/neural-modules-k3` (automated validation covered; manual validation pending on computer 34): persistent custom per-entity mob neural slots in Forge entity data (not head armor; any non-player entity including children; attach/eject/death drop; tamed/owned owner restriction; head render where supported), claim on wear/attach or first non-sneak right-click/open (first right-click claims and opens the Neural Module Bay with chat confirmation; tooltip `Unclaimed - wear or right-click to claim`), temporary opt-in debug-only `neural_debug_connector` item (`debugConnectorEnabled=true`, default false) opening mob terminals for the owner (GUI id 53; owner/range 8 blocks/dimension/lifetime/held-connector checks), mob capabilities `host=mob`/`computer=true`/`glasses=false`/`modules=true`, single-host owner-bound implicit permission (one interface = one host/computer; no cards/leases/Lua attach API; player K0-K2 unchanged), and 17 fixed neural control methods: existing `look`/`launch`/`swing`/`use`/`walk`, new safe `disableAI`/`enableAI`/read-only `isWalking`, and config-gated `teleport`/`explode`/`shoot`/`propel`/`setTarget`/`setAttackTarget`/`setMovementTarget`/`setTurnAngle`/`toggleJumping` behind default-off `controlTeleportEnabled`/`controlExplodeEnabled`/`controlShootEnabled`/`controlPropelEnabled`/`controlTargetingEnabled` plus `controlTeleportRange=8.0`/`controlShootMaxPotency=1.0`/`controlPropelMax=2.0`/`controlTargetRange=32.0`; advanced actions audited and budgeted with capability/protection/range/LOS checks, runtime-only AI/navigation/target/look/jump state restored on all invalidation paths with no NBT persistence or effect rollback, and disabled/missing modules inertly preserved without auto-prune. Bundled `neural_control.lua` updated for all 17 methods/K3 commands and new `neural_mob.lua` targets mob terminals. K4 (implemented on `feature/neural-modules-k4`) flips the five K3 advanced gates to opt-out defaults (`true`) and adds real player/mob `swing` entity attacks plus player-host `use` item/world interaction with explicit default-on and opt-out test runs. K5a (implemented on `feature/neural-modules-k5a`) adds dedicated `dig`/`stopDigging` block digging and capability-based mob `use` (food/bow) behind opt-out `controlDiggingEnabled=true` / `controlMobUseEnabled=true`, extending the fixed surface to 19 methods. K5b (implemented on `feature/neural-modules-k5b`) adds 35 AI/host-control methods (54 fixed methods total): ungated read-only queries, movement/steering, combat, opt-out self-only vitals, capability actions, and ghast/snow golem shoot + boat propel extensions, with all K5b boolean gates opt-out true; hybrid CC side exposure is deferred to a later milestone. See [`NEURAL-INTERFACE-IMPLEMENTATION-PLAN.md`](NEURAL-INTERFACE-IMPLEMENTATION-PLAN.md) and [`KINETIC-MODULES-IMPLEMENTATION-PLAN.md`](KINETIC-MODULES-IMPLEMENTATION-PLAN.md) |
| 6.14 | Optional Turtle glasses binding (W5c) | M | ✅ Manually validated via shared fixed-Computer host and Turtle lifecycle coverage |

**Done when:** each wearable has a client render, server sync, docs and a game test; no mixins are
required (or the mixin is justified and documented).

---

## Phase 7 — Polish and release

| # | Task | Effort | Status |
|---|---|---|---|
| 7.1 | Config migration tests (old keys → new) | M | ⏳ |
| 7.2 | Overlap detection tests for all five old mod ids | M | ⏳ |
| 7.3 | Postea migration module: complete old→new mapping, NBT transformers, upgrade-id migration | L | ✅ Automated validation complete (unit fixtures + real Postea 1.4.0 game-test execution); manual copied old-mod world validation queued in [MANUAL-TESTING.md](MANUAL-TESTING.md) and [MIGRATION.md](MIGRATION.md) |
| 7.4 | Performance pass: sensor scans, proxy lookups, method caches | M | ⏳ |
| 7.5 | Dedicated-server + client smoke tests in CI | M | ⏳ |
| 7.6 | CurseForge/Modrinth metadata, changelog, screenshots | S | ⏳ |
| 7.7 | Removal test: boot with all five old mods removed; assert only documented deferred features are absent | M | ⏳ |
| 7.8 | Full five-mod decommission gate: every feature implemented, deliberately dropped, or documented as not necessary; see [FEATURE-MATRIX § J](FEATURE-MATRIX.md#j-full-five-mod-decommission-gate) | M | ⏳ |
| 7.9 | First release candidate | M | ⏳ |

**Done when:** CI is green on Java 8/17/25, the pack can replace the old mods for a new world, and
the coexistence path is documented.

---

## After the initial five-mod replacement

These are tracked in [EXTERNAL-REFERENCES.md](EXTERNAL-REFERENCES.md) and are **not necessary for initial release**:

- Plethora kinetic augment (phase 2; v1 neural interface N1–N5 implemented on `feature/neural-interface-n5`, K0 neural module seam/storage implemented and manually validated, K1 player-host neural control module implemented/automated-validated with manual validation complete on computer 34, K2 physical module items/Neural Module Bay GUI/Peripheral Bay implemented on `feature/neural-modules-k2` with automated validation covered and manual validation pending on computer 34; K3 mob hosts and advanced neural control expansion implemented on `feature/neural-modules-k3` with automated validation covered and manual validation pending on computer 34; K4 implemented as opt-out advanced defaults plus real `swing`/`use` world interaction; K5a implemented as `dig`/`stopDigging` block digging plus capability-based mob `use` (food/bow); hybrid CC side exposure deferred to a later milestone)
- Plethora module composition, laser and chat-capture modules
- AdvancedPeripherals player stats/events/privacy extras
- AdvancedPeripherals inventory-manager, NBT storage, distance/geo/redstone/smart-rail and Automata turtles
- AdvancedPeripherals smart glasses/keyboard/overlay modules
- AdvancedPeripherals modern-version-only integrations

## Cross-phase checklist

These apply to every feature:

- [ ] Adapter/hand-written peripheral has `@ScriptCallable` metadata.
- [ ] `/fuzzip/docs` entry exists and `./gradlew verifyDocs` passes.
- [ ] Config flag + lang key exist.
- [ ] Unit test for argument/return behaviour.
- [ ] Game test for real world/computer behaviour (if it touches the world).
- [ ] `getMethodNames()` is cached and stable.
- [ ] `attach`/`detach` are safe to call repeatedly.
- [ ] `equals` is stable across lookups.
- [ ] World access is on the main thread.
- [ ] Block protection/permissions are respected.
- [ ] Rate limit / range clamp where applicable.
- [ ] NBT round-trips.
- [ ] No client class loads on a dedicated server.
- [ ] No copy of GPLv2 Peripherals++ code or assets.

---

## Risks and mitigations

| Risk | Mitigation |
|---|---|
| CC provider shadowing breaks integration adapters | Prevented: the provider registers in `preInit` and claims only adapted tiles ([CC-UPSTREAM.md §2.2](CC-UPSTREAM.md)). CC-resolved tiles are extended by the decorator; the full-block wired modem handles remote access. No proxy block; game test every adapter both ways. |
| Adapter engine scope creep | Ship the OP-compatible subset only; add annotations when an adapter needs them. |
| Turtle/pocket id collisions | Config range + startup validation + `/fuzziperipherals compat`; never renumber. |
| GPL contamination | Clean-room PPP; record the decision; review every ported file. |
| Wearables take over the project | Phase 6 is explicitly after a playable release; gate behind a config module. |
| Integration APIs are unstable | Optional deps, reflection only at the boundary, module-level `canLoad`, game tests. |
| Sensor scans lag the server | Range caps, cached results per tick, config to disable events. |
| Proxy attach/detach churn | Deferred with the proxy; apply stable `equals` and target forwarding if it returns. |
| World migration data loss | Postea mappings never delete an unconvertible block; coexistence first; test on a world copy. |
| CC rejects/changes upstream API | Keep the proxy + adapter engine as the default path; feature-detect the CC API and never depend on a fork. |
