# Generic Peripherals — What Goes in ComputerCraft vs FuzziPeripherals

The question: which generic peripherals should exist, and which side owns them?

This document is the decision record. It assumes the locked direction: FuzziPeripherals is a
**standalone** ComputerCraft add-on, MIT-only, with no dependency on OpenPeripheral, OpenModsLib,
Peripherals++ or CCTweaks.

> **Implementation status:** the provider/decorator composition path is implemented against ComputerCraft-Legacy 3.5+ and the `peripheral_proxy` block is closed by design. CC's full-block wired modem covers remote access. No proxy block is registered.

**Short version:**

- **ComputerCraft keeps** `inventory`, `fluid_storage`, `energy_storage` and `redstone_relay`.
- **FuzziPeripherals adds** `machine`, `sensor`, `peripheral_rack` and the vanilla block adapters.
  `peripheral_proxy` is closed by design; the provider/decorator and full-block wired modem cover its role.
- **Propose to ComputerCraft:** publishing the generic peripheral modules (so an add-on can merge
  CC's `inventory`/`fluid_storage`/`energy_storage` with its own methods), a decorator with a
  CC-owned wrapper, a public energy adapter API, and a few small parity items. Keep add-on fallbacks
  until they land. Do **not** propose helper methods — they are add-on-only (§4.2).

---

## 1. What "generic peripheral" means here

A **generic peripheral** attaches to a broad class of blocks through an interface or a vanilla
tile class, rather than to a block FuzziPeripherals adds. Three sub-kinds:

| Kind | Example | Owner |
|---|---|---|
| **Capability** | any `IInventory`, any `IFluidHandler`, any RF energy tile | ComputerCraft (native) |
| **Vanilla adapter** | any furnace, sign, noteblock, beacon, mob spawner | FuzziPeripherals (or CC upstream) |
| **Composite** | a machine that is inventory + energy + fluid + config | CC provider/decorator + add-on adapters |

The rule that follows from the locked decisions:

> **ComputerCraft keeps the types it already owns. FuzziPeripherals adds types ComputerCraft does
> not own. If a generic capability is clearly platform-level and dependency-free, propose it to
> ComputerCraft first and keep an add-on fallback until it lands.**

---

## 2. Decision criteria

| Criterion | Prefer ComputerCraft | Prefer FuzziPeripherals |
|---|---|---|
| Broad platform capability with no mod-specific semantics | ✅ | |
| Type already owned by CC (`inventory`, `fluid_storage`, `energy_storage`) | ✅ | |
| Simple adapter to a Forge interface, no optional mods | ✅ upstream candidate | fallback |
| Changing it could break existing packs or other mods | | ✅ opt-in |
| Needs optional mod APIs (AE2, IC2, CoFH, …) | | ✅ |
| Needs to merge methods from several interfaces | | ✅ decorator/composite |
| Gameplay feature with a block/item/GUI | | ✅ |
| Security, permissions or performance risk | | ✅ |
| Needs world migration | | ✅ Postea module |
| Needs composite/override behaviour that CC does not expose | | ✅ provider/decorator |

### 2.1 Registration order decides the implementation, and we control it

CC's `DefaultPeripheralProvider` claims any `IInventory` / `IFluidHandler` / RF tile. But it is
registered in CC's `init`, and FML runs every mod's `preInit` first, so our provider registered from
`preInit` is consulted **before** it (see [CC-UPSTREAM.md §2.2](CC-UPSTREAM.md)). Therefore:

- **A tile we have an adapter for** can be claimed directly from our `preInit` provider and keeps
  its native CC module through `GenericCombinedPeripheral.create`.
- **A tile we do not claim** is resolved by CC exactly as on stock, so unsupported blocks and packs
  that never use the mod are unaffected.
- **A non-inventory vanilla tile** (sign, noteblock, jukebox, daylight sensor, comparator, skull,
  flower pot, mob spawner) is adapted directly by our provider or the decorator.
- **A tile another mod's provider claims**, or a peripheral we did not build (a monitor, a foreign
  provider's machine), is extended by the decorator; CC's full-block wired modem covers remote
  access. No proxy block is built.

The rule of thumb: claim what you adapt, never what you do not.

---

## 3. Current ComputerCraft natives

These exist in ComputerCraft-Legacy 3.5+ and must not be replaced:

| Type | Target | Methods |
|---|---|---|
| `inventory` | `IInventory` / `ISidedInventory` | `size`, `list`, `getItemDetail`, `getItemLimit`, `pushItems`, `pullItems` |
| `fluid_storage` | `IFluidHandler` | `tanks`, `pushFluid`, `pullFluid` |
| `energy_storage` | RF/EU energy adapter | `getEnergy`, `getEnergyCapacity`; optional CoFH and IC2 extras below |
| `redstone_relay` | CC redstone relay block | CC's redstone API methods |
| `monitor`, `printer`, `drive`, `modem`, `command`, `chatbox`, `speaker` | CC blocks | CC-specific |

FuzziPeripherals may **extend** these through the provider/decorator (`find`, `count`, `getTank`, `fill`, …) but
must keep the native type name and the native method semantics.

---

## 4. Recommended split

### 4.1 ComputerCraft owns (native)

| Type | Why CC |
|---|---|
| `inventory` | Every inventory mod expects it; CC already has `pushItems`/`pullItems`; changing it would break packs. |
| `fluid_storage` | CC already wraps every `IFluidHandler`; tanks, push/pull are enough for the platform. |
| `energy_storage` | CC already has an RF integration and an internal energy adapter factory; the type is platform-level. |
| `redstone_relay` | CC already exposes the computer's redstone sides. |

### 4.2 Upstream candidates (propose to CC, addon fallback)

These are generic, dependency-free and broadly useful. Propose them as CC PRs; implement them in
the provider/decorator path meanwhile.

| Candidate | CC method surface | Addon fallback |
|---|---|---|
| Generic module publication | a supported way to build `inventory`/`fluid_storage`/`energy_storage` modules and merge them with ours | add-on module, or direct `shared.peripheral.*` calls |
| Public energy adapter API | `ComputerCraftAPI.registerEnergyAdapterFactory(...)` | addon-side energy adapters |
| `preInit` provider ordering | stock behaviour; no CC change | — |
| Decorator / wrapper | extend a peripheral CC already resolved | add-on decorator |
| `AttachedComputerSet`, `NotAttachedException`, `IPeripheral.getAdditionalTypes()`, public `IPeripheralTile` | small upstream-parity API | add-on trackers |

What we deliberately **do not** ask CC for: `find`/`count`/`sort`/`getTank`/`compare`/`fill`/
`drain`. CC:Tweaked 1.120 ships only `size`/`list`/`getItemDetail`/`getItemLimit`/`pushItems`/
`pullItems` and `tanks`/`pushFluid`/`pullFluid`; adding more would invent a compatibility surface the
fork would have to keep. Those helpers live in the add-on composite (§5.6).

Why propose rather than fork CC:

- These are not FuzziPeripherals-specific; every CC pack benefits.
- Upstream keeps one implementation, one docs set, and one compatibility surface.
- The add-on fallback means a pack can use the features today, and they become native later.

The API sketches, the decorator-vs-priority trade-off and the parallel-track plan are in
[CC-UPSTREAM.md](CC-UPSTREAM.md).

**Do not** upstream the whole `machine`/`sensor`/vanilla-adapter set. Those are gameplay and
mod-integration choices, not platform capabilities.

### 4.3 FuzziPeripherals owns (addon)

| Type | Target | Why addon |
|---|---|---|
| `machine` | composite of machine interfaces (`IEnergyInfo`, `IReconfigurableSides`, `IRedstoneControl`, `ISecurable`, IC2/RC/CoFH/MFR interfaces) | Needs optional mod APIs and method merging; semantics vary by mod. |
| `sensor` | block/entity/player/environment sensor | Gameplay feature with range, permissions and performance cost. |
| `block_reader` | nearby block queries (optional; may fold into `sensor`) | Security/perf: arbitrary block reads are a gameplay decision. |
| `redstone_io` | adjacent redstone read/write, bundled | CC's `redstone_relay` covers the computer's own sides, not arbitrary blocks. |
| `peripheral_proxy` | any adjacent peripheral + adapters | **Closed by design.** The provider/decorator covers local composition; CC's full-block wired modem covers remote access. No block is built. |
| `peripheral_rack` | several peripheral modules behind one block | Gameplay/UX feature. |
| TTS/chat blocks | offline TTS or enhanced chat block | Not shipped; use ComputerCraft's native `cc.audio.tts` + `chatbox` (and optional FuzziTTS). |
| Vanilla adapters: `sign`, `note_block`, `jukebox`, `beacon`, `furnace`, `brewing_stand`, `mob_spawner`, `daylight_sensor`, `comparator`, `skull`, `flower_pot` | vanilla tiles | Scope creep for CC; useful add-on content. |
| Feature blocks: `item_selector`, `player_interface`, `teleporter`, `me_bridge`, `ticket_machine`, `peripheral_rack` | specific blocks | Gameplay features with GUI/items/migration. |
| `debug_peripheral` | test block | Development tool. |

---

## 5. Generic type specifications

### 5.1 `machine` (addon, composite)

Attached to a tile that implements one or more machine interfaces. It exposes only what the target
supports; missing methods are omitted, not stubbed.

```
isRunning()                  -> boolean
getProgress()                -> number (0..100)
getProgressTime()            -> { current, total } or nil
getOwner()                   -> string or nil
getSideConfig(side)          -> string or nil
setSideConfig(side, mode)    -> boolean
getRedstoneControl()         -> string or nil
setRedstoneControl(mode)     -> boolean
getEnergyPerTick()           -> number or nil
getMaxEnergyPerTick()        -> number or nil
getMachineType()             -> string (adapter source)
```

Adapter sources (only load when the mod is present):

- CoFH: `IEnergyInfo`, `IReconfigurableFacing`, `IReconfigurableSides`, `IRedstoneControl`,
  `ISecurable`, `IAugmentable`.
- IC2: `IEnergyStorage`, `IEnergySink`, `IEnergySource`, `IReactor`, `IReactorChamber`.
- Railcraft: `IHasCart`, `IHasWork`, `INeedsFuel`, `INeedsMaintenance`, `ITemperature`.
- BuildCraft: `IHasWork`.
- MFR: the machine toggles.
- Vanilla: furnace/brewing state (via provider/decorator composition).

The type is added to `getTypes()` when at least one machine method exists, so
`peripheral.find("machine")` works without hiding `inventory`.

### 5.2 `sensor` (addon)

See [CONTENT-CATALOGUE.md § Sensor](CONTENT-CATALOGUE.md#21-sensor). Entities, players, blocks,
environment; range caps; optional events.

### 5.3 `block_reader` (addon, optional)

```
getBlock(x, y, z)            -> { name, meta, block, tileType } or nil
getBlockMeta(x, y, z)        -> number
getBlockName(x, y, z)        -> string
getLight(x, y, z)            -> { block, sky }
getBiome(x, y, z)            -> { name, id }
```

No arbitrary NBT. No writes. Range cap. If this overlaps `sensor.sonicScan`, fold it into `sensor`
and skip the separate type.

### 5.4 `redstone_io` (addon, optional)

```
getInput(side)               -> boolean
getOutput(side)              -> boolean
setOutput(side, value)       -> boolean
getBundled(side)             -> { 16 booleans }
setBundled(side, values)     -> boolean
```

Only if it is clearly distinct from CC's `redstone_relay`; otherwise drop it.

### 5.5 Vanilla block adapters (addon)

| Type | Target | Methods |
|---|---|---|
| `sign` | `TileEntitySign` | `getLine`, `setLine`, `getLines`, `setLines`, `getText`, `setText` |
| `note_block` | `TileEntityNote` | `getNote`, `setNote`, `changeNote`, `getInstrument`, `getInstrumentId`, `playNote`; `setPitch`/`incrementPitch`/`triggerNote` aliases |
| `jukebox` | `TileEntityJukebox` | `getRecord`, `hasRecord` |
| `beacon` | `TileEntityBeacon` | `getPrimaryEffect`, `getSecondaryEffect`, `getLevels` |
| `furnace` | `TileEntityFurnace` | `isBurning`, `getBurnTime`, `getCookTime`, `getCurrentItemBurnTime` |
| `brewing_stand` | `TileEntityBrewingStand` | `getBrewTime` |
| `mob_spawner` | `TileEntityMobSpawner` | `getSpawningMobName` |
| `daylight_sensor` | `TileEntityDaylightDetector` | `hasSky`, `getBlockLight` |
| `comparator` | `TileEntityComparator` | `getOutputSignal`, `setOutputSignal` |
| `skull` | `TileEntitySkull` | `getType`, `getPlayer` |
| `flower_pot` | `TileEntityFlowerPot` | `getContents` |

Furnace and brewing stand are inventories: the provider claims them with CC's native `InventoryPeripheral` base plus the machine and generic inventory adapters. Beacon and other native inventories are extended through the decorator, not claimed. The note-block adapter is stateful (note + block-derived instrument) and intentionally does not duplicate CC's `speaker` sound API.

### 5.6 Energy adapters (CoFH RF and IC2 EU)

Both adapters are optional, use the same `generic.energy` switch, and add methods to the
`energy_storage` type. They never replace the native type.

#### CoFH RF extras

When CoFH Core is installed, the adapter adds:

```
getEnergyStored(side?)      -> number
getMaxEnergyStored(side?)   -> number
getEnergyPerTick()          -> number
getMaxEnergyPerTick()       -> number
```

The first two are side-aware CoFH aliases. The adapter targets `IEnergyConnection`, so it covers
receiver-only machines such as Thermal Expansion's Redstone Furnace as well as combined
`IEnergyHandler` cells and provider-only sources. The per-tick pair returns 0 unless the tile
implements `IEnergyInfo`. CC's native `energy_storage` base (`getEnergy`/`getEnergyCapacity`) is
retained.

#### IC2 EU extras

When IC2 is installed, the adapter adds the OpenPeripheral-compatible EU methods for the IC2
interfaces the tile implements:

```
-- IEnergyStorage
getEUCapacity()             -> number
getEUStored()               -> number
getEUOutputPerTick()        -> number

-- IEnergySink
getDemandedEnergy()         -> number
getEUSinkTier()             -> number

-- IEnergySource
getOfferedEnergy()          -> number
getEUSourceTier()           -> number

-- IEnergyConductor
getEUConductionLoss()               -> number
getEUConductorBreakdownEnergy()     -> number
getEUInsulationBreakdownEnergy()    -> number
getEUInsulationEnergyAbsorption()   -> number
```

IC2 has no native CC energy module, so these are the primary energy surface for EU tiles. An IC2
machine that is also an `IInventory` keeps its native `inventory` type and gains the energy methods
through the decorator; a non-inventory tile is claimed by the pre-init provider. A tile that
implements several IC2 energy interfaces gets the union of the methods above.

### 5.7 Inventory/fluid/energy extensions (add-on composite only)

These are **not** proposed to CC (see §4.2) and are not a reason to register a second `inventory`
type: they ride on the composite/decorated peripheral that already carries the native methods.

```
-- inventory
find(filter)                 -> { { slot, item }, ... }
count(filter)                -> number
sort()                       -> boolean
getItemMeta(slot)            -> table

-- fluid_storage
getTank(index)               -> { fluid, amount, capacity }
compare(index, fluid)        -> boolean
fill(index, fluid, amount?)  -> number
drain(index, amount?)        -> number

-- energy_storage
--- only when the underlying adapter exposes it
```

The composite is built through CC's `GenericCombinedPeripheral` merge primitive plus add-on methods, so
the native method names and semantics stay byte-for-byte CC's and these helpers are additions to a
merged object rather than a parallel implementation.

---

## 6. What not to make generic

| Tempting feature | Why not |
|---|---|
| Arbitrary tile NBT read/write | Security, data corruption, mod incompatibility. |
| Arbitrary block placement/breaking | Griefing; use turtles/tools with protection. |
| Global player inventory access | Permission bypass; use `player_interface` with a card. |
| Cross-dimensional teleport without fuel | Gameplay/exploit; the teleporter charges fuel. |
| Unbounded entity/block scans | Lag; range caps and per-tick caches. |
| Replacing CC `inventory`/`fluid_storage`/`energy_storage` | Breaks every pack that expects CC's semantics. |
| A universal "do anything" adapter | Unmaintainable and unsafe; adapters should be explicit. |

---

## 7. Implementation notes

- **Provider order**: register from `preInit` and claim only tiles we have an adapter for; the decorator
  extends tiles CC already resolved (§2.1). No proxy block. Log the detected order once at startup.
- **Composite type**: implement `IMultiTypePeripheral`; `getTypes()` starts with the primary type
  and appends `machine`, `energy_storage`, etc. as appropriate.
- **Target forwarding**: the composite must implement `IPeripheralTargeted` and return the target
  tile. `pushItems`/`pullItems`/`pushFluid`/`pullFluid` resolve the peer through it; dropping it
  breaks transfer between peripherals with no error message.
- **Identity**: `equals` must be stable and must change when the method set changes. `Computer`
  keeps the existing object while `equals` holds, and the method list is cached at attach.
- **Method collisions**: native target methods win; duplicate adapter names are rejected/logged once
  during composition.
- **Attach/detach**: forward exactly once per computer; cache the target peripheral.
- **Blacklist**: class-name blacklist from config + IMC; a blacklisted tile is never adapted.
- **Threading**: every world read/write goes through a main-thread task.
- **Docs**: every adapter method has `@ScriptCallable` metadata; `getAdvancedMethodsData` and
  `/fuzzip/docs` are generated from it.
- **Tests**: real dedicated-server game checks per generic type, including decorated inventory targets
  and wired-modem remote access; no proxy block is involved.

---

## 8. Open questions

1. Should `block_reader` exist separately from `sensor.sonicScan`? Recommendation: fold it in
   unless programs need pinpoint reads without a sensor block.
2. Should `redstone_io` exist given CC's `redstone_relay`? Recommendation: defer until a concrete
   use case appears.
3. Should the addon register its own generic `inventory` provider for non-`IInventory` item
   handlers? 1.7.10 has no `IItemHandler`; out of scope.
4. Which upstream candidates do we actually file with CC? Recommendation: module publication and
the provider-exception log first, then the decorator, then the energy adapter API and the small
parity items. Do **not** file the helper methods.
5. Do we ship a `fuzziperipherals-api` jar so other mods can register adapters without depending
   on the whole mod? Recommendation: same jar first; split later.
