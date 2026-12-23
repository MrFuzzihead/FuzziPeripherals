# Feature Matrix — Port / Rework / Merge / Defer / Drop

Every feature from the five source mods, with a target decision. The **Decision** column is the
contract; if a row changes, update [PLAN.md](PLAN.md#12-decision-log) as well.

Legend: ✅ landed · 🚧 in progress · ⏳ planned · ⏸ deferred · 🔬 spike needed · ❌ dropped · ♻️ rework

Priority: **P0** foundation / first playable · **P1** core content · **P2** polish / niche ·
**P3** experimental / later.

> **"Port" means port the behaviour/contract, not copy the file.** The project policy is
> pseudo-cleanroom reimplementation for every source mod, MIT or not. MIT code may be read as a
> reference; a verbatim copy needs its copyright header and a `NOTICE` line. Peripherals++ code is
> never copied.

---

## A. Engine and tooling

| Feature | Source | Decision | Target | Priority | Notes |
|---|---|---|---|---|---|
| Annotation-based adapter engine | OpenPeripheral | ♻️ Rework | `core/adapter` | P0 | Keep OP annotation names (`@ScriptCallable`, `@Arg`, `@Optionals`, `@ReturnType`, `@Env`, `@Asynchronous`, `@PeripheralTypeId`, `@FeatureGroup`) for mechanical porting; drop OpenModsLib. |
| Method composition / indexed method map | OpenPeripheral | ♻️ Rework | `MethodComposer`, `IndexedMethodMap` | P0 | Stable order, cached `getMethodNames`, collision detection, aliases and multiple-return unpacking. |
| Type converters (in/out) | OpenPeripheral | ♻️ Rework | `core/converter` | P0 | ItemStack, FluidStack, FluidTankInfo, UUID, enum, list/set/map, array, GameProfile; nullable handling + recursion guard. Struct/callable converters remain deferred. |
| Method aliases and multiple returns | OpenPeripheral | ✅ Port | `@Alias`, `@MultipleReturn`, `IMultiReturn` | P1 | Additional Lua names and collection/array multi-value results. |
| Properties (single/indexed) | OpenPeripheral | ✅ Port | `@Property`, `@IndexedProperty`, callback properties | P2 | Field-backed and callback get/set accessors, listener notifications, and inline `@ScriptObject` property/method wrapping. Not used by current adapters. |
| Item/entity metadata registry | OpenPeripheral | ✅ Core | `core/meta` | P1 | Registry, OPCore-compatible base keys and the vanilla item and entity provider catalogues landed. |
| Tile entity blacklist | OpenPeripheral | ✅ Port | `AdapterBlacklist` | P1 | Config, `@Ignore`, marker field and IMC `ignoreTileEntity` support. |
| Feature groups | OpenPeripheral | ✅ Port | `@FeatureGroup`, `FeatureGroups` | P2 | Package/class/method groups and a config blacklist for the ComputerCraft architecture. |
| `getAdvancedMethodsData()` | OpenPeripheral | Port | every peripheral | P0 | Method metadata for docs/NEI. |
| `/fuzzip/docs` program | OpenPeripheral | Port | `assets/fuzziperipherals/lua/docs` | P1 | Rename from `docs`; keep OP output shape. |
| `/fuzzip/multiperipheral` | OpenPeripheral | Port | bundled Lua | P1 | Merge peripherals behind one object. |
| `/fuzzip/examples/*.lua` | PPP (`/ppp`) | ♻️ Rework | bundled Lua | P2 | One example per peripheral type. |
| `/op_dump` | OpenPeripheral | ♻️ Rework | `/fuzziperipherals dump` | P2 | Adapter/peripheral state dump; confine output to the MC directory. |
| Module registry (phased init) | CCTweaks | Port | `bootstrap/ModuleRegistry` | P0 | `IModule` preInit/init/postInit/serverStarting; duplicate-safe; snapshot per phase. |
| Config GUI | CCTweaks | ♻️ Rework | `client/gui/ConfigFactory` | P1 | Forge `@Mod(guiFactory=...)`; categories; restart flags. |
| Config migration | OpenPeripheral-Integration | ♻️ Rework | `ConfigMigrations` | P2 | Rename keys without losing settings. |
| In-game self-test | CCTweaks | ♻️ Rework | `/fuzziperipherals selftest` | P1 | In-world checks, restore area, PASS/FAIL lines. |
| NEI documentation | CCTweaks | ✅ Port | `client/nei/doc` | P3 | Resource and language-key description pages registered as NEI usage/recipe handlers. |
| Separate API jar | OpenPeripheral | Defer | `fuzziperipherals-api` | P3 | Same jar first; split only when a third-party mod needs it. |
| Postea migration module | Postea (external) | ✅ Port | `compat/postea` | P2 | Optional Postea 1.4.0 module gates block/TE/item mappings, tile/item NBT transformers, and stamped turtle/pocket upgrade-id rewrites; source-loaded and target-missing groups are skipped, unmappable content is preserved and logged. See [MIGRATION.md](MIGRATION.md). |
| Generic peripheral split | CC / addon | ♻️ Rework | see [GENERIC-PERIPHERALS.md](GENERIC-PERIPHERALS.md) | P0 | Keep CC-native `inventory`/`fluid_storage`/`energy_storage`; addon owns `machine`, `sensor`, vanilla adapters, proxy. |
| CC upstream API proposals | CC / addon | ♻️ Rework | see [CC-UPSTREAM.md](CC-UPSTREAM.md) | P0 | ✅ **Landed in CC** (`feature/addon-peripheral-api`): merge primitive, decorator chain, provider ordering, energy adapter registration, `AttachedComputerSet`/`NotAttachedException`/`getAdditionalTypes`/`getPeripheralAt`. Helper methods stay add-on only. Status table in §10. |
| OpenComputers path | OpenPeripheral | Drop | — | — | Out of scope. |
| `@ExposeInterface` dynamic proxies | OpenPeripheral | Drop | — | — | Implement `IPeripheral` directly; revisit only if a real need appears. |
| Mixins | PPP / CCTweaks | Drop (for now) | — | — | One AT for Tool Host; add mixins only for a concrete gap. |

## B. Generic peripherals and adapters

| Feature | Source | Decision | Target | Priority | Notes |
|---|---|---|---|---|---|
| Peripheral provider | OpenPeripheral | ♻️ Rework | `FuzziPeripheralProvider` | P0 | Registered from **`preInit`**, so it is consulted before CC's generic modules; claims only tiles it has an adapter for. |
| Composite peripheral | OpenPeripheral | ♻️ Rework | CC's `api.peripheral.generic.GenericCombinedPeripheral` | P0 | **Do not reimplement.** CC publishes the merge primitive: target forwarding, every module's type, attach/detach fan-out, duplicate-method rejection and an `equals` that moves with the method set. Our adapter engine only decides *which* methods to add. |
| Legacy type aliases | PPP / OP Addons | ♻️ Rework | `IMultiTypePeripheral.getTypes()` | P1 | Primary `snake_case` + old camelCase/OP names; keeps old Lua programs working. |
| Peripheral Proxy block | OpenPeripheral-Addons | ❌ Close | — | — | Closed by design. The provider/decorator covers local composition and CC's full-block wired modem covers remote access. Revisit only for a concrete per-block opt-in or provider/decorator conflict. |
| Peripheral Rack / Container | PPP | ✅ Port | `peripheral_rack` | P2 | N modules; `list`, `wrap`; GUI, NBT persistence, no static tile hacks. |
| Inventory adapter (extra methods) | OpenPeripheral | ✅ Rework | composite | P1 | Native `inventory` stays primary; adds search, sorting, slot helpers and world pull/push. |
| Fluid adapter (extra methods) | OpenPeripheral | ♻️ Rework | composite | P1 | Do not replace CC `fluid_storage`; merge CC's module and add tank/compare/fill helpers. Not proposed to CC. |
| Energy adapter (extra methods) | OpenPeripheral / CoFH / IC2 | ♻️ Rework | composite | P1 | CC has `energy_storage` for CoFH RF only; add side-aware/per-tick RF extras and the IC2 EU storage, sink, source and conductor methods. EU tiles are unclaimed by CC, so a plain `energy_storage` from our provider is enough. MJ remains deferred. |
| Machine adapter | OpenPeripheral-Integration | ♻️ Rework | `machine` methods | P1 | Generic `isRunning`, `getProgress`, `getOwner`, side config. |
| World inventory adapter | OpenPeripheral-Integration | ✅ Port | `world_inventory` | P2 | `pullItem`/`pushItem` on the native inventory peripheral for adjacent inventories. |
| Item metadata | OpenPeripheral-Integration | Port | `core/meta/item` | P1 | Enchantments, ore dict, burn time, fluid container, tool/armor/sword. |
| Entity metadata | OpenPeripheral-Integration | Port | `core/meta/entity` | P1 | Living, player, item, frame, painting, villager, horse, etc. |
| Block scanner | OpenPeripheral-Addons sensor | ♻️ Rework | `sensor.scan` | P1 | Sonic scan with type/colour. |
| Redstone I/O | CC / vanilla | Defer | `redstone_io` | P3 | CC has redstone relay; only add if a clearer API is needed. |
| Energy/RF bridge | CC / CoFH | Defer | `energy_storage` proxy | P2 | CC's RF integration is native; add adapters, not a new type. |

## C. Specific blocks and peripherals

| Feature | Source | Decision | Target type | Priority | Notes |
|---|---|---|---|---|---|
| Sensor block | OpenPeripheral-Addons | Port | `sensor` | P0 | Entities, players, blocks, sonic scan, metadata. |
| Sensor turtle upgrade | OpenPeripheral-Addons | Port | `sensor` (turtle) | P0 | Same adapter, turtle position/range. |
| Player sensor block | PPP | Merge into `sensor` | `sensor` | P1 | `getPlayers` / `getNearbyPlayers` aliases; nearest-first. |
| Player sensor turtle | PPP | Merge into `sensor` | `sensor` (turtle) | P1 | — |
| Enhanced Chat Box | PPP / CC | ❌ Drop separate block | `chatbox` (CC) | P1 | CC 3.4 already has say/tell, range, label and chat/command/death events. Upstream only the missing policy: rate limit, event read range, unlimitedY, logCoords, persistent label/range. |
| Chat Box turtle | PPP | ❌ Drop | `chatbox` (CC) | P2 | CC already has the chat-box turtle upgrade. |
| AI Chat Box | PPP | 🧪 helper shipped | `/fuzzip/localai` | P3 | No block yet; optional Lua helper talks to a self-hosted OpenAI-compatible/Ollama endpoint. No Cleverbot or default cloud provider. |
| Speaker (TTS) | PPP | ✅ Native CC | `cc.audio.tts` + FuzziTTS | P3 | No custom speaker block or helper; CC 3.5 ships `cc.audio.tts`, and FuzziTTS implements its `/say` contract. |
| TTS Speaker turtle | PPP | ❌ Drop | CC native speaker | P3 | No custom TTS turtle; use CC's speaker turtle with `cc.audio.tts` and FuzziTTS. |
| Iron Note Block | PPP | ✅ Vanilla adapter | `note_block` (`TileEntityNote`) | P1 | Stateful note/instrument methods on the vanilla block; no new iron block. CC speaker keeps the arbitrary-sound API. |
| Note Block turtle | PPP | ❌ Drop | CC `speaker` turtle | P2 | CC already has a speaker turtle; no separate note-block turtle is needed. |
| Time Sensor | PPP | ❌ Drop (redundant) | — | — | Base ComputerCraft already provides `os.time`, `os.day`, `os.date`, `os.epoch` and timers. No separate block. |
| Environment Scanner | PPP | ♻️ Rework | `environment_sensor` | P1 | Separate block, not merged into `sensor`; biome/weather/light/dimension/moon/sleep. |
| Environment turtle | PPP | Port | `environment_sensor` (turtle, id 410) | P2 | Same adapter as the block. |
| Item Selector | OpenPeripheral-Addons | ✅ Port | `item_selector` | P1 | Nine ghost display slots with custom renderer/TESR, GUI, 12-direction orientation, full item-table metadata, boolean-returning Lua methods and two-argument `slot_click`. Enabled by default (`item_selector.enabled=true`, `crafting=true`) with the iron/glass-pane/redstone `IGI / GSG / IGI` recipe. Legacy alias `openperipheral_selector`; NBT reads `StackN`/`slotN` and writes canonical `StackN`. Old world/block/TE/item-stack payloads are migrated by the optional Postea module (`compat/postea`). |
| Interactive Sorter | PPP | ❌ Drop | — | — | Duplicates native CC inventory transfer and our generic `transfer` adapter; not worth a legacy block. |
| Player Interface / PIM | PPP + Addons | Merge | `player_interface` | P1 | Combined remote/local block: permission-card slots, main/equipment/ender/Baubles scopes, side transfer and `player_on`/`player_off`. |
| Resupply Station | PPP | ❌ Drop | — | — | Redundant with a chest/native inventory; unlimited remote pulling is balance-sensitive. |
| Turtle Teleporter | PPP | ♻️ Rework | `teleporter` | P1 | One anchor + link upgrade, dedicated warp linker, named 1-based links, cost preview, cooldown, safe arrival and fuel refund. |
| RF Charger | PPP | ⏸ Deferred | `rf_charger` | P2 | Redundant for normal charging because CC's RF refuel handler drains RF battery items; only passive adjacent charging would be added. |
| ME Bridge | PPP | ✅ Port | `me_bridge` | P2 | AE2 network: item lists/details, retrieval, crafting, energy, cells and CPUs. |
| Bee Analyzer | PPP | Port | `bee_analyzer` | P2 | Forestry. |
| Tree Analyzer | PPP | Port | `tree_analyzer` | P2 | Forestry. |
| Butterfly Analyzer | PPP | Port | `butterfly_analyzer` | P2 | Forestry. |
| Peripheral Container | PPP | ✅ Port | `peripheral_rack` | P2 | Better NBT/ownership; no static caches. |
| Debug Block | CCTweaks | Port | `debug_peripheral` | P1 | Behind `debug` flag. |
| Computer Upgrade item | CCTweaks | ♻️ Rework | `computer_upgrade` | P0 | In-place normal → advanced; turtle 7 gold; pocket recipes; preserves ID/label/fuel/upgrades. |
| Tool Host / Manipulator | CCTweaks | ♻️ Rework | `tool_manipulator` | P0 | Tool Host and Manipulator landed; fake player, drops, buckets, protection, policy and target probes. |
| Portal Gun turtle interaction | CCTweaks | ✅ Port | Tool Manipulator | P3 | Optional PortalGun dependency; left click fires blue, right click fires orange. |
| Terminal Glasses | OpenPeripheral-Addons | ✅ W0-W5c, W3b and W4a validated; W4b validated | wearables | P3 | W0-W5c, W3b, W4a and W4b world-space objects/interpolation/renderer are implemented; client UI polish adds a bundled textured skin for W3b widgets/capture and styled frames without protocol changes; manual UI validation is complete (optional missing-atlas fallback untested). No separate AR item, FBO or world input. See `MANUAL-TESTING.md`, `GLASSES-IMPLEMENTATION-PLAN.md`. |
| Wireless Keyboard | OpenPeripheral-Addons | ✅ W2 validated; W3b input validated | wearables | P3 | OPA bridge capture implemented and manually validated; W3b widget click/focus/text/submit/blur input, caret/selection/clipboard editing, Tab/button activation and textured widget/capture UI are implemented; W3b input manual validation is queued. Optional Plethora-style direct-computer mode remains deferred. Preserve OPI capture events. |
| Glasses Bridge | OpenPeripheral-Addons | ✅ W5a/W5b/W5c validated | computer-bound glasses host | P3 | W5a fixed-Computer host, W5b Pocket binding/lifecycle, W5c Turtle binding/lifecycle replace the bridge block. The old `openperipheral_bridge` block is dropped/superseded. Optional Backhand adds offhand block binding and held/main-hand Pocket Computer pairing through the generic `BindableItem` abstraction; debug bridge test-only. See implementation plan. |
| Smart Helmet | PPP | ♻️ Merge | glasses HUD features | P3 | Feature-only merge: W3a resolution/messages/passive background and W3b interactive widgets are implemented and manually validated. No separate smart-helmet item or peripheral. |
| Neural Interface Computer / Brain Bauble | Plethora + P++ merge | 🚧 N1-N5, K0-K5b implemented | `neural_interface` | P3 | Option 3: item-hosted neural computer plus Brain bauble. N1-N4 merged; N5 release hardening implemented/validated on `feature/neural-interface-n5` (release/manual validation pending). `neural_interface` item, Baubles `brain`/`head` slot (no helmet fallback), owner-only player v1, namespaced NBT, config/module/recipe, 39x13 Advanced terminal, generated `neural` API/docs. N4 adds owner-only glasses binding (held, offhand/Backhand optional, worn, worn-to-worn), neural host selection, linked `glasses` API/HUD, and `neural_link_changed`; `neural` capabilities report glasses true. N5 adds bundled `neural.lua`/`neural_glasses.lua` examples, extended selftest/recipe checks, server-stopping cleanup, and config-GUI/no-Baubles/no-Backhand coverage, with no new config/protocol. K0 (implemented and manually validated on computer 34) adds the internal neural module seam, bounded `fuzziperipherals_neural.modules` schema-1 storage, `neural.listModules`/`hasModule`/`getModule`, stale-handle cleanup and `[neural] maxModules`/`maxModuleDataBytes`/`moduleAllowlist`/`moduleDenylist`; `capabilities.modules` is true. K1 (implemented/automated-validated on `feature/neural-modules-k1`; manual validation complete on computer 34) registers player-host `fuzziperipherals:neural_control` through the K0 seam with automatic owner/wearer self-permission (K2 replaces built-in activation with the physical Neural Control Chip item); fixed safe methods `look`/`launch`/`swing`/`use`/`walk`, bounded 20-tick action budget/cooldown, strict validation before consuming budget, deterministic cleanup/stale-handle rejection, and `[neural]` keys `controlEnabled=true`, `controlMaxActionsPerSecond=4`, `controlActionCooldownTicks=2`, `controlLookMaxPitch=90`, `controlLaunchMaxPower=1.0`, `controlWalkRange=8.0`, `controlWalkMaxSpeed=1.0`, `controlUseMaxDuration=200`; bundled `neural_control.lua` example and generated `neural_control.md`. K2 (implemented on `feature/neural-modules-k2`; automated validation covered, manual validation pending on computer 34) adds physical `neural_control_chip`/`peripheral_bay` items (module IDs `fuzziperipherals:neural_control`/`fuzziperipherals:peripheral_bay`, fresh NBT-free gated recipes, tooltips/textures, size-1 creative-tab items), the owner-only Neural Module Bay GUI (GUI id 51, right-click while holding a claimed owned Neural Interface, `maxModules=5` bounded module slots, atomic exact-stack install/remove/NBT preservation/persistence), the physical Neural Control Chip requirement under the `controlEnabled=true` master gate, and the Peripheral Bay module: `[neural] rackSlots=3` (range 1-6) hardware slots stored in the bay item's own `fuzziperipherals_bay` schema-1 NBT with hardware/detached tile NBT preserved across bay removal/reinsertion; accepted hardware is the explicit `RackModules` block-item set (debug peripheral, sensor, environment sensor, player interface, wireless/ender modems when available), rejecting monitors, printers, computers, turtles, wired modems, disk drives and other unregistered/live/GUI hardware; fixed adapter type `neural_peripheral_bay` on `neural.getModule("fuzziperipherals:peripheral_bay")` exposes only `list()` (1-based index/type/name) and `wrap(selector)` (index or type -> typed wrapper), with per-computer attach dedup, active-only ticking, tile NBT persistence, stale wrappers/handles after hardware/bay removal/unwear/config disable/lifecycle invalidation and deterministic cleanup; no new global API and no CC side-peripheral exposure. K2 excludes chip variants, mob hosts, advanced actions and hybrid CC side exposure. K1 originally shipped no physical module items/GUI, Neural Rack hardware, peripheral bridges, mob hosts or advanced actions. K3 (implemented on `feature/neural-modules-k3`; automated validation covered, manual validation pending on computer 34) adds persistent custom per-entity mob neural slots in Forge entity data (`fuzziperipherals_neural_host.stack`, not head armor) for any non-player entity including children, right-click attach with a claimed/owned Neural Interface, sneak-right-click empty-hand eject, death drop of the exact interface stack/modules, owner restriction on tamed/owned mobs, head rendering where supported via client sync, and the claim rule that first wear/attach or first non-sneak right-click/open claims an unowned interface (first right-click claims and opens the Neural Module Bay with chat confirmation; tooltip `Unclaimed - wear or right-click to claim`; sneak-right-click glasses pairing still requires a claimed interface). The temporary opt-in debug-only `neural_debug_connector` item (`[neural] debugConnectorEnabled=true`, default false; creative tab when enabled, no recipe) opens a mob host's terminal for its owner (GUI id 53; owner/range 8 blocks/dimension/lifetime/held-connector checks); mob capabilities report `host=mob`, `computer=true`, `glasses=false`, `modules=true`. Mobile host runtime is single-host owner-bound implicit permission, one interface = one host/computer, no permission cards/leases/Lua attach API, existing neural module runtime including neural control and Peripheral Bay, with player K0-K2 behavior unchanged. Neural Control exposes 17 fixed methods: existing `look`/`launch`/`swing`/`use`/`walk`, new safe `disableAI`/`enableAI`/read-only `isWalking`, and config-gated `teleport`/`explode`/`shoot`/`propel`/`setTarget`/`setAttackTarget`/`setMovementTarget`/`setTurnAngle`/`toggleJumping`; all five boolean gates default false (`controlTeleportEnabled`, `controlExplodeEnabled`, `controlShootEnabled`, `controlPropelEnabled`, `controlTargetingEnabled`) with numeric keys `controlTeleportRange=8.0 (1-32)`, `controlShootMaxPotency=1.0 (0.1-4)`, `controlPropelMax=2.0 (0.1-10)`, `controlTargetRange=32.0 (1-64)`. Advanced actions are audited, share budget/cooldown, and validate host capability/protection/range/LOS where applicable. AI/navigation/target/look/jump overrides are runtime-only transient state: `disableAI` survives new program runs while active, `enableAI` clears it, and source removal/off, module removal, config disable, unwear/detach, death, logout, dimension change, world unload or server stop restore overrides; no entity/module NBT persists AI disable and committed effects are not rolled back. Disabled/missing module entries remain inertly preserved with no auto-prune. Bundled `neural_control.lua` reports all 17 methods/K3 commands and new `neural_mob.lua` targets mob terminals (`K3_MOB_*` markers). K4 (implemented on `feature/neural-modules-k4`) flips the five K3 advanced gates to opt-out defaults (`true`) and adds real player/mob `swing` entity attacks plus player-host `use` item/world interaction with explicit default-on and opt-out test runs; hybrid CC side-peripheral exposure is deferred to a later milestone. K5a (implemented on `feature/neural-modules-k5a`) adds dedicated `dig`/`stopDigging` block digging and capability-based mob `use` (food/bow) behind opt-out `controlDiggingEnabled=true` / `controlMobUseEnabled=true`, extending the fixed surface to 19 methods. K5b (implemented on `feature/neural-modules-k5b`) adds 35 AI/host-control methods (54 fixed methods total): ungated read-only queries, movement/steering, combat, opt-out self-only vitals, capability actions, and ghast/snow golem shoot + boat propel extensions, with all K5b boolean gates opt-out true. See `NEURAL-INTERFACE-IMPLEMENTATION-PLAN.md` and `KINETIC-MODULES-IMPLEMENTATION-PLAN.md`. |
| Nano Bots | PPP | ♻️ Partial port | future entity-control track | P3 | Deferred spike; later partial lease/budget, mob target/navigation and visible swarm; no infection, mixins, remote OS input or chat injection. See `KINETIC-AUGMENT-DELTA.md`. |
| Ridable Turtle | PPP | ✅ Port | turtle upgrade | P3 | Upgrade id 421; mount entity, renderer, input packet, passenger sync, fuel and Lua surface landed. |
| Ticket Machine | OpenPeripheral-Addons | ✅ Port | `ticket_machine` | P3 | Railcraft-only; paper + black ink in, routing tickets out, owner stamped on tickets, real game coverage. |
| Narcissistic turtle | OpenPeripheral-Addons | ❌ Drop | — | — | Base ComputerCraft turtle inventory/peripheral access covers the feature set. |
| Villagers | PPP + AdvancedPeripherals | ⏸ Hard deferred | villager profession + trades | P3 | Hard deferred for now. P++ Computer Villager and AP Computer Scientist remain references if this returns. |

## D. Turtle upgrades

| Upgrade | Source | Decision | Target type | Priority | Notes |
|---|---|---|---|---|---|
| Tool Host (Gripping) | CCTweaks | Port | `tool_host` | P0 | ✅ Tool-type upgrade; selected-item dig/attack. |
| Tool Manipulator (Advanced) | CCTweaks | ♻️ Rework | `tool_manipulator` | P0 | ✅ 12 CCTweaks methods plus getTarget probes; peripheral-type upgrade. |
| Sensor | OpenPeripheral-Addons | Port | `sensor` | P0 | Same adapter as block. |
| Chat Box | PPP | ❌ Drop | `chatbox` (CC) | P2 | CC already has the chat-box turtle upgrade. |
| Player Sensor | PPP | Merge into `sensor` | `sensor` | P1 | — |
| Compass | PPP | ✅ Port | `compass` | P1 | `getFacing()` landed with a compass turtle upgrade. |
| XP | PPP | ✅ Port | `xp` | P1 | `add`, `getXP`, `getLevels`, `collect`, `setAutoCollect`, `enchant`; unit/game coverage. |
| Barrel | PPP | ⏸ Deferred | `barrel` | P2 | Single-item NBT storage; deferred with the tank batch. |
| Ore Dictionary | PPP | ❌ Drop | — | — | UniDict-Legacy canonicalizes the pack's resources, and Forge Lexicon covers explicit conversion; the turtle's arbitrary transmute is not needed. Item metadata still exposes ore-dictionary names. |
| Shears | PPP | ✅ Port | tool | P2 | Cheap standalone tool-type upgrade; no peripheral API. |
| Environment Scanner | PPP | Port | `environment_sensor` | P2 | Implemented as block + turtle upgrade. |
| Feeder | PPP | ✅ Port | `feeder` | P2 | One eligible animal per `feed()`; real-turtle coverage. |
| TTS Speaker | PPP | ✅ Native CC | `cc.audio.tts` + FuzziTTS | P3 | No custom TTS turtle; use CC's native speaker module. |
| Tank | PPP | ⏸ Deferred | `tank` | P1 | Fluid storage/transfer; deferred with the barrel batch. |
| Note Block | PPP | Port | `note_block` | P2 | — |
| Ridable | PPP | ✅ Port | `ridable` | P3 | Upgrade id 421; mount entity, renderer, input packet, passenger sync, fuel and Lua surface landed. |
| Dispenser | PPP | ✅ Port | `dispenser` | P2 | `dispense[Up/Down]`, arbitrary slot and `canDispense`; vanilla behavior registry. |
| Resupply | PPP | ❌ Drop | — | — | Same reason as the station; not planned. |
| Chunk Loader | PPP | ✅ Port | `chunk_loader` | P2 | Owner-validated ticket lifecycle; radius config and reload recovery. |
| Sign Reader | PPP | ✅ Port | `sign_reader` | P1 | `read[Up/Down]` landed with a sign-reader turtle upgrade. |
| Gardening | PPP | ✅ Port | `gardener` | P2 | Growth query and bonemeal; does not till like the Farming Turtle. |
| Drop Collector | PPP | ❌ Drop | — | — | Not a standalone upgrade; Tool Host/Manipulator already captures block/entity drops via `ToolHostEvents`. |
| ProjectRed tools | PPP | ❌ Drop | — | — | Dedicated 15-upgrade parity is not worth the maintenance; Tool Manipulator covers generic tool use. |
| BluePower tools | PPP | ❌ Drop | — | — | Optional tool family dropped; Tool Manipulator covers generic tool use. |
| Narcissistic | OpenPeripheral-Addons | ❌ Drop | — | — | Superseded by native CC turtle inventory access. |

## E. Pocket upgrades

| Upgrade | Source | Decision | Target type | Priority | Notes |
|---|---|---|---|---|---|
| Peripheral Container | PPP | ✅ Port | `peripheral_container` | P2 | Pocket equivalent of the rack; aggregates other pocket upgrades through namespaced NBT. |
| Motion Detector | PPP | ✅ Port | `motion_detector` | P3 | Pocket upgrade ID 21; emits movement, look, dimension and interaction events; no methods. |
| Sensor | OpenPeripheral-Addons (block/turtle only) | Defer | `sensor` | P3 | Add if pocket sensors are useful. |
| Chat Box | PPP (turtle only) | Defer | `chat_box` | P3 | — |

## F. Integrations (summary)

Full table in [INTEGRATIONS.md](INTEGRATIONS.md).

| Mod | Decision | Priority | Notes |
|---|---|---|---|
| Vanilla | Port | P0 | Signs, noteblock, beacon, furnace, brewing, spawner, jukebox, daylight sensor, skull, flower pot, comparator, fluid, inventory. Adapter batch implemented with unit and game coverage. |
| Applied Energistics 2 | ✅ Port | P1 | ME Bridge with item search/retrieval, crafting jobs, energy, storage cells and CPUs; real AE grid test. |
| IC2 | ✅ Port | P1 | EU energy, standard/induction/blast/mass-fabricator machines, reactor/chamber, crop stats/actions, heat/kinetic and electric-item metadata landed. |
| Railcraft | ✅ Port | P1 | Boilers, turbines, coke/blast/steam ovens, rolling machine, rock crusher, steam engines, anchors, BuildCraft triggers, sensor cart metadata, boiler-fuel and routing-ticket metadata. The custom Addons ticket-machine block is deferred to P3. |
| Thaumcraft | ✅ Port | P1 | Aspect/essentia/node interfaces, jars, alembic, bore, ear, deconstructor, crucible, arcane furnace, centrifuge, thaumatorium, reservoirs, lamps, mirrors, warded, research/wand devices, bellows, alchemy, tubes, infusion, vis relays, node infrastructure, item metadata and golem metadata. |
| Forestry | ✅ Port | P1 | Bee housing/breeding catalogue, powered machines, analyzer, moistener, raintank, worktable, farm, engine, individual item metadata and bee/butterfly entity metadata. |
| Binnie | ✅ Port | P1 | Genetics/flower/gene/serum item metadata, generic machine package/process/power/tank state, structure-safe Extra Bees alveary, Botany flower/soil state and Extra Trees wood metadata. |
| CoFH / Thermal Expansion | ✅ Port | P1 | Energy, CoFH inventory/config/security/augment/transport, TE machine/dynamo/tesseract/cache/tank/light, TD ducts/attachments and item metadata. |
| BuildCraft | ✅ Port | P2 | Pipes, gates, wires, pluggables, machines, facade item metadata and robot sensor metadata. |
| MineFactory Reloaded | ✅ Port | P2 | Auto-anvil/disenchanter/enchanter/jukebox/spawner, chronotyper, chunk loader, ejector, harvester, deep storage and Safari Net metadata. |
| EnderStorage | ✅ Port | P2 | Frequency and colour get/set methods. |
| Mystcraft | ✅ Port | P2 | v2 writing desk, notebook object, push/pull/write pages, symbol/link-panel/book metadata; v2 version gate. |
| Tinkers' Mechworks | ✅ Port | P3 | Drawbridge extension/direction state. |
| ComputerCraft | ✅ Port | P2 | Computer, turtle, disk/media and printout item metadata. |
| OpenComputers | Drop | — | Out of scope. |
| GregTech | Defer | P3 | GTNH-specific; needs its own module. |
| Galacticraft | Defer | P3 | Not in the five sources; possible later. |
| Botania / Blood Magic / Witchery | Defer | P3 | Future integrations. |

## G. Wearables / HUD

| Feature | Source | Decision | Priority | Notes |
|---|---|---|---|---|
| Terminal glasses + surfaces + drawables | OpenPeripheral-Addons | ✅ W0-W5c, W3b, W4a validated; W4b validated | P3 | OPA-first hybrid; W0-W5c, W3b and W4a validated; W4b world-space model, codec v4, interpolation, planner and renderer implemented and manually validated; W3b/W4b are enabled by default and config-gated (`B:widgetsEnabled`, `B:worldEnabled`); Baubles Expanded uses a dedicated glasses slot with helmet fallback; no FBO or world input. |
| Wireless keyboard | OpenPeripheral-Addons | ✅ W2/W3b validated | P3 | OPA bridge capture validated; W3b widget input validated. Optional direct-computer mode later. Preserve OPI capture events. |
| Glasses bridge | OpenPeripheral-Addons | ❌ Dropped/superseded | P3 | Per-computer `glasses` host replaces the old `openperipheral_bridge` block. |
| OPA terminal API | OpenPeripheral-Addons | ⏸ Deferred indefinitely | P3 | Third-party `ITerminalIdAccess`/`ITerminalRegisterEvent` compatibility; not needed by shipped content. |
| Smart helmet + HUD | PPP | 🚧 W3a/W3b validated | P3 | Feature-only merge into glasses HUD; W3a passive HUD and W3b widgets implemented and manually validated. No separate item. |
| Nano bots | PPP | Defer | P3 | Deferred spike; later partial lease/swarm in the separate entity-control track; no mixins. |
| Ridable turtle | PPP | Defer | P3 | Custom entity/input. |

## H. Deliberately dropped

| Feature | Source | Why |
|---|---|---|
| CCTweaks network graph / cables / modems / visualiser | CCTweaks | CC 3.x ships better equivalents. |
| Full-block wired modem, multipart cables | CCTweaks | CC ships them / plans them. |
| Wireless bridge block/turtle/pocket | CCTweaks | CC ender modem covers it. |
| EU/RF turtle refuel | CCTweaks | CC has refuel handlers. |
| Debug Wand | CCTweaks | CC installs `DebugLib` for every computer. |
| OpenComputers support | OpenPeripheral | Out of scope. |
| Online Cleverbot API | PPP | External service; AI chat itself is deferred behind an optional provider. |
| Online Google TTS | PPP | Network dependency; offline only if TTS returns. |
| `@ExposeInterface` dynamic proxies | OpenPeripheral | Not needed by our targets. |
| OpenModsLib sync/network/config | OpenPeripheral | Replaced by local utilities + Forge config. |
| CollectiveFramework | PPP | Replaced by Forge/CC APIs. |
| Mixins for entity/GUI access | PPP | Avoid until a concrete feature requires them. |

## J. Full five-mod decommission gate

Before calling the replacement complete, every row in sections A–H must be one of:

- implemented,
- deliberately dropped with a documented reason, or
- explicitly deferred as **not necessary for initial release** with its user-facing consequence.

Current gaps that still prevent a clean removal of a source mod:

| Source | Gap | Status | Consequence |
|---|---|---|---|
| OpenPeripheral-Integration | MFR module | ✅ implemented | No gap |
| OpenPeripheral-Integration | Mystcraft module | ✅ implemented | Requires Mystcraft v2; v1-only worlds still need the old integration |
| OpenPeripheral-Integration | Tinkers' Mechworks | ✅ implemented | No gap |
| OpenPeripheral-Addons | W3b/W4b glasses completion | ✅ W3b validated; W4b validated | W4b world-space objects/interpolation/renderer landed; only manual client validation remains |
| OpenPeripheral-Addons | Glasses bridge block | ❌ dropped/superseded | Per-computer host replaces it |
| OpenPeripheral-Addons | OPA terminal API | ⏸ deferred indefinitely | Third-party OPA API shims are not provided |
| Peripherals++ | Smart Helmet / Nano Bots | ❌ dropped/merged | Terminal glasses and the Neural Control module cover the tracks |
| OpenPeripheral-Addons | Ticket machine | ✅ implemented | No gap |
| OpenPeripheral-Addons | Item selector | ✅ implemented | Supported block, GUI, rendering, orientation, adapter and automated coverage; Postea world/block/TE/item-stack migration implemented under `compat/postea` |
| OpenPeripheral-Addons | Narcissistic turtle | ❌ deliberately dropped | Superseded by native CC turtle inventory access |
| Peripherals++ | Barrel/tank turtles | ⏸ deferred | Packs using these still need P++ |
| Peripherals++ | Ore-dictionary turtle | ❌ dropped | UniDict-Legacy + Forge Lexicon cover the conversion surface |
| Peripherals++ | Interactive sorter | ❌ dropped | Native CC/generic transfer covers it |
| Peripherals++ | TTS / AI chat | ✅ TTS via native CC; 🧪 local-AI helper | `cc.audio.tts` + FuzziTTS; optional `/fuzzip/localai` |
| Peripherals++ | Villager profession | ⏸ hard deferred | Profession/trade content is not in the current release |
| Peripherals++ | ProjectRed tools | ❌ dropped | Tool Manipulator covers generic tool use |
| Peripherals++ | Drop Collector | ❌ dropped/covered | Tool Host/Manipulator drop capture |
| OpenPeripheral Core | Properties/object/script adapter API | ✅ Port | `@Property`, `@IndexedProperty`, callback properties, inline `@ScriptObject` wrapping, `IObjectAdapter`, `IScriptType`, architecture/Index and object-adapter registry |
| CCTweaks | Network graph/cables/modems | ❌ deliberately dropped | CC 3.5 has the replacement stack |
| CCTweaks | Portal Gun interaction | ✅ implemented | No gap |
| CCTweaks | NEI docs | ✅ implemented | No gap |

`RF Charger` is deliberately not a blocker: ComputerCraft's RF refuel handler already covers
battery-based turtle charging, and the block would only add passive adjacent charging.

Plethora and AdvancedPeripherals are **not part of the five-mod decommission gate**. Their
coverage, and the tracked **Not necessary for initial release** backlog, is in
[EXTERNAL-REFERENCES.md](EXTERNAL-REFERENCES.md).

## I. Naming and compatibility decisions

| Topic | Decision |
|---|---|
| Mod id | `fuzziperipherals` |
| Package | `com.mrfuzzihead.fuzziperipherals` |
| Peripheral types | `snake_case` for new types (`item_selector`, `player_interface`), keep CC's existing types (`inventory`, `fluid_storage`, `energy_storage`, `chatbox`). |
| Method names | Keep the source method name where it is already public; add aliases for renamed types (`getNearbyPlayers` → `getPlayers`, `getTemp` → `getTemperature`). |
| Slots | 1-based in Lua, 0-based internally; document it in every method. |
| NBT keys | Namespaced (`fuzziperipherals:*`) or short stable keys; never reuse another mod's key. |
| Turtle ids | Reserve 400–499; validate uniqueness at startup. |
| Pocket ids | Reserve 20–29; CC reserves < 7. |
| Old mod detection | `cctweaks`, `OpenPeripheralCore`, `OpenPeripheral`, `OpenPeripheralIntegration`, `PeripheralsPlusPlus` (see [PLAN.md § Compatibility](PLAN.md#8-compatibility-strategy)). |
| Old block registry names | Never reuse; map through Postea (see [MIGRATION.md](MIGRATION.md)). |
| Docs mount | `/fuzzip` (docs, multiperipheral, examples). |
| Command | `/fuzziperipherals` (alias `/fuzzip`). |
