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

## Status

- Our current sensor implements the core entity/player/block scan plus `sense()`, entity lookup by name/UUID,
  player range/cubic queries, `getPlayerPos` and richer block metadata.
- Alive filtering is in place. Spectator filtering is not applicable to 1.7.10 (spectator mode arrived later).
- The sensor turtle upgrade now reuses the adapter through `ISensorEnvironment` and is tested on a real `TileTurtle`.
- Events, redstone, legacy aliases and closest/line-of-sight helpers are now implemented.
- Environment sensor implemented with the AdvancedPeripherals/Plethora environment ideas; time methods were omitted because base CC already provides `os.time`/`os.day`/`os.date`/`os.epoch`.
- Remaining sensor work: player-position privacy policy and any optional event/filter polish.
- Environment/time methods belong in the separate environment/time sensors.
- This file should be consulted when designing new peripherals, modules or mechanics; update it when a new reference
  project is added.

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
