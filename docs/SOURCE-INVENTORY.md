> **Historical reference inventory.** This records what each source mod provided and the early take/leave
> analysis. Current port/drop/defer decisions are in [`FEATURE-MATRIX.md`](FEATURE-MATRIX.md); shipped
> content and migration mappings are in [`CONTENT-CATALOGUE.md`](CONTENT-CATALOGUE.md) and [`MIGRATION.md`](MIGRATION.md).

# Source Mod Inventory

What each reference mod actually provides, with the classes and Lua methods worth porting.
This is the evidence base for [FEATURE-MATRIX.md](FEATURE-MATRIX.md).

> **These are behaviour specifications.** The project policy is pseudo-cleanroom reimplementation
> for every source mod, MIT or not. Class and method names are recorded so the contract is exact;
> they are not an instruction to copy the file. Peripherals++ is GPLv2 and is never copied.

Paths are relative to the workspace root (`../CCTweaks-Legacy`, etc.).

> **Additional modern references:** [EXTERNAL-REFERENCES.md](EXTERNAL-REFERENCES.md) records Plethora (MIT) and
> AdvancedPeripherals (Apache-2.0) as behavioural references for sensor, player/environment and peripheral-owner
> mechanics. They are not dependencies and no code is copied by default.

---

## 1. CCTweaks-Legacy

| Property | Value |
|---|---|
| Mod id | `cctweaks` |
| Package | `org.squiddev.cctweaks` |
| License | MIT (SquidDev, 2015–2017) |
| Depends | ComputerCraft `[3.3.0,)`; optional NEI, PortalGun |
| Bytecode | **No mixins**, no core mod, one access transformer (`META-INF/CCTweaks_at.cfg`) |
| Java | Jabel, Java 8 bytecode |
| Tests | 220 JUnit 5 tests, headless smoke server, in-world self-test |

### 1.1 Features

| Feature | Source | Lua surface | Notes |
|---|---|---|---|
| **Computer Upgrade item** | `items/ItemComputerUpgrade.java`, `items/ItemComputerAction.java`, `items/CraftingComputerUpgrade.java` | item use, no peripheral | Normal computer → Advanced **in place** (metadata family bit, tile kept, ID/label/on-state preserved, server computer recreated). Normal turtle → Advanced with 7 gold ingots; transfers brain/inventory/fuel/colour/overlays. Pocket computer upgrade recipes + NEI impostor recipes. Refuses modded `TileComputerBase` subclasses. |
| **Debug Block** | `blocks/debug/BlockDebug.java`, `blocks/debug/TileDebugPeripheral.java` | `getSide()` on `debugPeripheral` | One tile, per-side peripheral cache, computer tracking. Gated by `debugItems` (default false). |
| **Tool Host turtle upgrades** | `turtle/TurtleUpgradeToolHost.java`, `turtle/TurtleUpgradeToolManipulator.java`, `turtle/ToolHostPlayer.java`, `turtle/ToolManipulatorPeripheral.java`, `turtle/ToolHitResolver.java`, `core/turtle/BucketInteraction.java` | `tool_manipulator` peripheral (12 methods) | Normal "Gripping" and Advanced "Manipulative" variants. A fake player holds the turtle's selected item and performs player-like dig/attack/use. Buckets work as tools (fill from source, pour onto clicked side). |
| **Portal Gun interaction** | `integration/PortalGunInteraction.java`, `integration/PortalGunIntegration.java` | none (turtle `swing`/`use`) | Registers the PortalGun item as a swing/use turtle tool. Optional dev dependency. |
| **NEI documentation** | `integration/nei/*`, `assets/cctweaks/docs/**` | none | Per-item/tile docs rendered in NEI usage/recipe pages. Markup: `${**}` bold, `${*}` italic, `***` page break. Language-key fallback. |
| **In-game config GUI** | `client/gui/GuiConfigFactory.java`, `client/gui/GuiCCTweaksConfig.java` | none | Every option editable from Mods → Config; writes `config/cctweaks.cfg`; registration-affecting options need restart. |
| **`/cctweaks` diagnostics** | `commands/CommandCCTweaks.java`, `selfTest/InWorldSelfTest.java` | command | `modules`, `config`, `selftest`. Self-test runs at spawn, restores the area, logs PASS/FAIL per check. |

### 1.2 `tool_manipulator` methods

```
use(duration?, sneak?)     useUp(...)     useDown(...)
canUse()                   canUseUp()     canUseDown()
swing(sneak?)              swingUp(...)   swingDown(...)
canSwing()                 canSwingUp()   canSwingDown()
```

Returns: `true, "item", "use"` / `true, "block", "interact"` / `true, "place"` /
`true, "entity", …` / `false, reason` / `false`. `use(duration)` waits `duration` ticks via
`MethodResult`. `canUse`/`canSwing` are side-effect-free probes.

### 1.3 Explicitly removed (do not re-add)

| Feature | Why removed |
|---|---|
| Extended turtle fuel (EU/RF) | CC ships IC2/RF refuel handlers |
| Full-block wired modem, cable mixins | CC ships `BlockWiredModemFull`, `TileWiredModemFull`, `isPeripheralAccessAllowed` |
| Multipart cables/modems, wireless bridge block/turtle/pocket | CC ships its own network; deferred upstream |
| CCTweaks network graph, controller, network visualiser | No producers left |
| OpenPeripheral integration | CC `InventoryPeripheral` offers `pushItems`/`pullItems` |
| Debug Wand | CC installs `DebugLib` for every computer |

### 1.4 What to take

- Tool Host/Manipulator: the signature feature; port with the AT.
- Computer Upgrade: small, self-contained, high value.
- Debug Block: useful for adapter development.
- Diagnostics + self-test pattern: adopt as `/fuzziperipherals`.
- Module registry (`core/registry/IModule`, `ModuleRegistry`): clean phased init, use it.
- NEI docs pattern: reuse later.

### 1.5 What to leave

- All network features.
- The `cctweaks` config/command names (new namespace).
- The AT file itself; add only the one field we need.

---

## 2. OpenPeripheral (Core)

| Property | Value |
|---|---|
| Mod id | `OpenPeripheralCore`; API mod id `OpenPeripheralApi` |
| Package | `openperipheral` |
| License | MIT (OpenMods Team, 2013) |
| Depends | OpenModsLib `[0.10.15, 0.11.0)`, ComputerCraft `[3.3.1,)`, optional OpenComputers |
| Bytecode | No mixins, no core mod; OpenModsLib for config/sync/network/reflection |
| Java | Jabel, Java 8 bytecode |
| Tests | 331 JUnit 4 tests, game tests, smoke tests |

### 2.1 Adapter engine

| Component | Files | What it does |
|---|---|---|
| Adapter contracts | `api/adapter/IAdapter.java`, `IPeripheralAdapter.java`, `IAdapterWithConstraints.java`, `IObjectAdapter.java` | Target class + source id + method scan |
| Annotations | `api/adapter/method/*`, `api/adapter/Property.java`, `IndexedProperty.java`, `CallbackProperty.java`, `Asynchronous.java`, `Doc.java`, `ReturnSignal.java` | `@ScriptCallable`, `@Arg`, `@Optionals`, `@ReturnType`, `@Env`, `@Asynchronous`, `@Property`, `@IndexedProperty` |
| Composition | `adapter/composed/*` | `ComposedMethodsFactory`, `ClassMethodsComposer`, `IndexedMethodMap`, `NamedMethodMap`, `MethodSelector`, `LuaReflectionHelper` |
| Execution | `adapter/wrappers/*`, `adapter/method/*` | `AdapterWrapper`, `ExternalAdapterWrapper`, `InlineAdapterWrapper`, `TechnicalAdapterWrapper`, `MethodExecutorBase`, `SignallingGlobals` |
| Registry | `adapter/AdapterRegistry.java`, `AdapterRegistryWrapper.java` | Two registries: `PERIPHERAL_ADAPTERS`, `OBJECT_ADAPTERS`; class → ordered adapters |
| Provider | `interfaces/cc/providers/PeripheralProvider.java` | Builds `AdapterPeripheral` or a proxy implementing `IPeripheral`, `IOpenPeripheral`, `IPeripheralTargeted` |
| CC wrapper | `interfaces/cc/wrappers/AdapterPeripheral.java`, `ProxyAdapterPeripheral.java`, `LuaObjectWrapper.java` | Method name cache, arg conversion, result conversion, `attach`/`detach` |
| Type conversion | `converter/**`, `api/converter/*` | Inbound/outbound converters with recursion guard |
| Properties | `adapter/property/*`, `api/property/*` | Single/indexed properties, getter/setter executors, callbacks |
| Metadata | `meta/*`, `api/meta/*` | `ItemStackMetadataBuilder`, `EntityMetadataBuilder`, providers and proxies |
| Blacklist | `adapter/TileEntityBlacklist.java` | Class/tag blacklist from config + IMC |
| Docs | `util/DocBuilder.java`, `util/DocUtils.java`, `CommandDump.java`, `resources/openperipheral/lua/*` | `getAdvancedMethodsData()`, `/op_dump`, `docs`, `github`, `multiperipheral` mounts |

### 2.2 Converters

Inbound: item stack, fluid stack/tank info, number, string, enum, UUID, list, set, map, array,
struct, callable, bypass, container helper.
Outbound: boolean, number, string, enum, item stack, fluid stack, fluid tank info, GameProfile,
list, set, map, array, struct, callable.

Design details worth copying:

- Lua index offset (`1`) is a converter constructor parameter, not hard-coded everywhere.
- Nullable vs primitive arguments are distinguished; nullable `null` is allowed, primitive `null`
  is an error.
- A recursion guard prevents a struct/list converter from looping on a self-referential object.
- Outbound numbers are `double`; beware integer precision above 2^53 (documented limitation).
- Structs require a no-arg constructor (documented limitation).

### 2.3 Metadata

| Builder | Providers (vanilla module) |
|---|---|
| `ItemStackMetadataBuilder` | Enchanted book, enchantment, fluid container, burn time, OreDict, fingerprint, tool class, tool, armor, sword, potion |
| `EntityMetadataBuilder` | Item, painting, item frame, bat, creeper, horse, living, pig, player, sheep, tameable, villager, witch, wolf, zombie, inventory provider |

Metadata is exposed as tables and used by sensors, inventory methods and item detail.

### 2.4 Docs and bundled Lua

| File | Purpose |
|---|---|
| `resources/openperipheral/lua/docs` | `docs <side> [function]` — list methods or show one method's description/args/returns |
| `resources/openperipheral/lua/multiperipheral` | Wrap several peripherals; dispatch by method name; `getNames`, `types` |
| `resources/openperipheral/lua/github` | Pastebin-style GitHub fetch/run program |
| `resources/openperipheral/lua/files.lst` | Files shipped on the docs mount |

`getAdvancedMethodsData()` returns a table keyed by method name with `description`, `source`,
`returnTypes` and `args` (each `{ name, type, optional, vararg, description }`).

### 2.5 Limitations and gotchas

- **CC provider shadowing:** OpenPeripheral's vanilla `IInventory`/`IFluidHandler` adapters are
  shadowed by CC's `DefaultPeripheralProvider` on CC 3.3.1+. The names/adapters are kept for the
  OC path. This port solves it twice over: our provider is consulted before CC's generic layer
  (which now runs last), and a decorator can extend whatever CC resolved anyway.
- OpenComputers support is compile-time and adapter-tested, not part of the in-game suite.
- `AdapterRegistryWrapper` is a legacy facade; do not copy it.
- The engine depends on OpenModsLib (`Log`, `CachedFactory`, `ReflectionHelper`, sync, config).
  A standalone port must replace those with small local utilities.
- `PeripheralProvider` uses `java.lang.reflect.Proxy` for `@ExposeInterface`; a slim engine can
  skip proxying and implement `IPeripheral` directly.

### 2.6 What to take

- The **annotation vocabulary** (`@ScriptCallable`, `@Arg`, `@Optionals`, `@ReturnType`, `@Env`,
  `@Asynchronous`, `@Property`, `@IndexedProperty`, `@PeripheralTypeId`, `@FeatureGroup`, `@Doc`).
- The **method composition model** (`IAdapter` → ordered methods → `IndexedMethodMap`).
- The **converter model** (offset, nullable handling, recursion guard).
- The **metadata provider model**.
- The **docs model** (`getAdvancedMethodsData`, docs mount, `multiperipheral`).
- The **blacklist** and **feature group** config.
- The **adapter classes** for integrations (MIT, mechanical port).

### 2.7 What to leave

- OpenComputers/ASM (`interfaces/oc/**`).
- OpenModsLib dependency and `AdapterRegistryWrapper`.
- `java.lang.reflect.Proxy` magic unless a real `@ExposeInterface` need appears.
- `/op_dump` name; use `/fuzziperipherals dump`.

---

## 3. OpenPeripheral-Addons

| Property | Value |
|---|---|
| Mod id | **`OpenPeripheral`** (the *name* is OpenPeripheralAddons; do not use `OpenPeripheralAddons` for `isModLoaded`) |
| Package | `openperipheral.addons` |
| License | MIT (Open Mods, 2013) |
| Depends | OpenModsLib `0.10.15`, OpenPeripheral `2.1.1`, ComputerCraft `[3.3.1,)`; optional Railcraft |
| Bytecode | No mixins; OpenModsLib sync/network/API |

### 3.1 Blocks and items

| Feature | Source | Type / methods | Notes |
|---|---|---|---|
| **Terminal Glasses** | `glasses/ItemGlasses.java`, `glasses/TerminalUtils.java`, `api/ITerminalIdAccess.java` | item; terminal id in NBT | Armor item; binds to a bridge GUID; client render; holiday textures. |
| **Wireless Keyboard** | `glasses/ItemKeyboard.java`, `glasses/GuiCapture.java` | item; opens capture GUI | Sends keyboard/mouse events to a bound terminal. |
| **Glasses Bridge** | `glasses/TileEntityGlassesBridge.java`, `glasses/BlockGlassesBridge.java`, `glasses/server/*`, `glasses/drawable/*` | `openperipheral_bridge`: `sync`, `getUsers`, `getGuid`, `getSurfaceByName`, `getSurfaceByUUID`, `getCaptureControl`, plus `addText`/`addBox`/`addItemIcon`/`addLiquidIcon`/`addLine`/`addQuad`/`addTriangle`/`addPolygon` from `IDrawableFactory` | One global surface + one private surface per player. Drawables, sync packets, GUI capture, player attach/detach events. Very large subsystem. |
| **Player Inventory Manager (PIM)** | `pim/TileEntityPIM.java`, `pim/BlockPIM.java` | `inventory` (via CC generic) + `player_on` / `player_off` events | A player stands on the block; the tile delegates `IInventory` to that player. `IAttachable` computers receive events. No custom Lua methods. |
| **Sensor** | `sensors/BlockSensor.java`, `sensors/TileEntitySensor.java`, `sensors/AdapterSensor.java`, `sensors/TurtleUpgradeSensor.java`, `sensors/ISensorEnvironment.java` | `sensor` (adapter methods below) | Block + turtle upgrade. Range 5 (storm 5 by default); sonic scan returns block type/colour. |
| **Item Selector** | `selector/BlockSelector.java`, `selector/TileEntitySelector.java`, `selector/GuiSelector.java` | `openperipheral_selector`: `getSlot`, `getSlots`, `setSlot`, `setSlots` | 9 slots, dynamic 1×1/2×2/3×3 display, click events, GUI. |
| **Peripheral Proxy** | `peripheralproxy/BlockPeripheralProxy.java`, `TileEntityPeripheralProxy.java`, `WrappedPeripheral.java` | target type / target methods | Wraps the peripheral on the block it faces; refreshes the modem cache on neighbour change. Does **not** merge adapter methods on its own. |
| **Ticket Machine** | `ticketmachine/*` | `openperipheral_ticketmachine`: `createTicket(destination, amount?)`, `getOwner` | ✅ Ported as `ticket_machine`; Railcraft only; creates routing tickets from paper + black ink. |
| **Narcissistic turtle** | `narcissistic/TurtleUpgradeNarcissistic.java`, `TurtleInventoryDelegate.java` | turtle inventory as `inventory` | Lets a turtle expose its own inventory as a peripheral. |
| **Terminal API** | `api/ITerminalIdAccess.java`, `ITerminalIdGetter/Setter`, `TerminalRegisterEvent` | API | Third-party integration for terminal ids. |

### 3.2 Sensor methods (`AdapterSensor`)

```
getMobIds()                         getMobData(id)          [deprecated]
getMinecartIds()                    getMinecartData(id)     [deprecated]
getEntityIds(type)                  getEntityData(id, type)
getPlayers()                        getPlayerByName(name)   getPlayerByUUID(uuid)
sonicScan()                         sonicScanTarget(dx, dy, dz)
```

`type` is `MOB`, `MINECART`, `ITEM`, `ITEM_FRAME`, `PAINTING`. Entity/player data is an
`IMetaProviderProxy` table (metadata from the entity metadata registry). `sonicScan` returns a
sphere of `{x, y, z, type, color}` entries; the sensor block itself is excluded.

### 3.3 Item Selector methods

```
getSlot(slot)        -- 1-based
getSlots()           -- table of ItemStacks
setSlot(slot, item?) -- nil clears
setSlots(items)      -- map of Index -> ItemStack
```

Clicking a displayed slot signals a `slot_click`-style event to attached computers (see
`TileEntitySelector`).

### 3.4 What to take

- Sensor block + turtle upgrade + `sonicScan` + entity metadata (the single best Addons feature).
- Item Selector (small, fun, useful for GUIs).
- Peripheral Proxy **idea**, enhanced to merge adapter methods.
- PIM **idea**, merged with Peripherals++ player interface into one `player_interface`.
- Ticket Machine (Railcraft integration).
- Narcissistic turtle (or drop if CC's inventory covers it).

### 3.5 What to leave / defer

- Terminal Glasses + keyboard + bridge: defer to the wearables phase; do not port the entire
  drawable/sync stack into v1.
- OpenModsLib sync/network/`@IncludeInterface`/`@IncludeOverride` magic.
- `@ExposeInterface` dynamic proxies.
- Holiday textures (new assets if the feature returns).

---

## 4. OpenPeripheral-Integration

| Property | Value |
|---|---|
| Mod id | `OpenPeripheralIntegration` |
| Package | `openperipheral.integration` |
| License | MIT (Open Mods, 2013) |
| Depends | OpenPeripheralApi, OpenModsLib; optional AE2, IC2, EnderStorage, BuildCraft, Forestry, Mystcraft, Railcraft, Thaumcraft, ThermalExpansion, MFR, TMechanics, ComputerCraft |

### 4.1 Module system

`IntegrationModules` is a table of `Entry(key, factory)`; each entry is gated by a config key
(`modules.<key> = true`). `IIntegrationModule` has `name()`, `canLoad()`, `load()`. Two base
classes:

- `ModIntegrationModule` — `Loader.isModLoaded(getModId())`.
- `ApiIntegrationModule` — `ModAPIManager.INSTANCE.hasAPI(getApiId())`.

`ConfigMigrations` renames historical keys. `ConfigChangeListener` applies online changes.
This is a better pattern than a chain of `if`s: one reviewable table, duplicate keys checked.

### 4.2 Module catalogue

| Key | Mod | Adapters | Key methods / properties |
|---|---|---|---|
| `vanilla` | MC | NoteBlock, Comparator, Beacon, BrewingStand, FluidHandler, FluidTank, Furnace, MobSpawner, RecordPlayer, Sign, DaylightSensor, Skull, FlowerPot | `setPitch`/`triggerNote`/`getNote`/`sound`; `getOutputSignal`; `getPrimaryEffect`/`getSecondaryEffect`/`getLevels`; `getBrewTime`; `getTankInfo`; `getInfo`; `getBurnTime`/`getCookTime`/`isBurning`; `getSpawningMobName`; `getRecord`; `setLine`/`getLine`/`setLines`/`getLines`/`setText`/`getText`; `hasSky`/`getBlockLight`; `getType`/`getPlayer`; `getContents` |
| `vanilla-inventory` | MC | Inventory, WorldInventory | `getInventoryName`, `getInventorySize`, `condenseItems`, `swapStacks`, `getStackInSlot`, `getAllStacks`, `destroyStack`, `expandStack`; `pullItem`, `pushItem` |
| `vanilla-inventory-manipulation` | MC | inventory moves | push/pull helpers |
| `cofh-api-energy` | CoFH | EnergyProvider, EnergyReceiver | `getEnergyStored(side?)`, `getMaxEnergyStored(side?)` |
| `cofh-api-inventory` | CoFH | InventoryHandler | `getInventoryContents`, `getSizeInventory`, `isEmpty`, `isFull`, `getInventoryConnection` |
| `cofh-api-item` | CoFH | Augmented/Empowered item metadata, inventory container metadata | item metadata |
| `cofh-api-tileentity` | CoFH | Augmentable, EnergyInfo, ReconfigurableFacing, ReconfigurableSides, RedstoneControl, SecureTile | `getAugmentSlots`/`getAugmentStatus`/`getAugmentInfo`, `getFacing`, `allowYAxisFacing`, `getNumConfig`, `getRedstoneControl`, `isPowered`, `getOwnerName`, `getOwnerUUID`, `getAccess` |
| `cofh-api-transport` | CoFH | Ender energy/fluid/item attuned | `getChannelName`, `getFrequency`/`setFrequency`/`clearFrequency`, `canSend*`/`canReceive*` |
| `buildcraft-api-transport` | BuildCraft | Pipe, IPipeTile, IPipe | `getPipeType`, `getPipeColor`, `isPipeConnected`, `hasGate`, `isWired`, `isWireActive`, pluggable and gate summaries |
| `buildcraft-api-tileentity` | BuildCraft | IHasWork, IControllable | `hasWork`, `getControlMode` |
| `buildcraft-api-facades` | BuildCraft | IFacadeItem | `facade` item metadata with represented blocks/metas |
| `buildcraft-mod-robots` | BuildCraft | EntityRobotBase | sensor `robot` metadata |
| `ic2-mod` | IC2 | Electric machine | `getProgress` |
| `ic2-api` | IC2 | Crop, EnergyConductor, EnergySink, EnergySource, EnergyStorage, HeatSource, KineticSource, Reactor, ReactorChamber | `getID`/`getSize`/`getGrowth`/`getGain`/`getResistance`/`getScanLevel`/`getNutrientStorage`/`getHydrationStorage`/`getWeedExStorage`; `getEUConductionLoss`/`getEUConductorBreakdownEnergy`/`getEUInsulationBreakdownEnergy`/`getEUInsulationEnergyAbsorption`; `getDemandedEnergy`; `getOfferedEnergy`; `getEUCapacity`/`getEUStored`/`getEUOutputPerTick`; `getMaxKineticEnergy`; `getHeat`/`getMaxHeat`/`getEUOutput`/`isActive` |
| `railcraft-mod` | Railcraft | BoilerFirebox, SteamTurbine, MultiBlockOven, SteamOven, RollingMachine, RockCrusher, Engine, AnchorWorld, HasCart, HasWork, NeedsFuel, NeedsMaintenance, Temperature | `isBurning`, `getHeat`/`getMaxHeat`/`getHeatLevel`/`isBoiling`/`isSuperHeated`/`hasFuel`/`getBurnProgress`, `getTurbineRotorStatus`/`getTurbineOutput`/`getOutput`/`getMainGauge`/`hasEnergy`/`getEnergy`, oven/steam-oven/rolling/crusher progress, engine energy/piston state, anchor fuel/ticket/sentinel state, `hasCart`, `hasWork`, `needsFuel`, `needsMaintenance`, `getTemperature` |
| `railcraft-api-carts` | Railcraft | cart metadata | sensor entity fields `energy_cart`/`explosive_cart`/`linkable_cart`/`liquid_cart`/`painted_cart`/`refuelable_cart`/`routable_cart`; item `rail-ticket` |
| `railcraft-api-fuel` | Railcraft | boiler fuel metadata | `boiler_fuel` with `perBucket`/`per_bucket`, `total` and `burnTime` |
| `thaumcraft-mod` | Thaumcraft | Aspect containers, essentia transport, nodes, jars, alembic, bore, ear, deconstructor, crucible, arcane furnace, centrifuge, thaumatorium, reservoirs, lamps, mirrors, warded blocks, research/wand devices, bellows, alchemy, tubes, infusion, vis relays and node infrastructure | Full read-only aspect/node/essentia and device state catalog in `docs/reference/thaumcraft.md` |
| `thaumcraft-api` | Thaumcraft | AspectContainer, EssentiaTransport, Node, item interfaces | `getAspects`/`getAspectCount`, transport suction/amount/connectivity, node type/modifier/aspects/vis-base, `essentia_container`/`wand_focus`/`runic`/`goggles`/`thaumcraft_aspects` item metadata, golem entity metadata |
| `mfr-mod` | MFR | AutoAnvil, AutoDisenchanter, AutoEnchanter, AutoJukebox, AutoSpawner, Chronotyper, ChunkLoader, DeepStorage, Ejector, Harvester | ✅ Ported: many get/set toggles, `copy`/`play`/`stop` record, `getRadius`/`setRadius`, `getStoredItems`/`getMaxStoredItems`, `getIsWhitelist`/`setIsWhitelist`, `getMatchNBT`/`setMatchNBT`, `getMatchMeta`/`setMatchMeta`, `getShearLeaves`/`setShearLeaves`, `getHarvestShrooms`/`setHarvestShrooms`, `getMoveAdults`/`setMoveAdults` |
| `mfr-mod-storage` | MFR | deep storage | stored/max item counts |
| `computercraft-mod` | CC | Computer, Media, Printout, Turtle metadata | item metadata |
| `enderstorage-mod` | EnderStorage | FrequencyOwner | `getColors`/`getColorNames`/`setColors`/`setColorNames`, `getFrequency`/`setFrequency` |
| `forestry-mod` | Forestry | BeeHousing, Individual, TilePowered, TileAnalyzer, TileMoistener, TileRaintank, TileWorktable, TileFarmControl, TileEngine | Bee housing/breeding catalogue, powered-machine progress/energy, analyzer/moistener/raintank/worktable/farm/engine state, `individual` item metadata and bee/butterfly entity metadata |
| `binnie-mod` | Binnie | TileEntityMachine, TileEntityFlower, TileExtraBeeAlveary, Binnie genetics | Machine package/process/power/tank state, flower/soil state, structure-safe alveary state, flower/individual/gene/serum/wood metadata |
| `mystcraft-mod` | Mystcraft | WritingDesk (v2), NotebookWrapper | ✅ Ported: `getMaxNotebookCount`, `getNotebookName`, `getNotebookSize`, `getNotebookStackInSlot`, `getLastNotebookSlot`, `pushNotebookPage`, `pullNotebookPage`, `writeSymbol`, `getNotebook` |
| `tmechworks-mod` | Tinkers' Mechworks | Drawbridge | ✅ Ported: `hasExtended`, `getPlacementDirection` |
| `thermalexpansion-mod` | Thermal Expansion | TileMachineBase, TileDynamoBase, TileTesseract, TileCache, TileTank, TileLight | machine progress/speed, dynamo energy/duration, tesseract modes/owner, cache/tank state, light state |
| `thermaldynamics-mod` | Thermal Dynamics | TileTDBase, Attachment | duct type/connection/attachments, servo/retriever/relay/filter summaries |
| `ae2-mod` | Applied Energistics 2 | GridBase, Interface, Network, Storage | `requestCrafting`, `canExport`/`export`, `details`/`getAvailableItemCount`/`getItemDetail`, `getAvgPowerInjection`/`getAvgPowerUsage`/`getIdlePowerUsage`/`getMaxStoredPower`/`getStoredPower`/`getCraftingCPUs`, `getCellCount`/`getCellStatus` |

### 4.3 Metadata providers in Integration

- CoFH: augmented/empowered items, inventory containers.
- Forestry: `IIndividual` converter and individual metadata.
- AE2: storage cell metadata, `IAEItemStack` converter.
- Railcraft: boiler fuel, cart types (energy, explosive, linkable, liquid, painted, refuelable,
  routable, ticket).
- Thaumcraft: essentia container, runic item, wand focus, `AspectList` converter.
- Mystcraft: book/page metadata.
- MFR: SafariNet metadata.
- BuildCraft: facade metadata.
- ComputerCraft: computer/media/printout/turtle metadata.
- EnderStorage: frequency owner (not metadata).
- Vanilla: item/entity metadata (see §2.3).

### 4.4 Limitations

- The **CC provider shadows** most inventory/fluid machine adapters; the OC path is where many
  of them actually attach. On CC 3.4, the provider/decorator extends those tiles directly; no proxy
  block is required.
- Version-specific Mystcraft handling (v1 vs v2) uses `ModAPIManager`/`IMC`; keep the version
  table if Mystcraft is supported.
- Some adapters use `Object` targets and reflection (`ReflectionTargets`), which is fragile.
- Module `canLoad()` is evaluated once at preInit; no reload.

### 4.5 What to take

- The **module table + config key** pattern.
- The **adapter classes** for the mods we support (MIT).
- The **metadata providers**.
- The **version gates** (`ModIntegrationModule`, `ApiIntegrationModule`).
- The **config migration** idea (rename keys without losing user settings).

### 4.6 What to leave

- OpenComputers-only paths.
- `ReflectionTargets` where a compile-time optional dependency is possible.
- The old `OpenPeripheralIntegration` mod id/config file; new namespace.

---

## 5. Peripherals++

| Property | Value |
|---|---|
| Mod id | `PeripheralsPlusPlus` |
| Package | `com.austinv11.peripheralsplusplus` |
| License | **GPLv2** |
| Depends | ComputerCraft `[3.3.0,)`, CollectiveFramework `[1.0.1,)`; optional AE2, Forestry |
| Bytecode | **Uses mixins** (`EntityLivingAccessor`, `EntityLivingBaseAccessor`, `ItemBucketAccessor`, `GuiAccessor`); early mixin loader |
| Libraries | Embedded `chatter-bot-api`, `jlayer`, FreeTTS (`freetts`, `en_us`, `cmu_us_kal`, `cmulex`) |
| Tests | 419 JUnit 4 tests, 158 in-game assertions, Lua script compiler tests, smoke test |

> **Do not copy PPP source or assets into an MIT project.** The tables below are a behavioural
> specification; implement them independently. See [PLAN.md § Licensing](PLAN.md#9-licensing).

### 5.1 Block peripherals

| Block | Type | Methods | Notes |
|---|---|---|---|
| Chat Box | `chatBox` (PPP spelling; use `chat_box` in FuzziPeripherals) | `say(text, [range], [unlimitedY], [label])`, `tell(player, text, [range], [unlimitedY], [label])` | Rate-limited; range clamp; config `logCoords`; events `chat`, `death`, `command`; turtle variant. CC already has a `chatbox` block with `say`/`tell`; PPP adds range/label/events. |
| AI Chat Box | `aiChatBox` | `newSession()`, `getSession(uuid)`, `getAllSessions()`; session `think(message)`, `thinkAsync(message)`, `getUUID()`, `remove()` | Cleverbot API. **Defer** (external service; revisit only with a self-hosted/optional provider). |
| Player Sensor | `playerSensor` | `getNearbyPlayers([range])`, `getAllPlayers([limitToCurrentWorld])` | Nearest-first table; events `player` on block activation; turtle variant. |
| Ore Dictionary | only turtle | `getEntries()`, `combineStacks(slot1, slot2)`, `transmute()`, `doItemsMatch(slot1, slot2)` | Turtle-only; 1-based slots. |
| Iron Note Block | `noteBlock` | `playNote(instrument, note)`, `playSound(sound, [volume], [pitch])` | Instrument is 0–4, note 0–24, max 5 notes/tick; turtle variant. |
| Speaker | `speaker` | `speak(text, [range], [language], [wait])`, `synthesize(...)` | Uses Google Translate TTS + FreeTTS; rate-limited; turtle variant. Current decision: no custom TTS block/upgrade; CC keeps its native `speaker`/`cc.audio.tts` and optional FuzziTTS supplies synthesis. |
| Antenna | `antenna` | `getPlayers()`, `getHUD(player)`, `setLabel`, `getLabel`, `getInfectedEntities()`, `getInfectedEntity(id)` | Smart helmet + nano bots. |
| Time Sensor | `timeSensor` | `getDate()`, `getTime()`, `startTimer()`, `stopTimer()` | Simple, useful. |
| Environment Scanner | `environmentScanner` | `isRaining()`, `getBiome()`, `getTemp()`, `getTemperature()`, `isSnow()` | Turtle variant. |
| Interactive Sorter | `interactiveSorter` | `analyze()`, `push(side, [amount])`, `pull(side, [amount])`, `isInventoryPresent(side)` | 1-slot buffer + GUI. |
| Player Interface | `playerInterfacePPP` | `getPlayerInv(name)`, `setOutputSide(side)`, `setInputSide(side)`, `getOutputSide()`, `getInputSide()` | Permission card required by default; Lua object `LuaObjectPlayerInv` (`getStackInSlot`, `retrieveFromSlot`, `pushToSlot`, `push`, …). |
| Resupply Station | `resupplyStation` | `link(side|x,y,z)`, `resupply()` | Links to a player interface; turtle variant. |
| Turtle Teleporter (mk I/II) | `turtleTeleporter` | `teleport([link])`, `tp([link])`, `getLinks()`, `setName(name)` | Link with a repeater; fuel cost = distance × dimension × penalty; mk II more links. |
| Peripheral Container | `peripheralContainer` | `getContainedPeripherals()`, `wrapPeripheral(name)` | Stores up to N peripheral blocks; NBT round-trip; pocket variant. |
| ME Bridge | `meBridge` | `listAll()`, `listItems()`, `listCraft()`, `retrieve(item, amount)`, `craft(item, amount)` | AE2 network access. |
| Bee/Tree/Butterfly Analyzer | `analyzer` | `analyze()`, `isMember()` | Forestry species genomes. |
| RF Charger | `rfCharger` | (no Lua methods; charges turtle) | TE/BC RF → turtle fuel. |
| Smart Helmet | item + antenna | HUD Lua object: `getResolution`, `sendMessage`, `drawString`, `drawRectangle`, `drawBackground`, `drawTexture`, `addButton`, `addTextField`, … | Client GUI overlay, input events. |
| Nano Bots | item + antenna | entity control Lua object: `isPlayer`, `hurt`, `heal`, `getHealth`, `getMaxHealth`, `isDead`, … | Entity control, mixins. |
| Ridable Turtle | turtle upgrade | `getEntity()`, `mountNearbyEntity()`, `unmount()`, `up()` | Custom entity + input packets. |

### 5.2 Turtle upgrades

| Upgrade | Peripheral type | Methods |
|---|---|---|
| Chat Box | `chatBox` | `say`, `tell` |
| Player Sensor | `playerSensor` | `getNearbyPlayers`, `getAllPlayers` |
| Compass | `compass` | `getFacing()` |
| XP | `xp` | `add`, `getXP`, `getLevels`, `collect`, `setAutoCollect`, `enchant` |
| Barrel | `barrel` | `get`, `put`, `getUnlocalizedName`, `getLocalizedName`, `getItemID`, `getAmount`, `getOreDictEntries` |
| Ore Dictionary | `oreDictionary` | `getEntries`, `combineStacks`, `transmute`, `doItemsMatch` |
| Shears | (tool) | shears action on `use` |
| Environment Scanner | `environmentScanner` | `isRaining`, `getBiome`, `getTemp`, `getTemperature`, `isSnow` |
| Feeder | `feeder` | `feed()` |
| TTS Speaker | `tts_speaker` | `speak`, `synthesize` |
| Tank | `tank` | `getFluid`, `fill`, `drain`, `empty`, `emptyUp`, `emptyDown`, `suck`, `suckUp`, `suckDown` |
| Note Block | `noteBlock` | `playNote`, `playSound` |
| Ridable | `ridable` | `getEntity`, `mountNearbyEntity`, `unmount`, `up` |
| Dispenser | `dispenser` | `dispense`, `dispenseUp`, `dispenseDown` |
| Resupply | `resupply` | `link`, `resupply` |
| Chunk Loader | `chunkLoader` | no methods; keeps chunks loaded (radius config) |
| Sign Reader | `signReader` | `read`, `readUp`, `readDown` |
| Gardening | `gardener` | `getGrowth`, `getGrowthUp`, `getGrowthDown`, `fertilize`, `fertilizeUp`, `fertilizeDown` |
| Drop Collector | (passive) | collects drops |
| ProjectRed / BluePower tools | tool families | various |

### 5.3 Pocket upgrades

| Upgrade | Peripheral type | Methods |
|---|---|---|
| Motion Detector | `motionDetector` | no methods; event-driven |
| Peripheral Container | `peripheralContainer` | `getContainedPeripherals`, `wrapPeripheral` |

### 5.4 Config flags (PPP)

`enableChatBox`, `logCoords`, `readRange`, `sayRange`, `sayRate`, `allowUnlimitedVertical`,
`chatboxCommandPrefix`, `enablePlayerSensor`, `additionalMethods`, `sensorRange`,
`enableRFCharger`, `fuelRF`, `enableNavigationTurtle`, `enableXPTurtle`, `enableBarrelTurtle`,
`enableOreDictionary`, `oreDictionaryMessage`, `enableShearTurtle`, `enableAnalyzers`,
`enableTurtleTeleporter`, `teleporterPenalty`, `enableEnvironmentScanner`, `enableFeederTurtle`,
`enableVillagers`, `enableRedPowerLikeTurtles`, `enableSpeaker`, `speechRange`,
`enablePeripheralContainer`, `maxNumberOfPeripherals`, `enableMEBridge`, `enableTankTurtle`,
`maxNumberOfMillibuckets`, `enableSmartHelmet`, `enableNoteBlock`, `noteBlockRange`,
`enableReaderTurtle`, `enableGardeningTurtle`, `enableRidableTurtle`, `fuelPerTurtleMovement`,
`enableNanoBots`, `numberOfInstructions`, `secondsBeforeReversal`, `enableFlingingTurtle`,
`enableTimeSensor`, `enableChunkyTurtle`, `chunkLoadingRadius`, `enableInteractiveSorter`,
`enableResupplyStation`, `enablePlayerInterface`, `enableMotionDetector`, `enableAIChatBox`,
`enableInterfacePermissions`.

### 5.5 What to take (behaviour only)

- Chat box range/label/events + rate limit.
- Player sensor nearest-first + turtle variant.
- Ore dictionary turtle.
- Iron note block + turtle variant.
- Time/environment sensors.
- Interactive sorter.
- Player interface + permission card + resupply station (merge with PIM).
- Turtle teleporter with link tool and fuel penalty.
- Peripheral container/rack (rework).
- ME bridge / Forestry analyzers / RF charger (as integrations).
- Turtle upgrades: compass, XP, tank, barrel, shears, feeder, gardener, sign reader, dispenser,
  chunk loader, resupply, chat, speaker, note block, environment, player sensor.
- `/ppp`-style per-peripheral example mounts (as `/fuzzip/examples`).
- Rate limiter and 1-based slot handling.

### 5.6 What to leave

- The online Cleverbot API; AI chat only returns as an optional provider.
- Google Translate TTS; if TTS is wanted, use an offline engine and make it optional.
- CollectiveFramework.
- Mixins (accessors for entity buckets, GUI input) unless a concrete feature needs them.
- Villagers.
- ProjectRed/BluePower tool families in v1 (optional integrations later).
- Static maps keyed by computer id, static peripheral caches, and the old mounted-tile hacks.

---

## 6. Cross-mod feature ownership (who does what best)

| Area | Best source | Why |
|---|---|---|
| Adapter engine | OpenPeripheral | Mature annotation/composition/converter model |
| Generic machine integration | OpenPeripheral-Integration | Broadest mod coverage |
| Tool/player interaction | CCTweaks | Fake player, buckets, protection, dig factor |
| Computer upgrade | CCTweaks | In-place family change, NBT preservation |
| Sensor + entity metadata | OpenPeripheral-Addons | Richer than PPP's player-only sensor |
| Player inventory access | PPP + Addons PIM | PPP has permission card and Lua object; PIM has events |
| TTS | PPP | FreeTTS offline engine already bundled |
| Peripheral rack/container | PPP | NBT-preserving multi-peripheral block |
| Turtle teleporter | PPP | Link tool, fuel penalty, mk I/II |
| Diagnostics/self-test | CCTweaks | Proven harness |
| Docs mount | OpenPeripheral | `getAdvancedMethodsData` + `docs` + `multiperipheral` |
| Glasses/HUD | OpenPeripheral-Addons | Complete drawable/surface/capture stack |
| Smart helmet/nano bots | PPP | Unique, but complex |

This is the basis for the target catalogue: **OpenPeripheral's engine + CCTweaks' tooling +
Addons' sensor/selector + PPP's automation/turtle catalogue.**
