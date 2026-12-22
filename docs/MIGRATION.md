# World Migration with Postea

FuzziPeripherals does not ship its own world converter. Like-block/like-item migration is handled
by **Postea**, an MIT-licensed GTNH utility mod (`modid: postea`). Postea is an **optional**
compatibility module: FuzziPeripherals never depends on it, and a world that never had the old
mods needs no migration at all.

This document records the mapping plan and the constraints that make Postea the right tool.

---

## 1. Why Postea

| Problem | Postea solution |
|---|---|
| Old blocks/items are gone from the registry, so FML reports missing mappings | `BlockReplacementManager` / `ItemStackReplacementManager` simple replacements identify the old numeric ID even if the mod was already removed |
| Metadata must survive | Simple replacements preserve meta/damage by default |
| NBT must survive (rack links, teleporter links, …) | `TileEntityReplacementManager` with an NBT transformer |
| Several mods want to transform the same old ID | Postea composes simple transformations without ID aliasing |
| A world may have been saved without Postea installed | Postea can resolve removed content IDs from the world ID map |

Postea's simple replacements are safer than FML remapping: FML remapping fails if the target has
ever existed in the world, while Postea's simple transformers do not care.

Postea is MIT (Copyright (c) 2021 Johann Bernhardt). Add it as `compileOnly` +
`devOnlyNonPublishable`; do not bundle it.

```groovy
compileOnly("com.github.GTNewHorizons:Postea:<pin-from-GTNH-maven>:dev")
devOnlyNonPublishable("com.github.GTNewHorizons:Postea:<pin-from-GTNH-maven>:dev")
```

Pin an exact version; Postea's API is stable but the mod is a GTNH project and its coordinates move.

---

## 2. Scope

### In scope

- Old **blocks** that have a direct FuzziPeripherals equivalent (sensor, environment sensor,
  selector, chat box, sorter, player interface, teleporter, rack, ME bridge,
  analyzers, RF charger, note block, debug block). The old PPP time sensor is deliberately not
  mapped: base ComputerCraft already provides `os.time`, `os.day`, `os.date`, `os.epoch` and timers.
- Old **items** that have a direct equivalent (computer upgrade, tool host, permission card,
  teleporter linker, upgrade items).
- NBT-bearing blocks where a plain block swap would lose data (peripheral container/rack,
  teleporter links, player interface permission state).

### Out of scope

- Blocks/items with **no** equivalent (wearables, AI chat box, antenna, smart helmet, nano bots,
  ridable turtle). Postea should leave them alone or map them to a clearly documented fallback;
  never silently delete them.
- Worlds that never had the old mods.
- Cross-mod ID remapping unrelated to FuzziPeripherals.

---

## 3. Registry mapping

Names are the old `modid:name` registry names. Confirm each against the old mod source before
shipping the mapping table; registry names are case-sensitive.

### 3.1 CCTweaks (`cctweaks`)

| Old | New | Kind |
|---|---|---|
| `cctweaks:debugBlock` (meta 0) | `fuzziperipherals:debug_peripheral` | block |
| `cctweaks:computerUpgrade` | `fuzziperipherals:computer_upgrade` | item |
| `cctweaks:toolHost` (meta 0/1) | `fuzziperipherals:tool_host` (meta 0/1) | item |

CCTweaks has no other blocks/items that need migration (its network/cable blocks were removed
upstream long ago).

### 3.2 OpenPeripheral Addons (`OpenPeripheral`)

| Old | New | Kind |
|---|---|---|
| `OpenPeripheral:sensor` | `fuzziperipherals:sensor` | block |
| `OpenPeripheral:selector` | `fuzziperipherals:item_selector` (legacy type alias `openperipheral_selector`) | block + NBT |
| `OpenPeripheral:pim` | `fuzziperipherals:player_interface` (PIM mode) | block + NBT |
| `OpenPeripheral:glassesbridge` | deferred (wearables) | block |
| `OpenPeripheral:ticketmachine` | `fuzziperipherals:ticket_machine` | block + NBT |
| `OpenPeripheral:glasses` | deferred | item |
| `OpenPeripheral:keyboard` | deferred | item |
| `OpenPeripheral:generic` | no equivalent; leave alone | item |

Selector migration notes: the current block is `fuzziperipherals:item_selector`, and its primary
peripheral type is `item_selector` with legacy alias `openperipheral_selector`. The tile reads both
canonical `Stack0`..`Stack8` and legacy `slot0`..`slot8` tags (canonical preferred, with `slotN`
fallback for missing or malformed canonical keys), writes canonical `Stack0`..`Stack8` only, clears
stale keys and normalizes loaded stacks to count 1. The full old OpenPeripheral world/block/TE-ID
and item-stack payload transformer remains a separate Postea compatibility feature branch; the
current NBT, type and block migration surface is ready for it.

### 3.3 Peripherals++ (`PeripheralsPlusPlus`)

| Old | New | Kind |
|---|---|---|
| `PeripheralsPlusPlus:chatBox` | `fuzziperipherals:chat_box` | block |
| `PeripheralsPlusPlus:aiChatBox` | no equivalent (deferred) | block |
| `PeripheralsPlusPlus:playerSensor` | `fuzziperipherals:sensor` (player mode) | block |
| `PeripheralsPlusPlus:environmentScanner` | `fuzziperipherals:environment_sensor` | block |
| `PeripheralsPlusPlus:speaker` | `fuzziperipherals:tts_speaker` when it exists; otherwise leave alone | block |
| `PeripheralsPlusPlus:noteBlock` | `fuzziperipherals:note_block` | block |
| `PeripheralsPlusPlus:interactiveSorter` | `fuzziperipherals:interactive_sorter` | block + NBT |
| `PeripheralsPlusPlus:playerInterface` | `fuzziperipherals:player_interface` | block + NBT |
| `PeripheralsPlusPlus:resupplyStation` | not mapped — resupply station is not planned | — |
| `PeripheralsPlusPlus:teleporter` | `fuzziperipherals:turtle_teleporter` (mk I) | block + NBT |
| `PeripheralsPlusPlus:teleporterT2` | `fuzziperipherals:turtle_teleporter` (mk II meta) | block + NBT |
| `PeripheralsPlusPlus:peripheralContainer` | `fuzziperipherals:peripheral_rack` | block + NBT |
| `PeripheralsPlusPlus:meBridge` | `fuzziperipherals:me_bridge` | block |
| `PeripheralsPlusPlus:beeAnalyzer` | `fuzziperipherals:bee_analyzer` | block + NBT |
| `PeripheralsPlusPlus:treeAnalyzer` | `fuzziperipherals:tree_analyzer` | block + NBT |
| `PeripheralsPlusPlus:butterflyAnalyzer` | `fuzziperipherals:butterfly_analyzer` | block + NBT |
| `PeripheralsPlusPlus:rfCharger` | `fuzziperipherals:rf_charger` | block |
| `PeripheralsPlusPlus:oreDictionary` | `fuzziperipherals:ore_dictionary` if a block exists; otherwise item/turtle only | block |
| `PeripheralsPlusPlus:antenna` | deferred (wearables) | block |
| `PeripheralsPlusPlus:dummyBlock` | no equivalent; leave alone or remove | block |
| `PeripheralsPlusPlus:turtle` | no equivalent (PPP's turtle block); leave alone | block |

PPP turtle upgrades and pocket upgrades are stored in turtle/pocket NBT, not as blocks. If a
turtle or pocket computer carries an old upgrade id, Postea cannot fix it by block replacement.
Provide an **item NBT transformer** that maps old upgrade ids to new ids, or document that the
upgrade must be removed and re-crafted. This is a separate migration task from block replacement.

The sensor upgrades need exactly that treatment:

| Old upgrade | Old id | New |
|---|---|---|
| OpenPeripheral Addons sensor turtle | `180` | `fuzziperipherals` sensor, id `402` |
| Peripherals++ player sensor turtle | `102` | `fuzziperipherals` sensor, id `402` |
| CCTweaks Tool Host | `332` | `fuzziperipherals` Tool Host, id `400` |
| CCTweaks Tool Manipulator | `333` | `fuzziperipherals` Tool Manipulator, id `401` |
| Peripherals++ environment scanner turtle | `108` | `fuzziperipherals` environment sensor, id `410` |

These are NBT id rewrites (`leftUpgrade`/`rightUpgrade`/pocket upgrade fields), not block
replacements. Until the transformer exists, document that the old upgrade must be removed and
re-crafted.

### 3.4 OpenPeripheral Integration (`OpenPeripheralIntegration`)

No blocks/items that need migration. Its adapters simply stop loading; no world data changes.

### 3.5 OpenPeripheral Core (`OpenPeripheralCore`)

No player-placeable blocks/items that need migration in the current tree. If that changes, add
rows here.

---

## 4. Postea API usage

### 4.1 Simple replacements (preferred)

```java
// block -> block, preserve meta
BlockReplacementManager.addSimpleReplacement("PeripheralsPlusPlus:chatBox",
    FuzziBlocks.chatBox);

// block with meta -> block with specific meta
BlockReplacementManager.addSimpleReplacement("PeripheralsPlusPlus:teleporterT2",
    FuzziBlocks.turtleTeleporter, 1, true);

// item -> item, preserve damage
ItemStackReplacementManager.addSimpleReplacement("cctweaks:computerUpgrade",
    FuzziItems.computerUpgrade);

// item with damage -> item with specific damage
ItemStackReplacementManager.addSimpleReplacement("cctweaks:toolHost", 1,
    new ItemStack(FuzziItems.toolHost, 1, 1));
```

Rules:

- `OreDictionary.WILDCARD_VALUE` as the **source** meta means “fallback”; as the **target** meta
  means “preserve”.
- Simple replacements run after complex transformers.
- Prefer them over FML `replaceMissingMapping`; FML remapping can corrupt a world if the target
  block/item has ever existed there.

### 4.2 Tile entity transforms (NBT)

Use `TileEntityReplacementManager.tileEntityTransformer(oldTeId, (tag, world, chunk) -> ...)` when
the block carries data that must move:

- peripheral rack/container: module ids and module NBT
- teleporter: link list, name, owner
- player interface: permission card / owner
- analyzers: specimen slot
- computer upgrade: not a tile, no need

Important Postea constraints:

- Tile entity transformers run **before** block transformers.
- The world is not fully loaded; do not call `world.getBlock`/`getTileEntity`. Use
  `BlockAccessCompat.getBlockIDAndMetaAtTE(tag, chunk)`.
- Return `null` for a pure NBT transform (let other transformers run), or a `BlockInfo` with an
  NBT transformer for a full replacement.
- Return `null` from the NBT transformer to erase the old tile entity.
- `TileEntityReplacementManager.createTETagAtSamePosition(newId, oldTag)` builds a valid new tag.

### 4.3 Missing mapping handling

- If every old id is covered, `BlockReplacementManager.ignoreMissingMapping(oldName)` and
  `ItemStackReplacementManager.ignoreMissingMapping(oldName)` suppress FML warnings.
- Only ignore an id when the transformer is proven to cover all metas/damages.
- Do **not** use `replaceMissingMapping` for targets that already exist in the world.

### 4.4 Registration point

Register the mappings in `FMLPostInitializationEvent` (Postea's examples call this `postLoad`)
only when `Loader.isModLoaded("postea")`. Keep the class in `compat/postea/` so the classloader
never touches Postea classes when it is absent.

---

## 5. Upgrade-id migration (turtles/pockets)

Block/item replacement cannot fix an upgrade id stored inside a turtle or pocket computer. Two
options:

1. **Preferred:** keep the old ids stable where possible. If FuzziPeripherals reuses the old
   numeric ids, no migration is needed. This conflicts with reserving our own id range; the sensor
   upgrades use our 400/410 ids, so those specifically need a transformer.
2. **Postea NBT transformer** for the item/tile NBT: map old `leftUpgrade`/`rightUpgrade`/`upgrade`
   shorts to the new ids. Test carefully; a wrong id silently changes a turtle's upgrade.

Document the chosen ids in [CONTENT-CATALOGUE.md](CONTENT-CATALOGUE.md) and keep them stable.

---

## 6. Testing the migration

1. Create a test world with the five old mods installed; place one of every old block, fill the
   NBT-bearing ones, and install one of every old turtle/pocket upgrade.
2. Copy the world.
3. Replace the old mods with FuzziPeripherals in the `mods/` folder; keep Postea installed.
4. Load the copy; check the log for missing mappings and transformer errors.
5. Verify:
   - every mapped block is the new block;
   - metadata preserved where expected;
   - NBT data (rack modules, teleporter links, permissions) survived;
   - unmapped blocks (wearables, AI chat) still exist or were left alone;
   - no duplicate/ghost blocks;
   - the world can be saved and reloaded.
6. Run `/fuzziperipherals selftest` and the normal game tests.

Postea runs transformers once per chunk until the player's mod list changes; in a dev environment
it runs every load, which makes iteration easier.

---

## 7. When not to use Postea

- The world never had the old mods.
- The old block has no equivalent and deleting it would lose player data; leave it alone and
  document the missing feature.
- The block is a wearables/terminal block that is explicitly deferred; do not map it to a
  placeholder.
- A mapping would change gameplay semantics (e.g., a 9-slot selector to a 1-slot block); do not
  silently approximate. Leave it and document.

---

## 8. Open questions

1. Which old upgrade ids can we safely reuse so turtle/pocket NBT “just works”? This needs a
   collision audit against CC's own ids and any pack-specific upgrades.
2. Do we ship the Postea mapping module in the first release, or only after the content exists?
   Recommendation: ship the module skeleton early, enable mappings as each target block lands.
3. How do we handle unmapped old blocks? Recommendation: leave them in place and log a warning;
   never delete.
