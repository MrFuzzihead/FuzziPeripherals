# FuzziPeripherals — Master Plan

> **Status:** release preparation complete; first release pending packaging/tagging. This document is the source of truth for *what* the mod is and *why*. Feature-level decisions live in [FEATURE-MATRIX.md](FEATURE-MATRIX.md); shipped content lives in [CONTENT-CATALOGUE.md](CONTENT-CATALOGUE.md), and config in [CONFIG.md](CONFIG.md).

## 1. Vision

One standalone 1.7.10 Forge mod that gives a ComputerCraft player everything the peripherals
ecosystem needs:

- a **generic adapter layer** so ordinary blocks (chests, tanks, machines, reactors, boilers,
  nodes, …) become useful peripherals without per-block Java;
- a **curated set of specific peripherals and items** for the jobs ComputerCraft does not cover
  (sensors, item selection, teleporting turtles, player access, glasses/neural access, …);
- **turtle and pocket-computer upgrades** that extend what a turtle can do without replacing
  ComputerCraft;
- **integrations** with the common 1.7.10 tech-pack mods;
- **in-game documentation** so a Lua programmer can discover all of it from the computer.

It replaces the overlapping parts of four mod families, not ComputerCraft itself. It is a
ComputerCraft add-on first; GTNH is a supported pack, not a dependency. ComputerCraft 3.x
already ships the wired network, generic `inventory` / `fluid_storage` / `energy_storage`
peripherals, `pushItems` / `pullItems`, speaker/chatbox blocks, pocket upgrades and a public
turtle-upgrade API. FuzziPeripherals fills the gaps instead of re-implementing those.

## 2. Goals

| # | Goal |
|---|---|
| G1 | One jar, one config, one creative tab, one docs system — not five overlapping mods. |
| G2 | Generic adapters for vanilla and modded blocks, merged through ComputerCraft's provider/decorator. The proxy block is closed by design; CC's full-block wired modem handles remote access. |
| G3 | Reimplement the genuinely unique content: CCTweaks Tool Host/Manipulator, OpenPeripheral sensor/metadata/selector, Peripherals++ automation and turtle upgrades. |
| G4 | Keep the public surface small and stable: a documented adapter API, turtle/pocket upgrade registry, and a separate API package. |
| G5 | Work on a dedicated server with no client-only classes loaded; all rendering stays behind `@SideOnly(Side.CLIENT)`. |
| G6 | Be safe by default: block protection respected, rate limits on chat/speaker, no unbounded scans, no world access off the main thread. |
| G7 | Be testable: headless unit tests, real-server game tests, a smoke boot, and an in-world self-test. |
| G8 | Stay MIT. Reimplement the behaviour of every source mod (including MIT ones) as new code; do not copy code or assets by default. |

## 3. Non-goals

| # | Non-goal | Why |
|---|---|---|
| N1 | Reimplement ComputerCraft's wired network, modems, cables, monitors, printers or disk drives. | CC 3.x already provides them better than the old CCTweaks network graph. |
| N2 | OpenComputers support. | Out of scope; a pack that needs OC can keep OpenPeripheral. |
| N3 | Replace ComputerCraft's `inventory`, `fluid_storage` or `energy_storage` types. | They are native and other mods rely on them. Extend through the decorator instead. |
| N4 | Copy Peripherals++ source or textures. | GPLv2 license incompatibility; see §9. |
| N5 | A dedicated AI chat block. | No external service dependency; optional self-hosted `/fuzzip/localai` Lua helper only. |
| N6 | A custom TTS block/helper. | ComputerCraft's native `cc.audio.tts` plus optional FuzziTTS covers speech; no add-on TTS block. |
| N7 | A bespoke world converter. | Use Postea for like-block/item migration (§8.2); coexist until the user migrates. |
| N8 | Mixins in the first release. | One access transformer is enough for the Tool Host; add mixins only for a concrete gap. |

## 4. Design principles

1. **ComputerCraft is the platform, not the enemy.** Use the public CC API
   (`IPeripheral`, `IPeripheralProvider`, `ITurtleUpgrade`, `IPocketUpgrade`,
   `ILuaContext`, `MethodResult`) and only reach into CC internals when there is no public way
   to do the job.
2. **Adapters, not special cases.** If a behaviour can be expressed against a Forge interface
   (`IInventory`, `IFluidHandler`, `IEnergyHandler`, `IReactor`, `IBeeHousing`, …), it belongs in
   an adapter, not in a bespoke tile.
3. **Additive by default, override only with consent.** The decorator can merge adapter methods onto an
   existing peripheral; it must not silently change what `peripheral.wrap("left")` already does.
4. **Everything documented at runtime.** Every method has a name, argument list, return type and
   description available from Lua (`getAdvancedMethodsData`, `/fuzzip/docs`).
5. **Stable ids.** Turtle and pocket upgrade ids are stored in world/item NBT. Pick once, never
   renumber. Blocks/items use registry names, not numeric ids, in code.
6. **Main thread for world access.** Peripheral methods run on the computer thread; any world
   mutation or tile read goes through `ILuaContext.executeMainThreadTask` (or
   `issueMainThreadTask` + `MethodResult` for waits).
7. **Fail closed.** Bad arguments raise `LuaException` with a useful message. A missing mod, a
   disabled feature or a protected block returns `false`/`nil` rather than corrupting state.
8. **No silent duplication of old block ids.** FuzziPeripherals registers its own namespaced ids;
   old registry names are never reused. Remove the five old mods before applying Postea migration;
   a legacy source still loaded is skipped so live content is never rewritten underneath it.

## 5. Architecture at a glance

```
com.mrfuzzihead.fuzziperipherals
├── FuzziPeripherals              @Mod entry point, lifecycle only
├── Config                        Forge config + in-game config GUI
├── bootstrap/
│   ├── IModule, ModuleRegistry   phased init (preInit/init/postInit/serverStarting)
│   └── Modules                   built-in module list, ordered
├── api/                          public, documented surface (no implementation detail leaks)
│   ├── adapter/                  @ScriptCallable, @Arg, @ReturnType, IAdapter, ...
│   ├── peripheral/               adapter-engine entry points over CC's IPeripheral/GenericCombinedPeripheral
│   ├── turtle/                   upgrade registry helpers
│   └── pocket/                   upgrade registry helpers
├── core/
│   ├── adapter/                  annotation scanning, method composition, execution
│   ├── converter/                Lua <-> Java type conversion (ItemStack, FluidStack, UUID, ...)
│   ├── meta/                     item/entity metadata providers
│   ├── peripheral/               provider (claim tiles), decorator (extend resolved ones), container, docs
│   ├── turtle/                   TurtleUpgradeBase, TurtlePeripheralBase, registry
│   ├── pocket/                   PocketUpgradeBase, registry
│   ├── config/                   categories, validation, config GUI factory
│   ├── network/                  SimpleNetworkWrapper packets (client effects only)
│   ├── command/                  /fuzziperipherals modules|config|dump|docs|selftest
│   ├── doc/                      method metadata -> Lua table + resource mount
│   └── util/                     main-thread helper, inventory/fluid/energy helpers, NBT keys
├── content/
│   ├── base/                     BlockBase, TileBase, ItemBase, creative tab
│   ├── sensor/                   sensor block + turtle upgrade
│   ├── environment/              environment sensor block + turtle upgrade
│   ├── selector/                 item selector block, GUI, renderer, adapter
│   ├── rack/                     peripheral rack
│   ├── player/                   player interface / PIM
│   ├── teleporter/               teleporter anchor + linker/upgrade
│   ├── debug/                    debug peripheral
│   ├── glasses/                  glasses, keyboard, hosts, surfaces/renderers
│   ├── neural/                   neural interface, module bay, neural control/links
│   ├── turtle/                   turtle utility upgrades
│   └── pocket/                   pocket container + motion detector upgrades
├── integration/
│   ├── IntegrationModule, IntegrationRegistry
│   ├── vanilla/ ae2/ ic2/ railcraft/ thaumcraft/ forestry/ cofh/ buildcraft/
│   ├── mfr/ enderstorage/ mystcraft/ tmechworks/ computercraft/
│   └── ...
├── client/                       GUI, TESR, docs/NEI rendering, key bindings
└── compat/postea/                optional Postea 1.4.0 world migration mappings/transformers
```

### 5.1 Adapter engine

A deliberately small, OpenPeripheral-compatible subset. The annotation names match
OpenPeripheral's so the MIT adapter classes can be ported mechanically. This is **source-level
porting compatibility**, not a binary replacement for the `OpenPeripheralApi` jar; third-party
mods built against OpenPeripheral keep using OpenPeripheral.

```java
@PeripheralTypeId("sensor")
@FeatureGroup("fuzziperipherals-sensor")
public class AdapterSensor implements IPeripheralAdapter {

    @Override public Class<?> getTargetClass() { return ISensorEnvironment.class; }
    @Override public String getSourceId() { return "fuzziperipherals_sensor"; }

    @ScriptCallable(returnTypes = ReturnType.TABLE,
                    description = "Get the ids of all entities of a type in range")
    public List<Integer> getEntityIds(ISensorEnvironment env,
        @Arg(name = "type") SupportedEntityType type) { ... }
}
```

Pipeline:

```
Tile/Entity/ItemStack
   │
   ▼
AdapterRegistry.find(targetClass)  ──►  ordered list of IAdapter
   │
   ▼
MethodComposer.compose(adapters)   ──►  IndexedMethodMap (name -> LuaMethod)
   │
   ▼
GenericCombinedPeripheral.create(modules, target)   // CC's, not ours
   ├─ getType()             from @PeripheralTypeId or target
   ├─ getTypes()            IMultiTypePeripheral: primary + legacy aliases
   ├─ getMethodNames()      cached, stable order
   ├─ callMethodResult()    arg conversion -> main-thread task -> result conversion
   ├─ attach/detach()       forwarded to child peripherals/adapters
   ├─ equals()              target identity + method set
   └─ getTarget()           IPeripheralTargeted
```

Key components:

| Component | Responsibility |
|---|---|
| `@ScriptCallable` | Marks a method callable from Lua; carries name/description/return types |
| `@Arg`, `@Optionals` | Argument names, descriptions, optional/nullable markers |
| `@Env` | Injects `IComputerAccess`, `ILuaContext`, `IArchitectureAccess`, `Index` |
| `@Asynchronous` | Method may suspend via `MethodResult` |
| `@Property`, `@IndexedProperty` | Getter/setter properties exposed as Lua methods |
| `IPeripheralAdapter` | Adapter contract: `getTargetClass()`, `getSourceId()` |
| `AdapterRegistry` | Class → ordered adapters, duplicate-source guard, blacklist |
| `MethodComposer` | Reflection scan, overload/alias resolution, collision detection |
| `LuaMethod` | One callable method: metadata, arg coercion, executor |
| `LuaTypeConverter` | Inbound/outbound conversion with a recursion guard |
| `MainThread` | `issueMainThreadTask` + `MethodResult.task` wrapper |
| `DocRegistry` | Builds `getAdvancedMethodsData()` tables and `/fuzzip/docs` |

Argument conversion supports at minimum: primitives, `String`, `Enum`, `UUID`,
`ItemStack`, `FluidStack`, `FluidTankInfo`, `List`, `Set`, `Map`, `Index` (1-based),
`ForgeDirection`, `NBTTagCompound`, `GameProfile`. Outbound conversion supports the same plus
tables and `ILuaObject` wrappers. `null` is only accepted where the argument is explicitly
nullable; otherwise it raises a Lua error naming the argument.

### 5.2 Peripheral types: generic vs specific

| Kind | Implementation | Examples |
|---|---|---|
| **Specific** | A block/turtle/pocket peripheral with a hand-written adapter class and a stable type name | `sensor`, `item_selector`, `tool_manipulator`, `chat_box` |
| **Generic** | An adapter registered against an interface/class; the provider builds a composite on demand | `IInventory`, `IFluidHandler`, `IEnergyHandler`, `IReactor`, `IBeeHousing` |
| **Proxy (closed by design)** | A block that would wrap an adjacent peripheral and merge adapter methods locally. The provider/decorator covers local composition and CC's full-block wired modem covers remote access, so no block is built. | — |
| **Rack** | A block that stores several peripheral modules and exposes them as Lua objects | `peripheral_rack` |
| **Integration** | An adapter module registered only when a mod is present | `ae2_network`, `ic2_reactor`, `railcraft_boiler` |

The crucial rule: **generic adapters do not invent a new type when CC already has one.** A chest
is still `inventory`; a tank is still `fluid_storage`; an RF cell is still `energy_storage`. The
decorator adds methods to those objects rather than replacing them.

Composite peripherals also implement CC's `IMultiTypePeripheral`, so a single peripheral can answer
to its new `snake_case` type **and** the old Peripherals++/OpenPeripheral type names. That is how
existing Lua programs survive the migration; see
[CONTENT-CATALOGUE.md § Legacy type aliases](CONTENT-CATALOGUE.md#111-legacy-type-aliases).

### 5.3 The Peripheral Proxy is closed by design

The proxy was the pre-3.4 workaround for a provider that could not see or extend an inventory tile. ComputerCraft 3.4
changed that: the provider and decorator compose the adapter methods onto the native peripheral, and CC's full-block
wired modem transports that resolved peripheral over the network. A proxy would duplicate local composition and add no
reach, so it is not planned.

A future per-block opt-in remains a policy feature, not a missing capability. Revisit only if a concrete requirement or
a third-party provider/decorator conflict appears; the proxy-specific collision and refresh code is not part of this
project.

### 5.4 Turtle and pocket upgrades

```
TurtleUpgradeRegistry
 ├─ stable id from config (400..499 by default)
 ├─ duplicate/out-of-range validation at preInit
 ├─ TurtleUpgradeBase: adjective, type, crafting item, icon, update()
 └─ TurtlePeripheralBase: ITurtleAccess + TurtleSide + position + computer set

PocketUpgradeRegistry
 ├─ stable id from config (20..29 by default, CC reserves < 7)
 ├─ PocketUpgradeBase: adjective, crafting item, createPeripheral/update
 └─ PocketPeripheralBase: IPocketAccess + position
```

Turtle upgrades are `TurtleUpgradeType.Tool` only when they actually perform a tool action
(Tool Host/Manipulator, shears). Everything else is `TurtleUpgradeType.Peripheral` so it does
not interfere with `turtle.dig()` / `turtle.attack()`.

### 5.5 Documentation system

Every peripheral exposes:

```lua
local p = peripheral.wrap("left")
local docs = p.getAdvancedMethodsData()
-- docs[methodName] = { description, source, returnTypes, args = { { name, type, optional, description } } }
```

and the mod mounts:

```
/fuzzip/docs              -- list/describe methods (OP `docs` program port)
/fuzzip/multiperipheral   -- merge several peripherals behind one object
/fuzzip/examples/*.lua    -- one example per peripheral type
/fuzzip/README            -- what the mount is
```

The same metadata feeds NEI later (`assets/fuzziperipherals/docs/**`), so there is one source of
truth for in-game help.

## 6. The ComputerCraft constraints that shape everything

### 6.1 Provider order and "shadowing"

`ComputerCraftAPI.registerPeripheralProvider` **appends** to a list, and
`ComputerCraft.getPeripheralAt` returns the **first non-null** result. ComputerCraft's own
`DefaultPeripheralProvider` returns:

1. `IPeripheralTile` (CC's own blocks),
2. computers/turtles,
3. an `inventory`, `fluid_storage` or `energy_storage` peripheral for any `IInventory`,
   `IFluidHandler` or supported RF/energy tile (a `GenericCombinedPeripheral` when several apply).

**Registration order is a load-order property, not a fixed fact.** ComputerCraft-Legacy 3.5+ also
separates a generic-provider layer that runs after an add-on's provider. FuzziPeripherals registers
its provider in **`preInit`** and its decorator in `init`, claims non-native tiles, and extends
composites CC already resolved. CC's `GenericCombinedPeripheral.create` provides the merge
primitive, and CC's full-block wired modem handles remote access. No proxy block is needed.

Consequences:

- The `preInit` provider claims only tiles with a registered adapter; unclaimed blocks behave
  exactly as stock. This is the scoped provider decision in [D4](#11-decisions).
- A tile we claim must retain its native ComputerCraft module. The implementation builds the
  native `inventory` / `fluid_storage` / `energy_storage` surface through the provider/decorator
  rather than touching CC internals.
- Our own custom tiles must **not** implement `IInventory`/`IFluidHandler` on the tile if they need
  a custom peripheral type. Put the inventory in a non-tile holder or expose a dedicated adapter.
- Foreign machines that are `IInventory` are reached through the decorator extending the peripheral
  CC already resolved. The full-block wired modem handles remote access; no proxy block is built.
Do **not** try to register a provider before CC by declaring `before:ComputerCraft`; it would
conflict with the hard dependency and force CC class initialisation before its config exists.
`preInit` registration plus a hard `required-after` is the supported route.

Optional future mode: a config-gated "rich provider" that registers before CC (via a tiny
load-order shim) and returns composites for all inventories. It is explicitly **not** in the first
release because it changes the behaviour of every chest on the server.

### 6.2 Threading and suspension

- Peripheral methods run on the computer thread. Reading a `TileEntity` or changing the world
  must happen on the server thread.
- `IPeripheralProvider`/`IPeripheralDecorator` may also run on a Computer Worker thread. They must
  be thread-safe, must not mutate the world or load chunks, and should cache expensive per-tile work.
- `ILuaContext.executeMainThreadTask(task)` returns a `MethodResult`; the Lua call suspends and
  resumes when `task_complete` arrives.
- `issueMainThreadTask(task)` is fire-and-forget; use it for effects that do not need a result.
- A method that waits for an event (Tool Manipulator `use(duration)`, chat wait, AI) returns
  `MethodResult` and must be marked `@Asynchronous`.
- Never use `Thread.sleep`, never block the computer thread, never call `pullEvent` (it no longer
  exists in CC 3.x).

The adapter engine wraps every world-touching method in a main-thread task by default. Pure methods
(string formatting, math) can opt out with `@NoMainThread` later if profiling shows a need.

### 6.3 Turtle and pocket ids

- Turtle upgrade ids are `int`s stored in turtle NBT. CC uses its own low ids; mods use
  `64..32766` (CC stores ids in a short; `32767` is rejected). We reserve **400..499** and validate
  uniqueness at startup.
- Pocket upgrade ids are `int`s stored in pocket NBT. CC reserves `< 7`; we reserve **20..29**.
- Changing an id orphans existing turtles/pockets. Ids are part of the public contract and are
  documented in [CONTENT-CATALOGUE.md](CONTENT-CATALOGUE.md).
- `getCraftingItem()` must be stable; it is how the upgrade is installed and returned.

### 6.4 CC API facts worth remembering

- `IPeripheral.callMethodResult(...)` is what the Lua bridge calls. Override it; the default
  delegates to `callMethod`, which loses the `MethodResult` suspension shape.
- `ILuaContext.executeMainThreadTask(task)` returns a `MethodResult`; `issueMainThreadTask` is
  fire-and-forget. Never `Thread.sleep`, never `pullEvent` (removed in CC 3.x).
- `IComputerAccess.getAttachmentName()` throws when the computer is detached. Track attached
  computers in a set; do not call it from `detach`.
- `IPeripheralTargeted.getTarget()` lets CC associate a peripheral with its tile; implement it on
  composites and proxies.
- `IMultiTypePeripheral.getTypes()` is how one peripheral answers to several `peripheral.find`
  names; the first entry must equal `getType()`.
- `IPeripheral.equals` is used to decide whether a peripheral changed. Return a stable comparison
  (target position + method set), not identity.
- `DefaultPeripheralProvider` returns `IPeripheralTile` before generic inventory/fluid/energy;
  that is the shadowing order in §6.1.
- `Computer.setPeripheral` keeps the **existing** peripheral object when `existing.equals(next)`
  holds, and `PeripheralAPI.PeripheralWrapper` caches the type and method names at construction. A
  peripheral whose method set changes without its `equals` changing is never re-attached.
- `pushItems`/`pullItems` find the peer through `IComputerAccess.getAvailablePeripherals()` plus
  `IPeripheralTargeted.getTarget()`, and `pushFluid`/`pullFluid` do the same through
  `IFluidHandlerPeripheral`. Any wrapping peripheral must forward the target, or item and fluid
  transfer silently stops working.

### 6.5 Block protection and permissions

- Dig/place/interact through the Tool Host must call `ComputerCraft.isBlockEditable` exactly as
  CC's own turtle commands do.
- Respect CC's `turtleDisabledActions` (`dig`, `place`, `attack`, `swing`, `tool`).
- Player-inventory access (PIM/player interface) requires an explicit permission card or a config
  opt-out; never expose an arbitrary player's inventory by default.
- Chat/speaker methods get a per-peripheral rate limit and a range clamp.

## 7. Content model

### 7.1 Tiers

| Tier | What | Why |
|---|---|---|
| **T0 Core** | Module registry, config, provider, adapter engine, docs, command, self-test | Everything else depends on it |
| **T1 Generics** | Inventory/fluid/energy/machine adapters, metadata, block/entity sensors | The "generic peripherals" promise |
| **T2 Signature blocks** | Sensor, environment sensor, selector, tool manipulator, rack, player interface, teleporter, ticket machine, ME Bridge | The unique content worth installing the mod for |
| **T3 Turtle/pocket** | Compass, XP, shears, feeder, gardener, sign reader, dispenser, chunk loader, environment sensor, player sensor, ridable, pocket container, motion detector | The "turtle upgrades" promise |
| **T4 Integrations** | AE2, IC2, Railcraft, Thaumcraft, Forestry, CoFH/TE, BuildCraft, MFR, EnderStorage, Mystcraft, TMechanics, vanilla | The standalone modpack value; GTNH gets these for free |
| **T5 Wearables** | Terminal glasses, wireless keyboard and computer-bound host; neural interface/glasses link (N1–N5); neural module seam/control/remote links (K0–K5b, K7); nano bots and cross-player sharing deferred | High effort, high novelty; implemented for the first release |
| **T6 Polish** | NEI docs, config GUI, examples, optional Postea migration | Quality of life |

### 7.2 What "generic" means in practice

A generic peripheral should answer questions a Lua programmer actually asks:

- *What is in this machine?* `list`, `getItemDetail`, `getItemLimit`, `find`, `count`
- *What is it doing?* `isRunning`, `getProgress`, `getEnergy`, `getTank`, `getHeat`
- *What can I change?* `setSide`, `setRedstoneControl`, `setFrequency`, `setFacing`
- *What is around it?* `getBlock`, `getEntities`, `getPlayers`, `scan`
- *What is this item?* `getName`, `getOreDict`, `getTags`, `getEnchantments`, `getFluid`

Not every machine has every answer. The adapter reports only what the target interface supports,
and `getAdvancedMethodsData` tells Lua what exists.

## 8. Compatibility strategy

### 8.1 Old mods and migration

FuzziPeripherals registers only its own namespaced ids. There is no automatic overlap-disable
switch: packs either remove the old mods for a replacement install, or keep them until they
migrate. The optional Postea module checks `Loader.isModLoaded` for the five legacy mod families
and skips their mapping groups while the source is still loaded:

| Legacy mod family | Mod ids | Migrated data |
|---|---|---|
| CCTweaks | `cctweaks` | debug block, Tool Host/Manipulator, computer upgrade |
| OpenPeripheral | `OpenPeripheralCore`, `OpenPeripheral`, `OpenPeripheralIntegration` | sensor, selector, PIM, ticket machine, glasses/keyboard, upgrade IDs |
| Peripherals++ | `PeripheralsPlusPlus` | player sensor, environment scanner, teleporter/T2, player interface, rack/container, ME Bridge, upgrades and item payloads |

When all five source families are removed and a target module is enabled, Postea registrations map
verified legacy registry names, tile entities, NBT payloads and upgrade IDs in place. Mapping is
all-or-nothing for complex blocks/items: unresolved or unsupported data is left unchanged with a
warning rather than deleted. See [MIGRATION.md](MIGRATION.md) for the full matrix and limitations.

### 8.2 New worlds, replacement worlds and existing worlds

- **New worlds:** install FuzziPeripherals with ComputerCraft-Legacy 3.5+; no migration is needed.
- **Existing worlds:** remove the five old mods, install optional Postea 1.4.0 with
  FuzziPeripherals, and boot a world copy first. Postea's block/item/TE managers and stamped
  `VersionedStackTransformer` handle mapped content and turtle/pocket upgrade ids. Postea is never
  bundled or required at runtime; disabling the migration module leaves worlds untouched.
- **Old source still installed:** mapping groups for that source are skipped, so Postea never
  rewrites live old content. Remove the source mod and restart to migrate its data.
- **Deliberately unmapped content:** dropped, deferred or superseded old blocks/items are preserved
  and reported as missing; they are never silently converted to a misleading target.
- A bespoke in-mod world converter is out of scope unless Postea proves insufficient.

Do not register blocks under the old mods' registry names. That would collide with the replacement
and make crash reports unreadable; map them through Postea instead.

### 8.3 Removing the old mods

The release replaces the supported feature surface of CCTweaks-Legacy, OpenPeripheral
(Core/Addons/Integration) and Peripherals++ and documents deliberate drops and deferred work:

| Old mod | Replacement coverage | Deliberately not replaced in the first release |
|---|---|---|
| CCTweaks | Tool Host/Manipulator, computer upgrade, debug peripheral, config GUI, selftest, NEI docs, Portal Gun interaction | Network features superseded by CC 3.5; Debug Wand superseded by CC debug tooling |
| OpenPeripheral Core | Adapter engine, providers/decorator, converters, metadata, docs, properties/object adapters, OPCore compatibility | OpenComputers path; `@ExposeInterface` dynamic proxies |
| OpenPeripheral Addons | Sensor, item selector, PIM/player interface, ticket machine, glasses/keyboard/hosts, item selector Postea migration | Legacy glasses bridge/proxy blocks and OPA terminal-id API; optional W4b rendering stretch items in [GLASSES-IMPLEMENTATION-PLAN.md](GLASSES-IMPLEMENTATION-PLAN.md) §9 |
| OpenPeripheral Integration | All 30 in-scope mod groups, including MFR, Mystcraft v2 and Tinkers' Mechworks | Mystcraft v1; OpenComputers-only adapters |
| Peripherals++ | Sensor, environment sensor, player interface, teleporter, note-block adapter, ME Bridge, Forestry analyzers, rack/pocket container, compass/XP/shears/feeder/gardener/dispenser/chunk-loader/sign-reader/ridable/pocket motion upgrades | Barrel/tank, RF charger, villager profession (hard deferred); ore dictionary, ProjectRed/BluePower tools, interactive sorter, resupply and Drop Collector (dropped/covered); TTS via native CC + FuzziTTS; AI via optional `/fuzzip/localai`; nano-bot capability seam K6 hard-deferred |

A pack can remove all five old mods for a new world or (with Postea) migrate an existing world.
The full five-mod gate is tracked in [FEATURE-MATRIX.md § J](FEATURE-MATRIX.md#j-full-five-mod-decommission-gate).
## 9. Licensing

| Source | License | Can we copy code? | Can we copy assets? |
|---|---|---|---|
| CCTweaks-Legacy | MIT | Yes, with copyright notice | Yes, with notice |
| OpenPeripheral | MIT | Yes, with copyright notice | Yes, with notice |
| OpenPeripheral-Addons | MIT | Yes, with copyright notice | Yes, with notice |
| OpenPeripheral-Integration | MIT | Yes, with copyright notice | Yes, with notice |
| Peripherals++ | **GPLv2** | **No**, not into an MIT project | **No** |
| ComputerCraft-Legacy | CC Public License | Only within its terms; use the API | No |
| Plethora | MIT | Reference only by policy; a verbatim utility needs its header and NOTICE | No |
| AdvancedPeripherals | Apache-2.0 | Reference only by policy; a verbatim utility needs its header and NOTICE | No |

**Policy:** keep FuzziPeripherals MIT and treat **every** source mod as a **specification**.
Reimplement the behaviour from the documented method lists in
[SOURCE-INVENTORY.md](SOURCE-INVENTORY.md) and [CONTENT-CATALOGUE.md](CONTENT-CATALOGUE.md); do not
copy files by default, even from MIT projects. This keeps the codebase original, avoids a mixed
provenance, and makes the GPLv2 Peripherals++ boundary trivial to respect.

MIT still matters legally: if a small, clearly generic utility is copied verbatim, its copyright
header and a `NOTICE` line must be retained. If any Peripherals++ code is copied, the project must
be relicensed GPLv2 (MIT sources are GPL-compatible, so the combined work is allowed) and the
change recorded in the decision log. The preferred path is to never need that.

New code is `Copyright (c) 2026 Duncan Campbell`.

## 10. Success criteria

A first playable release is successful when:

1. A dedicated server boots with only ComputerCraft + FuzziPeripherals (no GTNH-specific
   dependencies, no OpenPeripheral family, no Peripherals++) and logs no errors;
   `/fuzziperipherals selftest` passes.
2. A computer can `peripheral.find("sensor")`, read entities/players/blocks, and see the same
   data through a full-block wired modem on a chest.
3. A turtle with the Manipulator upgrade can `use()` a tool and `dig` through the fake player,
   respecting block protection.
4. A chest + decorator exposes `inventory` methods **and** adapter methods, with no duplicate method
   names and no attach/detach churn; the same methods remain visible over a full-block wired modem.
5. Every registered peripheral has a `/fuzzip/docs` entry with args and return types.
6. Turtle/pocket upgrade ids survive a save/load round-trip; no id collisions in a pack with the
   old mods installed.
7. Unit tests, real-server game tests, Postea present/absent runs and the smoke boot all pass in CI.
8. A pack with all five old mods removed boots cleanly; only documented deferred/dropped features are absent, and optional Postea migrates existing worlds without deleting unconvertible data.

## 11. Decisions

The big direction is locked. Remaining open questions are marked **open**.

| # | Question | Decision | Status |
|---|---|---|---|
| D1 | License posture | **MIT only.** Behaviour from GPLv2 Peripherals++ is reimplemented clean-room; no code/assets copied. | Locked |
| D2 | Target audience | **Standalone ComputerCraft add-on.** GTNH is a supported pack, not a dependency or design constraint. | Locked |
| D3 | OpenPeripheral relationship | **Standalone engine.** No dependency on OP/OP Addons/OP Integration/OpenModsLib. The goal is that all five old mods can be removed. | Locked |
| D4 | Rich provider mode | **`preInit` provider, scoped**: claim only tiles we have an adapter for and return `null` otherwise, so unclaimed blocks behave exactly as stock. No proxy block: the decorator extends CC-resolved tiles, the preInit provider claims non-native ones, and the full-block wired modem handles remote access. Re-confirmed 2026-11-28: the old "deferred until the proxy proves insufficient" framing assumed `init`-only registration, which is wrong (§6.1). | Locked |
| D5 | Wearables | **Implemented for the first release.** Glasses/hosts (W0–W5c, W3b, W4a/W4b), keyboard, neural interface (N1–N5), neural modules/control (K0–K5b) and remote links (K7) are complete; the legacy bridge block is dropped/superseded. Smart-helmet HUD ideas merged into glasses; nano bots/cross-player sharing remain post-release. | Locked |
| D6 | TTS | **Not a custom block/helper.** Use ComputerCraft's native `cc.audio.tts` with optional FuzziTTS; no add-on TTS block. | Accepted (superseded by native CC direction) |
| D7 | AI chat | **No AI chat block.** Optional bundled `/fuzzip/localai` Lua helper talks only to a user-configured self-hosted OpenAI-compatible/Ollama endpoint; no default cloud service. | Accepted |
| D8 | World migration | **Postea** (optional compatibility module) for like-block/item migration; no bespoke converter. | Locked |
| D9 | API artifact | Same jar first; split a `-api` artifact only when a third party needs it. | Open |
| D10 | Mixins | None until a concrete feature requires one. One AT for the Tool Host. | Locked |
| D11 | Minimum CC | ComputerCraft-Legacy **3.5.0**. The mod declares `required-after:ComputerCraft@[3.5.0,)` because the decorator, generic-provider-last ordering, registry snapshot, coalesced peripheral sync, delayed-task pump and watchdog fixes are part of the foundation. | Locked |
| D12 | Java | Jabel, Java 8 bytecode (matches CC 3.x). | Locked |
| D13 | Generic peripheral split | Keep CC-native types in CC; addon owns richer/multi-mod/feature peripherals. See [GENERIC-PERIPHERALS.md](GENERIC-PERIPHERALS.md). | Locked |
| D14 | Upstream policy | Propose platform APIs to CC first — in order: publish the generic peripheral modules, decorator (CC-owned wrapper), energy adapter registration, then the small parity items. **Do not** ask CC for helper methods (`find`/`count`/`sort`/`getTank`/…), provider priority or a docs API; those stay add-on-only. Keep fallbacks and do not block on review. See [CC-UPSTREAM.md](CC-UPSTREAM.md). | Locked |

## 12. Decision log

| Date | Decision | Reason | Status |
|---|---|---|---|
| 2026-11-27 | Start from the GTNH boilerplate, mod id `fuzziperipherals`, package `com.mrfuzzihead.fuzziperipherals` | Matches the other MrFuzzihead forks | Accepted |
| 2026-11-27 | Use a small OpenPeripheral-compatible adapter engine rather than depend on OpenPeripheral | One jar, no OpenModsLib, full control over the CC provider | Accepted |
| 2026-11-27 | Add a first-class Peripheral Proxy block | CC's provider order shadowed every IInventory/IFluidHandler tile | Superseded by the 2026-12-03 close decision |
| 2026-11-27 | Reimplement Peripherals++ rather than copy it | GPLv2 vs MIT | Accepted |
| 2026-11-27 | No mixins in the first release; one AT for the Tool Host | CCTweaks proves the AT is sufficient | Accepted |
| 2026-11-27 | Standalone ComputerCraft add-on, not a GTNH-first mod | The mod should work in any 1.7.10 CC pack; GTNH is one consumer | Accepted |
| 2026-11-27 | No OpenPeripheral/Addons/Integration/OpenModsLib dependency | The goal is to remove all five old mods | Accepted |
| 2026-11-27 | Use Postea for like-block/item world migration | Avoids a bespoke converter and handles missing mappings safely | Accepted |
| 2026-11-27 | Defer wearables, TTS and AI chat | Keep the first release focused on generic + specific peripherals | Accepted |
| 2026-11-27 | Keep CC-native types in CC; addon owns richer peripherals | Avoids replacing `inventory`/`fluid_storage`/`energy_storage` and breaking packs | Accepted |
| 2026-11-27 | Pseudo-cleanroom all source-mod features; MIT code is reference only unless explicitly noted | Keeps the MIT codebase original and the GPLv2 boundary simple | Accepted |
| 2026-11-27 | Run a short CC upstream API spike in parallel, not as a blocking phase | The proxy is needed anyway; upstream review must not block the add-on | Accepted |
| 2026-11-28 | Register our peripheral provider in `preInit`, scoped to tiles we have adapters for | CC registers its provider in `init`; FML runs all `preInit`s first, so `preInit` registration is ahead of CC's generic modules on stock CC. Supersedes the `init`-only assumption in §6.1 and the "proxy is load-bearing" conclusion | Accepted |
| 2026-11-28 | Ask CC to publish the generic peripheral modules before the decorator API | Publishing the modules (inventory/fluid/energy + merge point) solves the common case with no new call sites, and is what upstream already exposes as `GenericSource`/`GenericPeripheralProvider`. The decorator is second | Accepted |
| 2026-11-28 | Do not upstream the inventory/fluid/energy helper methods | CC:Tweaked 1.120 has no such methods; adding them would invent a compatibility surface the fork would have to keep. They stay in the add-on composite | Accepted |
| 2026-11-28 | Build the add-on on CC's `IPeripheralDecorator` + `GenericCombinedPeripheral` instead of a bespoke `CompositePeripheral` | Both landed in CC (`feature/addon-peripheral-api`): the decorator reaches peripherals no provider can, and the merge primitive already forwards `getTarget()`, reports every type and has the `equals` semantics `Computer.setPeripheral` needs. See [CC-UPSTREAM.md §10](CC-UPSTREAM.md) | Accepted |
| 2026-12-01 | Raise the declared minimum to ComputerCraft-Legacy 3.4.0 and use `required-after:ComputerCraft@[3.4.0,)` | Phase 1 uses the decorator on the normal resolution path; a hard version bound makes an old install fail loudly rather than degrade silently. | Superseded by 3.5.0 |
| 2026-12-04 | Require ComputerCraft-Legacy 3.5.0 and remove the registry/delayed-task workarounds | 3.5.0 snapshots the registry, coalesces owned peripheral sync, resolves wired-modem local peripherals on the server thread, pumps delayed tasks, and hardens the watchdog. Keeping the old workarounds would double-pump delayed tasks and touch a now-final registry map. | Accepted |
| 2026-12-01 | Defer the `peripheral_proxy` block | The 3.4 provider/decorator covers the method surface and the wired modem covers remote access. A proxy only adds a local, per-block opt-in; no first-release feature needs it. Revisit only for a concrete opt-in or provider/decorator conflict. | Accepted |
| 2026-12-01 | Use Plethora and AdvancedPeripherals as behavioural references, never dependencies | They cover sensor/player/environment contracts, metadata-provider style and owner/plugin abstractions. The project stays MIT-only: read them as specifications and write new code; no runtime or compile dependency. See [EXTERNAL-REFERENCES.md](EXTERNAL-REFERENCES.md). | Accepted |
| 2026-12-07 | Drop the resupply station and resupply turtle | A chest/native inventory already covers the useful resupply loop; the old unlimited remote coordinate pull is a balance-sensitive convenience, not a needed capability. | Accepted |
| 2026-12-03 | Close the `peripheral_proxy` by design | The provider/decorator covers local composition and CC's full-block wired modem covers remote access. A proxy would duplicate both, so no proxy block will be built. | Accepted; replaces the proxy decision |
| 2026-12-09 | Drop the narcissistic turtle | Base ComputerCraft turtle inventory/peripheral access covers the feature set; its duck-antenna item is not needed without glasses. | Accepted |
| 2026-12-09 | Defer the FuzziPeripherals villager profession | The P++ Computer Villager and AdvancedPeripherals Computer Scientist remain useful references, but the feature is deferred to keep the current scope focused. | Accepted |
| 2026-12-09 | Keep the ridable turtle in scope | It is a wanted P++ feature; implementation requires an entity, renderer, input packets and passenger synchronization. | Accepted |
| 2026-12-09 | Merge the P++ smart helmet into the terminal-glasses track | The helmet/HUD is a surface mode, not a separate wearable stack; preserve its GUI-widget and resolution lessons in the terminal-glasses analysis. | Accepted |
| 2026-12-09 | Merge P++ nano bots into the future kinetic augment | Do not port the infection/mixin subsystem; preserve its unique instruction-budget, player-input and mob-target/navigation requirements for the kinetic-augment design. | Accepted |
| 2026-12-09 | Treat `Defer`/`Drop` labels without an explicit user decision as planning proposals | The earlier matrix used those labels as defaults; only confirmed scope decisions should be treated as settled. | Accepted |
| 2026-12-17 | Select Option 3 for the neural interface: player-only v1 item-hosted neural computer/Brain bauble; Baubles `brain` or `head` slot with no helmet fallback; fresh persistent computer ID allocated while worn and runs only while worn; owner-only access; config-gated debug hotkey terminal; owner-only glasses link through the shared binding model; N1–N5 cover the v1 scope with kinetic/addon modules deferred to phase 2 | Preserves the Plethora-style item-hosted model while keeping v1 consent/ownership/lifecycle bounded; N5 completes docs/hardening/examples without new config/protocol | Accepted |

| 2026-12-17 | Completed neural module track through K5b and K7 Remote Neural Links; cross-player sharing/swarm leases and K6 capability seam remain post-release/hard-deferred | Implements the owner-only first-release neural control surface with bounded budgets and cleanup; post-release directions are in [STRETCH-GOALS.md](STRETCH-GOALS.md) | Accepted |
| 2026-12-22 | Complete item selector parity (12-direction orientation, GUI/renderer, six Lua methods, boolean setter returns, recipe) | Restores the source mod feature and supplies Postea world/block/TE/item-stack migration in the same release cycle | Accepted |
| 2026-12-23 | Use an optional Postea-compatible migration module; no in-mod converter and no automatic old-mod overlap toggles | Postea 1.4.0 is exact-pinned and loaded only when present; every mapping group is skipped while its legacy source is loaded and unmappable data is preserved | Accepted |
| 2026-12-23 | Release baseline: W0–W5c/W3b/W4a/W4b, N1–N5, K0–K5b/K7, item selector, Postea migration and all P0–P2 content are implemented and validated | Automated unit/game/smoke coverage passes both with Postea present and with `-PwithoutPostea`; remaining work is packaging/tagging | Accepted |
Update this table whenever a decision is made or reversed.
