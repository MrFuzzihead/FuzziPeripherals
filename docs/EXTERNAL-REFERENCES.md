# External References — Plethora and AdvancedPeripherals

These are **behavioural references**, not dependencies and not source to copy. They are useful because they solve
sensor and peripheral-discovery problems that are independent of Minecraft version, and because seeing a second
implementation prevents us from treating one mod's quirks as the contract.

## Rules

1. **No runtime or compile dependency.** FuzziPeripherals remains a standalone ComputerCraft 3.5.0 add-on.
2. **Behavioural reference only.** Read methods, data shapes, config defaults and edge cases; write new code.
3. **If a small utility is copied verbatim**, retain its copyright header and add a `NOTICE` line. Prefer not to copy.
4. **Never copy assets.** Names and method contracts may be reused where compatibility demands it.
5. **Do not copy a framework.** We use our own module registry, adapter engine and turtle/pocket registries.

| Project | Licence | Role |
|---|---|---|
| [Plethora](https://github.com/squiddev-cc/plethora) | MIT | Sensor/scanner contract, metadata-provider style, range/cost modules |
| [AdvancedPeripherals](https://github.com/IntelligenceModding/AdvancedPeripherals) | Apache-2.0 | Player/environment detector methods, owner/plugin abstractions, scan cost and privacy options |

## Plethora — sensor/scanner lessons

Plethora separates two ideas that our current sensor combines:

- **Sensor**: `sense()` returns all entities in range; `getMetaByID(uuid)` and `getMetaByName(name)` return one entity's
  metadata. It filters dead entities and spectators at the query level.
- **Scanner**: `scan()` returns blocks in range with offset, registry name and basic block state metadata;
  `getBlockMeta(x, y, z)` returns one block's metadata. It has its own range and cost handling.

Useful things to adopt:

- `sense(range?)` as a single "all nearby entities" call, rather than forcing Lua to loop over IDs.
- `getEntityByUUID` / `getEntityByName` for any entity, not only players.
- Always filter `entity.isEntityAlive()` and spectators for player/entity scans.
- A typed entity/block metadata provider is the right long-term shape for richer data; our current maps are the
  first step toward that.
- Range/cost modules are a good idea for turtle/pocket upgrades, but our first sensor should use config caps and
  per-tick caching rather than copying their cost system.

Do **not** copy Plethora's `IModuleContainer`, `IContext`, cost handler or metadata framework. Our adapter engine
already provides the method metadata and peripheral composition.

## AdvancedPeripherals — player/environment lessons

AdvancedPeripherals has two relevant peripherals.

### Player detector

Methods worth adapting conceptually:

- `getOnlinePlayers()`
- `getPlayersInRange(range)`
- `getPlayersInCoords(first, second)` — two-corner region
- `getPlayersInCubic(x, y, z)` — a centred cubic region
- `isPlayersInRange` / `isPlayersInCubic` / `isPlayersInCoords`
- `getPlayerPos(name, decimals?)` with optional position fuzzing
- more player info: UUID, yaw/pitch, dimension, eye height, health, air, respawn point

Useful mechanics:

- **Spectator filtering** — do not expose spectators by default.
- **Range policy** — a configured maximum, with cross-dimensional access explicitly allowed or denied.
- **Privacy** — player position can be rounded or fuzzed, and player-spy features can be disabled entirely.
- **Multi-dimensional** — only return players from another dimension when config explicitly permits it.
- **Region queries** — coordinates/cubic/point are often more useful than a radius sphere for base automation.

We should add the range/cubic/coordinate queries and spectator filtering. Position fuzzing/privacy is worth adding as
a config option, not as a default surprise.

### Environment detector

Methods worth adapting conceptually:

- `getBiome`
- `getSkyLightLevel`, `getBlockLightLevel`, `getDayLightLevel`
- `getTime`
- `isSlimeChunk`
- `getDimension`, `isDimension`, `listDimensions`
- `getMoonId`, `getMoonName`, `isMoon`
- `isRaining`, `isThunder`, `isSunny`
- `scanEntities(radius)` and `scanCost(radius)`
- `canSleepHere`, `canSleepPlayer(name)`

These belong in the planned **environment_sensor** / **time_sensor** peripherals, not in the entity/player sensor.
That keeps `sensor` focused and matches the existing content catalogue split.

### Mechanics worth borrowing

- **Owner abstraction**: one peripheral implementation can be backed by a block, turtle or pocket computer. Our
  `ISensorEnvironment` already does this for block/turtle; the same idea should be used for the turtle and pocket
  upgrades.
- **Operation cost**: AdvancedPeripherals gates large scans behind a cost/operation system. We should use a simpler
  `maxScanBlocks` / `maxEntities` / per-tick cache model unless we later add an energy or fuel mechanic.
- **Plugin surface**: integrations should be able to add metadata without editing the base detector. Our metadata
  registry should follow that idea.

Do **not** copy AdvancedPeripherals' `BasePeripheral`/owner/plugin/operation framework. It is modern NeoForge code and
would pull a foreign architecture into a 1.7.10 add-on.

## Concrete additions to consider

| Feature | Source idea | Target |
|---|---|---|
| `sense(range?)` — all living entities with basic data | Plethora / AP `scanEntities` | `sensor` |
| `getEntityByUUID`, `getEntityByName` | Plethora | `sensor` |
| `getPlayersInRange`, `getPlayersInCubic`, `getPlayersInCoords` | AdvancedPeripherals | `sensor` |
| `isPlayerInRange`, `isPlayersInCubic`, `isPlayersInCoords` | AdvancedPeripherals | `sensor` |
| Dead-entity and spectator filtering | Plethora / AP | `sensor` |
| `getPlayerPos(name, decimals?)` with privacy config | AdvancedPeripherals | `sensor` (opt-in) |
| Biome, light, time, weather, dimension, moon, slime chunk | AdvancedPeripherals | `environment_sensor` / `time_sensor` |
| `canSleepHere`, `canSleepPlayer` | AdvancedPeripherals | `environment_sensor` |
| Block tile-entity class/metadata in scans | Plethora scanner | `sensor.sonicScan` |
| Metadata provider registry | Plethora / AP | `core/meta` |
| Owner abstraction for block/turtle/pocket | AdvancedPeripherals | turtle/pocket upgrades |

## What not to take

- Plethora's module/context/cost framework
- AdvancedPeripherals' owner/plugin/operation framework
- global online-player enumeration without a range/privacy policy
- cross-dimensional player lookup by default
- any code or assets

## Current coverage

- Our current sensor implements the core entity/player/block scan plus `sense()`, entity lookup by name/UUID,
  player range/cubic queries, `getPlayerPos` and richer block metadata.
- Player range/cubic queries, `isPlayerInRange`/`isPlayersInCubic`, closest/line-of-sight helpers, entity
  metadata and block tile metadata are covered.
- Alive filtering is in place. Spectator filtering is not applicable to 1.7.10 (spectator mode arrived later).
- The sensor turtle upgrade reuses the adapter through `ISensorEnvironment` and is tested on a real `TileTurtle`.
- Environment sensor covers biome, temperature/snow, weather, light, sky, dimension, moon, sleep and redstone.
- The metadata registry and block/turtle/pocket ownership seams cover most of the AP/Plethora generic model.
- Time methods remain omitted from the environment sensor because base CC already provides `os.time`/`os.day`/
  `os.date`/`os.epoch`.

## Coverage matrix relative to the five-mod plan

| Reference feature | Initial-plan coverage | Decision |
|---|---|---|
| Plethora sensor / entity metadata | `sensor`, `sense`, entity lookup, metadata registry | ✅ Covered |
| Plethora scanner / block metadata | `sensor.sonicScan`, tile/block metadata | ✅ Covered |
| Plethora introspection | Player interface, player/entity metadata | ✅ Covered |
| Plethora clock/daylight/noteblock modules | Environment sensor, vanilla note-block adapter, CC time APIs | ✅ Covered or redundant |
| Plethora chat capture/formatting | CC chat box and vanilla adapters | ⏸ Not necessary for initial release |
| Plethora neural interface + kinetic augment | `neural_interface` v1 neural interface (item-hosted computer/Brain bauble + glasses link) | 🚧 N1–N4 merged; N5 release hardening implemented/validated on `feature/neural-interface-n5` (release/manual pending); kinetic phase 2 deferred. See [`NEURAL-INTERFACE-IMPLEMENTATION-PLAN.md`](NEURAL-INTERFACE-IMPLEMENTATION-PLAN.md) |
| Plethora manipulator/module framework | Tool Manipulator covers the tool surface; module composition does not | ⏸ Not necessary for initial release |
| Plethora laser/glasses modules | Glasses analysis in `TERMINAL-GLASSES-ANALYSIS.md` | ⏳ Next target (glasses only) |
| AP player detector core | `sensor` player range/cubic/position queries | ✅ Covered |
| AP player stats, owner, join/leave/dimension/death/click events | None | ⏸ Not necessary for initial release |
| AP environment detector core | `environment_sensor` | ✅ Covered |
| AP slime chunk, dimension list, radiation, ship scan | Partial or not applicable to 1.7.10 | ⏸ Not necessary for initial release |
| AP block reader | Sensor block scans cover the useful part | ⏸ Not necessary for initial release |
| AP chat box formatting/toast/narration | CC chat box covers the base surface | ⏸ Not necessary for initial release |
| AP ME Bridge | `me_bridge` | ✅ Covered |
| AP inventory manager | `player_interface` and generic inventory cover the core | Partial; extras are ⏸ Not necessary for initial release |
| AP NBT storage, distance detector, geo scanner, redstone integrator, smart rail | None | ⏸ Not necessary for initial release |
| AP energy/fluid detectors | Generic `energy_storage`/`fluid_storage` | ✅ Covered for the 1.7.10 equivalents |
| AP automata turtles | Tool Manipulator covers only the tool-like surface | ⏸ Not necessary for initial release |
| AP smart glasses/keyboard/overlay/night vision/hotkey modules | Object/input ideas adopted for OPI-compatible terminal glasses; smart-glasses computer not adopted | ⏳ Next target (terminal glasses only) |
| AP compass/environment/chunk-loader turtles | Compass, environment and chunk-loader upgrades | ✅ Covered |
| AP geo-scanner/player/saddle/chatty turtles | None or CC-covered | ⏸ Not necessary for initial release |
| AP Botania/Create/Powah/Refined Storage integrations | Outside the five-mod target / modern-version-specific | ⏸ Not necessary for initial release |
| AP base peripheral, transfer-rate, cooldown/fuel, plugin framework | Our simpler adapter/config model is intentional | ⏸ Not necessary for initial release |

## Not necessary for initial release

These are tracked candidates, deliberately outside the first five-mod replacement release. They are
not commitments; they are the backlog to revisit once the replacement surface is complete.

### Plethora neural interface + kinetic augment

Option 3 selected: an item-hosted neural interface computer plus a Brain bauble, locked in
[`NEURAL-INTERFACE-IMPLEMENTATION-PLAN.md`](NEURAL-INTERFACE-IMPLEMENTATION-PLAN.md). N1–N4 are
merged and N5 release hardening is implemented/validated on `feature/neural-interface-n5` (release/
manual validation pending): the v1 player-only Brain item/slot/config/NBT/API/docs shell, live
item-hosted `ServerComputer`, owner-only terminal, and owner-only glasses link/HUD are complete.
N5 adds bundled `neural.lua`/`neural_glasses.lua` examples, selftest/server-stop hardening, and no
new config/protocol. Kinetic phase 2 and nano remain deferred. The original reference list remains:

- Neural-interface wearable/computer, neural connector, helmet-slot or mob-host installation.
- Direct access to the host entity’s nervous system.
- Kinetic methods: `disableAI`, `enableAI`, `walk`, `launch`, `look`, `swing`, `use`, `explode`,
  `teleport`, `shoot`, `propel` and host-specific variants.
- Module composition with other Plethora-style modules.
- Owner/consent rules, bounded budgets, cleanup and explicit opt-in config remain required.

This is **not** part of the initial five-mod replacement release. It remains a separate wearable/
entity-control subsystem rather than a direct port; Plethora's MIT neural textures are reused for
N1 with NOTICE attribution, and its capability/ASM/context/cost framework is not copied.

### Plethora

- Manipulator/module-container composition beyond the existing Tool Manipulator.
- Laser module.
- Chat capture and chat-formatting module.
- Glasses canvas/module surface: see [`TERMINAL-GLASSES-ANALYSIS.md`](TERMINAL-GLASSES-ANALYSIS.md); the OPI-compatible terminal track is the next target.
- Clock/daylight/noteblock modules are redundant with CC time APIs, our environment sensor and the
  vanilla note-block adapter.
- Introspection is already covered by player/entity metadata and the player interface.

### AdvancedPeripherals

- Player stats and `getOwner`.
- `player_click`, `player_join`, `player_leave`, `player_changed_dimension` and `player_death` events.
- Multidimensional player spying and configurable privacy/fuzzing.
- `getPlayersInCoords` and coordinate-region aliases beyond the existing range/cubic queries.
- Slime-chunk, dimension-list, radiation, ship-scan and other environment extras.
- Dedicated block reader; our sensor block scan covers the initial need.
- Chat formatting, toast and narration extensions.
- Inventory-manager filters/import/export, Curios/wrap-storage methods and offhand helpers.
- NBT storage.
- Distance detector, geo scanner, redstone integrator and smart rail.
- Energy/fluid/gas detector blocks where generic adapters already cover the 1.7.10 equivalents.
- Weak/Husbandry/End/Overpowered Automata turtles.
- Smart glasses, keyboard, overlay, night-vision and hotkey modules; only the overlay/input ideas are used by the OPI-compatible terminal track.
- Geo-scanner, player, saddle and chatty turtle variants.
- Refined Storage, Create, Powah, Colony and other modern-version integrations.
- AP’s owner/plugin/operation/cooldown framework; our simpler module/config/adapter model is intentional.

This file should be consulted when designing new peripherals, modules or mechanics; update it when a
new reference project or deferred feature is added.

## Computer Upgrade reference note

CC:Tweaked 1.120 has item-to-item `ComputerUpgradeRecipe` and `PocketComputerUpgradeRecipe`
recipes, but no CCTweaks-style in-place block/turtle upgrade item. Our implementation follows
CCTweaks for the in-place action and CC:Tweaked's data-preservation intent for the item recipes.

## Tool Host and Manipulator references

- **CCTweaks** is the exact source contract: Gripping Tool Host (id 332) and Manipulative Tool Manipulator (id 333),
  one `toolHost` item with meta 0/1, and twelve Lua methods. We keep the twelve-method tuple contract and add
  `getTarget[Up/Down]` as an additive inspection surface.
- **AdvancedPeripherals** Weak Automata is the closest modern overlap: `digBlock`/`useOnBlock` with the current item,
  fuel/cooldowns, and target inspection. We borrow the inspection idea and optional policy model, not its Automata
  framework or fuel system.
- **Plethora** has a Manipulator block that hosts modules; it is not a turtle tool host. Its useful lesson is
  capability composition, which we keep internal to `ToolHostPlayer`/the manipulator rather than importing a module
  framework.
