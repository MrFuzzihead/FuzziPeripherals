# World Migration with Postea

FuzziPeripherals does not ship its own world converter. Like-block/like-item migration is handled
by **Postea**, an MIT-licensed GTNH utility mod (`modid: postea`). Postea is an **optional**
compatibility module: FuzziPeripherals never depends on it at runtime, and a world that never had
the old mods needs no migration at all.

The shipped compatibility layer targets **Postea 1.4.0** (exact pin) and lives under
`compat/postea/`. This document records the verified mapping matrix, the safety contract, and the
manual validation procedure.

---

## 1. Runtime contract and safety rules

| Topic | Behavior |
|---|---|
| Dependency | Exact-pinned `com.github.GTNewHorizons:Postea:1.4.0:dev` as `compileOnly`; `devOnlyNonPublishable` for development runs; **never bundled or published as a required dependency**. |
| Loading | All Postea imports and types live under `compat/postea/`. `bootstrap.modules.PosteaCompatModule` checks `Loader.isModLoaded("postea")` and calls the Postea-facing entry from a method annotated `@Optional.Method(modid = "postea")`, so FML strips that method and its class reference when Postea is absent. The call is a normal typed call (no reflection). Without Postea, no Postea class is resolved; with an older incompatible Postea, loading fails into the module's error status and leaves worlds untouched. |
| Config gate | `[migration] postea = true` (master switch) and `verbose = false` (log every mapping/skip at INFO). Unmappable content is **always** preserved; there is no delete/override toggle. Changing the gate requires a server restart because mappings register in `FMLPostInitializationEvent`. |
| Diagnostics | `/fuzziperipherals modules` shows `postea_migration` as loaded/disabled with a reason, or a summary such as `12 block mappings, 21 item mappings, 14 turtle upgrade ids, 2 pocket upgrade ids`; `/fuzziperipherals config` prints the migration keys. |
| Source mods present | Mapping groups for a legacy source are **skipped** when that source mod is still loaded: CCTweaks (`cctweaks`), OpenPeripheral Addons/Core/Integration (`OpenPeripheral`, `OpenPeripheralCore`, `OpenPeripheralIntegration`), or Peripherals++ (`PeripheralsPlusPlus`). Remove the old mods before migrating; coexistence never rewrites live old content. |
| Missing target content | A mapping group is skipped when its target block/item is not registered (target module disabled, Railcraft/AE2 absent, debug block disabled, etc.). The old block/item is left alone. |
| Block/TE conversions | The full converted NBT is computed **before** returning a Postea `BlockInfo`. If parsing or resolution fails, the transformer returns `null`, so the old block and tile entity are left untouched and a warning is logged. Tile transformers never call `world.getBlock`/`getTileEntity`; they use chunk storage/`BlockAccessCompat` only. |
| Container conversions | A peripheral container is converted only when every contained block id maps to a supported rack module, every child payload converts, and the count fits the target rack slot cap. Otherwise the old block/TE (or item) is left unchanged with a warning. |
| Item conversions | Simple mappings use `ItemStackReplacementManager` (preserving meta/NBT as appropriate) with block remap disabled; block replacement is handled only by the tile-entity/block conversion path. Special item payloads use custom item handlers that return `false` without mutation when they cannot convert. |
| Upgrade IDs | A stamped Postea `VersionedStackTransformer` (`fuzziperipherals:legacy_upgrades`, version `1`) rewrites ComputerCraft turtle/pocket upgrade data in chunks, players, and custom storage offered through `CustomDataReplacementManager.transform`. It is idempotent, stamps every handled data root, and throws a clear error on a newer unknown stamp without mutating the data. |
| Missing-mapping warnings | Suppressed only for registry names that have a registered mapping group and an available target. Explicitly unmapped/dropped names keep their normal missing-mapping warnings. |
| No deletion | Postea transformers never remove an old block, tile entity, or item payload on failure. Unmapped legacy content is left in place; backup the world before installing the migration mod set. |

Postea resolves historical numeric IDs from the world's saved id map and its `postea/known-ids.json`
retired id table; FML `replaceMissingMapping` is **not** used.

---

## 2. Verified registry mapping

The matrix below was checked against the actual source in the workspace (`CCTweaks-Legacy`,
`OpenPeripheral-Addons`, `Peripherals++`) and against the released target registry
(`ContentRegistry`, `TicketMachineContent`, `PocketMotionContent`). Old registry names are
case-sensitive.

### 2.1 Blocks and tile entities

All mapped old blocks have tile entities. Postea's `TileEntityReplacementManager` handles both the
block swap and the tile NBT conversion; item forms are registered separately.

| Old block (`old modid:name`) | Old meta | Old TE id | Target block / TE id | Conversion | Gate |
|---|---|---|---|---|---|
| `cctweaks:debugBlock` | 0 only | `debugPeripheral` | `fuzziperipherals:debug_peripheral` / `fuzziperipherals:debug_peripheral` | Bare target TE at same position; no old NBT | Target debug block must exist (`debug.enabled=true`) |
| `OpenPeripheral:sensor` | 0 | `openperipheral_sensor` | `fuzziperipherals:sensor` / `fuzziperipherals:sensor` | Bare target TE; no old NBT | Sensor module enabled |
| `OpenPeripheral:pim` | 0 (empty), 1 (player present) | `openperipheral_pim` | `fuzziperipherals:player_interface` / `fuzziperipherals:player_interface` | Target meta `0`; bare target TE (old PIM occupancy was transient block metadata, no NBT) | Player interface module enabled |
| `OpenPeripheral:selector` | 0–11 (12-direction index) | `openperipheral_selector` | `fuzziperipherals:item_selector` / `fuzziperipherals:item_selector` | Meta preserved 0–11; `Stack0..Stack8` string/numeric stack compounds converted to clean numeric `ItemStack` NBT, count normalized to 1, empty slots omitted; any unresolved non-empty slot leaves the whole selector untouched | Item selector module enabled |
| `OpenPeripheral:ticketmachine` | 0–3 (four-direction orientation) | `openperipheral_ticketmachine` | `fuzziperipherals:ticket_machine` / `fuzziperipherals:ticket_machine` | Target meta set to full/empty (`0`/`1`) from `hasTicket`/output slot; `owner` preserved; `Items` entries (string ids + `Slot`) converted to standard numeric stacks with `Slot`; `size`/`hasTicket` dropped; `ownerId` cannot be recovered from old data and remains absent | Railcraft loaded and ticket-machine module enabled |
| `PeripheralsPlusPlus:playerSensor` | 0 | `playerSensor` | `fuzziperipherals:sensor` / `fuzziperipherals:sensor` | Bare target TE; no old NBT | Sensor module enabled |
| `PeripheralsPlusPlus:environmentScanner` | 0 | `environmentScanner` | `fuzziperipherals:environment_sensor` / `fuzziperipherals:environment_sensor` | Bare target TE; no stored NBT | Environment sensor module enabled |
| `PeripheralsPlusPlus:teleporter` | 0–5 (facing) | `teleporter` | `fuzziperipherals:teleporter` / `fuzziperipherals:teleporter` | Facing meta preserved; `links` `{linkX,linkY,linkZ,linkDim}` → `{x,y,z,dim,name}`; optional old `tTag` copied as each link's `name`; `maxLinks` = 1 unless old data has more valid links (preserved up to 8); broken link entries leave the tile untouched | Teleporter module enabled |
| `PeripheralsPlusPlus:teleporterT2` | 0–5 (facing) | `teleporterT2` | `fuzziperipherals:teleporter` / `fuzziperipherals:teleporter` | Same link conversion as T1, with `maxLinks = 8` | Teleporter module enabled |
| `PeripheralsPlusPlus:playerInterface` | 0 | `playerInterfacePPP` | `fuzziperipherals:player_interface` / `fuzziperipherals:player_interface` | Old `items` list (8 card slots) → `card0..card7`; cards converted to standard numeric `ItemStack` NBT; old sides were not persisted, so none are invented; any unresolved non-empty card leaves the tile untouched | Player interface module enabled |
| `PeripheralsPlusPlus:peripheralContainer` | 0 | `peripheralContainer` | `fuzziperipherals:peripheral_rack` / `fuzziperipherals:peripheral_rack` | Old `ids` + child compounds → target `modules` list of `{item, tile}` entries. Supported child blocks: `PeripheralsPlusPlus:playerSensor` (`playerSensor`), `PeripheralsPlusPlus:environmentScanner` (`environmentScanner`), `PeripheralsPlusPlus:playerInterface` (`playerInterfacePPP`, cards converted). Empty container converts to an empty rack. Unsupported child ids, too many modules for `peripheral_rack.slots`, or an unresolved card leave the old container untouched | Peripheral rack module enabled; each child needs its target content/module provider |
| `PeripheralsPlusPlus:meBridge` | 0 | `meBridge` | `fuzziperipherals:me_bridge` / `fuzziperipherals:me_bridge` | AE2 `node` compound copied into a clean target TE tag | AE2 present and ME Bridge module enabled |

### 2.2 Items (including block items)

Old block items are mapped with `skipBlockRemap = true`; their blocks are converted only by the
tile-entity/block transformer above. "Forced 0" means the target damage is set to 0; "preserve"
means the old damage/NBT is retained by Postea's simple item replacement.

| Old item (`old modid:name`) | Target item | Meta behavior | Conversion / notes |
|---|---|---|---|
| `cctweaks:debugBlock` | `fuzziperipherals:debug_peripheral` item | Forced 0 | Only registered when target debug block exists |
| `cctweaks:computerUpgrade` | `fuzziperipherals:computer_upgrade` | Preserve | NBT preserved |
| `cctweaks:toolHost` | `fuzziperipherals:tool_host` | Preserve | Old meta 0 (Gripping) / 1 (Manipulative) matches target subtypes |
| `OpenPeripheral:sensor` | `fuzziperipherals:sensor` item | Forced 0 | |
| `OpenPeripheral:pim` | `fuzziperipherals:player_interface` item | Forced 0 | |
| `OpenPeripheral:selector` | `fuzziperipherals:item_selector` item | Preserve | Target block placement determines orientation |
| `OpenPeripheral:ticketmachine` | `fuzziperipherals:ticket_machine` item | Forced 0 | Only when target ticket machine exists |
| `OpenPeripheral:glasses` | `fuzziperipherals:glasses` | Preserve | Old `openp.guid` long is the same terminal-id shape read by target `TerminalId` |
| `OpenPeripheral:keyboard` | `fuzziperipherals:wireless_keyboard` | Preserve | No old NBT |
| `PeripheralsPlusPlus:playerSensor` | `fuzziperipherals:sensor` item | Forced 0 | |
| `PeripheralsPlusPlus:environmentScanner` | `fuzziperipherals:environment_sensor` item | Forced 0 | |
| `PeripheralsPlusPlus:teleporter` | `fuzziperipherals:teleporter` item | Forced 0 | Block placement derives facing |
| `PeripheralsPlusPlus:teleporterT2` | `fuzziperipherals:teleporter` item | Forced 0 | Custom payload writes a `tile` snapshot with `maxLinks=8`; `BlockTeleporter.onBlockPlacedBy` applies `TileItemNbt` |
| `PeripheralsPlusPlus:playerInterface` | `fuzziperipherals:player_interface` item | Forced 0 | Old block drops cards individually (no tile NBT on item) |
| `PeripheralsPlusPlus:peripheralContainer` | `fuzziperipherals:peripheral_rack` item | Forced 0 | Custom payload converts the old item tag (`ids` + child compounds) into a target `tile` NBT snapshot. If unsupported/unresolved/over capacity, returns `false` and leaves the old item unchanged with a warning; `BlockPeripheralRack.onBlockPlacedBy` applies `TileItemNbt` |
| `PeripheralsPlusPlus:meBridge` | `fuzziperipherals:me_bridge` item | Forced 0 | Only when target ME Bridge exists |
| `PeripheralsPlusPlus:permCard` | `fuzziperipherals:permission_card` | Preserve | NBT schema (`profile`, `getStacks`, `withdraw`, `deposit`) is identical |
| `PeripheralsPlusPlus:motionDetector` | `fuzziperipherals:motion_detector` | Preserve | Pocket-upgrade item |
| `PeripheralsPlusPlus:feederUpgrade` | `minecraft:wheat` | Preserve | Equivalent target Feeder turtle-upgrade crafting item |
| `PeripheralsPlusPlus:chunkLoaderUpgrade` | `minecraft:ender_pearl` | Preserve | Equivalent target Chunk Loader turtle-upgrade crafting item |
| `minecraft:repeater` with `p++LinkX/Y/Z/Dim` | `fuzziperipherals:teleporter_linker` | Forced 0 | Custom payload moves pending source to `sourceDim/sourceX/sourceY/sourceZ` and strips stale `display.Lore`; a plain repeater without all four old keys is untouched |

### 2.3 Explicitly unmapped old content

These names have no shipped equivalent (dropped, deferred, or superseded). They are deliberately
not mapped, not ignored, and never converted to a misleading target. Their NBT/blocks remain for
Postea to leave in place; FML will report them as missing until the pack removes/accepts them.

| Source | Old content | Reason |
|---|---|---|
| OpenPeripheral Addons | `OpenPeripheral:glassesbridge` block + `openperipheral_glassesbridge` TE | No target block; per-computer glasses hosts supersede the bridge. Old `guid` TE data would be lost by a block swap, so it is left intact. Old glasses items still map and keep their terminal id. |
| OpenPeripheral Addons | `OpenPeripheral:peripheralproxy` block + `openperipheral_peripheralproxy` TE | No proxy block by design; CC wired modems cover remote access. |
| OpenPeripheral Addons | `OpenPeripheral:generic` (`duckAntenna`) | No target equivalent. |
| Peripherals++ | `chatBox`, `aiChatBox`, `rfCharger`, `oreDictionary`, `beeAnalyzer`, `treeAnalyzer`, `butterflyAnalyzer`, `speaker`, `antenna`, `dummyBlock`, `noteBlock`, `turtle` (`turtlePPP`), `timeSensor`, `interactiveSorter`, `resupplyStation` blocks | No shipped target block; features are dropped, deferred, provided natively by CC (chat box/speaker/note block adapter), or covered by other adapters. |
| Peripherals++ | `tank`, `smartHelmet`, `nanoSwarm`, `resupplyUpgrade` items | Deferred/dropped with no target item. |
| All sources | Any old block/item not listed in §2.1/§2.2 | No verified mapping; preserve/unmapped. |

### 2.4 Target gates

Mappings are registered only if the target content exists at `postInit`: `debug.enabled` for the
debug peripheral, `sensor`, `environment_sensor`, `item_selector`, `player_interface`,
`peripheral_rack`, `teleporter`, `ae2` + AE2 for the ME Bridge, and `ticket_machine` + Railcraft
for the ticket machine. Disable a module and reload/restart to leave its old content unmapped.

---

## 3. Upgrade ID migration

A single stamped Postea transformer handles ComputerCraft upgrade ids stored inside tile and
item NBT (not registry ids):

- Key: `fuzziperipherals:legacy_upgrades`, current version: `1`.
- Covers chunk tile entities (`turtle`, `turtleex`, `turtleadv`) root `leftUpgrade`/`rightUpgrade`,
  turtle item stacks (`tag.leftUpgrade`/`tag.rightUpgrade`), pocket item stacks (`tag.upgrade` plus
  old Peripherals++ `tag.upgrades` list), and item stacks in tile entities, entities, player data,
  and Postea custom storage when the owning mod calls `CustomDataReplacementManager.transform`.
- Item identity is recognized both by world-resolved numeric ids (via Postea item id resolvers for
  `ComputerCraft:CC-Turtle`, `ComputerCraft:CC-TurtleExpanded`, `ComputerCraft:CC-TurtleAdvanced`,
  `ComputerCraft:pocketComputer`) and by legacy string ids in custom storage.
- Only exact audited old ids are rewritten. Unknown ids, CC built-in ids 1–12, and already-migrated
  target ids are preserved. Target upgrade data NBT is preserved.
- Pocket container list: when `8 → 20` is active, old `tag.upgrades` float list becomes
  `tag.fuzziperipherals:pocket_upgrades`; contained ids are mapped (e.g. `7 → 21`), unknown ids
  stay, order is kept and duplicates are dropped. If the container mapping is inactive, the
  legacy list is left untouched.

### 3.1 Turtle upgrades (old → target)

| Old id | Source | Old upgrade | Target id | Target upgrade |
|---:|---|---|---:|---|
| 332 | CCTweaks | Tool Host | 400 | Tool Host |
| 333 | CCTweaks | Tool Manipulator | 401 | Tool Manipulator |
| 180 | OpenPeripheral Addons | Sensor | 402 | Sensor |
| 102 | Peripherals++ | Player Sensor | 402 | Sensor |
| 103 | Peripherals++ | Compass | 419 | Compass |
| 104 | Peripherals++ | XP | 404 | XP |
| 107 | Peripherals++ | Shears | 408 | Shears |
| 108 | Peripherals++ | Environment Scanner | 410 | Environment Sensor |
| 109 | Peripherals++ | Feeder | 409 | Feeder |
| 128 | Peripherals++ | Sign Reader | 420 | Sign Reader |
| 129 | Peripherals++ | Gardening | 418 | Gardener |
| 130 | Peripherals++ | Ridable | 421 | Ridable |
| 131 | Peripherals++ | Dispenser | 412 | Dispenser |
| 147 | Peripherals++ | Chunk Loader | 413 | Chunk Loader |

Peripherals++ IDs 101, 105, 106, 110–127, 132–146, 148 and OpenPeripheral 181 have no target and
are left unchanged. CCTweaks ids are configurable in the old mod; only the default 332/333 values
are mapped (customized old configs are not detected and stay unchanged).

### 3.2 Pocket upgrades (old → target)

| Old id | Source | Old upgrade | Target id | Target upgrade |
|---:|---|---|---:|---|
| 7 | Peripherals++ | Motion Detector | 21 | Motion Detector |
| 8 | Peripherals++ | Pocket Peripheral Container | 20 | Peripheral Container |

CC built-in pocket ids 1–6 and unknown ids are untouched.

### 3.3 Collision and version rules

- A source whose mod is still loaded is skipped for both block/item mappings and its upgrade IDs.
- If an old id is currently registered to a live upgrade (another mod owns that number), the
  rewrite is skipped for that id. If a target id is not registered (target module disabled), the
  rewrite is skipped.
- Newer unknown stamps (stored version > `1`) throw a clear `IllegalStateException` wrapped by
  Postea's crash report; Postea's atomic pass leaves the data root unchanged.
- Already-stamped data (version `1`) is skipped; re-running after unstamping is still idempotent
  because old keys are removed/rewritten to target values.

---

## 4. Manual validation on a copied world

Postea's real end-to-end check still needs a world containing the old mods' content; the automated
suite builds the NBT fixtures and runs Postea's transformer/registry paths, but cannot ship the
five old mods. Validate on a **copy** of a creative test world:

1. With the old mods installed, create a test world (creative, flat or normal) and place one of
   each mapped block:
   - CCTweaks debug block, computer-upgrade/tool-host items in a chest.
   - OpenPeripheral sensor, selector (populate all nine display slots with vanilla + another mod's
     items and at least one orientation meta), PIM (including occupied meta), ticket machine
     (populate paper/ink/output and create a routing ticket), glasses (bound terminal), keyboard.
   - Peripherals++ player sensor, environment scanner, teleporter (add a link and name it with
     the old Lua `setName` method), teleporter T2 (add several links), player interface (put bound permission cards in
     multiple slots), peripheral container (put a player sensor, environment scanner, and player
     interface with a card; also test an unsupported container in a separate spot with e.g. chat
     box), ME Bridge (connect AE2 and let its node save), and a chest with `permCard`,
     `motionDetector`, `feederUpgrade`, `chunkLoaderUpgrade`, a repeater with a pending
     Peripherals++ link (`p++LinkX/Y/Z/Dim`), and a T2 block item.
   - Equip turtles/pockets with old upgrades: OPA sensor (180), CCTweaks Tool Host/Manipulator
     (332/333), P++ player sensor (102), compass (103), XP (104), shears (107), environment
     (108), feeder (109), sign reader (128), gardener (129), ridable (130), dispenser (131),
     chunk loader (147), pocket motion detector (7), pocket container (8) with other upgrades.
   - Also place one deliberately unmapped block/item (e.g. P++ chat box, speaker, analyzer,
     antenna, old glasses bridge) to confirm it is not deleted or converted.
2. Run `/fuzziperipherals selftest` and save the world; copy the world folder.
3. Replace the old mod jars with FuzziPeripherals, ComputerCraft-Legacy, a compatible
   `lwjgl3ify`/GTNHLib and **Postea 1.4.0**. Enable `[migration] postea=true`; set
   `verbose=true` for the first run if you want a per-mapping log.
4. Boot the copied world on a dedicated server. Check the log:
   - `Postea migration module: 12 block mappings, 21 item mappings, 14 turtle upgrade ids, 2 pocket upgrade ids`
     (when all target modules are enabled and no old source mod is loaded).
   - `fuzziperipherals:legacy_upgrades is bringing saved data from version unstamped to 1`.
   - No `Postea migration: left old ... unchanged` warnings for supported fixtures; none for
     deliberately unmapped fixtures except normal FML missing-content warnings and the explicit
     unsupported-container warning if you included that fixture.
5. Inspect the migrated world:
   - Blocks are the target blocks and metadata matches: selector orientation, teleporter facing,
     ticket machine full/empty state, sensor/environment/PIM/rack/ME Bridge present.
   - Selector slots display the original items; ticket machine has paper/ink/output; player
     interface cards are present and retain permissions; teleporters have links and T2 has 8 max
     links; ME Bridge node reconnects; rack shows configured modules in order and its modules work.
   - T2 block item places an 8-link teleporter; old container item converts when it converts
     safely; permission cards/glasses/motion/crafting items open and work.
   - Turtle and pocket upgrade IDs are the target values and the upgrades function; old pocket
     container contained list becomes `fuzziperipherals:pocket_upgrades`.
   - Deliberately unmapped old blocks/items were not converted or deleted. Unsupported container
     fixtures remain untouched (log warning).
6. Save, stop, reboot the same world; confirm no repeated migration/duplication and the world
   loads cleanly. Run `/fuzziperipherals selftest`.
7. Repeat once with Postea removed to confirm the world still boots (no Postea runtime dependency),
   once with `postea=false` to confirm the module is disabled, and once with one old source mod
   still installed to confirm that source's mappings are skipped.

### Automated validation

Run all of these from the repository root (Linux CI or Windows with the Gradle wrapper):

```bash
./gradlew check
./gradlew gameTestServer
./gradlew runServer25 -PsmokeTest
# Optional no-Postea runtime check (keeps Postea off the development classpath):
./gradlew check -PwithoutPostea
./gradlew gameTestServer -PwithoutPostea
./gradlew runServer25 -PsmokeTest -PwithoutPostea
```

The unit suite covers every matrix row, metadata/meta conversion, string/numeric stack conversion,
malformed/unresolved payload preservation, source/config gating, UpgradeNbt shapes, collision and
version stamp/idempotence helpers, config round-trip, target helpers, real versioned-transformer
execution and source isolation. `PosteaMigrationChecks` and `PosteaHandlerChecks` run in a real
dedicated server with Postea, verify every registration through Postea's registries, execute every
registered block-row tile transformer and item handler with converted NBT checks, run the
versioned custom-data transformer, check newer-version failure and placement snapshots; the same
tests pass with Postea absent.

---

## 5. Known limitations

- **World copy first.** Postea transforms retired content in place; keep a backup and test with a
  copy before applying to a played world.
- **Old source mods must be removed** for their mappings to run. A still-loaded source group is
  skipped by design; restart after removing it.
- **Explicitly unmapped content** (see §2.3) is not converted and has no guarantee of visual
  availability without its old mod; raw chunk/NBT data is left for Postea rather than deleted.
- **Old glass bridge / peripheral proxy** blocks and their TE data are not converted (no target
  block). Old glasses items map and keep `openp.guid`, but the old bridge host is gone.
- **Selector/ticket/player-interface/container item resolution is all-or-nothing.** Legacy string
  item ids without a registry name (or old numeric item ids with no mapping/id resolver) leave the
  containing tile/item unchanged with a warning instead of clearing or corrupting slots. Old
  selector `StackN` counts are normalized to 1.
- **Ticket owner UUID** was never stored by the old tile; only the owner name is preserved.
- **CCTweaks customized upgrade IDs** are not discoverable from the old config file automatically;
  only the defaults (332/333) are mapped.
- **Postea custom saved data** (`CustomDataReplacementManager`) is only transformed when the owning
  mod calls Postea's transform API; the transformer handles it when invoked, and player/chunk data
  is handled automatically.
- **Unsupported peripheral container contents** (dropped/deferred children, nested containers,
  unknown block ids, over-capacity racks) are left unconverted rather than silently dropping
  modules. Old container items with unsupported contents return `false` and remain as-is (normal
  missing-item behavior applies without the old mod).
- **Manual world fixture validation** still needs to be performed on a real copied old-mod world;
  the automated tests use synthetic fixtures and a dev environment without the old mods.
