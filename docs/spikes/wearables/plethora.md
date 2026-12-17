# Plethora 1.12.2 Source Spike: Neural Interface, Overlay Glasses, Kinetic Augment, Keyboard

Status: read-only source spike for FuzziPeripherals, branch `spike/wearables-parity`.
No production code was modified; this file is the only output.

Source under review: `migrate/plethora` (427 Java files), a Plethora snapshot for Minecraft
1.12.2 built against ComputerCraft/Tweaked-era APIs. Below, `SRC` means
`migrate/plethora/main/java/org/squiddev/plethora`, and `ASSETS` means
`migrate/plethora/main/resources/assets/plethora`.

FuzziPeripherals targets Minecraft 1.7.10 and ComputerCraft-Legacy 3.x. That difference is not
cosmetic: Plethora leans on 1.12 Forge capabilities, `IItemHandler`, `EnumHand`,
`EntityEquipmentSlot`, `Vec3d`, the 1.12 `Tessellator`, and Forge's capability-driven module
system. Section 8 maps those dependencies to 1.7.10 realities.

Related project docs already in the repo:

- `docs/TERMINAL-GLASSES-ANALYSIS.md` - OPI-compatible terminal-glasses target.
- `docs/KINETIC-AUGMENT-DELTA.md` - P++ nano-bot additions to the Plethora kinetic baseline.
- `docs/EXTERNAL-REFERENCES.md` - Plethora neural interface + kinetic listed as the top
  post-release candidate; Plethora glasses named as a design reference only.

---

## 1. Executive summary

### 1.1 What each feature actually is

| Feature | Physical form | Where it runs | Is it wearable? |
|---|---|---|---|
| Neural Interface | Helmet-slot armor item (also a Baubles HEAD bauble when Baubles is present) that contains a full ComputerCraft `ServerComputer` | Server-side `NeuralComputer` attached to the item; the terminal is opened by a separate Neural Connector item | Yes, but it is a worn **computer**, not a HUD |
| Neural Connector | Hand-held item | Turns on the interface computer and opens its terminal or inventory GUI | No |
| Overlay Glasses | A **module item** (`plethora:module` damage 6), not an armor item and not a bauble | Only functions while installed in a Neural Interface module slot on a player | No. The name is misleading: it is a HUD/canvas module for the neural interface |
| Kinetic Augment | A **module item** (`plethora:module` damage 4) | Neural Interface modules, pocket-computer upgrade, vehicle upgrade, a special turtle upgrade, or used directly from the hand for self-launch | No |
| Keyboard | A standalone item that is also a module and a pocket upgrade | Binds to a block computer or to the wearer's neural interface; captures client key/mouse input | No, but it is a remote input device |

The single most important clarification for the project: **Plethora's "Overlay glasses" are not
glasses.** There is no glasses armor item, no head renderer, no bridge block, and no
private/public surface. "Glasses" is the module ID for a server-authoritative canvas that is
rendered only when the module is inside the player's worn neural interface. The renderer reads
the player's neural-interface stack (`SRC/gameplay/modules/glasses/CanvasHandler.java:103-123`),
and the module's context is only created for an `EntityPlayerMP` owner
(`SRC/gameplay/modules/ItemModule.java:336-346`). The name is thematic, not physical.

`RenderOverlay` is also not the glasses renderer. It renders flares for the held sensor, block
scanner and chat modules (`SRC/gameplay/client/RenderOverlay.java:95-202`); the glasses canvas is
rendered entirely by `CanvasHandler` and `CanvasObject` subclasses.

### 1.2 Value assessment for FuzziPeripherals

| Feature | Reuse value | Port risk | Recommendation |
|---|---|---|---|
| Neural Interface | High: the "wearable CC computer + module host" idea is exactly the hard part of a wearable track | Very high: 1.12 capabilities, armor/item NBT computer, entity rendering, permissions | Study and redesign; do not port directly |
| Overlay Glasses | High for the canvas object model and 2D/3D unified API | High: bespoke GL, FBO, 1.12-only entity render hooks | Reuse the object-model and protocol ideas, not the renderer or the module-only hosting model |
| Kinetic Augment | High for the action catalog and cost/range rules | Very high: entity control, fake players, 1.12-only mob classes, permission hazards | Treat as a new entity-control subsystem with explicit leases and opt-in |
| Keyboard | Medium: event-only module is a clean idea, but OPI's keyboard target already differs | Medium: global client key capture, packet trust, CC-Legacy API differences | Reuse batching/attach-detach shape; redesign capture and authentication for OPI events |

---

## 2. Shared machinery you must understand first

All four features are thin gameplay layers over Plethora's method/context/module framework. Without
this section the per-feature APIs look like magic.

### 2.1 Modules are capability providers with a `ResourceLocation` ID

- Module IDs are `org.squiddev.plethora.gameplay.modules.PlethoraModules`: `introspection`, `laser`,
  `scanner`, `sensor`, `kinetic`, `chat`, `glasses`, `chat_creative`
  (`SRC/gameplay/modules/PlethoraModules.java:9-32`).
- The item is `ItemModule`, a single item with damage-value subtypes; `getModule()` is
  `new ResourceLocation("plethora", name)` (`SRC/gameplay/modules/ItemModule.java:279-285`).
- The module handler capability is provided by `ItemModule.ItemModuleHandler`
  (`SRC/gameplay/modules/ItemModule.java:236-275`). Module item validity in an inventory slot is
  "has `MODULE_HANDLER_CAPABILITY`" (`SRC/gameplay/neural/NeuralItemHandler.java:42-47`).
- Module availability is deliberately different by host: `TURTLE_MODULES`, `POCKET_MODULES`,
  `VEHICLE_MODULES` (`SRC/gameplay/modules/PlethoraModules.java:34-59`). **Glasses is in none of
  these lists; kinetic is in pocket and vehicle but not the generic turtle list.**

### 2.2 Methods are annotation-registered, then code-generated per peripheral

- Methods are declared with `@PlethoraMethod` and discovered by ASM scanning at post-init:
  `Registry.register(asmData)`, `PlethoraMethodRegistry.loadAsm(asmData)`, `buildRegistries()`
  (`SRC/core/PlethoraCore.java:88-102`).
- `@PlethoraMethod` supports `name`, `module`, `worldThread` (default true) and automatic argument
  binding (`SRC/api/method/wrapper/PlethoraMethod.java:44-70`).
- `worldThread = false` means the generated wrapper calls `safeBake()` and runs the method directly
  on the CC computer thread; `worldThread = true` means it is deferred through
  `MethodResult.nextTick(...)` (`SRC/core/wrapper/MethodClassLoader.java:126-135,148`).
- A module container is baked into a single peripheral named `neuralInterface` for the neural
  interface (`SRC/gameplay/neural/NeuralHelpers.java:184-191`). The peripheral's method list is the
  union of all methods whose required contexts are satisfiable.
- Stale module handles are detected two ways: `get()` compares each module item stack against the
  snapshot and throws `LuaException("The ... module has been removed")`; `safeGet()` compares a
  module hash (`SRC/gameplay/neural/NeuralHelpers.java:142-166`).

### 2.3 Costs are a capability, not a per-method check

- `ICostHandler` exposes `get`, `consume`, and `await(amount, continuation)`
  (`SRC/api/method/ICostHandler.java:21-57`).
- The default handler regenerates `initial=100`, `regen=10`/tick, `limit=100`, can await regeneration
  by default, and can allow negative energy if configured
  (`SRC/core/ConfigCore.java:39-79`, `SRC/core/capabilities/DefaultCostHandler.java:17-70`).
- Defaults for the gameplay modules are mostly free: `Kinetic.launchCost=0`, `walkCost=0`,
  `teleportCost=0`, `propelCost=0`; only `shootCost=20` is non-zero
  (`SRC/gameplay/ConfigGameplay.java:68-174`). This matters: several "expensive" actions are free by
  default, and glasses/keyboard never call the cost handler at all.

### 2.4 Threading model

- CC computer methods execute on the computer thread; `worldThread=true` results are bounced to the
  server thread through `MethodResult.nextTick` and a `TaskRunner` updated each server tick
  (`SRC/core/executor/TaskRunner.java:18-43`, `SRC/core/executor/BasicExecutor.java:26-48`).
- Glasses methods are `worldThread=false`, so they mutate the canvas from the computer thread;
  `CanvasServer` methods are `synchronized`, but network sends in `addServer`/`removeServer` happen
  from that thread too (`SRC/gameplay/modules/glasses/CanvasServer.java:46-58`,
  `SRC/gameplay/modules/glasses/CanvasHandler.java:48-60`).

---

## 3. Neural Interface

### 3.1 Player-facing behavior

1. Craft the interface from a pocket computer plus gold/iron/redstone/cable
   (`ASSETS/recipes/neural_interface.json`). The shaped recipe copies the center pocket computer's
   computer ID, label and `rom_id` to the result
   (`SRC/gameplay/neural/CraftingNeuralInterface.java:35-56`).
2. Wear it in the helmet slot. On players it may instead go in a Baubles HEAD slot if Baubles is
   loaded (`SRC/gameplay/neural/NeuralHelpers.java:58-94`). It is fake armor: no protection, no
   durability (`SRC/gameplay/neural/ItemNeuralInterface.java:66-77,336-349`).
3. It equips to non-player `EntityLivingBase` mobs by right-clicking with the item, but never to
   players (`SRC/gameplay/neural/ItemNeuralInterface.java:80-102`; the registry rejects
   `EntityPlayer` and children, `SRC/gameplay/neural/NeuralRegistry.java:27-35`). Equipping on a mob
   forces a 100% drop chance and entity persistence
   (`SRC/gameplay/neural/ItemNeuralInterface.java:86-92`).
4. Right-click with the **Neural Connector** to turn on the interface computer and open its terminal.
   Right-click a mob with the connector to open that mob's interface GUI
   (`SRC/gameplay/neural/ItemNeuralConnector.java:27-63`).
5. The interface is a real CC computer: advanced family, 39x13 terminal, own save directory
   (`SRC/gameplay/neural/NeuralComputer.java:39-41`,
   `SRC/gameplay/neural/ItemComputerHandler.java:22-23`,
   `SRC/gameplay/neural/ItemNeuralInterface.java:215-220`).

### 3.2 Inventory and equipment slots

- 10 item slots stored in the item's NBT: 5 peripheral slots (0-4) and 5 module slots (5-9)
  (`SRC/gameplay/neural/NeuralHelpers.java:51-54`).
- Slot validity: peripheral slots require `PERIPHERAL_HANDLER_CAPABILITY` or
  `PERIPHERAL_CAPABILITY`; module slots require `MODULE_HANDLER_CAPABILITY`
  (`SRC/gameplay/neural/NeuralItemHandler.java:39-48`).
- Slot capacity is 1 (`SRC/gameplay/neural/NeuralItemHandler.java:143-146`).
- The GUI shows a cross of 5 slots and a swap button between "peripherals" and "modules"; both slot
  sets exist at the same five positions and the hidden set is moved to `-2000`
  (`SRC/gameplay/neural/ContainerNeuralInterface.java:27-38`,
  `SRC/gameplay/client/gui/GuiNeuralInterface.java:85-94,154-171`).
- The 5 peripheral slots are exposed to the computer as sides TOP, BOTTOM, FRONT, RIGHT, LEFT; the
  BACK side is reserved for the single combined module peripheral. This comes from skipping slot 2
  (`BACK = 2`) when mapping sides (`SRC/gameplay/neural/NeuralHelpers.java:56`,
  `SRC/gameplay/neural/NeuralComputer.java:112-123`).

### 3.3 GUI and rendering

- `GuiNeuralInterface` is a `GuiContainer` with a `WidgetTerminal` at 39x13 and a 254x217 background
  (`SRC/gameplay/client/gui/GuiNeuralInterface.java:24-50`).
- It forwards keyboard, mouse and scroll to the terminal widget, and forces key repeat on because JEI
  changes the global repeat setting (`SRC/gameplay/client/gui/GuiNeuralInterface.java:52-108`).
- The worn model is a `ModelBiped` headwear overlay (`SRC/gameplay/client/ModelInterface.java:15-61`).
  For players with Baubles it is drawn as a `RenderPlayer` layer
  (`SRC/gameplay/client/LayerBaublesInterface.java:13-32`).
- For mobs, `RenderInterfaceLiving` injects a render layer into the vanilla renderer of about 40
  entity classes, choosing a full interface or a monocle and hard-coded per-entity offsets/rotations
  (`SRC/gameplay/client/RenderInterfaceLiving.java:22-94`). It reaches model parts through
  `ObfuscationReflectionHelper` with 1.12 SRG field names
  (`SRC/gameplay/client/RenderInterfaceLiving.java:123-190`). This is a 1.12-only hack and one of the
  least portable pieces in the whole snapshot.

### 3.4 Networking

There is no dedicated neural-interface packet. ComputerCraft transports the terminal and computer
state:

- The server creates a `ServerComputer` subclass and registers it in
  `ComputerCraft.serverComputerRegistry`; the client creates or looks up a `ClientComputer` from the
  item's `instance_id` (`SRC/gameplay/neural/ItemComputerHandler.java:35-106`).
- GUI opening uses Forge's GUI handler: ID 101 plus a flag for "player" or "entity" and the entity ID
  (`SRC/gameplay/GuiHandler.java:24-30,92-112`).
- Sessions: `session_id` and `instance_id` are stored in item NBT; a session mismatch invalidates the
  instance and forces a fresh `ServerComputer` (`SRC/gameplay/neural/ItemComputerHandler.java:38-71`).

### 3.5 Tick, lifecycle, and data model

Per-tick update chain:

1. Player helmet slot: `onArmorTick` -> `onUpdate(..., forceActive=true)`
   (`SRC/gameplay/neural/ItemNeuralInterface.java:374-378`).
2. Player Baubles HEAD slot: `onWornTick` -> `onUpdate(..., true)`
   (`SRC/gameplay/neural/ItemNeuralInterface.java:250-262`).
3. Non-player: `LivingUpdateEvent` forces `onUpdate(..., true)` for every living entity with an
   interface (`SRC/gameplay/neural/ItemNeuralInterface.java:410-418`). Player inventory updates use
   `onUpdate(..., false)` and only keep an existing server alive
   (`SRC/gameplay/neural/ItemNeuralInterface.java:380-389`).
4. `NeuralComputer.update` sets the world/position, applies the dirty bitmask, refreshes the module
   hash, updates item peripherals with the owner's eye position, attaches changed peripherals, and
   rebuilds the module peripheral when any module slot changed
   (`SRC/gameplay/neural/NeuralComputer.java:72-140`).

NBT keys:

| Key | Where | Meaning |
|---|---|---|
| `session_id` | interface item | CC server session that created the current instance |
| `instance_id` | interface item | CC `ServerComputer` instance ID for the session |
| `id` | interface item | persistent computer ID and save-dir name |
| `items` | interface item | compound of `item0`..`item9`, each a serialized `ItemStack` |
| `dirty` | interface item | short bitmask of slots changed since last sync |
| `module_data` | interface item | per-module `NBTTagCompound` map keyed by module `ResourceLocation` |
| `rom_id` | interface item | copied from the source pocket computer by the recipe |
| `cosmetic` | interface item | Botania cosmetic overlay stack |
| `level` | any module item | scanner/sensor upgrade level (not kinetic/glasses) |
| `bound_name`, `id_upper`, `id_lower` | module item | player binding for introspection/chat modules |

`NeuralItemHandler` implements `IItemHandlerModifiable` but stores everything in the item's NBT rather
than a capability. The class comment calls it "horrible" and points at issue #12
(`SRC/gameplay/neural/NeuralItemHandler.java:16-20`). Every `getStackInSlot` deserializes a new
`ItemStack` from NBT (`SRC/gameplay/neural/NeuralItemHandler.java:65-73`), which is called repeatedly
by the container and by the computer's slot sync.

Module data is persisted with the item: `NeuralAccess.getData()` returns a per-module compound and
`markDataDirty()` causes `NeuralComputer.update` to write the whole map back into the item
(`SRC/gameplay/neural/NeuralHelpers.java:229-238`,
`SRC/gameplay/neural/NeuralComputer.java:128-137`). Glasses stores its canvas ID there.

### 3.6 Lua / peripheral API surface

The neural interface does **not** add a Lua peripheral of its own. It is a computer. Its Lua-visible
surface is:

1. A normal CC computer API (terminal, filesystem via `computer/<id>`, advanced family).
2. One peripheral on the BACK side, type `neuralInterface`, containing the union of all methods from
   installed modules (`SRC/gameplay/neural/NeuralHelpers.java:187`).
3. Up to five item peripherals on the other sides, resolved from
   `PERIPHERAL_CAPABILITY` or `PERIPHERAL_HANDLER_CAPABILITY`
   (`SRC/gameplay/neural/NeuralHelpers.java:102-112`).

Typical Lua:

```lua
local neural = peripheral.find("neuralInterface")
neural.launch(0, -45, 1)          -- kinetic module
local canvas = neural.canvas()    -- glasses module
canvas.addText({ x = 8, y = 8 }, "hello")
```

Method names are flattened onto the single peripheral; there is no sub-object for "the kinetic
module" or "the glasses module". The module gate is enforced when the method set is baked, so a
method from a missing module simply does not exist.

### 3.7 Integration points

- **ComputerCraft**: subclasses `ServerComputer`; uses `ComputerCraft.serverComputerRegistry`,
  `ComputerCraftAPI.createUniqueNumberedSaveDir`, `ComputerCraftAPI.createSaveDirMount`,
  `IComputerItem`, `IMedia`, `IContainerComputer`, `WidgetTerminal`
  (`SRC/gameplay/neural/ItemComputerHandler.java:35-106`,
  `SRC/gameplay/neural/ItemNeuralInterface.java:195-242`,
  `SRC/gameplay/neural/ContainerNeuralInterface.java:152-156`).
- **Modules**: the interface is the only host that gives the glasses module a canvas; it also hosts
  kinetic, sensor, scanner, introspection, chat and creative chat modules.
- **Pocket computers**: the craft is an upgrade path from a pocket computer and preserves the
  computer ID, so files and label carry over. The interface is not a pocket upgrade itself.
- **Turtles**: not applicable.
- **Baubles**: optional HEAD bauble, with a separate render layer.
- **Botania**: optional cosmetic item stored in the item tag.
- **Other Plethora systems**: cost handler comes from the owner entity
  (`SRC/gameplay/neural/NeuralHelpers.java:141`), so a neural interface's methods use the default
  cost pool of the wearer (or a capability override if another mod attaches one).

### 3.8 Edge cases, bugs, limitations

- **No ownership or access control.** The connector opens the interface of any non-player living
  entity in reach (`SRC/gameplay/neural/ItemNeuralConnector.java:47-63`). Any player who can reach a
  mob with an interface can turn its computer on and run its programs, including kinetic modules.
  `ContainerNeuralInterface.canInteractWith` only checks aliveness and stack identity, not distance,
  owner, or permission (`SRC/gameplay/neural/ContainerNeuralInterface.java:74-77`).
- **Mob persistence is forced.** Equipping on a mob sets drop chance 2 and persistence
  (`SRC/gameplay/neural/ItemNeuralInterface.java:86-92`), so interface mobs accumulate.
- **No distance check after opening.** A container stays valid while the player walks away, as long
  as both are alive and the stack is unchanged.
- **NBT-in-item inventory is slow and fragile.** Every slot read deserializes NBT; the dirty bitmask
  is a `short`, and `NeuralComputer.update` writes module data back through
  `stack.getTagCompound().setTag(...)` (`SRC/gameplay/neural/NeuralComputer.java:128-137`), assuming a
  tag exists. It does in normal flow, but it is not defensive.
- **Per-mob computers are expensive.** Every living entity with an interface gets a full
  `ServerComputer` plus a `TaskRunner`, updated every entity tick. There is no cap or pooling.
- **Right-click is suppressed when aiming at an entity.** `onItemRightClick` returns SUCCESS without
  equipping if the ray hits a valid living entity and the held stack has count 1
  (`SRC/gameplay/neural/ItemNeuralInterface.java:106-115`). This exists to let
  `itemInteractionForEntity` handle it, but it also silently swallows the click.
- **GUI-swap slot trick.** Hidden slots are moved off-screen rather than removed; automation or
  third-party inventory code that ignores slot positions can still see both sets.
- **`getArmorModel` always returns the normal model**, even for mobs that should get the monocle
  (`SRC/gameplay/neural/ItemNeuralInterface.java:391-396`); the mob renderer overrides this per entity
  at render time.
- **Player renderer only via Baubles.** If Baubles is absent, the player's worn interface has no
  armor layer injection; it relies on the vanilla armor model path.
- **Computer filesystem is per-interface.** Two interfaces crafted from different pocket computers
  have different IDs; two interfaces copied with NBT share a computer ID and therefore a save dir.
  There is no duplicate-ID guard.

---

## 4. Overlay Glasses

### 4.1 What "glasses" means in Plethora

The module is `plethora:glasses`, item `plethora:module` damage 6
(`SRC/gameplay/modules/PlethoraModules.java:14-16,25-26`). Its recipe output is a module, not armor
(`ASSETS/recipes/module_glasses.json`), and its name/description is "Overlay glasses" / "Renders an
overlay over the world" (`ASSETS/lang/en_US.lang:45-46`).

The module has no armor, bauble, or item render behavior of its own. Its only context is:

```java
case GLASSES_ID: {
    Object owner = access.getOwner();
    EntityPlayerMP ownerEntity = owner instanceof EntityPlayerMP ? (EntityPlayerMP) owner : null;
    if (ownerEntity != null && !(ownerEntity instanceof FakePlayer)) {
        CanvasServer glasses = new CanvasServer(access, ownerEntity);
        builder.addContext(moduleKey, glasses).addAttachable(glasses);
    }
    break;
}
```

(`SRC/gameplay/modules/ItemModule.java:336-346`)

Consequences:

- Installed in a mob's neural interface: owner is not `EntityPlayerMP`, so **no canvas exists** and
  `canvas()`/`canvas3d()` have no context. The module is inert.
- Installed in a Manipulator block: same, the owner is a tile/access, not a player, so inert.
- Only the player's own worn interface produces a canvas. The client renderer finds it by reading
  the player's neural-interface item NBT (`SRC/gameplay/modules/glasses/CanvasHandler.java:103-123`).
- The player must be wearing the interface; the module does not work from the inventory.

The module is also excluded from turtle, pocket and vehicle module lists
(`SRC/gameplay/modules/PlethoraModules.java:34-59`), and it is not registered as a pocket or turtle
upgrade. So the only real host is the neural interface.

### 4.2 Acquisition and equipment

- Crafted from two peripheral items, iron, gold, an iron helmet, and a computer peripheral
  (`ASSETS/recipes/module_glasses.json`).
- Installed in one of the 5 module slots of a neural interface
  (`SRC/gameplay/neural/NeuralHelpers.java:51-54`).
- No equipment slot of its own; no armor value; no world model.
- No level or upgrade recipe.

### 4.3 Architecture: server canvas, client canvas, object registry

| Component | Role | File |
|---|---|---|
| `CanvasHandler` | Global registry of server canvases and client canvases; server tick flush; 2D HUD and 3D world render entry points | `SRC/gameplay/modules/glasses/CanvasHandler.java` |
| `CanvasServer` | Authoritative object tree, dirty tracking, add/update/remove messages, ID allocation, attach/detach | `SRC/gameplay/modules/glasses/CanvasServer.java` |
| `CanvasClient` | Mirror object tree used by the renderer; sorted child sets for draw order | `SRC/gameplay/modules/glasses/CanvasClient.java` |
| `BaseObject` | ID, parent, type byte, dirty flag, `writeInitial`/`readInitial`, `draw` | `SRC/gameplay/modules/glasses/BaseObject.java` |
| `ObjectRegistry` | Type byte to factory mapping and wire read/write | `SRC/gameplay/modules/glasses/objects/ObjectRegistry.java` |
| Messages | `MessageCanvasAdd`, `MessageCanvasUpdate`, `MessageCanvasRemove` | same package |

Canvas constants: 512x288 logical units (16:9), object groups with IDs `0` (2D root) and `1` (3D
root), and a global atomic canvas ID (`SRC/gameplay/modules/glasses/CanvasHandler.java:30-46`).

Object types are a fixed byte enum
(`SRC/gameplay/modules/glasses/objects/ObjectRegistry.java:10-24`):

| Byte | Type | Class |
|---:|---|---|
| 0 | `RECTANGLE_2D` | `Rectangle` |
| 1 | `LINE_2D` | `Line` |
| 2 | `DOT_2D` | `Dot` |
| 3 | `TEXT_2D` | `Text` |
| 4 | `TRIANGLE_2D` | `Triangle` |
| 5 | `POLYGON_2D` | `Polygon` |
| 6 | `LINE_LOOP_2D` | `LineLoop` |
| 7 | `ITEM_2D` | `Item2D` |
| 8 | `GROUP_2D` | `ObjectGroup2D` |
| 9 | `ORIGIN_3D` | `ObjectRoot3D` |
| 10 | `FRAME_3D` | `ObjectFrame` |
| 11 | `BOX_3D` | `Box` |
| 12 | `ITEM_3D` | `Item3D` |
| 13 | `LINE_3D` | `Line3D` |

Object IDs are server-allocated per canvas starting at 2, because 0 and 1 are the roots
(`SRC/gameplay/modules/glasses/CanvasServer.java:32-44,60-62`). IDs are recycled only on server
restart; there is no client-side ID allocation.

### 4.4 Lifecycle and attach/detach

- `CanvasServer` is an `IAttachable`. Attach writes its canvas ID into the module's persisted data
  and registers with `CanvasHandler`, which sends `MessageCanvasAdd` to the owner
  (`SRC/gameplay/modules/glasses/CanvasServer.java:46-51`,
  `SRC/gameplay/modules/glasses/CanvasHandler.java:48-53`).
- Detach unregisters and removes the `id` tag
  (`SRC/gameplay/modules/glasses/CanvasServer.java:53-58`).
- Attach/detach are driven by `AttachableWrapperPeripheral.attach/detach`, which use a reference
  count so multiple computers attached to the same peripheral only trigger once
  (`SRC/core/AttachableWrapperPeripheral.java:28-50`).
- Because the module peripheral is rebuilt when module slots change
  (`SRC/gameplay/neural/NeuralComputer.java:120-123`), removing the glasses item detaches the canvas
  and sends a remove message. Re-adding creates a new canvas with a new ID.

### 4.5 Tick and network flow

Server:

1. `TickEvent.ServerTickEvent` START iterates every registered server canvas and sends one
   `MessageCanvasUpdate` if any object is dirty or any object was removed
   (`SRC/gameplay/modules/glasses/CanvasHandler.java:89-101`).
2. `CanvasServer.getUpdateMessage` polls `pollDirty()` on every object and collects removed IDs; it
   sends nothing if both are empty (`SRC/gameplay/modules/glasses/CanvasServer.java:82-102`).
3. The update message serializes **the full initial state of every changed object**, not a field
   delta (`SRC/gameplay/modules/glasses/MessageCanvasUpdate.java:45-58`). A moved 255-point polygon
   re-sends all 255 points.

Client:

1. `MessageCanvasAdd` builds a new `CanvasClient`, reads all objects, sorts by ID so parents load
   before children (`SRC/gameplay/modules/glasses/MessageCanvasAdd.java:22-53`).
2. `MessageCanvasUpdate` updates or removes objects under `synchronized (canvas)`
   (`SRC/gameplay/modules/glasses/MessageCanvasUpdate.java:60-69`).
3. `MessageCanvasRemove` removes the canvas (`SRC/gameplay/modules/glasses/MessageCanvasRemove.java:27-33`).
4. `CanvasClient` keeps `Int2ObjectMap<BaseObject>` plus `Int2ObjectMap<IntSortedSet>` children, so
   draw order is ascending object ID (`SRC/gameplay/modules/glasses/CanvasClient.java:12-62`).

All three canvas packets are server-to-client only, registered under packet IDs 4, 5 and 6
(`SRC/gameplay/Plethora.java:81-83`, `SRC/gameplay/registry/Packets.java:36-52`).

### 4.6 Rendering

**2D canvas (HUD):**

- `RenderGameOverlayEvent.Post` for `ElementType.HELMET` only.
- Pushes a matrix, translates Z by -100, scales by screen width/512 and height/288, and draws the 2D
  root's children (`SRC/gameplay/modules/glasses/CanvasHandler.java:125-154`).
- Because X and Y are scaled independently, a non-16:9 window stretches the canvas.
- After drawing it re-enables texture 2D and cull but does not restore depth/lighting/blend state
  (`SRC/gameplay/modules/glasses/CanvasHandler.java:149-153`).

**3D canvas (world):**

- `RenderWorldLastEvent` draws the 3D root's children
  (`SRC/gameplay/modules/glasses/CanvasHandler.java:156-171`).
- `ObjectRoot3D` stores an origin and dimension; it recenters on the owner's eye position plus an
  optional offset (`SRC/gameplay/api/EntityWorldLocation.java:30-40`,
  `SRC/gameplay/modules/glasses/objects/object3d/ObjectRoot3D.java:32-40`).
- The root skips drawing when the viewer is in another dimension or farther than
  `renderDistanceChunks * 16` from the origin (`SRC/gameplay/modules/glasses/objects/object3d/ObjectRoot3D.java:54-79`).
- It translates by `origin - viewer`, then draws children.

**3D frames containing 2D objects:**

- `ObjectFrame` is a `Frame2D` positioned/rotated in the world. It draws its 2D children into a
  shared static framebuffer with an ortho projection, then draws that texture as a quad
  (`SRC/gameplay/modules/glasses/objects/object3d/ObjectFrame.java:99-172`).
- It uses `FramebufferGlasses.FRAME_3D`, a single static FBO shared by all frames
  (`SRC/gameplay/client/FramebufferGlasses.java:20-28`). Nested frames will bind the same FBO while
  already rendering into it; this is feedback and undefined behavior. The code comment admits the
  fallback path is "so buggy anyway"
  (`SRC/gameplay/modules/glasses/objects/object3d/ObjectFrame.java:143-145`).
- If FBO setup fails (`OpenGlHelper.framebufferSupported` false), the frame draws children directly
  into the world matrix with no clipping.

**Item icons:**

- `Item2D` and `Item3D` render an `ItemStack` (item registry name plus damage) via
  `RenderItem`. `Item2D` uses a second shared static framebuffer, `ITEM_2D`, to discard transparent
  pixels (`SRC/gameplay/modules/glasses/objects/object2d/Item2D.java:119-187`,
  `SRC/gameplay/client/FramebufferGlasses.java:21`).
- `Item3D` renders the item model directly with optional depth test
  (`SRC/gameplay/modules/glasses/objects/object3d/Item3D.java:146-179`).

**Framebuffer helper:**

- `FramebufferGlasses` creates an RGBA texture plus a depth renderbuffer, nearest filtering, scaled
  by `ConfigGameplay.Glasses.framebufferScale` (default 1)
  (`SRC/gameplay/client/FramebufferGlasses.java:39-89`,
  `SRC/gameplay/ConfigGameplay.java:270-282`).
- Disposal only happens when the scale changes or explicitly called; there is no resource-reload
  hook (`SRC/gameplay/client/FramebufferGlasses.java:30-48`).

### 4.7 Lua API surface

All methods are `worldThread = false` and none consult the cost handler. Object methods are attached
to the object target type; factory methods to a group target; `canvas`/`canvas3d` require the
`plethora:glasses` module.

#### 4.7.1 Canvas entry points

| Method | Args | Returns | Notes |
|---|---|---|---|
| `canvas()` | - | `Frame2D` object | 2D HUD root, 512x288; requires glasses module |
| `canvas3d()` | - | `Origin3D` object | 3D world root; requires glasses module |
| `clear()` | - | - | Removes all children of the target group (`MethodsCanvas.java:30-33`) |
| `remove()` | - | - | Removes the target object from the canvas (`MethodsCanvas.java:35-38`) |

#### 4.7.2 2D group factories (`MethodsCanvas2D`)

| Method | Args | Returns |
|---|---|---|
| `addRectangle(x, y, width, height[, color])` | numbers; color default `0xFFFFFFFF` | `Rectangle` |
| `addLine(start, end[, color[, thickness]])` | point tables; thickness default 1 | `Line` |
| `addDot(position[, color[, size]])` | point; size default 1 | `Dot` |
| `addText(position, contents[, color[, size]])` | string; size default 1 | `Text` |
| `addTriangle(p1, p2, p3[, color])` | three points | `Triangle` |
| `addPolygon(points...[, color])` | varargs points, last numeric arg is color | `Polygon` |
| `addLines(points...[, color[, thickness]])` | varargs, last two numeric args color/thickness | `LineLoop` |
| `addItem(position, item[, damage[, scale]])` | item registry name; scale default 1 | `Item2D` |
| `addGroup(position)` | point | `ObjectGroup2D` |
| `getSize()` | - | width, height (on `Frame2D`) |

(`SRC/gameplay/modules/glasses/methods/MethodsCanvas2D.java:27-188`)

Point tables accept either `{x=..., y=...}` or `{1, 2}`; the helper validates numbers
(`SRC/gameplay/modules/glasses/methods/ArgumentPointHelper.java:26-47`).

#### 4.7.3 3D group factories (`MethodsCanvas3D`)

| Method | Args | Returns |
|---|---|---|
| `create([offset])` | optional `Vec3` offset | `ObjectRoot3D` (on `Origin3D`) |
| `addFrame(position)` | `Vec3` | `ObjectFrame` |
| `addBox(x, y, z[, width, height, depth][, color])` | if 4 or fewer args, size defaults to 1 and arg 4 is color | `Box` |
| `addLine(start, end[, thickness[, color]])` | two `Vec3` points | `Line3D` |
| `addItem(position, item[, damage[, scale]])` | item registry name | `Item3D` |

(`SRC/gameplay/modules/glasses/methods/MethodsCanvas3D.java:27-122`)

#### 4.7.4 Object mutators

| Interface | Methods | Applies to |
|---|---|---|
| `Positionable2D` | `getPosition()` -> x,y; `setPosition(x, y)` | 2D objects/groups |
| `Positionable3D` | `getPosition()` -> x,y,z; `setPosition(x, y, z)` | 3D objects/groups |
| `Rotatable3D` | `getRotation()` -> x,y,z or nil; `setRotation([x,y,z])` | `ObjectFrame`, `Item3D` |
| `DepthTestable` | `isDepthTested()`; `setDepthTested(boolean)` | `ObjectFrame`, `Box`, `Line3D`, `Item3D` |
| `Scalable` | `getScale()`; `setScale(scale)` (rejects <= 0) | `Text`, `Dot`, `Line`, `LineLoop`, `Item2D`, `Item3D`, `Line3D` |
| `Colourable` | `getColor`/`getColour`; `setColor`/`setColour(color)` or `(r,g,b[,a])`; `getAlpha`; `setAlpha` | all colored objects |
| `TextObject` | `getText`; `setText` (max 512 chars); `setShadow`; `hasShadow`; `getLineHeight`; `setLineHeight` | `Text` |
| `ItemObject` | `getItem()` -> name, damage; `setItem(item[, damage])` | `Item2D`, `Item3D` |
| `MultiPoint2D` | `getPoint(idx)` -> x,y; `setPoint(idx, x, y)`; 1-based | `Line`, `Triangle`, `Polygon`, `LineLoop` |
| `MultiPoint3D` | `getPoint(idx)` -> x,y,z; `setPoint(idx, x, y, z)`; 1-based | `Line3D` |
| `MultiPointResizable2D` | `getPointCount`; `insertPoint([idx,] x, y)`; `removePoint(idx)`; max 255 | `Polygon`, `LineLoop` |
| `Rectangle` | `getSize()`; `setSize(width, height)` | `Rectangle` |
| `Box` | `getSize()`; `setSize(width, height, depth)` | `Box` |
| `ObjectRoot3D` | `recenter([offset])` | 3D root |

Citations: `Positionable2D.java:13-28`, `Positionable3D.java:10-25`, `Rotatable3D.java:13-31`,
`DepthTestable.java:6-19`, `Scalable.java:10-24`, `Colourable.java:12-64`,
`TextObject.java:14-57`, `ItemObject.java:14-33`, `MultiPoint2D.java:16-36`,
`MultiPoint3D.java:16-36`, `MultiPointResizable2D.java:14-55`, `Rectangle.java:99-107`,
`Box.java:147-155`, `ObjectRoot3D.java:81-88`.

#### 4.7.5 API quirks worth knowing

- `Colourable.setColour` has no case for exactly 2 arguments; `setColor(r, g)` falls into the
  4-argument branch and reads `args[3]`, producing an index error
  (`SRC/gameplay/modules/glasses/objects/Colourable.java:29-53`).
- Colors are `0xRRGGBBAA`, not the more common `0xAARRGGBB`; `getColour` returns an unsigned 32-bit
  long (`SRC/gameplay/modules/glasses/objects/Colourable.java:19-23`), and `Text` rotates the bits for
  the font renderer (`SRC/gameplay/modules/glasses/objects/object2d/Text.java:163-168`).
- `Line3D.setScale` silently clamps to 1..5 because large GL line widths are unreliable
  (`SRC/gameplay/modules/glasses/objects/object3d/Line3D.java:135-142`).
- `MultiPointResizable2D.insertPoint` checks `> MAX_SIZE` rather than `>=`, and its error text says
  "To many vertices" (`SRC/gameplay/modules/glasses/objects/object2d/MultiPointResizable2D.java:32-38`).
- `Text` supports newlines and tabs, with a hand-rolled formatting-code carry-over
  (`SRC/gameplay/modules/glasses/objects/object2d/Text.java:21-45,179-215`).
- `ObjectFrame` uses no explicit size; its child coordinate space is the 512x288 canvas scaled by
  1/64 per world block (`SRC/gameplay/modules/glasses/objects/object3d/ObjectFrame.java:32-36,106-108`).

### 4.8 Data model and persistence

- Objects live only in `CanvasServer.objects` and `childrenOf` (`Int2ObjectMap`, `IntSet`)
  (`SRC/gameplay/modules/glasses/CanvasServer.java:27-35`).
- Nothing besides the canvas ID is persisted. The ID is stored in the interface item's
  `module_data -> plethora:glasses -> id` (`SRC/gameplay/modules/glasses/CanvasServer.java:46-58`).
- On server restart, the object tree is gone; the stale ID remains in item NBT until the peripheral
  detaches/reattaches, which happens when the computer is turned on or modules change.
- There is no quota: no object count limit, no per-message or per-tick budget, no text total limit
  beyond 512 per string, no polygon limit beyond 255 per object.
- No Z-order or per-object visibility property; draw order is object ID order.
- No hit testing, no per-object clickability, no user data field.

### 4.9 Edge cases, bugs, limitations

- **Module is host-restricted.** Player-only canvas means glasses cannot be used from a Manipulator,
  pocket computer, turtle, or mob interface. The only supported host is the neural interface.
- **No rate limiting or cost.** A Lua loop can create objects or mutate them as fast as the computer
  thread runs. Dirty objects are serialized in full once per server tick; a large tree produces large
  packets and client allocations.
- **Full-state resend.** Every change re-sends the whole object. There is no field-level delta and no
  compression.
- **Shared static FBOs.** Nested frames and multiple frames reuse one buffer; item icons reuse
  another. No disposal on world unload or resource reload.
- **State leaks.** 2D overlay and 3D rendering change GL state (depth, alpha, cull, lighting, line
  width, texture) with inconsistent restoration; `BaseObject.setupFlat` disables alpha and texture
  (`SRC/gameplay/modules/glasses/BaseObject.java:115-123`).
- **Client map is never cleared on disconnect.** `CanvasHandler.clear()` exists
  (`SRC/gameplay/modules/glasses/CanvasHandler.java:80-87`) but is not called anywhere; the static
  `client` map can retain stale canvases across world switches until a remove/add message arrives.
- **Stale ID window.** The client `getCanvas` looks up by ID from item NBT; between server restart
  and reattach the ID points at nothing, so nothing renders. A stale ID could also collide with a
  newly allocated canvas in the same session if the old canvas was never removed.
- **Canvas ID is global and never reused.** `nextId()` is a JVM-wide atomic
  (`SRC/gameplay/modules/glasses/CanvasHandler.java:36,44-46`), so IDs grow forever; not a practical
  issue, but not world-scoped.
- **Arbitrary dimension/range gating.** 3D rendering is skipped beyond view distance, but there is
  no per-object culling; all children of a visible root are drawn.
- **No server-side validation of object types on read.** `ObjectRegistry.read` trusts the type byte
  and parent ID; a malformed packet can create objects with a missing parent (the client logs an
  error in `CanvasClient.updateObject`, `SRC/gameplay/modules/glasses/CanvasClient.java:24-35`).
- **Text rendering depends on Minecraft's `FontRenderer`**, so Unicode, formatting and font scaling
  are 1.12-specific.

---

## 5. Kinetic Augment

### 5.1 Player-facing behavior

- The item is `plethora:module` damage 4 (`SRC/gameplay/modules/PlethoraModules.java:23`), named
  "Kinetic augment", "Allows controlling your body via the neural interface"
  (`ASSETS/lang/en_US.lang:29-31`).
- Crafted from pistons, redstone, gold and a Potion of Leaping brew
  (`ASSETS/recipes/module_kinetic.json`).
- **Self-launch**: holding the item and using it like a bow charges for up to 30 ticks (1.5 s); on
  release it launches the player with `power = ticks / 30 * launchMax`
  (`SRC/gameplay/modules/ItemModule.java:142-177`). The charge is purely time-based; no energy is
  consumed and no cost handler is involved.
- In a **neural interface**, it exposes the kinetic methods to that computer, which lets Lua control
  the host entity.
- In a **pocket computer** or **vehicle**, it is a generic module upgrade
  (`SRC/gameplay/modules/PlethoraModules.java:42-59`); in a **turtle**, it is a special upgrade with
  both tool and peripheral behavior (`SRC/gameplay/registry/Registration.java:88-95`).
- In a **Manipulator**, it exposes the same methods relative to the block/owner, but the kinetic
  actions are mostly meaningful only when the owner is an entity.
- No armor slot, no bauble, no HUD.

### 5.2 Equipment and integration matrix

| Host | How | Type |
|---|---|---|
| Neural Interface | module slot | Player or mob host; methods control the host |
| Pocket computer | registered pocket upgrade | Peripheral-only module (`POCKET_MODULES`) |
| Minecart/other vehicle | vehicle upgrade handler | Peripheral-only module (`VEHICLE_MODULES`) |
| Turtle | `TurtleUpgradeKinetic`, custom | `TurtleUpgradeType.Both` (tool + peripheral) |
| Manipulator block | module slot | Peripheral with block/owner context |
| Hand | right-click charge and release | Self-launch only |

The turtle upgrade is registered separately, not through `TURTLE_MODULES`
(`SRC/gameplay/registry/Registration.java:81-103`). Its upgrade ID is the module ID and its adjective
is the item's `.adjective` translation key
(`SRC/gameplay/modules/TurtleUpgradeKinetic.java:18-27`,
`SRC/core/TurtleUpgradeModule.java:48-75`).

### 5.3 Launch mechanics

`ItemModule.launch` (`SRC/gameplay/modules/ItemModule.java:419-447`):

1. Computes unit direction from yaw/pitch.
2. Normalizes by the vector length.
3. If the entity is elytra-flying, multiplies power by `launchElytraScale` (0.4).
4. `addVelocity(motionX * power, motionY * power * launchYScale, motionZ * power)`; `launchYScale`
   default 0.5.
5. Sets `velocityChanged = true`.
6. If `launchFallReset`, it zeroes fall distance while moving upward, or scales it by
   `motionY / -2` when falling slower than terminal velocity.
7. If `launchFloatReset` and the entity is a player, it reflectively sets
   `NetHandlerPlayServer.floatingTickCount` to 0 to avoid the "flying is not enabled" kick.

The fall-reset branch is heuristic and the config comments admit it may not work with custom gravity
(`SRC/gameplay/ConfigGameplay.java:90-106`).

### 5.4 Lua API surface

All kinetic methods require module `plethora:kinetic`. Methods without an explicit module annotation
in the table are still gated by the module's context in practice; the ones below are explicitly
annotated unless noted.

#### 5.4.1 Core kinetic (`MethodsKinetic`)

| Method | Target | Args | Returns | Cost / limits |
|---|---|---|---|---|
| `launch(yaw, pitch, power)` | `Entity` (subtargeted) | yaw/pitch normalized; power 0..`launchMax` (4) | - | `power * launchCost` (0), applied next tick |
| `disableAI()` | `EntityLiving` (origin subtarget) | - | - | Requires `DisableAI` capability |
| `enableAI()` | `EntityLiving` | - | - | Requires `DisableAI` capability |
| `walk(x, y, z[, speed])` | `EntityLiving` | relative coords, each within ±`walkRange` (32); speed 1..`walkSpeed` (3) | boolean, string or nil | `sqrt(x²+y²+z²) * walkCost` then `pathLength * 5 * speed` |
| `isWalking()` | `EntityLiving` | - | boolean | free |

(`SRC/integration/vanilla/method/MethodsKinetic.java:30-123`)

`walk` has a visible double-charge bug: it first awaits `distance * walkCost`, then consumes
`pathLength * 5 * speed` on the computed path; if the second consume fails it returns
"Insufficient energy" after the first charge, and the path is discarded
(`SRC/integration/vanilla/method/MethodsKinetic.java:97-117`).

#### 5.4.2 Item actions (`MethodsKineticActions`)

| Method | Args | Returns | Notes |
|---|---|---|---|
| `use([duration[, hand]])` | duration in ticks; hand `"main"`/`"mainhand"`/`"off"`/`"offhand"` | boolean, string or nil | Ray traces from the host's eyes; uses a fake player for non-players; player hosts use themselves |
| `swing()` | - | boolean, string or nil | Left click: attack entity or dig block; player hosts cannot dig (returns false, "Nothing to do here") |

(`SRC/integration/vanilla/method/MethodsKineticActions.java:29-126`)

#### 5.4.3 Host-specific (`MethodsKineticEntity`)

| Method | Target | Args | Returns | Cost / limits |
|---|---|---|---|---|
| `look(yaw, pitch)` | `EntityLivingBase` | pitch clamped -90..90 | - | free |
| `explode()` | `EntityCreeper` | - | - | free, immediate |
| `teleport(x, y, z)` | `EntityEnderman` | relative, each within ±`teleportRange` (32) | boolean | `distance * teleportCost` (0), next tick |
| `shoot(potency)` | `AbstractSkeleton` | 0.1..1.0 | - | `shootCost * potency` (20 default) |
| `shoot(yaw, pitch)` | `EntityBlaze` | normalized angles | - | `shootCost` |
| `shoot(potency)` | `EntityWitch` | 0.1..1.0 | - | `shootCost * potency` |
| `propel(velocity)` | `EntityMinecart` | ±`propelMax` (2) | - | `abs(velocity) * propelCost` (0); velocity is multiplied by 0.1 internally |

(`SRC/integration/vanilla/method/MethodsKineticEntity.java:61-253`)

`shoot` is overloaded by target type, so the method registry resolves the correct variant per
entity. `look` on a player host uses `NetHandlerPlayServer.setPlayerLocation` with relative
position flags, a 1.12-only packet trick (`SRC/integration/vanilla/method/MethodsKineticEntity.java:61-73`).

#### 5.4.4 Turtle (`MethodsKineticTurtle`)

| Method | Args | Returns | Notes |
|---|---|---|---|
| `use([duration])` | ticks | boolean, string or nil | Always main hand; ray length 1.5 |
| `swing()` | - | boolean, string or nil | Dig or attack in front of the turtle |

(`SRC/integration/computercraft/MethodsKineticTurtle.java:26-81`)

The turtle upgrade's tool behavior digs up to 4 times at the same ray hit to compensate for turtle
cooldown (`SRC/gameplay/modules/TurtleUpgradeKinetic.java:31-66`).

### 5.5 AI disabling

- `disableAI`/`enableAI` use a capability `plethora:disableAI` with persisted NBT
  (`SRC/integration/vanilla/DisableAI.java:24-45`).
- Disabling clears the entity's path and injects an `EntityAIBase` with `Integer.MIN_VALUE` priority
  and mutex bits `Integer.MAX_VALUE`, plus a no-op `EntityLookHelper` that it restores on reset
  (`SRC/integration/vanilla/DisableAI.java:81-200`).
- The AI task stays registered and watches the capability; it does not remove itself when enabled.
- State persists via `ICapabilitySerializable`, but nothing restores it if a mod or reload drops the
  capability. There is no lease, timeout, or auto-enable on logout/death.

### 5.6 Edge cases, bugs, limitations

- **Self-launch is free and unbounded by energy.** Only charge time limits it, and `launchFallReset`
  deliberately cancels fall damage. This is a movement exploit by design; config can disable the
  fall reset but not the launch.
- **`launch` power is bounded only by `launchMax`**, and `launchMax` is an `int` config with min 0
  but no practical upper bound; a pack can set it arbitrarily high.
- **`walk` double-charges** and returns failure after spending the first charge.
- **`walk` path cost can be enormous** (`pathLength * 5 * speed`) and is only checked after path
  computation.
- **`use` can trigger arbitrary item right-click behavior on the host**, including eating, shooting,
  placing blocks, or opening GUIs. On players it uses the player directly, so it can consume the
  player's own items. On mobs it uses `PlethoraFakePlayer`.
- **`swing` on a player cannot dig** (returns "Nothing to do here"), but can attack.
- **Fake player lifecycle must be perfect.** `FakePlayerProviderEntity`/`Turtle` load/unload around
  every action; missing cleanup leaves fake players in the world. Plethora has a global guard that
  cancels `PlethoraFakePlayer` spawn events and logs an error
  (`SRC/core/PlethoraCore.java:174-183`).
- **Chat/identity is adjacent to kinetic but separate.** The kinetic module itself does not inject
  chat, but the same neural interface can run a chat module with a bound profile, which creates
  `PlethoraFakePlayer` messages under another player's identity
  (`SRC/gameplay/modules/methods/MethodsChat.java:37-96`). For a port, kinetic and identity must be
  reviewed together.
- **1.12-specific mobs and reflection.** `EntityEvoker`, `EntityIllager`, `EntityParrot`, SRG
  reflection and `getArrow` reflection in `MethodsKineticEntity` do not exist in 1.7.10.
- **Turtle upgrade IDs are `ResourceLocation`s in 1.12**; 1.7.10/CC-Legacy turtle upgrades use integer
  IDs and `IIcon` (`SRC/core/TurtleUpgradeModule.java:48-56`).
- **No explicit owner/lease.** The module's authority is "whoever is running the computer that hosts
  this interface." There is no per-action player check and no way to revoke control short of
  removing the module or turning the computer off.

---

## 6. Keyboard

### 6.1 Player-facing behavior

- The item is `plethora:keyboard` (`SRC/gameplay/registry/Registration.java:72`), crafted from
  stone, iron and a computer peripheral (`ASSETS/recipes/keyboard.json`).
- **Shift+right-click a block computer** to bind the keyboard to its position/dimension; shift+right
  click a non-computer block to clear the binding
  (`SRC/gameplay/keyboard/ItemKeyboard.java:56-105`).
- **Right-click** opens a GUI that forwards keystrokes to the bound block computer, or, if unbound,
  to the wearer's neural interface computer (`SRC/gameplay/keyboard/ItemKeyboard.java:143-161`).
- The GUI is an invisible `GuiScreen` with a 1x1 terminal widget used only to capture input
  (`SRC/gameplay/client/gui/GuiKeyboard.java:43-52`).
- The item is also a **module** (`plethora:keyboard`) that attaches a server key listener to the
  host's module access (`SRC/gameplay/keyboard/ItemKeyboard.java:207-245`). It exposes no methods;
  it only emits events.
- It is registered as a **pocket upgrade** (`SRC/gameplay/registry/Registration.java:102`), so a
  pocket computer can receive key events remotely.

### 6.2 GUI and packet flow

Client capture:

1. `ServerKeyListener.add` sends `ListenMessage(true)` when the first module access attaches for a
   player; `remove` sends `ListenMessage(false)` when the last detaches
   (`SRC/gameplay/keyboard/ServerKeyListener.java:21-44`).
2. `ListenMessage` sets a single static `ClientKeyListener.listening` flag on the client
   (`SRC/gameplay/keyboard/ListenMessage.java:17-30`).
3. While listening, `InputEvent.KeyInputEvent` records key-down events, filtering characters to
   ASCII 32-126 or 160-255 and keeping `\0` otherwise
   (`SRC/gameplay/keyboard/ClientKeyListener.java:30-61`).
4. Each client tick, the listener emulates repeat events at 100 ms for keys still held, collects
   released keys, and sends one `KeyMessage` per tick
   (`SRC/gameplay/keyboard/ClientKeyListener.java:64-91`).
5. `KeyMessage` carries a list of presses `(key, repeat, char)` and a list of released key codes
   (`SRC/gameplay/keyboard/KeyMessage.java:10-65`).

Server dispatch:

1. `KeyMessage.onMessage` calls `ServerKeyListener.process(player, presses, ups)`
   (`SRC/gameplay/keyboard/KeyMessage.java:68-71`).
2. For every module access registered for that player, it queues `key` and `char` events for each
   press, then `key_up` for each release (`SRC/gameplay/keyboard/ServerKeyListener.java:52-68`).
3. Event argument shapes are CC-standard: `key(keycode, isRepeat)`, `char(character)`,
   `key_up(keycode)`.

Mouse (glasses input via the keyboard GUI):

- `GuiKeyboard` only sends mouse events if the opened computer equals the wearer's neural interface
  computer and a glasses module is present in any slot
  (`SRC/gameplay/client/gui/GuiKeyboard.java:86-110`).
- It queues client-side events on the `IComputer`:
  `glasses_click(button, x, y)`, `glasses_up(button, x, y)`, `glasses_scroll(direction, x, y)`,
  `glasses_drag(button, x, y)` (`SRC/gameplay/client/gui/GuiKeyboard.java:149-217`).
- Coordinates are 1-based and scaled into the 512x288 canvas space; there is no per-object hit test
  and no capture/release event.

### 6.3 Networking

| Packet | Direction | Payload | Registration |
|---|---|---|---|
| `KeyMessage` | client -> server | presses and releases | ID 1, `Side.SERVER` (`SRC/gameplay/Plethora.java:78`) |
| `ListenMessage` | server -> client | one boolean | ID 2, `Side.CLIENT` (`SRC/gameplay/Plethora.java:79`) |

There is no authentication beyond "the server uses the sending player." Any client can send a
`KeyMessage` with arbitrary counts and key codes; the server does not validate array sizes or
contents before queueing events (`SRC/gameplay/keyboard/KeyMessage.java:34-51,68-71`).

### 6.4 Binding data model

Block binding is stored in the keyboard item's NBT:

| Key | Meaning |
|---|---|
| `x`, `y`, `z` | bound block position |
| `dim` | dimension ID |
| `session_id` | CC server session when the instance was resolved |
| `instance_id` | CC `ServerComputer` instance ID |

(`SRC/gameplay/keyboard/ItemKeyboard.java:54-105,107-141`)

`onUpdate` re-resolves the bound computer when the item ticks: it refreshes the session, drops the
instance ID on session change, and looks up the block's tile computer if the chunk is loaded
(`SRC/gameplay/keyboard/ItemKeyboard.java:107-141`). `getBlockComputer` only checks that the
session key exists, not that it matches the current session
(`SRC/gameplay/keyboard/ItemKeyboard.java:171-176`), so a stale instance ID could in theory resolve
to a different computer after a restart until the item ticks.

### 6.5 Access control

- `ContainerKeyboard.canInteractWith` requires the player to hold a keyboard, the computer instance
  to still be registered, and, for block computers, the tile to be usable by the player
  (`SRC/gameplay/keyboard/ContainerKeyboard.java:25-54`).
- The item is not bound to an owner. Anyone who obtains the item can rebind it.
- The GUI opens a container that holds no inventory; it exists only to keep the computer GUI open and
  to validate the interaction.

### 6.6 Edge cases, bugs, limitations

- **Global listening flag.** A single keyboard module anywhere sets client-wide listening. Every
  key-down while no GUI is open is captured and sent to the server, including movement keys, hotbar
  keys, and mod keybinds. This is keylogging by design; it should be limited to an explicit capture
  session and an allowlist in any port.
- **Key-up loss.** `keysDown.clear()` when listening turns off, and no `key_up` events are sent for
  keys held at that moment (`SRC/gameplay/keyboard/ClientKeyListener.java:33-37`).
- **Repeat emulation is coarse.** A fixed 100 ms repeat rate regardless of OS key repeat settings
  (`SRC/gameplay/keyboard/ClientKeyListener.java:69-79`).
- **No packet size limits.** A malicious client can allocate large lists server-side.
- **No range limit.** A bound block computer can be operated from any distance as long as the chunk
  is loaded and the computer instance is alive; there is no wireless range or dimension check beyond
  the bound dimension lookup.
- **Binding clears on a non-computer block, but not if the tag is null.** Clearing semantics are
  awkward (`SRC/gameplay/keyboard/ItemKeyboard.java:84-99`).
- **Pocket upgrade and module are the same item.** A keyboard can be a pocket upgrade and a neural
  module; there is no conflict, but the event fan-out is per player, so a player with two keyboards
  gets each event twice (once per module access).
- **The GUI is a `GuiScreen`, not a `GuiContainer`**, but it installs a `ContainerKeyboard` manually
  (`SRC/gameplay/client/gui/GuiKeyboard.java:43-52`). That is fragile; `openContainer` is set directly.
- **Mouse events are only for glasses and only in the keyboard GUI.** There is no mouse capture when
  the keyboard module is used as a pocket upgrade or as a neural module outside the GUI.

---

## 7. Cross-cutting: permissions, security, persistence, performance

### 7.1 Permissions and security

Plethora has essentially no permission model for these features.

| Risk | Evidence | Port requirement |
|---|---|---|
| Any player can open any mob's neural interface and run its computer | `ItemNeuralConnector.java:47-63`; no owner check in `ContainerNeuralInterface.java:74-77` | Owner/ACL, distance check, explicit "install on mob" consent or config gate |
| Interface mobs persist forever and always drop the interface | `ItemNeuralInterface.java:86-92` | Decide persistence/drop policy; avoid accumulating computers |
| Kinetic control is unbounded and free by default | `ConfigGameplay.java:68-174`; `ItemModule.java:170-173` | Lease/budget, rate limits, explicit opt-in, audit logging |
| Fake-player identity can impersonate a bound player in chat | `MethodsChat.java:37-96`; `ItemModule.java:377-396` | Do not port chat; if needed, separate identity with explicit consent |
| Client key capture is global and unauthenticated | `ClientKeyListener.java:30-91`; `ServerKeyListener.java:52-68` | Capture only in an explicit session; authenticate source; cap packet size; do not log outside the GUI |
| Canvas input is trusted client events | `GuiKeyboard.java:169-216` | Server-side validation of coordinates/buttons/rate; tie to the current terminal |
| Canvas ID is the only capability for glasses rendering | `CanvasServer.java:46-58` | Keep server-authoritative and bound to the owning player; never send to other players |
| Module blacklist is config-only, not per-player | `ConfigCore.java:111-149` | Per-world/per-player policy if wearables become public |

### 7.2 Persistence summary

| Data | Stored where | Survives restart | Notes |
|---|---|---|---|
| Neural computer ID | interface item `id` | yes | Save dir `computer/<id>` |
| Neural computer session/instance | interface item NBT | no (recreated) | Session mismatch is expected |
| Module slots and peripherals | interface item `items` | yes | Serialized `ItemStack`s |
| Module internal data (glasses canvas ID) | interface item `module_data` | yes (ID only) | Canvas objects are not persisted |
| Glasses canvas objects | server memory only | no | Lost on restart, recreated empty on attach |
| Keyboard binding | keyboard item NBT | yes | Block coords plus dimension |
| Kinetic AI-disable state | entity capability NBT | yes | No timeout/cleanup |
| Kinetic leases/ownership | none | n/a | Does not exist |
| Client canvas cache | static map | no | Not cleared on disconnect |

### 7.3 Performance concerns

1. **Per-entity computers.** Each mob with an interface owns a `ServerComputer` and a `TaskRunner`
   (`SRC/gameplay/neural/NeuralComputer.java:28-45`,
   `SRC/gameplay/neural/ItemNeuralInterface.java:410-418`).
2. **NBT-backed inventory.** Repeated deserialization per slot read
   (`SRC/gameplay/neural/NeuralItemHandler.java:65-73`).
3. **Full-state canvas updates.** Dirty objects are fully serialized every tick
   (`SRC/gameplay/modules/glasses/MessageCanvasUpdate.java:45-58`).
4. **Per-tick scan of every canvas object.** `getUpdateMessage` walks all objects each server tick
   (`SRC/gameplay/modules/glasses/CanvasServer.java:82-102`).
5. **No object quota.** No cap on canvas object count or creation rate.
6. **Per-tick item scans.** `ItemKeyboard.onUpdate` runs for every keyboard item in every inventory
   (`SRC/gameplay/keyboard/ItemKeyboard.java:107-141`).
7. **Entity render injection.** `RenderInterfaceLiving` reflects into ~40 model classes at startup
   and adds a layer to each; on 1.12 this is comparatively cheap, but the per-entity offset table is
   a maintenance burden.
8. **Framebuffer churn.** Two static FBOs are recreated only on scale change, but they are never
   disposed on world unload (`SRC/gameplay/client/FramebufferGlasses.java:30-48`).

---

## 8. Porting to FuzziPeripherals (1.7.10, ComputerCraft-Legacy)

### 8.1 API and platform deltas that affect all four features

| Plethora / 1.12 | 1.7.10 / CC-Legacy | Consequence |
|---|---|---|
| Forge capabilities (`ICapabilityProvider`, `CapabilityManager`) | No Forge capability system; use interfaces, `IExtendedEntityProperties`, or explicit managers | Module/handler/cost/AI capability designs need replacement |
| `IItemHandler` / `IItemHandlerModifiable` | `IInventory` / `ISidedInventory` | Neural item slots become a custom inventory adapter over item NBT |
| `EnumHand` and offhand | One hand (1.7.10 has no offhand) | Kinetic `use(hand)` loses offhand; `RenderOverlay`'s two-hand loop collapses |
| `EntityEquipmentSlot` | int armor slots (`getEquipmentInSlot`) | Interface helmet slot and renderer offsets change |
| `Vec3d`, `BlockPos`, `AxisAlignedBB` (1.12) | `Vec3`, `ChunkCoordinates`, `AxisAlignedBB` (1.7.10) | All canvas/entity math rewritten; `ServerComputer.setPosition(int,int,int)` |
| `Tessellator` + `BufferBuilder` + `DefaultVertexFormats` | 1.7.10 `Tessellator.instance` immediate mode | Every object `draw()` rewritten; no shared vertex format code |
| `GlStateManager` (present) but no `OpenGlHelper.glGenFramebuffers` | Direct `GL11`/`ARB` FBO calls; `Framebuffer` exists but API differs | `FramebufferGlasses` and `RenderState` need a new implementation |
| `ItemStack` NBT and `NBTTagCompound` (present) | Same | NBT layouts can be preserved if desired |
| CC `ResourceLocation` turtle/pocket upgrade IDs | CC-Legacy integer upgrade IDs and `IIcon` | Kinetic turtle upgrade and module registration rewritten |
| CC `IPeripheral` `callMethod` returns `Object[]`; CC-Legacy 3.x also has `callMethodResult`/`MethodResult` | CC-Legacy 3.3.1 sources show both (`IPeripheral.callMethodResult`, `ILuaContext.executeMainThreadTask`) | Plethora's async method model is closer to CC-Legacy than expected; still requires a new method wrapper |
| `ServerComputer` subclassable | CC-Legacy `ServerComputer` is subclassable with a matching constructor | The "neural interface is a real computer" approach is feasible |
| `IComputerItem` with `withFamily` | CC-Legacy `IComputerItem` only has `getComputerID`, `getLabel`, `getFamily` | Interface item implements fewer methods |
| `IMedia` | CC-Legacy has `IMedia` | Save-dir mount approach is feasible |
| Baubles HEAD slot | Baubles exists for 1.7.10 | Optional bauble path is feasible, but not required |
| Botania cosmetic API | Botania 1.7.10 exists | Optional; likely drop for the port |
| `PlethoraFakePlayer` | 1.7.10 has `FakePlayer` from Forge | Feasible, but identity/action scope must be redesigned |
| Plethora configgen annotations (`@Config`, `@DefaultInt`) | FuzziPeripherals has its own `Config` | Re-express settings in the project's config model |

### 8.2 Neural Interface port checklist

**Items**

- `ItemNeuralInterface` (helmet armor, fake material, zero protection, NBT computer ID, optional
  Baubles HEAD, optional cosmetic). On 1.7.10, armor is `ItemArmor` with an int armor index; no
  `EntityEquipmentSlot`.
- `ItemNeuralConnector` (right-click self or entity; opens GUI; turns computer on).

**Blocks**

- None.

**Entities**

- None added. However, a per-entity render layer is required for mobs if the worn model should be
  visible. A generic layer approach needs a model-part lookup strategy, not the 1.12 obfuscated
  reflection table.

**Capabilities / inventories**

- No Forge capabilities. Define a `INeuralHost` or similar interface plus a registry keyed by entity
  (or `IExtendedEntityProperties` for player/mob state).
- Implement the 10-slot item inventory over NBT. Consider a cached, dirty-tracked adapter to avoid
  the per-read deserialization cost.
- Define a module-handler interface and a cost interface (or reuse the project's existing energy
  model) without capabilities.

**Packets**

- No neural-specific terminal packets; CC-Legacy handles terminal sync. Only the GUI open packet is
  needed (Forge GUI handler).
- If the interface is to sync module slots to the client outside the GUI, add a small custom packet;
  Plethora does not need one because the GUI is server-driven.

**Client renderer**

- Helmet/bauble model layer and a terminal GUI with `WidgetTerminal`.
- If mob hosts are supported, a layer per entity model. Budget significant work here; the 1.12
  offsets/rotations are not reusable.

**Lua API**

- None of its own: it is a computer. The peripheral type is `neuralInterface`, with module methods
  concatenated.
- Decide whether to keep the "one combined peripheral on the back side" model or expose each module
  separately. The combined model is convenient (`peripheral.find("neuralInterface")`) but makes
  method-name collisions across modules possible; Plethora resolves by priority
  (`SRC/core/MethodRegistry.java:71-98`).

**Permissions**

- Add an explicit owner/ACL: who may install, open, and turn on an interface; whether mob hosts are
  allowed; whether remote access requires line of sight or a distance check.
- Add an equip predicate registry equivalent to `INeuralRegistry`
  (`SRC/api/neural/INeuralRegistry.java:11-20`).

**Persistence**

- Computer ID, module slots, module data, and (optionally) canvas state. Decide whether dropped
  interfaced mobs keep their computer ID; Plethora does.
- Handle duplicate computer IDs when items are copied (Plethora does not).

**Tests**

- NBT round-trip for slots and module data.
- Computer ID stability across save/load; session/instance invalidation.
- Module hot-swap: removing a module invalidates existing Lua handles and detaches peripherals.
- Equip/unequip on player and mob; death/drop/persistence.
- GUI open/close, slot swap, container validity at distance.
- Multiple interfaces on one entity (not possible with one helmet slot, but Baubles + helmet can
  coexist; define precedence, Plethora checks helmet first).
- Mob host with glasses/kinetic: assert inert or explicitly supported.

### 8.3 Overlay Glasses port checklist

**Items**

- If following Plethora: one module item (or a project module ID) with no armor/bauble behavior.
- If following the project's OPI target: this shape is wrong; the project wants a wearable terminal
  plus a bridge. The report's renderer/object-model findings still apply, but the item/bridge model
  comes from OPI, not Plethora.

**Blocks**

- None in Plethora. The project's OPI target needs a bridge block; that is a separate design.

**Entities**

- None.

**Capabilities / inventories**

- Module attachment to a host (neural interface or an OPI terminal). On 1.7.10, use an interface and a
  host registry rather than capabilities.

**Packets**

- Add/update/remove canvas messages, server-to-client only.
- Add a protocol version, a max object count, a max message size, and validation of type/parent IDs.
- Consider field-level deltas and per-tick budgets instead of full-state resend.

**Client renderer**

- 2D HUD: `RenderGameOverlayEvent` or the project's existing HUD hook; logical 512x288 coordinate
  space; uniform aspect handling.
- 3D world: `RenderWorldLastEvent` with origin/dimension/range checks.
- Frames: FBO with correct nesting rules or a stencil/scissor alternative; do not share one static
  FBO across nested frames.
- Item icons: render into an FBO or use a depth/alpha-safe direct draw; 1.7.10 has no
  `RenderItem.renderItemAndEffectIntoGUI` equivalent with the same signature, so expect a rewrite.
- Restore GL state after every object or use a single state setup per canvas, not per object.

**Lua API**

- Decide between Plethora names and OPI names. Plethora's surface is compact and well-factored:
  `canvas`, `canvas3d`, factory methods, object mutators. OPI compatibility needs different names,
  drawable types, surfaces, capture control, and events.
- If both are desired, implement the Plethora-style object model internally and expose an
  OPI-compatible facade, as `docs/TERMINAL-GLASSES-ANALYSIS.md` already suggests for OPI.

**Permissions**

- The canvas must be bound to the viewer. Plethora sends only to the owning player
  (`CanvasServer.getPlayer`, `SRC/gameplay/modules/glasses/CanvasServer.java:151-154`). Keep that.
- Input events must be authenticated: button range, coordinate range, rate limit, and "this player
  currently has this canvas open."

**Persistence**

- Plethora persists only the canvas ID and loses objects. Decide whether the project needs object
  persistence (OPI keeps surfaces; a terminal system usually should). If persisting, store the object
  tree in the host/bridge, not in the visual client, and version the format.

**Tests**

- Add/update/remove round-trip, parent-before-child ordering, ID reuse after removal.
- Nested groups and frames; deep nesting; 255-point polygons; 512-char text.
- Removal invalidates Lua handles (`BaseObjectReference.get` throws "This object has been removed",
  `SRC/gameplay/modules/glasses/BaseObject.java:87-110`).
- Dimension change and range culling.
- Disconnect/reconnect with a stale canvas ID.
- Malformed/hostile packet handling.
- FBO unavailable fallback.
- Large canvas performance and packet size.

### 8.4 Kinetic Augment port checklist

**Items**

- A module item or a dedicated augment item. If module composition is not in the port, a dedicated
  item with an explicit "installed in host" state is simpler.
- Self-launch behavior (charge and release) is optional and should be separately gated.

**Blocks**

- None.

**Entities**

- None added, but the host can be any `EntityLivingBase`. Decide whether mob hosts are allowed.

**Capabilities / inventories**

- Module/host attachment: project interface, not Forge capabilities.
- AI-disable state: `IExtendedEntityProperties` or a world-scoped `Map<UUID, AiState>` with explicit
  cleanup. Persist it if the world should remember.
- Control lease: new. A host/session object with attach/detach, owner, expiry, and action budget, as
  recommended by `docs/KINETIC-AUGMENT-DELTA.md`.

**Packets**

- Kinetic actions are server-side. No new packets are required unless the port wants client feedback
  (for example, a "controlled" indicator or a launch animation).

**Client renderer**

- A module model on the turtle/held item if modules are visible. 1.7.10 uses `IIcon` for turtle
  upgrades and item icons, not baked models.
- No HUD is required for kinetic.

**Lua API**

- Keep the action catalog but rename only if needed: `launch`, `walk`, `look`, `use`, `swing`,
  `disableAI`, `enableAI`, `isWalking`, plus host-specific actions.
- Prefer a single `use(duration, hand)` with a documented hand enum; on 1.7.10 drop offhand.
- Add explicit return values: every action should return `ok, reason`, not silently succeed.
- Add a lease/session argument or a separate `control()` API if multi-host control is desired.

**Permissions**

- Opt-in config per world and per player.
- Owner/lease checks for player hosts; explicit "may control mobs" policy.
- Rate limit and action budget; log high-impact actions.
- No chat/identity injection in the kinetic track.

**Persistence**

- AI-disable state, lease expiry, and "controlled by" attribution. Clean up on logout, death,
  dimension change, chunk unload, and server stop.

**Tests**

- Launch bounds, Y-scale, elytra scale, fall reset, float reset.
- Walk range, speed bounds, path failure, double-charge behavior (decide intended cost).
- `use` with main hand and each item class; fake player cleanup.
- `swing` on block/entity/air for player, mob, turtle.
- AI disable/enable and restore after reload, death, and chunk unload.
- Enderman teleport, skeleton/blaze/witch shoot, minecart propel, creeper explode.
- Turtle upgrade registration with CC-Legacy integer ID and icon.
- Permission denial paths (no host, no owner, blacklisted module).

### 8.5 Keyboard port checklist

**Items**

- A keyboard item with binding NBT. If the project's OPI target is followed, the item is the OPI
  wireless keyboard, not this module/pocket hybrid.

**Blocks**

- None.

**Entities**

- None.

**Capabilities / inventories**

- As a module source: an event-only module interface. On 1.7.10, use a host interface plus a
  per-player listener registry; no capabilities.
- As a pocket upgrade: CC-Legacy `IPocketUpgrade` with an integer ID (CC-Legacy 3.3.1 supports this,
  as the project already uses it).

**Packets**

- C -> S key batch and S -> C listen toggle, or replace with an explicit capture session.
- Validate counts, key codes, and character ranges; cap packet size and event rate.
- Do not use a global client listening flag; use a session token tied to the terminal/canvas.

**Client renderer**

- A capture GUI with a terminal widget, or the project's existing terminal UI.
- If OPI-compatible, capture key/mouse and emit OPI `glasses_*` events rather than Plethora's
  `key`/`char`/`key_up`.

**Lua API**

- Plethora exposes events only: `key`, `char`, `key_up`, plus `glasses_click`, `glasses_up`,
  `glasses_scroll`, `glasses_drag` from the keyboard GUI.
- OPI compatibility requires a different event vocabulary (`glasses_capture`, `glasses_key_down`,
  `glasses_mouse_down`, etc.) and object-level mouse events.

**Permissions**

- Binding ownership and "is this computer usable by this player" checks (Plethora has the latter for
  block computers, `SRC/gameplay/keyboard/ContainerKeyboard.java:25-54`).
- No keylogging outside an explicit capture session.
- Rate limit and audit if keyboard events can drive other players' computers.

**Persistence**

- Bound block coords, dimension, session, and instance. Re-resolve on load and on session change.
- If the project uses OPI terminal IDs instead of block positions, store the terminal GUID, not
  coords.

**Tests**

- Bind/unbind, cross-dimension binding, block destroyed/replaced, computer unloaded/reloaded,
  session change.
- Key repeat, key-up loss, multiple keyboards, packet flood, malformed packet.
- GUI open/close, terminal widget input, glasses mouse coordinate mapping.
- Pocket upgrade path and module path simultaneously.

---

## 9. Reusable ideas vs implementation details not to copy

### 9.1 Recommended reusable pieces

1. **Server-authoritative canvas owned by the viewer.** One canvas per wearer, object IDs allocated
   on the server, client only mirrors. This is the right shape for a wearable HUD.
   (`SRC/gameplay/modules/glasses/CanvasServer.java`, `CanvasClient.java`)
2. **Parent/child object groups with a root per space.** `ID_2D` and `ID_3D` roots, group objects, and
   `childrenOf` sets are simple and extensible.
3. **Initial-state + delta protocol with dirty flags.** The full-state resend is wasteful, but the
   "add snapshot, then update dirty objects, then remove IDs" flow is sound. Replace full-state
   objects with field deltas.
4. **Typed object handles with validity errors.** `BaseObjectReference.get()` throwing "This object
   has been removed" is a clean Lua contract (`SRC/gameplay/modules/glasses/BaseObject.java:87-110`).
5. **One object model for 2D HUD and 3D world space.** Frames let 2D content live in the world,
   which is a strong feature for a terminal system.
6. **Module slots shown as a compact cross with a swap toggle.** The GUI pattern is efficient
   (`SRC/gameplay/client/gui/GuiNeuralInterface.java:85-171`).
7. **The neural interface as a real CC computer, not a fake peripheral.** Subclassing
   `ServerComputer`, using the real save dir and terminal, gives files, labels, IDs and terminal
   semantics for free. This is the most reusable architectural choice in the snapshot.
8. **Stale-module detection by stack snapshot and module hash.** Cheap and effective for hot-swapped
   modules (`SRC/gameplay/neural/NeuralHelpers.java:142-166`).
9. **Keyboard as an event-only module.** No methods, only `key`/`char`/`key_up`, is a clean separation
   from the computer that consumes the events.
10. **Attach/detach reference counting for peripherals.** `AttachableWrapperPeripheral` avoids
    duplicate attach side effects when multiple computers share one peripheral
    (`SRC/core/AttachableWrapperPeripheral.java:28-50`).
11. **Cost handler with `await`.** Deferring an action until enough energy is available, instead of
    failing immediately or blocking the computer thread, is a good pattern
    (`SRC/api/method/ICostHandler.java:37-57`).
12. **`RangeInfo` level scaling.** Geometric range growth with a per-level cost multiplier is a
    compact upgrade model (`SRC/gameplay/modules/RangeInfo.java:39-51`).
13. **Host-specific method subtargets.** One module adds methods to multiple entity types by
    subtarget (`launch` for any `Entity`, `teleport` for `EntityEnderman`), keeping the Lua surface
    flat.
14. **Kinetic action catalog.** The set `launch`, `walk`, `look`, `use`, `swing`, `disableAI`,
    `enableAI`, host-specific actions is a good feature checklist even if the implementation is not
    reused.

### 9.2 Do not port

1. **The ASM method compiler and annotation-scanned global registry**
   (`SRC/core/wrapper/MethodClassLoader.java`, `PlethoraMethodRegistry`). It is powerful but opaque,
   hard to debug, requires classloader surgery, and is disproportionate for a focused peripheral
   mod.
2. **The capability-based module/cost/AI framework.** 1.7.10 has no Forge capabilities, and the
   project's own docs already say not to copy Plethora's `IModuleContainer`/`IContext`/cost
   framework (`docs/EXTERNAL-REFERENCES.md:39`).
3. **Module subtypes by item damage.** Use registry names/IDs or a dedicated item per module.
   Damage values are fragile across content changes and block metadata limits.
4. **The `NeuralItemHandler` NBT-in-item inventory as-is.** It is explicitly called "horrible" and
   deserializes every slot read. If the concept is kept, cache and dirty-track.
5. **The 1.12 entity render injection table** (`RenderInterfaceLiving`), including obfuscated model
   field reflection and per-entity offsets. Use a generic layer or a per-entity registration API.
6. **The shared static FBOs and the nested-frame feedback path** (`FramebufferGlasses.FRAME_3D`,
   `ITEM_2D`, `ObjectFrame`).
7. **Full-state object resend with no quotas.**
8. **The module-only glasses host model.** If the project builds OPI-compatible terminal glasses, do
   not reproduce "glasses only work inside a neural interface on a player."
9. **The global client key listener** (`ClientKeyListener.listening`) and its lack of capture
   scoping.
10. **The keyboard's lack of packet validation and range/ownership checks.**
11. **The fake-player identity path in `MethodsChat`.** Chat/identity is out of scope and is a
    griefing vector.
12. **The kinetic fall/float hacks** (`launchFallReset`, reflective `floatingTickCount`) and the
    free self-launch. Redesign movement as an explicit, costed action with a permission model.
13. **The `walk` double-charge and the unbounded `use` surface.** Both need a new contract.
14. **Hardcoded numeric packet IDs, object type bytes, module damage values and canvas dimensions**
    in the port's protocol; use a versioned registry.
15. **The 512x288 non-uniform HUD scaling** and the GL state leaks in the canvas renderer.

### 9.3 Open questions

1. **Should the port have a neural interface at all, or only a terminal-glasses wearable?** The
   project's wearables track is OPI-compatible terminal glasses; Plethora's neural interface is a
   different product (entity control + module host). Decide before reusing any code shape.
2. **If a neural interface is built, are mob hosts allowed?** Plethora's most dangerous behavior is
   remote mob computer access with no ownership. If mob hosts are allowed, what is the consent and
   cleanup model?
3. **Is module composition required?** The neural interface's value depends on modules; without
   modules it is a wearable pocket computer. The project's existing tool-host/module registry may be
   a better base than Plethora's capability system.
4. **Should kinetic control use a lease/budget?** `docs/KINETIC-AUGMENT-DELTA.md` recommends one. What
   is the budget unit: energy, time, action count, or all three?
5. **Should the canvas protocol persist objects across restart?** Plethora does not; OPI does. A
   terminal system usually should, but persistence raises versioning and migration questions.
6. **Which Lua names are the compatibility target?** Plethora's `canvas()`/`addRectangle()` surface or
   OPI's `getSurfaceByName()`/`addBox()` surface? The project's docs currently target OPI.
7. **How should 3D world-space canvas objects interact with the OPI terminal model?** OPI's terminals
   are screen-space; Plethora's 3D canvas is a distinct feature. Is world-space drawing in scope?
8. **What is the 1.7.10 FBO fallback?** Many 1.7.10 packs run on old GL contexts; Plethora's
   `framebufferSupported` fallback is visibly degraded. Is a no-FBO path acceptable, or should frames
   be dropped?
9. **How will client input be authenticated?** Plethora trusts the client for key and mouse events.
   The project's OPI analysis explicitly flags this as a problem; a session token and server-side
   validation are needed.
10. **Do we need the keyboard as a separate item, or can the terminal capture input directly?** OPI's
    keyboard exists because the terminal is not a block/computer; a wearable computer with a GUI may
    not need a separate remote keyboard.
11. **How should the port handle duplicate computer IDs** when an interface is copied (creative,
    NBT editing, backup restore)? Plethora does not handle it; CC save dirs would collide.
12. **What is the test strategy for entity control?** GameTest-style tests are hard for fake players
    and AI; a scripted server test with a deterministic mob and a fake computer may be needed.

---

## 10. Quick file index

### Neural Interface

- `SRC/gameplay/neural/ItemNeuralInterface.java` - item, equip, tick, bauble, render, NBT.
- `SRC/gameplay/neural/ItemNeuralConnector.java` - connector behavior.
- `SRC/gameplay/neural/ItemComputerHandler.java` - computer creation/lookup, NBT keys.
- `SRC/gameplay/neural/NeuralComputer.java` - `ServerComputer` subclass, module sync.
- `SRC/gameplay/neural/NeuralHelpers.java` - slots, module baking, `NeuralAccess`.
- `SRC/gameplay/neural/NeuralItemHandler.java` - NBT inventory.
- `SRC/gameplay/neural/ContainerNeuralInterface.java` - slots, transfer, computer container.
- `SRC/gameplay/neural/CraftingNeuralInterface.java` - recipe factory and pocket-computer copy.
- `SRC/gameplay/neural/NeuralRegistry.java` - equip predicates.
- `SRC/api/neural/INeuralRegistry.java` - public predicate API.
- `SRC/gameplay/client/gui/GuiNeuralInterface.java` - terminal/inventory GUI.
- `SRC/gameplay/client/ModelInterface.java`, `LayerInterface.java`,
  `LayerBaublesInterface.java`, `RenderInterfaceLiving.java` - worn model rendering.
- `SRC/gameplay/GuiHandler.java` - GUI IDs and open methods.

### Glasses

- `SRC/gameplay/modules/glasses/CanvasHandler.java` - registries, tick, HUD/world render.
- `SRC/gameplay/modules/glasses/CanvasServer.java` - authoritative tree.
- `SRC/gameplay/modules/glasses/CanvasClient.java` - client mirror.
- `SRC/gameplay/modules/glasses/BaseObject.java` - base object, dirty, references.
- `SRC/gameplay/modules/glasses/objects/ObjectRegistry.java` - type table.
- `SRC/gameplay/modules/glasses/objects/**` - drawable types and their Lua methods.
- `SRC/gameplay/modules/glasses/methods/MethodsCanvas*.java` - factories and canvas entry points.
- `SRC/gameplay/modules/glasses/methods/ArgumentPointHelper.java` - point parsing.
- `SRC/gameplay/modules/glasses/MessageCanvas*.java` - packets.
- `SRC/gameplay/client/FramebufferGlasses.java` - FBO helper.
- `SRC/gameplay/client/RenderState.java`, `OpenGlHelper.java` - GL state capture/restore.
- `SRC/gameplay/modules/ItemModule.java` - GLASSES context, module handler, model.
- `SRC/gameplay/modules/PlethoraModules.java` - module IDs and host lists.
- `ASSETS/recipes/module_glasses.json` - recipe.
- `ASSETS/lang/en_US.lang` - names/descriptions.

### Kinetic

- `SRC/gameplay/modules/ItemModule.java` - self-launch, module handler, `launch`.
- `SRC/gameplay/modules/TurtleUpgradeKinetic.java` - turtle tool behavior.
- `SRC/gameplay/modules/PlethoraModules.java` - kinetic ID and host lists.
- `SRC/integration/vanilla/method/MethodsKinetic.java` - launch, walk, AI, isWalking.
- `SRC/integration/vanilla/method/MethodsKineticActions.java` - use, swing.
- `SRC/integration/vanilla/method/MethodsKineticEntity.java` - look, explode, teleport, shoot, propel.
- `SRC/integration/computercraft/MethodsKineticTurtle.java` - turtle use, swing.
- `SRC/integration/vanilla/DisableAI.java` - AI-disable capability and task.
- `SRC/gameplay/ConfigGameplay.java` - all kinetic tuning.
- `ASSETS/recipes/module_kinetic.json` - recipe.

### Keyboard

- `SRC/gameplay/keyboard/ItemKeyboard.java` - item, bind, GUI open, module.
- `SRC/gameplay/keyboard/ContainerKeyboard.java` - validity checks.
- `SRC/gameplay/keyboard/ClientKeyListener.java` - client capture.
- `SRC/gameplay/keyboard/ServerKeyListener.java` - per-player dispatch.
- `SRC/gameplay/keyboard/KeyMessage.java` - C -> S packet.
- `SRC/gameplay/keyboard/ListenMessage.java` - S -> C toggle.
- `SRC/gameplay/client/gui/GuiKeyboard.java` - capture GUI and glasses mouse events.
- `SRC/gameplay/GuiHandler.java` - GUI ID 102.
- `SRC/gameplay/registry/Registration.java` - item and pocket upgrade registration.
- `ASSETS/recipes/keyboard.json` - recipe.

### Shared framework

- `SRC/core/PlethoraCore.java` - ASM scanning, capability registration, tick, IMC.
- `SRC/core/MethodRegistry.java` - method lookup, cost handler, priority.
- `SRC/core/AttachableWrapperPeripheral.java` - attach/detach refcounting.
- `SRC/core/capabilities/DefaultCostHandler.java` - default energy pool.
- `SRC/core/ConfigCore.java` - cost, blacklist, testing.
- `SRC/api/method/wrapper/PlethoraMethod.java` - annotation and argument binding.
- `SRC/core/wrapper/MethodClassLoader.java` - generated wrappers and `worldThread` semantics.
- `SRC/core/executor/TaskRunner.java`, `BasicExecutor.java` - next-tick and async task execution.
- `SRC/gameplay/Plethora.java` - packet registration and GUI registration.
- `SRC/gameplay/registry/Packets.java` - packet ID table.
