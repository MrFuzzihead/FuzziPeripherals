# Kinetic Augment and Neural Modules Implementation Plan

Status: **K0 implementation and manual validation complete; K1 implementation complete
(automated validation passed; manual validation pending on computer 34).** K2-K4 remain
planned/deferred, and the remaining open decisions in §7 are preserved. This is the phase-2 plan for
[`NEURAL-INTERFACE-IMPLEMENTATION-PLAN.md`](NEURAL-INTERFACE-IMPLEMENTATION-PLAN.md) and builds on
the scope and exclusions in [`KINETIC-AUGMENT-DELTA.md`](KINETIC-AUGMENT-DELTA.md).

The neural-interface v1 foundation (N1-N5) is complete: the item-hosted `NeuralComputer`, owner-scoped
terminal, glasses link and stable `neural`/`glasses` Lua APIs. K0 adds the internal module seam,
bounded item-NBT module storage and `neural` module-discovery methods. K1 registers the built-in
config-gated player-host kinetic module and its five safe self-control actions. K1 still ships no
physical module items/GUI, Neural Rack hardware, peripheral bridges or mob/advanced kinetic
actions. This plan covers how augment modules (kinetic first) attach to that host, how physical
module items are installed and removed, how module data is stored, and how existing ComputerCraft
peripherals fit in through a neural Peripheral Bay / Neural Rack module.

## 1. Locked decisions

| Area | Decision |
|---|---|
| Primary attachment model | **Option 4 - stable `neural` API plus typed module objects.** Kinetic and future augment capabilities attach as modules exposed through `neural`, not as CC side peripherals or per-module global APIs. |
| Long-term shape | **Option 7 - hybrid.** The stable module object surface remains primary. Peripheral-shaped modules may later also provide an `IPeripheral` and optionally occupy a CC side. |
| Global Lua APIs | Keep **`neural` and `glasses` only**. Do not add per-module global APIs such as `kinetic` or `scanner`. |
| Kinetic attachment | Kinetic is the first registered module, exposed as a fixed-method Lua object from `neural.getModule("fuzziperipherals:kinetic")`. Kinetic does **not** expose a CC side peripheral or a global API. |
| Existing CC peripherals | Existing peripherals such as ender/wireless modems and sensors must be usable with the neural interface. Expose them through a **Neural Rack / Peripheral Bay** neural module that owns bounded peripheral hardware slots and recreates the explicit opt-in, detached-handle `list`/`wrap` surface in [`PERIPHERAL-RACK.md`](PERIPHERAL-RACK.md). This is **not part of K0**, but is high priority in K2. |
| Neural Rack shape | Add one neural module, working ID `fuzziperipherals:peripheral_bay`, as the pseudo-peripheral rack. Modem, sensor and environment-sensor hardware are peripheral entries inside that bay, not separate neural modules. A dedicated chip-style bridge module can be added later without changing the bay contract. |
| Peripheral item shape | Still defer whether peripheral hardware uses chip/item variants or existing block items inserted into the Neural Rack. Do not make monitors, printers or other display/live-block/GUI peripherals wearable candidates. |
| Module installation | Installation and removal are player/container actions only, never Lua actions. Module items are stored as bounded physical stacks in the neural interface item's NBT; removal returns the exact module stack. Only the owner may modify the item. |
| Module storage | Store installed physical module entries (module ID, optional module item stack, bounded per-module data) in the neural item's `fuzziperipherals_neural.modules` NBT compound. The item, not the CC computer save directory, is the source of truth. |
| Host scope | **Player hosts first.** Keep module context host-neutral so mob hosts can be added later without changing the Lua contract or storage schema. |
| Kinetic safety model | Owner/worn/host checks on every action, bounded action budget/cooldowns, safe player self-actions first, config-gated advanced actions, deterministic cleanup. K1 uses user-approved automatic self-permission for the actively worn owner (no Lua attach/lease/release call); controlling other players or mobs remains explicitly permissioned and deferred. Follow the exclusions in `KINETIC-AUGMENT-DELTA.md`. |

## 2. Attachment options considered

| Option | Description | Pros | Cons | Verdict |
|---|---|---|---|---|
| 1 | Modules as CC side peripherals via `ServerComputer.setPeripheral(side, IPeripheral)` | Standard `peripheral.isPresent/getType/getMethods/call`; existing CC/adaptor peripherals work | Only six fixed sides; side names are spatial and meaningless on a worn item; awkward kinetic calls such as `peripheral.call("left", "walk")`; arbitrary slot-to-side mapping; replacement churn | Useful only for actual peripheral-shaped modules, not kinetic |
| 2 | One aggregated side peripheral (for example `neuralInterface` on `back`) with every module's methods merged | Standard peripheral lookup; familiar Plethora-style precedent | Dynamic method list changes on module add/remove; `IPeripheral.equals`/method-array churn; collisions and priority rules; stale handles; hard to document/version | Rejected |
| 3 | One global Lua API per module via `addAPI` (`kinetic`, `scanner`) | Ergonomic `kinetic.walk()`; native `ILuaAPI`; fixed methods per API | Pollutes global namespace and risks mod collisions; computer API list is fixed at startup, so module changes need reboot/recreate; does not scale to addon IDs | Rejected for now |
| 4 | Stable `neural` API plus typed module objects (`listModules`, `hasModule`, `getModule`) | One stable API; no six-side limit; no peripheral attach/detach churn; typed fixed method surfaces; clear permissions/versioning; stale handles fail cleanly; fits adapter engine and reserved NBT | Not visible through `peripheral.*`; needs object lifetime/stale-handle rules and module schema limits | **Primary target** |
| 5 | Generic command dispatcher such as `neural.call("kinetic", "walk", ...)` | Tiny stable API; simple serialization | Stringly typed; weak errors and argument validation; poor discovery/documentation; every module parses its own arguments | Internal fallback only, not public API |
| 6 | Dynamic methods directly on the `neural` host adapter | Direct `neural.walk()` calls; reuses adapter engine | `AdapterRegistry` is class-keyed and composed once; instances cannot safely have different method lists; conflicts with fixed `NeuralHostAdapter`; `equals` churn and collisions | Rejected |
| 7 | Hybrid: typed module objects plus optional `IPeripheral` capability per module | Best of both; kinetic stays a typed augment object; genuine CC peripherals can expose standard peripheral access later; no change to `neural.getModule` | Two surfaces to document and test; side assignment/replacement rules needed | **Long-term stretch target** |

## 3. Primary module architecture (Option 4)

### 3.1 Stable `neural` API

Preserve the existing host methods on `neural` (`getComputerId`, `getHostId`, `getOwner`, `getOwnerId`,
`getLabel`, `setLabel`, `isWorn`, `isBoundToGlasses`, `getBoundGlassesTerminal`,
`getCapabilities`). Add module discovery without dynamic method lists:

| Method | Returns | Behavior |
|---|---|---|
| `listModules()` | table/array | Stable IDs of modules currently installed, enabled and valid for this host. Bounded and ordered deterministically. |
| `hasModule(id)` | boolean | Whether the exact module ID is installed, enabled and valid. |
| `getModule(id)` | Lua object or `nil` | Returns a typed module object with a fixed method list. Unknown, disabled or unsupported modules return `nil`. |

Module IDs are namespaced stable strings such as `fuzziperipherals:kinetic`. Scripts access kinetic as:

```lua
local kinetic = neural.getModule("fuzziperipherals:kinetic")
if kinetic then
    kinetic.walk(0, 0, 1, 0.5)
end
```

`getCapabilities()` may report module capability groups and module IDs, but it does not replace
`listModules`/`hasModule`/`getModule`. In K0, `getCapabilities().modules` reports `true`; unknown,
disabled, unsupported or malformed module IDs return `false` from `hasModule` and `nil` from
`getModule`.

### 3.2 Typed module objects

- Each registered module type provides a context backed by the active neural host, owner/player,
  world, computer and bounded module data.
- A module object exposes only that module's fixed method list and any fixed helper methods such as
  `getType()` or `getCapabilities()`. Methods are adapter-backed where practical, matching the
  existing adapter pattern.
- Installing or removing another module never changes an existing module object's method list.
- Module presence is checked through `neural` rather than by mutating the host adapter or a CC
  peripheral's methods.
- If a module is removed, disabled, its owning item is unworn, or the host/owner invalidates, any
  previously returned module object becomes stale. Calls on a stale handle raise a clear
  `LuaException` and must not execute actions or retain host/player/item references.
- Recreating the module object after reinstallation gives a fresh valid handle with the same
  stable module ID.

### 3.3 Module registry and context

Introduce a lightweight internal neural module seam, not Plethora's capability/ASM/context/cost
framework:

- A registry keyed by stable module ID with a validator for item/config/allowlist eligibility.
- A host-neutral module context exposing the active host/owner/world/computer handle and bounded
  per-module data access.
- Explicit lifecycle hooks for module activation, invalidation on removal/unwear/death/logout/
  dimension change/server stop, and data persistence only when changed.
- Module method registration through existing adapter/object patterns; no per-instance dynamic
  method composition on `NeuralHostAdapter`. K0 implements this seam internally as
  `NeuralModuleRegistry`, `NeuralModuleDefinition`, `NeuralModuleContext`,
  `NeuralModuleLifecycle`, `NeuralModuleInvalidationReason` and adapter-backed fixed-method
  `NeuralModuleHandle` objects; none of these are a stable addon API.
- Config gates for module allow/deny lists, maximum installed modules, per-module data limits and
  future advanced kinetic capabilities. K0 registers `[neural] maxModules` (default 5, range 1-32),
  `maxModuleDataBytes` (default 4096, range 256-65536), `moduleAllowlist` (default empty: allow all
  registered modules; nonempty exact IDs only) and `moduleDenylist` (default empty; always wins).

### 3.4 Module storage

The neural item owns module state in `fuzziperipherals_neural.modules`, and item NBT is the sole
source of truth. Because modules will be physical item stacks, the K0 schema reserves the item payload
rather than storing only module IDs. K0 schema (locked):

```text
fuzziperipherals_neural:
  modules:
    schema: 1
    slots:
      - id: "fuzziperipherals:kinetic"
        stack: { ...optional installation item stack NBT... }
        data: { ...optional bounded module data... }
      - ...
```

Rules:

- `schema` versions the module container; unknown newer schemas are treated as inert rather than
  guessed at.
- `slots` is a bounded ordered list of at most `neuralMaxModules` entries. An entry must have a
  stable module ID and may carry an installation item stack and/or bounded module data.
- K0 test modules and early config-gated modules may omit `stack`; physical module items in K2
  populate it. A physical installation entry must match the registered ID for its item stack.
- Enforce a maximum installed module count (`neuralMaxModules`, default 5, range 1-32), maximum
  module ID length (64 characters), and maximum serialized data per module (`neuralMaxModuleDataBytes`,
  default 4096 bytes, range 256-65536). Module IDs are exact stable namespaced strings; blank,
  malformed, whitespace/control-character and duplicate entries are rejected.
- Reject null/empty/duplicate IDs, duplicate module item IDs where uniqueness is required, and
  malformed/oversized data without mutating existing valid entries. Unknown/unsupported newer schema
  containers are treated as inert and preserved.
- Removing a module prunes its entry, data and item reference in one atomic item-NBT update. Disabled
  or missing modules remain inert and cannot execute; K0 preserves their stored NBT entries inertly
  and leaves whether to prune on load to K2.
- Module entries survive unwearing, item drops, world restart and CC computer recreation because
  they live in item NBT, not `ServerComputer` state. The installed item stack remains the payload
  returned on removal, including its own NBT.
- Never copy modules from another item automatically. Duplicate/ambiguous neural item identity
  rules from the neural plan still apply first.
- Do not create a second module inventory elsewhere. When K2 adds physical installation, it writes
  this same schema rather than maintaining parallel ID and slot stores.

### 3.5 Adding and removing modules

Module installation is a hardware/player action, not a Lua action. Do not expose
`neural.installModule` or any script-driven item transfer.

- The owner opens a bounded **Neural Module Bay** container/GUI for the neural interface item and sees
  its top-level module slots.
- Module slots accept only registered module items. Inserting a module atomically moves the item stack
  from the player inventory into the neural item entry.
- Removing a module returns the exact stored item stack, preserving its NBT, and prunes its entry and
  data. If the player has no inventory space, reject removal rather than deleting the item.
- Only the owning player may modify module slots on that neural item; other players cannot remove
  modules from someone else's worn or carried interface. Server-side validation is authoritative.
- Invalid, unknown, disabled, oversized, non-module or duplicate entries are rejected without
  mutating existing valid entries.
- Module changes are applied on the server thread to the live host snapshot. The computer does not
  need to reboot.
- Removed/disabled modules immediately invalidate their typed Lua handles. Existing handles throw a
  clear `LuaException` on the next call; they must not keep host/player/item references alive.
- Removal synchronously triggers module cleanup. Kinetic releases leases/control state and restores
  affected AI/navigation state; removing the Neural Rack invalidates all of its wrapped peripheral
  handles and detaches contained peripherals.
- New `neural.listModules`/`hasModule`/`getModule` queries reflect the updated snapshot without
  changing any existing module object's method list.
- Errors during insertion/removal roll back both sides of the transfer; no item duplication or loss.

### 3.6 Neural Rack / Peripheral Bay

The pseudo-peripheral rack is a **neural module**, not a hidden host feature and not a CC peripheral
itself. Working ID: `fuzziperipherals:peripheral_bay`.

- It occupies one top-level neural module slot and owns a separate bounded list of peripheral
  hardware slots (`neuralRackSlots`, proposed range 1-6, default 3 matching the rack's configurable
  capacity pattern).
- Modem, sensor and environment-sensor hardware are peripheral entries inside the bay; they are not
  separate neural modules. This avoids creating one neural module type per supported ComputerCraft
  peripheral.
- Through `neural.getModule("fuzziperipherals:peripheral_bay")`, scripts get a rack-style surface:
  - `list()` returns bounded peripheral entries with index, peripheral type and display name.
  - `wrap(indexOrType)` returns a Lua wrapper object for the selected peripheral.
- The bay reuses the explicit opt-in `RackModules`/Peripheral Rack registry semantics where safe:
  no generic inventory/fluid/machine adapter fallback, detached handles save tile NBT where
  applicable, attach is deduplicated per computer, wrappers go stale on removal, and contained
  modules tick only while the bay is installed and the neural host is active.
- Removing the bay module or removing a contained peripheral invalidates all affected wrappers.
  Unwearing the neural interface deactivates wrappers and ticking until worn again.
- The bay covers existing detached-safe peripherals first: debug peripheral, sensor, environment
  sensor, player interface and wireless/ender modems, subject to the item-shape decision below.
- A dedicated chip-style bridge module for one specific peripheral can be added later using the same
  core peripheral registration; the generic bay remains the primary path.

## 4. Peripheral strategy and hybrid stretch

The primary target keeps typed neural modules and the Neural Rack's rack-style wrappers. Option 7
adds optional standard CC peripheral exposure later without changing the primary contract.

### 4.1 Desired behavior

- Existing peripherals such as ender/wireless modems and sensors should be usable from a worn neural
  interface through the Neural Rack.
- An ender modem is expected to be required for a neural augment to communicate beyond its local
  host; sensors and similar detached-safe peripherals are also sensible neural hardware.
- Recreate the useful surface from [`PERIPHERAL-RACK.md`](PERIPHERAL-RACK.md):
  - explicit opt-in registry; no generic fallback that turns every inventory/fluid/machine adapter
    into a neural peripheral;
  - detached-safe handle with saved tile NBT where applicable;
  - `list`-style enumeration and `wrap`-style Lua object access;
  - attach deduplication per computer;
  - stale wrapper handles after removal;
  - deterministic cleanup on unwear/removal/server stop;
  - optional ticking only while active.
- Monitors, printers, computers, turtles, wired modems, disk drives, redstone relays, speakers, chat
  boxes and other display/live-block/GUI/network-dependent peripherals are not initial wearable
  candidates, matching the rack exclusions unless deliberately redesigned.

### 4.2 Exposure and item shape

Deferred decisions for the Neural Rack hardware:

1. **Item shape:** dedicated tiny chip/item variants for modem/sensor functionality versus allowing
   existing block items to be inserted into the Neural Rack. Item variants fit the wearable fiction
   but require recipes, textures, models and bridging; block insertion is easier but reads poorly
   (“a block in my brain”). This should be decided before K2 rack implementation.
2. **Hybrid CC sides:** under Option 7, a peripheral entry may optionally provide a stable
   `IPeripheral`, mapped to one of CC's six fixed sides. The rack-style `list`/`wrap` surface remains
   available and primary.
3. **Side mapping:** if CC sides are used, each side holds at most one peripheral, mapping is fixed
   and documented, and dynamic aggregated method lists are not allowed.
4. **Kinetic separation:** kinetic never becomes a side peripheral. Peripheral hardware is additive
   to the Neural Rack and is not the kinetic attachment mechanism.

None of this is required for K0 or for the first kinetic runtime slice.

## 5. Kinetic module scope

Kinetic is the first module registered through the new seam, using a typed module object and the
stable `fuzziperipherals:kinetic` ID.

Initial contract principles from `KINETIC-AUGMENT-DELTA.md`:

1. **Player hosts first.** Mob navigation/targeting controls are a later host extension using the
   same module context and lease model.
2. **Permission and active self state.** The owner must match the neural host owner; control
   requires an active worn host. K1 automatically authorizes the owner/wearer for safe self-control
   actions while the module is enabled and allowed, with no explicit Lua attach/lease/release step.
   Controlling other players or mobs remains explicitly permissioned and deferred to K3.
3. **Bounded action budget/cooldowns.** Every kinetic action consumes a bounded budget or cooldown
   and is rate-limited. Invalid/stale/unauthorized calls fail without consuming other state or
   affecting entities.
4. **Safe actions first.** Start with the safe baseline (`disableAI`, `enableAI`, `walk`, `launch`,
   `look`, `swing`, `use`) subject to host-capability validation and config gating.
5. **Advanced actions deferred and opt-in.** `teleport`, `explode`, `shoot`, `setTarget`,
   navigation overrides and any remote input/chat features require explicit config, permissions and
   audit/rate limits. Blind chat/whisper/key injection is excluded by default.
6. **Deterministic cleanup.** Clear leases/control state on unwear, death, logout, dimension change,
   module removal, config disable and server stop; restore AI/navigation state where applicable.
7. **No infection/swarm projectile port.** Keep P++ concepts as design requirements only; do not
   port mixins, arbitrary extended-properties storage or infection mechanics.

## 6. Milestones

### K0 - Module seam and storage (✅ implementation and manual validation complete)

Scope:
- Add the internal module registry and host-neutral module context contract.
- Add bounded `modules` NBT schema with slot entries, optional installation stack/data payload,
  validation, persistence and prune-on-removal.
- Extend `neural` with `listModules`, `hasModule`, `getModule` and typed stale-safe module objects.
- Add unit/game tests for schema bounds, malformed/duplicate IDs, stale handles, unwear/restart
  persistence, config gating and absent module behavior.
- Keep kinetic actions, physical module items/GUI, Neural Rack hardware and peripheral bridging out of
  K0.

Implemented K0 details:
- Internal seam: `NeuralModuleRegistry`/`NeuralModuleDefinition`/`NeuralModuleContext`/`NeuralModuleLifecycle`/
  `NeuralModuleInvalidationReason`, adapter-backed fixed-method `NeuralModuleHandle`, and
  `NeuralModuleStorage` for the `fuzziperipherals_neural.modules` schema-1 container. Host contexts
  expose the active host, owner identity, world, computer, module ID and bounded module data.
- Stable Lua API additions on `neural`: `listModules()` returns the deterministic slot-order ID
  array/table; `hasModule(id)` returns a boolean for the exact ID; `getModule(id)` returns the typed
  fixed-method object or `nil`. All existing host methods are preserved, only `neural` and `glasses`
  remain global APIs, and `getCapabilities().modules` is `true`.
- Unknown/disabled/unsupported modules return `false`/`nil`. Stale handles throw a clear
  `LuaException` after removal, unwear, config disable, owner change, dimension change, duplicate
  identity, logout, death, world unload or server stop; reinstallation yields a fresh handle.
- Deterministic cleanup runs through unwear, owner transitions, death, logout, dimension change,
  duplicate/config disable and server stop. Storage rejects excess entries, malformed/duplicate IDs
  and oversized data atomically without mutating valid entries; unknown newer schemas stay inert and
  are preserved.
- Config keys/defaults are in §3.3 and documented in [`CONFIG.md`](CONFIG.md). No physical module
  items/GUI, Neural Rack hardware, peripheral bridging or kinetic actions are included.
- Automated validation: `./gradlew check` passed (1546 unit tests plus coverage, checkstyle,
  spotless and docs verification); `./gradlew gameTestServer` passed (2226/2226 checks, including
  the K0 game coverage in `NeuralModuleChecks`); `./gradlew runServer25 -PsmokeTest` passed with
  `FUZZIPERIPHERALS_SMOKE_TEST_OK`. K0 unit coverage includes storage bounds/schema/malformed data,
  registry allow/deny precedence, runtime activation/lifecycle/stale handles, data persistence and
  adapter method metadata.
- Manual validation complete on neural computer 34: `/fuzzip/examples/neural_modules.lua`
  (source `examples/neural_modules.lua`) reported `K0_NEURAL_MODULES_OK modules=0`; in K0 no modules
  were registered, unknown `hasModule("fuzziperipherals:k0_missing")` was `false`, unknown
  `getModule(...)` was `nil`, and existing host methods still worked. See
  [`MANUAL-TESTING.md`](MANUAL-TESTING.md).

Acceptance: a test module can be registered, listed, retrieved and invoked through `neural`, then
cleanly invalidated on removal/unwear without touching CC side peripherals or dynamic adapter
methods.

### K1 - Kinetic player-host runtime (✅ implementation complete; automated validation passed; manual validation pending on computer 34)

Scope delivered:
- Register the built-in config-gated module ID `fuzziperipherals:kinetic` through the K0 seam. It
  activates from the built-in config gate without an NBT installation slot and never rewrites item
  NBT; it is available through `neural.listModules`/`hasModule`/`getModule` only when enabled,
  allowed and supported on an active player host. No new global Lua API is added.
- Implement the user-approved self-permission model: wearing an active neural interface with kinetic
  enabled and allowed automatically authorizes the owner/wearer for safe self-control actions, with
  no explicit Lua attach, lease or release call for self. Owner, worn and host checks are always
  enforced on every call. Controlling other players or mobs remains explicitly permissioned and
  deferred to K3.
- Expose five fixed typed module methods on the object returned by
  `neural.getModule("fuzziperipherals:kinetic")`:

| Method | Behavior |
|---|---|
| `look(yaw, pitch)` | Requires finite numbers, normalizes `yaw` to `[-180, 180)`, bounds `pitch` by `kineticLookMaxPitch`, updates the wearer's rotation and syncs the client rotation when connected. |
| `launch(yaw, pitch, power)` | Requires finite numbers, bounds pitch and `power` from 0 to `kineticLaunchMaxPower`, adds a bounded directional velocity impulse with vertical scale 0.5, sets `velocityChanged`, and resets fall distance on upward impulses. |
| `swing()` | Plays the wearer's arm/item swing animation only (server tracker broadcast plus owner-only S2C animation feedback to the local client); does not attack or dig. |
| `use(duration)` | Requires an integer duration from 1 to `kineticUseMaxDuration`; returns `false` with an empty hand; starts bounded item use on the held item and sends owner-only S2C feedback so the local client shows the item-use animation/pose without block or entity interaction. |
| `walk(x, y, z, speed)` | Horizontal only in K1 (`y` must be 0); checks finite numbers, per-axis `x`/`z` range and vector magnitude against `kineticWalkRange`, nonzero direction, and `speed` from 0.1 to `kineticWalkMaxSpeed`; applies a bounded horizontal velocity nudge, never a teleport. |

- Config keys under `[neural]` (all documented in [`CONFIG.md`](CONFIG.md)):
  `kineticEnabled=false` (opt-in master gate), `kineticMaxActionsPerSecond=4` (1-20),
  `kineticActionCooldownTicks=2` (0-40), `kineticLookMaxPitch=90` (10-90 degrees),
  `kineticLaunchMaxPower=1.0` (0.1-4.0), `kineticWalkRange=8.0` (1.0-32.0),
  `kineticWalkMaxSpeed=1.0` (0.1-4.0) and `kineticUseMaxDuration=200` (1-1200).
- Action budget: at most `kineticMaxActionsPerSecond` successful actions in a 20-tick window plus
  `kineticActionCooldownTicks` spacing between successful actions. Strict argument validation and
  authorization run before consuming budget, so rejected calls mutate nothing and consume nothing.
  Lifecycle invalidation (removal, unwear, config disable, owner change, dimension change, death,
  logout, world unload, server stop and other K0 invalidation paths) clears counters/use state and
  stops module-started matching item use (with client stop-use feedback); stale handles throw
  `LuaException` through the K0 seam.
- Excluded from K1: physical module items/GUI, Neural Rack hardware, peripheral bridges, mob hosts,
  `disableAI`/`enableAI`, and advanced kinetic actions (`teleport`, `explode`, `shoot`, `setTarget`,
  remote input or chat).
- Validation: `./gradlew check` passes (1566 unit tests, coverage, checkstyle, spotless, docs
  verification), including `KineticModuleTest` (registration/idempotence, built-in activation without
  NBT slots or rewrites, allow/deny/live config gating, implicit self actions,
  unauthorized/inactive/invalid rejection without effects, every action's validation and effect,
  budget/cooldown accounting, stale handles/lifecycle cleanup, adapter metadata and strict argument
  coercion) and kinetic defaults/range/round-trip checks in `NeuralConfigTest`.
  `./gradlew gameTestServer` passes 2277/2277 checks including 49 K1 checks and example packaging;
  `./gradlew runServer25 -PsmokeTest` passes with `FUZZIPERIPHERALS_SMOKE_TEST_OK`. Manual validation
  pending on computer 34 uses `/fuzzip/examples/neural_kinetic.lua` (commands `status`, `selftest`,
  `look <yaw> <pitch>`, `launch <yaw> <pitch> <power>`, `swing`, `use <duration>`,
  `walk <x> <y> <z> <speed>`; requires `[neural] kineticEnabled=true`). See
  [`MANUAL-TESTING.md`](MANUAL-TESTING.md).

### K2 - Physical module installation and Neural Rack (high priority)

This milestone combines the physical module UX with the Neural Rack because the bay needs the same
module-item installation path as kinetic.

- Implement the owner-only Neural Module Bay container/GUI and physical module item stacks in the
  bounded `modules` slots.
- Add atomic insert/remove, exact-stack return, inventory-full rejection, server-side validation,
  tooltip/tab/recipe coverage and persistence tests.
- Add the `fuzziperipherals:peripheral_bay` neural module with bounded hardware slots and rack-style
  `list`/`wrap` methods.
- Reuse the explicit opt-in peripheral registration and detached-handle/NBT/stale-wrapper semantics
  from Peripheral Rack. Support the existing detached-safe set first: debug peripheral, sensor,
  environment sensor, player interface and wireless/ender modems.
- Ensure module removal synchronously cleans up active module state/wrappers without reboot.
- Resolve the peripheral hardware item-shape decision (chip variants versus block-item insertion)
  before implementing the bay's accepted items.

### K3 - Kinetic expansion and mob hosts

- Add additional safe actions and config-gated advanced actions with permissions, cooldowns and
  audit behavior.
- Extend the host-neutral module context to mob hosts once the player contract is stable.
- Cover AI/navigation restoration and host-change cleanup.

### K4 - Hybrid CC peripheral exposure (stretch)

- Optionally expose a Neural Rack peripheral entry or bridge module as a stable `IPeripheral` on a
  fixed CC side; never aggregate dynamic module methods onto one peripheral.
- Add dedicated chip-style bridge modules if they provide clear UX over the generic bay.
- Keep all peripheral support out of K0 and independent of the kinetic Lua contract.

## 7. Open decisions for later phases

- Kinetic safe/advanced action list: K1 locked the five safe player actions (`look`, `launch`,
  `swing`, `use`, `walk`), numeric ranges, budget/cooldown defaults and server config keys in §5 and
  `CONFIG.md`. Advanced actions (`teleport`, `explode`, `shoot`, `setTarget`, remote input/chat) and
  mob/explicit cross-entity controls remain deferred to K3.
- Kinetic attachment: resolved for K1 as a built-in config-gated module (`kineticEnabled=false`) with
  automatic self-permission for the active worn owner. Whether kinetic later ships as a physical
  module item, module-slot/GUI entry or remains config-gated alongside K2 items is deferred to K2.
- Exact player UX for opening the Neural Module Bay container while the neural interface is held or
  worn.
- Neural Rack peripheral hardware item shape: tiny item/chip variants versus existing block-item
  insertion.
- Whether disabled/missing module data is preserved inertly or pruned on load. (K0 preserves stored
  entries inertly.)
- Exact config defaults for `neuralRackSlots` (K0 locked the other module config defaults:
  `neuralMaxModules=5`, `neuralMaxModuleDataBytes=4096`, empty allowlist/denylist with denylist
  precedence; K1 locked the eight kinetic keys listed in §5).

## 8. References

- [`NEURAL-INTERFACE-IMPLEMENTATION-PLAN.md`](NEURAL-INTERFACE-IMPLEMENTATION-PLAN.md) - v1 neural
  interface contract and deferred phase-2 boundary.
- [`KINETIC-AUGMENT-DELTA.md`](KINETIC-AUGMENT-DELTA.md) - kinetic baseline, P++ concepts, safety
  exclusions.
- [`PERIPHERAL-RACK.md`](PERIPHERAL-RACK.md) - explicit module registry, detached storage,
  `list`/`wrap`, stale wrapper and exclusion precedent.
