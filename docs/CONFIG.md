# Config Schema (proposed)

All options live in `config/fuzziperipherals.cfg` and are editable from Mods → Config. Keys are
grouped by feature; every key has a lang key so the config GUI can show a human-readable name.

This is a proposal. Once implementation starts, the `Config` class is the source of truth and this
file is updated from it.

The in-game GUI is available from **Mods → FuzziPeripherals → Config**. It is generated from the
Forge categories and writes the same `fuzziperipherals.cfg`. Module-registration settings such as
`enabled` still require a game restart; runtime values are reloaded when the GUI closes.

**ComputerCraft side.** Nothing here controls CC. The mod depends on two CC behaviours: the generic
capability provider must run *after* registered providers (`peripheral.genericProviderLast=true`,
CC's default) so our provider can claim a machine tile, and `ComputerCraftAPI.registerPeripheralDecorator`
must exist for the decorator path. See [CC-UPSTREAM.md §10](CC-UPSTREAM.md) for what is available on
which CC version.

---

## 1. Core

```ini
[core]
    # Enable the whole mod's content (false leaves the mod loaded but inert)
    enabled = true

    # Master switch for the adapter engine; disabling it leaves only hand-written peripherals
    adapters = true

    # Register the /fuzzip docs mount
    docs = true

    # Log adapter composition and proxy resolution at INFO
    verboseAdapterLog = false

[debug]
    # Enable the debug peripheral block and /fuzziperipherals dump
    enabled = false

    # Require op level 2 for /fuzziperipherals selftest and dump
    commandsRequireOp = true
```

## 1a. Glasses (W0)

```ini
[glasses]
    # Enable the glasses item and surface engine
    enabled = true

    # Enable the Glasses and Wireless Keyboard crafting recipes
    crafting = true

    # Enable the dedicated Baubles glasses slot when Baubles Expanded is installed
    baublesEnabled = true

    # Require the Baubles glasses slot when Baubles Expanded is installed; disables the helmet fallback
    baublesOnly = false

    # Hidden W0 debug host block. No recipe or creative-tab entry; development/tests only.
    debugHost = false

    # Enable W3b interactive widgets (buttons, text fields, focus and widget events; default true)
    widgetsEnabled = true

    # Enable W4b world-space objects and rendering (config key: B:worldEnabled; default true)
    worldEnabled = true

    # Maximum world-space objects (roots, anchors, groups and drawables) per glasses surface
    maxWorldObjects = 64

    # Maximum world-space hierarchy depth (a root or anchor counts as one level)
    maxWorldDepth = 4

    # Maximum local world coordinate, line endpoint, drawable size or scale in blocks
    maxWorldExtent = 256

    # Maximum world frame width or height in pixels
    maxWorldFrameSize = 512

    # Maximum render range in blocks for world-space glasses objects (<=0 disables range limiting)
    worldMaxRange = 128

    # Distance in blocks over which distant world-space glasses objects fade out
    worldFade = 16

    # Default interpolation window in ticks for world-space glasses objects
    worldDefaultInterpolationTicks = 2

    # Maximum interpolation window in ticks accepted for a world-space glasses object
    maxWorldInterpolationTicks = 20

    # Maximum interactive widget objects (buttons and text fields) per surface
    maxWidgets = 32

    # Maximum Unicode code points in a button label
    maxWidgetLabelLength = 128

    # Maximum Unicode code points in a text field or widget input payload
    maxWidgetTextLength = 128

    # Maximum widget input actions accepted per player per second
    maxWidgetInputsPerSecond = 32

    # Maximum UTF-8 bytes in one widget input or state text payload
    maxWidgetInputBytes = 1024

    # Maximum drawable objects per surface
    maxObjects = 256

    # Maximum text length for a text object
    maxTextLength = 256

    # Maximum line objects per surface
    maxLines = 64

    # Maximum item-icon objects per surface
    maxItemIcons = 64

    # Maximum points per polygon or line strip
    maxPolygonPoints = 64

    # Maximum fluid icons per surface
    maxFluidIcons = 64

    # Maximum texture drawables per glasses surface
    maxTextureObjects = 32

    # Maximum length of a texture ResourceLocation
    maxTexturePathLength = 128

    # Maximum width or height of a texture drawable
    maxTextureSize = 512

    # Comma-separated allowlist of ResourceLocation namespaces accepted for texture drawables
    textureNamespaces = minecraft,fuzziperipherals

    # Maximum payload bytes per snapshot chunk
    snapshotChunkBytes = 24576

    # Maximum chunks accepted for one snapshot
    maxSnapshotChunks = 64

    # Maximum queued passive HUD messages per host
    maxMessages = 16

    # Maximum characters per passive HUD message
    maxMessageLength = 128

    # Maximum UTF-8 bytes in one passive HUD message snapshot
    maxMessageBytes = 8192

    # Maximum client resolution replies accepted per player per second
    maxResolutionRepliesPerSecond = 4

    # Maximum accepted glasses HUD width or height
    maxResolution = 8192

    # Maximum age of a resolution request before its reply is stale
    resolutionTimeoutMillis = 10000

    # Reserved for future keyboard capture
    inputEventsPerTick = 64
    dragEventsPerSecond = 20
```

The debug host is enabled automatically by the game-test system property
`-Dfuzziperipherals.debug=true`; it is not a release host. The release host is a computer-bound
glasses host (Pocket Computer first, fixed Computer fallback). The debug property also forces
`glasses.worldEnabled` and `glasses.widgetsEnabled` on for test worlds. In a normal run both W3b
widgets and W4b world-space rendering are enabled by default; disable either with
`B:widgetsEnabled=false` or `B:worldEnabled=false` under `[glasses]` in
`config/fuzziperipherals.cfg`. The developer-only `debugHost` remains disabled by default.

---

## 1b. Neural interface (N1-N5, K0-K7)

```ini
[neural]
    # Enable the item-hosted neural interface computer and Brain bauble. Owner-only and player-only in v1.
    enabled = true

    # Enable the Neural Interface crafting recipe when the neural module is enabled.
    crafting = true

    # Enable the initial debug hotkey (Controls: FuzziPeripherals -> Open Neural Terminal, default N).
    debugHotkeyEnabled = true

    # DEBUGGING ONLY: enable the temporary Neural Debug Connector item and local 8-block mob terminal opener (opt-in, default false).
    debugConnectorEnabled = false

    # Maximum neural terminal-open requests accepted per player per second (1-10).
    openRequestsPerSecond = 2

    # Log neural owner claims, activation/removal, duplicate/denial and binding lifecycle events (disabled by default; rate-limited).
    auditLog = false

    # Maximum installed neural module slots stored on one neural interface item (1-32).
    maxModules = 5

    # Maximum serialized NBT bytes of bounded data stored for one neural module (256-65536).
    maxModuleDataBytes = 4096

    # Comma-separated exact stable namespaced module IDs allowed when nonempty; empty allows all registered modules.
    moduleAllowlist = ""

    # Comma-separated exact stable namespaced module IDs always denied; the denylist wins over the allowlist.
    moduleDenylist = ""

    # Maximum peripheral hardware slots stored in one installed Peripheral Bay module (1-6).
    rackSlots = 3

    # Opt-out master gate for physical Neural Link modules, pairing and remote mobile-host terminal links (default true).
    linkEnabled = true

    # Maximum stored neural link endpoints per controller module (1-32).
    linkMaxEndpoints = 8

    # Maximum controller-to-endpoint pairing range in blocks (1.0-32.0).
    linkPairRange = 8.0

    # Opt-out master gate for the player/mob-host Neural Control module; requires an installed Neural Control Chip item (default true).
    controlEnabled = true

    # Maximum successful neural control actions per activation in one 20-tick window (1-20).
    controlMaxActionsPerSecond = 4

    # Minimum ticks between successful neural control actions; 0 disables cooldown spacing (0-40).
    controlActionCooldownTicks = 2

    # Maximum absolute pitch in degrees accepted by neural control look and launch (10-90).
    controlLookMaxPitch = 90

    # Maximum neural control launch power in blocks per tick (0.1-4.0).
    controlLaunchMaxPower = 1.0

    # Maximum horizontal neural control walk vector magnitude in blocks per tick (1.0-32.0).
    controlWalkRange = 8.0

    # Maximum horizontal neural control walk speed in blocks per tick (0.1-4.0).
    controlWalkMaxSpeed = 1.0

    # Maximum item use duration in ticks accepted by neural control use (1-1200).
    controlUseMaxDuration = 200

    # Opt-out gate for real neural control block digging (enabled by default).
    controlDiggingEnabled = true

    # Maximum dig duration in ticks accepted by neural control dig (1-1200).
    controlDigMaxDuration = 200

    # Opt-out gate for real neural control mob use capability interactions (enabled by default).
    controlMobUseEnabled = true

    # Opt-out gate for K5b neural control movement and steering actions (enabled by default).
    controlMovementControlEnabled = true

    # Opt-out gate for K5b neural control combat actions (enabled by default).
    controlCombatControlEnabled = true

    # Opt-out gate for K5b neural control mob capability actions (enabled by default).
    controlCapabilitiesEnabled = true

    # Opt-out gate for K5b self-only neural control damage/heal actions (enabled by default).
    controlVitalsEnabled = true

    # Maximum neural control damage/heal amount per action (1.0-100.0).
    controlVitalsMaxAmount = 20.0

    # Maximum neural control follow distance in blocks (1.0-64.0).
    controlFollowMaxDistance = 16.0

    # Maximum neural control guard radius in blocks (1.0-64.0).
    controlGuardMaxRadius = 32.0

    # Opt-out gate for real neural control swing entity attacks (enabled by default).
    controlSwingAttackEnabled = true

    # Opt-out gate for real player-host neural control use world interaction (enabled by default).
    controlUseWorldInteractionEnabled = true

    # Opt-out gate for neural control teleport advanced action (enabled by default).
    controlTeleportEnabled = true

    # Maximum absolute per-axis neural control teleport offset in blocks (1.0-32.0).
    controlTeleportRange = 8.0

    # Opt-out gate for neural control creeper explosion advanced action (enabled by default).
    controlExplodeEnabled = true

    # Opt-out gate for host-specific neural control shoot advanced actions (enabled by default).
    controlShootEnabled = true

    # Maximum neural control shoot potency for skeleton and witch hosts (0.1-4.0).
    controlShootMaxPotency = 1.0

    # Opt-out gate for neural control minecart propel advanced action (enabled by default).
    controlPropelEnabled = true

    # Maximum absolute neural control minecart propel value (0.1-10.0).
    controlPropelMax = 2.0

    # Opt-out gate for neural control targeting, navigation, turn and jump advanced actions (enabled by default).
    controlTargetingEnabled = true

    # Maximum neural control targeting and relative movement target range in blocks (1.0-64.0).
    controlTargetRange = 32.0
```

K0 adds the four module-seam keys above (`maxModules`, `maxModuleDataBytes`, `moduleAllowlist`,
`moduleDenylist`); module IDs are exact stable namespaced strings, an empty allowlist allows every
registered module, and the denylist always wins. Module state lives in the neural item NBT under
`fuzziperipherals_neural.modules` (schema 1). K1 adds the eight neural control keys above for the
player-host module `fuzziperipherals:neural_control`: `controlEnabled` is an opt-out master gate
(default `true`). K2 requires the physical Neural Control Chip item (`fuzziperipherals:neural_control_chip`, module
ID `fuzziperipherals:neural_control`) in a stored module slot, and the module is available only when
enabled, allowed and supported on an active worn neural interface. K2 adds `rackSlots`
(`neuralRackSlots`, default 3, range 1-6) for the physical Peripheral Bay module
(`fuzziperipherals:peripheral_bay`), the owner-only Neural Module Bay GUI opened by right-clicking
while holding a claimed owned Neural Interface, and bounded hardware storage on the Peripheral Bay
item for existing block items explicitly registered with `RackModules`. K2 still excludes chip
variants, mob hosts, advanced neural control actions and CC side-peripheral exposure.

K5a adds three opt-out keys: `controlDiggingEnabled=true` (dedicated `dig(duration)` / `stopDigging()`
server-side block digging; `swing` remains entity-only), `controlDigMaxDuration=200` (range 1-1200)
and `controlMobUseEnabled=true` (mob `use` through explicit item capability handlers: food
consumption and bow release; unsupported mob items reject clearly). K5b adds seven opt-out keys:
`controlMovementControlEnabled=true`, `controlCombatControlEnabled=true`,
`controlCapabilitiesEnabled=true`, `controlVitalsEnabled=true`,
`controlVitalsMaxAmount=20.0` (1-100), `controlFollowMaxDistance=16.0` (1-64) and
`controlGuardMaxRadius=32.0` (1-64). All booleans default true; setting one false disables that
category with a clear error. The neural control fixed surface is now 54 methods (19 through K5a plus 35
K5b methods: read-only queries, movement/steering, combat/vitals and capability actions). K3 added
the nine neural control expansion keys above. K4 flips the five advanced action gates
(`controlTeleportEnabled`, `controlExplodeEnabled`, `controlShootEnabled`, `controlPropelEnabled`
and `controlTargetingEnabled`) to opt-out defaults of `true` and adds two opt-out world-interaction
gates, `controlSwingAttackEnabled=true` and `controlUseWorldInteractionEnabled=true`; the companion numeric keys are `controlTeleportRange=8.0`
(range 1.0-32.0 blocks per axis), `controlShootMaxPotency=1.0` (range 0.1-4.0),
`controlPropelMax=2.0` (range 0.1-10.0) and `controlTargetRange=32.0` (range 1.0-64.0 blocks).
All existing K0/K1/K2 keys remain. The `neural control` module now supports both worn player hosts and
attached non-player mob hosts (`host="mob"` capabilities) with the same physical Neural Control Chip
item requirement and shared action budget/cooldowns. `[neural] controlEnabled=true` remains the
master gate for both host kinds; advanced actions also require their individual gates, host
capability, protection, range and line-of-sight checks where applicable, and are audited through
the neural audit log when enabled.

K7 adds the physical Neural Link Module item (`fuzziperipherals:neural_link`, module ID
`fuzziperipherals:neural_link`) and three opt-out keys under `[neural]`: `linkEnabled=true` is the
master gate for physical Link modules, pairing and remote mob-host terminal links (set false to
disable them with a clear denial and close remote sessions); `linkMaxEndpoints=8` (range `1-32`,
hard cap `32`) bounds stored controller link records; and `linkPairRange=8.0` (range `1.0-32.0`
blocks) bounds local controller-to-endpoint pairing and Nearby Hosts scanning. The module must be
installed in a stored module slot on both the worn player controller Neural Interface and the
attached mob endpoint Neural Interface; controller links and the reciprocal endpoint record are
persisted as bounded schema-1 data in each interface's module entry. The worn owner pairs locally in
the Neural Links GUI (id `54`, default key `L`), sees multi-host Paired/Nearby lists, and opens a
paired Ready mob terminal without the debug connector or a post-pair range limit when the target is
same-dimension, loaded, owner-controlled and active. The debug `neural_debug_connector` remains an
opt-in debugging-only local opener (8 blocks, connector held): `[neural] debugConnectorEnabled=false`
by default, which omits the item from registration/creative and denies any old held connector; set it
to `true` and restart only for debugging. Sharing grants, cross-player access,
player-to-player remote access and multi-host leases are excluded.

N1 registers the Brain bauble item (`fuzziperipherals:neural_interface`), its Baubles
brain/head slot contract (no vanilla helmet fallback), the namespaced `fuzziperipherals_neural`
item NBT contract, the recipe/config/module shell and the `neural` API. N2 adds the live
item-hosted `ServerComputer`/host lifecycle; N3 adds the owner-only debug hotkey and 39x13 terminal
GUI; N4 adds owner-only glasses linking and HUD rendering through the existing `glasses` API. N5
adds bundled `neural.lua`/`neural_glasses.lua` examples, extended selftest/recipe checks,
server-stopping cleanup hooks, and config-GUI/no-Baubles/no-Backhand coverage, with no new config
keys, HUD protocol, or network protocol. N1–N4 are merged and N5 is implemented/validated on
`feature/neural-interface-n5` (release/manual validation pending). K0 module seam/storage is
implemented and manually validated on computer 34; K1 adds the config-gated player-host
`fuzziperipherals:neural_control` module (`controlEnabled` now defaults to `true`; opt-out master gate) with five safe self-control
methods (`look`, `launch`, `swing`, `use`, `walk`), bounded action budget/cooldowns and automatic
owner/wearer self-permission (manual validation complete on computer 34). K2 adds the physical
`neural_control_chip` and `peripheral_bay` module items, the owner-only Neural Module Bay GUI, the
physical Neural Control Chip requirement for neural control and the Peripheral Bay fixed `list`/`wrap`
hardware surface. K3 adds persistent custom per-entity mob neural slots (any non-player entity,
children allowed; not head armor), right-click attach/eject/death-drop handling, owner-bound
implicit mob host permission, the opt-in debug-only `neural_debug_connector` mob terminal opener
(`debugConnectorEnabled=true`, default false; GUI id 53), the `host="mob"` capability surface, the 17-method neural control fixed surface (K5a extends it to 19 methods with `dig` and `stopDigging`; K5b extends it
to 54 methods) with config-gated
`teleport`, `explode`, `shoot`, `propel`, `setTarget`, `setAttackTarget`, `setMovementTarget`,
`setTurnAngle` and `toggleJumping`, and transient runtime-only AI/navigation/target/look/jump
override cleanup. K4 (implemented on `feature/neural-modules-k4`) flips the five K3 advanced gates to default
`true` (opt-out), adds opt-out `controlSwingAttackEnabled=true` and
`controlUseWorldInteractionEnabled=true`, and enables real player/mob `swing` entity attacks
and player-host `use` item/world interaction (immediate right-click/block/entity callbacks, bow
charge/release, food/potion completion, protection/no-edit/reach checks; GUI-opening block activation
excluded; block digging and mob `use` deferred to K5a). K5a (implemented on
`feature/neural-modules-k5a`) adds `dig`/`stopDigging` block digging and capability-based mob `use`;
K5b (implemented on `feature/neural-modules-k5b`) adds the AI/host-control expansion and
K6 (external-mod capability seam) is hard-deferred and not planned; hybrid CC side-peripheral
exposure remains a later milestone.
The game-test debug property `-Dfuzziperipherals.debug=true` also forces `neural.enabled=true` for
registration checks; normal runs now default to enabled, with audit logging off by default.

---

## 2. Compatibility

```ini
[compat]
    # Disable content that overlaps an installed old mod
    autoDisableOverlaps = true

    # Force overlapping content on (does not fix turtle-id collisions)
    forceEnableOverlaps = false

    # Proxy method collision policy: target | adapter | error
    proxyCollision = target

    # Include the target's type in a proxy's getTypes()
    proxyAdvertiseTargetType = true

    # Per-mod overrides, e.g. keep our sensor even if OpenPeripheral Addons is installed
    keep.cctweaks = false
    keep.openperipheralCore = false
    keep.openperipheralAddons = false
    keep.openperipheralIntegration = false
    keep.ppp = false
```

## 3. Generic peripherals

```ini
[generic]
    # Enable generic adapters at all
    enabled = true

    # Add adapter methods to a target found through a proxy
    proxyAdapters = true

    # Generic capability types (see docs/GENERIC-PERIPHERALS.md)
    inventory = true
    fluid = true
    machine = true
    # CoFH RF extras and IC2 EU extras; each registers only when its mod is present
    energy = true
    # Stateful note/instrument methods on vanilla note blocks
    noteBlock = true
    blockReader = false
    redstoneIo = false

    # Blacklist tile entity class names (comma-separated)
    blacklist = ""

[featureGroups]
    # Disable a feature group for the ComputerCraft architecture.
    # Use either "group" or "group:ComputerCraft".
    # Applied when adapters are composed; restart after changing this list.
    blacklist = ""

    # Maximum number of methods a composite may expose (sanity cap)
    maxMethods = 256
```

## 4. Computer upgrade

```ini
[computer_upgrade]
    # Enable the computer_upgrade item
    enabled = true

    # Enable the crafting recipe
    crafting = true
```

## 5. Tool Host

```ini
[tool_host]
    # Enable the Tool Host (Gripping) upgrade
    enabled = true

    # Enable the Tool Manipulator (Manipulative) upgrade
    manipulator = true

    # Enable crafting recipes for both upgrades
    crafting = true

    # Number of partial dig steps per turtle.dig() call
    digFactor = 10

    # Safety switches for the tool actions
    allowDig = true
    allowAttack = true
    allowUse = true
    allowPlace = true
    allowBucket = true

    # Optional PortalGun support: fire portals with the selected item
    allowPortalGun = true

    # Opt-out: allow empty-hand right-clicking of entities
    allowEmptyHandEntity = true

    # Requires allowEmptyHandEntity; still off by default for player targets
    allowEmptyHandEntityPlayers = false
```

## 6. Sensor

```ini
[environment_sensor]
    # Enable the environment_sensor block and turtle upgrade
    enabled = true

    # Enable the environment_sensor crafting recipe
    crafting = true

[sensor]
    # Enable the sensor block and peripheral
    enabled = true

    # Enable the sensor crafting recipe
    crafting = true

    # Normal range in blocks
    range = 5

    # Range during rain/thunder
    stormRange = 5

    # Cap on blocks scanned by sonicScan (prevents a 31x31x31 scan every tick)
    maxScanBlocks = 2048

    # Queue entity_enter/entity_leave events (costs a scan per tick while a computer is attached)
    entityEvents = false

    # Queue player_enter/player_leave events
    playerEvents = false

    # Emit a weak redstone signal while a living entity is in range
    redstone = false

    # Include mod-specific entity metadata
    metadata = true
```

## 7. Chat and speaker

```ini
[chat]
    # Default say/tell range; negative = unlimited
    sayRange = 64

    # Messages per second per chat box
    sayRate = 1

    # Allow the Lua program to ignore vertical distance
    allowUnlimitedVertical = true

    # Prefix messages with block coordinates
    logCoords = true

    # How far a chat box hears chat; negative = unlimited
    readRange = -1

    # Prefix that turns a chat line into a chat-box command; empty disables
    commandPrefix = "\\"

[speaker]
    # Offline TTS; disabled by default
    enableTts = false

    # Default speech range; negative = unlimited
    range = 64

    # Messages per second per speaker
    rate = 1

    # Voice name; empty = engine default
    voice = ""
```

## 8. Item selector

```ini
[item_selector]
    # Enable the item_selector block, GUI and peripheral
    enabled = true

    # Enable the item_selector crafting recipe (iron ingots, glass panes and redstone dust;
    # shaped IGI / GSG / IGI using ingotIron, paneGlass and dustRedstone ore dictionary entries)
    crafting = true
```

`enabled=false` removes the block, peripheral, GUI, renderer and highlight registration;
`crafting=false` keeps the block and peripheral but omits the recipe. Both require a restart.
The primary type is `item_selector` with legacy alias `openperipheral_selector`.

## 9. Player interface / PIM

```ini
[player_interface]
    # Enable the player_interface block and its peripheral
    enabled = true

    # Enable the player_interface and permission_card recipes
    crafting = true

    # Require a matching permission card for remote access
    requireCard = true

    # Expose the inventory of a player standing on the block,
    # and emit player_on / player_off
    localAccess = true
```

Remote access is always player-scoped. A permission card carries `read`, `withdraw` and `deposit`
flags (right-click to bind, sneak-right-click to cycle). Local PIM access is physical-presence
access and does not require a card; disable `localAccess` if a pack must not expose it.

## 9a. Peripheral rack

```ini
[peripheral_rack]
    enabled = true
    crafting = true

    # Module slots (1-6)
    slots = 6

    # Tick contained module tiles
    tick_modules = true
```
## 9b. Pocket peripheral container

```ini
[pocket_container]
    # Pocket computer upgrade that aggregates other pocket upgrades
    enabled = true

    # Maximum contained pocket upgrades
    slots = 6
```
## 10. Peripheral proxy (deferred) and rack

```ini
[proxy]
    # Deferred; provider + decorator cover the first release
    enabled = false

    # Re-resolve the target every N ticks (0 = only on neighbour change)
    refreshInterval = 0

    # Copy the target's type into getTypes()
    advertiseTargetType = true

[rack]
    enabled = true

    # Maximum modules
    capacity = 6

    # Allow the rack to expose a module as a flattened method (prefix_method) as well as wrap()
    flattened = false
```

## 10b. Vanilla adapters

```ini
[vanilla]
    # Decorator-only adapters for signs, comparators, beacons, daylight sensors,
    # mob spawners, jukeboxes, skulls and flower pots
    enabled = true
```

## 10c. IC2

```ini
[ic2]
    # Optional IC2 integration; only active when IC2 is installed
    enabled = true

    # Electric-machine progress and energy
    machines = true

    # Reactor and reactor-chamber state
    reactor = true

    # Crop-tile statistics and crop-card metadata
    crops = true

    # Heat and kinetic source capacity methods
    heat_kinetic = true

    # IC2 electric-item metadata in inventory item tables
    item_metadata = true
```

## 10d. AE2

```ini
[ae2]
    # ME Bridge block and adapter; only active when AE2 is installed
    enabled = true

    # ME Bridge recipe
    crafting = true
```

## 10e. Railcraft

```ini
[railcraft]
    # Optional Railcraft integration; only active when Railcraft is installed
    enabled = true

    # Boiler firebox state, heat and burn progress
    boilers = true

    # Steam turbine rotor, output and charge state
    turbines = true

    # Coke/blast ovens, steam oven, rolling machine, rock crusher and steam engines
    machines = true

    # World/personal anchor fuel, ticket and sentinel state
    anchors = true

    # BuildCraft trigger interfaces (hasCart/hasWork need BuildCraft)
    triggers = true

    # Sensor entity metadata for Railcraft carts
    carts = true

    # Boiler fuel values in inventory item details
    fuel = true

    # Routing-ticket metadata in inventory item details
    tickets = true
```

## 10f. Thaumcraft

```ini
[thaumcraft]
    # Optional Thaumcraft integration; only active when Thaumcraft is installed
    enabled = true

    # Read-only aspect-container methods
    aspects = true

    # Read-only essentia-transport methods
    essentia = true

    # Read-only node type, modifier and vis-base methods
    nodes = true

    # Jars, alembic, bore, ear, deconstructor, crucible, furnaces, lamps, mirrors, warded blocks and related devices
    devices = true

    # Aspect, essentia-container, focus, runic and goggles item metadata
    items = true

    # Read-only golem metadata in sensor entity tables
    golems = true
```

## 10g. Forestry

```ini
[forestry]
    # Optional Forestry integration; only active when Forestry is installed
    enabled = true

    # Bee-housing state and the breeding catalogue
    bees = true

    # Powered-machine progress/energy, raintank and worktable state
    machines = true

    # Analyzer display and individual methods
    analyzer = true

    # Farm layout, fertilizer and logic methods
    farming = true

    # Engine output, heat and burn state
    engines = true

    # Individual metadata for bee/tree/butterfly items
    items = true

    # Bee and butterfly sensor entity metadata
    entities = true

    # Include secret species/mutations in catalogue results
    showHiddenBees = false
    showHiddenMutations = false
```

## 10h. Binnie

```ini
[binnie]
    # Optional Binnie integration; only active when BinnieCore and Forestry are installed
    enabled = true

    # Binnie flower/individual and gene/serum metadata
    genetics = true

    # Binnie machine package/process/power/tank methods
    machines = true

    # Structure-safe Extra Bees alveary state
    alveary = true

    # Botany flower and soil state
    botany = true

    # Extra Trees wood/plank metadata
    extraTrees = true
```

## 10i. BuildCraft

```ini
[buildcraft]
    # Optional BuildCraft integration; only active when BuildCraft|Core is installed
    enabled = true

    # Pipe type, colour, wire, gate, pluggable and facade-pluggable state
    pipes = true

    # BuildCraft work state and control modes
    machines = true

    # Facade item metadata in inventory item details
    facades = true

    # Robot metadata in sensor entity tables
    robots = true
```

## 10j. CoFH

```ini
[cofh]
    enabled = true
    inventory = true
    tile = true
    transport = true
    items = true
```

## 10k. Thermal Expansion

```ini
[thermal_expansion]
    enabled = true
    machines = true
    tesseract = true
    storage = true
    light = true
```

## 10l. Thermal Dynamics

```ini
[thermal_dynamics]
    enabled = true
    ducts = true
    attachments = true
```

## 10m. Turtle upgrades

```ini
[turtle_upgrades]
    # Standalone shears tool upgrade
    shears = true

    # XP storage, collection and enchanting upgrade
    xp = true

    # Feeder turtle upgrade
    feeder = true

    # Gardener turtle upgrade
    gardener = true

    # Dispenser turtle upgrade
    dispenser = true

    # Allow TNT, fire charges, flint and steel, and lava buckets
    dispenser_allow_destructive = true

    # Chunk Loader turtle upgrade
    chunk_loader = true

    # Square radius; clamped by Forge's per-ticket chunk limit
    chunk_loader_radius = 1

    # Compass turtle upgrade (getFacing)
    compass = true

    # Sign-reader turtle upgrade (read/readUp/readDown)
    sign_reader = true

    # Ridable turtle upgrade and mounted entity
    ridable = true

    # Fuel consumed per forward/up/down move while riding
    ridable_fuel = 1
```

## 10n. EnderStorage

```ini
[enderstorage]
    # Optional EnderStorage frequency and colour methods
    enabled = true
```

## 10o. ComputerCraft metadata

```ini
[computercraft]
    # Computer, turtle, disk and printout item metadata
    metadata = true
```

## 11. Teleporter

```ini
[teleporter]
    enabled = true
    crafting = true

    # Fuel multiplier applied to Manhattan distance * (dimension difference + 1)
    fuelPenalty = 2.0

    # Ticks between successful jumps on one anchor
    cooldownTicks = 40
```

## 12. RF charger

```ini
[rfCharger]
    enabled = true

    # RF per turtle fuel unit
    fuelRF = 200

    # RF transferred per tick
    maxTransfer = 1000
```

## 13. Turtle upgrades

```ini
[turtle]
    # Master switch
    enabled = true

    # Per-upgrade enable flags
    toolHost = true
    toolManipulator = true
    sensor = true
    compass = true
    xp = true
    tank = true
    barrel = true
    oreDictionary = true
    shears = true
    feeder = true
    environmentSensor = true
    signReader = true
    dispenser = true
    chunkLoader = true
    # Not planned: redundant with a chest/native inventory and balance-sensitive remote pulling
    resupply = false
    noteBlock = true
    chatBox = true
    ttsSpeaker = false
    gardener = true
    ridable = false
    inventory = false

    # Stable ids; changing these orphans existing turtles
    id.toolHost = 400
    id.toolManipulator = 401
    id.sensor = 402
    id.compass = 403
    id.xp = 404
    id.tank = 405
    id.barrel = 406
    id.oreDictionary = 407
    id.shears = 408
    id.feeder = 409
    id.environmentSensor = 410
    id.signReader = 411
    id.dispenser = 412
    id.chunkLoader = 413
    # 414 is reserved and unused because the resupply feature is not planned
    id.resupply = 414
    id.noteBlock = 415
    id.chatBox = 416
    id.ttsSpeaker = 417
    id.gardener = 418
    id.ridable = 419
    id.inventory = 420

    # Recipes
    crafting = true
```

## 14. Pocket upgrades

```ini
[pocket]
    enabled = true

    peripheralContainer = true
    motionDetector = false
    sensor = false
    chatBox = false

    id.peripheralContainer = 20
    id.motionDetector = 21
    id.sensor = 22
    id.chatBox = 23

    crafting = true
```

## 14b. Pocket motion detector

```ini
[pocket_motion]
    enabled = true
    crafting = true
```

The motion detector has no Lua methods; its events are listed in
[reference/motion_detector.md](reference/motion_detector.md).

## 15. Integrations

```ini
[modules]
    vanilla = true
    vanilla-inventory = true
    ae2 = true
    ic2 = true
    railcraft = true
    thaumcraft = true
    forestry = true
    cofh = true
    buildcraft = true
    mfr = true
    enderstorage = true
    mystcraft = true
    tmechworks = true
    computercraft = true

[mfr]
    enabled = true

[mystcraft]
    enabled = true

[ticket_machine]
    enabled = true
    crafting = true
```

Each integration may add its own sub-section (e.g. `[ae2] maxItems = 1000`). Integration keys are
migrated by `ConfigMigrations` when renamed.

## 16. Migration (Postea)

```ini
[migration]
    # Register legacy mappings and NBT transformers when Postea is installed
    postea = true

    # Log every mapping decision and skipped legacy mapping at INFO
    verbose = false
```

Postea 1.4.0 is optional; disabling this section does not affect normal play. There is deliberately
no `keepUnmapped` switch: unconvertible blocks, tile entities, items, and container payloads are
always preserved and logged; nothing is silently deleted. Changing `postea` requires a restart
because mappings are registered during `FMLPostInitializationEvent`. Source mods that are still
loaded are detected per source group and their mappings are skipped. See
[MIGRATION.md](MIGRATION.md) for the verified matrix, limitations, and validation procedure.

## 17. Config GUI rules

- Every key appears in the GUI; `ConfigElementsTest` asserts the category/property coverage.
- Registration-affecting keys (ids, module toggles) are flagged “requires restart”.
- Online-safe keys (ranges, rates, labels) apply immediately.
- The GUI writes the live `Configuration` and calls `Config.save()`; it never edits the file
  directly.
- Client-only classes are loaded through the `@Mod(guiFactory = ...)` string, so a dedicated
  server never touches them.

## 18. Migration of config keys

- Old keys are renamed with `ConfigMigrations`, never silently dropped.
- The first launch creates missing categories with defaults and logs one line per new key.
- A `/fuzziperipherals config` command prints the live values (with secrets redacted).
