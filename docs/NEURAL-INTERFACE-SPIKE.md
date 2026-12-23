# Spike summary

> **Historical analysis — superseded by implementation.** Option 3 was selected and N1–N5 plus the phase-2 K0–K5b/K7 tracks were implemented, validated and merged into `main`; see [`NEURAL-INTERFACE-IMPLEMENTATION-PLAN.md`](NEURAL-INTERFACE-IMPLEMENTATION-PLAN.md) and [`KINETIC-MODULES-IMPLEMENTATION-PLAN.md`](KINETIC-MODULES-IMPLEMENTATION-PLAN.md). The branch advice, options and recommendation below are retained as historical rationale only.

The four Plan subagents completed read-only audits of Peripherals++, Plethora, and FuzziPeripherals (`main` and `feature/glasses`). No source files were changed.

The short version:

- P++ nano bots are a usable feature concept wrapped in a very unsafe implementation. The valuable parts are the control lease/budget, multi-host association, mob target/navigation controls, pairing UX, and optional swarm presentation. The dangerous parts are the OS-level `java.awt.Robot` input, always-on key forwarding, unauthenticated client packets, global static registries, unbounded HUD payloads, missing ownership/range checks, and mixin/extended-property persistence.
- Plethora's neural interface and kinetic augment are the better conceptual baseline, but its item-hosted computer and module framework are not portable to 1.7.10 as written and contain their own serious security gaps: unrestricted mob interface access, no consent/ownership, persistent AI disabling, mostly free kinetic actions, and no cleanup/restoration.
- FuzziPeripherals already has most of the safe building blocks: permission cards, player access revalidation, entity metadata/sensor helpers, `ToolHostPlayer` for fake-player actions, protection-event hooks, server-tick task patterns, cleanup patterns, and the adapter engine. What is missing is a new host/lease/action subsystem.

## Branch answer (historical; superseded — all work merged into `main`)

**Strictly speaking, the core feature can be built off `main`. Practically, build it off `feature/glasses` now, or off `main` immediately after `feature/glasses` merges.**

Why:

- `feature/glasses` is currently 107 commits ahead of `main` with no divergence from `main` (merge base is the current `main` tip). Its W0-W5c and W3b slices are complete; W4b is on a separate unmerged `feature/glasses-w4b` branch with 4 commits.
- The neural-link/lease/kinetic core does not require any glasses code. A tile-based `neural_link` host fits the existing tile-only adapter engine on `main`.
- However, `feature/glasses` modifies the same shared hub files that this feature will touch: `Config.java`, `ContentRegistry.java`, `bootstrap/Modules.java`, `ClientProxy.java`, `AdapterRegistry.java`, `LuaMethod.java`, `DocGenerator.java`, `GameTestMod.java`/`GameTestChecks.java`, and several docs. Developing in parallel on `main` would create avoidable merge conflicts.
- The blockless per-computer API option and any glasses HUD/status integration reuse branch-only infrastructure: `AdapterRegistry.peripheralFor`, the `LuaMethod` `MethodResult` fix, the `GlassesComputerApi`/`ILuaAPIFactory` pattern, `GlassesSlots`, and the branch network/input/authentication patterns.
- If work starts before glasses lands, cut from `feature/glasses` (deciding whether to include `feature/glasses-w4b` first). If work waits, branch from updated `main` after glasses merges.

---

# What the audits found

## Peripherals++ legacy surface

Key files:

- `PeripheralsPlusPlus/.../tiles/TileEntityAntenna.java` - peripheral type `antenna`, 6 methods, shared HUD/nano authority, static global UUID registry
- `.../lua/LuaObjectEntityControl.java` - player/mob entity handles, all control methods, bot charging
- `.../lua/LuaObjectHUD.java` and `.../smarthelmet/*` - overlay/GUI command model
- `.../items/ItemNanoSwarm.java`, `.../entities/EntityNanoBotSwarm.java`, `.../entities/NanoProperties.java` - infection lifecycle and budget
- `.../event/handler/RobotHandler.java`, `.../network/*` - client input/injection packets

Useful P++ features to retain conceptually:

1. Explicit per-entity control budget/lease.
2. Multi-host association with one controller (capped, cleaned up).
3. Entity reads: health, max health, alive state, name, UUID, hunger, player/mob distinction.
4. Mob targeting/navigation: target, attack target, movement target, turn angle, jumping.
5. Pairing UX: right-click link, label, tooltip, explicit unlink.
6. Optional visible swarm presentation/delivery concept.
7. Entity damage/heal and host-specific actions, but only with permissions and costs.

P++ security failures that must not be carried over:

- `java.awt.Robot` OS-level keyboard/mouse injection, including a stuck-key release bug.
- Always-on client key/mouse forwarding while a helmet is worn (keylogging by construction).
- Unauthenticated client input packets with attacker-chosen event names.
- No ownership, consent, distance, dimension, energy, cooldown, or rate checks.
- Raw antenna UUID as bearer token; global static registries; client static maps never pruned.
- Unbounded HUD command counts/strings and arbitrary registry/texture lookups; server-forced full-screen GUI.
- `IExtendedEntityProperties` registered conditionally on config, causing NPEs when config is toggled; no cleanup on death/respawn/chunk ordering.
- Read-only getters consumed bot budget; `numberOfInstructions <= 0` meant effectively unlimited control.
- Mixin accessors for entity AI/jump/GUI state.
- GPLv2 code and assets; only behavioral reimplementation is allowed.

## Plethora neural interface + kinetic augment

Key files:

- `migrate/plethora/.../gameplay/neural/ItemNeuralInterface.java`, `NeuralComputer.java`, `NeuralHelpers.java`, `ItemNeuralConnector.java`
- `.../gameplay/modules/ItemModule.java`, `TileManipulator.java`, `BlockManipulator.java`, `PlethoraModules.java`
- `.../integration/vanilla/method/MethodsKinetic.java`, `MethodsKineticActions.java`, `MethodsKineticEntity.java`
- `.../integration/vanilla/DisableAI.java`
- `.../core/capabilities/DefaultCostHandler.java`, `core/ModuleRegistry.java`, `core/wrapper/*`

Useful Plethora concepts to retain:

1. Neural interface as a host link for player/mob entities, with explicit host types.
2. Kinetic action vocabulary: `launch`, `disableAI`/`enableAI`, `walk`, `isWalking`, `look`, `use`, `swing`, plus host-specific actions (`explode`, `teleport`, `shoot`, `propel`).
3. Host-specific method gating by entity class rather than exposing every action everywhere.
4. Per-host energy/budget model with per-action costs; range/bounds assertions.
5. AI disable as an actual temporary AI task/look-helper intervention.
6. Stale-handle checks, attach/detach refcounting, and task cancellation on detach.
7. Module access abstraction (owner, location, per-module data, event queue).

Plethora problems to avoid:

- Any player can install an interface on an arbitrary mob and any player with a connector can open that mob's computer. No ownership or consent.
- `ContainerNeuralInterface` checks only aliveness/stack identity; no distance/dimension/owner.
- `disableAI` persists in entity NBT and is never restored when the module/computer disappears.
- Kinetic costs default mostly to zero; `launch` also resets fall/fly-kick state; range checks are per-axis argument bounds, not actual host-distance checks; `walk` can double-charge.
- Mob-sourced projectiles/explosions inherit mob attribution and can bypass player-oriented protection rules.
- Fake players can use owner profiles; the default fake player returns `canAttackPlayer = true`.
- Chat capture/creative chat/global listeners and raw broadcast are high-risk and out of scope.
- Forge capabilities, `IItemHandler`, ASM annotation method generation, the context/cost framework, and 1.12 APIs do not exist on 1.7.10. FuzziPeripherals' docs explicitly say not to copy this framework.
- The item-hosted neural computer competes with the existing "one glasses item only" wearable direction and needs its own computer lifecycle, GUI, inventory, save-dir/session handling, and copy safeguards.

## FuzziPeripherals fit

Reusable pieces already present on `main`:

- `ItemPermissionCard` + `PlayerAccess` + `PlayerInterfaceTile`/`Adapter` for owner-bound dynamic permissions.
- `SensorAdapter` + `EntityMetadata`/`VanillaEntityMetadata` for entity lookup, range, and metadata.
- `ToolHostPlayer`, `ToolHostEvents`, `ToolManipulatorPeripheral`, `ToolHostNetHandler` for server-thread fake-player `use`/`swing`/dig/attack actions and block protection checks.
- `MainThread`, `AttachedComputerSet`, bounded tick queues, `ChunkLoaderManager` unload cleanup patterns.
- `AdapterRegistry`, `AdapterPeripheral`, `@ScriptCallable`/`@ScriptArg` annotations, generated docs, game-test harness.
- `RidableTurtleEntity`/`RidableTurtleNetwork` as the entity/renderer/packet precedent.
- Config category/gating and config GUI conventions.

Branch-only infrastructure on `feature/glasses`:

- `AdapterRegistry.peripheralFor(Object, side)` for adapter-backed non-tile hosts.
- `LuaMethod` `MethodResult` preservation for async methods.
- `DisplayHost`/`GlassesHostRegistry`/`GlassesHostState`, `GlassesComputerApi`/`ILuaAPIFactory`, `GlassesSlots`, `GlassesNetwork` and server-tick/input auth patterns.

---

# Combined target design

The cleanest combined product is a **Neural Link + Kinetic Augment subsystem** in FuzziPeripherals, using P++ as the source for the control-lease and nano-era feature set and Plethora as the source for the host gating and kinetic action vocabulary.

## Recommended architecture: shared core, tile host first

Introduce a host-agnostic core in new packages such as `content/neural/`:

1. **`NeuralHost` abstraction**
   - Owner UUID, label, location/identity, installed module IDs, lease list, attached computers, event queue.
   - Implemented first by a `neural_link` block/tile using the existing adapter engine.
   - Can later be wrapped by a per-computer `neural` API or a pocket/other host without changing lease/action logic.

2. **`NeuralInterface` / linker item**
   - A revocable server-issued opaque link token, not a raw antenna UUID.
   - Binds to a player/mob target or a `neural_link` block; stores owner and label; explicit unlink.
   - Consent model reuses `ItemPermissionCard` ideas, with new flags for `control` (and a separate future `input` flag if ever needed). No 1:1 NBT-reset recipe.

3. **Lease/session manager**
   - Each controlled entity gets an explicit lease: owner, host/computer, entity identity (dimension, entity ID, UUID), expiry, action budget, cooldowns, AI snapshot state.
   - Cap leases per host/computer/owner. Stop leases on expiry, logout, death, dimension change, entity/chunk unload, host break, computer detach, config disable, and server stop.
   - Reads are free. Only mutating actions charge budget. No unlimited sentinel and no negative budgets. Bounded waits/fail-fast instead of Plethora's infinite awaiting.
   - Ephemeral by default; do not persist control leaks across server restarts.

4. **Lightweight module registry**
   - Explicit registry keyed by item/metadata or module ID, stored in host NBT, with per-host allow-lists and global blacklist.
   - Keep the Lua method set fixed on the peripheral and gate at call time with clear errors, plus `getCapabilities`/`listModules` inspection. Avoid changing `AdapterPeripheral` method arrays dynamically because `equals` compares method names and CC will churn attachments.
   - Do not port Forge capabilities, Plethora `IModuleContainer`/`IContext`, ASM method generation, or cost-handler framework.

5. **Action executor layer**
   - Reuse `ToolHostPlayer`/`ToolHostEvents` for `use`/`swing`; use a neutral fake-player profile by default, never unrestricted owner spoofing.
   - All entity/world mutation on the server thread; adapters return `MethodResult` where needed.
   - Per-action validation: host/target still valid, same dimension, actual-position range, optional LOS, protection events, world border/chunk safety, PvP/mobGriefing gates, destination safety for teleport.
   - AI disable/enable implemented as transient state: use a proper `EntityAITasks` entry/look-helper restoration, tracked per session and always restored. Do not persist disabled state in entity NBT by default. Verify 1.7.10 AI APIs without mixins; use public/reflection or a narrowly justified AT only if unavoidable.
   - Audit logging behind config.

## Combined feature set

| Capability | Source | Combined implementation |
|---|---|---|
| Host binding/pairing | P++ antenna link + Plethora neural interface | Owner-bound neural link/interface with revocable token, label, tooltip, explicit unlink, consent card |
| Multi-entity control | P++ association | Capped leases on a host; explicit target handles; owner/range checks |
| Instruction budget | P++ | Lease action budget plus optional regenerating energy; reads free; mutations charged; caps and expiry |
| Kinetic actions | Plethora | `launch`, `disableAI`/`enableAI`, `walk`, `isWalking`, `look`, `use`, `swing`; safe defaults and per-action gates |
| Host-specific actions | Plethora | `explode`, `teleport`, `shoot`, `propel` behind module/config gates and costs; default off |
| Entity reads/status | P++ | Free `isPlayer`/type, health, max health, alive, names, UUID, hunger, budget, capabilities |
| Mob targeting/navigation | P++ | `setTarget`, `setAttackTarget`, `setMovementTarget`, `setTurnAngle`, `toggleJumping` with range/LOS/protection and AI restoration |
| Damage/heal | P++ | Permissioned, costed, config-gated; default no PvP / no arbitrary player damage |
| Visible swarm | P++ | Optional cosmetic/delivery projectile, no 0-damage `attackEntityFrom` infection, no extended-property persistence, no block-drop duplication |
| HUD/glasses | P++ HUD + Plethora glasses | Glasses track owns display/input; neural core only exposes status/events later. No smart helmet, no raw input capture |
| Player remote input/chat | P++ / Plethora chat | Explicitly excluded from first implementation; no `Robot`, no keylogging, no `whisper` spoofing, no blind chat injection |

## Security invariants for the implementation

1. Every host and lease is owner-bound; mutations revalidate permission and target state on every call.
2. All gameplay mutation runs on the server thread; no client-authoritative state.
3. All C2S packets are typed, bounded, session-correlated, sender-authenticated, and rate-limited. No free-form event names or NBT-in-NBT blobs.
4. No raw UUID bearer tokens, global static registries, or unbounded static client maps.
5. No `java.awt.Robot`, no always-on input forwarding, no forced-open full-screen GUI without consent.
6. Deterministic cleanup and AI restoration on every termination path.
7. Range/LOS/dimension/protection checks against the actual target; safe teleport destinations; PvP/mobGriefing gating.
8. Non-zero or explicit opt-in costs/cooldowns for dangerous actions; no silent infinite waits; no unlimited budgets.
9. Config master flag and per-action gates; dangerous actions default off. Recommended: `neuralEnabled` default false or, at minimum, player-host, PvP, explode, teleport, shoot, propellant, and input paths all opt-in.
10. Audit log of attach/detach/action/refusal behind config.

## Proposed Lua shape (names provisional)

- Host peripheral `neural_link`:
  - `getLabel`, `setLabel`, `getOwner`, `getTargets`, `getTarget(id)`, `release(id)`, `releaseAll`, `getBudget`, `getCapabilities`, `listModules`, `hasModule`.
- Target handle returned by `getTarget`:
  - Free reads: `getType`, `isPlayer`, `getHealth`, `getMaxHealth`, `isDead`, `getDisplayName`, `getEntityName`, `getUUID`, `getHunger`, `getRemainingBudget`, `getCapabilities`.
  - Mutations (charged/gated): `hurt`, `heal`, `disableAI`, `enableAI`, `walk`, `setMovementTarget`, `setTarget`, `setAttackTarget`, `setTurnAngle`, `toggleJumping`, `look`, `launch`, `swing`, `use`, and host-specific `explode`, `teleport`, `shoot`, `propel`.
- Events: bounded lifecycle events such as `neural_lease`, `neural_release`, `neural_expired`, `neural_denied`.
- Optional glasses integration later: query lease/AI status or request status display without putting input capture in the neural core.

---

# Ranked implementation options

| Rank | Option | Effort | Risk | Assessment |
|---|---|---|---:|---|
| **1 (recommended)** | **Shared neural-link core + tile `neural_link` host first** | Medium-high | Medium | Best fit for the existing tile-only adapter engine and `main`; central authority for ownership, leases, cleanup, range, and tests. No helmet-slot conflict. Add a per-computer API as a thin wrapper later. Reuses permission cards, sensor helpers, ToolHost pattern, and existing game-test harness. |
| **2** (historical option; not selected) | **Blockless per-computer API only** (`ILuaAPIFactory` `neural` API on Computer/Pocket/Turtle) | Medium | Medium-high | Best UX and no extra block; works on fixed, pocket, and turtle computers. Requires `feature/glasses` patterns or backporting `peripheralFor`/`MethodResult` handling to `main`; relies on CC internal `LuaEnvironment.registerAPI`; wider surface across every computer; binding/lifecycle must live in item NBT and be carefully scoped. Good as phase 2 over the same core. |
| **3** | **Plethora-style item-hosted neural interface computer + modules** | High | High | Closest parity with Plethora/P++, but a new item-hosted `ServerComputer` lifecycle, GUI/container/inventory, save-dir/session ID handling, per-entity tick, and mob access model. Conflicts with the one-glasses-item direction and cannot copy Plethora's framework/ASM/capabilities. Only worth doing if a true wearable computer is an explicit product requirement. |
| **Not recommended** | **Direct port of Plethora module/cost framework or P++ nano-bot implementation** | - | - | Portability, licensing (P++ GPLv2), complexity, and security issues make direct ports unacceptable. Keep behavior-level reimplementation only. |

**Recommendation:** Option 1, with the core designed so Option 2 can be added without rewriting leases/actions. Treat Option 3 as a separate future host decision.

---

# Recommended phased plan

### N0 - Design lock and API verification
- Record decisions in `docs/KINETIC-AUGMENT-DELTA.md`, `docs/FEATURE-MATRIX.md`, `docs/CONTENT-CATALOGUE.md`, `docs/ROADMAP.md`, `docs/PLAN.md` decision log.
- Verify 1.7.10 `EntityAITasks`/look-helper/path/navigation/entity attack behavior without mixins; confirm the minimal AT/reflection approach.
- Confirm CC-Legacy 3.5 `ILuaAPIFactory` behavior if the per-computer API will be phase 2.
- Lock config defaults, permissions, and module scope.

### N1 - Host, binding, and lease core
- Add `NeuralModule`/bootstrap registration, `neural_link` block/tile, `neural_interface`/link item, config category, and permission-card integration.
- Implement `NeuralHost`, lease manager, target resolution, caps, expiry, cleanup hooks, audit logging, and `@ScriptCallable` adapter.
- Add unit tests for lease lifecycle, ownership, range, cleanup, config gating, and generated docs.

### N2 - Safe kinetic baseline
- Implement free reads and core kinetic actions: `launch`, `disableAI`/`enableAI`, `walk`, `isWalking`, `look`, `use`, `swing`.
- Add transient AI suppression/restoration, server-thread dispatch, `ToolHostPlayer` integration, protection/range/LOS checks, budgets/cooldowns, and per-action config gates.
- Add unit tests and deterministic game tests with a real CC computer and spawned mobs.

### N3 - Nano delta and advanced actions
- Add capped multi-host leases, mob targeting/navigation (`setTarget`, `setAttackTarget`, `setMovementTarget`, `setTurnAngle`, `toggleJumping`), costed `hurt`/`heal`, and optional host-specific actions (`explode`, `teleport`, `shoot`, `propel`) behind default-off config gates.
- Add optional visible swarm projectile/cosmetic if approved; no infection persistence or extended properties.
- Add cleanup/game tests for death, logout, dimension change, chunk unload, host break, computer detach, config disable, and lease expiry.

### N4 - Optional blockless/glasses surfaces
- Only if requested: expose the same core through a per-computer `neural` API built on `feature/glasses` patterns; optionally add glasses HUD status hooks.
- Keep the display/input track in glasses; do not reintroduce smart helmet or keyboard capture into the neural core.

### N5 - Hardening, docs, and release
- Run `generateDocs`/`verifyDocs`, update all docs and examples, add selftest/smoke/manual checks, and document the deprecation stance for P++ nano bots and Plethora neural/kinetic.

**Deprecation/migration stance:** use new `fuzziperipherals` registry IDs; do not reuse P++'s global 1.7.10 tile key `"antenna"`, item IDs, entity IDs, packet IDs, or config keys. Old P++ worlds remain inert and are left to Postea as currently documented. If script compatibility matters, an optional `antenna` type alias can be added later, but it should not be assumed. Follow the existing cleanroom rules: P++ is GPLv2 behavior-only reference; Plethora is MIT behavior-only reference; no copied code/assets.

---

# Questions I need answered before implementation

1. **Endpoint:** Is the recommended tile-based `neural_link` block plus interface/link item acceptable for v1, with a blockless per-computer API as a later phase? Or is blockless/computer-bound control a hard requirement from day one?
2. **Player hosts:** Should scripts ever be able to control another player? If yes, is that strictly permission-card/consent-gated and default-off? For self-control, should the player need an explicit opt-in toggle/card before a script can move or use actions on their own body?
3. **Mob hosts:** Which mobs are valid targets by default: owner-tamed/owner-created only, any mob with config opt-in, or all mobs? Should a mob's interface be owner-locked so no other player can open it?
4. **Budget model:** Do you want P++-style action counts, Plethora-style regenerating energy, or both (lease budget plus energy)? Confirm reads should be free and mutations charged, with no unlimited setting.
5. **Nano/swarm presentation:** Should the swarm projectile and dispenser behavior survive as a cosmetic/delivery mechanic, or should acquisition be direct binding only? Do we need any P++ Lua/type compatibility alias (`antenna`), or is clean breakage accepted?
6. **Dangerous actions:** Which actions are allowed by default versus opt-in only: `disableAI`, `explode`, `teleport`, `shoot`, `propel`, `hurt`/`heal`, `use`/`swing`, PvP damage? Confirm `java.awt.Robot`, key/mouse injection, and chat spoofing are permanently excluded (or only revisited as a separate audited feature).
7. **Module scope:** Do you want lightweight module items/slots in v1 (for example kinetic core vs advanced actions vs nano targeting), or a single fixed kinetic feature set gated only by config first?
8. **Branch timing (historical):** resolved by merging glasses and neural work into `main`.
