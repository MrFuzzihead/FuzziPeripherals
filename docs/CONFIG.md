# Config Reference

FuzziPeripherals stores all configuration in `config/fuzziperipherals.cfg`. The live registration
in `src/main/java/com/mrfuzzihead/fuzziperipherals/Config.java` is the implementation source of
truth; every key below is registered there and has a readable Forge config-GUI entry.

Open **Mods -> FuzziPeripherals -> Config** in the client. The GUI is generated from the live
`Configuration` categories; nested categories such as `glasses.world` and `neural.control` appear
as clickable subcategory entries. Closing the GUI calls `Config.reloadFromDisk()`, so runtime
values take effect without a restart. Module/content registration flags are read during startup and need
a game/server restart to change which blocks, items, recipes and modules exist. Numeric keys are
validated/clamped by Forge according to the documented ranges. `/fuzziperipherals config` prints
the `core`, `debug` and `migration` flags.

The `core` category is the master switch; disabling it leaves the mod loaded but inert. Optional
mod integrations are loaded only when their third-party mod is present at runtime. ComputerCraft
side settings (`inventory`/`fluid_storage`/`energy_storage`, provider order, wired modems) are not
controlled here; see [CC-UPSTREAM.md](CC-UPSTREAM.md).

---

## 1. Core, generic adapters and feature groups

```ini
[core]
    enabled = true               # whole-mod content master switch; false leaves the mod loaded but inert
    adapters = true              # annotation adapter engine; false leaves only hand-written peripherals
    docs = true                  # getAdvancedMethodsData() and /fuzzip docs mount
    verboseAdapterLog = false    # log adapter registration/composition at INFO

[generic]
    enabled = true               # generic adapters that add methods to existing blocks
    inventory = true             # find/count/sort/transfer/item metadata on IInventory peripherals
    fluid = true                 # tank/fill/drain helpers on IFluidHandler peripherals
    machine = true               # machine adapter for vanilla furnace state
    energy = true                # optional CoFH RF and IC2 EU energy methods
    noteBlock = true             # stateful note/instrument methods on vanilla note blocks
    blacklist =                  # tile-entity class names never adapted (string list)

[featuregroups]
    blacklist =                  # disabled feature groups as group or group:ComputerCraft (string list)
```

## 2. Sensor and environment

```ini
[sensor]
    enabled = true               # sensor block and its peripheral
    crafting = true              # sensor crafting recipe
    range = 5                    # normal scan range in blocks (1-64)
    stormRange = 5               # range during rain/thunder (1-64)
    maxScanBlocks = 2048         # maximum blocks considered by sonicScan (1-32768)
    entityEvents = false         # entity_enter/entity_leave events while a computer is attached
    playerEvents = false         # player_enter/player_leave events while a computer is attached
    redstone = false             # emit weak redstone while a living entity is in range
    metadata = true              # optional mod-specific entity metadata in sensor results

[environment_sensor]
    enabled = true               # environment_sensor block and turtle upgrade
    crafting = true              # environment_sensor crafting recipe
```

## 3. Item selector

```ini
[item_selector]
    enabled = true               # item_selector block, GUI, renderer and peripheral
    crafting = true              # item_selector crafting recipe (IGI / GSG / IGI, iron/glass/redstone)
```

## 4. Player access, racks, pocket upgrades and teleporters

```ini
[player_interface]
    enabled = true               # player_interface block and peripheral
    crafting = true              # player_interface and permission_card recipes
    requireCard = true           # require a matching permission card for remote player access
    localAccess = true           # expose a standing player's inventory and emit player_on/player_off

[peripheral_rack]
    enabled = true               # peripheral_rack block and Lua wrapper
    crafting = true              # peripheral_rack crafting recipe
    slots = 6                    # rack module slots (1-6)
    tick_modules = true          # tick contained module tiles

[pocket_container]
    enabled = true               # pocket peripheral container upgrade
    slots = 6                    # maximum contained pocket upgrades (1-6)

[pocket_motion]
    enabled = true               # motion-detector pocket upgrade
    crafting = true              # motion-detector crafting recipe

[teleporter]
    enabled = true               # teleporter anchor, linker and upgrade items
    crafting = true              # teleporter, linker and upgrade recipes
    fuelPenalty = 2.0            # fuel multiplier for distance/dimension cost (0.0-1000.0)
    cooldownTicks = 40           # ticks between successful teleports on one anchor (0-72000)
```

## 5. Computer upgrade, tool host and debug/commands

```ini
[computer_upgrade]
    enabled = true               # computer_upgrade item
    crafting = true              # computer upgrade recipe

[tool_host]
    enabled = true               # Tool Host turtle upgrade
    manipulator = true           # Tool Manipulator turtle upgrade and peripheral
    crafting = true              # Tool Host / Tool Manipulator recipes
    digFactor = 10               # partial dig steps per turtle.dig() call (1-100)
    allowDig = true              # Tool Host may dig blocks
    allowAttack = true           # Tool Host may attack entities
    allowUse = true              # Tool Manipulator may use items and interact
    allowPlace = true            # Tool Manipulator may place blocks
    allowBucket = true           # Tool Manipulator may fill/pour buckets
    allowPortalGun = true        # Tool Manipulator may fire PortalGun portals when present
    allowEmptyHandEntity = true  # empty-hand entity interaction opt-out
    allowEmptyHandEntityPlayers = false  # allow empty-hand interaction with players (also requires allowEmptyHandEntity)

[debug]
    enabled = false              # debug_peripheral block and /fuzziperipherals dump; development use
    commandsRequireOp = true     # permission level 2 for /fuzziperipherals dump and docs
```

## 6. Turtle utility upgrades

```ini
[turtle_upgrades]
    shears = true                # standalone Shears turtle upgrade
    xp = true                    # XP storage/collection/enchanting turtle upgrade
    feeder = true                # Feeder turtle upgrade
    gardener = true              # Gardener turtle upgrade
    dispenser = true             # Dispenser turtle upgrade
    dispenser_allow_destructive = true  # allow TNT/fire charges/flint & steel/lava buckets
    chunk_loader = true          # Chunk Loader turtle upgrade
    chunk_loader_radius = 1      # radius around turtle, clamped by Forge ticket limit (0-8)
    compass = true               # Compass turtle upgrade
    sign_reader = true           # Sign Reader turtle upgrade
    ridable = true               # Ridable turtle upgrade and mount entity
    ridable_fuel = 1             # fuel per forward/up/down move while riding (0-100)
```

## 7. Integration content gates

These categories govern the shipped integration modules. Each module also requires its source mod
at runtime; absent mods are skipped with a `/fuzziperipherals modules` diagnostic entry. All
integration gates below are registered in `Config.java`, exposed in the config GUI, and default on.

```ini
[vanilla]
    enabled = true               # decorator adapters for vanilla blocks (signs, beacons, comparators, sensors, spawners, jukeboxes, skulls, flower pots)

[ae2]
    enabled = true               # AE2 ME Bridge block/adapter when AE2 is installed
    crafting = true              # ME Bridge crafting recipe

[ic2]
    enabled = true               # IC2 integration when IC2 is installed
    machines = true              # electric-machine progress and energy methods
    reactor = true               # reactor and reactor-chamber state methods
    crops = true                 # crop-tile statistics and crop-card metadata
    heat_kinetic = true          # heat-source and kinetic-source capacity methods
    item_metadata = true         # IC2 electric-item metadata in inventory item details

[railcraft]
    enabled = true               # Railcraft boiler, turbine, trigger, cart, fuel and ticket integration
    boilers = true               # boiler firebox state and heat methods
    turbines = true              # steam turbine rotor and output methods
    machines = true              # coke/blast/steam ovens, rolling machine, rock crusher, steam engines
    anchors = true               # world/personal anchor fuel, ticket and sentinel methods
    triggers = true              # Railcraft BuildCraft trigger interfaces
    carts = true                 # Railcraft cart metadata in sensor results
    fuel = true                  # Railcraft boiler-fuel metadata in inventory item details
    tickets = true               # Railcraft routing-ticket metadata in inventory item details

[ticket_machine]
    enabled = true               # Railcraft ticket machine block and peripheral
    crafting = true              # ticket machine recipe

[thaumcraft]
    enabled = true               # Thaumcraft aspect, essentia, node, device, item and golem integration
    aspects = true               # read-only aspect-container methods
    essentia = true              # read-only essentia-transport methods
    nodes = true                 # read-only node type, modifier and vis-base methods
    devices = true               # jar, alembic, bore, ear, deconstructor, crucible, furnace, lamp, mirror and related devices
    items = true                 # aspect, essentia-container, focus, runic and goggles item metadata
    golems = true                # read-only golem metadata in sensor results

[forestry]
    enabled = true               # Forestry bee, machine, analyzer, farm, engine, item and entity integration
    bees = true                  # bee-housing state and breeding catalogue methods
    machines = true              # shared powered-machine progress/energy methods, raintank and worktable state
    analyzer = true              # analyzer display and individual methods
    farming = true               # multi-farm layout, fertilizer and logic methods
    engines = true               # engine output, heat and burn state
    items = true                 # individual metadata in inventory item details
    entities = true              # bee and butterfly metadata in sensor results
    showHiddenBees = false       # include secret bee species in listAllSpecies()
    showHiddenMutations = false  # include secret mutations in breeding catalogue methods

[binnie]
    enabled = true               # Binnie genetics, machine, alveary, botany, Extra Trees and metadata integration
    genetics = true              # flower/individual and gene/serum metadata
    machines = true              # machine package, process, power and tank methods
    alveary = true               # structure-safe Extra Bees alveary state
    botany = true                # flower and soil state
    extraTrees = true            # Extra Trees wood/plank metadata

[buildcraft]
    enabled = true               # BuildCraft integration when BuildCraft is installed
    pipes = true                 # pipe type, colour, wire, gate and pluggable state methods
    machines = true              # work state and control-mode methods
    facades = true               # facade metadata in inventory item details
    robots = true                # robot metadata in sensor results

[cofh]
    enabled = true               # CoFH integration when CoFH Core is installed
    inventory = true             # CoFH inventory helper methods
    tile = true                  # facing, side, redstone, security and augmentation methods
    transport = true             # transport metadata and helper methods
    items = true                 # CoFH item metadata in inventory item details

[thermal_expansion]
    enabled = true               # Thermal Expansion integration when CoFH Core and Thermal Expansion are installed
    machines = true              # machine and dynamo methods
    tesseract = true             # tesseract frequency and state methods
    storage = true               # cache and tank state methods
    light = true                 # light state methods

[thermal_dynamics]
    enabled = true               # Thermal Dynamics integration when CoFH Core, Thermal Foundation and Thermal Dynamics are installed
    ducts = true                 # duct state and transport methods
    attachments = true           # attachment state methods

[enderstorage]
    enabled = true               # EnderStorage frequency and colour integration when EnderStorage is installed

[tmechworks]
    enabled = true               # Tinkers' Mechworks drawbridge integration when Tinkers' Mechworks is installed

[mfr]
    enabled = true               # MineFactory Reloaded machine, chunk loader, deep storage and Safari Net integration

[mystcraft]
    enabled = true               # Mystcraft v2 writing desk, notebook and book/page metadata integration

[computercraft]
    metadata = true              # Computer, turtle, disk and printout item metadata
```

## 8. Glasses

Glasses settings are split into nested config subcategories so the GUI and file stay readable:
`glasses` (item, recipes, equipment and debug), `glasses.surfaces` (2D object, hierarchy, texture and
snapshot limits), `glasses.widgets`, `glasses.world`, `glasses.hud` and `glasses.capture`. All
limits are enforced at runtime and in the snapshot/codec layer. Forge writes nested categories as
nested blocks in the `.cfg` file; `[parent.child]` headings below are shorthand for those paths.

```ini
[glasses]
    enabled = true               # glasses item and surface engine
    crafting = true              # Glasses and Wireless Keyboard recipes
    baublesEnabled = true        # dedicated Baubles glasses slot when Baubles Expanded is installed
    baublesOnly = false          # require the Baubles glasses slot; stop using the helmet fallback
    debugHost = false            # hidden development/test host block; no recipe/creative entry

[glasses.surfaces]
    maxObjects = 256             # drawable objects per surface (1-4096)
    maxGroupDepth = 8            # group nesting depth, root counts as one (1-32)
    maxGroups = 64               # group and frame objects per surface (0-4096)
    maxChildrenPerGroup = 64     # direct children per group (0-4096)
    maxId = 1048576              # maximum automatic or explicit object id (1-2147483647)
    maxRelativeDimension = 4096  # max virtual canvas width/height for relative coords (1-65536)
    maxComposedCoordinate = 32768  # max composed absolute coordinate/size (1-65536)
    maxTextLength = 256          # text characters per text object (1-4096)
    maxLines = 64                # line objects per surface (0-4096)
    maxItemIcons = 64            # item-icon objects per surface (0-4096)
    maxPolygonPoints = 64        # points per polygon/line strip (3-4096)
    maxFluidIcons = 64           # fluid icons per surface (0-4096)
    maxTextureObjects = 32       # texture drawables per surface (0-4096)
    maxTexturePathLength = 128   # ResourceLocation length (16-1024)
    maxTextureSize = 512         # texture width/height in pixels (1-4096)
    textureNamespaces = minecraft,fuzziperipherals  # comma-separated allowed texture namespaces
    snapshotChunkBytes = 24576   # payload bytes per snapshot chunk (1024-32768)
    maxSnapshotChunks = 64       # chunks per snapshot (1-1024)

[glasses.widgets]
    widgetsEnabled = true        # interactive widgets (buttons, text fields, focus/events)
    maxWidgets = 32              # interactive widgets per surface (0-4096)
    maxWidgetLabelLength = 128   # Unicode code points in a button label (1-4096)
    maxWidgetTextLength = 128    # Unicode code points in field/input text (1-4096)
    maxWidgetInputsPerSecond = 32  # widget input actions per player per second (1-1024)
    maxWidgetInputBytes = 1024   # UTF-8 bytes in one widget input/state text payload (16-65536)

[glasses.world]
    worldEnabled = true          # world-space glasses objects and rendering
    maxWorldObjects = 64         # world-space objects per surface (0-4096)
    maxWorldDepth = 4            # world hierarchy depth, root/anchor counts as one (1-32)
    maxWorldExtent = 256         # local world coordinate/endpoint/drawable size in blocks (1-65536)
    maxWorldFrameSize = 512      # world frame width/height in pixels (1-4096)
    worldMaxRange = 128          # world render range in blocks (1-65536; cannot disable via <=0)
    worldFade = 16               # distance over which distant world objects fade (0-65536)
    worldDefaultInterpolationTicks = 2  # default interpolation window (0-200)
    maxWorldInterpolationTicks = 20     # max interpolation window (0-200)

[glasses.hud]
    maxMessages = 16             # queued passive HUD messages per host (1-256)
    maxMessageLength = 128       # characters per passive HUD message (1-1024)
    maxMessageBytes = 8192       # UTF-8 bytes per passive message snapshot (256-65536)
    maxResolutionRepliesPerSecond = 4  # client resolution replies per player per second (1-64)
    maxResolution = 8192         # accepted HUD width/height (1-32768)
    resolutionTimeoutMillis = 10000  # staleness timeout for resolution replies (100-60000)

[glasses.capture]
    inputEventsPerTick = 64      # reserved capture input cap (1-1024)
    dragEventsPerSecond = 20     # reserved drag event cap (1-256)
```

## 9. Neural interface, modules and control

The `neural` category covers N1–N5 and K0–K7 and is split into nested subcategories:
`neural` (item/terminal/debugging gates), `neural.modules` (installed-module storage and Peripheral
Bay hardware), `neural.link` (Remote Neural Links) and `neural.control` (Neural Control actions and
budgets). Most control gates are opt-out (`true` by default); set them to `false` for a
disabled/read-only policy. The item-level `enabled`/`crafting` keys and module allow/deny lists
require a restart.

```ini
[neural]
    enabled = true               # neural interface item/computer and Brain bauble
    crafting = true              # Neural Interface recipe when the module is enabled
    debugHotkeyEnabled = true    # debug hotkey opens the neural computer terminal (default N)
    debugConnectorEnabled = false  # DEBUGGING ONLY: temporary local mob terminal opener item
    openRequestsPerSecond = 2    # neural terminal-open requests per player per second (1-10)
    auditLog = false             # log owner claims/activation/removal/denial/link lifecycle events

[neural.modules]
    maxModules = 5               # module slots stored on one interface item (1-32)
    maxModuleDataBytes = 4096    # serialized module data bytes per module (256-65536)
    moduleAllowlist =            # exact namespaced module IDs; empty allows all (string list)
    moduleDenylist =             # exact module IDs always denied; wins over allowlist (string list)
    rackSlots = 3                # Peripheral Bay hardware slots (1-6)

[neural.link]
    linkEnabled = true           # opt-out gate for Neural Link modules/pairing/remote links
    linkMaxEndpoints = 8         # stored link endpoints per controller module (1-32)
    linkPairRange = 8.0          # controller-to-endpoint pairing range in blocks (1.0-32.0)

[neural.control]
    controlEnabled = true        # opt-out Neural Control module gate; requires Neural Control Chip
    controlMaxActionsPerSecond = 4  # successful actions per 20-tick window (1-20)
    controlActionCooldownTicks = 2  # min ticks between successful actions (0-40)
    controlLookMaxPitch = 90     # max absolute pitch for look/launch in degrees (10-90)
    controlLaunchMaxPower = 1.0  # max launch power (0.1-4.0)
    controlWalkRange = 8.0       # max horizontal walk vector magnitude (1.0-32.0)
    controlWalkMaxSpeed = 1.0    # max horizontal walk speed (0.1-4.0)
    controlUseMaxDuration = 200  # max item use duration in ticks (1-1200)
    controlDiggingEnabled = true # opt-out gate for dig/stopDigging
    controlDigMaxDuration = 200  # max dig duration in ticks (1-1200)
    controlMobUseEnabled = true  # opt-out gate for capability-based mob use
    controlMovementControlEnabled = true  # opt-out gate for stop/jump/lookAt/follow/guard/sneak/sprint/mount/dismount
    controlCombatControlEnabled = true   # opt-out gate for attack/ignite/extinguish
    controlCapabilitiesEnabled = true    # opt-out gate for sit/love/endLove/setBaby/grow/shear/setAngry/setPowered/setPersistent
    controlVitalsEnabled = true          # opt-out gate for self-only damage/heal
    controlVitalsMaxAmount = 20.0        # max damage/heal per action (1.0-100.0)
    controlFollowMaxDistance = 16.0      # max follow distance in blocks (1.0-64.0)
    controlGuardMaxRadius = 32.0         # max guard radius in blocks (1.0-64.0)
    controlSwingAttackEnabled = true     # opt-out gate for real swing entity attacks
    controlUseWorldInteractionEnabled = true  # opt-out gate for real player-host use interaction
    controlTeleportEnabled = true        # opt-out gate for teleport advanced action
    controlTeleportRange = 8.0           # max absolute per-axis teleport offset (1.0-32.0)
    controlExplodeEnabled = true         # opt-out gate for creeper explode
    controlShootEnabled = true           # opt-out gate for host-specific shoot
    controlShootMaxPotency = 1.0         # max skeleton/witch shoot potency (0.1-4.0)
    controlPropelEnabled = true          # opt-out gate for minecart propel
    controlPropelMax = 2.0               # max absolute propel value (0.1-10.0)
    controlTargetingEnabled = true       # opt-out gate for targeting/navigation/turn/jump actions
    controlTargetRange = 32.0            # max targeting/relative movement range (1.0-64.0)
```

## 10. Optional Postea world migration

```ini
[migration]
    postea = true                # register optional Postea 1.4.0 migration mappings/transformers when Postea is installed
    verbose = false              # log every mapping and skipped mapping at INFO; skipped-source warnings are always logged
```

Postea is optional and never required at runtime. The module is skipped when Postea is absent, and
individual mapping groups are skipped while their legacy source mod is loaded or target content is
disabled. See [MIGRATION.md](MIGRATION.md) for the full protocol and safety rules.

## 11. Config GUI coverage

Every key above is exposed under its category or nested subcategory in the Forge config GUI. `enabled` module/content
flags and recipe `crafting` flags are startup gates; runtime caps/rates reload on GUI close, as do
sensor ranges, teleporter cost/cooldown, tool-host policy and neural control gates via
`Config.reloadFromDisk()`. The `/fuzziperipherals config` command prints the `core`, `debug` and
`migration` booleans; `/fuzziperipherals modules` reports actual module load status and reasons.
