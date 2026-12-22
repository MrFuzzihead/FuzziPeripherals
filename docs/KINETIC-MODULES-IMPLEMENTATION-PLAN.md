# Neural Control Chip and Neural Modules Implementation Plan

Status: **K0 and K1 implementation and manual validation complete; K2 implementation complete
(automated validation covered; manual validation pending on computer 34); K3 implementation
complete (automated validation covered; manual validation pending on computer 34); K4 implementation
complete (automated validation covered; manual validation pending on computer 34); K5a deferred
interaction implementation complete on `feature/neural-modules-k5a` (automated validation covered;
manual validation pending on computer 34); K5b AI/host-control expansion implementation complete on
`feature/neural-modules-k5b` (automated validation covered; manual validation pending on computer
34); K7 exclusive owner-only remote Neural Links implementation complete on
`feature/neural-remote-links` (automated validation covered: 1,733 unit tests, 2,451/2,451 game
checks and smoke test passed; manual validation pending on computer 34).** K6 (external-mod capability seam) is **hard-deferred and not planned**; hybrid CC exposure
and other K8/later milestones remain deferred, and remaining open decisions in §7 are preserved.
This is the phase-2 plan for
[`NEURAL-INTERFACE-IMPLEMENTATION-PLAN.md`](NEURAL-INTERFACE-IMPLEMENTATION-PLAN.md) and builds on
the scope and exclusions in [`KINETIC-AUGMENT-DELTA.md`](KINETIC-AUGMENT-DELTA.md).

The neural-interface v1 foundation (N1-N5) is complete: the item-hosted `NeuralComputer`, owner-scoped
terminal, glasses link and stable `neural`/`glasses` Lua APIs. K0 adds the internal module seam,
bounded item-NBT module storage and `neural` module-discovery methods. K1 adds the config-gated
player-host neural control module and its five safe self-control actions. K2 adds physical module items
(`neural_control_chip` and `peripheral_bay`), the owner-only Neural Module Bay GUI, the physical Neural Control
Chip requirement for neural control, and the Peripheral Bay module with bounded hardware storage and a
fixed `list`/`wrap` surface. K3 adds persistent custom per-entity mob neural slots, owner-bound
mob host lifecycle, the debug-only connector terminal opener, the 17-method neural control surface with
config-gated advanced actions and runtime-only AI/navigation cleanup. K4 flips the K3
advanced gates to opt-out defaults and add real `swing`/`use` world interaction; K5a adds block
digging and mob `use`, K5b adds the AI/host-control expansion, K7 adds exclusive owner-only remote
Neural Links from a worn player controller module to paired mob host endpoints (multi-host list/
unpair GUI and remote mob terminal without the debug connector or post-pair range limit), the K6
external-mod capability seam is hard-deferred, while hybrid CC side-peripheral exposure moves to
K8/later. This plan covers how augment modules (neural control first) attach to that host, how
physical module items are installed and removed, how module data is stored, and how existing
ComputerCraft peripherals fit in through a neural Peripheral Bay / Neural Rack module.

## 1. Locked decisions

| Area | Decision |
|---|---|
| Primary attachment model | **Option 4 - stable `neural` API plus typed module objects.** Neural Control and future augment capabilities attach as modules exposed through `neural`, not as CC side peripherals or per-module global APIs. |
| Long-term shape | **Option 7 - hybrid.** The stable module object surface remains primary. Peripheral-shaped modules may later also provide an `IPeripheral` and optionally occupy a CC side. |
| Global Lua APIs | Keep **`neural` and `glasses` only**. Do not add per-module global APIs such as `neural control` or `scanner`. |
| Neural Control attachment | Neural Control is the first registered module, exposed as a fixed-method Lua object from `neural.getModule("fuzziperipherals:neural_control")`. Neural Control does not expose a CC side peripheral or a global API. K2 requires the physical Neural Control Chip item in a stored module slot, with `[neural] controlEnabled` as the opt-out master gate (default true). |
| Existing CC peripherals | Existing peripherals such as ender/wireless modems and sensors must be usable with the neural interface. Expose them through a **Neural Rack / Peripheral Bay** neural module that owns bounded peripheral hardware slots and recreates the explicit opt-in, detached-handle `list`/`wrap` surface in [`PERIPHERAL-RACK.md`](PERIPHERAL-RACK.md). This is **not part of K0**, but is high priority in K2. |
| Neural Rack shape | Add one neural module, stable ID `fuzziperipherals:peripheral_bay`, as the pseudo-peripheral rack. Modem, sensor and environment-sensor hardware are peripheral entries inside that bay, not separate neural modules. The bay is installed as the physical `peripheral_bay` module item. A dedicated chip-style bridge module can be added later without changing the bay contract. |
| Peripheral item shape | Resolved in K2: existing block items explicitly registered in `RackModules` are inserted into the physical Peripheral Bay module item; no chip/item variants in K2. Monitors, printers, computers, turtles, wired modems, disk drives and other unregistered/live-block/GUI peripherals are rejected. |
| Module installation | Installation and removal are player/container actions only, never Lua actions. The owner opens the bounded Neural Module Bay GUI by right-clicking while holding a claimed owned Neural Interface (sneak-right-click retains glasses pairing). Module items are stored as bounded physical stacks in the neural interface item's NBT; removal returns the exact module stack. Only the owner may modify the item. |
| Module storage | Store installed physical module entries (module ID, optional module item stack, bounded per-module data) in the neural item's `fuzziperipherals_neural.modules` NBT compound. The item, not the CC computer save directory, is the source of truth. |
| Host scope | **Player hosts in K1/K2; non-player entity hosts in K3 (implemented).** Keep the module context host-neutral. K3 attaches the same Neural Interface item to any non-player entity through a custom persisted host slot and validates per-entity capabilities. |
| Mob host attachment and access | K3 implements a custom per-entity neural slot (not the head armor slot), rendered on the head where the entity has one. The interface owner is the implicit controller; owner-bound single-host binding replaces permission cards/leases for K3. The temporary `neural_debug_connector` item remains debug-only local terminal access (8 blocks, connector held, GUI id 53). K7 adds owner-only remote mob terminal access through physical `fuzziperipherals:neural_link` modules installed on both the worn player controller and the mob endpoint, with no debug connector or post-pair range limit; sharing grants, cross-player access and player-to-player remote access remain deferred. |
| Neural Control safety model | Owner/worn/host checks on every action, bounded action budget/cooldowns, safe player and mob actions first, config-gated advanced actions, deterministic cleanup. K1/K2 use user-approved automatic self-permission for the actively worn owner; K3 implements implicit self-permission for the owner of an attached mob host (no Lua attach/lease/release call). Cross-player control remains deferred. Follow the exclusions in `KINETIC-AUGMENT-DELTA.md`. |

## 2. Attachment options considered

| Option | Description | Pros | Cons | Verdict |
|---|---|---|---|---|
| 1 | Modules as CC side peripherals via `ServerComputer.setPeripheral(side, IPeripheral)` | Standard `peripheral.isPresent/getType/getMethods/call`; existing CC/adaptor peripherals work | Only six fixed sides; side names are spatial and meaningless on a worn item; awkward neural control calls such as `peripheral.call("left", "walk")`; arbitrary slot-to-side mapping; replacement churn | Useful only for actual peripheral-shaped modules, not neural control |
| 2 | One aggregated side peripheral (for example `neuralInterface` on `back`) with every module's methods merged | Standard peripheral lookup; familiar Plethora-style precedent | Dynamic method list changes on module add/remove; `IPeripheral.equals`/method-array churn; collisions and priority rules; stale handles; hard to document/version | Rejected |
| 3 | One global Lua API per module via `addAPI` (`neural control`, `scanner`) | Ergonomic `neural control.walk()`; native `ILuaAPI`; fixed methods per API | Pollutes global namespace and risks mod collisions; computer API list is fixed at startup, so module changes need reboot/recreate; does not scale to addon IDs | Rejected for now |
| 4 | Stable `neural` API plus typed module objects (`listModules`, `hasModule`, `getModule`) | One stable API; no six-side limit; no peripheral attach/detach churn; typed fixed method surfaces; clear permissions/versioning; stale handles fail cleanly; fits adapter engine and reserved NBT | Not visible through `peripheral.*`; needs object lifetime/stale-handle rules and module schema limits | **Primary target** |
| 5 | Generic command dispatcher such as `neural.call("neural control", "walk", ...)` | Tiny stable API; simple serialization | Stringly typed; weak errors and argument validation; poor discovery/documentation; every module parses its own arguments | Internal fallback only, not public API |
| 6 | Dynamic methods directly on the `neural` host adapter | Direct `neural.walk()` calls; reuses adapter engine | `AdapterRegistry` is class-keyed and composed once; instances cannot safely have different method lists; conflicts with fixed `NeuralHostAdapter`; `equals` churn and collisions | Rejected |
| 7 | Hybrid: typed module objects plus optional `IPeripheral` capability per module | Best of both; neural control stays a typed augment object; genuine CC peripherals can expose standard peripheral access later; no change to `neural.getModule` | Two surfaces to document and test; side assignment/replacement rules needed | **Long-term stretch target** |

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

Module IDs are namespaced stable strings such as `fuzziperipherals:neural_control`. Scripts access neural control as:

```lua
local neural control = neural.getModule("fuzziperipherals:neural_control")
if neural control then
    neural control.walk(0, 0, 1, 0.5)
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
  future advanced neural control capabilities. K0 registers `[neural] maxModules` (default 5, range 1-32),
  `maxModuleDataBytes` (default 4096, range 256-65536), `moduleAllowlist` (default empty: allow all
  registered modules; nonempty exact IDs only) and `moduleDenylist` (default empty; always wins). K2
  registers `rackSlots` (Config `neuralRackSlots`, default 3, range 1-6) for Peripheral Bay hardware.

### 3.4 Module storage

The neural item owns module state in `fuzziperipherals_neural.modules`, and item NBT is the sole
source of truth. Because modules will be physical item stacks, the K0 schema reserves the item payload
rather than storing only module IDs. K0 schema (locked):

```text
fuzziperipherals_neural:
  modules:
    schema: 1
    slots:
      - id: "fuzziperipherals:neural_control"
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
  or missing modules remain inert and cannot execute; their stored NBT entries are preserved
  inertly with no auto-prune (confirmed through K3; prune only on explicit GUI removal or a future
  explicit admin command).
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
- Removal synchronously triggers module cleanup. Neural Control releases leases/control state and restores
  affected AI/navigation state; removing the Neural Rack invalidates all of its wrapped peripheral
  handles and detaches contained peripherals.
- New `neural.listModules`/`hasModule`/`getModule` queries reflect the updated snapshot without
  changing any existing module object's method list.
- Errors during insertion/removal roll back both sides of the transfer; no item duplication or loss.

### 3.6 Neural Rack / Peripheral Bay

The pseudo-peripheral rack is a **neural module**, not a hidden host feature and not a CC peripheral
itself. Stable ID: `fuzziperipherals:peripheral_bay`; physical item: `fuzziperipherals:peripheral_bay`.

- It occupies one top-level neural module slot and owns a separate bounded list of peripheral
  hardware slots (`[neural] rackSlots`, Config `neuralRackSlots`, default 3, range 1-6). Hardware is
  stored in the bay item's own NBT under `fuzziperipherals_bay` schema 1 so removing the bay module
  returns the item with all hardware preserved.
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

1. **Item shape (resolved in K2):** existing block items explicitly registered in `RackModules` are
   inserted into the physical Peripheral Bay module item; no chip/item variants in K2. Monitors,
   printers, computers, turtles, wired modems, disk drives and other unregistered/live/GUI hardware
   remain rejected. This was chosen for reuse of the rack's detached-safe provider registry rather
   than creating chip variants/recipes/textures in K2.
2. **Hybrid CC sides:** under Option 7 (K4), a peripheral entry may optionally provide a stable
   `IPeripheral`, mapped to one of CC's six fixed sides. The rack-style `list`/`wrap` surface remains
   available and primary; K2 excludes CC side-peripheral exposure.
3. **Side mapping:** if CC sides are used, each side holds at most one peripheral, mapping is fixed
   and documented, and dynamic aggregated method lists are not allowed.
4. **Neural Control separation:** neural control never becomes a side peripheral. Peripheral hardware is additive
   to the Neural Rack and is not the neural control attachment mechanism.

None of this is required for K0 or for the first neural control runtime slice.

## 5. Neural Control module scope

Neural Control is the first module registered through the new seam, using a typed module object and the
stable `fuzziperipherals:neural_control` ID.

Initial contract principles from `KINETIC-AUGMENT-DELTA.md`:

1. **Player hosts in K1/K2, non-player entity hosts in K3.** Mob hosts extend the same host-neutral
   module context and item-NBT storage. Actions validate per-entity capabilities rather than
   exposing everything on every host.
2. **Permission and active self state.** The owner must match the neural host owner; control
   requires an active worn or attached host. K1/K2 automatically authorize the player owner/wearer
   for safe self-control actions while the module is enabled and allowed, with no explicit Lua
   attach/lease/release step. K3 extends the same implicit permission to the owner of a mob host
   attached to their Neural Interface. Cross-player control is deferred and would require explicit
   consent.
3. **Bounded action budget/cooldowns.** Every neural control action consumes a bounded budget or cooldown
   and is rate-limited. Invalid/stale/unauthorized calls fail without consuming other state or
   affecting entities.
4. **Safe actions first.** Keep the existing safe player actions and add the safe mob baseline
   (`disableAI`, `enableAI`) plus host-capability-aware `look`, `launch`, `swing`, `use`, `walk`
   where applicable.
5. **Advanced actions are config-gated and default on (opt-out after K4).** K3's bounded expansion is `teleport`,
   `explode`, `shoot`, `propel`, `setTarget`, `setAttackTarget`, `setMovementTarget`,
   `setTurnAngle`, `toggleJumping` and read-only `isWalking`, each behind config gates,
   host-capability checks, budget/cooldowns, protection/range/LOS rules and audit behavior.
   Remote input/chat, arbitrary damage/heal (opt-out gated in K5b), infection/swarm mechanics,
   cross-player control and remaining exotic actions stay deferred to later milestones. Blind
   chat/whisper/key injection remains excluded by default.
6. **Runtime control state and deterministic cleanup.** AI disable, targeting, navigation and
   look-helper overrides are transient runtime control state tied to the active host/module
   session. They persist across new Lua programs while the source remains active, clear on explicit
   inverse action (`enableAI`), and restore on source removal/off, module removal, config disable,
   unwear/detach, death, logout, dimension change, world unload or server stop. Committed effects
   (launch, teleport, explosion, damage, item use, movement already applied) are not rolled back.
   Do not persist AI disable in entity or module NBT in K3.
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
- Keep neural control actions, physical module items/GUI, Neural Rack hardware and peripheral bridging out of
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
  items/GUI, Neural Rack hardware, peripheral bridging or neural control actions are included.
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

### K1 - Neural Control player-host runtime (✅ implementation complete; automated validation passed; manual validation complete on computer 34)

Scope delivered:
- Register the config-gated module ID `fuzziperipherals:neural_control` through the K0 seam. K1 activated it
  from the built-in config gate without an NBT installation slot and never rewrote item NBT (K2
  replaces this auto-activation with the physical Neural Control Chip item requirement; see K2 below);
  it is available through `neural.listModules`/`hasModule`/`getModule` only when enabled, allowed
  and supported on an active player host. No new global Lua API is added.
- Implement the user-approved self-permission model: wearing an active neural interface with neural control
  enabled and allowed automatically authorizes the owner/wearer for safe self-control actions, with
  no explicit Lua attach, lease or release call for self. Owner, worn and host checks are always
  enforced on every call. Controlling other players or mobs remains explicitly permissioned and
  deferred to K3.
- Expose five fixed typed module methods on the object returned by
  `neural.getModule("fuzziperipherals:neural_control")`:

| Method | Behavior |
|---|---|
| `look(yaw, pitch)` | Requires finite numbers, normalizes `yaw` to `[-180, 180)`, bounds `pitch` by `controlLookMaxPitch`, updates the wearer's rotation and syncs the client rotation when connected. |
| `launch(yaw, pitch, power)` | Requires finite numbers, bounds pitch and `power` from 0 to `controlLaunchMaxPower`, adds a bounded directional velocity impulse with vertical scale 0.5, sets `velocityChanged`, and resets fall distance on upward impulses. |
| `swing()` | Plays the wearer's arm/item swing animation only (server tracker broadcast plus owner-only S2C animation feedback to the local client); does not attack or dig. |
| `use(duration)` | Requires an integer duration from 1 to `controlUseMaxDuration`; returns `false` with an empty hand; starts bounded item use on the held item and sends owner-only S2C feedback so the local client shows the item-use animation/pose without block or entity interaction. |
| `walk(x, y, z, speed)` | Horizontal only in K1 (`y` must be 0); checks finite numbers, per-axis `x`/`z` range and vector magnitude against `controlWalkRange`, nonzero direction, and `speed` from 0.1 to `controlWalkMaxSpeed`; applies a bounded horizontal velocity nudge, never a teleport. |

- Config keys under `[neural]` (all documented in [`CONFIG.md`](CONFIG.md)):
  `controlEnabled=true` (opt-out master gate; originally opt-in false in K1/K2), `controlMaxActionsPerSecond=4` (1-20),
  `controlActionCooldownTicks=2` (0-40), `controlLookMaxPitch=90` (10-90 degrees),
  `controlLaunchMaxPower=1.0` (0.1-4.0), `controlWalkRange=8.0` (1.0-32.0),
  `controlWalkMaxSpeed=1.0` (0.1-4.0) and `controlUseMaxDuration=200` (1-1200).
- Action budget: at most `controlMaxActionsPerSecond` successful actions in a 20-tick window plus
  `controlActionCooldownTicks` spacing between successful actions. Strict argument validation and
  authorization run before consuming budget, so rejected calls mutate nothing and consume nothing.
  Lifecycle invalidation (removal, unwear, config disable, owner change, dimension change, death,
  logout, world unload, server stop and other K0 invalidation paths) clears counters/use state and
  stops module-started matching item use (with client stop-use feedback); stale handles throw
  `LuaException` through the K0 seam.
- Excluded from K1: physical module items/GUI, Neural Rack hardware, peripheral bridges, mob hosts,
  `disableAI`/`enableAI`, and advanced neural control actions (`teleport`, `explode`, `shoot`, `setTarget`,
  remote input or chat).
- Validation: `./gradlew check` passes (1585 unit tests, coverage, checkstyle, spotless, docs
  verification), including `NeuralControlModuleTest` (registration/idempotence, built-in activation without
  NBT slots or rewrites, allow/deny/live config gating, implicit self actions,
  unauthorized/inactive/invalid rejection without effects, every action's validation and effect,
  budget/cooldown accounting, stale handles/lifecycle cleanup, adapter metadata and strict argument
  coercion) and neural control defaults/range/round-trip checks in `NeuralConfigTest`.
  `./gradlew gameTestServer` passes 2344/2344 checks including 49 K1 checks and example packaging;
  `./gradlew runServer25 -PsmokeTest` passes with `FUZZIPERIPHERALS_SMOKE_TEST_OK`. Manual validation
  completed on computer 34 using `/fuzzip/examples/neural_control.lua` (commands `status`, `selftest`,
  `look <yaw> <pitch>`, `launch <yaw> <pitch> <power>`, `swing`, `use <duration>`,
  `walk <x> <y> <z> <speed>`; requires `[neural] controlEnabled=true`). See
  [`MANUAL-TESTING.md`](MANUAL-TESTING.md).

### K2 - Physical module installation and Neural Rack (✅ implementation complete; automated validation covered; manual validation pending on computer 34)

Implemented K2 details:
- **Physical module items and mapping:** `fuzziperipherals:neural_control_chip` maps to module ID
  `fuzziperipherals:neural_control`; `fuzziperipherals:peripheral_bay` maps to module ID
  `fuzziperipherals:peripheral_bay`. The explicit two-way mapping is validated by
  `NeuralModuleItems` (item class, registry name, stack size and bay NBT structure). Both are
  size-1 creative-tab items with bundled textures, lang names/tooltips and shaped recipes gated by
  `[neural] crafting` / `Config.neuralCrafting`; recipe outputs are fresh NBT-free stacks (no
  copied IDs or NBT). Recipes: Neural Control Chip `IRI / RER / IRI` (iron ingots, redstone, ender
  pearl); Peripheral Bay `IRI / GCG / IRI` (iron ingots, redstone, gold ingots, chest).
- **Neural Control transition:** K1's built-in auto-activation is replaced by a requirement for a stored
  module slot containing the exact Neural Control Chip item stack. `[neural] controlEnabled` remains
  the opt-out master gate (default `true`; originally opt-in false in K1/K2). Existing owner/worn/host checks, automatic
  owner/wearer self-permission, five fixed actions (`look`, `launch`, `swing`, `use`, `walk`),
  action budget/cooldowns, lifecycle cleanup and action behavior are preserved.
- **Physical Peripheral Bay standalone GUI:** right-clicking (air or block) while holding the
  physical Peripheral Bay item in either hand (main or Backhand offhand; offhand uses slot sentinel
  `-2`) opens its hardware-slot GUI (GUI id 52) with the same bounded
  `rackSlots` hardware slots and player inventory, so bay hardware can be loaded before or after
  installing the bay module; edits persist in the bay item NBT.
- **Owner-only Neural Module Bay GUI:** right-clicking (air or block) while holding a claimed owned
  Neural Interface in either hand (main or Backhand offhand; slot sentinel `-2`) opens the owner-only
  GUI (`NeuralModuleBayService`, GUI id 51)
  with bounded top-level
  module slots (`[neural] maxModules`, default 5, range 1-32) and the player inventory; the
  sneak-right-click/held glasses pairing path is unchanged. Invalid, unowned, foreign or
  wrong-slot open attempts are rejected server-side with a helpful chat hint; right-clicking a
  module item reminds the player to hold a claimed Neural Interface. Slots install/remove exact stacks atomically,
  preserve NBT and return exact stored stacks; duplicates, mismatched item/module mappings,
  oversized stacks, overflow, foreign/unregistered items and malformed bay NBT are rejected without
  mutating existing entries or losing items. Module and bay slot state persists in item NBT across
  closing/reopening the GUI, item transfer, copy and restart.
- **Peripheral Bay storage and hardware:** the physical `peripheral_bay` item occupies one module
  slot and stores bounded hardware in its own NBT under `fuzziperipherals_bay` schema 1 (`slots`
  entries with the inserted item stack and optional detached tile NBT). Removing the bay module
  returns the bay item with all hardware preserved; reinsertion restores the hardware slots.
  Hardware capacity is `[neural] rackSlots` (`Config.neuralRackSlots`, default 3, range 1-6).
  Accepted hardware is the existing explicit `RackModules` provider registry set: debug peripheral,
  sensor, environment sensor, player interface and wireless/ender modems when available. Monitors,
  printers, computers, turtles, wired modems, disk drives and other unregistered/live-block/GUI
  hardware are rejected.
- **Fixed-method Lua surface:** adapter type id `neural_peripheral_bay`; the fixed module object from
  `neural.getModule("fuzziperipherals:peripheral_bay")` exposes only `list()` (1-based `index`,
  `type` and display `name` entries) and `wrap(selector)` (1-based index or peripheral type ->
  typed wrapper object). No new global Lua API is added and K2 adds no CC side-peripheral exposure.
  Attach is deduplicated per computer; wrappers and module handles become stale after hardware
  removal, bay module removal, unwear, config disable or lifecycle invalidation; contained hardware
  ticks only while the bay module is installed and the neural host is active on a server world;
  detached tile NBT persists in the bay item; cleanup is deterministic.
- **K2 exclusions:** no chip-style item variants, no mob hosts, no advanced neural control actions, no CC
  side-peripheral exposure and no additional rack-style module type.
- **Config:** K2 adds `[neural] rackSlots=3` (range 1-6, Config field `neuralRackSlots`); all K0/K1
  keys remain.
- **Validation:** unit coverage is in `PhysicalNeuralModuleItemTest`, `NeuralModuleBayTest`,
  `PeripheralBayModuleTest`, plus updated `NeuralControlModuleTest` and `NeuralConfigTest` (item mapping,
  metadata/tooltips/textures/recipes, owner-only GUI open/routing, atomic slot install/remove,
  duplicate/overflow/foreign/malformed rejection, persistence/client sync, bay storage/tile NBT,
  accepted/excluded hardware, fixed `list`/`wrap`, attach dedup, stale handles and lifecycle
  invalidation, active-only ticking and `rackSlots` defaults/ranges/round-trip). `./gradlew check`
  passes 1585 unit tests (coverage, checkstyle, spotless and docs verification included);
  `./gradlew gameTestServer` passes 2344/2344 checks including K2 checks in
  `NeuralModuleBayChecks`, updated physical-item `NeuralControlModuleChecks` and recipe/Lua packaging
  checks; `./gradlew runServer25 -PsmokeTest` passes with `FUZZIPERIPHERALS_SMOKE_TEST_OK`. Bundled
  `/fuzzip/examples/neural_control.lua` keeps its status/selftest/actions and updates the missing
  hint for the physical Neural Control Chip item; new `/fuzzip/examples/neural_bay.lua` supports
  `status` (`K2_PERIPHERAL_BAY_MISSING` when absent), `selftest`
  (`K2_PERIPHERAL_BAY_SELFTEST_OK`/`K2_PERIPHERAL_BAY_SELFTEST_FAILED`), `list`
  (`K2_PERIPHERAL_BAY_LIST_OK count=<n>`), `methods <selector>`
  (`K2_PERIPHERAL_BAY_METHODS_OK`) and `call <selector> <method> [args...]`
  (`K2_PERIPHERAL_BAY_CALL_OK` or a clear error). Manual validation pending on computer 34 uses
  these examples; see [`MANUAL-TESTING.md`](MANUAL-TESTING.md).

### K3 - Neural Control expansion and mob hosts (✅ implementation complete; automated validation covered; manual validation pending on computer 34)

Implemented K3 details:
- **Mob host eligibility and custom slot:** `MobNeuralSlot` stores the attached interface in the
  entity's Forge entity-data compound (`fuzziperipherals_neural_host.stack`) as a defensive copy of
  the exact single-size Neural Interface stack, never in the head armor slot. Any non-player entity
  is eligible, including children; players are excluded. Right-clicking a mob while holding a
  claimed/owned Neural Interface attaches it; sneak-right-clicking with an empty hand ejects it;
  death drops the exact interface stack with all module NBT through `MobNeuralHostEvents`
  (`LivingDropsEvent`). If the entity already has a player owner (tamed/owned mobs such as
  `IEntityOwnable` or tamed horses), only that owner may insert, remove or access the host. One
  interface maps to one host/computer. Backhand's duplicate client entity-interact packet is deduplicated
  server-side, and client item callbacks report eligible mob interactions as handled so one click
  cannot eject-and-reattach, consume twice, or open the connector terminal twice. The custom slot is
  synchronized to tracking clients and rendered on the entity's live head renderer
  (`NeuralAttachmentSyncMessage`, `NeuralAttachmentClientState`, `MobNeuralInterfaceRenderer`). The
  renderer replays the living renderer's model-space transform (including model-specific callbacks), maps
  the shared biped-head interface geometry into the target head's primary box and applies the head's live
  pivot and rotation, so it scales to and tracks standard biped, quadruped, bird, creeper, spider, wolf,
  villager, golem, snowman, horse and ocelot heads; headless/unsupported custom models skip safely.
- **Ownership claim:** wearing/attaching the Neural Interface or the first non-sneak right-click
  open claims an unowned interface to that player through `NeuralHostManager.ensureOwnedBy` /
  `NeuralModuleBayService.tryOpen`. The first right-click on an unowned interface claims it and
  opens the Neural Module Bay in the same server interaction with chat confirmation
  (`Neural Interface claimed by <player>.`). Sneak-right-click glasses pairing remains a separate
  path and still requires a valid claimed interface. The item tooltip is now
  `Unclaimed - wear or right-click to claim`.
- **Debug connector and mob computer access:** the temporary debug-only item
  `fuzziperipherals:neural_debug_connector` ("Neural Debug Connector", creative tab when enabled,
  no recipe) is opt-in via `[neural] debugConnectorEnabled=true` (default `false`; clearly labeled
  debugging-only in config/tooltip). When disabled the item is not registered/obtainable and any old
  held item is denied with a clear message. When enabled it opens a mob host's neural terminal for its
  owner via right-click. `NeuralMobTerminalService` validates owner control, range (`8` blocks,
  `MAX_RANGE_SQUARED=64`), dimension, session lifetime, the held connector, active/alive host and
  live computer, and opens GUI id `53`. Mob host
  capabilities report `host="mob"`, `computer=true`, `glasses=false`, `modules=true`; the item is
  debug-scoped and not a stable long-term public API. Control through the player's own Neural
  Interface remains deferred.
- **Mobile host runtime and permissions:** single-host, owner-bound binding with implicit owner
  permission; one interface maps to one host/computer. K3 adds no permission cards, no
  attach/lease/release Lua methods, no multi-host association and no lease manager. Mob hosts use
  the existing neural module runtime, including neural control and the Peripheral Bay. Player K0-K2
  behavior is unchanged.
- **Neural Control fixed methods (17 total):** existing `look`, `launch`, `swing`, `use` and `walk`;
  new safe `disableAI`, `enableAI` and read-only budget-free `isWalking`; and config-gated advanced
  actions `teleport(x, y, z)` (relative offsets bounded by `controlTeleportRange`, default `8.0F`,
  range 1-32, destination load/world-height checks), `explode()` (creeper host, powered radius 6 /
  unpowered 3, respects `mobGriefing`), `shoot(potency)` for skeleton/witch or `shoot(yaw, pitch)`
  for blaze, `propel(velocity)` (minecart host, `controlPropelMax=2.0F`, range 0.1-10, applied at
  0.1 scale), `setTarget`/`setAttackTarget` (`playerName` or relative `x, y, z`), `setMovementTarget`
  (relative `x, y, z` pathing), `setTurnAngle(yaw)` and `toggleJumping()`. `use` remains player-host
  only.
- **K3 config keys:** under `[neural]`, all boolean gates default to `false`:
  `controlTeleportEnabled`, `controlExplodeEnabled`, `controlShootEnabled`, `controlPropelEnabled`
  and `controlTargetingEnabled`; numeric keys are `controlTeleportRange=8.0` (1-32),
  `controlShootMaxPotency=1.0` (0.1-4), `controlPropelMax=2.0` (0.1-10) and `controlTargetRange=32.0`
  (1-64). Existing K0/K1/K2 neural control keys remain. Advanced actions are config-gated, audited via the
  neural audit log, share the existing action budget/cooldown, and validate host capability,
  protection, range and line-of-sight where applicable; rejected calls consume no budget.
- **Runtime cleanup and module preservation:** AI, look-helper, navigation, targeting and jump
  overrides are runtime-only transient state. `disableAI` survives new program runs while the
  source remains active and is cleared by `enableAI`; source removal/off, module removal, config
  disable, unwear/detach, death, logout, dimension change, world unload and server stop restore the
  original AI tasks/look helper and clear navigation/target overrides. No entity or module NBT
  persists AI disable. Committed action effects are not rolled back. Disabled/missing module
  entries remain inertly preserved on load with no auto-prune.
- **Validation and examples:** automated coverage includes `NeuralControlExpansionTest` (mob host support
  and authorization, teleport, explode, shoot, propel, targeting/movement/turn/jump, runtime AI
  restoration, shared budget, config gates and host capability errors, player-only use),
  `MobNeuralSlotTest`/`MobNeuralHostEventsTest` (eligibility, tamed owner restriction, slot NBT
  round-trip/defensive copies, attach/claim/eject/death drops, held-hand interaction),
  `NeuralHostManagerMobTest` (mob host activation/reuse, owner authorization, physical module
  activation and data persistence, duplicate identity, detach/death/logout/dimension/world-unload/
  config cleanup, creeper explode drop, neural control transient-state restoration),
  `NeuralMobTerminalServiceTest`/`NeuralAttachmentSyncMessageTest`/`MobNeuralInterfaceRendererTest`
  (connector owner/range/dimension/session/packet checks, GUI id 53 routing, sync codec/handler,
  client cache safety, model families, head-box scaling/mapping and live head rotation), `NeuralConfigTest` (K3 key defaults/ranges/round-trip), and updated
  17-method metadata/docs/coercion checks in `NeuralControlModuleTest`. Game-test coverage in
  `NeuralMobHostChecks` exercises real item/entity serialization and reload, survival attach/eject/death
  drops, child/tamed-owner rules, real host activation and 17-method neural control actions, runtime
  restoration, duplicate identity protection, connector terminal GUI/session auth and cleanup; updated
  `NeuralControlModuleChecks`, `NeuralModuleBayChecks` and `LuaGameChecks` cover the 17-method handle and
  bundled example loading/packaging. Bundled `/fuzzip/examples/neural_control.lua` now reports
  all 17 methods, keeps `K1_NEURAL_CONTROL_*` markers and the physical Neural Control Chip missing hint, and
  adds K3 action commands/selftest invalid-argument and default-off gate rejection cases. New
  `/fuzzip/examples/neural_mob.lua` targets a mob host terminal opened with the connector and
  supports `status`, `selftest`, `capabilities`, `methods` and all K3 action commands with
  `K3_MOB_STATUS_OK`/`K3_MOB_SELFTEST_OK`/`K3_MOB_ACTION_OK ...`/`K3_MOB_MISSING` markers.
  `/fuzzip/examples/neural_bay.lua` remains for Peripheral Bay checks. Manual validation pending on
  computer 34 uses these examples; see [`MANUAL-TESTING.md`](MANUAL-TESTING.md).

K3 automated verification: `./gradlew check` green (1,651 unit tests, coverage, checkstyle, spotless,
docs verification); `./gradlew gameTestServer` green at 2384/2384 checks including the new
`NeuralMobHostChecks` and updated K1/K2/recipe/Lua packaging checks; `./gradlew runServer25
-PsmokeTest` green with `FUZZIPERIPHERALS_SMOKE_TEST_OK`. K3 manual validation pending on computer
34.

### K4 - Practical neural control defaults and real world interaction (implemented on feature/neural-modules-k4)

Goal: make the neural control module useful by default and make `swing`/`use` affect the real server world. Hybrid CC side-peripheral exposure is deferred to a later milestone.

Locked K4 decisions:
- **Opt-out advanced gates:** Flip the five K3 advanced action gates to default `true`:
  `controlTeleportEnabled`, `controlExplodeEnabled`, `controlShootEnabled`,
  `controlPropelEnabled` and `controlTargetingEnabled`. Setting any gate to `false` keeps the K3
  disabled/rejection behavior and must give a clear error. The `[neural] controlEnabled=true`
  physical-module master gate is the opt-out module activation gate (default true) (the physical Neural Control Chip
  is still required); only the five advanced capability gates change defaults in K4 unless explicitly
  changed before implementation.
- **Real swing attacks (players and mob hosts):** `swing()` performs a server-authoritative melee
  attack against a valid living entity in the host's look direction within reach for both player and
  mob hosts, respecting self/owner/tamed/PvP/protection rules, vanilla cooldowns/invulnerability,
  weapon damage and durability/exhaustion. If no valid target is found, the swing animation still
  plays and returns `true`. Block digging is deferred to K5a: proper server block breaking
  (hardness/progress, drops, tools/durability, protection, adventure/no-edit handling) is materially
  more complex than the entity-attack path and does not meet the "same code amount" condition.
- **Real use interaction (player hosts only):** `use(duration)` becomes a server-authoritative
  held-item/world interaction for player hosts; mob `use` remains capability-rejected as K3. Scope:
  - immediate right-click use of the held item (including block/item/entity targets at the current
    look target within reach);
  - item callbacks for block placement and item-on-entity interaction;
  - bounded charge/use lifecycle for items such as bows (charge then release/fire an arrow through
    the item's stop-using path), food/potions (finish/consume at duration), shields/other use
    actions, respecting item max duration and `controlUseMaxDuration`;
  - exclude block GUI-opening activation (chests, crafting, machines) initially so a neural action
    does not unexpectedly open the owner's container UI; GUI-opening interactions remain deferred;
  - consider griefing with protection checks (`world.canMineBlock`, `ComputerCraft.isBlockEditable`),
    adventure/no-edit and reach checks, and item durability/consumption rules; no block placement or
    world mutation when blocked;
  - do not perform world interaction when the opt-out gate is false; the K3 animation/pose-only
    behavior remains.
- **New opt-out world-interaction gates:** Add `controlSwingAttackEnabled=true` and
  `controlUseWorldInteractionEnabled=true`. Setting either to `false` restores K3 animation-only
  `swing`/`use` behavior without world effects. Validation, action budget/cooldown, audit logging,
  host/owner checks and cleanup continue to apply to both enabled and opt-out paths.
- **Explicit test runs designed for K4:**
  - unit tests: config defaults (five advanced gates and both world gates true); every advanced
    action works by default; each gate false produces the clear disabled rejection; `swing` covers
    player/mob hit, no-target animation, reach, PvP/owner/protection, durability and opt-out
    animation-only behavior; `use` covers instant use, bow charge/release arrow, food/potion
    completion, block placement/entity item interaction, protection/no-edit/reach checks, player-only
    mob rejection and opt-out animation-only behavior;
  - game tests: real dedicated-server default-config checks for every K3 advanced action and real
    `swing`/`use` world effects (player and mob swing hit, bow arrow spawn, food-use finish,
    opt-out animation-only for both gates), plus explicit opt-out cases for the world-interaction gates;
    protection/no-edit denial reuses the K3 `canModifyBlock` helper (covered by the K3 teleport and
    movement-target checks); update existing K3 assumptions/checks and Lua example selftests from
    default-off to default-on;
  - Computer 34 manual runs: update `neural_control.lua`, `neural_mob.lua` and the manual
    checklist with explicit default-on runs for every advanced action plus `swing`/`use` effects,
    then explicit opt-out runs setting each boolean gate false one at a time and confirming clear
    disabled errors or animation-only behavior; verify audit/budget/cleanup and K0-K3 regressions.
- **Out of K4:** block digging, mob `use`/mob item use, new AI methods beyond K3's 17, hybrid CC
  side-peripheral exposure/chip bridge modules, cross-player/remote consent/control, multi-host/swarm
  leases, remote input/chat, arbitrary damage/heal (opt-out gated in K5b) and infection/swarm.

### K5a - Deferred interaction: block digging and mob `use` (implemented on feature/neural-modules-k5a)

Goal: finish the K4 interaction story before expanding the AI surface, keeping each slice small.

Implemented K5a details: `dig(int duration)` / `stopDigging()` are exposed on the fixed neural control surface
(19 methods total) behind opt-out `controlDiggingEnabled=true` with `controlDigMaxDuration=200`
(1-1200), support `EntityLivingBase` player and mob hosts, break hardness-zero blocks immediately, and
accumulate vanilla hardness/tool/harvest progress over requested server ticks with tool durability and
vanilla drops; active digging broadcasts the host arm/item swing animation and vanilla block-break
progress stages to tracking clients (cleared with stage `-1`) and is cleared on `stopDigging`,
target/world/host loss, config disable and invalidation. Mob `use` uses explicit internal capability handlers (food consumption and bow release)
behind opt-out `controlMobUseEnabled=true`, supports scheduled/instant durations, returns false on an
empty hand, and rejects unsupported items or non-`EntityLiving` hosts clearly. Bundled examples,
generated neural control docs, config docs, tests and manual checklist are updated; K5b is implemented and
K6 is hard-deferred.

Locked K5a decisions:
- **Block digging uses dedicated methods, not overloaded `swing`.** Add `dig(duration)` and
  `stopDigging()`; `swing()` stays entity-only so a melee swing and a multi-tick dig cannot
  conflict. `dig(duration)` requires an integer duration in `[1, controlDigMaxDuration]`, an
  `EntityLiving` host and a server world, and the block under the host's look ray within block
  reach (not entity reach). It starts/continues server-side block breaking with hardness progress
  (no instant break except hardness-zero blocks), applies tool speed and durability, uses vanilla
  drops, and denies cleanly without mutating the world when protection checks
  (`world.canMineBlock`, `ComputerCraft.isBlockEditable`), adventure/no-edit rules or owner/claim
  checks fail. Active digging tracks the target block/progress on server ticks, consumes
  budget/cooldown and audit, and is stopped/cleared on `stopDigging()`, target change, host loss or
  any invalidation path.
- **Mob `use` where sensible.** Extend K4's real `use(duration)` to mob hosts only through
  explicit host/item capability handlers that can run without an `EntityPlayer`. Technical
  constraint found while planning: 1.7.10's item-use lifecycle (`setItemInUse`/`isUsingItem`/
  `itemInUse`) and the vanilla right-click/stop-using callbacks are declared on `EntityPlayer`,
  not `EntityLivingBase`, so the player-host item-use pipeline cannot be reused for mobs. K5a
  therefore supports mob use through bounded capability paths (for example mob-safe held-item
  effects or dedicated handlers) and keeps the GUI-opening block exclusion, reach, durability,
  consumption and protection rules; unsupported hosts/items reject clearly. Existing `shoot`
  dispatch for skeleton/blaze/witch mobs is unchanged.
- **New opt-out gates:** `controlDiggingEnabled=true` and `controlMobUseEnabled=true`; setting
  either `false` disables that interaction with a clear error. Add
  `controlDigMaxDuration=200` (range 1-1200) for the dig duration bound.
- **Explicit test runs:** unit tests for digging progress/hardness/tool speed/drops/protection/
  adventure/no-edit/reach/opt-out and dig state cleanup, mob use capability success/unsupported/
  opt-out, and config defaults/range/round-trip; real-server game checks for a real block break with
  drops, protected-block denial, and mob use opt-out/capability behavior; Computer 34 manual runs
  with the bundled examples extended for `dig`/`stopDigging` and mob use.
- **Out of K5a:** AI method expansion (K5b), external-mod capabilities (K6, hard-deferred), cross-player consent/
  remote control, multi-host/swarm leases, remote input/chat and hybrid CC side exposure.

### K5b - AI and host-control expansion (implemented on feature/neural-modules-k5b)

Goal: expand the fixed neural control surface with the remaining host-control methods under the same host
checks, budget/cooldown, audit, protection/range/LOS and deterministic cleanup rules.

Implemented K5b details: the neural control module now exposes 54 fixed methods (19 through K5a plus 35
K5b methods) with all K5b boolean gates defaulting opt-out true: ungated budget-free queries
(`getHealth`, `getPosition`, `getLook`, `getVelocity`, `getAttackTarget`, `getEquipment`,
`getVehicle`, `isOnGround`, `isInWater`, `isBurning`, `isAlive`, `isAIEnabled`),
movement/steering (`stop`, `jump`, `lookAt`, `follow`, `guard`, `sneak`, `sprint`,
`mount`, `dismount`), combat/vitals (`attack`, `ignite`, `extinguish`, `damage`, `heal`),
and capability actions (`sit`, `love`, `endLove`, `setBaby`, `grow`, `shear`, `setAngry`,
`setPowered`, `setPersistent`) plus extended `shoot` (ghast/snow golem) and `propel`
(minecart/boat). `getEquipment` returns a table with `id`, `meta`, `count` and optional `name`
or nil. Runtime overrides restore on `enableAI`/invalidation; committed vanilla state persists.
Bundled examples, config/reference docs, unit/game coverage and manual checklist are updated.

Locked K5b method groups:
- **Read-only host queries (ungated, budget-free, like `isWalking`):** `getHealth()` (current,
  max), `getPosition()` (x, y, z), `getLook()` (yaw, pitch), `getVelocity()` (x, y, z),
  `getAttackTarget()` (entity id or nil), `getEquipment(slot)` (held/head/chest/legs/feet item
  id+meta+count+optional name or nil), `getVehicle()` (entity id or nil), `isOnGround()`, `isInWater()`,
  `isBurning()`, `isAlive()` and `isAIEnabled()` (false for non-EntityLiving hosts and while module
  `disableAI` is active).
- **Movement and steering - opt-out gate `controlMovementControlEnabled=true`:**
  - `stop()` clears the navigator path/movement target/follow/guard state and zeroes horizontal
    motion.
  - `jump()` applies a one-shot jump impulse (distinct from the persistent `toggleJumping`
    override).
  - `lookAt(x, y, z)` turns yaw/pitch toward a point.
  - `follow(target [, distance])`: `target` is a string online player name (same resolution as
    `setTarget`) or a numeric loaded entity id; optional `distance` is a finite number in
    `[0.5, controlFollowMaxDistance]`, default `2.0`. Requires an `EntityLiving` host with a
    navigator; rejects self, dead/other-world/out-of-range targets; re-paths periodically while
    active and is cleared by `stop()`, `enableAI()` and every invalidation path.
  - `guard(x, y, z, radius)` and `guard(radius)`: `x, y, z` are offsets relative to the host's
    position at call time (matching the existing relative `setTarget`/`setMovementTarget`
    convention); `guard(radius)` anchors at the current position. `radius` is in
    `[1, controlGuardMaxRadius]`, default `8.0`; the host is held near the anchor and cleared by
    `stop()`/`enableAI()`/invalidation.
  - `sneak(boolean)` and `sprint(boolean)` set the corresponding `EntityLivingBase` state
    (runtime override).
  - `mount(entityId)` and `dismount()` ride or leave a vehicle/entity.
- **Combat/entity - opt-out gate `controlCombatControlEnabled=true`:** `attack(target)` performs a
  direct targeted melee attack (`target` is a player name string or entity id number) with the same
  reach/owner/tamed/PvP/protection filters as `swing`; `ignite(seconds)` self-ignites for a
  bounded duration (1-60 s); `extinguish()` clears fire.
- **Mob/entity capabilities - opt-out gate `controlCapabilitiesEnabled=true`:** capability-dispatched
  per host with clear unsupported-host errors: `sit(boolean)` (tamed wolves/ocelots),
  `love()`/`endLove()` (breedable animals), `setBaby(boolean)`/`grow()` (ageable mobs),
  `shear()` (sheep), `setAngry(boolean)` (wolf/zombie pigman), `setPowered(boolean)` (creeper),
  and `setPersistent(boolean)` (any living host). Extend existing capability dispatch for
  `shoot` (ghast fireball, snow golem snowball) and `propel` (boats) under their existing gates.
- **Vitals - opt-out gate `controlVitalsEnabled=true`:** `damage(amount)` and `heal(amount)`
  act on the host itself only, with a finite amount in `(0, controlVitalsMaxAmount]` (default
  `controlVitalsMaxAmount=20.0`, range 1-100), audit logging and no effect on other entities.
  `heal` clamps to max health; a lethal `damage` follows normal death/host-drop invalidation.
  Setting the gate false disables both methods with a clear error, consistent with the other K5b
  opt-out gates.
- **Committed vs runtime state:** runtime override state (AI disabled, navigation/target/look/jump/
  follow/guard overrides, active dig/use) is restored or stopped on every invalidation path and is
  never persisted to entity/module NBT. Vanilla-persisted state changed by capability/vitals actions
  (`sit`, `love`, `setBaby`, `shear`, `setAngry`, `setPowered`, `setPersistent`, fire,
  mount/dismount, damage/heal) is a committed effect and is not rolled back after invalidation.
- **Catch-all module ownership:** all K5b methods remain on `fuzziperipherals:neural_control` behind the
  Neural Control Chip (one install path, config namespace, gate set and audit stream). The module/item was
  renamed from the Kinetic Augment to the Neural Control Chip with **no legacy kinetic module or item
  alias**; do not split out `senses`/`behavior` modules or migrate methods in K5b.
- **Opt-out master gate:** `[neural] controlEnabled` defaults to `true` (opt-out). The installed Neural
  Control Chip item, allow/deny lists and support checks remain required; setting `controlEnabled=false`
  disables the module with a clear error.
- **New K5b config keys (locked opt-out defaults):** `controlMovementControlEnabled=true`,
  `controlCombatControlEnabled=true`, `controlCapabilitiesEnabled=true`,
  `controlVitalsEnabled=true`, `controlVitalsMaxAmount=20.0` (1-100),
  `controlFollowMaxDistance=16.0` (1-64) and `controlGuardMaxRadius=32.0` (1-64). All gates and
  numeric bounds are documented in [`CONFIG.md`](CONFIG.md) and round-trip tested.
- **Explicit test runs:** unit coverage for every query and method (argument coercion, host-type
  capability errors, opt-out gate errors, budget/audit, runtime restoration/committed persistence,
  follow/guard pathing and bounds, vitals caps, config defaults/ranges/round-trip); real dedicated-
  server game checks for representative movement/steering, combat, capability and vitals actions
  with default-on and opt-out runs; updated bundled examples and Computer 34 manual validation.
- **Out of K5b:** external-mod capabilities (K6, hard-deferred), cross-player consent/remote control, multi-host/
  swarm leases, remote input/chat, infection/swarm and hybrid CC side exposure; the post-release follow-up
  discussion is recorded in [`STRETCH-GOALS.md`](STRETCH-GOALS.md).

### K7 - Remote Neural Links (implemented on feature/neural-remote-links)

Status: implementation complete on `feature/neural-remote-links` (automated validation covered; manual
validation pending on computer 34). Exclusive owner-only remote Neural Links are implemented for a worn
player controller interface and attached mob endpoint interfaces. Sharing grants, cross-player access,
player-to-player remote access, multi-host leases and K6 remain deferred.

Locked decisions:
- **Physical module on both ends:** add physical `fuzziperipherals:neural_link` item ("Neural Link
  Module", module ID `fuzziperipherals:neural_link`, recipe `IRI / RDR / IRI` = iron ingots,
  redstone dust, diamond, gated by `[neural] crafting`). It must be installed in a stored module slot on
  both the worn player controller Neural Interface and the mob endpoint Neural Interface. On an active
  host it activates through the existing K0 module seam and exposes only the fixed adapter type
  `neural_link` with `getRole()` (`controller` on a player host, `endpoint` on a mob host) and
  `getLinkCount()` (controller link count, or `1`/`0` for an endpoint with/without a reciprocal record).
  No pairing, unpairing or terminal-open Lua methods are added and no new global API is added.
- **Owner-only local pairing:** the worn owned player controller pairs with an eligible, alive, loaded,
  same-dimension mob host that it controls (owner-compatible/controlled, active mob host computer,
  physical Link Module on the mob endpoint) within `[neural] linkPairRange` blocks (default `8.0`, range
  `1.0-32.0`). Pairing writes reciprocal schema-1 records into each interface's `neural_link` module
  data: the controller stores bounded link records (`linkId`, endpoint UUID, endpoint host UUID/computer
  ID, sanitized display name) and the endpoint stores the controller authorization record (link ID,
  endpoint host ID, controller owner UUID, controller host UUID/computer ID). `linkMaxEndpoints`
  (default `8`, range `1-32`, hard cap `32`) bounds controller records; re-pairing the same mob replaces
  its record. Foreign-owner, out-of-range, missing-module, inactive-target and full-capacity pairs reject
  with chat feedback and no partial write; `linkEnabled` (default `true`) is the opt-out master gate.
- **Multi-host GUI (id 54):** the owner opens the server-authoritative Neural Links screen with the
  default `L` keybind (Controls -> FuzziPeripherals -> Open Neural Links) while wearing an active owned
  player Neural Interface with the Link Module. The screen lists **Paired Hosts** with Ready/Unloaded/
  Unavailable status, Open/Unpair actions and pagination of 8 rows per page (bounded snapshot up to 32
  links), plus **Nearby Hosts** (up to 8 owned, active, unlinked mob hosts in `linkPairRange`) with Pair
  and Refresh actions. Unpair clears the controller record, clears the loaded endpoint's reciprocal
  record when present (an unloaded endpoint may retain a harmless stale record) and closes any live
  link session.
- **Remote mob terminal:** clicking Open on a Ready paired host opens that mob host's terminal through
  the existing `NeuralMobTerminalService` session service (GUI id 53) without requiring the debug
  connector and with no post-pair range limit. The target must still be the owner's same-dimension
  loaded mob host with an active, live neural computer and valid reciprocal records; the debug
  `neural_debug_connector` path remains a separate opt-in debugging-only local opener
  (`debugConnectorEnabled=true`, default false; 8 blocks, connector held).
  Unload/inactive/missing-module/mismatched-record targets reject with clear chat feedback and a
  disabled Open button/state.
- **Security and invalidation:** every action is server-authoritative and revalidates config, owner/
  wearer, physical module, live host/computer, reciprocal link records, same dimension, endpoint
  liveness and owner control. Remote sessions are invalidated and closed on Link Module removal from
  either end, interface unwear/detach, unpair, host death, host/chunk unload, owner logout or dimension
  change, host/computer loss and `linkEnabled=false` (which also disables pairing/opening and makes
  the module unavailable). Existing neural control gates, budgets and cleanup are unchanged and continue
  to apply through the remote terminal.
- **Explicit exclusions:** state sharing grants, cross-player access, player-to-player remote access,
  multi-host/swarm leases, remote input/chat, infection/swarm, hybrid CC side-peripheral exposure and
  K6 external-mod capabilities remain out of scope/deferred.
- **Validation and examples:** unit coverage adds `NeuralLinkStorageTest`, `NeuralLinkModuleTest`,
  `NeuralLinkServiceTest`, `NeuralLinkActionMessageTest`, `NeuralLinkStateMessageTest`,
  `ClientNeuralLinkStateTest`, plus config/asset/key/client updates (`NeuralConfigTest`,
  `PhysicalNeuralModuleItemTest`, `NeuralKeyHandlerTest`). Real-server game checks add owner-only
  pairing/GUI/remote-terminal/invalidation coverage. `./gradlew check` passed 1,733 unit tests,
  `./gradlew gameTestServer` passed 2,451/2,451 checks, and `./gradlew runServer25 -PsmokeTest`
  printed `FUZZIPERIPHERALS_SMOKE_TEST_OK`. Manual checks are queued on computer 34 in
  [`MANUAL-TESTING.md`](MANUAL-TESTING.md); bundled examples are unchanged.

### K6 - External-mod neural control capability seam (HARD-DEFERRED; not planned)

Hard-deferred by explicit decision: do not implement this milestone, do not add `IKineticCapable`,
`KineticCapabilityRegistry`, `capabilities()`/`invoke()`, or `controlExternalCapabilitiesEnabled`
unless the external-mod seam is separately re-approved. The notes below are retained only as an
earlier design sketch, not an implementation commitment.

Original sketch: let mobs from other mods expose their own neural control actions without dynamic Lua method lists or
reflection probing.

- Add a versioned Java interface `IKineticCapable` (`controlCapabilities()` and
  `controlInvoke(action, args)`) plus a class-keyed `KineticCapabilityRegistry` for modded entity
  classes that cannot implement the interface directly.
- Expose two fixed Lua methods on the neural control module object: `capabilities()` (list of available
  namespaced capability strings, including built-ins) and `invoke(action, ...)` (dispatch with
  standard argument coercion). Keep the fixed method list; never aggregate dynamic methods onto the
  module or a peripheral.
- Gate with opt-out `controlExternalCapabilitiesEnabled=true`. Registered handlers share host/
  owner/tamed/PvP/protection checks, action budget/cooldown, audit logging, bounded argument/result
  sizes and deterministic cleanup; handler exceptions become clear `LuaException` errors.
  Namespaced IDs avoid built-in collisions; explicit registration only (no arbitrary reflection).
- Validation: unit tests with mock modded entities/handlers, capability dispatch/collisions/errors,
  gate opt-out, budget/audit/invalidation, and real-server game checks for a test capability handler.

### K8/later - Hybrid CC peripheral exposure (deferred stretch)

- Revisit optional stable `IPeripheral` side exposure for Neural Rack entries or dedicated chip-style
  bridge modules only after K5a/K5b/K7 priorities; K6 remains hard-deferred.
- Never aggregate dynamic module methods onto one peripheral; keep neural control off side peripherals;
  rack-style `list`/`wrap` remains primary; preserve owner/host lifecycle checks and do not add
  dynamic side mapping without a separate locked decision.
- Other deferred candidates: cross-player neural access consent and cross-player remote terminal
  control (owner-only remote access to the owner's own mob hosts via physical Neural Link modules is
  implemented in K7), multi-host/swarm lease association and explicit attach/lease API, remote
  input/chat, infection/swarm projects, and any future migration of methods into `senses`/`behavior`
  modules.

## 7. Open decisions for later phases

Resolved in K2:
- Neural Control attachment now requires the physical Neural Control Chip item in a stored module slot, with
  `[neural] controlEnabled=true` as the opt-out master gate; this replaces K1's built-in
  auto-activation while preserving K1 actions, permissions, budgets and cleanup.
- Neural Module Bay UX: the owner opens the bounded container/GUI (`NeuralModuleBayService`, GUI id
  51) by right-clicking while holding a claimed owned Neural Interface; sneak-right-click/held
  glasses pairing remains the glasses pairing path.
- Peripheral hardware item shape: existing block items explicitly registered in `RackModules` are
  inserted into the physical Peripheral Bay item; chip/item variants are excluded from K2.
- `neuralRackSlots` config default: `[neural] rackSlots=3`, range 1-6.

Resolved and implemented in K3:
- Mob host attachment: custom persisted non-player entity slot (`fuzziperipherals_neural_host.stack`),
  right-click insertion with the existing Neural Interface item, children allowed, owner-restricted
  tamed/owned mobs, head render where supported, exact interface/module stack returned on
  removal/death.
- Ownership claim: first wear/attach or first non-sneak right-click/open claims an unowned Neural
  Interface; the first right-click claims and opens the Neural Module Bay with chat feedback; the
  tooltip reads `Unclaimed - wear or right-click to claim`.
- Mob computer access: temporary opt-in debug-only `fuzziperipherals:neural_debug_connector` item
  (`[neural] debugConnectorEnabled=true`, default false; GUI id 53, owner/range 8
  blocks/dimension/lifetime/held-connector checks); owner-only implicit
  permissions; no permission cards, leases or multi-host association in K3.
- K3 action scope: 17 fixed neural control methods consisting of safe player/mob baseline (`look`,
  `launch`, `swing`, `use`, `walk`, `disableAI`, `enableAI`, read-only `isWalking`) plus
  config-gated `teleport`, `explode`, `shoot`, `propel`, `setTarget`, `setAttackTarget`,
  `setMovementTarget`, `setTurnAngle`, `toggleJumping`; remote input/chat, damage/heal,
  infection/swarm and cross-player control remain deferred.
- Persistence/cleanup: runtime-only AI/navigation/target/look/jump state; survives new program
  runs while active, clears on explicit `enableAI`/source teardown/invalidation; no entity or module
  NBT persistence for AI disable; committed effects are not rolled back.
- Disabled/missing module entries remain inertly preserved on load; no auto-prune in K3.

Implemented in K4:
- Advanced capability gates become opt-out: `controlTeleportEnabled`, `controlExplodeEnabled`,
  `controlShootEnabled`, `controlPropelEnabled` and `controlTargetingEnabled` default `true`;
  setting a gate `false` disables that action. `controlEnabled=true` remains the physical-module
  opt-out master gate (default true).
- Real `swing` attacks entities for both player and mob hosts; block digging is deferred to K5a.
- Real `use` interaction is player-host-only and covers held-item right-click, block/entity item
  callbacks, and bounded charge/release/completion (bows, food, potions, shields, etc.), with
  protection/no-edit/reach and durability handling; block GUI-opening interactions are excluded
  initially.
- Add opt-out `controlSwingAttackEnabled=true` and `controlUseWorldInteractionEnabled=true`;
  `false` restores K3 animation-only behavior.
- K4 requires explicit default-on and opt-out automated/game-test runs plus Computer 34 manual runs;
  AI method expansion moves to K5b; the K6 external-mod seam is hard-deferred and hybrid CC side exposure is deferred beyond it.

Resolved in K5 planning:
- K5 is split into **K5a** (deferred interaction: block digging and mob `use`) and **K5b** (AI and
  host-control expansion). The external-mod capability seam (**K6**) is **hard-deferred and not
  planned**; hybrid CC side-peripheral exposure moves to **K8/later** (originally tracked as K7/later;
  K7 is now Remote Neural Links).
- Committed vanilla state changed by capability/vitals actions persists after module invalidation;
  only runtime override state is restored/stopped.
- `damage`/`heal` are included in K5b behind opt-out `controlVitalsEnabled=true` with capped
  amounts, consistent with the other K5b config gates.
- All K5b methods belong to the catch-all Neural Control module/Neural Control Chip; no `senses`/
  `behavior` extraction is planned (see the K5b rename decision below).
- `follow(target [, distance])` accepts a player name or numeric entity id plus an optional bounded
  distance; `guard(x, y, z, radius)` uses host-relative offsets and `guard(radius)` anchors at the
  current position, with bounded radii.
- Block digging uses dedicated `dig(duration)`/`stopDigging()` methods rather than overloading
  `swing`; mob `use` is limited to explicit capability paths because 1.7.10 item-use callbacks are
  `EntityPlayer`-bound.

Resolved in the K5b rename/follow-up decision:
- The K5b master gate `[neural] controlEnabled` defaults to `true` (opt-out), requiring the Neural
  Control Chip item/allowlist and support checks.
- The catch-all module and item are **Neural Control Module / Neural Control Chip** (`fuzziperipherals:neural_control`
  and `neural_control_chip`); no legacy kinetic module/item alias is kept.
- Cross-player neural access, multi-host/swarm lease association, infection/swarm mechanics and remote
  input/chat are moved to the global post-release backlog in [`STRETCH-GOALS.md`](STRETCH-GOALS.md).
- Hybrid CC side-peripheral exposure remains deferred to K8/later; K6 external-mod capability seam stays
  hard-deferred (not planned) and is tracked with the post-release stretch goals.

Resolved and implemented in K7 (`feature/neural-remote-links`):
- Exclusive owner-only remote Neural Links use a physical `fuzziperipherals:neural_link` module on both
  the worn player controller interface and the attached mob endpoint interface, exposed through
  `neural.getModule("fuzziperipherals:neural_link")` with fixed `getRole`/`getLinkCount` methods.
- Local pairing within `[neural] linkPairRange` (default `8.0`, range `1.0-32.0`) is owner-only and
  bounded by `linkMaxEndpoints` (default `8`, range `1-32`) in the server-authoritative Neural Links
  GUI (id `54`, default key `L`), which lists paired/nearby hosts with Open/Unpair/Pair/Refresh and
  pagination.
- A paired Ready host opens its existing mob terminal session with no debug connector and no post-pair
  range limit, requiring a same-dimension loaded owner-controlled host with active computer and
  reciprocal records; the debug connector remains opt-in debugging-only local (8 blocks;
  `debugConnectorEnabled=true`, default false). `[neural] linkEnabled`
  (default `true`) is the opt-out master gate. Sessions close on module removal, unwear/detach, unpair,
  death, unload, logout/dimension change and config disable.
- Sharing grants, cross-player access, player-to-player remote access, multi-host/swarm leases, remote
  input/chat, infection, hybrid CC exposure and K6 remain deferred.

## 8. References

- [`NEURAL-INTERFACE-IMPLEMENTATION-PLAN.md`](NEURAL-INTERFACE-IMPLEMENTATION-PLAN.md) - v1 neural
  interface contract and deferred phase-2 boundary.
- [`KINETIC-AUGMENT-DELTA.md`](KINETIC-AUGMENT-DELTA.md) - neural control baseline, P++ concepts, safety
  exclusions.
- [`STRETCH-GOALS.md`](STRETCH-GOALS.md) - post-release wishlist for cross-player access,
  multi-host/swarm leases and infection/swarm explorations.
- [`PERIPHERAL-RACK.md`](PERIPHERAL-RACK.md) - explicit module registry, detached storage,
  `list`/`wrap`, stale wrapper and exclusion precedent.
