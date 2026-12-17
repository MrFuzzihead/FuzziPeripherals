# FuzziPeripherals — Wearables Integration Audit

Status: read-only spike audit, branch `spike/wearables-parity`.
No production code was modified; this file is the only artifact.

Scope: what a wearable/AR implementation (terminal glasses + keyboard + bridge, smart-helmet HUD,
Plethora-style neural interface/kinetic augment, AR overlay objects) can reuse from the current
tree, what 1.7.10 and this codebase make hard, a phased package layout, and a test plan.

---

## 0. Premise correction before anything else

The brief says PR #11 (`@ScriptObject` inline runtime, `@Property`/`@IndexedProperty` callbacks,
`architecture/Index`, `#ScriptObject` wrapping) is *not yet merged* into this branch. It is.

`git log` at `HEAD`:

```
d6b82f6 feat: complete OPCore script object runtime (#11)
4b46cad feat: complete OPCore property and object adapter API (#10)
```

and the files that #11 introduced exist and are unit-tested
(`core/adapter/ScriptObjectWrapper.java`, `core/architecture/ComputerCraftArchitecture.java`,
`api/helpers/Index.java`, `api/adapter/CallbackProperty.java`,
`api/adapter/IndexedCallbackProperty.java`, `src/test/java/.../core/adapter/ScriptObjectWrapperTest.java`).

Consequence: the object-model seam the glasses/drawable design depends on **already exists on this
branch** and does not need to be re-planned. Everything below assumes it is available.

---

## 1. What already exists that a wearable implementation should reuse

### 1.1 Adapter engine and composition

| Seam | Reference | Why it matters for wearables |
|---|---|---|
| Adapter registry, class-keyed, superclass + interface resolution | `core/adapter/AdapterRegistry.java:40` (`register`), `:105` (`adaptersFor`) | A bridge tile, a HUD session object, or a drawable can be adapted without touching the engine. Resolution is cached and thread-safe (`ConcurrentHashMap`, `CopyOnWriteArrayList`). |
| Tile-only peripheral assembly | `core/adapter/AdapterRegistry.java:73` (`modulesFor(TileEntity, int)`) | **This is the hard boundary.** Only a `TileEntity` can become a peripheral through the engine. |
| Extra peripheral type aliases | `core/adapter/AdapterRegistry.java:79-93` (`TypeOnlyPeripheral`) | Exactly the mechanism needed for `openperipheral_bridge` / `glasses_bridge` aliases without a duplicate method set. |
| Composite peripheral, method collision detection, `getAdvancedMethodsData` | `core/adapter/AdapterPeripheral.java:57` (constructor), `:141` (`callMethodResult`), `:187`/`:209` (attach/detach forwarding), `:226` (`equals`) | Wearables get docs, attach/detach, and type aliases for free. `equals` compares target + type + method array, so a live surface mutation must not change the method set. |
| `@ScriptCallable` with `asynchronous`, `returnTypes`, `validateReturn` | `api/adapter/method/ScriptCallable.java:13` | Marks world-touching wearable methods async; supplies docs return types. |
| `@FeatureGroup` filtering at composition time | `api/architecture/FeatureGroup.java`, `core/adapter/MethodComposer.java:72-77`, `core/adapter/FeatureGroups.java:19` | A `wearables` group can be disabled per pack. Filtering is at composition, so it needs a restart (documented behavior). |
| Adapter attach/detach hooks | `api/adapter/IPeripheralAdapter.java:29-33`, `content/player/PlayerInterfaceAdapter.java:47-58` | The pattern for keeping a per-computer subscription set, which the bridge needs for event fan-out. |
| `@PeripheralTypeId` | `api/peripheral/PeripheralTypeId.java`, used at `content/player/PlayerInterfaceAdapter.java:32` | Type naming convention. |

### 1.2 Script-object runtime (the drawable/object model)

| Seam | Reference | Notes |
|---|---|---|
| Inline `@ScriptObject` wrapping | `core/adapter/ScriptObjectWrapper.java:49` (`wrap`), `:42` (`isScriptObject`), `:115-132` (`InlineAdapter`), `:134-260` (`MethodInvoker`) | Reflectively builds an `ILuaObject` from the target's own `@ScriptCallable` methods plus composed properties. This is the OPI-compatible way to return `addText(...)` handles. |
| Automatic wrapping on return | `core/converter/LuaTypeConverter.java:95-96`, `core/architecture/ComputerCraftArchitecture.java:19-22` | A `@ScriptObject` returned from an adapter method is converted without manual plumbing. |
| Field-backed properties | `core/adapter/PropertyComposer.java:32` (`compose`), `:60` (`addField`), `:173` (`PropertyAccess`), `:196`/`:212`/`:229` (listener callbacks), `:240` (indexed set callback) | `@Property`, `@IndexedProperty`, `@CallbackProperty`, `@IndexedCallbackProperty` produce `getX`/`setX` accessors plus docs entries — exactly the OPI drawable contract. |
| Property listener interfaces | `api/property/ISinglePropertyListener.java`, `api/property/IIndexedPropertyListener.java` | This is where a drawable marks itself dirty on mutation. Currently unused by content; free for wearables. |
| `Index` 1-based wrapper | `api/helpers/Index.java`, `core/architecture/ComputerCraftArchitecture.java:24-27` | Needed for OPI-compatible 1-based object/array ids. |
| `@Env` injection | `api/adapter/method/Env.java`, `core/adapter/LuaMethod.java:183` | `target`, `computer`, `context`, `side`, `architecture`. |

Gaps inside this seam are listed in §2.6 (`IScriptType` is documentation-only, `IObjectAdapter` is
registered but never consulted by the wrapping path).

### 1.3 Converters

`core/converter/LuaTypeConverter.java:39-51` registers index, scalar, enum, UUID, `ForgeDirection`,
`ItemStack`, `FluidStack`, `GameProfile`, `FluidTankInfo` and collection converters, with a public
extension point at `:57` (`register(ITypeConverter)`). Color/point/box types for drawables need new
converters or plain tables; the registry (`ITypeConverter`) is the intended extension path.

### 1.4 Documentation metadata

| Seam | Reference |
|---|---|
| `MethodDoc`/`ArgDoc` shape, `toLua` (for `getAdvancedMethodsData`) | `core/doc/MethodDoc.java:38-45`, `core/doc/DocRegistry.java:24` |
| Plain-text form (`/fuzziperipherals docs`) | `core/doc/DocRegistry.java:33` |
| Static reference generator over adapter instances | `src/test/java/com/mrfuzzihead/fuzziperipherals/core/doc/DocGenerator.java:1-60` (imports every adapter explicitly and is a test-scope generator) |
| Native CC surfaces printed alongside add-on methods | `core/doc/NativeSurfaces.java` |
| Docs mount and `/fuzzip/docs` program | `core/adapter/AdapterPeripheral.java:187-207`, `src/main/resources/assets/fuzziperipherals/lua/docs` |
| Per-peripheral prose docs | `src/main/resources/assets/fuzziperipherals/docs/en_US/tile/player_interface.txt`, `.../item/permission_card.txt` |

**Constraint:** `DocGenerator` imports each adapter by hand. Adding wearables means adding rows there,
otherwise the generated reference silently omits them.

### 1.5 Peripheral provider and module bootstrap

- Provider: `core/peripheral/FuzziPeripheralProvider.java:35` (`getPeripheral`), claiming rules at
  `:44-58` and `:96` (`hasAdapter`). Registered in `bootstrap/modules/CoreModule.java:44`.
- Decorator path: `core/peripheral/FuzziPeripheralDecorator.java` via `CcCompat.registerDecorator`
  (`CoreModule.java:50`).
- Module contract: `bootstrap/IModule.java:10-27` (`getId`, `canLoad`, four phases).
- Phased loader with duplicate-id rejection and disabled-module bookkeeping:
  `bootstrap/ModuleRegistry.java:31` (`register`), `:54` (`load`), `:105` (`isLoaded`).
- Ordered builtin list: `bootstrap/Modules.java:42-73`.
- Representative content module (config gate → content registration → adapter registration →
  recipe): `bootstrap/modules/PlayerInterfaceModule.java:24` (`canLoad`), `:30` (`preInit`),
  `:35` (`init`).
- Content registration with idempotence guards (`if (x != null) return;`):
  `content/ContentRegistry.java:88` (`registerPlayerInterface`), `:163` (`CREATIVE_TAB`).

### 1.6 Config

- Category constants: `Config.java:12-43`; per-feature booleans `:73-83`.
- Pattern for a category (feature switch + crafting switch + policy switches + one comment per key):
  `Config.java:316-333` (`player_interface`).
- Config GUI is generated from live `Configuration` categories, so a new category appears
  automatically: `client/FuzziConfigGui.java:27-37`.
- Documented contract: `docs/CONFIG.md` (keys are public contract; §9 covers the player interface).
- Feature-group blacklist: `Config.featureGroupBlacklist` (`Config.java:57`), consumed by
  `FeatureGroups.reload`.

### 1.7 Player interface, permissions, scopes, sync, Baubles

This is the closest existing analogue to a wearable player surface and should be copied structurally.

| Seam | Reference |
|---|---|
| Combined remote access + local PIM plate tile | `content/player/PlayerInterfaceTile.java:27` |
| Card slot storage (8 slots, NBT) | `PlayerInterfaceTile.java:29`, `:43-53`, `:247-262` |
| Owner lookup over the card array | `PlayerInterfaceTile.java:55-66` |
| Standing-player detection in `updateEntity`, server-side only, config gated | `PlayerInterfaceTile.java:136-160` |
| `player_on`/`player_off` fan-out to attached computers | `PlayerInterfaceTile.java:116-133` |
| Dynamic permission re-read (revocation takes effect on existing Lua objects); union of grants across cards | `content/player/PlayerAccess.java:38`, `:45`, `:52`, `:65-80` |
| Card identity by profile UUID, NBT flag keys, tooltip, self-reset recipe | `content/player/ItemPermissionCard.java:19-22`, `:92`, `:110`, `:79` |
| Scoped inventory Lua object, 1-based args, all work via `executeMainThreadTask` | `content/player/PlayerInventoryLuaObject.java:50`, `:57`, `:92` |
| Armor + held-item scope as one `IInventory` with per-slot validity | `content/player/PlayerEquipmentInventory.java:17-31`, `:96-105` |
| Immediate client sync after a server-side inventory mutation | `content/player/PlayerInventorySync.java:11-18` |
| Reflection-only optional Baubles bridge (no constant-pool reference) | `content/player/BaublesCompat.java:19`, `:23`, `:32` |
| Adapter surface with `@Asynchronous`, extra types `player_inventory`/`pim`, remote/local resolution | `content/player/PlayerInterfaceAdapter.java:31-33`, `:47-58`, `:64-140` |

**Important:** `BaublesCompat` is the precedent for a wearable "slot" abstraction. There is no
general equipment-slot registry, and no slot type other than main/armor/held/ender/Baubles exists.

### 1.8 Networking pattern

- Channel wrapper: `content/turtle/RidableTurtleNetwork.java:20` (`init`, idempotent, `SimpleNetworkWrapper`),
  `:34-48` (`IMessageHandler`, server-side only handling, reads `context.getServerHandler().playerEntity`).
- Packet: `content/turtle/RidableTurtlePacket.java` — empty ctor + `fromBytes`/`toBytes` only,
  primitives only.
- Netty-thread → server-tick handoff with a bounded queue: `content/turtle/RidableTurtleEvents.java:19`
  (`MAX_PENDING = 128`), `:35` (`enqueue`, drops when full), `:41-56` (`drain` re-validates player,
  dimension and entity), `:73-80` (`ServerTickEvent` END drain).
- Init call site: `bootstrap/modules/TurtleUtilityModule.java:67-68`.
- Channel is `Side.SERVER` only, one message id (`RidableTurtleNetwork.java:26`).

This is the only network code in the mod. There is no multi-channel manager, no chunking, no
discriminated message envelope, and no client→server authentication token.

### 1.9 Client GUI, overlay and input

| Seam | Reference | Status for wearables |
|---|---|---|
| Single GUI dispatcher keyed by tile type | `core/gui/FuzziGuiHandler.java:32-70` | Reusable for a bridge/pairing GUI. Registered at `CoreModule.java:46`. |
| Existing screens | `client/player/GuiPlayerInterface.java`, `client/rack/GuiPeripheralRack.java`, `client/ticket/GuiTicketMachine.java` | GUI widget precedent only; none has buttons/text fields. |
| TESR registration | `ClientProxy.java:8-10` | Only the item selector. |
| Entity renderer registration | `ClientProxy.java:14-18` | Pattern for registering a client-only renderer behind a config gate. |
| Raw key polling in client code | `client/turtle/RidableTurtleInput.java:25`, `:37` (`Keyboard.isKeyDown`, screen-open guard) | The only key input handling in the mod. |
| Overlay / HUD rendering | none | **No `RenderGameOverlayEvent`, no `RenderWorldLastEvent`, no `KeyBinding` registration anywhere in `src/main`.** Confirmed by grep. |
| Client-side mod-load gating | `ClientProxy.java:11-13` (`Loader.isModLoaded("NotEnoughItems")`) | Precedent for keeping optional client integrations out of the common classpath. |
| Client-only class hygiene | `@SideOnly(Side.CLIENT)` on `RidableTurtleInput.java:16` | Required for any capture screen or overlay renderer. |

### 1.10 Armor and equipment handling

- No `ItemArmor` subclass exists in the tree. Armor is only handled as inventory content:
  `content/player/PlayerEquipmentInventory.java:24-27` (slot 0-3 = `armorInventory`), and validity is
  `((ItemArmor) stack.getItem()).armorType == 3 - slot` (`:96-105`), i.e. helmet is `armorType == 0`
  at slot 3.
- `ItemBlockTooltip.java:22-37` is the item tooltip convention (`<unlocalizedName>.tooltip`).

### 1.11 Player tick / event handling

- Only `ServerTickEvent` exists (`content/turtle/RidableTurtleEvents.java:76`,
  `content/turtle/ChunkLoaderManager.java:228`).
- Only world unload cleanup exists (`ChunkLoaderManager.java:235-`).
- **No `PlayerLoggedOutEvent`, `LivingDeathEvent`, `Clone`/respawn handling, or
  `IExtendedEntityProperties` anywhere.** Grep-verified.

### 1.12 Persistence options actually in use

| Option | Where | Notes |
|---|---|---|
| Tile NBT (`readFromNBT`/`writeToNBT`) | `content/ticket/TileTicketMachine.java:293-325`, `PlayerInterfaceTile.java:247-262` | UUID stored as string with `UUID.fromString` guarded by try/catch (`TileTicketMachine.java:316-322`). |
| Item NBT | `ItemPermissionCard.java:32-58` | Profile via `NBTUtil.func_152460_a`. |
| Block placement hook | `content/ae2/BlockMEBridge.java:32`, `content/teleporter/BlockTeleporter.java:39` | No `getDrops` override anywhere in the tree — GUID-through-drop does not exist yet. |
| No capabilities / no `IExtendedEntityProperties` | — | Everything is tile NBT, item NBT, or an in-memory static map. |

In-memory registries with weak keys: `content/sensor/SensorEvents.java:29-31`
(`WeakHashMap` keyed by environment, `synchronizedMap`).

### 1.13 Content, recipes, creative tab, lang, assets

- Names: `content/ContentRegistry.java:38-45`; static fields `:47-59`.
- Creative tab: `ContentRegistry.java:163-173` (single tab, lazy icon).
- Recipes in module `init`, gated by `<feature>Crafting`: `PlayerInterfaceModule.java:35-58`,
  `PeripheralRackModule.java:42-58`.
- Lang: `src/main/resources/assets/fuzziperipherals/lang/en_US.lang:20-23`.
- Prose docs per item/tile: `src/main/resources/assets/fuzziperipherals/docs/en_US/{item,tile}/*.txt`.
- Lua examples: `src/main/resources/assets/fuzziperipherals/lua/examples/*.lua`
  (see `player_interface.lua`).
- Assets tree: `src/main/resources/assets/fuzziperipherals/` only; **no texture/model files exist
  for items** — item textures are referenced by `setTextureName(...)` and are not present in the repo
  (e.g. `ItemPermissionCard.java:26`).

### 1.14 Reference source available locally

`migrate/plethora/main/java/org/squiddev/plethora/gameplay/modules/glasses/` (434 Java files under
`migrate/plethora`) contains Plethora's canvas, object, and canvas message classes —
`CanvasServer.java`, `CanvasClient.java`, `MessageCanvasAdd/Update/Remove.java`,
`objects/object2d/*`, `methods/MethodsCanvas2D.java`. `migrate/advancedperipherals/` is present too.
Both trees are reference-only under the rules in `docs/EXTERNAL-REFERENCES.md:5-16` (no runtime or
compile dependency; read behavior, write new code). They are not on any source set.

### 1.15 Existing wearable documentation

- `docs/TERMINAL-GLASSES-ANALYSIS.md` — full design (contract §5, architecture §6, phases §9).
- `docs/KINETIC-AUGMENT-DELTA.md` — neural/kinetic requirements, explicitly post-release.
- `docs/FEATURE-MATRIX.md:101-105` and `:175-183` — status: "⏳ Next target", P3.
- `docs/SOURCE-INVENTORY.md:196-198` — OPI class/method inventory; `:244` "defer, do not port the
  entire drawable/sync stack into v1".
- `docs/EXTERNAL-REFERENCES.md:145-159`, `:170-190` — Plethora/AP adoption rules.
- `docs/CONTENT-CATALOGUE.md:699-700`, `:867` — glasses/helmet listed as deferred.
- `docs/ROADMAP.md:1-90` — Phase numbering to extend (current: phases 0-4 complete, 5 partial).

---

## 2. Gaps and constraints specific to 1.7.10 and this codebase

### 2.1 No capabilities; the engine is tile-only
`AdapterRegistry.modulesFor(TileEntity, int)` (`core/adapter/AdapterRegistry.java:73`) is the only
production entry point, and `FuzziPeripheralProvider` only looks at `world.getTileEntity(...)`
(`:35-42`). Therefore:

- A **worn item can never be a peripheral** in this architecture. There is no 1.7.10 capability or
  item provider equivalent, and CC 3.5.0 resolves peripherals by block position (or via turtle/pocket
  upgrades and `IPeripheralItem`).
- The OPI model is therefore the only viable one: the **bridge tile is the computer-visible
  peripheral**; the glasses item is identity (`openp.guid`), and the keyboard is an input device.
- If a wearable must expose a peripheral while detached, the only existing precedents are turtle and
  pocket upgrades (`content/turtle/*`, `content/upgrade/*`), which are entirely different code paths.

### 2.2 Packet size and channel discipline
- `SimpleNetworkWrapper` in 1.7.10 does not chunk. A surface snapshot with N objects will exceed a
  single custom-payload packet; the practical ceiling is well under the ~2 MB netty frame limit
  because the payload is wrapped in a vanilla custom-payload packet (32 KiB class payload limit
  before chunking becomes mandatory). **Chunking/`ByteBuf` framing must be written; nothing exists to
  reuse.**
- `RidableTurtlePacket` shows the required shape (empty ctor + primitive-only `toBytes`/`fromBytes`)
  and the one-message-per-id registration style (`RidableTurtleNetwork.java:26`). A glasses channel
  needs several message types; either multiple ids on one channel or a type byte + discriminator.
- `RidableTurtleEvents` is the correct decode-side discipline: **never touch the world on the netty
  thread** (`:41-56`). Any C2S input event must be enqueued and drained on `ServerTickEvent.END`,
  and the queue must be bounded (`:19`, `:35`).

### 2.3 Client/server authority and authentication
- The only existing example of sender validation is `context.getServerHandler().playerEntity`
  (`RidableTurtleNetwork.java:39`) and re-validation against `dimensionId`/`riddenByEntity` on drain
  (`RidableTurtleEvents.java:41-56`).
- There is **no token/nonce model**. OPI's audit item in
  `docs/TERMINAL-GLASSES-ANALYSIS.md:7-8` (client input must be authenticated against the sender's
  current terminal ID) must be implemented from scratch: resolve the sender's worn-item terminal ID
  server-side, compare with the event's claimed terminal/bridge, and reject on mismatch.
- Permission cards are item-NBT grants read at call time (`PlayerAccess.java:65-80`). They are a
  good authorization primitive but they are scoped to a tile's card slots, not to a terminal —
  a wearable needs its own binding record (bridge GUID ↔ player UUID) or a card slot on the bridge.

### 2.4 Armor slot
- Helmet slot is `player.inventory.armorInventory[3]`; validity check uses `armorType == 3 - slot`
  (`PlayerEquipmentInventory.java:96-105`), so a glasses item must be `ItemArmor` with `armorType == 0`.
- `ItemArmor` in 1.7.10 requires an `ArmorMaterial` and an armor texture path
  (`setTextureName`/renderer suffix). No armor asset exists; the armor texture and layer index are
  new work, and `ClientProxy` has no `RenderingRegistry.addNewArmourRendererPrefix` call.
- Nothing enforces "only one wearable per player": `armorInventory[3]` is shared with any helmet, so a
  glasses item competes with vanilla/modded helmets. Decide whether glasses occupy the helmet slot or
  a Baubles slot (Baubles is optional — `BaublesCompat.java:19`).

### 2.5 Rendering
- No overlay, no world render, no HUD hook, no `KeyBinding`, no capture screen, no GL state helper in
  the tree (§1.9). All of it is net-new.
- Client-only code must be isolated: the only existing precedent is `@SideOnly(Side.CLIENT)`
  (`RidableTurtleInput.java:16`) plus registration from `ClientProxy.init` (`:8-18`). A glasses
  renderer registered from a common module would crash a dedicated server.
- `ClientProxy` also shows that config gating of client renderers is expected
  (`:14` checks `Config.turtleRidableEnabled`).
- 1.7.10 GL: `RenderGameOverlayEvent` runs with an orthographic projection and a bound 2D texture;
  `RenderWorldLastEvent` needs `GlStateManager`-equivalent manual matrix/`GL11` handling (1.7.10 has
  `net.minecraft.client.renderer.Tessellator` and `OpenGlHelper` but no `GlStateManager` — that
  arrived in 1.8). Every drawable needs its own scissor/alpha/blend discipline.

### 2.6 Lifecycle, persistence, and threading
- **No logout/death/respawn handling exists.** `PlayerInterfaceTile.updateEntity` polls for a standing
  player (`:136-160`), which is a graceful-degradation pattern but not a session model. A terminal
  session must be rebuilt from the worn item + bridge on join, torn down on logout, and re-bound on
  death/respawn (item drop + keepInventory semantics) with no supporting infrastructure today.
- Sessions that live in static maps leak by default; the only cleanup precedent is
  `ChunkLoaderManager`'s `WorldEvent.Unload` (`:235`) and `ToolHostEvents.reset()`
  (`content/tool/ToolHostEvents.java:120`), invoked from `serverStarting`
  (`ToolHostModule.java:56-59`).
- Threading: adapter methods run on the **computer thread**; world access must go through
  `core/util/MainThread.java:29` (`execute`) or `:41` (`issue`), and the class doc warns that
  blocking deadlocks the computer. Server-side surface state that a Lua call and a tick both touch
  needs explicit synchronization; there is no existing concurrent-surface precedent.
- 1.7.10 persistence options are limited to tile NBT, item NBT, and `IExtendedEntityProperties`
  (not used here). There is no per-dimension/handoff persistence and no `WorldSavedData` usage in the
  tree, so a global bridge registry would be a new storage decision.

### 2.7 Script-object seam gaps
- `IObjectAdapterRegistry.registerInline` is a deprecated no-op
  (`core/adapter/ObjectAdapterRegistry.java:38-41`), and `ObjectAdapterRegistry` is registered but
  never consulted by `LuaTypeConverter`/`ScriptObjectWrapper`. Object wrapping only works via the
  class-level `@ScriptObject` annotation (`ScriptObjectWrapper.java:42-47`).
- `IScriptType` is documentation-only (`api/adapter/IScriptType.java:4-7`) and unused.
- Properties are **reflected off the target object's own fields** (`PropertyComposer.java:32-58`,
  walking `adapter.getTargetClass()`), so `@Property` must live on the drawable class, not on the
  adapter. `@CallbackProperty` additionally requires the *target* to implement
  `IPropertyCallback` (`:66-72`).
- `AdapterPeripheral.equals` compares the method-name array (`:226-234`). A surface whose method set
  changes (e.g. per-object dynamic methods) would churn CC attachments. Keep drawable method names
  fixed and vary only properties.

### 2.8 Config and gating conventions
- Feature gating is three-layered and must be followed: `Config.coreEnabled` → `Config.adaptersEnabled`
  → per-feature flag, all checked in `IModule.canLoad` (see `PlayerInterfaceModule.java:24-27`).
- Config changes are restart-scoped for registration, runtime-scoped otherwise
  (`docs/CONFIG.md:11-13`).
- `FeatureGroups` filtering happens at composition (`MethodComposer.java:72-77`) and therefore also
  needs a restart.

### 2.9 Classification of the brief's four candidate features

| Candidate | Verdict from this codebase |
|---|---|
| Terminal glasses + keyboard + bridge | **Feasible now.** Bridge is a tile (engine-compatible); glasses/keyboard are items; drawables fit `@ScriptObject`. Needs new network layer, overlay renderer, capture screen. Matches `docs/TERMINAL-GLASSES-ANALYSIS.md`. |
| Smart-helmet HUD | **Feasible as a surface mode**, not a separate stack (per `docs/TERMINAL-GLASSES-ANALYSIS.md:4a`, `docs/FEATURE-MATRIX.md:104`, `:182`). Same renderer, different draw target. |
| Plethora neural interface / kinetic augment | **Not viable as a slice.** Needs player entity control, remote input injection, leases/permissions — none of the primitives exist, and `docs/KINETIC-AUGMENT-DELTA.md:44-58` lists the safety requirements. Explicitly post-release in `docs/EXTERNAL-REFERENCES.md:145`. |
| AR overlay objects (world-space) | **Feasible later** as a second draw target (`RenderWorldLastEvent`), reusing the same object model and message protocol. Do not start here; it doubles renderer risk before 2D is proven. |

---

## 3. Proposed package/module layout

### 3.1 Packages

```
api/wearable/                     public, stable, no world/client imports
    TerminalId.java               immutable GUID value + NBT read/write keys
    IWearableHost.java            "who is wearing what", side-agnostic
    SurfaceRef.java               (bridge, playerUuid, surfaceKind) tuple

content/wearable/                 common; no client classes
    WearableModule.java           IModule, config gates, registrations
    ItemTerminalGlasses.java      ItemArmor(armorType 0), NBT terminal id
    ItemWirelessKeyboard.java     client capture opener
    BlockGlassesBridge.java       + ItemBlockTooltip, getDrops override for the GUID
    TileGlassesBridge.java        peripheral target: sessions, surfaces, event queue
    GlassesBridgeAdapter.java     @ScriptCallable surface/capture methods
    surface/
        GlassesSurface.java       object map, parent index, dirty set, snapshot/delta
        SurfaceLimits.java        caps from Config
    object/                       @ScriptObject drawables (one class per type)
        GlassesObject.java        base: id, parent, visible, clickable, z, rotation, anchors
        TextObject.java, BoxObject.java, GradientBoxObject.java, LineObject.java, ...
    session/
        PlayerSession.java        terminal id, attached computers, surface subscription
        SessionRegistry.java      UUID-keyed, logout/death/respawn aware
        InputAuth.java            C2S event -> sender terminal id validation

network/wearable/                 or content/wearable/net
    WearableChannel.java          SimpleNetworkWrapper, one channel, several message ids
    SurfaceSnapshotMessage.java   chunked, framed
    SurfaceDeltaMessage.java
    CaptureConfigMessage.java     S2C
    CaptureEventMessage.java      C2S (key/mouse/drag/scroll)
    InputQueue.java               bounded, drained on ServerTickEvent.END

client/wearable/                  @SideOnly(Side.CLIENT) only
    ClientGlassesSurface.java     mirror, z-sorted, cleared on disconnect
    GlassesOverlayRenderer.java   RenderGameOverlayEvent
    GlassesWorldRenderer.java     RenderWorldLastEvent (phase 3)
    GuiGlassesCapture.java        capture screen, drag threshold, HUD hiding
    GuiBridgePairing.java         optional: bridge binding screen
    WearableClientEvents.java     KeyBinding registration, FMLCommonHandler bus
```

### 3.2 Dependency direction (must not invert)

```
        api/wearable  <--  api/adapter, api/architecture, api/helpers   (existing public API)
             ^                     ^
             |                     |
   content/wearable/object   content/wearable/surface
             ^                     ^
             +------ content/wearable/session ------+
                             ^                      |
              content/wearable (items, block, tile, adapter)
                             ^
                  network/wearable (depends on messages only, never on client)
                             ^
                    client/wearable (depends on api + shared message shapes)
```

Rules to enforce in review:

1. `content/wearable/**` must not import `net.minecraft.client.*` or `client/**`.
2. `client/wearable/**` must not be referenced from any common/cross-side class; it is reached only
   from `ClientProxy` (`addon.gradle.kts`/`ClientProxy.java:6-19` precedent).
3. `network/wearable/**` message classes stay dumb (primitives + `ByteBuf`), as
   `RidableTurtlePacket` does.
4. `surface/` and `session/` must not import the adapter engine; the adapter is a thin translation
   layer over them, so a future non-CC architecture (`IArchitecture`) stays possible.
5. `TileGlassesBridge` never touches `Minecraft`; all client state lives in `client/wearable`.

### 3.3 Config gates (all default-off for the spike)

New category `wearables` (+ optional sub-categories), following `Config.java:316-333` style:

```
wearables.enabled          module gate (also required: core.enabled && adapters.enabled)
wearables.glasses          item + bridge registration
wearables.keyboard         keyboard item + capture
wearables.crafting         recipes
wearables.requireBinding   bind glasses to a bridge before any surface access
wearables.maxObjectsPerSurface      e.g. 256
wearables.maxTextLength             e.g. 256
wearables.maxPolygonPoints          e.g. 64
wearables.snapshotChunkBytes        e.g. 24576
wearables.inputEventsPerTick        e.g. 64
wearables.overlayEnabled   client-side renderer gate
wearables.keyDebug         verbose C2S rejection logging
```

Caps belong in `Config` from the first commit; `docs/TERMINAL-GLASSES-ANALYSIS.md:7` makes this
non-negotiable.

### 3.4 Bootstrap ordering

- `WearableModule implements IModule`, `getId() == "wearables"`.
- Register at the end of `Modules.registerBuiltins()` (`Modules.java:42-73`), after
  `PlayerInterfaceModule` (the bridge wants the permission-card semantics) and before
  `VanillaModule`/`AE2Module` is irrelevant — position only matters for `preInit` order.
- `canLoad()` = `Config.coreEnabled && Config.adaptersEnabled && Config.wearablesEnabled`.
- `preInit`: `ContentRegistry.registerWearables()`, `AdapterRegistry.register(new GlassesBridgeAdapter())`,
  `WearableChannel.init()`.
- `init`: client renderer registration happens in `ClientProxy.init` (not here), recipes under
  `Config.wearablesCrafting`, `SessionRegistry` event-bus registration.
- `serverStarting`: `SessionRegistry.reset()` (mirrors `ToolHostEvents.reset()` at
  `ToolHostModule.java:56-59`).

### 3.5 Phases

| Phase | Content | Exit criteria |
|---|---|---|
| **W0 spike** | Channel + one message round-trip; one overlay renderer; one text object; one bridge tile + glasses item with terminal id; auth + disconnect cleanup | Game test passes; one manual client check passes |
| **W1 OPI slice** | Global + private surfaces; text/box/line/item-icon; `sync`, `getUsers`, `getGuid`; attach/detach; capture events for keys and wheel; click hit-testing | OPI method names documented and unit/game tested |
| **W2 OPI parity** | Gradients, triangles/quads/polygons, fluid icons, rotations/anchors, `userdata`, chat events, capture control | Full OPI event/method table tested |
| **W3 HUD mode** | GUI mode (`open`/`close`, background, buttons, text fields), resolution handshake, message queue, texture drawables | HUD usable on a second overlay target, not a second stack |
| **W4 AR / 3D** | `RenderWorldLastEvent`, groups/frames, world-space objects | Only after W1-W3 are stable |
| **W5 (separate)** | Neural interface / kinetic augment | Separate design + safety review; not part of this track |

---

## 4. Recommended test strategy

Four layers already exist and are described in `docs/TESTING.md:3-12`. Map wearables onto them.

### 4.1 Unit tests (`src/test/java`, JUnit 5, no Minecraft world)

| Target | Existing pattern to copy |
|---|---|
| Packet encode/decode, including chunk framing and truncated buffers | `src/test/java/.../content/turtle/RidableTurtlePacketTest.java:11-24` (`Unpooled.buffer()`, round-trip assertions) |
| Terminal id NBT round-trip, item → tile binding | `PlayerInterfaceTileTest`, plus `PlayerInterfaceChecks.java:95-107` for the NBT pattern (game side) |
| Surface object add/update/remove, dirty set, id allocation, limits | none yet; mirror `src/test/java/.../content/rack/PeripheralRackTest.java` (container/mutation assertions) |
| Property get/set + indexed access + invalid input rejection | `src/test/java/.../core/adapter/ScriptObjectWrapperTest.java` and `PropertyComposerTest` |
| Drawable wrapping returns an `ILuaObject` with the documented method names | `ScriptObjectWrapperTest.wrapsScriptObjectsWithMethodsAndProperties` |
| Permission/authorization decisions (auth rejections) | `src/test/java/.../content/player/PlayerAccessTest.java`, `ItemPermissionCardTest` |
| Docs shape (`getAdvancedMethodsData`, feature group names) | `DocRegistryTest`, `FeatureGroupsTest` |
| Config defaults/clamping for new caps | `src/test/java/.../core/...` config-coverage tests referenced in `docs/TESTING.md:42` |
| Module registration/duplicate rejection | `src/test/java/.../bootstrap/ModuleRegistryTest.java` |

Coverage floor is enforced (`addon.gradle.kts:41-93`, `verifyTestSuiteExecuted`), so untested surface
code will fail the build rather than merely lowering a number.

### 4.2 Game tests (`src/gameTest/java`, real dedicated server + real CC computer)

1. Add `WearableChecks.run(World world)` following `PlayerInterfaceChecks.java:1-140`:
   place the bridge with `IntegrationTestSupport.placeStack` (`:27-36`), resolve with
   `IntegrationTestSupport.resolve` (`:18-20`), assert `hasType(p, "glasses_bridge")` /
   `hasType(p, "openperipheral_bridge")` and `hasMethod` for `sync`/`getUsers`/`getGuid`
   (`:39-52`), call methods via `IntegrationTestSupport.call` (`:75-90`), then assert the recipe
   through `CraftingManager.findMatchingRecipe` (`:100-125`).
2. Register it in `GameTestChecks.runAll` next to `PlayerInterfaceChecks.run(world)`
   (`GameTestChecks.java:134`).
3. For real Lua behavior (surface objects appearing in Lua, property access, event delivery), extend
   the computer-driven path: `LuaGameChecks.run(ServerComputer, long)` (`:37`) and
   `ComputerChecks` (driven from `GameTestMod.java:44-52`, `:70-75`). This is where a
   `bridge.addText(...):setColor(...)` script and a `glasses_key_down` event round-trip belong.
4. Config-gate every check the way `PlayerInterfaceChecks.java:31-33` does, so the suite still runs
   with wearables disabled.
5. Assert the negative cases the analysis calls non-negotiable
   (`docs/TERMINAL-GLASSES-ANALYSIS.md:7`): forged C2S input from the wrong player is dropped;
   a private surface reset from a non-owner is rejected; object/limit caps are enforced.

### 4.3 Self-test (`/fuzziperipherals selftest`)

`core/selftest/Selftest.java` covers in-world dig/place/protection/recipes. A bridge GUID-survives-drop
check belongs there or in `WearableChecks` (block place → break → assert item NBT GUID preserved).

### 4.4 Manual client validation

Add rows to `docs/MANUAL-TESTING.md` (currently an explicit "living queue", `:3-8`): armor model
render, overlay draw, capture screen key/mouse, HUD hide/restore, multi-player private surfaces,
reconnect, death and dimension change, object-count performance. These cannot be automated in this
repo today — there is no client harness (`docs/TESTING.md:135` mentions a non-blocking Linux
client check only).

---

## 5. Risks, technical debt and maintainer questions

### 5.1 Risks

1. **Item-attached peripheral misconception.** If a design assumes the glasses item itself is
   `peripheral.wrap`-able, it cannot be built on `AdapterRegistry`/`FuzziPeripheralProvider` without
   a new provider path. Highest architectural risk; resolve before W0.
2. **Renderer is unbounded scope.** There is zero overlay/GL code in the repo. Plethora's canvas
   (`migrate/plethora/.../glasses/CanvasServer.java`) is a useful shape but must be re-written for
   1.7.10 (`Tessellator`, no `GlStateManager`, no modern vertex formats).
3. **Snapshot traffic.** No chunking helper exists; a naive `sync()` for 256 objects will either be
   dropped or stall the connection. Design framing in W0, not W2.
4. **Session leaks.** Static registries plus no logout/death hooks is the default outcome. The only
   mitigating precedents are `ToolHostEvents.reset()` and `WorldEvent.Unload`
   (`ChunkLoaderManager.java:235`). This will produce "ghost terminal" bugs exactly as described in
   `docs/TERMINAL-GLASSES-ANALYSIS.md:2.5`.
5. **Thread-unsafe surfaces.** Lua calls arrive on the computer thread; ticks arrive on the server
   thread. Without an explicit ownership rule, dirty-set corruption is likely and hard to reproduce.
6. **Armor slot contention.** Glasses as `ItemArmor` (helmet) fight modded helmets and are lost on
   death unless handled; Baubles would avoid it but Baubles is optional
   (`BaublesCompat.java:19`).
7. **Docs drift.** `DocGenerator` requires manual adapter registration
   (`src/test/java/.../core/doc/DocGenerator.java`), so wearables can silently miss the generated
   reference.
8. **Reference-source contamination.** `migrate/plethora` and `migrate/advancedperipherals` are in
   the working tree; `docs/EXTERNAL-REFERENCES.md:5-16` forbids copying frameworks/code. Ensure no
   source set compiles them (they currently are not part of any build).

### 5.2 Existing technical debt that wearables will touch

- `ObjectAdapterRegistry.registerInline` is a deprecated no-op and the registry is otherwise unused
  (`core/adapter/ObjectAdapterRegistry.java:38-41`) — dead API surface that will mislead implementers.
- `IScriptType` is unused (`api/adapter/IScriptType.java`).
- No common packet/framing utility exists; the second channel will duplicate
  `RidableTurtleNetwork`'s boilerplate unless a small shared helper is introduced.
- `FeatureGroups` gating and registration are both restart-scoped (`MethodComposer.java:72-77`),
  which makes iteration on wearable feature groups slow.
- Item textures referenced by `setTextureName(...)` (`ItemPermissionCard.java:26`) have no files in
  the repo; new items must follow whatever out-of-repo/placeholder convention the maintainer uses.

### 5.3 Questions for the maintainer

1. Is the glasses item a **helmet-slot `ItemArmor`** (OPI-compatible, competes with helmets) or a
   **Baubles slot** (nicer, optional dependency)? Or both with a config switch?
2. Should the bridge be a **block peripheral** (OPI model) or should the terminal be reachable from
   any computer via a **player-scoped registry** (no block)? The engine only supports the former
   without new plumbing.
3. Where may a **global session registry** live: static maps keyed by `EntityPlayerMP`, tile-owned
   sessions, or NBT on the item only? There is no `WorldSavedData` precedent in the tree.
4. What is the acceptable **per-surface object cap and packet budget** for a 1.7.10 server (default
   guesses in §3.3: 256 objects, 24 KiB chunks)?
5. Should input capture be **item-triggered** (OPI: right-click the keyboard) or a **registered
   `KeyBinding`** (none exists yet; needs `ClientProxy` + `FMLCommonHandler` bus work)?
6. Is a **second network channel** acceptable, or should wearable messages share
   `fuzzip_ridable`-style single-channel-with-discriminator?
7. Do you want the smart-helmet GUI mode (buttons/text fields) in the same phase as OPI parity, or
   strictly after (`docs/TERMINAL-GLASSES-ANALYSIS.md:4a` implies a surface mode, not a new stack)?
8. Should `docs/FEATURE-MATRIX.md` P3 rows be promoted to a **Phase 6** in `docs/ROADMAP.md` before
   code starts, so the phase numbering stays authoritative?
9. Is the local `migrate/` reference tree meant to stay in the repo, and is a `NOTICE` entry required
   if any behavior (not code) is derived from it?

---

## 6. What to build first (vertical slice)

**W0 — one end-to-end path, no drawable breadth.** Ordered commits:

1. `Config`: `wearables` category with `enabled`/`glasses`/`keyboard`/`crafting`/`requireBinding` and
   four caps; module gate wired through `canLoad`.
2. `WearableChannel` + one `SurfaceSnapshotMessage` with chunk framing; unit test modeled on
   `RidableTurtlePacketTest`; server-side decode enqueued and drained on `ServerTickEvent.END`,
   modeled on `RidableTurtleEvents`.
3. `TileGlassesBridge` as a peripheral with exactly three methods: `sync()`, `getGuid()`,
   `getUsers()`. Registered via `AdapterRegistry`; type `glasses_bridge` with a
   `openperipheral_bridge` alias through `getAdditionalTypes()`.
4. `ItemTerminalGlasses` (`ItemArmor` type 0), terminal GUID in NBT under `openp.guid`, bound to a
   bridge by right-clicking it (`BlockTeleporter.onBlockActivated` +
   `ItemTeleporterLinker.useOnTeleporter` is the closest existing item→tile binding pattern).
5. One `@ScriptObject` `TextObject` with `@Property` x/y/text/color/visible plus an id, returned from
   `addText(...)`; `sync()` ships it; `ClientGlassesSurface` + `GlassesOverlayRenderer` draw it in
   `RenderGameOverlayEvent`.
6. `close`/disconnect cleanup: clear the client surface; on the server, drop the session on logout and
   on bridge invalidation. This is the piece the current codebase has no precedent for — write it in
   W0, because retrofitting it is how the OPI fork accumulated its stale-reference bugs
   (`docs/TERMINAL-GLASSES-ANALYSIS.md:2.5`).
7. Tests: one unit test (packet round-trip), one game test (`WearableChecks`: bridge resolves, has the
   alias types, `sync`/`getGuid` callable, recipe registered), one manual checklist row (overlay draws
   over the HUD; disconnect clears it).

Stop and reassess after W0. If the overlay renderer and the chunked snapshot are both stable, W1
(global/private surfaces, five drawables, capture events) is a straightforward extension of the same
skeleton. If either is unstable, the whole terminal-glasses track should be re-scoped before any
drawable work continues.
