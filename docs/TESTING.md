# Testing Strategy

The mod has four test layers. Each one catches a different class of bug; none replaces the others.

| Layer | Runs on | Catches |
|---|---|---|
| **Unit** | Plain JVM (Java 8 toolchain) | Adapter metadata, argument conversion, config, NBT, registries, docs |
| **Game test** | Real dedicated server + real CC computer | Registration, provider, proxy, turtle/pocket attach, world interaction |
| **Smoke** | Real dedicated server (and optionally client) | Mod loading, dependency strings, AT/mixin wiring, clean shutdown |
| **Self-test** | Real server, in-world, restores the area | Dig/place/protection, upgrades, recipes, integration paths |

---

## 1. Unit tests

### 1.1 Tooling

- JUnit 5 (the GTNH convention used by CCTweaks).
- Mockito 4.11 + `mockito-inline` for final Minecraft classes on Java 8.
- Tests live in `src/test/java/com/mrfuzzihead/fuzziperipherals/**`.
- `./gradlew test` must run on a Java 8 toolchain even when the Gradle daemon is Java 25.
- `./gradlew check` fails if zero tests ran (`verifyTestSuiteExecuted` pattern from CCTweaks).

### 1.2 What to test

| Area | Tests |
|---|---|
| Adapter discovery | `@ScriptCallable` scan, inherited methods, overrides, ignored methods, aliases |
| Method composition | Stable order, duplicate names, collision policy, empty adapters |
| Argument conversion | Every supported type; nullable vs primitive; wrong type; too few/too many args; 1-based `Index`; enum case-insensitivity |
| Return conversion | `nil`, booleans, numbers, strings, ItemStack, FluidStack, lists, maps, nested tables |
| `MethodResult` | Suspension path, task failure → `LuaException`, unrelated event ignored |
| Properties | Single/indexed get/set, callback properties, missing getter/setter |
| Metadata | Item/entity providers, merge order, null safety, unknown item |
| Docs | `getAdvancedMethodsData` shape, args/returns, source id, feature group |
| NEI docs | Resource path mapping, language fallback, page splitting/markup, provider order |
| Vanilla item metadata | Enchantments, enchanted books, fluid containers, burn time, ore dict, NBT fingerprint, tool/armor/sword/potion fields |
| Vanilla entity metadata | Item, painting, frame, bat, creeper, horse, living, pig, player, sheep, tameable, villager, witch, wolf, zombie and boss fields |
| EnderStorage | Frequency bounds, colour bitmask/name parsing and aliases |
| Item selector | `BlockItemSelectorTest` (material/hardness/render id, surface/entity placement, rotation metadata/no-op branches, activation client/sneak/empty/occupied/outside GUI flow, per-orientation icon lookup, slot selection cache and fallback), `SelectorOrientationTest` (12-direction metadata order, orthogonal basis matrices, yaw/pitch and surface placement, lookup rejection, tool rotation, local/world equations and side mapping for every orientation), `SelectorLayoutTest` (grid 0/1/2/3 thresholds, row-major slot boxes/centers/scales and 3D hit tests), `TileItemSelectorTest` (ghost-slot defensive copies/failure normalization, batched sync updates, selection box transforms, null/out-of-range/empty branches, event name/null-name/snapshot/failure handling, canonical `StackN` writes/clears, legacy `slotN` fallback, description packet/onDataPacket sync), `ItemSelectorAdapterTest` (six methods, boolean returns, full item metadata aliases, old/new input schema and precedence, atomic `setSlots` key/value/null rejection, attach/detach target guards, `slot_click` arguments), `ContainerItemSelectorTest` (left/right set/clear, creative middle-click/pick-block clone, blocked shift/drag/other modes, shared row-major coordinates, grid visibility, accessors and ghost-slot limits), `TileItemSelectorRendererTest` (orientation resolution, cached display entity, `RenderItem.renderInFrame` restoration on success/failure), `SelectorResourceTest` (16px front/side/bottom PNGs, localization keys, bundled tile docs/example), `ItemSelectorConfigTest` (enabled/crafting defaults and round-trip), `ItemSelectorModuleTest` (module gate combinations) |
| ComputerCraft metadata | Computer, turtle, disk and printout fields |
| Compass/sign reader | Facing, forward/up/down sign reads and disabled config |
| Config | Defaults, validation/clamping, category presence, config GUI coverage (every key appears) |
| Turtle registry | Range checks, duplicate ids, `canLoad`, missing CC |
| Pocket registry | Ids >= 7, duplicates, upgrade item round-trip |
| NBT | Every tile/item round-trips; unknown keys ignored; old keys migrated |
| Overlap detection | Each old mod id disables the right groups; `forceEnableOverlaps` |
| Blacklist | Class-name blacklist, `@Ignore`, marker field, IMC message, case sensitivity |
| Feature groups | Bare and architecture-qualified entries, package/class/method filtering |
| Method aliases | Alias expansion, collision detection and docs |
| Multiple returns | Array, collection and `IMultiReturn` result unpacking |
| Proxy merge | Target methods + adapter methods, collision modes, `equals`, `getType` |
| Rack | Module add/remove, invalid module rejection, wrapper dispatch, GUI container, NBT round-trip and capacity |
| Pocket container | Recipe install/add/dedup, contained peripheral creation, wrapper dispatch, namespaced NBT |
| Rate limiter | Per-second budget, reset on tick, shared between `say`/`tell` |
| Neural interface (N1-N5) | Baubles `brain`/`head` slot and no helmet fallback, bundled 16x16 dedicated brain slot icon resource check, namespaced NBT/tooltip/recipe/config gating; server-stopping lifecycle cleanup, config category/GUI presence, no-Baubles/no-Backhand isolation, recipe ore dictionary/crafting/no-NBT output; host identity/claim/duplicate/session reuse and unwear/death/logout/dimension/config-off cleanup; owner-only terminal/container/packet checks; glasses host selection (neural vs pocket/fixed), owner-only `acceptsUser`, copied-glasses denial, shared neural binding validation/feedback, held/offhand/worn-worn pairing, `neural` API/link status/capabilities and `neural_link_changed` event bounds |
| Neural modules (K0) | Exact namespaced module ID validation; registry registration/duplicate/invalid rejection and allowlist/denylist exact-ID precedence; bounded `fuzziperipherals_neural.modules` schema-1 storage (ordered slot cap, optional stack/data round-trip, malformed/duplicate/oversized/excess entry skipping or rejection without mutating valid entries, unknown newer schema inert/preserved, data prune on remove, persistence across item copy/drop/restart/recreation); module activation/list/get fixed-method typed handles, deterministic slot order, config/support gating and failed-activation cleanup; bounded data writes and dirty sync; stale-handle `LuaException` after removal/unwear/duplicate/owner change/config disable/dimension/death/logout/world unload/server stop; `neural.listModules`/`hasModule`/`getModule` adapter delegation, unknown/invalid IDs and `getCapabilities().modules=true`; K0 config defaults/round-trip and string-list normalization |
| Neural Control module (K1/K2) | `NeuralControlModuleTest` covers idempotent registration/config-disabled visibility, the K2 physical Neural Control Chip module stack requirement and activation through the K0 seam preserving stored ordering/NBT, allow/deny/live config toggling, implicit owner/wearer self authorization with no attach/lease/release method, unauthorized/inactive/invalid state rejection without side effects, `look` yaw normalization/pitch bounds/client sync, `launch` bounds/direction/velocity/upward fall reset, `swing` server broadcast plus owner-only S2C animation feedback, `use` duration/empty-hand/module-started item-use tracking plus S2C use/stop feedback, `walk` horizontal/range/magnitude/speed validation and nondestructive nudge, deterministic 20-tick action budget and cooldown (rejected calls consume nothing), updated K3 17-method metadata/strict argument coercion, lifecycle invalidation clearing counters and stopping only module-started matching item use; `NeuralConfigTest` covers the eight neural control defaults, ranges and round-trip values |
| Neural modules (K2) | `PhysicalNeuralModuleItemTest`, `NeuralModuleBayTest`, `PeripheralBayModuleTest`, `NeuralControlModuleTest` and `NeuralConfigTest` cover explicit item-to-module mapping (`neural_control_chip` -> `fuzziperipherals:neural_control`, `peripheral_bay` -> `fuzziperipherals:peripheral_bay`), size-1 items/creative tab/tooltips/bundled textures/recipes with fresh NBT-free outputs, owner-only GUI id 51 open/validation/routing and non-owner/wrong-slot rejection (K3 supersedes unowned right-click with claim/open), bounded module slots (default 5), atomic exact-stack install/remove/replacement, NBT preservation, duplicate/mismatch/oversized-stack/overflow/foreign/unregistered/malformed rejection, client/server slot sync, inventory transfer and persistence across copy/restart; bay hardware slots bounded by `rackSlots=3` (range 1-6), hardware acceptance via explicit `RackModules` providers and rejection of excluded/unregistered/oversized/foreign items, bay item NBT `fuzziperipherals_bay` schema-1 storage with hardware/tile NBT preservation across module removal/reinsertion, fixed `neural_peripheral_bay` adapter exposing `list`/`wrap` plus docs helper, 1-based index/type selection, per-computer attach dedup, typed wrapper forwarding, tile NBT save/load and active-only ticking, stale wrapper/module rejection after hardware removal/module removal/unwear/config disable/owner change/dimension/death/logout/world unload/server stop, and `rackSlots` config default/range/round-trip |
| Neural modules (K3) | `NeuralControlExpansionTest`, `MobNeuralSlotTest`, `MobNeuralHostEventsTest`, `NeuralHostManagerMobTest`, `NeuralMobTerminalServiceTest`, `NeuralAttachmentSyncMessageTest`, `MobNeuralInterfaceRendererTest` and `NeuralConfigTest`, plus updated 17-method metadata/docs/coercion checks in `NeuralControlModuleTest`, cover non-player eligibility/children, tamed/owned mob owner restriction, custom slot NBT round-trip/defensive copies, attach/claim/eject/death drops, held-hand interaction, Backhand duplicate entity-interact packet suppression and duplicate-event idempotence, head-renderer detection and head-box mapping/scaling for biped/quadruped/bird/creeper/spider/wolf/villager heads with live head rotation tracking, mob host activation/reuse/duplicate/cleanup state, connector owner/range/dimension/session/packet/GUI id 53 checks, client attachment sync codec/handler/cache safety, and mob host neural control module support and owner/host authorization, player and mob teleport destinations/range/load/world-height checks, creeper-host explode capability/gate/radius/mobGriefing behavior, skeleton/blaze/witch shoot dispatch and potency/pitch bounds, minecart propel capability/gate/bounds/0.1 scaling, `setTarget`/`setAttackTarget` name/relative-coordinate forms and range checks, `setMovementTarget` navigator path/rejection/cleanup, `setTurnAngle` normalization, `toggleJumping` toggling/restoration, read-only budget-free `isWalking`, transient `disableAI` task/look-helper suspension and restoration on `enableAI`/invalidation, shared advanced-action budget/cooldown with rejected calls consuming nothing, default-off config gates and clear host-capability errors, player-only `use` rejection on mob hosts, and K3 config key defaults/ranges/round-trip (`controlTeleportEnabled`, `controlExplodeEnabled`, `controlShootEnabled`, `controlPropelEnabled`, `controlTargetingEnabled`, `controlTeleportRange`, `controlShootMaxPotency`, `controlPropelMax`, `controlTargetRange`); `NeuralMobHostChecks` real-server game coverage exercises real item/entity serialization, attach/eject/death drops, child/tamed rules, host activation, neural control actions/gates, runtime restoration, connector terminal auth and duplicate protection; bundled `/fuzzip/examples/neural_control.lua` (all 17 methods/K3 action commands/default-off gate selftest) and `/fuzzip/examples/neural_mob.lua` (`K3_MOB_*` markers) packaging/examples are covered; `./gradlew check` passed 1,651 unit tests and `./gradlew gameTestServer` passed 2384/2384 checks |
| Neural modules (K4) | `NeuralControlWorldInteractionTest` and `NeuralConfigTest` cover K4 opt-out defaults (all five advanced gates plus `controlSwingAttackEnabled`/`controlUseWorldInteractionEnabled` default `true`), real player/mob swing ray-target selection, hit/invulnerability/reach filtering, PvP/owner/tamed exclusions, opt-out animation-only swing, real player `use` (immediate right-click, block `onItemUse`, charged-use finish at the item maximum, scheduled stop-using completion on `onServerTick`, opt-out animation-only, mob-host empty-hand false/unsupported rejection), and K4 config key presence/round-trip; `NeuralControlModuleChecks`/`NeuralMobHostChecks` add real-server K4 checks (player swing hit and opt-out, mob swing hit and opt-out, bow arrow spawn at the 20-tick charge cap, food-use finish, use opt-out); `./gradlew check` passed 1,661 unit tests and `./gradlew gameTestServer` passed 2390/2390 checks |
| Neural modules (K5a) | `NeuralControlDiggingAndMobUseTest` and `NeuralConfigTest` cover `dig(duration)`/`stopDigging()` duration/gate/target/unbreakable validation, reach-ray bounds, hardness-zero instant break with drops, hardness/tool speed/harvest progress over server ticks, tool durability, player vanilla `harvestBlock`, protection and adventure/no-edit denial without world mutation, opt-out and active-dig cleanup on stop/invalidation, same-target progress continuation and target-change reset, protection revocation/config disable mid-dig cleanup, arm-swing/break-stage broadcast and clear-stage -1 animation checks, bow below-minimum partial charge, plus mob `use` empty-hand false, unsupported item/non-`EntityLiving` host rejection, capability food consumption/healing, scheduled short food stop, bow arrow release on completion and partial charge, opt-out gate, pending-use invalidation and K5a config defaults/ranges/round-trip; `NeuralControlModuleTest`/metadata checks cover 19 fixed methods including `dig`/`stopDigging`; `NeuralControlModuleChecks`/`NeuralMobHostChecks` add real-server K5a checks (player hardness-zero dig break with TNT drop, stopDigging, protected dig denial without mutation, mob empty-hand/food/bow/unsupported/opt-out use, player/mob dig swing-animation state); bundled `neural_control.lua`/`neural_mob.lua` add `dig`/`stopDigging` commands and K5a notes; `./gradlew check` passed 1,680 unit tests and `./gradlew gameTestServer` passed 2399/2399 checks |
| Remote Neural Links (K7) | `NeuralLinkStorageTest`, `NeuralLinkModuleTest`, `NeuralLinkServiceTest`, `NeuralLinkActionMessageTest`, `NeuralLinkStateMessageTest`, `ClientNeuralLinkStateTest`, `NeuralConfigTest`, `PhysicalNeuralModuleItemTest` and `NeuralKeyHandlerTest` cover the physical `neural_link` item mapping/stack/creative tab/tooltip/texture/recipe/fresh NBT-free output, `neural_link` adapter registration/idempotence and only `getRole`/`getLinkCount` fixed methods on controller/endpoint contexts, config/owner/active-host/physical-module gating, schema-1 reciprocal storage round-trip/defensive copies/atomic duplicate-cap and invalid-name rejection/malformed and newer-schema inert preservation/data-size limit/name sanitization, physical-module read/write requirement, owner-only local pairing with range/foreign-owner/missing-module/inactive-target/full-capacity rejection and same-mob replacement, multi-host snapshot statuses and pagination data, unpair clearing both ends and closing sessions, remote terminal opening without connector or post-pair range limit, copied/mismatched record denial, invalidation on module removal/unwear/detach/unpair/endpoint removal/death/logout/dimension change/unload/config disable, `linkEnabled`/`linkMaxEndpoints`/`linkPairRange` defaults/ranges/round-trip, action/state packet codecs and handler validation, client snapshot state clear/update, keybind `L`/link-gate/worn requirements; debug connector opt-in gate tests cover `debugConnectorEnabled=false` default/round-trip/DEBUGGING label, disabled item creative-tab gating/interaction denial, held-connector/opener/session denial and live connector-session close while remote link sessions remain independent; `./gradlew check` passed 1,733 unit tests and `./gradlew gameTestServer` passed 2,451/2,451 checks |
| Neural modules (K5b) | `NeuralControlK5bTest` and `NeuralConfigTest` cover K5b opt-out defaults (`controlMovementControlEnabled`, `controlCombatControlEnabled`, `controlCapabilitiesEnabled`, `controlVitalsEnabled` all `true`; `controlVitalsMaxAmount=20.0`, `controlFollowMaxDistance=16.0`, `controlGuardMaxRadius=32.0`) and config round-trip; ungated budget-free queries (`getHealth`, `getPosition`, `getLook`, `getVelocity`, `getAttackTarget`, `getEquipment` full slot mapping, `getVehicle`, `isOnGround`, `isInWater`, `isBurning`, `isAlive`, `isAIEnabled`, non-living safe defaults); movement/steering (`stop`, `jump`, `lookAt`, `follow` name/id/distance/path, `guard` radius/relative anchor/path, `sneak`, `sprint`, `mount`, `dismount`, opt-out gates, runtime restore and invalidation cleanup plus follow/guard edge branches and gate checks); combat/vitals (`attack` reach/protection/id forms, `ignite`, `extinguish`, self-only capped `damage`/`heal`, gates and bounds); capability dispatch (`sit`, `love`, `endLove`, `setBaby`, `grow`, `shear`, `setAngry` wolf/pigman, `setPowered` creeper, `setPersistent` living/player, committed-state persistence, unsupported-host errors); and extended `shoot` (ghast/snow golem) plus `propel` (boat). `NeuralControlModuleTest`/metadata checks cover 54 fixed methods; `NeuralControlModuleChecks`/`NeuralMobHostChecks` add real-server K5b checks (player queries/movement/combat/vitals/opt-out, mob queries/movement/follow/guard/attack/ignite/extinguish/vitals/capabilities/opt-out, `isAIEnabled` disable/enable state, lethal self-damage death/interface drop, sheep shear/wool drop, creeper setPowered); bundled `neural_control.lua`/`neural_mob.lua` now expose all 54 methods, K5b commands and selftest cleanup; `./gradlew check` passed 1,692 unit tests and `./gradlew gameTestServer` passed 2416/2416 checks |

K0 validation: `./gradlew check` passed 1546 unit tests (coverage, checkstyle, spotless and docs
verification included); `./gradlew gameTestServer` passed 2226/2226 checks including real
dedicated-server module registration/listing/retrieval, unknown/absent module behavior, config-gated
visibility, stale-handle rejection after removal/unwear and the bundled
`/fuzzip/examples/neural_modules.lua` example marker. K0 manual validation is complete on computer
34.

K1 validation adds `NeuralControlModuleTest` unit coverage plus neural control defaults/range/round-trip checks in
`NeuralConfigTest`: `./gradlew check` passes **1568 unit tests** (coverage, checkstyle, spotless and
docs verification included). `./gradlew gameTestServer` passes **2277/2277 checks**, including 49 K1
checks in `NeuralControlModuleChecks`, real-server neural control
discovery/invocation/validation/cleanup/config gating and the bundled
`/fuzzip/examples/neural_control.lua` marker/packaging checks. K1 manual validation is complete on
computer 34 in [`MANUAL-TESTING.md`](MANUAL-TESTING.md).

K2 validation adds K2 unit coverage in `PhysicalNeuralModuleItemTest`, `NeuralModuleBayTest`,
`PeripheralBayModuleTest` and updated `NeuralControlModuleTest`/`NeuralConfigTest`: `./gradlew check` passes
**1585 unit tests** (coverage, checkstyle, spotless and docs verification included).
`./gradlew gameTestServer` passes **2344/2344 checks**, including dedicated-server coverage for
physical module items, module bay GUI/slots, physical neural control activation, Peripheral Bay hardware
storage/list/wrap/lifecycle cleanup and bundled `/fuzzip/examples/neural_control.lua`/`neural_bay.lua`
examples, and `./gradlew runServer25 -PsmokeTest` passes with `FUZZIPERIPHERALS_SMOKE_TEST_OK`. K2
manual validation is queued on computer 34 in
[`MANUAL-TESTING.md`](MANUAL-TESTING.md); the new bay example supports `status`, `selftest`, `list`,
`methods <selector>` and `call <selector> <method> [args...]` with `K2_PERIPHERAL_BAY_*` markers,
and `neural_control.lua` updates its missing hint for the physical Neural Control Chip item.

K3 validation adds `NeuralControlExpansionTest`, `MobNeuralSlotTest`, `MobNeuralHostEventsTest`,
`NeuralHostManagerMobTest`, `NeuralMobTerminalServiceTest`, `NeuralAttachmentSyncMessageTest` and
`MobNeuralInterfaceRendererTest` unit coverage plus K3 config defaults/ranges/round-trip in
`NeuralConfigTest`, updated neural control metadata/docs/coercion coverage in `NeuralControlModuleTest` (17 methods at K3, 19
with K5a), and updated game-test checks for the neural control handle. Bundled
`/fuzzip/examples/neural_control.lua` now reports all 17 methods and adds K3 action commands plus
invalid-argument/default-off gate selftest cases while preserving `K1_NEURAL_CONTROL_*` markers and the
physical Neural Control Chip missing hint; new `/fuzzip/examples/neural_mob.lua` supports `status`
(verifying `neural.getCapabilities().host == "mob"` and listing the fixed neural control methods),
`selftest`, `capabilities`, `methods`, and all safe/config-gated action commands with
`K3_MOB_STATUS_OK`/`K3_MOB_SELFTEST_OK`/`K3_MOB_ACTION_OK ...`/`K3_MOB_MISSING` markers. K3 manual
validation is queued on computer 34 in [`MANUAL-TESTING.md`](MANUAL-TESTING.md). K3 automated
verification passed: `./gradlew check` green (1,651 unit tests, coverage, checkstyle, spotless, docs
verification), `./gradlew gameTestServer` green at 2384/2384 checks (including `NeuralMobHostChecks`),
and `./gradlew runServer25 -PsmokeTest` green with `FUZZIPERIPHERALS_SMOKE_TEST_OK`.

Item selector validation adds 60 unit tests across the selector test classes (74 selector tests
including config, resource and module gating): `./gradlew check` passes **1,793 unit tests**
(coverage, checkstyle, spotless and docs verification included), `./gradlew gameTestServer` passes
**2533/2533 checks** with the selector enabled (including real-server placement/rotation, world
hit/event behavior, NBT/legacy NBT, container routing, no display drops and gated recipe checks), and
`./gradlew runServer25 -PsmokeTest` passes with `FUZZIPERIPHERALS_SMOKE_TEST_OK` and the selector
block loaded. Manual validation is complete on computer 55 in
[`MANUAL-TESTING.md`](MANUAL-TESTING.md).

Postea migration validation adds 69 unit tests (mapping matrix, NBT/payload coverage and edge fixtures,
upgrade IDs, resolver/collision gating, target helpers, real Postea transformer execution,
config/module isolation): `./gradlew check` passes **1,863 unit tests** (coverage, checkstyle,
spotless and docs verification included; unit line coverage is 100% for `LegacyMappingTable`,
`LegacyNbt`, `LegacyStacks`, `LegacyUpgradeNbt`, `LegacyUpgradeTransformer` and `LegacySource`,
96% for `LegacyRuntimeContext`, and 99% for `LegacyUpgradeIds`). `./gradlew gameTestServer` passes
**2746/2746 checks** with Postea 1.4.0 present and **2535/2535 checks** with `-PwithoutPostea`.
`./gradlew runServer25 -PsmokeTest` passes both with Postea present and with `-PwithoutPostea`
(`FUZZIPERIPHERALS_SMOKE_TEST_OK`). Manual copied-old-mod-world validation remains queued in
[`MANUAL-TESTING.md`](MANUAL-TESTING.md) and [MIGRATION.md](MIGRATION.md).

### 1.3 Headless traps (learned from CCTweaks)

- `net.minecraft.init.Items` / `Blocks` are **not** bootstrapped in a plain JUnit JVM. Construct
  items directly (`new Item()`, `new ItemFood(...)`, `new ItemBow()`) or assert only
  constructor-set fields.
- `World.isRemote` is a **field**, not a method. Stub it by assignment; `when(world.isRemote)`
  silently becomes `when(false)`.
- Mockito forbids nested stubbing. Build and stub helper mocks before passing them to
  `when(...).thenReturn(...)`.
- `GuiScreen`'s static initialiser needs LWJGL. Test config GUI wiring by class literal/reflection,
  not by constructing the screen.
- Cobalt/Lua tests need CC's Lua compiler on the classpath; keep them in a separate test class and
  skip if CC is absent.

### 1.4 Coverage

- Target: **70% line / 55% branch** for core/adapter/config, lower for client/integration.
- Do not chase coverage in generated data classes, registries with no logic, or client rendering.
- The game test writes its own JaCoCo report if the GTNH convention supports it.

---

## 2. Game tests

A separate, non-shipped test mod under `src/gameTest/java` (or an `addon.gradle` source set).
It boots a real dedicated server, creates a real ComputerCraft computer, and runs Lua against the
peripheral.

### 2.1 Harness

- `@Mod` test entry point; only on the game-test classpath (`-PgameTest` / `gameTestServer`).
- Creates a flat test world or uses a scratch area near spawn; restores it afterwards.
- Uses a real `Computer`/`ServerComputer` or a real turtle item with `ITurtleAccess`.
- Asserts on Lua return values, not on Java internals.
- Exits with a non-zero status on the first failed assertion.
- Logs `FUZZIPERIPHERALS_GAMETEST_OK` on success.

### 2.2 Coverage matrix

| Feature | Assertions |
|---|---|
| Block/item registration | Every block/item exists, has a registry name, creative tab entry, recipe if enabled |
| Provider | A placed block returns the expected `getType()`; a non-peripheral returns `nil` |
| Lua dispatch | A startup script calls `peripheral.wrap`, async adapter methods and `MethodResult` suspension through Cobalt |
| Proxy | Place proxy next to a chest; `inventory` methods still work; adapter method present; `getProxyInfo()` correct; break/place target refreshes |
| Sensor | Spawn a mob/player; `getEntityIds("mob")`, `getEntityData`, `getPlayers`, `sonicScan`; range clamp; own block excluded |
| Chat box | `say` reaches a fake player; range clamp; rate limit raises; event fires |
| Item selector | Supported feature (enabled by default): `ItemSelectorChecks` covers registration/config gating, tile registration and non-`IInventory` safety, 12-direction surface/entity placement, tool rotation, item-table metadata and old/new input aliases, all six Lua methods including boolean returns and grid 1/2/3 sizing, world slot hit detection for top and wall faces, sneak/empty/outside click behavior, two-argument `slot_click` payload, canonical `StackN` and legacy `slotN` NBT round-trip/entity loading, `FuzziGuiHandler` container routing, block-only break drops with no display stacks, and recipe gating; `RecipeChecks` covers the gated iron/glass-pane/redstone `IGI / GSG / IGI` recipe |
| Player interface | Permission card required; `getPlayerInv` returns a Lua object; `player_on`/`player_off` |
| Interactive sorter | Push/pull against a real chest; buffer slot |
| Teleporter | Link two teleporters; turtle teleports; fuel cost; obstructed destination refuses |
| Tool manipulator | Dig stone with a pickaxe; drops into turtle; protection denies; bucket fill/pour; `use(duration)` waits |
| Computer upgrade | Normal computer → advanced in place; ID/label preserved; turtle with 7 gold; rollback on failure |
| Turtle upgrades | Each upgrade attaches the expected peripheral type and methods; id round-trip |
| Pocket upgrades | `equipBack`/`unequipBack`; peripheral attach; NBT round-trip |
| Rack | Add/remove modules; `list`/`wrap`; NBT reload |
| Generic `machine` | Furnace/brewing claimed by our provider (and once through a proxy); `isRunning`, `getProgress`, `getBurnTime`; missing methods omitted |
| Generic split | `inventory`/`fluid_storage`/`energy_storage` keep their exact CC method sets; addon extras appear through the provider or decorator composite, and through a proxy where one is used |
| Docs | `getAdvancedMethodsData` matches `getMethodNames`; `/fuzzip/docs` script parses |
| Integrations | Per-mod game checks for AE2, IC2, Railcraft, Thaumcraft, Forestry, Binnie, BuildCraft, CoFH/TE/TD and Baubles. A cross-module matrix asserts every optional module is either loaded with a representative adapter or recorded as disabled when its mod is absent. Tests compile against optional APIs but skip cleanly when runtime mods are absent. |
| Postea migration | Load a copied world with old blocks/items; assert mappings, metadata and NBT; assert unmapped blocks are left alone. Automated `PosteaMigrationChecks` runs with Postea present and absent (`-PwithoutPostea`), verifies registrations through Postea, executes the registered tile transformer and stamped versioned transformer, and covers unit NBT/payload fixtures and config/source gating. |
| Neural interface (N1-N5) | Real dedicated-server `NeuralComputer` registration/keepAlive/lifecycle, hotkey terminal open/close flow, real glasses + neural binding via held/offhand and worn/worn-to-worn paths, linked `glasses` HUD/surfaces and snapshot delivery, `neural_link_changed` bind/unbind args, copied glasses/neural denial, unwear/death/dimension/config-off cleanup, standalone fixed-host regression, extended selftest neural checks (module/adapter/item/`BindableItem`/packaged examples), neural recipe checks, and no-Baubles/no-Backhand environment |
| Neural modules (K0) | Real dedicated-server neural module activation/listing/retrieval through the `neural` global, deterministic slot order, unknown/absent module false/nil behavior, config allow/deny visibility gating, stale-handle rejection after removal/unwear, bounded data persistence and the `/fuzzip/examples/neural_modules.lua` `K0_NEURAL_MODULES_OK` marker |
| Neural Control module (K1/K2) | Real dedicated-server `fuzziperipherals:neural_control` activation/listing/retrieval through `neural` with an installed Neural Control Chip item, enabled/allowed config gating and absent behavior when no item is installed or disabled, implicit owner/wearer safe-action invocation and validation rejection, action budget/cooldown, deterministic invalidation/stale-handle cleanup, and the bundled `/fuzzip/examples/neural_control.lua` `K1_NEURAL_CONTROL_SELFTEST_OK`/`K1_NEURAL_CONTROL_MISSING` behavior |
| Neural modules (K2) | Real dedicated-server physical `neural_control_chip`/`peripheral_bay` item registration, recipes with fresh NBT-free outputs, owner-only Neural Module Bay GUI open/validation and module/bay slot persistence, physical Neural Control Chip requirement under `controlEnabled` gating, Peripheral Bay accepted/excluded hardware storage with hardware/tile NBT preservation across bay removal/reinsertion, fixed `neural_peripheral_bay` `list`/`wrap` selection/attach dedup/stale wrapper and lifecycle cleanup, and bundled `/fuzzip/examples/neural_control.lua`/`neural_bay.lua` markers and packaging (final counts recorded by the lead) |
| Neural modules (K3) | Real dedicated-server `NeuralMobHostChecks` coverage for real item/entity NBT serialization/reload, survival attach/eject/death drops, child and tamed-wolf owner rules, real mob host activation with Neural Control Chip, neural control fixed methods (17 at K3, 19 with K5a), safe and config-gated actions, runtime AI/navigation/target/jump restoration, duplicate identity protection, debug-connector terminal GUI/session auth and cleanup; `NeuralControlModuleChecks`/`NeuralModuleBayChecks`/`LuaGameChecks` cover neural control handles and bundled `/fuzzip/examples/neural_control.lua`/`neural_mob.lua` packaging/loading (2384/2384 checks at K3) |
| Neural modules (K5a) | Real dedicated-server `NeuralControlModuleChecks`/`NeuralMobHostChecks` coverage for K5a: player `dig` breaking a hardness-zero TNT block with drop spawn, `stopDigging`, protected dig denial without block mutation, player/mob dig swing-animation state, and mob `use` empty-hand/food/bow/unsupported/opt-out capability behavior; bundled Lua examples load with `dig`/`stopDigging` commands (2399/2399 checks at K5a) |
| Remote Neural Links (K7) | Real dedicated-server `NeuralLinkChecks` coverage: physical `neural_link` item/module mapping/registration and NBT install, worn controller plus attached pig hosts activating with physical modules, owner-only nearby pairing with reciprocal controller/endpoint records and READY snapshots, nearby candidate filtering, second-host multi-link listing, foreign-player pair/open/packet denial, GUI id 54 owner container and non-owner rejection, far-away remote mob terminal open without connector or range limit (GUI id 53 container/packet auth/active owner), unpair cleanup and reciprocal endpoint clearing, remote container/session close, config opt-out closing sessions and denying access plus re-enable recovery, endpoint interface ejection and owner unwear closing sessions; real-server `NeuralMobHostChecks` additionally cover the debug connector opt-in gate disabling the opener and closing a live connector session; `./gradlew gameTestServer` passed 2,451/2,451 checks |
| Neural modules (K5b) | Real dedicated-server `NeuralControlModuleChecks`/`NeuralMobHostChecks` coverage for K5b: player queries/movement/combat/vitals/capability opt-out, mob queries/movement/follow/guard/attack/ignite/extinguish/vitals/capabilities/opt-out, real `isAIEnabled` disable/enable transitions, lethal self-damage death/interface-drop lifecycle, sheep shear/wool drop and creeper powered state; bundled Lua examples report 54 fixed methods with K5b commands/selftests (2416/2416 checks passed) |

### 2.3 Lua script validation

Port the idea from PPP/CCTweaks: compile every bundled Lua file with CC's compiler and
cross-check every method called against the Java `getMethodNames()`. This catches renames in docs
and examples.

---

## 3. Smoke tests

- `./gradlew runServer25 -PsmokeTest` boots a real dedicated server and exits after FML logs
  `Done`, printing `FUZZIPERIPHERALS_SMOKE_TEST_OK`.
- Assertions on `run/server/logs/latest.log`:
  - mod loaded,
  - no `ERROR`/exception from FuzziPeripherals,
  - no mod-sorting/dependency failures,
  - optional modules skipped with a log line, not a crash,
  - clean shutdown.
- A client smoke test (Xvfb on Linux) checks the config GUI and a TESR render; non-blocking at
  first.
- CI runs the server smoke on every PR; the client smoke can be nightly.
- N5 release hardening expects `./gradlew runServer25 -PsmokeTest` to print
  `FUZZIPERIPHERALS_SMOKE_TEST_OK`, with bundled `/fuzzip/examples/neural.lua` and
  `neural_glasses.lua` mounted, selftest clean, and clean server stop/restart cleanup (no stale host
  or terminal).

---

## 4. In-world self-test

`/fuzziperipherals selftest` runs on a live server, near spawn, and restores the area. It is the
only automated coverage for some world-facing code.

Checks:

- A scratch computer + proxy + chest: `inventory` methods still work; adapter method present.
- Sensor: spawn a mob, scan, get data, remove it.
- Tool Manipulator: dig a stone block, collect the drop, deny a protected block, deny bedrock.
- Bucket: fill from water, pour onto the clicked side, refuse a non-fluid block.
- Computer upgrade: apply in place, verify family/ID, refuse a second application.
- Turtle upgrade: create a turtle, install the upgrade, call the peripheral, remove it.
- Teleporter: link two pads, teleport a turtle, check fuel, obstruct the destination and refuse.
- Every registered peripheral: `getMethodNames()` non-empty, docs table matches, no duplicate
  names.
- Every integration module: report loaded/skipped; if loaded, call a safe read-only method.
- Neural interface (N5): module/adapter/item/`BindableItem` checks, packaged example scripts, and
  neural recipe checks.

Output: one `FUZZIPERIPHERALS-SELFTEST PASS|FAIL <name>` line per check plus a
`RESULT n passed, m failed` summary. The smoke script fails on any `FAIL` or a missing `RESULT`.

---

## 4.1 Postea migration tests

Postea 1.4.0 is optional: the automated checks live in the normal unit/game layers and pass both
with Postea on the development classpath and with `-PwithoutPostea`:

- Unit coverage (`compat/postea/*Test`): `LegacyMappingTableTest` (every block/item row, meta and
explicit unmapped-drops decision), `LegacyNbtTest` (named/numeric/extended legacy stacks,
selector, ticket machine, player interface, teleporter T1/T2, ME Bridge, bare tiles, peripheral
rack modules/cards, malformed/unresolved preservation, T2/repeater/container item payloads),
`LegacyUpgradeIdsTest` (all turtle/pocket ids, source/unavailable/occupied filters),
`LegacyUpgradeNbtTest` (turtle TE/item, pocket item/container list, unknown preservation),
`LegacyRuntimeContextTest` (resolvers, collision ambiguity, rack module map, ComputerCraft ids),
`PosteaMigrationConfigTest` (category keys/no `keepUnmapped` toggle round-trip),
`PosteaCompatModuleTest` (module gating/status and Postea class-reference isolation),
`LegacyNbtCoverageTest` (every branch of nil/empty/malformed/edge legacy NBT and item payloads),
`PosteaCompatReportTest`, `PosteaTargetHelpersTest` (all target switch branches), and
`LegacyUpgradeTransformerPosteaTest` (real Postea versioned transformer run when Postea is on the
test runtime; skipped under `-PwithoutPostea`).
- Dedicated-server `gameTestServer`: `PosteaMigrationChecks` checks module state with/without
Postea, every mapping/registration count through Postea's registries, the registered
`openperipheral_selector` tile transformer's returned `BlockInfo` and converted TE NBT, the real
`VersionedReplacementManager`/`CustomDataReplacementManager` execution of turtle/pocket string and
numeric id rewrites, stamps, idempotence and newer-version atomic failure, and placement of
migrated T2 teleporter/rack item snapshots. With Postea absent it asserts the module and mappings
stay inactive.
- Commands:
```bash
./gradlew check
./gradlew gameTestServer
./gradlew runServer25 -PsmokeTest
# Postea-absent runtime checks:
./gradlew check -PwithoutPostea
./gradlew gameTestServer -PwithoutPostea
./gradlew runServer25 -PsmokeTest -PwithoutPostea
```

Still requires a real copied old-mod world (not shipped; see section 4.1 in
[MIGRATION.md](MIGRATION.md#4-manual-validation-on-a-copied-world) and the Postea queue in
[MANUAL-TESTING.md](MANUAL-TESTING.md)):

1. Prepare a fixture world with the old mods and one of every mappable block/item, including
   NBT-bearing racks/teleporters/permissions/selector/container/ticket machine, plus deliberately
   unmapped content.
2. Run with the old mods replaced by FuzziPeripherals + Postea 1.4.0.
3. Assert mapped blocks/items are the targets, metadata/NBT survived, unmapped content was not
   converted/deleted, expected unsupported-container warnings appear, and the world reloads and
   `/fuzziperipherals selftest` passes.
4. Keep a copy of the fixture world outside the repo; do not ship old mods or worlds.

## 5. CI

| Job | Command | Required |
|---|---|---|
| Build + unit tests | `./gradlew build` | yes |
| Coverage | `./gradlew jacocoTestReport` | yes (report only) |
| Generated reference | `./gradlew verifyDocs` | yes |
| Game tests | `./gradlew gameTestServer` | yes |
| Server smoke | `./gradlew runServer25 -PsmokeTest` | yes |
| Removal test | boot with CCTweaks/OP/OPA/OPI/P++ removed; assert only documented deferred features are absent | yes (Phase 7) |
| Client smoke | `xvfb-run ./gradlew runClient25 -PsmokeTest` | non-blocking initially |
| Spotless/Checkstyle | part of `build` | yes |
| SpotBugs (optional) | `./gradlew spotbugsMain` | non-blocking |

Matrix: Java 17 and 25 for the Gradle daemon; the mod targets Java 8 bytecode. CC 3.x requires
lwjgl3ify at runtime, so the run tasks must use the `*25` variants.

---

## 6. Definition of done for a feature

A feature is done when:

- [ ] It has a unit test for its argument/return contract.
- [ ] `./gradlew generateDocs` has been run and the changed `docs/reference` pages are committed.
- [ ] Every `@ScriptCallable` and `@Arg` has a non-empty description.
- [ ] It has a game test if it touches a world, tile, turtle or pocket.
- [ ] It has a `/fuzzip/docs` entry and (if user-facing) an example.
- [ ] It has a config flag and a lang key.
- [ ] It handles disable/mod-absent/protected paths without crashing.
- [ ] It appears in `/fuzziperipherals modules` / `/fuzziperipherals compat`.
- [ ] It has no client class on the dedicated-server path.
- [ ] It passes the smoke boot and self-test.

---

## 7. Test data and fixtures

- A `TestFixtures` helper for building ItemStacks without `Items.*`.
- A `StubTurtleAccess` implementing `ITurtleAccess` with an `InventoryBasic`.
- A `StubComputerAccess` implementing `IComputerAccess` with an event queue.
- A `RecordingLuaContext` implementing `ILuaContext` that completes main-thread tasks
  synchronously in tests.
- A `MockAdapter` with annotated methods for engine tests.
- A `TestWorld`/scratch-area helper for game tests (flat world, spawn chunks, restore).

Keep fixtures in `src/test/java` and `src/gameTest/java`; never in the shipped jar.
