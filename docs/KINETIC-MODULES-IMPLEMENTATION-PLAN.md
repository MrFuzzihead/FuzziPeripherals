# Kinetic Augment and Neural Modules Implementation Plan

Status: design decisions recorded; K0 not yet implemented. This is the phase-2 plan for
[`NEURAL-INTERFACE-IMPLEMENTATION-PLAN.md`](NEURAL-INTERFACE-IMPLEMENTATION-PLAN.md) and builds on the
scope and exclusions in [`KINETIC-AUGMENT-DELTA.md`](KINETIC-AUGMENT-DELTA.md).

The neural-interface v1 foundation (N1-N5) is complete: the item-hosted `NeuralComputer`, owner-scoped
terminal, glasses link and stable `neural`/`glasses` Lua APIs. This plan covers how augment modules
(kinetic first) attach to that host, how module data is stored, and how existing ComputerCraft
peripherals will fit in later.

## 1. Locked decisions

| Area | Decision |
|---|---|
| Primary attachment model | **Option 4 - stable `neural` API plus typed module objects.** Kinetic and future augment capabilities attach as modules exposed through `neural`, not as CC side peripherals or per-module global APIs. |
| Long-term shape | **Option 7 - hybrid.** The stable module object surface remains primary. Peripheral-shaped modules may later also provide an `IPeripheral` and optionally occupy a CC side. |
| Global Lua APIs | Keep **`neural` and `glasses` only**. Do not add per-module global APIs such as `kinetic` or `scanner`. |
| Kinetic attachment | Kinetic is the first registered module, exposed as a fixed-method Lua object from `neural.getModule("fuzziperipherals:kinetic")`. Kinetic does **not** expose a CC side peripheral or a global API. |
| Existing CC peripherals | Existing peripherals such as ender/wireless modems and sensors must be usable with the neural interface in a later phase. Follow the explicit opt-in, detached-handle `list`/`wrap` surface established by [`PERIPHERAL-RACK.md`](PERIPHERAL-RACK.md). This is **not part of K0**. |
| Peripheral item shape | Defer whether peripherals are chip/item variants or existing block items inserted into the neural interface. Do not make monitors, printers or other display/live-block/GUI peripherals wearable candidates. |
| Module storage | Store installed modules and bounded per-module data in the neural item's existing `fuzziperipherals_neural.modules` NBT compound. The item, not the CC computer save directory, is the source of truth. |
| Host scope | **Player hosts first.** Keep module context host-neutral so mob hosts can be added later without changing the Lua contract or storage schema. |
| Kinetic safety model | Explicit owner/permission checks, attach/lease state, bounded action budget or cooldowns, safe actions first, config-gated advanced actions, deterministic cleanup. Follow the exclusions in `KINETIC-AUGMENT-DELTA.md`. |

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
    kinetic.walk(0, 0.2)
end
```

`getCapabilities()` may report module capability groups and module IDs, but it does not replace
`listModules`/`hasModule`/`getModule`.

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
  method composition on `NeuralHostAdapter`.
- Config gates for module allow/deny lists, maximum installed modules, per-module data limits and
  future advanced kinetic capabilities.

### 3.4 Module storage

The neural item owns module state in `fuzziperipherals_neural.modules`. Initial proposed schema
(final field names to be locked during K0 implementation):

```text
fuzziperipherals_neural:
  modules:
    schema: 1
    installed:
      "fuzziperipherals:kinetic": { ...bounded module data... }
```

Rules:

- `schema` versions the module container; unknown newer schemas are treated as inert rather than
  guessed at.
- `installed` is a bounded map keyed by stable module ID, not a free-form list of arbitrary
  objects.
- Enforce a maximum installed module count (`neuralMaxModules`, proposed default 5), maximum module
  ID length (64 characters), and maximum serialized data per module (`neuralMaxModuleDataBytes`,
  proposed default 4096 bytes).
- Reject null/empty/duplicate IDs and malformed data without mutating existing valid entries.
- Removing a module prunes its entry and data. Disabled or missing modules remain inert and cannot
  execute; decide during K2 whether to preserve their data across config toggles or prune on load.
- Module data survives unwearing, item drops, world restart and CC computer recreation because it is
  item NBT, not `ServerComputer` state.
- Never copy module data from another item automatically. Duplicate/ambiguous neural item identity
  rules from the neural plan still apply first.
- This NBT map is the initial storage contract. Adding module item inventories/GUI slots later must
  migrate or wrap this schema rather than creating a second source of truth.

## 4. Peripheral strategy (later phase, not K0)

The hybrid target keeps typed neural modules primary while allowing existing peripherals to become
neural augment hardware later.

### 4.1 Desired behavior

- Existing peripherals such as ender/wireless modems and sensors should eventually be usable from a
  worn neural interface.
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

Deferred decisions for the peripheral phase:

1. **Item shape:** dedicated tiny chip/item variants for modem/sensor functionality versus allowing
   existing block items to be inserted. Item variants fit the wearable fiction but require recipes,
   textures, models and bridging; block insertion is easier but reads poorly (“a block in my brain”).
2. **Exposure surface:** a neural `listPeripherals`/`wrapPeripheral`-style typed wrapper is the
   natural rack-style surface. Option 7 additionally allows a peripheral module to provide a stable
   `IPeripheral`, optionally mapped to one of CC's six fixed sides.
3. **Side mapping:** if CC sides are used, each side holds at most one peripheral, mapping is fixed
   and documented, and dynamic aggregated method lists are not allowed.
4. **Kinetic separation:** kinetic never becomes a side peripheral. Peripheral modules are additive
   hardware/capability modules, not the kinetic attachment mechanism.

None of this is required for K0 or for the first kinetic runtime slice.

## 5. Kinetic module scope

Kinetic is the first module registered through the new seam, using a typed module object and the
stable `fuzziperipherals:kinetic` ID.

Initial contract principles from `KINETIC-AUGMENT-DELTA.md`:

1. **Player hosts first.** Mob navigation/targeting controls are a later host extension using the
   same module context and lease model.
2. **Explicit permission and lease state.** The owner must match the neural host owner; control
   requires an active worn host and explicit control state. No implicit permanent control.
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

### K0 - Module seam and storage

Scope:
- Add the internal module registry and host-neutral module context contract.
- Add bounded `modules` NBT schema, validation, persistence and prune-on-removal.
- Extend `neural` with `listModules`, `hasModule`, `getModule` and typed stale-safe module objects.
- Add unit/game tests for schema bounds, malformed/duplicate IDs, stale handles, unwear/restart
  persistence, config gating and absent module behavior.
- Keep kinetic actions, module items/GUI and peripheral bridging out of K0.

Acceptance: a test module can be registered, listed, retrieved and invoked through `neural`, then
cleanly invalidated on removal/unwear without touching CC side peripherals or dynamic adapter
methods.

### K1 - Kinetic runtime

- Register `fuzziperipherals:kinetic` as the first real module.
- Implement player-host context, owner/lease checks, budget/cooldown accounting and safe actions.
- Expose fixed kinetic methods through `getModule`; add capability/config gates and deterministic
  cleanup.
- Add unit tests and game tests for authorization, stale handles, budgets, cleanup and disabled
  config; add manual validation using computer 34 where applicable.

For early validation, kinetic may be enabled as a built-in/config-gated module before installable
module items exist; the Lua contract and storage schema must remain the same when item installation
is added.

### K2 - Install/removal UX

- Decide and implement the player-facing way to install kinetic (and later modules): item variants
  and/or module slots/GUI.
- Keep the item NBT schema as the source of truth or migrate it explicitly.
- Add removal/return behavior, tooltip/tab/recipe coverage and persistence tests.

### K3 - Kinetic expansion and mob hosts

- Add additional safe actions and config-gated advanced actions with permissions, cooldowns and
  audit behavior.
- Extend the host-neutral module context to mob hosts once the player contract is stable.
- Cover AI/navigation restoration and host-change cleanup.

### K4 - Peripheral modules (hybrid stretch)

- Add explicit opt-in peripheral module registry using the rack-style detached handle, saved tile
  NBT, `list`/`wrap` and stale-handle semantics.
- Implement ender/wireless modem and sensor support in the chosen item shape (chip variants,
  block-item insertion or both).
- Optionally expose stable `IPeripheral` modules on fixed CC sides; never aggregate dynamic module
  methods onto one peripheral.
- Keep peripheral support out of K0 and independent of the kinetic Lua contract.

## 7. Open decisions for later phases

- Exact kinetic safe/advanced action list, numeric ranges, budget/cooldown defaults and server
  config keys.
- Whether the first kinetic UX is a module item, a module slot/GUI, or config-gated built-in
  activation.
- Peripheral item shape: tiny item variants versus existing block insertion.
- Whether peripheral modules are exposed only through neural wrappers, or also through optional CC
  side peripherals.
- Whether disabled/missing module data is preserved inertly or pruned on load.
- Exact config defaults for `neuralMaxModules`/`neuralMaxModuleDataBytes` and module allow/deny
  lists.

## 8. References

- [`NEURAL-INTERFACE-IMPLEMENTATION-PLAN.md`](NEURAL-INTERFACE-IMPLEMENTATION-PLAN.md) - v1 neural
  interface contract and deferred phase-2 boundary.
- [`KINETIC-AUGMENT-DELTA.md`](KINETIC-AUGMENT-DELTA.md) - kinetic baseline, P++ concepts, safety
  exclusions.
- [`PERIPHERAL-RACK.md`](PERIPHERAL-RACK.md) - explicit module registry, detached storage,
  `list`/`wrap`, stale wrapper and exclusion precedent.
