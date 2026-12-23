# Integration Matrix

Adapters that attach to blocks from other mods. The rule is the same as for vanilla:
**extend, don't replace.** A machine that is already `inventory` keeps that type; the decorator adds
the machine-specific methods on top.

> **Status:** all in-scope integration modules are implemented and validated. The `peripheral_proxy` block is closed by design; adapters compose through the provider/decorator and CC's full-block wired modem handles remote access.

This is an independent implementation. It does not depend on OpenPeripheral,
OpenPeripheral-Integration or OpenModsLib; the module list is the behavioural specification.

Status marks the current implementation state; an unmarked row is planned. Priority: P0/P1/P2/P3.

---

## 1. Integration architecture

```
IntegrationRegistry
 ├─ reads config keys (modules.<key>)
 ├─ checks Loader.isModLoaded(modid) or ModAPIManager.hasAPI(apiId)
 ├─ loads IntegrationModule.load()
 │    ├─ AdapterRegistry.register(adapter)
 │    ├─ MetaRegistry.register(provider)
 │    ├─ ConverterRegistry.register(converter)
 │    └─ registers blocks/items (e.g. me_bridge, analyzers)
 └─ logs one line per module: loaded / skipped / missing mod
```

Rules:

- An integration module is **never** loaded by classloading its third-party classes until
  `canLoad()` is true. Keep each module in its own package so the classloader only touches it
  after the gate.
- Optional dependencies are `compileOnly` + `devOnlyNonPublishable` in Gradle; no hard runtime
  dependency on AE2/IC2/etc.
- A module may register blocks/items, but only inside its own `load()` and only when the mod is
  present.
- A module that fails to load is logged and skipped; it must not take the mod down.
- Integration adapters use the same `@ScriptCallable` vocabulary as core adapters.

### 1.1 Composition with native ComputerCraft peripherals

ComputerCraft-Legacy 3.5+ resolves native `inventory` / `fluid_storage` / `energy_storage` and
generic adapters through its provider/decorator chain. FuzziPeripherals composes through that chain:

1. **Pre-init provider (non-native targets, e.g. AE2 grid host, IC2 reactor, Thaumcraft node):**
   the factory's provider claims the tile and builds the adapter peripheral.
2. **Decorator (native or already-resolved targets):** wrap the resolved peripheral through
   `GenericCombinedPeripheral` so native methods remain primary and integration methods are added
   beside them.
3. **Pre-init override:** where a mod tile is `IInventory` but needs an add-on-only type, the
   scoped pre-init provider can claim it while preserving CC's native inventory module.

The full-block wired modem handles remote access. No proxy block is built.

### 1.2 Config gates

Integration categories are namespaced Forge config categories documented in
[CONFIG.md](CONFIG.md), with `enabled` plus feature-area subkeys where registered. The main
registered integration/infrastructure gates include `vanilla`, `ae2`, `railcraft`,
`ticket_machine`, `thaumcraft`, `forestry`, `binnie`, `turtle_upgrades`, `tool_host`, `glasses`,
`neural`, `item_selector`, `player_interface`, `peripheral_rack`, `pocket_container`,
`pocket_motion`, `teleporter`, `sensor`, `environment_sensor` and `migration`. Module load is also
gated by `Loader.isModLoaded` for optional mod APIs.

---

## 2. Priority tiers

| Tier | Modules | Why |
|---|---|---|
| **P0** | vanilla + generic inventory/fluid/machine | Every world has them; foundational for content and test fixtures |
| **P1** | AE2, IC2, Railcraft, Thaumcraft, Forestry, Binnie, CoFH/TE | The common 1.7.10 tech-pack machines and the most-requested adapters |
| **P2** | BuildCraft, MFR, EnderStorage, Mystcraft, ComputerCraft | Common but narrower |
| **P3** | TMechanics, GregTech, Galacticraft, Botania, Blood Magic | Later / speculative |

---

## 3. Per-mod catalogue

### 3.1 Vanilla (`vanilla` + generic module) — ✅ implemented

| Target | Interface/class | Methods |
|---|---|---|
| Note block | `TileEntityNote` | `getNote`, `setNote(note)`, `changeNote`, `getInstrument`, `getInstrumentId`, `playNote`; aliases `setPitch`, `incrementPitch`, `triggerNote` |
| Comparator | `TileEntityComparator` | `getOutputSignal`, `setOutputSignal` |
| Beacon | `TileEntityBeacon` | `getPrimaryEffect`, `getSecondaryEffect`, `getLevels` |
| Brewing stand | `TileEntityBrewingStand` | `getBrewTime` |
| Furnace | `TileEntityFurnace` | `isBurning`, `getBurnTime`, `getCookTime`, `getCurrentItemBurnTime` |
| Mob spawner | `TileEntityMobSpawner` | `getSpawningMobName` |
| Jukebox | `TileEntityJukebox` | `getRecord`, `hasRecord` |
| Sign | `TileEntitySign` | `getLine(line)`, `setLine(line, text)`, `getLines`, `setLines`, `getText`, `setText` |
| Daylight sensor | `TileEntityDaylightDetector` | `hasSky`, `getBlockLight` |
| Skull | `TileEntitySkull` | `getType`, `getPlayer` |
| Flower pot | `TileEntityFlowerPot` | `getContents` |
| Fluid handler | `IFluidHandler` | `getTankInfo(side?)` (CC `fluid_storage` already covers most) |
| Fluid tank | `IFluidTank` | `getInfo` |
| Inventory | `IInventory` | `getInventoryName`, `getInventorySize`, `getStackInSlot`, `getAllStacks`, `condenseItems`, `swapStacks`, `destroyStack`, `expandStack` (composite only; CC `inventory` already covers basic access) |
| World inventory | `IInventory` | `pullItem(side, slot, amount?)`, `pushItem(side, slot, amount?)` |
| Item metadata | `ItemStack` | OPCore-compatible base keys plus enchantments, enchanted books, fluid containers, burn time, ore dictionary, NBT fingerprint, tool classes, tools, armor, swords and potions |
| Entity metadata | `Entity` | Item, painting, frame, bat, creeper, horse, living, pig, player, sheep, tameable, villager, witch, wolf, zombie and boss tables |

### 3.2 Applied Energistics 2 (`ae2`) — ✅ ME Bridge implemented

| Target | Interface/class | Methods |
|---|---|---|
| Network | `IGridHost` / grid | `details`, `getAvailableItemCount`, `getItemDetail(item)`, `getStoredPower`, `getMaxStoredPower`, `getAvgPowerInjection`, `getAvgPowerUsage`, `getIdlePowerUsage`, `getCraftingCPUs` |
| Interface | `IGridHost` + interface | `requestCrafting(item, amount?)`, `canExport(side)`, `export(side, item)` |
| Storage cell | `IChestOrDrive` | `getCellCount`, `getCellStatus(slot)` |
| Item stack | `IAEItemStack` | converter to/from Lua table |
| Storage cell item | item metadata | cell metadata |
| `me_bridge` block | `IGridHost` | `listAll`, `listItems`, `listCraft`, `getItemDetail`, `getAvailableItemCount`, `retrieve`, `craft`, `getEnergy`, `getCellCount`, `getCellStatus`, `getCells`, `getCraftingCPUs` |

Notes: AE2 grid hosts are not `IInventory`, so they attach directly; the `me_bridge` block is the
convenience surface for programs that do not want to wrap the network block.

### 3.3 IndustrialCraft 2 (`ic2`) — ✅ machine, reactor/chamber, crop, EU, heat/kinetic and item metadata landed

| Target | Interface/class | Methods |
|---|---|---|
| Electric machine | `IECMachine`/`TileEntityElectricMachine` | `getProgress` |
| Energy storage | `IEnergyStorage` | `getEUCapacity`, `getEUStored`, `getEUOutputPerTick` |
| Energy sink | `IEnergySink` | `getDemandedEnergy` |
| Energy source | `IEnergySource` | `getOfferedEnergy` |
| Energy conductor | `IEnergyConductor` | `getEUConductionLoss`, `getEUConductorBreakdownEnergy`, `getEUInsulationBreakdownEnergy`, `getEUInsulationEnergyAbsorption` |
| Reactor | `IReactor` | `getHeat`, `getMaxHeat`, `getEUOutput`, `isActive` |
| Reactor chamber | `IReactorChamber` | `isValid`, `getHeat`, `getMaxHeat`, `getEUOutput`, `isActive` |
| Crop | `ICropTile` | `getID`, `getSize`, `getGrowth`, `getGain`, `getResistance`, `getScanLevel`, `getNutrientStorage`, `getHydrationStorage`, `getWeedExStorage` |
| Heat source | `IHeatSource` | `getMaxKineticEnergy(side?)` |
| Kinetic source | `IKineticSource` | `getMaxKineticEnergy(side?)` |
| Electric item | item metadata | charge/tier metadata |

Notes: IC2 machines are often `IInventory`; they keep the native type through the decorator, while
non-inventory EU tiles are claimed by the pre-init provider. The `IEnergyStorage`, `IEnergySink`,
`IEnergySource` and `IEnergyConductor` rows are joined by standard/induction/blast/mass-fabricator
machine progress, reactor/chamber, crop statistics/actions, heat/kinetic and electric-item metadata.
Reactor-component item metadata is not a block-peripheral surface and remains out of scope.

### 3.4 Railcraft (`railcraft` config category: `carts`, `fuel`, …) — ✅

| Target | Interface/class | Methods / metadata |
|---|---|---|
| Boiler firebox | `TileBoilerFirebox` | `isBurning`, `getHeat`, `getMaxHeat`, `getHeatLevel`, `isBoiling`, `isSuperHeated`, `hasFuel`, `getBurnProgress` |
| Steam turbine | `TileSteamTurbine` | `getTurbineRotorStatus`, `getTurbineOutput`/`getOutput`, `getMainGauge`, `hasEnergy`, `getEnergy` |
| Coke oven / blast furnace | `TileMultiBlockOven` | `isCooking`, `isBurning`, `getCookTime`, `getTotalCookTime`, `getProgress`, `getBurnProgress` |
| Steam oven | `TileSteamOven` | `getCookTime`, `getProgress`, `hasFinishedCycle` |
| Rolling machine | `TileRollingMachine` | `getProgress`, `getProgressTime`, `canMakeMore`, `getUseLast`, `setUseLast` |
| Rock crusher | `TileRockCrusher` | `getProgress`, `getProcessTime`, `isCrushing` |
| Steam engine | `TileEngine` | `getEnergy`/`getMaxEnergy`/`getEnergyLevel`/`getEnergyStage`, `getCurrentOutput`, `getPistonSpeed`, `getProgress`, `isActive`, `isPowered` |
| World/personal anchor | `TileAnchorWorld` | `getAnchorFuel`, `hasFuel`, `hasActiveTicket`, `hasSentinel`, `getMaxSentinelChunks`, `isPowered` |
| Has cart | `IHasCart` | `hasCart` (requires BuildCraft) |
| Has work | `IHasWork` | `hasWork` (requires BuildCraft) |
| Needs fuel | `INeedsFuel` | `needsFuel` |
| Needs maintenance | `INeedsMaintenance` | `needsMaintenance` |
| Temperature | `ITemperature` | `getTemperature` |
| Carts | `IEnergyTransfer`, `IExplosiveCart`, `ILinkableCart`, `ILiquidTransfer`, `IPaintedCart`, `IRefuelableCart`, `IRoutableCart` | sensor entity fields `energy_cart`, `explosive_cart`, `linkable_cart`, `liquid_cart`, `painted_cart`, `refuelable_cart`, `routable_cart` |
| Boiler fuel | item metadata | `boiler_fuel` (fluid heat value or solid burn time) |
| Routing ticket | item metadata | `rail-ticket` (golden, destination, owner) |

Railcraft integration uses the GTNH Railcraft API/common classes. The oven, steam-oven, rolling-machine
and rock-crusher adapters require the BuildCraft API classes that Railcraft's machine hierarchy references;
the engine and anchor adapters do not. Cart metadata keeps the original OpenPeripheral field names alongside
the newer names (`maxPower`/`currentPower`/`powerTier`/`transferRate`, `isFilling`), boiler fuel keeps
`per_bucket`, and tickets keep `dest`. The OpenPeripheral-Addons `ticket_machine` block is implemented as a separate FuzziPeripherals content module (with Railcraft integration), alongside routing-ticket metadata.

### 3.5 Thaumcraft (`thaumcraft`) — ✅

Thaumcraft integration is deliberately read-only for aspect, essentia and node state. Mutating API
methods (`setAspects`, `addToContainer`, `takeEssentia`, node setters, vis drain, research writes,
infusion triggers and golem control) are not exposed.

| Target | Interface/class | Methods / metadata |
|---|---|---|
| Aspect containers | `IAspectContainer` | `getAspects`, `getAspectsSum`, `getAspectTable`, `getAspectCount` |
| Essentia transport | `IEssentiaTransport` | `getEssentiaType/Amount`, `getSuctionType/Amount`, `getMinimumSuction`, `isConnectable`, `canInputFrom`, `canOutputTo`, `renderExtendedTube` |
| Nodes | `INode`, `TileNodeEnergized` | `getNodeType`, `getNodeModifier`, `getNodeId`, `getAspectsBase`, `getNodeVisBase`; energized nodes add aura base/range/attunement |
| Node infrastructure | `TileVisRelay`, `TileNodeStabilizer`, `TileNodeConverter` | relay attunement/range/source/colour/orientation, stabilizer lock/count, converter status/count |
| Jars / brain jars | `TileJarFillable`, `TileJarBrain` | filter/tag/amount/capacity/lid, stored/max XP |
| Alembic | `TileAlembic` | aspect/filter/amount/capacity/placement state |
| Arcane bore | `TileArcaneBore` | tools, working state, radius, speed, fortune, Silk Touch, native clusters |
| Arcane ear | `TileSensor` | note/tone get/set and redstone pulse |
| Deconstructor | `TileDeconstructionTable` | aspect, item, break time, progress |
| Crucible / arcane furnace | `TileCrucible`, `TileArcaneFurnace` | heat/water/aspect tags, cooking and speed progress |
| Centrifuge | `TileCentrifuge` | input/output aspects, processing, power, rotation |
| Thaumatorium | `TileThaumatorium` | current/max/queued recipes, input/output, suction |
| Essentia storage | `TileEssentiaReservoir`, `TileEssentiaCrystalizer` | capacity, stored/display aspects, power |
| Lamps / scrubber | `TileArcaneLampGrowth`, `TileArcaneLampFertility`, `TileFluxScrubber` | charges, essentia and power |
| Mirrors | `TileMirror`, `TileMirrorEssentia` | link state and coordinates, validity, instability |
| Warded blocks | `TileWarded`, `TileWardingStone` | owner, disguise, light, safe-removal and power state |
| Research / wand devices | `TileResearchTable`, `TileWandPedestal`, `TileFocalManipulator` | bonus aspects, drain state, focus aspects/upgrade/rank |
| Bellows / alchemy | `TileBellows`, `TileAlchemyFurnace`, `TileAlchemyFurnaceAdvanced` | inflation, orientation, cooking/burn progress, vis/heat/power |
| Tubes / infusion | `TileTubeFilter`, `TileTubeBuffer`, `TileTubeValve`, `TileInfusionMatrix`, `TileInfusionPillar` | filter, buffer amount, valve state, infusion activity/symmetry/instability/orientation |
| Item metadata | interfaces | `essentia_container`, `wand_focus`, `runic`, `goggles`, `wand`, `research_note`, `thaumcraft_aspects` |
| Golem entities | `EntityGolemBase` | sensor `golem` table: type, owner, carry limits, carried item/fluid, essentia, upgrades, colours |

The aspect converter preserves the OpenPeripheral-compatible `{name, quantity}` entry shape and adds
`tag`; `getAspectsSum` remains name-keyed and `getAspectTable` is tag-keyed. Aspect mutations and
node setters are intentionally omitted.

### 3.6 Forestry (`forestry`) — ✅

| Target | Interface/class | Methods / metadata |
|---|---|---|
| Bee housing | `IBeeHousing` | `canBreed`, `breedingProgress`, `getQueen`, `getDrone`, `getOwnerName`, `getTemperature`, `getHumidity`, `getBlockLightValue`, `canSeeSky`, `hasErrors` |
| Breeding catalogue | `IBeeHousing` | `getBeeBreedingData`, `listAllSpecies`, `getBeeParents`, `getBeeChildren` |
| Powered machines | `TilePowered` | `getProgress`, `getWorkCounter`, `getWorkCycleTicks`, `getEnergyPerWorkCycle`, `getStoredEnergy`, `getMaxStoredEnergy`, `isWorking` |
| Analyzer | `TileAnalyzer` | `getDisplayedStack`, `getDisplayedIndividual` |
| Moistener | `TileMoistener` | `isWorking`, `isProducing`, `getProgress`, `getConsumptionProgress`, `getResourceLevel` |
| Raintank | `TileRaintank` | `isFilling`, `getProgress` |
| Worktable | `TileWorktable` | `hasRecipeConflict`, `getResult`, `getIngredientsStorage` |
| Farm control | `TileFarmControl` | `getCoords`, `getArea`, `getOffset`, `getStoredFertilizer`, `getFarmLogicName`, `getFarmLogicNames` |
| Engine | `TileEngine` | `isActive`, `getCurrentOutput`, `getHeat`, `getTemperatureState`, `getProgress`, `getBurnTimeRemaining`, `getStoredEnergy`, `getMaxStoredEnergy` |
| Individuals | item metadata | `individual` table for bees, princesses, drones, saplings, germlings and butterflies |
| Bee/butterfly entities | sensor metadata | `bee` and `butterfly` tables |

The breeding catalogue preserves the old OpenPeripheral table shapes: mutation `allele1`/`allele2`/`result`, `chance`, `specialConditions`, and allele `{name, uid}` entries. Secret species and mutations are opt-in via `showHiddenBees`/`showHiddenMutations`. Genome tables are only built for analyzed individuals; no analysis, breeding, genome or inventory mutation is exposed.

### 3.7 Binnie (`binnie`) — ✅

| Target | Interface/class | Methods / metadata |
|---|---|---|
| Binnie machines | `TileEntityMachine` | `getPackageUID`, `getPackageName`, `getMachineOwnerName`, `getStoredEnergy`, `getMaxStoredEnergy`, `isInProgress`, `getProcessProgress`, `getProcessTime`, `getProcessEnergy`, `getProcessEnergyPerTick`, `getBinnieTanks` |
| Breeding systems | `IBeeHousing` + `ManagerGenetics` | `getBinnieSystems`, `getBinnieSpecies`, `getBinnieBranches`, `getBinnieMutations`, `getBinnieResultantMutations`, `getBinnieFurtherMutations`, discovered species/mutations/branches |
| Botany flower | `TileEntityFlower` | `getFlower`, `getAge`, `getMaxAge`, `isWilted`, `isFlowered`, `isPollinated`, `isBreeding`, colours, soil pH/moisture/type |
| Extra Bees alveary | `TileExtraBeeAlveary` | `isAssembled`, `getAlvearyBlockCount`, `getBeeModifierCount` |
| Individual metadata | item detail | Binnie flowers and Binnie genetic items via `individual` |
| Gene/serum metadata | item detail | `serum` with gene chromosome, allele, root and corruption state |
| Extra Trees metadata | item detail | `wood` with plank name, description and colour |
| Extra Bees products | item detail | `comb`, `propolis` and `honey_drop` names/colours |

All Binnie state is read-only. Machine process, power, tank and package data are snapshots. Alveary methods never touch an unformed controller. Botany soil and flower access is read-only; no fertilise, degrade, mate, age, shear, bonemeal or genome mutation paths are exposed.

### 3.8 CoFH / Thermal Expansion (`cofh`, `thermal_expansion`) — ✅

| Target | Interface/class | Methods / metadata |
|---|---|---|
| CoFH inventory | `IInventoryHandler` | `getInventoryContents`, `getSizeInventory`, `isEmpty`, `isFull`, `getInventoryConnection` |
| Facing / sides | `IReconfigurableFacing`, `IReconfigurableSides` | `getFacing`, `allowYAxisFacing`, `getNumConfig` |
| Redstone / security | `IRedstoneControl`, `ISecurable` | `getRedstoneControl`, `isPowered`, `getAccess`, `getOwnerName`, `getOwnerUUID` |
| Augments | `IAugmentable` | `getAugmentSlots`, `getAugmentStatus`, `getAugmentInfo` |
| Ender transport | `IEnderAttuned`, `IEnder*Handler` | `getChannelName`, `getFrequency`, `canSend*`, `canReceive*` |
| TE machines | `TileMachineBase`, `TileDynamoBase` | progress, speed, machine name/type, stored energy/capacity, fuel duration |
| TE tesseract | `TileTesseract` | item/fluid/energy mode, owner check |
| TE storage | `TileCache`, `TileTank` | stored item/count/capacity/lock, tank capacity/amount/fluid/type |
| TE light | `TileLight` | colour, light/internal light, mode, powered, style, alignment |
| Item metadata | CoFH item interfaces | `energy_te`, `augumented`/`augmented`, `empowered`, `container`, `multi_mode` |

CoFH energy storage and per-tick methods remain in the generic `energy_storage` adapter. The CoFH module adds prefix-safe state methods; no setter or security mutation is exposed.

### 3.9 Thermal Dynamics (`thermal_dynamics`) — ✅

| Target | Interface/class | Methods |
|---|---|---|
| Duct | `TileTDBase` | `getDuctType`, `getDuctName`, `getPathWeight`, `getConnection`, `getAttachments`, `isInput`, `isOutput`, `isNode` |
| Attachments | `ServoItem`, `RetrieverItem`, `Relay`, `ConnectionBase` | name/id/slots/redstone, servo speed/range/stuffed, relay power/invert/threshold, filter flags/levels/stacks |

All duct and attachment data is read-only. No duct connection, filter, servo, retriever or relay mutation is exposed.

### 3.10 BuildCraft (`buildcraft`) — ✅

| Target | Interface/class | Methods / metadata |
|---|---|---|
| Pipes | `IPipeTile`, `IPipe` | `getPipeType`, `getPipeColor`, `isPipeConnected`, `hasGate`, `isWired`, `isWireActive`, `hasPipePluggable`, `hasBlockingPluggable`, `getPluggable`, `getGate` |
| Machines | `IHasWork`, `IControllable` | `hasWork`, `getControlMode` |
| Facades | `IFacadeItem` | item `facade` metadata with facade type and represented block/meta list |
| Robots | `EntityRobotBase` | sensor `robot` metadata with id, energy, movement, inventory state, docking station and board |

Pipe gates, wires and pluggables are read-only snapshots. No pipe injection, gate mutation, facade placement, robot docking or item transfer is exposed.

### 3.11 MineFactory Reloaded (`mfr`) — ✅

| Target | Interface/class | Methods |
|---|---|---|
| Auto anvil | tile | `getRepairOnly`, `setRepairOnly` |
| Auto disenchanter | tile | `getRepeat`, `setRepeat` |
| Auto enchanter | tile | `getTargetLevel`, `setTargetLevel` |
| Auto jukebox | tile | `getCanCopy`, `getCanPlay`, `copy`, `play`, `stop` |
| Auto spawner | tile | `getSpawnExact`, `setSpawnExact` |
| Chronotyper | tile | `getMoveAdults`, `setMoveAdults` |
| Chunk loader | tile | `getRadius`, `setRadius` |
| Deep storage | `IDeepStorageUnit` | `getStoredItems`, `getMaxStoredItems` |
| Ejector | tile | `getIsWhitelist`, `setIsWhitelist`, `getMatchNBT`, `setMatchNBT`, `getMatchMeta`, `setMatchMeta` |
| Harvester | tile | `getShearLeaves`, `setShearLeaves`, `getHarvestShrooms`, `setHarvestShrooms` |
| Safari net | item metadata | captured entity metadata |

### 3.12 EnderStorage (`enderstorage`) — ✅

| Target | Interface/class | Methods |
|---|---|---|
| Frequency owner | `TileFrequencyOwner` | `getFrequency`, `setFrequency`, `getColors`, `getColorNames`, `setColors`, `setColorNames` |

Frequency is 0–4095. Colours use ComputerCraft colour bitmasks or EnderStorage colour names; the legacy `getColours`/`setColours` aliases are retained.

| Target | Methods |
|---|---|
| Frequency owner (chest/tank) | `getColors`, `getColorNames`, `setColors`, `setColorNames`, `getFrequency`, `setFrequency` |

### 3.13 Mystcraft (`mystcraft`) — ✅ v2

| Target | Methods |
|---|---|
| Writing desk | `getMaxNotebookCount`, `getNotebookName(slot)`, `getNotebookSize(slot)`, `getNotebookStackInSlot(slot, page)`, `getLastNotebookSlot`, `getNotebook(slot)`, `pushNotebookPage`, `pullNotebookPage`, `writeSymbol` |
| Notebook object | `getName`, `getAllPages`/`getPages`, `getSlotCount`, `getPageFromSlot(slot)` |
| Book/page item | `myst_book`, `symbol`, `link_panel` metadata |

Version gate: requires Mystcraft `0.11.6.02` or newer and obtains `linking`, `linkingprop`, `page`
and `symbol` APIs through the `Mystcraft` `API` IMC hook. The v1 notebook-inventory layout is not
ported; v1-only packs still need the legacy integration.

### 3.14 Tinkers' Mechworks (`tmechworks`) — ✅

| Target | Methods |
|---|---|
| Drawbridge | `hasExtended`, `getPlacementDirection` |

### 3.15 ComputerCraft (`computercraft`) — ✅ metadata

| Target | Metadata key | Fields |
|---|---|---|
| `IComputerItem` | `computer` | id, label, family |
| `ITurtleItem` | `turtle` | left/right upgrade, fuel |
| `IMedia` / disk | `disk` | label, audio record |
| `ItemPrintout` | `printout` | title, pages, text |

| Target | Methods |
|---|---|
| Computer item | computer id/family/label metadata |
| Turtle item | turtle id/family/upgrades metadata |
| Media (disk/printout) | media metadata |
| Printer | printout metadata |

This module is for *item/entity metadata*, not for attaching to CC blocks (CC's own provider
already does that).

### 3.16 Future / deferred

| Mod | Why deferred |
|---|---|
| GregTech | Large API surface; GTNH-specific; separate module after the core integrations settle. |
| Galacticraft | Not in the five sources; oxygen/energy/rocket peripherals could be useful. |
| Botania | Mana pool/spreader adapters; not in the current catalogue. |
| Blood Magic | Altar/network adapters; lifecycle-heavy. |
| Witchery | Altar/spirit adapters; niche. |
| OpenComputers | Out of scope (OpenPeripheral covers it). |

---

## 4. Metadata providers to port

| Provider | Source | Used by |
|---|---|---|
| Enchantment / enchanted book | OpenPeripheral-Integration vanilla | item detail, sensor |
| Fluid container | vanilla | item detail |
| Burn time | vanilla | item detail |
| Ore dictionary | vanilla | item detail, ore dictionary turtle |
| Fingerprint | vanilla | item comparison |
| Tool / tool class / armor / sword | vanilla | item detail |
| Potion | vanilla | item detail |
| Entity living / player / item / frame / painting / villager / horse / sheep / wolf / ocelot / tameable / creeper / zombie / witch / bat | vanilla | sensor `getEntityData` |
| CoFH augmented/empowered | CoFH | item detail |
| Forestry individual | Forestry | analyzer |
| AE2 storage cell | AE2 | item detail |
| Railcraft cart/fuel | Railcraft | entity/item detail |
| Thaumcraft aspect/runic/wand | Thaumcraft | item detail |
| Mystcraft book/page | Mystcraft | item detail |
| MFR SafariNet | MFR | item detail |
| BuildCraft facade | BuildCraft | item detail |
| CC computer/turtle/media/printout | ComputerCraft | item detail |

---

## 5. Adding a new integration — checklist

1. Create `integration/<mod>/` with a `Module<Mod>` class implementing `IntegrationModule`.
2. Add an entry to the `IntegrationModules` table (key, factory).
3. Add `compileOnly` + `devOnlyNonPublishable` deps to `dependencies.gradle`.
4. Write adapters with `@ScriptCallable`; target an interface where possible, a class only when
   the interface does not expose what is needed.
5. Register metadata providers/converters in `load()`.
6. Add a game test that:
   - boots only when the mod is present (`-Pwith<Mod>`),
   - creates the target block or fixture,
   - wraps it through a real CC computer/provider or decorator,
   - calls every method through Lua.
7. Add a row to this file and to [FEATURE-MATRIX.md](FEATURE-MATRIX.md).
8. Log the module as loaded/skipped in `/fuzziperipherals modules`.

---

## 6. Integration testing without the mod

- Unit-test the adapter class with a Mockito mock of the target interface; assert method
  metadata and conversion, not world behaviour.
- Game-test the real block only when the optional mod is on the classpath; keep the test module
  separate from the shipped jar.
- The smoke server must boot with **no** optional mods and log the skipped modules, not crash.
