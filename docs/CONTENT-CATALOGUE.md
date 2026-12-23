# Content Catalogue

The target content of FuzziPeripherals: blocks, items, peripheral types, turtle upgrades, pocket
upgrades, methods and conventions. This is the implementable specification; it intentionally
leaves recipes and textures for the implementation phase.

Status: shipped-content catalog. Current decisions live in [FEATURE-MATRIX.md](FEATURE-MATRIX.md), implementation status in [ROADMAP.md](ROADMAP.md), and exact config keys in [CONFIG.md](CONFIG.md).
Generic capability types (`inventory`, `fluid_storage`, `energy_storage`, `machine`, vanilla
adapters) and the CC-vs-addon split are specified in
[GENERIC-PERIPHERALS.md](GENERIC-PERIPHERALS.md); this file covers concrete blocks, items and
upgrades.

---

## 1. Conventions

### 1.1 Peripheral type names

- New types are `snake_case`: `item_selector`, `player_interface`, `teleporter`.
- Types ComputerCraft already owns keep their names: `inventory`, `fluid_storage`,
  `energy_storage`, `chatbox`, `speaker`, `monitor`, `printer`, `drive`, `modem`.
- A type name is part of the public contract. Renaming one breaks every Lua program; add an alias
  type or a `getType()`-style method instead.

### 1.1.1 Legacy type aliases

Every composite peripheral implements `IMultiTypePeripheral`. `getType()` returns the primary
(snake_case) type; `getTypes()` returns the primary plus aliases, so old programs keep working:

| Primary | Aliases | Source |
|---|---|---|
| `sensor` | `playerSensor` (player-only methods still available) | PPP |
| `environment_sensor` | `environmentScanner` | PPP |
| `note_block` | `noteBlock` | PPP |
| `item_selector` | `openperipheral_selector` | OpenPeripheral Addons |
| `player_interface` | `playerInterfacePPP` | PPP |
| `teleporter` | `turtle_teleporter` | PPP |
| `peripheral_rack` | `peripheralContainer` | PPP |
| `me_bridge` | `meBridge` | PPP |
| `bee_analyzer` / `tree_analyzer` / `butterfly_analyzer` | `analyzer` | PPP |
| `compass` | `compass` | PPP |
| `xp` | `xp` | PPP |
| `sign_reader` | `signReader` | PPP |
| `dispenser` | `dispenser` | PPP |
| `chunk_loader` | `chunkLoader` | PPP |
| `gardener` | `gardener` | PPP |

The decorator adds adapter types alongside the target's own type. This is what lets
`peripheral.find("inventory")` keep finding a decorated chest while `peripheral.find("machine")`
also matches it. No `peripheral_proxy` type is registered: the proxy block is closed by design.

### 1.2 Methods

| Rule | Detail |
|---|---|
| Slot indexing | **1-based in Lua**, 0-based internally. Every method documents it. |
| Empty values | `nil` for “no item/fluid/entity”, not `false`. |
| Success | `true`/`false` for actions; a table for structured data. |
| Errors | `LuaException` with a message naming the bad argument, e.g. `Bad argument #1 (expected string, got nil)`. |
| Return shape | Prefer named tables (`{ name = ..., count = ... }`) over positional tuples, except where compatibility requires a tuple (Tool Manipulator). |
| Async | Methods that wait are `@Asynchronous` and return `MethodResult`; everything else returns immediately. |
| World access | Wrapped in `executeMainThreadTask` by the engine. |
| Rate limits | Chat/speaker/scan methods are rate-limited per peripheral; exceeding the limit raises a Lua error. |

### 1.3 Events

Events are queued with `computer.queueEvent(name, args)`. Names use `snake_case` and are
documented in `getAdvancedMethodsData()` under a synthetic `__events` key (or a separate
`getEvents()` method).

| Event | Source | Args |
|---|---|---|
| `chat` | chat box | `player, message` |
| `command` | chat box | `player, command, argsTable` |
| `death` | chat box | `player, killer, damageType` |
| `player_on` / `player_off` | player interface / PIM | `player, uuid` |
| `slot_click` | item selector | `slot` (1-based), `name` (computer attachment/peripheral name) |
| `entity_enter` / `entity_leave` | sensor (optional) | `id, type` |
| `player_enter` / `player_leave` | sensor (optional) | `name, uuid` |
| `neural_link_changed` | neural interface computer | `bound:boolean, terminalId:string\|nil, computerId:number` |

Event generation is config-gated where it costs a scan per tick.

### 1.4 NBT keys

Use a namespaced prefix for anything a player could see or an integration could read:

```
fuzziperipherals:owner
fuzziperipherals:label
fuzziperipherals:links
fuzziperipherals:timer
fuzziperipherals:filter
fuzziperipherals:upgrade
```

Short keys are acceptable inside our own item NBT (e.g. `fuzziperipherals:computer_upgrade`),
but never reuse a key another mod already owns.


### 1.5 Tooltips

Every block and item added by FuzziPeripherals must have a short, one-line tooltip. The tooltip
should say what the thing does, not repeat its name or recipe.

| Kind | Key | Implementation |
|---|---|---|
| Block item | `tile.<block unlocalized name>.tooltip` | Register the block with `ItemBlockTooltip` |
| Item | `item.<item unlocalized name>.tooltip` | Override `addInformation` |
| Meta variant | `item.<name>.<variant>.tooltip` | Branch on `ItemStack#getItemDamage` |

Keep it concise: one sentence, no control codes, no recipe details. For turtle/pocket upgrades,
mention both what the upgrade does and its stable upgrade id where useful.

---

## 2. Blocks

### 2.1 Sensor

| Property | Value |
|---|---|
| Block | `sensor` (one block, meta variants for colour/facing) |
| Type | `sensor` |
| Priority | P0 |
| Depends | none |
| GUI | none (right-click cycles range? config only) |
| Turtle | yes, same adapter |
| Textures | rotating dish model/TESR; simple fallback cube |

Methods:

```
getEntityIds(type, name?)            -> { id, ... }
getEntityData(id, type)             -> table (metadata: name, health, position, equipment, ...)
sense()                             -> { table, ... }   -- all living entities, nearest first
getEntityByUUID(uuid)               -> table or nil
getEntityByName(name)               -> table or nil
getPlayers()                        -> { { name, uuid, distance, x, y, z }, ... }
getPlayersInRange(range)            -> { player, ... }
isPlayersInRange(range)             -> boolean
isPlayerInRange(range, name)        -> boolean
getPlayersInCubic(x, y, z)          -> { player, ... }
isPlayersInCubic(x, y, z)           -> boolean
getPlayerPos(name, decimals?)       -> { name, uuid, x, y, z, dimension }
getClosestEntity(type)              -> table or nil
getClosestPlayer()                  -> table or nil
canSeeEntity(id, type)              -> boolean
canSeePlayer(name)                  -> boolean
getPlayerByName(name)               -> table
getPlayerByUUID(uuid)               -> table
getNearbyPlayers(range?)            -> { { player, distance }, ... }   -- PPP alias
getMobIds() / getMobData(id)        -> compatibility aliases
getMinecartIds() / getMinecartData(id)
sonicScan()                         -> { { x, y, z, type, color }, ... }
sonicScanTarget(dx, dy, dz)         -> { x, y, z, type, color }
getRange()                          -> number
setRange(range)                     -> boolean
getEntityTypes()                    -> { "mob", "minecart", "item", "item_frame", "painting" }
```

Rules:

- `type` is one of `mob`, `minecart`, `item`, `item_frame`, `painting` (case-insensitive).
- The optional `name` filters entity ids by a case-insensitive display-name substring.
- The sensor's own block is excluded from scans.
- `sonicScan` range is `1 + range/2`, capped by config (`maxScanBlocks`).
- Entity data includes `name`, `uuid`, `x/y/z`, `health`/`maxHealth` for living entities,
  `id`, `type`, and mod-specific metadata from the metadata registry.
- `getNearbyPlayers` is sorted nearest-first.
- `playerSensor` / `player_sensor` are legacy type aliases for `sensor`.
- `entity_enter` / `entity_leave` and `player_enter` / `player_leave` are config-gated and only scan while a computer is attached.

### 2.2 Chat Box (not a separate add-on block)

ComputerCraft 3.5 ships the `chatbox` block and turtle upgrade with `say`/`tell`, range, label and
chat/command/death events. FuzziPeripherals does not add a duplicate chat-box block, speaker block,
TTS helper or TTS turtle upgrade. Optional fully offline speech uses ComputerCraft's native
`cc.audio.tts` with FuzziTTS; optional local AI chat is the bundled `/fuzzip/localai` Lua helper
talking to a self-hosted OpenAI-compatible/Ollama endpoint. See [CC-UPSTREAM.md](CC-UPSTREAM.md)
and [TTS-AI-ANALYSIS.md](TTS-AI-ANALYSIS.md).

### 2.4 Vanilla Note Block adapter (no new block)

**Status: implemented as a stateful adapter on `TileEntityNote`.** CC's `speaker` already provides
`playNote`/`playSound`/`playAudio`/`stop`, and Plethora and AdvancedPeripherals both extend the
vanilla note block instead of adding an iron block. The adapter uses the vanilla note and
block-derived instrument, not a duplicate sound API. See [CC-UPSTREAM.md §3.7](CC-UPSTREAM.md#37-note-block-the-speaker-already-covers-the-sound-api).

| Property | Value |
|---|---|
| Target | `TileEntityNote` |
| Type | `note_block` (legacy alias `noteBlock`) |
| Priority | P1 |
| Depends | none |
| Block | none |

Methods:

```
getNote()                   -> number (0..24)
setNote(note)               -> boolean
changeNote()                -> number (wraps after 24)
getInstrument()             -> string
getInstrumentId()           -> number (0..4)
playNote()                  -> boolean
-- OpenPeripheral compatibility aliases
setPitch(note)              -> boolean
incrementPitch()            -> number
triggerNote()               -> boolean
```

Rules:

- `setNote` validates 0..24 and posts `ForgeHooks.onNoteChange`; a cancelled event returns false.
- `getInstrument`/`getInstrumentId` derive from the block below, exactly like vanilla: harp,
  basedrum, snare, hat or bass.
- `playNote` refuses when the block above is not air, matching vanilla's playback rule.
- There is no `playSound`; use CC's `speaker` for arbitrary sounds and audio streaming.

### 2.5 Time Sensor (dropped — redundant with base ComputerCraft)

**Status: not planned.** ComputerCraft already provides `os.time`, `os.day`, `os.date`,
`os.epoch` and timers. This block would duplicate them; only a stopwatch-style timer would remain,
which does not justify a block. The PPP `timeSensor` block is left alone by migration.

| Property | Value |
|---|---|
| Block | `time_sensor` (not implemented) |
| Type | `time_sensor` |
| Priority | P1 |
| Depends | none |
| Turtle | no |

Methods:

```
getTime()                  -> { worldTime, day, timeOfDay, moonPhase, isDay }
getDate()                  -> { year, month, day }
getWorldTime()             -> number
getDay()                   -> number
startTimer(ticks)          -> timerId
stopTimer(timerId?)        -> boolean
getTimer(timerId?)         -> { remaining, running }
```

Event: `timer` with `timerId`.

### 2.6 Environment Sensor

| Property | Value |
|---|---|
| Block | `environment_sensor` |
| Type | `environment_sensor` (legacy alias `environmentScanner`) |
| Priority | P1 |
| Depends | none |
| Turtle | yes (id 410) |

Methods:

```
getBiome()                  -> string
getBiomeId()                -> number
getTemp() / getTemperature()-> COLD, MEDIUM or WARM
isSnow()                    -> boolean
isRaining() / isThunder() / isSunny() / getWeather()
hasSky()                    -> boolean
getSkyLight() / getSkyLightLevel()
getBlockLight() / getBlockLightLevel()
getDayLightLevel()          -> number
getDimension() / getDimensionName() / isDimension(nameOrId)
getMoonId() / getMoonName() / isMoon(id) / getMoonPhases()
isSlimeChunk()              -> boolean
canSleepHere() / canSleepPlayer(name)
```

World time and calendar methods are deliberately omitted: ComputerCraft's `os.time`, `os.day`,
`os.date` and `os.epoch` already provide them. Entity scanning belongs to `sensor`.

### 2.7 Item Selector

**Status: implemented and supported.** The nine-slot ghost display block, custom renderer, TESR,
GUI and adapter landed with 12-direction orientation matching OpenPeripheral's old
`BlockRotationMode.TWELVE_DIRECTIONS` metadata order (0-11). Enabled by default
(`[item_selector] enabled=true`, `crafting=true`); the recipe is the existing shaped
`IGI / GSG / IGI` recipe (`I` = `ingotIron`, `G` = `paneGlass`, `S` = `dustRedstone` ore dictionary
entries). The primary peripheral type is `item_selector` with legacy alias
`openperipheral_selector`.

| Property | Value |
|---|---|
| Block | `item_selector` |
| Type | `item_selector` (alias `openperipheral_selector`) |
| Priority | P1 |
| Depends | none |
| Config | `item_selector.enabled=true`, `item_selector.crafting=true` |
| Recipe | `IGI / GSG / IGI` (`ingotIron`, `paneGlass`, `dustRedstone`) |
| Orientation | 12 directions, metadata 0-11; front/display face local +Y |
| Hardness | `Material.ground`, hardness 1.0, stone step sound |
| GUI | 9-slot ghost selector GUI with localized title/grid indicator and tiered slot backgrounds |
| Textures | front `item_selector.png`, side `item_selector_side.png`, bottom `item_selector_bottom.png` |

Methods:

```
getSlot(slot)               -> item table or nil
getSlots()                  -> sparse { [slot] = item, ... }
setSlot(slot[, item])       -> boolean true (copies item, stack size normalized to 1, nil clears)
setSlots(items)             -> boolean true (replaces all nine slots; missing entries clear)
clear()                     -> boolean true
getGridSize()               -> 0 empty, 1 single slot 1, 2 for 2x2 (slots 1/2/4/5), 3 for 3x3
```

- `getSlot(slot)` and `getSlots()` return the full inventory metadata schema: both
  OpenPeripheral-compatible keys (`id`, `name`, `mod_id`, `display_name`, `raw_name`, `qty`, `dmg`,
  `max_dmg`, `max_size`, optional `health_bar`) and current aliases (`registryName`, `displayName`,
  `count`, `damage`, `maxStackSize`). Input item tables accept `id`/`name`, `count`/`qty` and
  `damage`/`dmg` (`count` and `damage` take precedence if both are present).
- `setSlots(items)` keys must be whole numbers 1-9; fractional or non-number keys are rejected.

Event: `slot_click` sends two arguments: the 1-based slot number and the computer
attachment/peripheral name, for example `("slot_click", 5, "right")`. Empty visible slots,
sneak-clicks and clicks outside visible slots do not fire it.

Rules:

- Display-only ghost slots: stacks are defensively copied and forced to count 1, the tile exposes no
  automation/`IInventory`, items are never consumed, and breaking the block drops only the selector
  block.
- The GUI supports left/right set/clear and creative middle-click/pick-block clone to cursor at max
  stack size, and deliberately blocks shift-click, drag and automation.
- World interaction maps hit vectors through the orientation and the actual 3D slot boxes; the
  selection highlight matches the hovered displayed slot. A custom block renderer handles
  orientation-mapped icons and the inventory preview; the TESR renders display items with correct
  per-grid scales/centers, orientation transform, cached display entity and
  `RenderItem.renderInFrame` restoration. Renderer/highlight registration is gated by
  `item_selector.enabled`.
- NBT reads both legacy/current `Stack0`..`Stack8` and `slot0`..`slot8` (canonical `StackN`
  preferred, falling back to `slotN` for missing or malformed canonical keys), writes canonical
  `Stack0`..`Stack8` only, clears stale keys and normalizes loaded stacks to count 1. The old
  OpenPeripheral selector block, tile entity, string-id `StackN` payloads, and item are migrated
  by the optional Postea compatibility module under `compat/postea/`; see
  [MIGRATION.md](MIGRATION.md).

### 2.8 Peripheral Proxy (closed by design)

**Status: not planned and no block is registered.** The pre-init `preInit` provider and decorator
compose adapter methods onto natively resolved peripherals, and CC's full-block wired modem covers
remote access. No proxy block, `compat.proxyCollision` setting or `getProxyInfo` API exists.
Legacy `OpenPeripheral:peripheralproxy` blocks are deliberately left unmapped by Postea.

### 2.9 Peripheral Rack

| Property | Value |
|---|---|
| Block | `peripheral_rack` |
| Type | `peripheral_rack` (legacy alias `peripheralContainer`) |
| Priority | P2 |
| Depends | none |
| GUI | bounded module slots (`[peripheral_rack] slots`, default 6, range 1-6) |
| Textures | rack front with module slots |

Methods:

```
list()                          -> { { name, type, displayName }, ... }
getTypes()                      -> { type, ... }
wrap(indexOrType)               -> Lua object (typed module wrapper)
getCapacity()                   -> number
getContainedPeripherals()       -> legacy alias for list()
wrapPeripheral(indexOrType)     -> legacy alias for wrap()
```

Rules:

- Each slot accepts only an explicit `RackModules` registered block item (debug peripheral,
  sensor, environment sensor, player interface and optional wireless/ender modems). Generic
  inventory/fluid/energy adapters and live blocks (computers, turtles, monitors, printers, disk
  drives, wired modems, etc.) are rejected.
- On insertion the provider creates a detached module handle and stores the item plus optional
  tile NBT; tiles are ticked only while loaded and `tick_modules` is enabled.
- `list`/`wrap` are 1-based/type selectors; wrappers are per-computer attach-deduplicated and go
  stale after removal, breakage, ejection or unwrap invalidation.
- NBT round-trips each module; unknown/unregistered entries are rejected or skipped with a warning.
- No static maps keyed by coordinates or computer id. Full lifecycle/API details are in
  [PERIPHERAL-RACK.md](PERIPHERAL-RACK.md).

### 2.10 Player Interface

| Property | Value |
|---|---|
| Block | `player_interface` |
| Type | `inventory` primary (native local view) plus `player_interface`, `player_inventory`, `pim` aliases |
| Priority | P1 |
| Depends | none; optional Baubles-Expanded for `getPlayerBaubles` |
| GUI | eight permission-card slots + player inventory |
| Textures | screen with a player silhouette |

Methods:

```
getPlayerInv(name?)         -> player inventory object
getPlayerEquipment(name?)   -> armour + currently held item object
getPlayerBaubles(name?)     -> Baubles-Expanded slots object (optional)
getPlayerEnder(name?)       -> ender chest object
getPlayerNames()            -> { name, ... } (all online players)
hasPermission(name)         -> boolean
getStandingPlayer()         -> { name, uuid } or nil
setOutputSide(side) / getOutputSide()
setInputSide(side) / getInputSide()
```

Player inventory objects use 1-based slots and expose:

```
getSize()                   -> number
getStackInSlot(slot)        -> item table or nil
getSlotType(slot)           -> string (Baubles type; armour/held for equipment)
retrieveFromSlot(slot, amount) -> moved count
push(sourceSlot, amount)    -> moved count
pushToSlot(targetSlot, sourceSlot, amount) -> moved count
```

Events: `player_on`, `player_off` (`player, uuid`) from the local PIM plate.

Rules:

- Remote access requires a matching permission card by default (`player_interface.requireCard`).
- Cards carry `read`, `withdraw` and `deposit` flags. Right-click to bind; sneak-right-click cycles
  read -> read+withdraw -> read+withdraw+deposit -> none.
- Without a matching card, `getPlayerInv` and the other scoped getters raise a Lua error naming the
  missing permission.
- `getPlayerInv(nil)` uses the player standing on the block. Local access is enabled by default
  (`player_interface.localAccess`); it is physical-presence access and does not require a card.
- The sitting player's main inventory is exposed as the block's native `inventory` while local access
  is enabled. It is empty when nobody is standing on the block.
- Input/output sides are used only by the player scope transfer methods. They are configuration, not
  an item buffer.
- Equipment/bauble/ender scopes use the same read/withdraw/deposit checks as the main inventory. Moving
  items through the scope calls the underlying inventory setters, so armour and Baubles equip callbacks
  still run.
- Baubles is optional at runtime. The method is present in the docs but raises a clear Lua error when
  the mod is absent.
- `getPlayerNames` is an all-online convenience list. Use `sensor` for range-aware detection.

### 2.11 Interactive Sorter

| Property | Value |
|---|---|
| Block | `interactive_sorter` |
| Type | `interactive_sorter` |
| Priority | P1 |
| Status | ❌ dropped |
| Depends | none |
| GUI | 1-slot buffer + side config |
| Textures | hopper-like front |

> Dropped: the PPP sorter's transfer/analyze surface is covered by CC's native inventory methods
> and our generic `transfer` adapter. It is not a planned block.

Methods:

```
analyze()                   -> ItemStack table or nil
push(side, amount?)         -> boolean
pull(side, amount?)         -> boolean
isInventoryPresent(side)    -> boolean
getBuffer()                 -> ItemStack table or nil
setBuffer(item?)            -> boolean
```

### 2.11b Teleporter

| Property | Value |
|---|---|
| Block | `teleporter` |
| Type | `teleporter` |
| Priority | P1 |
| Status | ✅ implemented |
| Depends | none |
| GUI | none; linker item |
| Textures | ender/obsidian front |

A physical anchor that teleports the turtle standing in front of it. Links are created with the
`teleporter_linker` item: right-click the source anchor, then the destination. Sneak-right-click the
linker to cancel. `teleporter_upgrade` raises the anchor from 1 to 8 links.

Methods:

```
teleport(link?)            -> boolean
tp(link?)                  -> boolean
getLinks()                 -> { { dim, x, y, z, name }, ... }
getLinkCount()             -> number
getMaxLinks()              -> number
getTeleportCost(link?)     -> number
canTeleport(link?)         -> boolean
renameLink(link, name)     -> boolean
setName(link, name)        -> boolean
removeLink(link)           -> boolean
```

Rules:

- Link numbers are 1-based.
- The destination arrival block is the block in front of the destination anchor.
- Fuel cost is `ceil(Manhattan distance * (dimension difference + 1) * fuelPenalty)`.
- The source anchor consumes fuel only after destination and turtle validation.
- A failed `teleportTo` refunds the fuel.
- Destination obstruction checks include ambient entities; liquids and non-air blocks are rejected.
- The anchor has a configurable cooldown.
- The linker stores only the pending source; links live on the source anchor.

### 2.12 Resupply Station (not planned)

| Property | Value |
|---|---|
| Block | `resupply_station` |
| Type | `resupply_station` |
| Status | ❌ not planned — redundant with a chest/native inventory; unlimited remote pulling is balance-sensitive |

No implementation surface is planned. The useful part is already covered by a chest, ComputerCraft's
native inventory methods and normal turtle movement.

### 2.14 RF Charger

| Property | Value |
|---|---|
| Block | `rf_charger` |
| Type | `rf_charger` |
| Priority | P2 |
| Depends | CoFH RF API (optional) |
| GUI | none |
| Textures | charging pad |

Methods:

```
getEnergy()                 -> number
getEnergyCapacity()         -> number
getTurtleFuel()             -> number
isCharging()                -> boolean
setEnabled(enabled)         -> boolean
```

Rules:

- Charges a turtle in front; `fuelRF` RF per turtle fuel unit.
- No-op if no RF API is present; the block is not registered in that case.

### 2.15 ME Bridge

| Property | Value |
|---|---|
| Block | `me_bridge` |
| Type | `me_bridge` |
| Priority | P2 |
| Depends | AE2 (optional) |
| GUI | none |
| Textures | ME cable face |

Status: ✅ implemented with GTNH AE2 APIs.

Methods:

```
listAll() / listItems() / listCraft()
getItemDetail(item) / getAvailableItemCount(item)
retrieve(item, amount, direction) -> number
craft(item, amount) -> boolean
getEnergy() -> { stored, maxStored, avgUsage, avgInjection, idleUsage, powered }
getCellCount() / getCellStatus(index)
getCells() -> { { slot, status, type, powered }, ... }
getCraftingCPUs() -> { { name, busy, storage, coprocessors, output }, ... }
```

### 2.16 Forestry Analyzers

| Property | Value |
|---|---|
| Block | `bee_analyzer`, `tree_analyzer`, `butterfly_analyzer` (or one block + meta) |
| Type | `bee_analyzer` / `tree_analyzer` / `butterfly_analyzer` |
| Priority | P2 |
| Depends | Forestry (optional) |
| GUI | one specimen slot |

Methods:

```
analyze()                   -> genome table or nil
isMember()                  -> boolean
getSpecies()                -> table
getGenome()                 -> table
```

### 2.17 Debug Peripheral

| Property | Value |
|---|---|
| Block | `debug_peripheral` |
| Type | `debug_peripheral` |
| Priority | P1 (behind `debug.enabled`) |
| Depends | none |
| GUI | none |
| Textures | checkerboard |

Methods:

```
getSide()                   -> string
getPosition()               -> { x, y, z, dimension }
getComputerId()             -> number
echo(...)                   -> ...
```

### 2.18 Ticket Machine

| Property | Value |
|---|---|
| Block | `ticket_machine` |
| Type | `ticket_machine` |
| Priority | P3 |
| Depends | Railcraft (optional) |
| GUI | paper, black ink, ticket output and player inventory |
| Textures | `ticket_machine`, `ticket_machine_full` |

Status: ✅ implemented when Railcraft is present.

Methods:

```
createTicket(destination, amount?) -> boolean
getOwner()                          -> string
```

The machine consumes one paper and one black ink per ticket, validates a 1-32 character
destination and stamps the placing player's name/UUID into every Railcraft routing ticket.
The legacy type alias `openperipheral_ticketmachine` is accepted.

---

## 3. Items

| Item | Priority | Purpose |
|---|---|---|
| `computer_upgrade` | P0 | Implemented. Sneak-use on a normal computer/turtle; inventory recipes for computer, turtle and pocket; turtle costs 7 gold. |
| `tool_host` (meta 0) | P0 | Implemented. Crafting item for the Gripping Tool Host. |
| `tool_host` (meta 1) | P0 | Implemented. Crafting item for the Manipulative Tool Manipulator. |
| `permission_card` | P1 | Binds a player UUID to a player interface. |
| `teleporter_linker` | P1 | Stores a teleporter link; right-click to link/unlink. |
| rack hardware | P2 | Accepted hardware is the explicit `RackModules` block-item set; no separate `peripheral_module` item exists. |
| `motion_detector` | P3 | Pocket-upgrade crafting item; event-only motion detector. |
| `glasses` / `wireless_keyboard` | P3 | Implemented terminal display item and OPA-style mouse/keyboard capture device; computer-bound hosts are fixed Computer, Pocket Computer and Turtle (no production bridge). |
| `neural_interface` | P3 | Implemented Option 3 item-hosted neural computer and Brain bauble (Baubles `brain`/`head` slot, no helmet fallback), owner-only 39x13 terminal, glasses binding/HUD, event and generated `neural` API reference. `neural.listModules`/`hasModule`/`getModule` expose bounded stored modules; the fixed 54-method Neural Control module supports player and mob hosts, budgets, cleanup and opt-out gates, with bundled `neural.lua`, `neural_glasses.lua`, `neural_modules.lua`, `neural_control.lua`, `neural_bay.lua` and `neural_mob.lua` examples. See `docs/reference/neural.md` and implementation plans. |
| `neural_control_chip` | P3 | Physical Neural Control Chip module item (`fuzziperipherals:neural_control`): size-1 creative item, bundled texture/tooltip and `IRI / RER / IRI` recipe gated by `[neural] crafting`. Install in a Neural Module Bay slot; enables Neural Control under `[neural.control] controlEnabled=true` (opt-out default). |
| `peripheral_bay` | P3 | Physical Peripheral Bay module item (`fuzziperipherals:peripheral_bay`): size-1 creative item, bundled texture/tooltip and `IRI / GCG / IRI` recipe gated by `[neural] crafting`. Stores bounded rack hardware in module/item NBT and exposes fixed `list`/`wrap` via `neural.getModule("fuzziperipherals:peripheral_bay")`. |
| `neural_link` | P3 | Physical Neural Link Module item (`fuzziperipherals:neural_link`): size-1 creative item, bundled texture/tooltip and `IRI / RDR / IRI` recipe gated by `[neural] crafting`. Install on both a worn controller interface and an attached mob endpoint; owner-only pairing uses Neural Links GUI id 54 (default key `L`), with remote mobile terminal access bounded by `linkEnabled`, `linkMaxEndpoints` and `linkPairRange`. |
| `neural_debug_connector` | P3 | Temporary opt-in debugging-only item (no recipe): disabled/absent unless `[neural] debugConnectorEnabled=true`; when enabled, right-click an owned mob host within 8 blocks/dimension to open its local terminal (GUI id 53) with continuous auth checks. |
| `smart_helmet` / `nano_swarm` | P3 | Not separate items: smart-helmet HUD ideas are merged into glasses; nano-bot swarm/post-release exploration is deferred (`STRETCH-GOALS.md`). |

---

## 4. Turtle upgrades

Proposed stable ids (config-overridable, validated at startup):

| Id | Upgrade | Type | Peripheral type | Methods |
|---|---|---|---|---|
| 400 | Tool Host (Gripping) | Tool | — | ✅ none (tool action only) |
| 401 | Tool Manipulator (Manipulative) | Peripheral | `tool_manipulator` | ✅ `use[Up/Down]`, `canUse[Up/Down]`, `swing[Up/Down]`, `canSwing[Up/Down]`, `getTarget[Up/Down]` |
| 402 | Sensor | Peripheral | `sensor` | sensor methods (turtle range) |
| 404 | XP | Peripheral | `xp` | ✅ `add`, `getXP`, `getLevels`, `collect`, `setAutoCollect`, `enchant` |
| 405 | Tank | — | — | ⏸ deferred (not shipped) |
| 406 | Barrel | — | — | ⏸ deferred (not shipped) |
| 407 | Ore Dictionary | — | — | ❌ dropped |
| 408 | Shears | Tool | — | ✅ shears action |
| 409 | Feeder | Peripheral | `feeder` | ✅ `feed()` |
| 410 | Environment Sensor | Peripheral | `environment_sensor` | environment methods |
| 411 | (unassigned) | — | — | free |
| 412 | Dispenser | Peripheral | `dispenser` | ✅ `dispense[Up/Down]`, `canDispense` |
| 413 | Chunk Loader | Peripheral | `chunk_loader` | ✅ no methods; radius config |
| 414 | Resupply | Peripheral | `resupply` | ❌ not planned |
| 415 | (unassigned; note block is a vanilla adapter) | — | `note_block` | no turtle upgrade |
| 416 | (unassigned) | — | — | CC native chatbox covers it |
| 417 | (unassigned) | — | — | no custom TTS turtle; use native speaker/cc.audio.tts |
| 418 | Gardening | Peripheral | `gardener` | ✅ `getGrowth[Up/Down]`, `fertilize[Up/Down]` |
| 419 | Compass | Peripheral | `compass` | ✅ `getFacing` |
| 420 | Sign Reader | Peripheral | `sign_reader` | ✅ `read[Up/Down]` |
| 421 | Ridable | Peripheral | `ridable` | `getEntity`, `mountNearbyEntity`, `unmount`, `up` |

Ids 422–499 stay free; old unmapped/dropped ids are not reused. Never renumber a shipped id.

Every upgrade:

- has an `adjective` lang key (`turtle.fuzziperipherals.<name>.adjective`);
- has a crafting item and a recipe (config-disableable);
- appears in the creative tab under the turtle-upgrade sub-tab;
- updates its peripheral position on turtle movement (`update`).

---

## 5. Pocket upgrades

| Id | Upgrade | Peripheral type | Methods |
|---|---|---|---|
| 20 | Peripheral Container | `peripheral_container` | `list`, `getTypes`, `getCapacity`, `wrap`, `getContainedPeripherals`, `wrapPeripheral` |
| 21 | Motion Detector | `motion_detector` | ✅ no methods; events `locationChanged`, `rotationChanged`, `worldChanged`, `blockHit`, `rightClick` |
| 22–23 | — | — | free (not planned) |

Ids 24–29 stay free. CC reserves < 7.

---

## 6. Generic adapter methods (provider/decorator composite)

These are added to a resolved peripheral when the corresponding interface/class is present; provider/decorator composition preserves the native `inventory` / `fluid_storage` / `energy_storage` methods. No proxy block exists.

### 6.1 Inventory

```
find(filter)                -> { { slot, item }, ... }
count(filter)               -> number
sort() / condenseItems()    -> boolean
transfer(toName, fromSlot?, toSlot?, amount?) -> number
getInventorySize()          -> number
getStackInSlot(slot)        -> table or nil
getAllStacks()              -> { [slot] = item, ... }
swapStacks(from, to)        -> boolean
destroyStack(slot)          -> boolean
expandStack(item)           -> table
getItemMeta(slot)           -> table (metadata registry)
getInventoryName()          -> string
pullItem(direction, fromSlot, maxAmount?, intoSlot?) -> number
pushItem(direction, fromSlot, maxAmount?, intoSlot?) -> number
pullItemIntoSlot / pushItemIntoSlot -> aliases
```

### 6.2 Fluid

```
getTank(index)              -> { fluid, amount, capacity }
getTanks()                  -> { ... }
compareTank(index, fluid)   -> boolean
fillTank(index, fluid, amount?) -> number
drainTank(index, amount?)   -> number
```

### 6.3 Energy

```
getEnergy() / getEnergyCapacity()
getEnergyPerTick()          -> number
getMaxEnergyPerTick()       -> number
canExtract(side?) / canReceive(side?) -> boolean
```

### 6.4 Machine

```
isRunning()                 -> boolean
getProgress()               -> number (0..100)
getOwner()                  -> string
getSideConfig(side)         -> string
setSideConfig(side, mode)   -> boolean
getRedstoneControl() / setRedstoneControl(mode)
```

### 6.5 Metadata

```
getName() / getDisplayName()
getOreDict()                -> { entry, ... }
getTags()                   -> { tag, ... }
getEnchantments()           -> { { name, level }, ... }
getFluid()                  -> { name, amount }
getBurnTime()               -> number
getToolClass()              -> string
getDurability()             -> { damage, maxDamage }
```

---

## 7. Docs mounts and examples

```
/fuzzip/README
/fuzzip/docs                  -- docs <side> [method]
/fuzzip/multiperipheral       -- wrap several peripherals
/fuzzip/examples/
    chunk_loader.lua        compass.lua            computer_upgrade.lua
    dispenser.lua           environment_sensor.lua feeder.lua
    gardener.lua            glasses.lua            glasses_widgets.lua
    glasses_world.lua       ic2_crop.lua           ic2_heat_kinetic.lua
    ic2_machine.lua         ic2_reactor.lua        item_selector.lua
    localai.lua             me_bridge.lua          neural.lua
    neural_bay.lua          neural_control.lua     neural_glasses.lua
    neural_mob.lua          neural_modules.lua     peripheral_rack.lua
    player_interface.lua    pocket_container.lua   sensor.lua
    sign_reader.lua         teleporter.lua         tool_manipulator.lua
    tts.lua
```
```

Every example must be runnable with no arguments and must clean up after itself (close files,
stop loops on `Ctrl+T`).

---

## 8. Creative tab and recipes

- One creative tab `FuzziPeripherals`, with sub-tabs (or metadata groups):
  `Blocks`, `Items`, `Turtle Upgrades`, `Pocket Upgrades`, `Tools`.
- Recipes are shaped/shapeless Forge recipes, config-disableable per feature.
- No recipe depends on a mod that is not present; integration recipes are registered by the
  integration module only.
- Computer upgrade keeps CCTweaks' recipe shape (gold + stone) but under our namespace; CC:Tweaked-style direct gold recipes are accepted too.
- Turtle upgrades use a consistent “upgrade + peripheral ingredient” pattern; exact recipes are
  decided during implementation.

---

## 9. Textures and models

- 16×16 block/item textures, new assets (no PPP textures).
- Simple cube icons for most blocks; TESR only for:
  - sensor (rotating dish),
  - turtle teleporter (portal rings),
  - glasses / wearable overlay rendering,
  - neural interface / neural host attachment rendering.
- All client classes are `@SideOnly(Side.CLIENT)` and loaded through the client proxy.
