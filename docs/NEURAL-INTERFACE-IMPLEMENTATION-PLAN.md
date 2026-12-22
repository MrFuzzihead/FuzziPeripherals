# Neural Interface Implementation Plan (Option 3)

Status: design and read-only verification complete (`e3f5604` on `feature/neural-interface`);
N1 merged (`9f6f9e0`), N2 merged (`a827ca1`), N3 merged (`891c91a`), and N4 merged (`7addb5d`;
N4 validation `d1860f9`) into `feature/neural-interface`. N5 implementation and automated
validation are complete on `feature/neural-interface-n5` (manual validation/merge pending).
Phase-2 K0 neural module seam and storage are implemented and manually validated (computer 34);
K1 player-host neural control module is implemented and automated-validated on
`feature/neural-modules-k1` (manual validation complete on computer 34); K2 physical module items,
owner-only Neural Module Bay GUI and Peripheral Bay module are implemented on
`feature/neural-modules-k2` (automated validation covered; manual validation pending on computer 34);
K3 mob hosts and advanced Neural Control expansion are implemented on `feature/neural-modules-k3`
(automated validation covered; manual validation pending on computer 34); K4 makes the
advanced neural control gates opt-out defaults and add real `swing`/`use` world interaction, while hybrid CC
side-peripheral exposure is deferred to a later milestone. See
[`KINETIC-MODULES-IMPLEMENTATION-PLAN.md`](KINETIC-MODULES-IMPLEMENTATION-PLAN.md).
This is the v1 contract for the item-hosted neural interface computer and Brain bauble, based on
the merged terminal-glasses architecture.

This plan records the user's decision to pursue Option 3 from
[`NEURAL-INTERFACE-SPIKE.md`](NEURAL-INTERFACE-SPIKE.md), superseding the earlier recommendation
there and in the deferred notes of [`GLASSES-IMPLEMENTATION-PLAN.md`](GLASSES-IMPLEMENTATION-PLAN.md)
(§2.5, §4, W6) and [`ROADMAP.md`](ROADMAP.md) task 6.13. The item-hosted computer is now the
chosen first architecture; a tile-based external-computer `neural_link` is not the first host.

## 0. Source and citation conventions

- `REPO` = `C:/Users/Duncan/Documents/Workspace/FuzziPeripherals`
- `CCL35` = `C:/Users/Duncan/.gradle/caches/modules-2/files-2.1/com.github.MrFuzzihead/Computercraft-Legacy/3.5.0/808decc122f80b37a25015e7f49d18598d680f32/Computercraft-Legacy-3.5.0-sources.jar!/`
- `PLE` = `C:/Users/Duncan/Documents/Workspace/FuzziPeripherals/migrate/plethora/main/java/org/squiddev/plethora/`
- All paths are repository-relative unless prefixed with `CCL35!` or `PLE`.

Read-only verification checked the CC-Legacy 3.5.0 sources jar and the current FuzziPeripherals
checkout. `dependencies.gradle:37` currently compiles against CC-Legacy 3.7.0 while
`FuzziPeripherals.java:21` declares a minimum of `3.5.0` and `README.md:56` documents
`[3.5.0, )`. The relevant `ServerComputer`, `ServerComputerRegistry`, `ComputerRegistry`,
`ItemPocketComputer`, `TileComputerBase`, `ComputerCraftPacket`, `ClientComputer`,
`PocketUpgrades` and `WidgetTerminal` classes checked identically between 3.5.0 and 3.7.0;
reconcile the compile/declared minimum before implementation (see §11).

## 1. Locked v1 decisions

| Decision area | Locked v1 contract |
|---|---|
| Product shape | Option 3: a Plethora-style **item-hosted neural interface computer** plus a new **Brain bauble** / Neural Interface item. The item itself hosts a real ComputerCraft `ServerComputer`. |
| Host scope | **Player-only v1.** Define a host abstraction that does not bake `EntityPlayer` into lease/control logic so future mob hosts can be added without redesign. Mobs do not have Baubles and are not supported in v1. |
| Equipment slot | The Neural Interface equips as a Baubles item: prefer a dedicated assigned `brain` slot when Baubles Expanded provides/registers one, otherwise the Baubles `head` slot. **No vanilla helmet slot fallback** (unlike glasses). If no valid Baubles `brain`/`head` slot exists, the item is inert. |
| Computer identity | **Fresh unique persistent computer ID per neural item**, allocated and persisted on the server when the item first becomes worn/activated. Do not copy a pocket computer or other item's ID. |
| Running lifetime | **Runs only while worn** by its owning player. Not worn, carried, stored, dropped, dead, logged out or dimension-changed means the live `ServerComputer` is removed from the CC registry and no longer runs. |
| Terminal opening | Initial v1 path is a config-gated **debug hotkey** that opens the neural computer's terminal in front of the player, like opening a pocket/standard computer terminal. Later more elegant paths (connector item, right-click-style GUI, keyboard direct-computer mode) are deferred. |
| Sequencing | **Computer + Brain + terminal + glasses link first**; Neural Control module and nano/control lease features are phase 2, not part of this first implementation slice. |
| Glasses link | Bind glasses to the neural computer ID using the existing `ComputerBinding` / terminal-GUID model, **leveraging the Backhand-compatible held-item binding abstraction** (`BindableItem`, `HeldBindings`, `HeldHands`). The neural computer is a glasses `DisplayHost` provider, so the existing per-computer `glasses` API and HUD surface stack renders on linked glasses. |
| Lua surface | The item-hosted computer is itself a CC computer: normal terminal/filesystem/CC APIs, against the existing global `glasses` API (for HUD/surfaces when glasses are linked), plus a small `neural` host API for identity/owner/status. No new HUD protocol and no entity-control methods in v1. |
| Access control | **Owner-only by default**: first server-side wear claims the owner UUID; only that owner may activate, run, open the terminal, or bind/use glasses through the host. **Permission-card sharing and mob access are deferred.** |
| Addon/module boundary | Provide a **ranked recommendation only** for a lightweight internal `NeuralAddon`/module seam; do not bring in Plethora's capability/ASM/context/cost framework. Concrete module items, slots, GUI, and install/remove UX remain deferred. V1 ships no installable modules. |
| Security exclusions | No `java.awt.Robot`, no always-on keylogging/input capture, no blind chat/whisper injection, no client-authoritative control, no mixins for this slice, and no copying Plethora/P++ frameworks or source. Plethora's MIT neural model/item textures are reused for N1 with NOTICE attribution; no P++ GPL assets are used. |
| Current step | N4 merged (`7addb5d`); N5 (docs, hardening, smoke, release) implemented and automated-validated on `feature/neural-interface-n5`; K5a deferred interaction (block digging and capable mob use) implemented on `feature/neural-modules-k5a` (automated validation covered; manual validation pending on computer 34); K5b AI/host-control expansion implemented on `feature/neural-modules-k5b` (automated validation covered; manual validation pending on computer 34); phase-2 K0 neural module seam and storage implemented and manually validated (computer 34); K1 player-host neural control module implemented and automated-validated on `feature/neural-modules-k1` (manual validation complete on computer 34); K2 physical module items, owner-only Neural Module Bay GUI and Peripheral Bay module implemented on `feature/neural-modules-k2` (automated validation covered; manual validation pending on computer 34); K3 persistent custom mob neural slots, claim/open flow, opt-in debug-only `neural_debug_connector` mob terminal opener (`debugConnectorEnabled=true`, default false; GUI id 53), mob capabilities `host=mob`, and 17-method neural control expansion with default-off advanced action gates and runtime-only AI/navigation cleanup implemented on `feature/neural-modules-k3` (automated validation covered; manual validation pending on computer 34); K4 (implemented on `feature/neural-modules-k4`) flips the five advanced gates to opt-out defaults and adds real `swing`/`use` world interaction, with hybrid CC side-peripheral exposure deferred to a later milestone per [`KINETIC-MODULES-IMPLEMENTATION-PLAN.md`](KINETIC-MODULES-IMPLEMENTATION-PLAN.md). |

## 2. Verified CC-Legacy 3.5 item-hosted computer contract

### 2.1 Public CC runtime surface required

| Area | Verified API/behavior | Evidence |
|---|---|---|
| Construction | `new ServerComputer(World, int computerID, String label, int instanceID, ComputerFamily, int width, int height)`; creates `ServerTerminal` and core `Computer`, `m_position` initially null; does not register itself or persist itself. | `CCL35!dan200/computercraft/shared/computer/core/ServerComputer.java:33-45`, `:47-61` |
| Tick / timeout | `update()`, `keepAlive()`, `advanceTimeout()`, `hasTimedOut()` (>100 ticks). Registry calls `keepAlive()` for positioned chunk-loaded computers and unloads/removes after timeout. | `CCL35!dan200/computercraft/shared/computer/core/ServerComputer.java:76-96`, `:102-104`; `CCL35!dan200/computercraft/shared/computer/core/ServerComputerRegistry.java:17-45` |
| Registry | `ComputerCraft.serverComputerRegistry` / `clientComputerRegistry` are public static fields. `ServerComputerRegistry.update` runs via `ComputerCraftProxyCommon.tickServer()` on server tick. | `CCL35!dan200/computercraft/ComputerCraft.java:195-196`; `CCL35!dan200/computercraft/shared/computer/core/ServerComputerRegistry.java:17-72`; `CCL35!dan200/computercraft/shared/proxy/ComputerCraftProxyCommon.java:137-141`, `:825-829` |
| Session/instance model | `ComputerRegistry` is keyed by instance ID, has synchronized `getUnusedInstanceID`, `getSessionID`, `add`, `remove`, `lookup(int computerID)` scans for the first matching persistent computer ID (not a uniqueness guard), and `reset()` generates a new session ID. `ServerComputerRegistry.add` broadcasts state immediately; `remove` unloads and broadcasts delete. | `CCL35!dan200/computercraft/shared/computer/core/ComputerRegistry.java:35-127`; `CCL35!dan200/computercraft/shared/computer/core/ServerComputerRegistry.java:52-81` |
| Persistent ID / save dir | `ComputerCraftAPI.createUniqueNumberedSaveDir(World, String)` and `createSaveDirMount` are public API; `IDAssigner` can return `0` on failure and is not atomic. Core `Computer.getRootMount()` hardcodes `"computer/" + assignID()`. | `CCL35!dan200/computercraft/api/ComputerCraftAPI.java:60-80`; `CCL35!dan200/computercraft/ComputerCraft.java:858-868`; `CCL35!dan200/computercraft/shared/util/IDAssigner.java:25-84`; `CCL35!dan200/computercraft/core/computer/Computer.java:240-247` |
| IComputerItem | Three-method interface: `getComputerID`, `getLabel`, `getFamily`. Fuzzi's `ComputerItemMetadata` already exposes `computer.id`/`computer.label`/`computer.type` for any `IComputerItem`. | `CCL35!dan200/computercraft/shared/computer/items/IComputerItem.java:7-14`; `REPO:src/main/java/com/mrfuzzihead/fuzziperipherals/content/computercraft/ComputerItemMetadata.java:14-36` |
| IMedia | `getLabel`, `setLabel`, `getAudioTitle`, `getAudioRecordName`, `createDataMount`. Implement only if media/disk mounting is required; do not allocate IDs or construct live computers inside `createDataMount`. | `CCL35!dan200/computercraft/api/media/IMedia.java:8-18`; `CCL35!dan200/computercraft/shared/pocket/items/ItemPocketComputer.java:486-490` |
| Pocket precedent | `ItemPocketComputer` shows server-side `createServerComputer` (validate session/instance in registry, allocate IDs, construct, add API/peripheral, `serverComputerRegistry.add`), client `createClientComputer` by instance ID, item NBT `computerID`/`instanceID`/`sessionID`, `onUpdate` keepAlive, right-click `turnOn` + `openPocketComputerGUI`. | `CCL35!dan200/computercraft/shared/pocket/items/ItemPocketComputer.java:223-274`, `:355-426`, `:434-518` |
| Client terminal classes in 3.5.0 | `GuiComputerTerminal` and `ContainerComputerBase` **do not exist** in CC-Legacy 3.5.0. Use `IComputerContainer`, `WidgetTerminal`, `GuiComputer` (protected constructor for subclasses), `GuiPocketComputer`, `IComputerGui`, `IContainerComputer`, `ContainerHeldItem`. | `CCL35!dan200/computercraft/shared/computer/core/IComputerContainer.java:3-6`; `CCL35!dan200/computercraft/client/gui/widgets/WidgetTerminal.java:21-369`; `CCL35!dan200/computercraft/client/gui/GuiComputer.java:18-146`; `CCL35!dan200/computercraft/client/gui/GuiPocketComputer.java:6-15`; `CCL35!dan200/computercraft/client/gui/IComputerGui.java:11-15`; `CCL35!dan200/computercraft/shared/computer/inventory/IContainerComputer.java:3-19` |

### 2.2 Default CC packet/state behavior and required hardening

CC's native terminal state sync can be reused instead of inventing a terminal protocol:

- `ServerComputer.broadcastState` sends `ComputerCraftPacket` type 7 to all players; `sendState(player)` targets one player; `broadcastDelete` sends type 8; `handlePacket` handles turn-on/reboot/shutdown/queue-event/request-state/set-label. Default C2S handling resolves the computer by instance ID in `serverComputerRegistry` and **does not verify the sender owns the computer or has a container open** (`CCL35!dan200/computercraft/shared/computer/core/ServerComputer.java:118-141`, `:289-324`; `CCL35!dan200/computercraft/shared/network/ComputerCraftPacket.java:17-36`; `CCL35!dan200/computercraft/shared/proxy/ComputerCraftProxyCommon.java:208-250`).
- File upload authorization does use the open container: `ServerFileUploadHandler.canUpload` checks `IContainerComputer.getInstanceID()` against the target (`CCL35!dan200/computercraft/shared/computer/upload/ServerFileUploadHandler.java:156-164`).
- State packet types and bounds are in `ComputerCraftPacket` (`:49-54`, `:181-251`).

**Neural host requirement:** subclass `ServerComputer` as `NeuralComputer` and override the sender/lifecycle-sensitive methods:

1. `handlePacket(ComputerCraftPacket, EntityPlayer)` accepts only the owning player who is currently wearing the matching active neural host; reject all other senders without mutating the registry/computer.
2. `broadcastState()` / `broadcastDelete()` send only to the active owner while worn (via `sendState(owner)` where appropriate) instead of `sendToAllPlayers`, so the neural terminal is not exposed to every player.
3. `turnOn`/`shutdown`/`reboot` still operate through CC, but packets from non-owner denial is logged/rate-limited.
4. Document that terminal privacy depends on this override plus owner-only activation; CC's untouched default computers keep their native all-player behavior.

### 2.3 Identity and persistence model

Use a single namespaced NBT compound on the neural item to avoid collision with CC pocket keys:

`fuzziperipherals_neural` compound fields:

| Field | Type | Meaning |
|---|---|---|
| `hostId` | UUID string | Stable per-item identity assigned on first activation; used for copy detection and host-keyed manager state. Not a bearer token. |
| `owner` | UUID string | Owning player UUID; claimed on first server-side wear; v1 owner-only, no transfer. |
| `ownerName` | string | Optional cached owner username for tooltips when the owner is not resolvable online; refreshed while worn. |
| `computerId` | int | Fresh persistent CC computer ID used for the save directory `computer/<computerId>` and `IComputerItem.getComputerID`. |
| `instanceId` | int | Current server-run registry key; reused only when `sessionId` matches, the registry entry is the expected `NeuralComputer`, and host/owner/computer IDs match. |
| `sessionId` | int | Session nonce from `serverComputerRegistry.getSessionID()` at creation. |
| `label` | string | Optional computer label; synced only when changed. |
| `modules` | compound | Reserved for the future addon seam; absent/empty in v1. |

- Do **not** store identity solely in item damage metadata; ensure `IComputerItem` reads this compound.
- `hostId`/`owner` are ownership/duplicate guards, not terminal/surface bearer tokens. Terminal identity remains `openp.guid` on glasses; glasses binding remains `fuzziperipherals_bound_computer` pointing at `computerId`.
- Fresh computer ID allocation runs on the server thread only:
  1. If `computerId` is absent/<=0 or invalid, call `ComputerCraftAPI.createUniqueNumberedSaveDir(world, "computer")`; require a positive result; persist it before constructing the computer. If allocation/mount fails, refuse activation and do not register a broken host.
  2. Never copy a pocket computer's ID, label or NBT. A crafting recipe always produces plain item NBT; owner/hostId/computerId are assigned on first wear.
  3. Validate `computerId` against live registry and online neural items before use; a collision refuses activation rather than creating a second live computer sharing `computer/<id>`.

### 2.4 Exact lifecycle contract

A new `NeuralHostManager` runs on the server thread (global player scan on `ServerTickEvent` Phase.END, matching the existing `GlassesServerEvents` pattern at `REPO:src/main/java/com/mrfuzzihead/fuzziperipherals/content/glasses/GlassesServerEvents.java:27-235`):

1. **Resolve worn host.** For each online player, resolve the active neural item through `NeuralSlots.worn(player)` (server side; re-read current equipment/inventory each tick; never cache a `Player`/`ItemStack` across transfers).
2. **Validate player/owner.** Player alive and online; if no `owner`, claim it for this player on the server; if an `owner` exists and differs, mark the stack denied/inert and notify with a rate-limited chat message; do not create/keep a computer.
3. **Duplicate guard.** Count matching neural stacks by `hostId` (and by `computerId` when present) across online players' main inventory, armor and Baubles slots. If more than one match exists, treat the identity as ambiguous/duplicated: do not activate the new stack and deactivate any active host for that identity. Reject if `serverComputerRegistry.lookup(computerId)` returns a live computer not belonging to this host.
4. **Reuse or create live host.**
   - Reuse only if `instanceId >= 0`, `sessionId == serverComputerRegistry.getSessionID()`, `serverComputerRegistry.contains(instanceId)`, the entry is a `NeuralComputer`, and its hostId/computerId/owner match the item. Never reuse by computer ID alone or by raw `instanceId` containment as pocket computers do.
   - Otherwise allocate `serverComputerRegistry.getUnusedInstanceID()`, ensure the new `computerId` is registered in `NeuralComputers` as an expected neural computer **before** `new NeuralComputer(...)` so the global glasses API factory can select the neural host family (§5.2), then construct `NeuralComputer(world, computerId, label, instanceId, ComputerFamily.Advanced, 39, 13)`. Add the `neural` API/peripheral before boot. Do not call `setPosition` for a wearable; leave position null so chunk-based registry keep-alive does not keep an unworn item alive.
   - Persist `sessionId` and `instanceId` to the item, call `serverComputerRegistry.add(instanceId, computer)`, then `computer.turnOn()` (auto-start while worn; no persistent user shutdown state in v1).
5. **Tick while worn.** Call `computer.keepAlive()` once per tick while active. Sync `label`/computed identity fields to item NBT only when changed, then mark inventory dirty and call `PlayerInventorySync` equivalent (`inventory.markDirty()` + `inventoryContainer.detectAndSendChanges()`); never rewrite NBT every tick.
6. **Remove deterministically.** On unwear, player death, logout, dimension change, item replacement/drop, duplicate detection, config disable, or server stop, call `serverComputerRegistry.remove(instanceId)`, clear transient registry expectations, end the glasses display session, and clear the item's `instanceId`/`sessionId` (preserve `hostId`/`owner`/`computerId`/`label`). Do not rely on CC's >100-tick timeout, which still runs the computer during the grace window (`ServerComputer.java:90-96`).

### 2.5 Lifecycle state matrix

| Situation | CC default / hazard | Locked neural behavior |
|---|---|---|
| First worn | No computer/NBT IDs exist | Claim owner, assign `hostId`, allocate fresh `computerId`, new session/instance, register, auto turn on. |
| Worn normally | Registry ticks registered computers; default state broadcast goes to all players | `keepAlive` each tick; `NeuralComputer` owner-only packet/state override; label sync only on change. |
| Carried, not worn | Item `onUpdate` can still run; pocket computers intentionally keep alive while carried | Not active; no `keepAlive`; registry entry removed on transition to unworn. |
| Dropped / chest | No item tick; registry would time out after ~100 ticks | Remove immediately on unwear/drop; item remains owner-bound and inert until owner wears it again. |
| Logout | Player disappears; entry lingers until timeout | Remove host on scan disappearance; clear runtime maps; owner binding persists in item NBT. |
| Death / respawn | Player object changes; armor/inventory may drop | Remove on death; do not transfer ownership; re-resolve by UUID/inventory on respawn; no `PlayerEvent.Clone` control state. |
| Dimension change | `worldObj` changes; stale world reference possible | Remove old instance/registry entry, clear old client/glasses session, recreate with same persistent `computerId` in the new world when worn. |
| Server stop / world unload | CC resets registries; static manager maps can leak stale refs | Clear all manager/registry maps on server stop/reset; lazy-create only after CC session reset. |
| Server restart | Session ID changes; stored instance/session tags stale | New instance ID; reuse persistent `computerId`/hostId/owner; no stale session reuse. |
| Copied item / duplicated ID | Stock CC has no persistent-ID uniqueness guard and `lookup` returns first match; `IDAssigner` can fail/reuse | Refuse ambiguous stacks/duplicate live persistent IDs; never create a second live computer for the same `hostId`/`computerId`; log denial once with rate limiting. |

## 3. Brain bauble / Neural Interface item contract

### 3.1 Naming and registry

- Working item registry ID: `fuzziperipherals:neural_interface`, class `ItemNeuralInterface` (the **Brain
  bauble**; display name "Neural Interface"). Do not reuse P++/Plethora IDs or localized names.
  For N1 the model/item textures are reused from Plethora's MIT neural_interface assets with
  NOTICE attribution; no P++ GPL assets are used.
- Optional Baubles-compatible subclass `ItemBaublesNeuralInterface` loaded reflectively when
  Baubles Expanded is available, mirroring the existing `ItemGlasses` / `ItemBaublesGlasses`
  reflective registration pattern (`REPO:src/main/java/com/mrfuzzihead/fuzziperipherals/content/ContentRegistry.java:73-101`,
  `.../glasses/ItemBaublesGlasses.java:10-40`, `.../glasses/BaublesGlassesCompat.java:24-114`).
- Add a `NeuralModule` registered in `Modules.registerBuiltins()` after `GlassesModule`
  (`REPO:src/main/java/com/mrfuzzihead/fuzziperipherals/bootstrap/Modules.java:43-76`), gated by
  `Config.coreEnabled && Config.adaptersEnabled && Config.neuralEnabled`.
- `ContentRegistry.registerNeural()` is lazy/idempotent, registers the item and creative tab
  entry, and follows the existing recipe/registration conventions.

### 3.2 Equipment slot and Baubles integration

Resolve equipment through a new `NeuralSlot`/`NeuralSlots` abstraction (mirroring
`GlassesSlot`/`GlassesSlots`):

1. If Baubles Expanded is available, try a **dedicated `brain` Baubles slot**:
   - `BaublesNeuralCompat` (reflection-only, optional-mod isolated like
     `BaublesGlassesCompat`) registers/assigns a `brain` slot type when possible.
   - `ItemBaublesNeuralInterface` implements `IBaubleExpanded` and advertises the selected
     `brain` slot type.
2. If no dedicated `brain` slot is assigned, resolve the Baubles **`head` slot** and have the item
   advertise `"head"`.
3. **Never fall back to the vanilla helmet/armor slot.** A player wearing the neural item in a
   helmet slot has no active neural host. If Baubles/Expanded or a valid head/brain slot is
   unavailable, the item stays registered but inert and its tooltip explains that a Baubles
   head/brain slot is required.
4. Coexistence with glasses:
   - Baubles Expanded: glasses use the dedicated `glasses` slot or helmet fallback; neural uses
     `brain` or `head`. Both can be equipped simultaneously (no slot conflict).
   - Without Baubles Expanded: neural cannot be worn; glasses continue to use the helmet slot.
     No silent neural helmet fallback.
5. Equipment changes are detected by server-tick reconciliation; `onWornTick` is not the sole
   lifecycle driver because not every removal path calls `onUnequipped`. Client slot/render updates
   use the same reflection isolation as glasses; render the Baubles model in the helmet model pass
   only when worn, using the reused Plethora MIT neural model/texture assets with NOTICE
   attribution (do not reuse the `Glasses` texture assets or P++ assets).
   Explicit head-wear layering: neural runs first (`EventPriority.HIGHEST`) with a positive polygon
   offset (biased behind); glasses run after (`EventPriority.HIGH`) with a negative polygon offset
   (biased forward); both execute before the vanilla helmet pass. The existing glasses model/texture
   currently reuses the Plethora neural-interface geometry/texture and is scheduled for replacement
   later without changing this layer contract.

### 3.3 Item properties, tooltip, recipe, creative tab

- Max stack size 1; plain item registration with `ContentRegistry.CREATIVE_TAB`.
- Tooltip:
  - Unclaimed: "Unclaimed - wear to bind to you" (or equivalent).
  - Owner-bound: owner name/UUID state and computer ID; no binding/privacy tokens beyond the
    informational computer ID.
  - Inert/no-slot state: clear explanation when Baubles head/brain slot is unavailable.
  - Computer state/worn status if useful, read safely client-side; no NBT mutation on client.
- Recipe (enabled by `Config.neuralCrafting`, default `true` when feature enabled):
  - Proposed shaped 3x3: `G E G / E A E / G R G` (G = gold ingot, E = ender pearl, R = redstone,
    A = one ComputerCraft Advanced Computer component, resolved through `RecipeIngredients`/existing
    metadata helpers after checking available 1.7.10 CC item metadata).
  - Standard crafting yields a fresh unclaimed item with **no NBT copied**. No recipe copies a
    pocket computer ID or transforms an existing computer/glasses into a neural item. Exact
    ingredient helper/support is validated in N1 before registration.
  - No 1:1 reset/NBT-clearing recipe; no owner transfer recipe in v1.
- Owner binding:
  - First server-side wear claims `owner` UUID and assigns `hostId`/`computerId`; stale/copied
    stacks with another owner are inert for that player.
  - No permission-card sharing or owner transfer in v1 (recorded as deferred).
- Tick path:
  - Do not rely on `Item.onUpdate` or Baubles `onWornTick` alone: carried inventory stacks can
    receive ticks and not every unequip path calls `onUnequipped`. The server-tick
    `NeuralHostManager` re-resolves the current worn stack through `NeuralSlots` each tick and is
    the single lifecycle/tick driver (`keepAlive` only while worn; explicit removal on any
    unwear path).
  - Baubles tick hooks may forward visual/client or equip hints only; they never own computer
    creation, keep-alive or cleanup.
  - Client rendering uses the Baubles/armor model pass and has no server/gameplay authority.
- Lifecycle: death/drop/logout/dimension/unload behavior per §2.5; item NBT persists owner and
  persistent computer ID; runtime instance/session tags clear on removal.

## 4. Host abstraction and v1 player-only model

- Introduce `NeuralHost` (working interface) in `content/neural/` with host identity, owner,
  computer id, current worn state, world/location, computer lifecycle and event queue. It must not
  depend on `EntityPlayer` or `EntityPlayerMP` in its core contract.
- `PlayerNeuralHost` is the only v1 implementation: resolves the owning online player by UUID and
  re-reads the current worn stack each tick/operation. Future `MobNeuralHost` can implement the
  same interface without Baubles assumptions; mob head/equipment handling, consent and AI state
  are explicitly deferred and not implemented in v1.
- Keep `DisplayHost` (glasses display/surface protocol) separate from `NeuralHost` (host/
  ownership/computer lifecycle). The neural glasses integration uses an adapter implementing
  `DisplayHost` backed by the neural host; do not overload `DisplayHost` with control/lease
  semantics.
- `NeuralHostManager` (server tick scan, server-thread only) owns all live hosts; keys maps by
  `hostId`/`computerId`/owner UUID; clears state on server stop/reset; all callbacks/actions are
  server-thread validated. No global bearer tokens or client-authoritative state.

### 4.1 Security, consent, and audit contract

- **Owner binding and consent:** first server-side wear claims `owner` UUID; only that player may
  activate the computer, open its terminal/container, send computer packets, or bind/use glasses
  through the host. No permission-card sharing, no mob access, no automatic/silent ownership
  transfer in v1. Non-owner/copied stacks are denied and remain inert. This is the v1 consent
  rule: single-player ownership of the worn device, with no remote/third-party access.
- **Terminal/connector access:** v1 has no connector item; terminal access is through the
  server-validated debug hotkey request (`player.openGui` with container) and the container's
  revalidation. No other player/computer can request/open the neural terminal. Later connector/
  right-click paths must enforce the same owner/duplicate/rate rules.
- **Container and packet validation:** `ContainerNeuralComputer.canInteractWith` checks alive
  player, owner UUID, current worn neural stack matching hostId/owner/computerId and live
  instance/dimension; `NeuralComputer.handlePacket` rejects non-owner/non-worn senders; state/
  delete broadcasts are restricted to the owner while active; open-request packets are typed, bounded, fixed-field and rate-limited.
- **Cleanup:** deterministic removal/unload, glasses session end and clear on unwear, death,
  logout, dimension change, duplicate detection, config disable, host replacement and server
  stop; no persistent control/infection/AI state in this slice. Runtime instance/session tags are
  cleared; persistent owner/hostId/computerId/label remain.
- **Audit hooks:** `neuralAuditLog` (default false) emits rate-limited structured lifecycle/security
  messages through `FuzziPeripherals.LOG` for owner claims, activation/removal, duplicate/ambiguous
  denials, non-owner packet/terminal denials, and glasses bind/unbind. Never log terminal contents.
- **Explicit exclusions:** no `java.awt.Robot` or OS input synthesis; no always-on key/mouse
  logging or forwarding; no blind chat/whisper injection or spoofed chat identity; no
  client-authoritative gameplay state; no remote terminal opening for another player; no mixins
  in this slice; no Plethora capability/ASM/context/cost framework or copied Plethora/P++ source.
  Plethora's MIT neural item/model textures are reused for N1 with NOTICE attribution; P++ GPL
  assets are never used.

## 5. Glasses, HUD, and terminal link contract

### 5.1 Existing glasses architecture to reuse

- Globally registered per-computer `glasses` API: `GlassesModule.preInit` calls
  `LuaEnvironment.instance.registerAPI(new GlassesComputerApiFactory())`
  (`REPO:src/main/java/com/mrfuzzihead/fuzziperipherals/bootstrap/modules/GlassesModule.java:45-57`).
  `GlassesComputerApi` implements `ILuaAPI`, chooses `PocketComputerGlassesHost` or
  `ComputerGlassesHost`, builds `AdapterRegistry.peripheralFor(host, 2)`, and delegates methods;
  `startup`/`shutdown` attach/detach and activate/deactivate the host
  (`.../glasses/GlassesComputerApi.java:21-107`).
- Host ownership/session rules: `ComputerGlassesHosts` one host per computer ID with replacement
  takeover; `GlassesHostRegistry` keyed by terminal ID; `GlassesHostState` holds global/private
  surfaces, messages, HUD config and widget state; `GlassesServerEvents` performs a server-tick
  online-player scan, attach/detach, dimension cleanup, heartbeat and queued host tasks
  (`.../glasses/ComputerGlassesHosts.java:17-69`; `.../api/glasses/GlassesHostRegistry.java:9-39`;
  `.../glasses/GlassesHostState.java:26-275`; `.../glasses/GlassesServerEvents.java:27-235`).
- `GlassesNetwork` channel `fuzzip_glasses`, bounded snapshots/input/replies, auth and rate limits
  (`.../network/glasses/GlassesNetwork.java:29-121`; `GlassesCaptureEvents.java:26-139`;
  `GlassesWidgetEvents.java:47-166`; `GlassesResolutionCache.java:86-119`).
- Backhand/held binding: `BindableItem`, `HeldHands`, `HeldBindings`, `HeldBindingEvents`,
  `ItemGlasses.canBindHeld`/`bindHeld`/`wornStack`, `GlassesBindingService`, `TerminalId`,
  `ComputerBinding` (`.../content/binding/*`; `.../glasses/ItemGlasses.java:128-253`;
  `.../glasses/GlassesBindingService.java:20-153`).
- Glasses slot selection and dedicated-slot registration: `GlassesSlots`, `BaublesGlassesCompat`,
  `ItemBaublesGlasses` (`.../glasses/GlassesSlots.java:10-46`; `BaublesGlassesCompat.java:13-114`).

### 5.2 Neural host selection in the glasses API

Add a small host-family hook so **only neural computer IDs** receive a neural host:

- `NeuralComputers` server-side registry marks expected neural computer IDs **before**
  `new NeuralComputer(...)` construction; this matters because `LuaEnvironment.inject` creates
  APIs during core `Computer` construction and `GlassesComputerApi` classifies host family from
  `computer.getID()` (audit: `Computer.java:355-366`; `LuaEnvironment.java:77-87`;
  `GlassesComputerApi.java:30-44`).
- Extend glasses host selection (via a small `ComputerHostResolver` hook registered by
  `NeuralModule`, or an explicit neural-id check in `GlassesComputerApiFactory`/`GlassesComputerApi`)
  so a neural computer ID gets `NeuralComputerGlassesHost extends ComputerGlassesHost`.
- `NeuralComputerGlassesHost` rules:
  1. `refreshSession` requires an active worn neural host for this `computerId`, owned by the
     authorized player; end session/send clears when neural is unworn, removed, replaced, dead,
     logged out or duplicated. It may not keep serving from glasses alone.
  2. `acceptsUser` requires `super` plus player UUID == neural owner and current worn neural stack
     matching hostId/computerId. Reject non-owner players even if they wear copied glasses bound
     to the same computer ID/terminal.
  3. Preserve the existing one-host-per-terminal (`GlassesHostRegistry`) and one-host-per-computer
     (`ComputerGlassesHosts`) takeover/refusal rules; a neural host must not silently steal a
     terminal owned by another host.
  4. Unregister on host deactivation/unwear; clear host state/surfaces/caches and client state per
     existing glasses rules. Surfaces remain ephemeral; scripts rebuild on attach.
- Existing `glasses` API methods become available to Lua scripts running on the neural computer
  through the normal `ILuaAPIFactory` injection. No new HUD packet type, renderer or capture
  protocol is introduced; bump/change only if tests reveal a missing lifecycle hook.

### 5.3 Glasses-to-neural binding via Backhand-compatible linking

Use existing item binding semantics and extend them minimally for the neural target:

- `ItemGlasses.canBindHeld`/`bindHeld` gain a neural item branch:
  - validate the target neural stack is the player's worn/held owned neural interface with an
    assigned positive `computerId` and no ambiguous duplicate;
  - call `GlassesBindingService.bindStack(glassesStack, neuralComputerId)` preserving `openp.guid`
    and existing computer binding rules; send clear chat feedback ("Glasses bound to Neural
    Interface <computerId> (terminal <id>)");
  - reject unclaimed, non-owner, copied/ambiguous or inert neural items with feedback and no NBT
    mutation.
- `ItemNeuralInterface` implements `BindableItem`:
  - `canBindHeld` accepts `ItemGlasses` targets (side-safe, before mutation);
  - `bindHeld` validates owner/duplicate/claim state and binds glasses to the neural computer ID;
  - `wornStack(player)` resolves `NeuralSlots.worn(player)` so `HeldBindings.tryPairWorn` works
    for a worn neural item + held glasses;
  - registered through `HeldBindings.registerBindable(ContentRegistry.neuralInterface)` in
    `NeuralModule.preInit`.
- Backhand compatibility comes from `HeldBindings`/`HeldHands`: `HeldHands.heldStacks` resolves
  active hand then offhand; `BackhandHands` is only loaded when Backhand is present; without
  Backhand only vanilla main-hand/offhand rules apply. No new Backhand runtime dependency or
  class-loading requirement.
- Worn-to-worn pairing: current `HeldBindings.tryPair` only pairs held stacks or a worn bindable
  against held targets (`REPO:src/main/java/com/mrfuzzihead/fuzziperipherals/content/binding/HeldBindings.java:71-168`).
  Add a generic worn-to-worn pairing step (for example, sneak-right-click air with empty hands
  tries registered bindables' `wornStack` against each other) so a worn neural item and worn
  glasses can pair without a new item. Document this as a required extension in the binding
  milestone; if deferred, tests/manual docs must call out held-only pairing.
- Use existing item NBT keys: glasses terminal `openp.guid` (`TerminalId`) and
  `fuzziperipherals_bound_computer` (`ComputerBinding`) pointing at the neural `computerId`. No raw
  UUID bearer tokens or new terminal/session keys are introduced.
- Binding order prerequisite: the neural item must be claimed/active (worn) so it has a fresh
  `computerId`; binding an unclaimed/held-only neural item is rejected with guidance to wear it.

### 5.4 Keyboard and input controls

- **Neural terminal input:** v1 keyboard/mouse input goes only through the CC terminal widget in
  the opened `GuiNeuralComputer` screen, exactly like a pocket/standard CC computer. The client
  sends CC terminal key/mouse events only while that screen is open; closing the screen stops
  input. No always-on capture, no global key listener forwarding and no `java.awt.Robot`.
- **Glasses HUD input:** linked glasses keep the existing explicit `glasses`/wireless keyboard
  capture flow and rate/auth limits (`GlassesCaptureEvents`, `GlassesWidgetEvents`); the neural
  computer does not add a second input route or intercept keys while the glasses overlay is
  closed. Direct-computer keyboard terminal mode remains deferred.
- **No remote input injection:** scripts on the neural computer receive only normal CC terminal
  input from the local screen; no API injects keys/mouse/chat into players or the client game in
  v1.

## 6. Storage and addon/module boundary recommendation

### 6.1 Constraints

- 1.7.10 has no Forge capabilities or `IItemHandler`; FuzziPeripherals' adapter engine and module
  bootstrap are the extension points. Do not port Plethora's `IModuleContainer`/`IContext`/
  `ICostHandler`/ASM annotation framework, capability providers, or NBT-deserialize-per-read
  item inventory.
- `AdapterPeripheral.equals` compares method-name arrays and target identity
  (`REPO:src/main/java/com/mrfuzzihead/fuzziperipherals/core/adapter/AdapterPeripheral.java:225-234`);
  dynamically changing a peripheral's method list causes CC attach/detach churn.
- V1 ships **no installable module items/slots/GUI**. Reserve naming/storage space only.

### 6.2 Ranked options

| Rank | Option | Pros | Cons / verdict |
|---:|---|---|---|
| **1 (recommended)** | **Lightweight internal `NeuralAddon`/module seam** | Explicit registry keyed by stable module ID / item mapping; host stores bounded module IDs/data; fixed Lua method set with `getCapabilities`/`listModules`/`hasModule` returning empty/false in v1; per-host allowlists/global blacklist; quotas and prune-on-remove; no capabilities/ASM/context/cost framework. Fits adapter engine and future fixed neural control modules. | Needs a small new registry/data contract; concrete module items/slots/GUI/install UX intentionally deferred; requires tests for quotas, removal/stale handles and method gating. |
| 2 | **No module composition; fixed built-in features only** | Smallest implementation; no addon/data quotas; config flags gate features. | Least extensible; adding neural control/nano modules later requires reopening API and data design; does not preserve Plethora's module concept well. |
| 3 | **Adapter-per-module / dynamic method surfaces** | Natural if each module adds adapter methods/objects. | Rejected: method-name `equals` churn, collision/priority rules, docs instability, dynamic attach/detach and addon-loaded classes; more complexity than v1 needs. |
| 4 | **Plethora capability/ASM/context/cost framework** | Closest source parity. | Rejected: Forge capabilities/IItemHandler absent on 1.7.10; ASM annotation bytecode generation and context framework not portable; cleanroom policy prohibits copying the framework; high security/complexity cost. |

### 6.3 Storage contract and deferred decisions

- Keep item NBT under `fuzziperipherals_neural`; reserve `modules` compound for bounded module
  IDs/data in a future slice; no module inventory serialization in v1.
- Future addon storage must: use explicit bounded schema/versioning; cap module count, ID/string
  length and per-module data bytes; prune data on removal (fix Plethora's leak); avoid
  `ItemStack.loadItemStackFromNBT` in every getter/read path; cache/dirty-sync; never store
  arbitrary Lua/userdata.
- Still undecided for a later addon implementation: module item form (single damage subtypes vs
  separate items), storage slots vs item NBT inventory vs host-only registry, install/remove UX,
  client sync, module data schema/permissions, addon API publication, and whether modules attach
  as additional CC side peripherals. Record these as open decisions, do not implement in v1.

## 7. Lua / API / event contract v1

### 7.1 Lua surface

The neural interface is a real CC computer (`ComputerFamily.Advanced`, terminal 39x13). Scripts
running on it use:

1. **Standard CC APIs** (`os`, `fs`, `shell`, `computer`, `peripheral`, etc.) from the hosted
   `ServerComputer`.
2. **Existing `glasses` global API** injected by the glasses module's `GlassesComputerApiFactory`
   for the HUD/surface methods when glasses are bound to the neural computer ID; methods are
   exactly those on `GlassesHostAdapter` (`sync`, `getSurface`, `addText`, `addButton`,
   `addTextField`, `addMessage`, `getWidgetFocus`, etc.) with existing caps/auth.
3. **New `neural` global API** (adapter-backed, mirroring `GlassesComputerApi`/`GlassesHostAdapter`),
   available on neural computers via `ILuaAPIFactory`/`NeuralComputerApiFactory`; non-neural
   computers must not receive functional neural methods (inert/absent per verified factory
   behavior). Proposed v1 methods:
   - `getComputerId()` -> number
   - `getHostId()` -> string (owner-only diagnostic; not for binding)
   - `getOwner()` -> string (friendly owner display name; UUID fallback) and `getOwnerId()` -> string (stable owner UUID)
   - `getLabel()` -> string / `setLabel(label)` -> string (bounded length, server-side sync)
   - `isWorn()` -> boolean (host active state)
   - `isBoundToGlasses()` -> boolean
   - `getBoundGlassesTerminal()` -> string or nil (formatted terminal GUID, no secrets)
   - `getCapabilities()` -> table (e.g. `host = "player"`, `computer = true`, `glasses = true`,
     `modules = false` in v1)
   - Module-specific methods are not exposed in v1; future names must be additive and
     capability-gated, never rewrite the fixed method array dynamically.
   - No entity-control/neural control methods in v1 (phase 2).
4. **No new side peripheral in v1.** The host is the computer itself; future module/peripheral
   addons may register side peripherals according to the deferred addon design.

### 7.2 Events and packets

- Standard CC events (`startup`, `shutdown`, `peripheral`, timers) apply normally.
- Host lifecycle is implicit in the computer's runtime: the computer only exists while worn, so no
  invented attach/detach control events are required. Add one bounded event if binding changes
  while running: `neural_link_changed` queued to the neural computer when its glasses binding
  changes (args: `bound:boolean`, `terminalId:string|nil`, `computerId:number`). No raw key/mouse,
  chat, remote-control or action events in v1.
- Terminal-open transport: new bounded C2S message on a new `fuzzip_neural` channel (fixed fields,
  no NBT; sender/player identity comes from the network handler, not payload). Server validates
  online/alive/worn/owned/active host, rate-limits (per-player/token bucket configured by
  `neuralOpenRequestsPerSecond`, default 2/s), activates/turns on if needed, then opens the
  `NeuralComputer` container via `player.openGui` with a unique GUI ID and the live `instanceId`
  in the integer args. No client-chosen computer/instance/target IDs and no forced open on another
  player.
- All gameplay/world/player/NBT mutations are server-thread; adapter methods use `@Asynchronous`
  / `MainThread` patterns as existing adapters do (`AdapterPeripheral.java:141-168`;
  `MainThread.java:22-46`). Packet/snapshot bounds follow existing glasses caps; no unbounded
  payloads or static maps.

## 8. Terminal GUI and debug hotkey contract

- **GUI ID**: add a new GUI ID branch to the single registered `FuzziGuiHandler`
  (`REPO:src/main/java/com/mrfuzzihead/fuzziperipherals/core/gui/FuzziGuiHandler.java:22-67`,
  registered by `CoreModule.java:47-55`) before tile lookup. Do not register another handler.
- **Server GUI element**: `ContainerNeuralComputer implements IContainerComputer`, holding
  owner/hostId/instanceId and no item slots (or a minimal layout if needed later). `canInteractWith`
  requires player alive, player UUID == owner, currently worn neural stack matching hostId/owner/
  computerId, live instanceId and same world/dimension; it fails/refuses on unequip/death/copy/
  replacement. `getInstanceID()` returns the live instance ID so CC file uploads use the existing
  container check.
- **Client GUI element**: `GuiNeuralComputer extends GuiComputer` (using its protected constructor
  with `ComputerFamily.Advanced`, an `IComputer`, 39 and 13), implementing `IComputerGui` with
  `getComputerInstanceID()`; it resolves/creates the client `ClientComputer` by the instance ID
  passed through `openGui` args. Do not rely on item NBT copy arrival timing (`GuiPocketComputer`
  reads NBT at construction; audit race). Use `WidgetTerminal` behavior inherited from
  `GuiComputer` at 39x13; no extra overlay/widgets in v1.
- **Hotkey**: new client key binding (category `FuzziPeripherals`, default key `N`, config-gated
  by `neuralDebugHotkeyEnabled`, runtime rebindable) registered through `ClientRegistry` with lang
  keys, plus a client tick/input listener. No existing `KeyBinding`/`InputEvent` infra exists on
  main; add it isolated in client packages and gate on `Config.neuralEnabled`. Pressing sends the
  C2S open request only if a worn neural item exists locally; the server is authoritative and
  opens the GUI. Never call `Minecraft.displayGuiScreen` directly as the release path.
- **Later terminal-open options** (deferred, recorded for follow-up): dedicated neural connector
  item like Plethora, right-click-style GUI/connector workflow, wireless keyboard direct-computer
  terminal mode, and automatic/glasses-driven terminal opening. None are implemented in v1.

## 9. Config contract

New `[neural]` category in `Config` (idempotent, comment-documented, config GUI auto-enumerates
categories per `FuzziConfigGui.java:18-44`; follow the existing config lang-key convention and
update `docs/CONFIG.md`):

| Key | Default | Range/type | Meaning |
|---|---:|---|---|
| `neuralEnabled` | `true` | boolean | Master feature gate; module only loads when core/adapters/neural enabled. Enabled by default. |
| `neuralCrafting` | `true` | boolean | Registers the Brain/neural recipe when the module loads. |
| `neuralDebugHotkeyEnabled` | `true` | boolean | Enables the initial debug terminal-opening hotkey (effective only when `neuralEnabled`). |
| `neuralOpenRequestsPerSecond` | `2` | int 1..10 | Server rate limit for terminal-open requests per player. |
| `neuralAuditLog` | `false` | boolean | Logs owner claims, activation/removal, duplicate denials, non-owner packet/terminal denials and bind/unbind events through the existing mod logger, rate-limited; disabled by default. |

- `neuralBaublesEnabled` is not needed: Baubles integration is optional/reflection-only and
  mandatory for the item to function; no helmet fallback. If a toggle is desired later, mirror
  `glasses.baublesEnabled`; do not add silent armor fallback.
- Registered by K0: `maxModules` (`neuralMaxModules`, default 5, range 1-32),
  `maxModuleDataBytes` (`neuralMaxModuleDataBytes`, default 4096, range 256-65536),
  `moduleAllowlist` and `moduleDenylist`; see [`CONFIG.md`](CONFIG.md).
- Registered by K1 for the player-host neural control module: `controlEnabled` (default true, opt-out),
  `controlMaxActionsPerSecond`, `controlActionCooldownTicks`, `controlLookMaxPitch`,
  `controlLaunchMaxPower`, `controlWalkRange`, `controlWalkMaxSpeed` and `controlUseMaxDuration`;
  `controlEnabled` is an opt-out master gate (default true) and K2 additionally requires an installed physical
  Neural Control Chip item; see [`CONFIG.md`](CONFIG.md) and the K1/K2 status in
  [`KINETIC-MODULES-IMPLEMENTATION-PLAN.md`](KINETIC-MODULES-IMPLEMENTATION-PLAN.md).
- Registered by K2 for the physical Peripheral Bay module: `rackSlots` (Config `neuralRackSlots`,
  default 3, range 1-6); see [`CONFIG.md`](CONFIG.md).
- Registered by K3 for mob hosts and advanced neural control actions: default-off gates
  `controlTeleportEnabled`, `controlExplodeEnabled`, `controlShootEnabled`, `controlPropelEnabled`
  and `controlTargetingEnabled`, plus `controlTeleportRange=8.0` (1-32),
  `controlShootMaxPotency=1.0` (0.1-4), `controlPropelMax=2.0` (0.1-10) and
  `controlTargetRange=32.0` (1-64); see [`CONFIG.md`](CONFIG.md).

## 10. Phased milestones and acceptance criteria

### N0 — Design lock (this goal)
- Deliver this plan; no production/prototype code.
- Record decision overrides in docs (see §11).
- Acceptance: this document is complete and cites verified CC-Legacy 3.5/3.7 and repository
  sources.

### N1 — Brain item, slot, config, registry shell (implemented on `feature/neural-interface-n1`)
- Added `NeuralModule` after `GlassesModule`, `Config [neural]` keys (originally defaulting
  `neuralEnabled=false` while experimental; now `neuralEnabled=true` and `neuralAuditLog=false`),
  `ContentRegistry.registerNeural()`, `ItemNeuralInterface` plus the
  reflective `ItemBaublesNeuralInterface`, `NeuralSlot`/`NeuralSlots`/`BaublesNeuralCompat`
  (`brain` preferred else `head`, no helmet fallback), `NeuralNbt`, tooltip/creative-tab/recipe
  skeleton (Advanced Computer item meta 16384, fresh output, no NBT copy), reused Plethora MIT
  textures + NOTICE update, the `neural` `NeuralHostAdapter`/`NeuralComputerApi` stub and
  generated `docs/reference/neural.md` + index row.
- Unit tests: slot resolution/fallback-absence/glasses coexistence, NBT round-trip and invalid/
  partial tags, tooltip states, recipe fresh output/no ID, registration/module/config gating,
  creative tab, Baubles optional reflection/isolation, API adapter metadata/registry, bundled
  assets. N1 game-test registration/recipe checks added in `NeuralChecks`. Explicit head-wear
  layering is locked by `HeadWearRenderLayerTest`: neural first/biased behind, glasses after/biased
  forward; glasses model/texture replacement remains deferred.
- Validation on `feature/neural-interface-n1`: `./gradlew check` green (1431 unit tests, coverage,
  checkstyle, spotless, docs verification); `./gradlew gameTestServer` green with 2119/2119 game
  checks passed (`FUZZIPERIPHERALS_GAMETEST_OK`), including N1 neural module/item/adapter/Baubles
  brain-slot/recipe checks.

### N2 — Item-hosted `NeuralComputer` and host manager lifecycle (implemented on `feature/neural-interface-n2`)
- Implemented `NeuralComputer extends ServerComputer` (Advanced 39x13), `NeuralHosts` live registry
  integration, `PlayerNeuralHost`, and server-thread `NeuralHostManager`.
- `NeuralHostManager` scans online players on `ServerTickEvent.END`, activates only while worn,
  claims owner/hostId on first wear, allocates/validates fresh persistent computer IDs (positive
  allocation + save-dir mount + live-registry collision checks), registers `NeuralComputer` without
  a block position, keeps alive while worn, and deterministically removes on unwear, death, logout,
  dimension change, world unload, config disable, host replacement and server reset. Duplicate
  stacks are detected across online holders' inventory/armor/Baubles and reject/deactivate without
  sharing a computer ID. NBT session/instance reuse is validated against `NeuralComputer`
  class/identity/owner/CID; foreign registry entries are never adopted.
- `NeuralComputer` overrides packet handling and state/delete sends so only the active, worn owner
  can mutate or receive neural terminal state; label changes sync back to item NBT and mark the
  inventory dirty only on change; audit hooks honor `neuralAuditLog`. `PlayerNeuralHost` exposes
  live owner/hostId/CID/label/worn/capabilities to the `neural` API; glasses status reports false /
  no terminal until N4 (superseded by the N4 link/HUD implementation below).
- Unit tests: fresh IDs/allocation failure retry, session/instance reuse and foreign entry
  guards, corrupt/missing/partial NBT, owner claim/mismatch, duplicate stack rejection, label
  dirty sync, unwear/death/logout/dimension/world-unload/config-disable/reset cleanup, owner-only
  packet/state/delete behavior, live API wiring and no-client-class safety. Game tests: N2
  `NeuralChecks` real dedicated server registry/host lifecycle, duplicate refusal, unwear
  cleanup and selftest neural checks.
- Validation on `feature/neural-interface-n2`: `./gradlew check` green (1455 unit tests, coverage,
  checkstyle, spotless, docs verification); `./gradlew gameTestServer` green with 2134/2134 checks
  passed (`FUZZIPERIPHERALS_GAMETEST_OK`). Tooltip polish: owner display uses cached ownerName or
  online player name (UUID fallback); computer display uses the item/computer label or numeric id
  fallback.

### N3 — Terminal GUI + debug hotkey (implemented on `feature/neural-interface-n3`)
- Added the `fuzzip_neural` C2S `NeuralOpenRequestMessage` (fixed one-byte protocol version, no target id)
  and `NeuralNetwork` server handler; server-side `NeuralTerminalService` validates enabled config,
  online/alive/worn owner + active host + dimension, enforces per-player `neuralOpenRequestsPerSecond`
  rate limiting, sends owner-only state, and opens the live instance id through `openGui`.
- Added `ContainerNeuralComputer implements IContainerComputer` (slotless, revalidated every tick by
  Forge; closes on unequip/death/dimension/copy/config-off/reset), the unique `FuzziGuiHandler` neural
  GUI ID branch, `GuiNeuralComputer extends GuiComputer` at 39x13 Advanced with `IComputerGui`,
  `NeuralTerminalClient` ClientComputer resolution/state request, and the config-gated client debug
  key binding (`Open Neural Terminal`, default `N`, rebindable, no direct client-side displayGuiScreen).
  The open request also turns an off neural computer back on, so the hotkey is the recovery path after
  `Ctrl+T` shutdowns.
- Unit tests cover packet codec/bounds, open flow GUI args, owner/worn/config/dimension denial,
  rate limiting, container validation, server GUI factory and network handler; game tests cover
  dedicated-server container creation/rejection and unwear cleanup. Manual validation uses the
  existing neural computer ID 34 for Lua programs.
- Validation on `feature/neural-interface-n3`: `./gradlew check` green (1469 unit tests, coverage,
  checkstyle, spotless, docs verification); `./gradlew gameTestServer` green with 2139/2139 checks
  passed (`FUZZIPERIPHERALS_GAMETEST_OK`).

### N4 — Glasses link and HUD (implemented on `feature/neural-interface-n4`)
- Added `NeuralComputers` expected computer-ID registry (marked before `NeuralComputer`
  construction), the `ComputerHostResolver` hook, `NeuralComputerGlassesHost` owner/worn lifecycle,
  and `GlassesComputerApi` selection of `NeuralComputerGlassesHost` only for expected neural IDs
  while fixed, pocket, and debug hosts remain unchanged.
- `NeuralComputerGlassesHost` requires an active worn neural owner matching owner/hostId/computerId;
  `acceptsUser` is owner-only, copied glasses/non-owners are denied, terminal takeover is refused,
  and the session/surfaces/caches/client clear on neural unwear, death, logout, dimension change,
  duplicate detection, config disable, or host loss. No new HUD/network protocol was added and
  surfaces remain ephemeral.
- Binding: `ItemGlasses` neural branch, `ItemNeuralInterface implements BindableItem` registered
  in `NeuralModule`, shared `NeuralGlassesBinding` validation/binding path, and `HeldBindings`
  worn-to-worn pairing while sneaking with empty hands. Supported paths: held glasses + held neural
  (main/offhand, Backhand optional), worn neural + held glasses, worn glasses + held neural, and
  worn-to-worn. Existing `openp.guid` terminal and `fuzziperipherals_bound_computer` keys are
  preserved. Disabled module, no Baubles slot, unclaimed/non-owner/not activated, duplicate, or
  conflicting active host rejections send chat feedback and do not mutate NBT. Success feedback is
  `Glasses bound to Neural Interface <computerId> (terminal <formatted>)`; same-computer repeat
  feedback is `These glasses are already bound to Neural Interface <computerId>`.
- `neural_link_changed` is queued to the attached neural computer when the binding changes while
  running: args `bound:boolean`, `terminalId:string|nil`, `computerId:number`; unbound sends
  `terminalId` nil. Initial computer startup does not emit a spurious link event.
- `PlayerNeuralHost.isBoundToGlasses()`/`getBoundGlassesTerminal()` now reflect worn-or-carried
  bound glasses; `getCapabilities().glasses` is now `true` (`host=player`, `computer=true`,
  `glasses=true`, `modules=false`).
- The Lua `glasses` global API is available on neural computers through the existing
  `GlassesComputerApiFactory`/adapter/HUD/network/renderer/capture path; there is no new protocol
  and it remains dedicated-server safe.
- Validation on `feature/neural-interface-n4`: `./gradlew check` green (1499 unit tests, coverage,
  checkstyle, spotless, docs verification); `./gradlew gameTestServer` green with 2161/2161 checks
  passed, including N4 real glasses + neural binding, HUD, link event, copy denial, and cleanup
  checks. Manual validation must use the existing neural computer ID 34 for all neural Lua
  programs.

### N5 — Docs, hardening, smoke, and release (implemented on `feature/neural-interface-n5`)
- Bundled `/fuzzip/examples/neural.lua` and `/fuzzip/examples/neural_glasses.lua`, mounted through
  `FuzzipResourceMount` and listed in the bundled Lua README; fixed the existing `/fuzzip/docs`
  no-argument handling and added shell-resolution checks for the bundled examples.
- Extended `/fuzziperipherals selftest` neural checks (module, adapter, item, `BindableItem`, and
  packaged examples) and neural recipe checks.
- Added the `IModule.serverStopping` lifecycle hook and `ModulePhase`/`ModuleRegistry` dispatch via
  `CommonProxy`/`FuzziPeripherals`: `NeuralModule.serverStopping` resets `NeuralHostManager`,
  `NeuralTerminalService`, and `GlassesServerEvents`; `GlassesModule.serverStopping` resets glasses
  events.
- Added unit tests for server-stopping cleanup, config category/GUI presence, no-Baubles and
  no-Backhand isolation, and neural recipe ore dictionary/crafting/no-NBT output.
- Updated all §11 documentation; no new config keys, HUD protocol, or network protocol was added.
- Validation on `feature/neural-interface-n5`: `./gradlew check` green (1506 unit tests, coverage,
  checkstyle, spotless, docs verification); `./gradlew gameTestServer` green with 2171/2171 checks
  passed (selftest 40 passed/0 failed, including neural recipe/selftest checks); `./gradlew
  runServer25 -PsmokeTest` green with `FUZZIPERIPHERALS_SMOKE_TEST_OK`. Manual validation must use
  neural computer ID 34 for all neural Lua programs.
- No addon modules or neural control actions in N1–N5; they remain phase 2 after this contract is proven.

### Phase 2 (K0-K5b implemented; K6 hard-deferred, K7+ deferred)
- K0 neural module seam and storage are implemented and automated-validated on
  `feature/neural-modules-k0` (manual validation complete on computer 34); see
  [`KINETIC-MODULES-IMPLEMENTATION-PLAN.md`](KINETIC-MODULES-IMPLEMENTATION-PLAN.md).
- K1 player-host neural control module (five safe self-control actions, automatic owner/wearer
  self-permission, budgets/cooldowns, deterministic cleanup) is implemented and
  automated-validated on `feature/neural-modules-k1` (manual validation complete on computer 34).
- K2 adds physical `neural_control_chip`/`peripheral_bay` module items, the owner-only Neural Module Bay
  GUI (GUI id 51), the physical Neural Control Chip requirement under the opt-out `[neural]
  controlEnabled=true` master gate (default true), and the Peripheral Bay fixed `list`/`wrap` hardware surface with
  explicit rack-registered block hardware and NBT hardware preservation; implemented on
  `feature/neural-modules-k2` (automated validation covered; manual validation pending on computer
  34).
- K3 adds persistent custom per-entity mob neural slots (Forge entity data, not head armor; any
  non-player entity including children; right-click attach/eject/death drop; tamed/owned owner
  restriction; head render where supported), claim on wear/attach or first non-sneak right-click/
  open (first right-click claims and opens the Neural Module Bay with chat confirmation; tooltip
  `Unclaimed - wear or right-click to claim`), the temporary debug-only
  `neural_debug_connector` mob terminal opener (GUI id 53; owner/range 8 blocks/dimension/lifetime/
  held-connector checks), mob capabilities `host=mob`/`computer=true`/`glasses=false`/`modules=true`,
  single-host owner-bound implicit permission (one interface = one host/computer; no cards/leases/
  Lua attach API; player K0-K2 unchanged), and the 17-method neural control surface: existing `look`/
  `launch`/`swing`/`use`/`walk`, new safe `disableAI`/`enableAI`/read-only `isWalking`, and
  config-gated `teleport`/`explode`/`shoot`/`propel`/`setTarget`/`setAttackTarget`/
  `setMovementTarget`/`setTurnAngle`/`toggleJumping` behind default-off gates with accompanying
  range/potency/propel/target config keys. Advanced actions are audited and share budget/cooldown
  with host capability/protection/range/LOS validation; AI/navigation/target/look/jump overrides
  are runtime-only transient state restored on all source/module/host invalidation paths, with no
  entity/module NBT persistence of AI disable and no rollback of committed effects; disabled/missing
  module entries remain inertly preserved without auto-prune. Implemented on
  `feature/neural-modules-k3` (automated validation covered; manual validation pending on computer
  34) with updated `neural_control.lua` and new `neural_mob.lua` examples.
- K4 (implemented on `feature/neural-modules-k4`) makes the neural control module useful by default and interactive in the real world:
  flip the five K3 advanced gates to default `true` (opt-out), add opt-out
  `controlSwingAttackEnabled=true` and `controlUseWorldInteractionEnabled=true`, implement real
  player/mob `swing` entity attacks (block digging deferred to K5a), and implement player-host real
  `use` item/block/entity interactions including bow charge/release, food/potion completion and
  protected block placement; add explicit default-on and opt-out unit/game/manual test runs.
- K5a (implemented on `feature/neural-modules-k5a`) adds deferred interaction: block digging via
  dedicated `dig`/`stopDigging` methods and mob `use` via explicit capability paths (food/bow),
  with opt-out `controlDiggingEnabled=true` and `controlMobUseEnabled=true`. K5b (implemented on
  `feature/neural-modules-k5b`) adds the AI/host-control expansion on the neural control module (54
  fixed methods: ungated budget-free queries, movement/steering, combat, opt-out self-only vitals
  with `controlVitalsEnabled=true`, mobility capabilities, and ghast/snow golem shoot + boat
  propel extensions) with all K5b gates opt-out true; the K6 external-mod neural control capability seam
  is hard-deferred and not planned. Hybrid CC side-peripheral exposure/chip-style
  bridge modules are deferred to K7/later. Cross-player consent/remote terminal control, multi-host/
  swarm leases, remote input/chat and infection/swarm remain deferred to K7 or later per
  [`KINETIC-AUGMENT-DELTA.md`](KINETIC-AUGMENT-DELTA.md); no `java.awt.Robot`, keylogging, blind
  chat injection or client-authoritative control. Nano/swarm partial merge remains deferred.

## 11. Required documentation updates (at implementation time)

| Doc | Required update |
|---|---|
| `docs/NEURAL-INTERFACE-IMPLEMENTATION-PLAN.md` | This plan: keep status/progress current as milestones land. |
| `docs/NEURAL-INTERFACE-SPIKE.md` | Link to this plan; note Option 3 supersedes the earlier Option 1 recommendation. |
| `docs/GLASSES-IMPLEMENTATION-PLAN.md` | Update §2.5 "Future neural host" and §4 "Neural interface..." to record Option 3 (item-hosted computer + Brain bauble) and the glasses host hook; update W6/phase wording from deferred external `neural_link` recommendation; reconcile "head slot reserved for future neural interface" with `brain`/`head` Baubles slot and no helmet fallback; update Backhand notes. |
| `docs/ROADMAP.md` | Update Phase 6 task 6.13 from deferred to planned neural implementation; add milestone subtasks/status/acceptance; keep neural control/nano phase 2 deferred. |
| `docs/FEATURE-MATRIX.md` | Add neural interface computer / Brain bauble / terminal / glasses link rows; update P++ smart-helmet/nano and Plethora neural notes to point here; record owner-only/player-only v1 scope. |
| `docs/CONTENT-CATALOGUE.md` | Add item `fuzziperipherals:neural_interface`, Baubles brain/head slot contract, no block, global `neural` API + existing `glasses` API, config keys, creative tab/recipe/assets/examples, API/event method catalog. |
| `docs/CONFIG.md` | Add `[neural]` section with all keys/defaults/ranges/restart semantics and config GUI/lang-key convention note. |
| `docs/EXTERNAL-REFERENCES.md` | Update Plethora neural interface + kinetic row/link to this plan; keep cleanroom rule, no framework/code copy; link P++ kinetic delta. |
| `docs/KINETIC-AUGMENT-DELTA.md` | Link phase 2 of this plan; keep partial-merge scope and exclusions. |
| `docs/PLAN.md` | Append decision log row for Option 3 selection, player-only v1, Baubles brain/head no helmet fallback, fresh CID/worn-only, owner-only, debug hotkey, glasses link; update T5/deferred wording. |
| `docs/TESTING.md` | Add neural unit/game/smoke/selftest rows for slot/owner/copy/lifecycle/terminal/glasses/optional-mod paths. |
| `docs/MANUAL-TESTING.md` | Add checklist: hotkey open, terminal I/O/close, owner claim/denial/copy, Baubles brain/head/no-helmet, glasses coexistence, Backhand/held/worn binding, HUD, unequip/death/dimension/logout cleanup, no-Baubles/no-Backhand. |
| `docs/reference/index.md` + `docs/reference/neural.md` | Add `NeuralHostAdapter` import/page to `DocGenerator` (manual imports/page list and index row; note existing missing `glasses_debug` index row if encountered) and generate via `./gradlew generateDocs`; do not hand-edit generated pages. |
| `docs/README.md` | Add this plan to the read-in-order/doc index table and update status summary. |
| `docs/TERMINAL-GLASSES-ANALYSIS.md`, `docs/WEARABLES-SPIKE.md` | Historical references; add a pointer/note only if their decisions conflict, otherwise link from this plan. |
| `NOTICE` / assets | Updated: Plethora MIT neural interface item/model textures are reused under their MIT license with NOTICE attribution; model geometry follows Plethora's neural interface model. No P++ GPL assets/code and no Plethora framework code is copied. |

## 12. Test strategy summary

- **Unit tests** (JUnit 5, plain JVM): equipment slot resolution (`brain` preferred, `head`
  fallback, inert without Baubles, never armor/helmet), glasses coexistence, NBT round-trip,
  recipe no-NBT-copy, owner claim/denial, host identity/duplicate rules, session/instance/CID
  reuse guards, lifecycle transition matrix, label dirty-sync, config gating, optional mod
  reflection/isolation, packet encode/decode/bounds/auth/rate limits, container `canInteractWith`,
  glasses host selection and owner checks, binding service and held/worn pairing, adapter
  metadata/docs args/returns/events.
- **Game tests** (`src/gameTest`, real dedicated server + real CC computer): real `NeuralComputer`
  registry add/keepAlive/remove, hotkey/openGui/container/terminal close flow, real glasses item
  binding and HUD surface, death/logout/dimension/logout cleanup, copy/duplicate refusal, config
  off, no-Baubles/no-Backhand environment, no client classes on dedicated server, module
  registration/`/fuzziperipherals modules`, selftest checks.
- **Smoke/CI**: `./gradlew check` (unit + game compile + coverage floor), `verifyDocs`, game-test
  server, `runServer25 -PsmokeTest`, dedicated-server + client smoke.
- **Manual**: `MANUAL-TESTING.md` neural checklist per N1–N5, including real client hotkey/GUI,
  glasses HUD/input capture (existing glasses track), slot/renderer, Backhand offhand, Baubles
  Expanded dedicated `brain` slot vs `head` fallback, optional-mod absent paths.

## 13. Installation prerequisites and open items

1. **CC version reconciliation:** compile dependency is 3.7.0 (`dependencies.gradle:37`), mod
   declares minimum `3.5.0` (`FuzziPeripherals.java:21`) and README says `[3.5.0, )`
   (`README.md:56`). Decide before N1 whether to bump the declared minimum to 3.7.0 or validate
   against 3.5.0; keep API usage isolated in the neural host helper.
2. **Working names (N1 implemented):** registry ID `fuzziperipherals:neural_interface`, display
   name "Neural Interface" (Brain bauble); no P++/Plethora IDs reused.
3. **Recipe ingredients (N1 implemented):** shaped `G E G / E A E / G R G` with Advanced Computer
   block item metadata 16384, gold ingots, ender pearls and redstone; fresh unclaimed output, no
   NBT/computer-ID copy.
4. **Default feature gate:** `neuralEnabled=true` by default and `neuralAuditLog=false` by default;
   `-Dfuzziperipherals.debug=true` still forces it on for game-test registration checks.
5. **Owner claim/transfer:** first-wear claim with no transfer/unbind is locked for v1; admin
   recovery/transfer is not designed.
6. **Worn-to-worn binding:** required generic extension in `HeldBindings` (§5.3); confirm whether
   held-only pairing is acceptable to defer if schedule slips.
7. **Addon boundary:** ranked recommendation in §6 is locked as guidance only; concrete modules
   remain undecided/deferred per user decision.
8. **Phase 2:** K0-K2 player-host module seam, neural control module, physical module items/Neural Module
   Bay GUI and Peripheral Bay are implemented; K3 mob hosts and advanced neural control expansion are
   implemented (persistent custom mob slot, claim flow, debug connector GUI id 53, mob capabilities
   `host=mob`, 17-method neural control surface with default-off advanced gates, runtime-only AI/navigation
   cleanup); K4 is implemented as opt-out advanced defaults plus real `swing`/`use` world interaction;
   hybrid CC side-exposure is deferred to a later milestone; no cross-player control in this slice.

## 14. Critical source files for implementation

- `src/main/java/com/mrfuzzihead/fuzziperipherals/content/glasses/GlassesComputerApi.java` -
  global per-computer `glasses` API lifecycle; add neural host-family selection/hook.
- `src/main/java/com/mrfuzzihead/fuzziperipherals/content/glasses/ComputerGlassesHost.java` -
  computer-id host session/takeover rules; subclass/override for owner-only worn neural host.
- `src/main/java/com/mrfuzzihead/fuzziperipherals/content/glasses/GlassesSlots.java` and
  `BaublesGlassesCompat.java` - slot abstraction and optional Baubles reflection pattern for
  `NeuralSlots`/`BaublesNeuralCompat`.
- `src/main/java/com/mrfuzzihead/fuzziperipherals/content/binding/HeldBindings.java`,
  `BindableItem.java`, `HeldHands.java` - Backhand-compatible binding; extend for neural/glasses
  linking and worn-to-worn pairing.
- `src/main/java/com/mrfuzzihead/fuzziperipherals/content/glasses/GlassesBindingService.java`
  and `ItemGlasses.java` - terminal/computer binding storage and feed-back; add neural target
  branch.
- `src/main/java/com/mrfuzzihead/fuzziperipherals/content/glasses/GlassesServerEvents.java` -
  existing global server-tick wearer scan/cleanup pattern for `NeuralHostManager`.
- `src/main/java/com/mrfuzzihead/fuzziperipherals/core/gui/FuzziGuiHandler.java` - single GUI
  dispatcher; add neural GUI ID branch.
- `src/main/java/com/mrfuzzihead/fuzziperipherals/content/ContentRegistry.java` and
  `bootstrap/Modules.java` - content/module registration conventions.
- `src/main/java/com/mrfuzzihead/fuzziperipherals/Config.java` - config category/field/gating
  conventions.
- CC-Legacy 3.5.0 references: `ItemPocketComputer.java`, `ServerComputer.java`,
  `ServerComputerRegistry.java`, `ComputerRegistry.java`, `GuiComputer.java`, `WidgetTerminal.java`,
  `IContainerComputer.java`, `IComputerGui.java`, `ComputerCraftPacket.java` (paths in §2).
