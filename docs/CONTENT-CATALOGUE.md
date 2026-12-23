# Content Catalogue

The target content of FuzziPeripherals: blocks, items, peripheral types, turtle upgrades, pocket
upgrades, methods and conventions. This is the implementable specification; it intentionally
leaves recipes and textures for the implementation phase.

Status: target specification. Implementation state lives in [FEATURE-MATRIX.md](FEATURE-MATRIX.md) and [ROADMAP.md](ROADMAP.md); entries may be ahead of the current branch.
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
| `chat_box` | `chatBox` | PPP |
| `sensor` | `playerSensor` (player-only methods still available) | PPP |
| `environment_sensor` | `environmentScanner` | PPP |
| `note_block` | `noteBlock` | PPP |
| `item_selector` | `openperipheral_selector` | OpenPeripheral Addons |
| `interactive_sorter` | `interactiveSorter` | PPP |
| `player_interface` | `playerInterfacePPP` | PPP |
| `teleporter` | `turtle_teleporter` | PPP |
| `peripheral_rack` | `peripheralContainer` | PPP |
| `tts_speaker` | — (CC's native `speaker` is separate) | PPP |
| `me_bridge` | `meBridge` | PPP |
| `bee_analyzer` / `tree_analyzer` / `butterfly_analyzer` | `analyzer` | PPP |
| `compass` | `compass` | PPP |
| `xp` | `xp` | PPP |
| `barrel` | `barrel` | PPP |
| `ore_dictionary` | `oreDictionary` | PPP |
| `sign_reader` | `signReader` | PPP |
| `dispenser` | `dispenser` | PPP |
| `chunk_loader` | `chunkLoader` | PPP |
| `gardener` | `gardener` | PPP |

The decorator adds adapter types alongside the target's own type. This is what lets
`peripheral.find("inventory")` keep finding a decorated chest while `peripheral.find("machine")`
also matches it. The proxy's separate `peripheral_proxy` type is not built: the block is closed by design.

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

**Status: not planned as a separate block.** CC-Legacy 3.4 already ships the `chatbox` block,
turtle and pocket with `say`/`tell`, range, label and chat/command/death events. The missing policy
is recorded in [CC-UPSTREAM.md §3.6](CC-UPSTREAM.md#36-chat-box-upstream-the-missing-policy-do-not-add-a-block).

| Property | Value |
|---|---|
| Block | `chat_box` |
| Type | `chat_box` |
| Priority | P1 |
| Depends | none |
| GUI | none |
| Turtle | yes |
| Textures | cube with a speech-bubble icon |

Methods:

```
say(text, range?, unlimitedY?, label?)          -> boolean
tell(player, text, range?, unlimitedY?, label?) -> boolean
getLabel() / setLabel(label)
getRange() / setRange(range)
```

Events: `chat`, `command`, `death`.

Rules:

- Range is clamped to `config.chat.sayRange` (default 64; negative = unlimited).
- `unlimitedY` only works when `config.chat.allowUnlimitedVertical` is true.
- Rate limit: `config.chat.sayRate` messages/second (default 1).
- `config.chat.logCoords` prefixes messages with coordinates; when true, `label` is rejected.
- Do **not** replace CC's `chatbox` block or type.

### 2.3 TTS Speaker

| Property | Value |
|---|---|
| Block | `tts_speaker` |
| Type | `tts_speaker` |
| Priority | P3 (deferred) |
| Depends | offline TTS engine (optional) |
| Turtle | yes (P3) |

Methods:

```
speak(text, range?, voice?, wait?)     -> boolean
synthesize(text, voice?)               -> boolean
stop()                                 -> boolean
getVoices()                            -> { voice, ... }
```

Rules:

- Offline only. No Google Translate/network calls.
- Disabled by default (`config.speaker.enableTts = false`); CC's native `speaker` block/type remains the
  audio surface; this block only adds TTS.
- Rate-limited and range-clamped.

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

**Status: closed.** Not planned. The provider/decorator handles local method composition and CC's full-block
wired modem handles remote access. Keep this specification only as historical reference for a future per-block
opt-in case.

| Property | Value |
|---|---|
| Block | `peripheral_proxy` |
| Type | target type (or `peripheral_proxy` if no target) |
| Priority | Deferred; no first-release priority |
| Depends | none |
| GUI | none; right-click opens a small info GUI? optional |
| Textures | directional face with a cable/plug |

Methods added to the merged peripheral:

```
getProxyInfo()              -> { targetType, targetX, targetY, targetZ, side, methodCount }
getTargetType()             -> string
getTargetMethods()          -> { method, ... }
refresh()                   -> boolean
```

Rules:

- Faces the block it was placed against; re-resolves on neighbour/te changes.
- Resolves the target tile through `IPeripheralTargeted.getTarget()` when the target peripheral
  provides it, otherwise through `world.getTileEntity` at the target position. The tile class is
  what the adapter registry is keyed by.
- Merges target methods + adapter methods; collisions resolved by `compat.proxyCollision`
  (`target` default, `adapter`, `error`).
- `getType()` returns the target type when a target exists, so `peripheral.find("inventory")`
  still works. `getTypes()` copies every type the target reports, then adds `peripheral_proxy` and
  any adapter-specific type (e.g. `ic2_machine`); set
  `compat.proxyAdvertiseTargetType = false` if that shadows a real peripheral in
  `peripheral.find`.
- `attach`/`detach` are forwarded to the wrapped target exactly once per computer.
- `equals` compares target position + method set, not object identity.
- Does **not** implement `IInventory`/`IFluidHandler` itself, or CC would shadow it.

### 2.9 Peripheral Rack

| Property | Value |
|---|---|
| Block | `peripheral_rack` |
| Type | `peripheral_rack` |
| Priority | P2 |
| Depends | none |
| GUI | module slots (up to `config.rack.capacity`, default 6) |
| Textures | rack front with module slots |

Methods:

```
list()                      -> { { name, type }, ... }
getTypes()                  -> { type, ... }
wrap(name)                  -> Lua object (proxied peripheral)
getCapacity()               -> number
getModuleInfo(name)         -> { type, methods }
```

Rules:

- Modules are our own peripheral items (or supported blocks), not arbitrary tile snapshots.
- Each module gets a stable name (`1`, `2`, … or a user label).
- NBT round-trips each module; an unknown module id is skipped with a log line.
- No static maps keyed by computer id; no reusing a tile's coordinates for another tile.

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
| `peripheral_module` | P2 | Rack module item (one per supported peripheral). |
| `motion_detector` | P3 | Pocket-upgrade crafting item; event-only motion detector. |
| `glasses` / `keyboard` | P3 | Wearables (deferred). |
| `neural_interface` | P3 | N1-N4 merged and N5 implemented/validated on `feature/neural-interface-n5` (release/manual validation pending); K0 neural module seam and storage implemented and manually validated (computer 34); K1 player-host neural control module implemented/automated-validated on `feature/neural-modules-k1` (manual validation complete on computer 34); K2 physical `neural_control_chip`/`peripheral_bay` items, owner-only Neural Module Bay GUI and Peripheral Bay module implemented on `feature/neural-modules-k2` (automated validation covered; manual validation pending on computer 34); K3 mob hosts and advanced neural control expansion implemented on `feature/neural-modules-k3` (automated validation covered; manual validation pending on computer 34): Brain bauble item-hosted neural interface computer with live `NeuralComputer`, owner-only host lifecycle, 39x13 terminal opened by the config-gated debug hotkey (default N), and owner-only glasses linking/HUD; Baubles `brain`/`head` slot only (no helmet fallback), owner-only player v1; no new block or protocol. Binding paths: held glasses + held neural (main/offhand, Backhand optional), worn neural + held glasses, worn glasses + held neural, and worn-to-worn while sneaking with empty hands; preserves `openp.guid` and `fuzziperipherals_bound_computer`. The existing `glasses` global API/HUD is available on linked neural computers; `neural_link_changed` event args are `bound:boolean`, `terminalId:string|nil`, `computerId:number` (unbound sends nil; no startup event). Global `neural` API methods: `getComputerId`, `getHostId`, `getOwner`, `getOwnerId`, `getLabel`, `setLabel`, `isWorn`, `isBoundToGlasses`, `getBoundGlassesTerminal`, `getCapabilities`, plus K0 `listModules` (deterministic slot-order ID array/table), `hasModule(id)` (exact-ID boolean) and `getModule(id)` (typed fixed-method module object or `nil`); `capabilities` report `host=player`, `computer=true`, `glasses=true`, `modules=true`. K0 stores bounded module entries in the item NBT `fuzziperipherals_neural.modules` schema-1 container (ordered `slots` with exact `id`, optional `stack`/`data`; unknown newer schema inert/preserved) with config `maxModules=5`, `maxModuleDataBytes=4096`, exact `moduleAllowlist`/`moduleDenylist`; unknown/disabled/unsupported modules return false/nil and stale handles raise `LuaException` after removal/unwear/disable/duplicate/owner/dimension/logout/death/server stop. K1 registers the player-host neural control module `fuzziperipherals:neural_control` through the K0 seam with automatic owner/wearer self-permission; fixed safe methods `look(yaw,pitch)`, `launch(yaw,pitch,power)`, `swing()`, `use(duration)` and `walk(x,y,z,speed)` with strict validation, bounded 20-tick action budget/cooldown (`controlMaxActionsPerSecond=4`, `controlActionCooldownTicks=2`), and deterministic cleanup/stale-handle rejection; rejected calls mutate/consume nothing. K2 replaces K1's built-in auto-activation with the physical `neural_control_chip` item (module ID `fuzziperipherals:neural_control`) in a stored module slot while `[neural] controlEnabled` defaults to `true` (opt-out master gate; originally opt-in false); existing K1 actions/budget/cleanup are preserved. K2 adds the physical `peripheral_bay` item (module ID `fuzziperipherals:peripheral_bay`), the owner-only Neural Module Bay GUI (GUI id 51, right-click while holding a claimed owned Neural Interface; bounded `maxModules=5` module slots plus `rackSlots=3` bay hardware slots and player inventory; atomic exact-stack install/remove with NBT preservation, duplicate/mismatch/overflow/foreign rejection, persistence across close/reopen/restart), and the Peripheral Bay module: hardware stored in the bay item's own NBT `fuzziperipherals_bay` schema 1 (`rackSlots` default 3, range 1-6) so removing/reinserting the bay module returns/restores all hardware and detached tile NBT; accepted hardware is the explicit `RackModules` block-item set (debug peripheral, sensor, environment sensor, player interface, wireless/ender modems when available); monitors, printers, computers, turtles, wired modems, disk drives and other unregistered/live/GUI items are rejected. Peripheral Bay exposed via fixed adapter type `neural_peripheral_bay` on `neural.getModule("fuzziperipherals:peripheral_bay")` with only `list()` (1-based index/type/name entries) and `wrap(selector)` (1-based index or type -> typed wrapper), per-computer attach dedup, active-only ticking, tile NBT persistence, stale wrappers/module handles after hardware/bay removal/unwear/config disable/lifecycle invalidation, and deterministic cleanup; no new global API and no CC side-peripheral exposure. K2 excludes chip variants, mob hosts, advanced actions (`teleport`/`explode`/`shoot`/`setTarget`/remote input/chat), `disableAI`/`enableAI` and hybrid CC side exposure. K3 adds persistent custom per-entity mob neural slots stored in Forge entity data (`fuzziperipherals_neural_host.stack`, not head armor) for any non-player entity including children, with right-click attach using a claimed/owned Neural Interface, sneak-right-click empty-hand eject, death drop of the exact interface stack/modules, owner restriction on tamed/owned mobs, and head rendering where supported via client attachment sync. K3 ownership claim triggers on wear/attach or first non-sneak right-click/open: the first right-click on an unowned interface claims it and opens the Neural Module Bay with chat confirmation, sneak-right-click glasses pairing still requires a claimed interface, and the item tooltip reads `Unclaimed - wear or right-click to claim`. The opt-in debug-only `neural_debug_connector` item (requires `[neural] debugConnectorEnabled=true`, default false; clearly debugging-only) opens a mob host's terminal for its owner (GUI id 53; owner/range 8 blocks/dimension/lifetime/held-connector checks); mob capabilities report `host=mob`, `computer=true`, `glasses=false`, `modules=true`. Mobile host runtime uses single-host owner-bound implicit permission, one interface = one host/computer, no permission cards/leases/Lua attach API, and existing neural module runtime including neural control and Peripheral Bay; player K0-K2 behavior is unchanged. Neural Control has 17 fixed methods: existing `look`, `launch`, `swing`, `use`, `walk`; new safe `disableAI`, `enableAI`, `isWalking`; and config-gated `teleport(x,y,z)`, `explode()` (creeper), `shoot(potency)` (skeleton/witch) or `shoot(yaw,pitch)` (blaze), `propel(velocity)` (minecart), `setTarget`/`setAttackTarget` (`playerName` or relative `x,y,z`), `setMovementTarget(x,y,z)`, `setTurnAngle(yaw)` and `toggleJumping()`. Advanced actions are config-gated, audited via the neural audit log, share action budget/cooldown, and validate host capability/protection/range/LOS where applicable. AI/navigation/target/look/jump overrides are runtime-only transient state: `disableAI` survives new program runs while active, `enableAI` clears it, and source removal/off/module removal/config disable/unwear/detach/death/logout/dimension change/world unload/server stop restore overrides; no entity/module NBT persists AI disable and committed effects are not rolled back. Disabled/missing module entries remain inertly preserved with no auto-prune. K0/K1/K2/K3 `[neural]` config keys: `maxModules=5 (1-32)`, `maxModuleDataBytes=4096 (256-65536)`, `rackSlots=3 (1-6)`, `moduleAllowlist`/`moduleDenylist`, `controlEnabled=true`, `controlMaxActionsPerSecond=4 (1-20)`, `controlActionCooldownTicks=2 (0-40)`, `controlLookMaxPitch=90 (10-90)`, `controlLaunchMaxPower=1.0 (0.1-4.0)`, `controlWalkRange=8.0 (1.0-32.0)`, `controlWalkMaxSpeed=1.0 (0.1-4.0)`, `controlUseMaxDuration=200 (1-1200)`, `controlSwingAttackEnabled=true`, `controlUseWorldInteractionEnabled=true`, `controlTeleportEnabled=true`, `controlTeleportRange=8.0 (1-32)`, `controlExplodeEnabled=true`, `controlShootEnabled=true`, `controlShootMaxPotency=1.0 (0.1-4)`, `controlPropelEnabled=true`, `controlPropelMax=2.0 (0.1-10)`, `controlTargetingEnabled=true`, `controlTargetRange=32.0 (1-64)`. N5 adds bundled `/fuzzip/examples/neural.lua` and `neural_glasses.lua`; K0 adds `neural_modules.lua`; K1 adds `neural_control.lua` (`status`, `selftest`, `look`, `launch`, `swing`, `use`, `walk`; K2 updated missing hint for the physical Neural Control Chip item; K3 updated to all 17 methods plus K3 action commands and default-off gate selftest cases); K2 adds `neural_bay.lua` (`status`, `selftest`, `list`, `methods <selector>`, `call <selector> <method> [args...]` with `K2_PERIPHERAL_BAY_*` markers); K3 adds `neural_mob.lua` (`status` verifying `host=="mob"`, `selftest`, `capabilities`, `methods`, and all safe/config-gated action commands with `K3_MOB_*` markers); extended selftest/recipe checks, server-stopping cleanup, and no-Baubles/no-Backhand coverage remain. K4 (implemented on `feature/neural-modules-k4`) flips the five K3 advanced gates to opt-out defaults (`true`) and adds real player/mob `swing` entity attacks plus player-host `use` item/world interaction with explicit default-on and opt-out test runs; hybrid CC side-peripheral exposure is deferred to a later milestone. K5a (implemented on `feature/neural-modules-k5a`) adds dedicated `dig`/`stopDigging` block digging and capability-based mob `use` (food/bow) behind opt-out `controlDiggingEnabled=true` / `controlMobUseEnabled=true`, extending the fixed surface to 19 methods. K5b (implemented on `feature/neural-modules-k5b`) adds 35 AI/host-control methods (54 fixed methods total): ungated read-only queries, movement/steering, combat, opt-out self-only vitals, capability actions, and ghast/snow golem shoot + boat propel extensions, with all K5b boolean gates opt-out true. K7 (implemented on `feature/neural-remote-links`) adds the physical `neural_link` module, owner-only local controller-to-endpoint pairing in Neural Links GUI id `54` (default key `L`) bounded by `linkEnabled=true`, `linkMaxEndpoints=8 (1-32)` and `linkPairRange=8.0 (1.0-32.0)`, and no-range remote mobile terminal opening through the existing mob terminal session service; sharing grants, cross-player access, player-to-player remote access, multi-host leases and K6 remain deferred. `docs/reference/neural.md`, `neural_control.md`, `neural_peripheral_bay.md` and `neural_link.md` are generated. |
| `neural_control_chip` | P3 | K2 physical Neural Control Chip module item (module ID `fuzziperipherals:neural_control`): size-1 creative-tab item with bundled texture, name/tooltip and shaped recipe `IRI / RER / IRI` (iron ingots, redstone, ender pearl) gated by `[neural] crafting` / `neuralCrafting` with a fresh NBT-free output. Install in a Neural Module Bay module slot; neural control also requires `[neural] controlEnabled=true` (opt-out default true; set false to disable). |
| `peripheral_bay` | P3 | K2 physical Peripheral Bay module item (module ID `fuzziperipherals:peripheral_bay`): size-1 creative-tab item with bundled texture, name/tooltip and shaped recipe `IRI / GCG / IRI` (iron ingots, redstone, gold ingots, chest) gated by `[neural] crafting` / `neuralCrafting` with a fresh NBT-free output. Stores bounded hardware in its own NBT (`fuzziperipherals_bay` schema 1, `[neural] rackSlots` default 3 range 1-6) and exposes fixed `list`/`wrap` via `neural.getModule("fuzziperipherals:peripheral_bay")`. |
| `neural_link` | P3 | K7 physical Neural Link Module item (module ID `fuzziperipherals:neural_link`, `neural.getModule("fuzziperipherals:neural_link")` with fixed `getRole`/`getLinkCount`): size-1 item with bundled texture/name/tooltip and shaped recipe `IRI / RDR / IRI` (iron ingots, redstone dust, diamond) gated by `[neural] crafting` / `neuralCrafting` with a fresh NBT-free output. Install in a stored module slot on both a worn player Neural Interface (controller) and an attached mob Neural Interface (endpoint); reciprocal schema-1 link records persist in each interface's module data. Worn owner-only pairing uses the Neural Links GUI (id `54`, default key `L`) with Paired/Nearby Hosts, multi-host list/unpair and pagination, bounded by `[neural] linkEnabled=true` (opt-out master gate), `linkMaxEndpoints=8` (1-32) and `linkPairRange=8.0` (1.0-32.0). Paired Ready hosts open their existing mob terminal session with no debug connector and no post-pair range limit while same-dimension, loaded, owner-controlled and active; sessions close on module removal/unwear/unpair/death/unload/logout/dimension change/config disable. Debug connector remains opt-in debugging-only local (8 blocks; default false); sharing grants/cross-player access/player-to-player remote access/multi-host leases and K6 remain deferred. |
| `neural_debug_connector` | P3 | K3 temporary opt-in debugging-only item ("Neural Debug Connector", no recipe): disabled/absent by default behind `[neural] debugConnectorEnabled=false` (clearly labeled DEBUGGING ONLY; set `true` and restart only for debugging to register the creative-tab size-1 item with bundled texture/name/tooltip). When enabled, right-click an owned mob Neural Interface host while holding it (within 8 blocks, same dimension) to open that mob host's neural terminal for the owner via GUI id 53; `NeuralMobTerminalService` continuously validates owner control, range, dimension, session lifetime, held connector, active host and live computer, and denies/closes connector sessions when disabled. Not a stable long-term public API. |
| `smart_helmet` / `nano_swarm` | P3 | Wearables (deferred). |

---

## 4. Turtle upgrades

Proposed stable ids (config-overridable, validated at startup):

| Id | Upgrade | Type | Peripheral type | Methods |
|---|---|---|---|---|
| 400 | Tool Host (Gripping) | Tool | — | ✅ none (tool action only) |
| 401 | Tool Manipulator (Manipulative) | Peripheral | `tool_manipulator` | ✅ `use[Up/Down]`, `canUse[Up/Down]`, `swing[Up/Down]`, `canSwing[Up/Down]`, `getTarget[Up/Down]` |
| 402 | Sensor | Peripheral | `sensor` | sensor methods (turtle range) |
| 403 | Compass | Peripheral | `compass` | `getFacing()` |
| 404 | XP | Peripheral | `xp` | ✅ `add`, `getXP`, `getLevels`, `collect`, `setAutoCollect`, `enchant` |
| 405 | Tank | Peripheral | `tank` | `getFluid`, `fill`, `drain`, `empty[Up/Down]`, `suck[Up/Down]` |
| 406 | Barrel | Peripheral | `barrel` | `get`, `put`, `getUnlocalizedName`, `getLocalizedName`, `getItemID`, `getAmount`, `getOreDictEntries` |
| 407 | Ore Dictionary | Peripheral | `ore_dictionary` | ⏸ deferred |
| 408 | Shears | Tool | — | ✅ shears action |
| 409 | Feeder | Peripheral | `feeder` | ✅ `feed()` |
| 410 | Environment Sensor | Peripheral | `environment_sensor` | environment methods |
| 411 | Sign Reader | Peripheral | `sign_reader` | `read[Up/Down]` |
| 412 | Dispenser | Peripheral | `dispenser` | ✅ `dispense[Up/Down]`, `canDispense` |
| 413 | Chunk Loader | Peripheral | `chunk_loader` | ✅ no methods; radius config |
| 414 | Resupply | Peripheral | `resupply` | ❌ not planned |
| 415 | Note Block | Peripheral | `note_block` | `playNote`, `playSound` |
| 416 | Chat Box | Peripheral | `chat_box` | ❌ not planned; CC has native chatbox block/turtle/pocket |
| 417 | TTS Speaker | Peripheral | `tts_speaker` | `speak`, `synthesize` (P3) |
| 418 | Gardening | Peripheral | `gardener` | ✅ `getGrowth[Up/Down]`, `fertilize[Up/Down]` |
| 419 | Compass | Peripheral | `compass` | `getFacing` |
| 420 | Inventory (Narcissistic) | — | — | Dropped; native CC turtle inventory covers this. |
| 421 | Ridable | Peripheral | `ridable` | `getEntity`, `mountNearbyEntity`, `unmount`, `up` |

Ids 422–499 stay free. Never renumber.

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
| 22 | Sensor | `sensor` | sensor methods (P3) |
| 23 | Chat Box | `chat_box` | ❌ not planned; CC has a native chatty pocket upgrade |

Ids 24–29 stay free. CC reserves < 7.

---

## 6. Generic adapter methods (via proxy)

These are added to a target when the corresponding interface/class is present. They never replace
the target's own methods.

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
    computer_upgrade.lua
    environment_sensor.lua
    glasses.lua             -- basic surface example
    glasses_widgets.lua     -- W3b button/text-field/event example
    glasses_world.lua       -- W4b world-space example
    item_selector.lua       -- enabled selector block: set slots, print grid/slot info, clear
    neural.lua
    neural_bay.lua          -- K2 Peripheral Bay hardware list/wrap example
    neural_glasses.lua
    neural_control.lua      -- K1/K2/K3 neural control module example (17 fixed methods)
    neural_mob.lua          -- K3 mob host status/selftest/action example
    neural_modules.lua      -- K0 module discovery example
    player_interface.lua
    sensor.lua
    teleporter.lua
    tool_manipulator.lua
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
  - glasses/smart helmet (worn model, deferred),
  - peripheral proxy (connection indicator).
- All client classes are `@SideOnly(Side.CLIENT)` and loaded through the client proxy.
