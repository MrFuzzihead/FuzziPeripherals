# Wearables and AR Spike — Plethora, OpenPeripheral Addons, Peripherals++, Advanced Peripherals

Status: research only. No production code has been implemented. Current direction (2026-12-12):
one glasses item only; no separate smart-helmet or AR items; P++ HUD features are glasses-surface
features; AP relative/id/clearElement conveniences are planned as native glasses methods; kinetic
augment and nano bots are deferred. Keyboard/capture is deferred past W0/W1. Release host is
computer-bound with Pocket Computer first, and W0 uses a hidden debug bridge only; avoid
OpenModsLib. The historical options below are retained for rationale; the implementation
tracker is [`GLASSES-IMPLEMENTATION-PLAN.md`](GLASSES-IMPLEMENTATION-PLAN.md).

> Pointer note: the Option 3 neural host was later implemented in N1–N5 on
> `feature/neural-interface-n5` (N1–N4 merged; release/manual validation pending), see
> [`NEURAL-INTERFACE-IMPLEMENTATION-PLAN.md`](NEURAL-INTERFACE-IMPLEMENTATION-PLAN.md). It
> supersedes the earlier no-neural-port and `neural_link` block recommendation wording where
> they conflict; the historical analysis below is retained.

Branch: `spike/wearables-parity` (cut from current `main`, which already contains the OPCore
`@ScriptObject` runtime from PR #11).

Detailed source reports:

- [`spikes/wearables/plethora.md`](spikes/wearables/plethora.md)
- [`spikes/wearables/openperipheral-addons.md`](spikes/wearables/openperipheral-addons.md)
- [`spikes/wearables/peripherals-plus-plus.md`](spikes/wearables/peripherals-plus-plus.md)
- [`spikes/wearables/advanced-peripherals.md`](spikes/wearables/advanced-peripherals.md)
- [`spikes/wearables/fuzzip-integration.md`](spikes/wearables/fuzzip-integration.md)

The scope is deliberately broad: four mods, four different wearable models, and the integration
constraints of a 1.7.10 Forge/ComputerCraft add-on. The point is to choose a direction, not to port
all four.

---

## 1. Short answer

FuzziPeripherals should **not build four wearable stacks**. It should build one display/input
platform with several surface modes:

1. **Terminal glasses** — OpenPeripheral Addons-compatible glasses, wireless keyboard and bridge.
2. **HUD mode** — a helmet-like passive overlay, incorporating the best P++/AP ideas.
3. **World/AR mode** — later, Plethora-style groups and world-space objects.
4. **Neural/kinetic link** — a separate, permissioned host-control subsystem; not part of the
   first wearable release.

A key enabler from OpenPeripheral Addons is that a terminal is a **capability**, not a specific
item: OPA stores a terminal marker (`OPA-Terminal.Guid`) on a helmet and provides a crafting recipe
that copies the glasses' key onto another helmet. That means a smart helmet or AR item can be a
terminal-capable helmet without becoming a fourth wearable stack. FuzziPeripherals should preserve
that idea, with a visible recipe and an explicit API, rather than requiring separate bridge/display
implementations for each item.

The **OpenPeripheral Addons terminal system is the right backbone** because it has the only
complete lifecycle contract: physical pairing, terminal identity, a bridge peripheral, global and
private surfaces, explicit `sync()`, keyboard capture, component hit-testing and a public event
API.

The other mods are donors, not alternate foundations:

- **Plethora** has the best object model (hierarchy, 2D/3D, properties) and the most ambitious
  host model (an on-player computer with modules). Port the object-model ideas; do not port the
  item-hosted computer or the module/cost framework.
- **Peripherals++** has the best HUD lessons (resolution handshake, passive overlay vs interactive
  GUI, button/text-field widgets, queued messages) and a useful control-budget concept. Do not
  port its input forwarding, `java.awt.Robot`, infection mechanic or global static state.
- **Advanced Peripherals** no longer contains an AR Goggles implementation in this tree. The
  historical feature was a thin, unauthenticated controller-block canvas. Borrow its typed
  primitives, id-replace convenience, relative-screen coordinates and negative edge anchors; do
  not chase historical parity.
- **Plethora's neural interface and P++'s nano bots should not be merged into the glasses work.**
  They are entity-control features with a different threat model and a much larger scope.

Recommended first milestone: an **OPA-compatible vertical slice** — bridge, glasses, keyboard,
global/private surfaces, text/box/line/item icon, `sync`, keyboard capture and cleanup. Stop and
reassess before smart-helmet widgets, 3D/AR, neural control or nano bots.

---

## 2. What each mod actually is

| Mod | Physical model | Computer model | Display model | Input model | Control model |
|---|---|---|---|---|---|
| **Plethora** | Neural interface item in helmet/Baubles slot; neural connector opens its computer GUI; modules in the item inventory | A full `ServerComputer` hosted by the item; peripherals and modules inside the item | Glasses **module**: 512×288 HUD canvas plus a 3D world canvas; hierarchical objects | Keyboard item captures the terminal; can bind a block computer or the neural interface | Kinetic module drives the host entity, with range/cost checks and host-specific actions |
| **OpenPeripheral Addons** | Glasses armor item + wireless keyboard item + glasses bridge block | External ComputerCraft computer connects to the bridge tile | One global surface + one private per-player surface; flat object factory/container; `sync()` | Keyboard opens a capture screen; key/mouse/drag/wheel/component events | No entity control; bridge controls surfaces and capture |
| **Peripherals++** | Smart helmet armor item + antenna block; nano swarm item | External computer connects to the antenna | Per-player HUD command list; passive overlay + interactive GUI mode | Raw key/mouse/button/text events forwarded to the antenna; always-on while helmet worn | Antenna is also the nano-bot control authority |
| **Advanced Peripherals (historical)** | AR Goggles armor item + AR Controller block; current 1.21 tree has only remnants | External computer connects to the controller | Flat draw-action list rendered as a fullscreen HUD; no hit-testing | **None** | None |
| **Advanced Peripherals (0.8 rework)** | Smart Glasses wearable computer | Wearable pocket computer with a module system | Module-provided overlay | Module-provided keyboard/hotkey/night vision | Module-specific |

The important distinction is **where the computer lives**:

- OPA, P++, and AP's AR controller put the computer **outside** the wearable and use a block as the
  peripheral.
- Plethora puts the computer **inside** the wearable.
- AP's later Smart Glasses also put the computer inside the wearable.

FuzziPeripherals' adapter engine is tile-only. The external-computer model is the natural fit.
The on-player-computer model is a separate architecture project.

---

## 3. Plethora

Detailed source report: [`spikes/wearables/plethora.md`](spikes/wearables/plethora.md).

### 3.1 Neural interface

Plethora's `ItemNeuralInterface` is not just a helmet with a HUD. It is:

- an `ItemArmor` that is also an optional Baubles item;
- an `IComputerItem`/`IMedia` item that owns a `NeuralComputer` (`ServerComputer`);
- a 39x13 advanced computer with 5 peripheral slots and 5 module slots stored in item NBT;
- a player/mob host whose entity is the peripheral origin.

`NeuralComputer` updates its item-hosted peripherals and modules each tick, stores module NBT in
the item, and exposes the host entity to module methods. `ItemNeuralConnector` opens the neural
interface's computer GUI (or an entity's interface GUI) and can turn the computer on. It has no
ownership check for mob interfaces and can be expensive per host; those are additional reasons not
to port it directly.

This is an ambitious and genuinely interesting design, but it is the wrong first port for this
codebase:

- 1.7.10 Forge has no item capabilities and no item-hosted peripheral provider in our engine.
- The engine's only production entry point is `AdapterRegistry.modulesFor(TileEntity, int)`.
- A full item-hosted `ServerComputer` needs its own lifecycle, save data, GUI, inventory,
  peripheral attachment and tick path.
- It would compete with terminal glasses for the helmet slot.
- It pulls in Baubles as a practical requirement.

**Verdict:** use the *idea* of a neural host and the kinetic method vocabulary later; do not port
the item-hosted computer or module framework as part of the glasses release.

### 3.2 Overlay glasses

Plethora's "glasses" are a **module** in a neural interface, not a standalone armor item.

- `CanvasHandler` defines a 512×288 2D canvas and a separate 3D canvas.
- The 2D canvas renders through `RenderGameOverlayEvent` at the HELMET layer.
- The 3D canvas renders through `RenderWorldLastEvent`.
- `CanvasServer` stores a hierarchy of objects: a 2D frame root, a 3D origin root, groups,
  rectangles, lines, dots, text, polygons, line loops, item icons, 3D boxes, 3D lines and 3D item
  models.
- Objects have IDs, parent/group relationships, position, scale, colour, rotation (where
  applicable) and type-specific properties. Unlike OPA, they do not have a general `z`, visible,
  clickable or `userdata` field; draw order is object-ID order.
- The client receives add/update/remove messages; `CanvasServer` accumulates dirty objects and
  sends one update per server tick. There is no per-object hit-testing and no persistence beyond
  the canvas id.
- `canvas()` and `canvas3d()` return typed Lua groups; objects are real Lua objects with methods
  and properties, and `getDocs()` supports introspection. The glasses module only creates a canvas
  for a player-hosted neural interface; it is inert in mobs/manipulators.

This is the strongest **drawing/model** reference in the group. It is not an OPA-compatible
surface: it has no bridge, no global/private split, no per-object click hit-testing and no OPA
keyboard capture contract.

**Verdict:** borrow the hierarchy, groups, 3D/world-space option, property ergonomics and
introspection. Do not adopt the neural interface or module host as the delivery mechanism.

### 3.3 Kinetic augment

Plethora's kinetic module is a host-control API. The visible surface includes:

- `disableAI` / `enableAI`
- `walk(x, y, z[, speed])` and `isWalking()`
- `look(yaw, pitch)`
- `launch(yaw, pitch, power)`
- `swing()` and `use([duration][, hand])`
- host-specific actions: creeper `explode`, enderman `teleport`, skeleton/blaze/witch `shoot`,
  minecart `propel`
- range, speed and cost limits from config, with a cost handler and next-tick scheduling

This is materially different from a display. It is an entity-control subsystem, and its safety
requirements (ownership, consent, AI restoration, cleanup, range, action budget) are not display
concerns.

**Verdict:** preserve the safe action vocabulary as a later `neural_link` module. Do not bolt it
onto the glasses bridge. Do not copy the cost/context framework.

### 3.4 Keyboard

Plethora's keyboard item is a **computer terminal capture tool**, not an OPA bridge keyboard:

- Sneak-use on a block computer binds the item to that computer (position + dimension + session /
  instance id).
- Use while bound opens `GuiKeyboard`.
- It can also capture the neural interface's embedded computer.
- Key events go to the ComputerCraft computer as `key`, `char` and `key_up`.
- If the interface has the glasses module, it also emits glasses mouse/key events.

It is a useful second mode for a future FuzziPeripherals keyboard, but it is a different target
from the OPA bridge capture. Do not implement two unrelated keyboard items.

**Verdict:** OPA bridge capture is the first keyboard contract. A direct-computer binding mode can
be an additive later feature if packs need it.

---

## 4. OpenPeripheral Addons

Detailed source report: [`spikes/wearables/openperipheral-addons.md`](spikes/wearables/openperipheral-addons.md).

### 4.1 Physical and terminal model

- `ItemGlasses` is a helmet-slot `ItemArmor` (chain material in the original) with a terminal GUID
  in item NBT (`openp.guid`), rendered as an armor model.
- `ItemKeyboard` is a held item. Right-click opens a client capture screen if the player is
  currently wearing a terminal item.
- `BlockGlassesBridge`/`TileEntityGlassesBridge` is the peripheral, type
  `openperipheral_bridge`. It stores a long terminal GUID, keeps attached computers, tracks players,
  and owns the global and private surfaces.
- The bridge GUID survives block placement and drops. The terminal ID is read from the worn item;
  the bridge is the computer-visible endpoint.
- `TerminalIdAccess` supports third-party `ITerminalItem` implementations and a `TerminalRegisterEvent`
  API, which is useful for a future helmet/AR item family.

This is the right **lifecycle** for FuzziPeripherals: a block peripheral plus wearable identity,
not an item peripheral.

### 4.2 Lua surface contract

Bridge methods:

- `sync()`
- `getUsers()`
- `getGuid()`
- `getSurfaceByName(name)`
- `getSurfaceByUUID(uuid)`
- `getCaptureControl(uuid)`

The bridge itself also exposes the **global surface's** factory/container methods through
OpenModsLib interface inclusion. In the original this means scripts may call `bridge.addText(...)`
or `bridge.getById(...)` directly as well as `bridge.getSurfaceByName(name).addText(...)`. A
FuzziPeripherals port should preserve both shapes: bridge-level methods for the global surface, and
surface-level methods for global/private surfaces.

Surfaces expose a factory and a container. Factory methods include:

- `addText`, `addBox`, `addGradientBox`, `addIcon`, `addLiquid`/`addFluid`
- `addTriangle`, `addGradientTriangle`, `addQuad`, `addGradientQuad`
- `addLine`, `addGradientLine`, `addLineList`, `addGradientLineList`
- `addPolygon`, `addGradientPolygon`, `addPoint`

Container methods include:

- `getById` / `getObjectById`
- `getAllIds`
- `getAllObjects`
- `clear`

Drawables are Lua objects with type-specific geometry plus common fields such as `z`, `visible`,
`clickable`, `rotation`, alignment anchors and `userdata`. Properties are exposed as
`getX`/`setX` accessors, which the OPCore property composer can generate from `@Property` fields.

### 4.3 Events and capture

The bridge emits state and input events with a consistent prefix:

- attach/detach: `glasses_attach`, `glasses_detach`
- capture: `glasses_capture`, `glasses_release`
- keys: `glasses_key_down`, `glasses_key_up`
- mouse: `glasses_mouse_down`, `glasses_mouse_up`, `glasses_mouse_scroll`,
  `glasses_mouse_drag`
- component mouse: `glasses_component_mouse_down`, `glasses_component_mouse_up`,
  `glasses_component_mouse_wheel`
- chat: `glasses_chat_command`, `glasses_chat_message`

Events include the source peripheral name, player name and player UUID. Capture control supports
background colour, key repeat, drag threshold/period and vanilla HUD element visibility.

The OPA fork already fixed several of the original Addons' lifecycle/auth bugs:

- client input is accepted only when the sender is currently wearing the terminal (`isEventOwner`);
- private and public reset requests are owner-checked;
- respawn reuses the private surface but points it at the new `EntityPlayerMP`;
- bridge registration is weak-valued and unregistered on invalidate;
- global snapshots are re-sent after a clear so a joining player cannot see stale data.

This is the model to preserve.

### 4.4 The OPCore gap that matters

OPA's source classes use OpenModsLib composition:

- `Drawable extends StructuredObjectBase extends FieldContainer`
- `@StructureField` for serialized fields
- `@IncludeInterface` on `SurfaceServer` fields to expose `IContainer` and `IDrawableFactory`
- `@AdapterSourceName`, `@Asynchronous`, OpenMods structured command lists

The OPCore runtime now on `main` supports the important script-facing pieces:

- class-level `@ScriptObject`
- `@ScriptCallable`, `@Alias`, `@Arg`, `@Optionals`, `@MultipleReturn`
- `@Property`, `@IndexedProperty`, callback properties and property listeners
- `Index`, `IArchitecture`, `@Env("architecture")`
- automatic wrapping of `@ScriptObject` returns

It does **not** implement OpenModsLib's `FieldContainer`, `@StructureField` or `@IncludeInterface`.
In particular, `SurfaceServer` has no `@ScriptCallable` methods of its own; it exposes
`IContainer` and `IDrawableFactory` through included fields. A direct reuse of that class would
produce an object with no Lua methods.

There are two viable paths:

1. **Recommended:** write our own `GlassesSurface` with explicit `@ScriptCallable` forwarding
   methods (`addText`, `getById`, `getAllIds`, `clear`, …). This keeps OPA **script**
   compatibility without importing OpenModsLib or adding a general include mechanism.
2. Add an `@IncludeInterface`/field-inclusion feature to OPCore. This is engine surface we do not
   need for one consumer, and it would complicate the method set and docs.

So: OPA **script compatibility** is achievable; OPA **class-level reuse** is not, and should not
be a goal. This also fits the project's pseudo-cleanroom policy.

### 4.5 OPA problems not to reproduce

The existing terminal-glasses analysis lists the original fork's issues. The important ones:

- authenticate every client input against the sender's current terminal, not a claimed GUID;
- clean up sessions on logout, death, respawn, dimension change and bridge removal;
- invalidate full-surface packet caches on clear;
- keep public/private resets distinct;
- never hit-test invisible objects;
- parse terminal IDs with a locale-stable format;
- make network events valid with no-argument construction;
- work before the bridge's first server tick.

OPA also has no object-count, text-length, polygon-point or packet-size caps, and it does not persist
surface objects across restart (only the bridge GUID survives). Those limits and the persistence
policy are new work, not a port.

---

## 5. Peripherals++

Detailed source report: [`spikes/wearables/peripherals-plus-plus.md`](spikes/wearables/peripherals-plus-plus.md).

### 5.1 Smart helmet

P++'s smart helmet is a helmet-slot armor item paired to an **antenna** block by right-clicking it.
The antenna is the peripheral; it keeps a per-player HUD object and pushes a serialized list of
draw commands to the client.

Player-facing pieces:

- passive HUD overlay drawn after the crosshair;
- interactive GUI mode with background, buttons and text fields;
- queued message lines;
- texture and item/block icon drawing;
- a resolution handshake so Lua can draw against the client's actual GUI size;
- input events for keys, mouse, buttons and text fields.

Reusable ideas:

- a closed, non-reflective **draw-command registry**;
- separate passive-overlay and interactive-GUI method tables;
- a resolution handshake that yields the Lua coroutine rather than blocking the computer;
- a single authority block that enumerates wearers and owns HUD state;
- item-NBT pairing token with a human-readable label;
- a control/instruction budget concept.

Do **not** reuse the implementation:

- client input is forwarded whenever the helmet is worn, not only during an approved capture;
- input packets trust the client-supplied antenna UUID and player name;
- every key/mouse event can be injected into any antenna;
- `java.awt.Robot` is used to synthesize OS-level input;
- the antenna has no range, dimension, energy, cooldown or rate limit;
- the command list and packet arrays are unbounded;
- client HUD maps are static and never pruned;
- PNG/item icon lookup is an unbounded item oracle.

These are critical security findings, not polish.

### 5.2 Nano bots

The nano swarm is a creative-only throwable that infects a hit entity, associates it with an
antenna, and gives a per-entity instruction budget. The entity handle exposes:

- player: health, hunger, name, UUID, `click`/`clickRelease`, `keyPress`/`keyRelease`,
  `mouseMove`, `whisper`;
- mob: health, name, `setTarget`, `setAttackTarget`, `setMovementTarget`, `setTurnAngle`,
  `toggleJumping`;
- common: `hurt`, `heal`, `isDead`, `getRemainingBots`.

The useful concept is a **bounded control lease**. The implementation is not reusable:

- infection is permanent-ish and can go negative/unlimited;
- read-only getters consume budget;
- no ownership, range, dimension, rate limit or cleanup;
- dead entity references and labels leak or disappear;
- remote player input and chat injection are critical risks;
- GPLv2 code must not be copied.

**Verdict:** preserve the lease/budget and mob-target ideas for a future kinetic subsystem. Do not
port infection, mixins, remote input or the exact entity control handle.

---

## 6. Advanced Peripherals

Detailed source report: [`spikes/wearables/advanced-peripherals.md`](spikes/wearables/advanced-peripherals.md).

### 6.1 What is actually in the tree

The vendored Advanced Peripherals tree is upstream 1.21.1, not a historical AR build. It contains
**no AR Goggles implementation**:

- no item class;
- no armor item;
- no renderer;
- no HUD handler;
- no peripheral;
- no block or block entity;
- no packet;
- no recipe;
- no goggles lang key.

Only remnants remain:

- `models/item/ar_goggles.json` pointing at a missing item texture;
- `models/item/ar_controller.json` pointing at a missing block model;
- an orphan worn-armor texture;
- one stale `enableARGoggles` config flag with no consumer;
- one stale Memory Card/Patchouli cross-reference.

The generated recipe `ModItems.buildGoggles` is MineColonies' build goggles, not Advanced
Peripherals AR.

**Verdict:** there is no current AP AR feature to port. Treat AP as a historical design reference
only.

### 6.2 Historical AR Goggles

The 1.16–1.18 feature was:

- a leather helmet-slot armor item;
- right-click an AR Controller block to store `controller_pos` and `controller_level` in item NBT;
- the controller block is the ComputerCraft peripheral;
- a flat `ARRenderAction` list with ten primitive types;
- `RenderGameOverlayEvent` at LOWEST priority, fullscreen HUD;
- no mouse/keyboard input;
- no ownership, permissions or rate limit;
- full canvas synced through block-entity updates, plus a per-tick client request when the block is
  not loaded;
- two permanently stubbed player-rotation methods.

Useful contract details:

- `<draw>WithId(...)` convenience methods and id-based replacement;
- `isRelativeMode()` / `setRelativeMode(width, height)`;
- negative coordinates anchor to the right/bottom edge;
- relative coordinates scale against a virtual screen;
- `clear()` and `clearElement(id)`.

### 6.3 AP's own rework

AP's 0.8 line replaced AR Goggles with **Smart Glasses**:

- an armor-item wearable computer;
- a `SmartGlassesComputer`;
- a module registry with hotkey, keyboard, night-vision and overlay modules;
- Curios integration;
- an `isEquipped()`/`getOwner()` API.

This is AP's answer to the AR Goggles' lack of interaction and identity. It confirms the
diagnosis: an overlay alone is not enough; identity, interaction and lifecycle are the hard parts.
It is also exactly the wearable-computer/module architecture that the terminal-glasses analysis
already rejected for FuzziPeripherals.

### 6.4 Related current AP systems

Worth studying, not copying:

- **Inventory Manager + Memory Card** — card-as-credential, online-only owner resolution, armor
  slot mapping, no per-capability flags. FuzziPeripherals' permission card is already better.
- **Player Detector** — range/cubic/coordinate queries, privacy fuzzing, multi-dimensional policy.
- **Chat Box** — per-player delivery, length/range/dimension gates, banned-command policy.
- **Owner/ability/operation/fuel framework** — a modern NeoForge architecture. Do not import it.

---

## 7. FuzziPeripherals constraints

Detailed source report: [`spikes/wearables/fuzzip-integration.md`](spikes/wearables/fuzzip-integration.md).

### 7.1 What we can reuse now

- The OPCore runtime from PR #11:
  - `@ScriptObject` wrapping;
  - properties and callbacks;
  - `Index` and `IArchitecture`;
  - automatic outbound wrapping;
  - docs metadata.
- `AdapterRegistry`/`AdapterPeripheral`:
  - tile-targeted adapters;
  - extra peripheral type aliases;
  - attach/detach forwarding;
  - method docs.
- The player interface stack:
  - `ItemPermissionCard` per-capability flags;
  - dynamic re-read/revocation;
  - `PlayerAccess`;
  - `PlayerEquipmentInventory` armor/held mapping;
  - `PlayerInventorySync`;
  - optional reflection-only Baubles bridge.
- The network pattern from `RidableTurtleNetwork`/`RidableTurtleEvents`:
  - idempotent channel init;
  - primitive packet encoding;
  - bounded netty-to-server handoff;
  - server-tick drain and revalidation.
- Module bootstrap, config categories, recipes, content registration, docs generation and
  unit/game-test infrastructure.

### 7.2 Hard constraints

- **The engine is tile-only.** Only a `TileEntity` can become a peripheral through the current
  provider. A wearable item cannot be `peripheral.wrap`-ed without a new provider/architecture.
- **No Forge capabilities.** 1.7.10 has no item/entity capability system. Use tile NBT, item NBT,
  `IExtendedEntityProperties`, or server-side maps.
- **No existing overlay/input code.** There is no `RenderGameOverlayEvent`, `RenderWorldLastEvent`,
  `KeyBinding`, capture screen or HUD renderer in the tree.
- **No existing session lifecycle.** No logout/death/respawn/dimension hooks. Static maps will
  leak unless W0 adds cleanup.
- **No packet chunking.** `SimpleNetworkWrapper` in 1.7.10 does not chunk. A surface snapshot must
  be framed and chunked below the custom-payload limit.
- **Threading.** Adapter methods run on the computer thread; world access goes through
  `MainThread`. Surface state touched by computer calls and server ticks needs an explicit
  ownership rule.
- **Armor slot.** Glasses must be `ItemArmor` type 0 in `armorInventory[3]`; they compete with all
  helmets. Baubles is optional and cannot be a hard requirement.
- **Docs generation is manual.** `DocGenerator` imports adapters explicitly; new wearable
  adapters must be added there or the reference will omit them.

---

## 8. Feature comparison

| Capability | Plethora | OPA | P++ | AP (historical) | Best fit for us |
|---|---|---|---|---|---|
| Physical identity | Neural interface item | Glasses item + bridge GUID | Helmet + antenna UUID | Goggles + controller position | OPA bridge/GUID |
| Computer location | Item-hosted computer | External computer + tile | External computer + tile | External computer + tile | External + tile |
| Global/private surfaces | No | Yes | Per-player HUD | Global only | OPA |
| Explicit sync | Per-tick deltas | `sync()` snapshot/delta | `sync()`/`add()`/`clear()` batch | Full canvas on change | OPA semantics |
| Object hierarchy | Yes (groups/frames) | Flat container | Flat command list | Flat action list | Plethora hierarchy, OPA compatibility |
| 2D primitives | Text, rect, line, dot, triangle, polygon, line loop, item | Text, box, gradient, line, triangle, quad, polygon, item, fluid | Text, rect, line, texture, item/block icon | Text, lines, rect, gradient, circle, item | OPA + AP typed primitives |
| 3D/world-space | Yes | No | No | No | Plethora, later |
| Object properties | Position, size, colour, scale, rotation | `getX`/`setX` | Command fields | Action fields | OPCore `@Property` |
| Object IDs | Yes | Yes | No (command list) | Yes, optional id | OPA/AP |
| Click hit-testing | No | Yes (component events) | Buttons only | No | OPA |
| Keyboard capture | Computer terminal | Bridge capture | Always-on helmet input | None | OPA capture + later P++ GUI |
| GUI widgets | No | Capture controls only | Buttons/text fields | None | P++ later |
| Resolution handshake | Fixed 512×288 | Client GUI size implicit | Yes | Virtual/relative mode | P++ + AP relative |
| Textures/images | Item models | Item/fluid icons | Resource/item icons | Item icons | OPA first, whitelist later |
| Entity control | Kinetic module | No | Nano swarm | No | Separate neural/kinetic |
| Module system | Yes | No | No | 0.8 only | Defer |
| Ownership/auth | Host/module owner | Bridge users + terminal auth | None | None | OPA + Fuzzi permission card |
| Cost/fuel | Cost handler | None | Bot budget | None | Later lease/budget |
| Lifecycle cleanup | Host-linked | Fork has auth/cleanup | Leaks | Incomplete | OPA model + explicit session registry |

---

## 9. Overlaps and conflicts

### 9.1 Overlapping ideas

1. **A wearable display needs a server-side surface owner.** OPA's bridge, P++'s antenna and AP's
   controller all solve this. Use one bridge/link block, not three.
2. **An item identifies the wearer.** Glasses, helmets and goggles all store a terminal/controller
   token in item NBT. Use one terminal-ID model and one `ITerminalItem`-style interface.
3. **A display is a list of drawable objects.** OPA, Plethora and AP all converge on this. P++ uses
   commands instead of objects. Use objects as the canonical model and serialize commands.
4. **Input is separate from display.** OPA does it best: an explicit capture screen, authenticated
   events, and a clear start/stop lifecycle. P++'s always-on input is a security anti-pattern.
5. **A HUD is a surface mode, not a new wearable.** P++ smart helmet and AP goggles should become
   modes of the same display platform, not separate blocks/items with duplicated sync/render code.
6. **Entity control is a different product.** Plethora kinetic and P++ nano both manipulate
   entities. They should not be folded into the display bridge's permission model.

### 9.2 Conflicts to resolve

| Conflict | Options | Recommendation |
|---|---|---|
| Helmet slot | Glasses vs smart helmet vs AR goggles vs neural interface | One display item at a time in the helmet slot; neural interface becomes an implant/link later, not another helmet |
| Bridge vs antenna vs controller | Separate blocks or one block | One `glasses_bridge` for terminal/HUD; optional `antenna` type alias for P++ compatibility; separate `neural_link` later |
| Global vs private surfaces | OPA two-surface model vs one per player | OPA model: one global + one private per player |
| Object model vs command list | OPA objects vs P++ commands vs AP actions | Object model as canonical; command-list API as an additive convenience |
| Keyboard target | Bridge vs direct ComputerCraft computer | Bridge capture first; direct-computer mode later |
| Input policy | Always-on (P++) vs explicit capture (OPA) | Explicit capture only; no global keylogging |
| On-player compute | Item-hosted computer (Plethora/AP 0.8) vs external tile | External tile first; item-hosted computer is a separate project |
| Smart helmet API | Exact P++ `antenna` API vs mode of OPA bridge | Feature parity first; optional `antenna` alias if pack demand exists |
| AP AR parity | Historical controller/goggles vs no current source | Do not target historical parity; borrow contract ideas |
| Nano bots | Infection mechanic vs control lease | Lease/budget only; no infection, no mixins, no remote input |

---

## 10. Design options

Current choice: **Option A**, with one glasses item only. Options B/C/D are not selected; Option E
is deferred. The option descriptions below are retained as design rationale.

### Option A — OPA-first hybrid (recommended)

Build the OPA terminal contract first, then add donor features as additive phases.

- Glasses armor + wireless keyboard + bridge block.
- Global/private surfaces, explicit `sync`, OPA event names.
- OPCore drawable objects with `@Property` accessors.
- Text/box/line/item icon first; gradients/polygons later.
- P++ HUD mode and Plethora 3D later.
- Neural/kinetic and nano remain separate.

**Pros:** compatibility target, existing design analysis, bounded vertical slice, reuses OPCore
and player permission model, lowest architectural risk.
**Cons:** bridge block dependency, legacy API constraints, no on-player computer.
**Effort:** XL overall, but M for the first slice.

### Option B — Unified display family (evolution of A)

One wearable display item family with modes:

- `glasses` (terminal),
- `smart_helmet` (HUD/GUI),
- `ar_goggles` (world-space AR).

All bind to the same bridge and use the same surface engine. Recipes or upgrades move between
modes. One helmet slot at a time.

**Pros:** avoids three competing helmet items; one renderer/network/session model; best long-term
UX.
**Cons:** more design work; mode-specific APIs and assets; risk of over-abstraction.
**Recommendation:** keep as the target architecture, implement A first.

### Option C — Neural-first wearable computer

Port Plethora's item-hosted `ServerComputer` and module system.

**Pros:** closest to Plethora; on-player compute; modules; strong immersion.
**Cons:** 1.7.10 item-hosted computer is a separate architecture; helmet slot conflict; Baubles;
module/cost framework; entity control; very large security surface.
**Effort:** XXL.
**Recommendation:** do not start here.

### Option D — HUD-only

Implement only a smart-helmet/AR HUD, with no bridge/terminal/keyboard.

**Pros:** smallest scope; immediate HUD; AP/P++ data model.
**Cons:** no OPA compatibility; no interactive terminal; still needs identity, auth, lifecycle and
renderer; duplicates future work.
**Recommendation:** only as a mode of A, not a standalone product.

### Option E — Neural link block (recommended for kinetic, later)

Instead of an item-hosted computer, use:

- a wearable neural interface/implant item;
- a `neural_link` block that is the ComputerCraft peripheral;
- an external computer;
- explicit host sessions/leases, permissions, range, action budget and cleanup.

**Pros:** fits the tile-only engine; reuses bridge/session patterns; avoids the item-computer
project; keeps control separate from display.
**Cons:** not Plethora-compatible at the item/API level; still high-risk entity control.
**Recommendation:** the right shape for a future kinetic augment; do not include it in W0–W4.

### Scoring

| Criterion | A | B | C | D | E |
|---|---|---|---|---|---|
| OPA compatibility | High | High | None | None | None |
| Scope risk | Medium | Medium-high | Very high | Low-medium | High |
| Reuse of current code | High | High | Low | Medium | Medium |
| Display richness | Medium then high | High | High | Low | None |
| Entity control | None | None | High | None | High |
| Security risk | Medium | Medium | High | Medium | Very high |
| Recommended now | **Yes** | Later | No | No | Later, separate |

---

## 11. Recommended architecture

### 11.1 Principles

1. **Server-authoritative.** Surfaces, object state, capture state and permissions live on the
   server. The client renders and reports input only.
2. **One surface engine.** Terminal, HUD and AR are modes/targets, not separate render stacks.
3. **One wearable identity.** A bridge GUID / terminal ID resolved from the worn item; never trust
   a client-claimed identity.
4. **Explicit lifecycle.** Register on equip/join; detach on unequip/logout/death/respawn/dimension
   change/bridge removal; clear client state on disconnect.
5. **Bounded everything.** Object count, text length, polygon points, packet size, input rate,
   capture rate, surface revisions.
6. **Compatibility where it matters.** OPA method/event names and NBT where practical; new
   features are additive.
7. **No source-mod frameworks.** No OpenModsLib `FieldContainer`/`@IncludeInterface`, no Plethora
   module/cost framework, no AP owner/operation framework, no P++ static maps.

### 11.2 Proposed layout

```text
api/wearable/
    TerminalId.java
    ITerminalItem.java
    TerminalRegisterEvent.java
    SurfaceRef.java

content/wearable/
    WearableModule.java
    ItemTerminalGlasses.java
    ItemWirelessKeyboard.java
    BlockGlassesBridge.java
    TileGlassesBridge.java
    GlassesBridgeAdapter.java
    surface/
        GlassesSurface.java
        SurfaceLimits.java
        SurfaceMode.java
    object/
        GlassesObject.java
        TextObject.java
        BoxObject.java
        GradientBoxObject.java
        LineObject.java
        ...
    session/
        PlayerSession.java
        SessionRegistry.java
        InputAuth.java

network/wearable/
    WearableChannel.java
    SurfaceSnapshotMessage.java
    SurfaceDeltaMessage.java
    CaptureConfigMessage.java
    CaptureEventMessage.java
    InputQueue.java

client/wearable/
    ClientGlassesSurface.java
    GlassesOverlayRenderer.java
    GlassesWorldRenderer.java
    GuiGlassesCapture.java
    WearableClientEvents.java
```

`content/wearable` must not import client classes. `network` messages stay primitive/`ByteBuf`-only.
`client` is reached only from `ClientProxy`.

### 11.3 Server model

`TileGlassesBridge`:

- one long terminal/GUID;
- attached computers;
- global surface;
- per-player private surface;
- player sessions keyed by UUID;
- capture sessions keyed by player;
- explicit `sync()`, `getUsers()`, `getGuid()`, `getSurfaceByName()`,
  `getSurfaceByUUID()`, `getCaptureControl()`;
- optional type aliases: `openperipheral_bridge`, later `antenna`/`glasses_bridge`.

`GlassesSurface`:

- object map keyed by int id;
- parent/child index;
- dirty set and revision;
- snapshot and delta generation;
- limits and validation;
- `sync()` semantics: do not send until the script asks, matching OPA.

`GlassesObject`:

- id, type, parent, z, visible, clickable, rotation, anchors, userdata;
- type-specific fields;
- `@ScriptObject` and `@Property` for Lua access;
- server-side serialization to a compact client tag;
- visibility/clickability and bounds for hit-testing.

`PlayerSession`:

- player UUID, terminal ID, bridge position/dimension;
- private surface;
- attached computers;
- current capture state;
- last input sequence/time;
- cleanup hooks.

### 11.4 Surface modes

| Mode | Source | Behaviour |
|---|---|---|
| `TERMINAL` | OPA | Always renders for a linked bridge; keyboard opens capture; component hit-testing |
| `HUD` | P++/AP | Passive overlay for a helmet/AR item; optional GUI/widget mode |
| `WORLD` | Plethora | 3D objects rendered in world space; later phase |

The same object model and network codec serve all three. A mode changes the render target and the
input policy, not the object classes.

### 11.5 Networking

Use a dedicated `SimpleNetworkWrapper` channel, e.g. `fuzziperipherals:wearable`.

Messages:

- `SurfaceSnapshotMessage` — full surface, chunked/framed.
- `SurfaceDeltaMessage` — added/updated/removed ids + revision.
- `SurfaceClearMessage` — explicit clear.
- `CaptureConfigMessage` — background, repeat, drag, HUD visibility.
- `CaptureEventMessage` — C2S key/mouse/wheel/drag/component event.
- `CaptureStateMessage` — start/stop and acknowledgement.

Rules:

- never touch the world on the netty thread;
- enqueue C2S events in a bounded queue and drain on `ServerTickEvent.END`;
- authenticate the sender's current terminal ID;
- validate object id, visibility, clickability and bounds for component events;
- rate-limit input and capture events;
- chunk snapshots below the custom-payload limit;
- drop stale revisions and clear on disconnect;
- never send a private surface to anyone but its owner;
- never send a global surface to a player who is not linked to that bridge;
- never send `userdata` to the client.

### 11.6 Rendering

- `GlassesOverlayRenderer` on `RenderGameOverlayEvent` for 2D terminal/HUD surfaces.
- `GlassesWorldRenderer` on `RenderWorldLastEvent` later for 3D/AR.
- Sort by z and layer; render global below private/HUD as appropriate.
- Cache font metrics, `ResourceLocation` and `RenderItem`; no per-frame allocation.
- Restore GL state after rendering; 1.7.10 has no `GlStateManager`.
- Whitelist texture namespaces; do not expose arbitrary item/NBT data.
- Clear client surfaces on disconnect, world change and terminal change.

### 11.7 Input and capture

- Keyboard item right-click opens `GuiGlassesCapture` only if the player is currently wearing a
  bound terminal item.
- Capture start sends the terminal ID + requested flags; server validates and creates a capture
  session.
- Key/mouse events are sent only while the capture screen is open.
- Component hit-testing happens on the server or is revalidated there.
- Escape closes capture; disconnect/death/bridge removal force-closes.
- Do not subscribe to global key events while a HUD is not focused.
- Do not synthesize OS input. If remote input is ever considered, make it a separate permissioned
  feature with explicit consent.

### 11.8 Permissions and limits

Start with bridge/terminal ownership and a server-side session. For multi-player surfaces:

- bridge owner controls binding and global-surface writes;
- each player owns their private surface;
- input requires the sender to be wearing the terminal currently bound to that bridge;
- global-surface writes can be restricted to the bridge owner or a permission card;
- private reset only by the owner;
- global reset only by the owner/authorized computer.

Caps:

- max objects per surface (e.g. 256);
- max text length (e.g. 256);
- max polygon points (e.g. 64);
- max object id / surface revision;
- max packet chunk (e.g. 24 KiB);
- max input events per tick (e.g. 64);
- max capture rate;
- max surfaces/sessions per bridge.

Use the existing `Config` category style and `FeatureGroup` filtering.

### 11.9 Compatibility decisions

- Preserve the OPA bridge type `openperipheral_bridge` (alias).
- Preserve OPA event names/argument order where practical.
- Preserve `openp.guid`, the `OPA-Terminal.Guid` marker and the long/base-36 terminal ID format
  where practical. The terminal GUID is an 8-character base-36 `long`; `getGuid()` returns the
  uppercase formatted string.
- Preserve `sync`, `getUsers`, `getGuid`, surface lookup and capture control.
- Preserve the global surface's pseudo-name (`$GLOBAL$`) and pseudo-UUID where practical, plus the
  bridge-level global-surface factory/container methods and surface-level methods.
- Preserve `getX`/`setX` property accessors.
- Preserve the terminal-capability workflow: a bridge can key glasses, and a visible recipe/API can
  copy the terminal key onto another helmet. This is the clean route to smart-helmet/AR items.
- Do not promise OpenModsLib class compatibility; implement explicit surface methods.
- Do not add a second keyboard API alongside OPA events; add direct-computer mode as an optional
  later extension.
- Do not add a separate smart-helmet/AR stack; use modes of the same platform.

---

## 12. Phased plan

### W0 — End-to-end spike (recommended first PR)

- Config category and module gate.
- `WearableChannel` + one chunked snapshot message.
- Bridge tile with `sync`, `getGuid`, `getUsers`.
- Glasses armor item with `openp.guid`, bound by right-clicking the bridge.
- One `@ScriptObject` text object.
- Client surface + overlay renderer.
- Logout/bridge-invalid cleanup.
- Unit packet test, game test, one manual client check.

Exit: text appears on the HUD, survives `sync`, and disappears on disconnect/bridge removal.

### W1 — OPA vertical slice

- Global + private surfaces.
- Text, box, line, item icon.
- Object IDs, visibility, z, colour, opacity, basic anchors.
- `sync`, `getUsers`, `getGuid`, surface lookup.
- Attach/detach and capture events.
- Click hit-testing and component mouse events.
- Caps and auth tests.

Exit: an OPA-style script can create, modify and synchronize a simple surface, and capture keys.

### W2 — OPA drawable parity

- Gradients, triangles, quads, line strips, polygons.
- Fluid icons.
- Rotation/anchors/userdata.
- Chat events and HUD visibility controls.
- All OPA event names and compatibility tests.

Exit: OPA method/event table covered; security negative tests pass.

### W3a — Passive glasses HUD (P++ lessons)

- Per-player authenticated resolution handshake with resize refresh.
- Host-level message queue with a dedicated snapshot.
- Validated ResourceLocation texture drawable.
- Passive HUD background and visibility.
- No separate smart-helmet item.

Exit: passive HUD data is live on a real computer and client, with W0/W1/W2 green.

### W3b — Optional interactive widgets

- Buttons and text fields with stable IDs and focus.
- Widget click/text-entry events and a non-pausing screen lifecycle.
- Gated separately; build only when a concrete script needs it.

Exit: widgets are additive and do not weaken capture authorization or create a global keylogger.

### W4a — Structural 2D hierarchy

- Groups/frames and fixed parent-child hierarchy.
- Relative/virtual-screen coordinates and negative root edge anchors.
- `WithId` replacement and `clearElement`.
- Codec v2, DFS rendering and hierarchy-aware hit-testing.

Exit: nested 2D surfaces are stable, W0–W3a remain green, and no 3D is required.

### W4b — Optional glasses 3D/AR rendering

- World-space objects and `RenderWorldLastEvent`.
- 3D frames, depth testing and interpolation.
- No separate AR item.

Exit: 3D/AR is additive and does not destabilize the 2D renderer.

### W5 — Computer-bound glasses host

- W5a: per-computer `glasses` Lua API through CC-Legacy's existing API factory hook.
- W5a: reusable computer-bound DisplayHost keyed by computer ID; fixed-Computer binding/lifecycle.
- W5b: Pocket Computer `glasses.bind()`/`unbind()` and ownership/copy/drop/off lifecycle.
  Implemented; holder resolution is an online-player inventory scan by computer id, copied holders are
  rejected, and Turtle binding is explicitly out of scope until W5c.
- W5c: optional Turtle binding through the shared fixed-Computer host, with movement/chunk/break/copy lifecycle.
- No production bridge and no item-hosted glasses computer.

Exit: a bound Computer/Pocket Computer drives the glasses surface and input lifecycle without the
debug host.

### W6 — Neural link / kinetic (separate project)

- `neural_link` block + wearable interface item.
- External computer; player/mob host sessions.
- Safe action set and permissions.
- Action budget/lease; range; AI restoration; cleanup.
- No item-hosted computer; no module/cost framework.

Exit: a consented host can be controlled safely; no remote OS input or chat injection.

### W6 — Optional nano/AR donor features

- Nano swarm as a cosmetic/lease delivery only, if wanted.
- AP-style `WithId`, relative mode and `clearElement` already covered in W2/W4.
- No infection, no mixins, no `java.awt.Robot`.

---

## 13. Testing

### Unit

- packet encode/decode, chunking, truncation, stale revision;
- terminal ID NBT round-trip and malformed values;
- surface add/update/remove, id allocation, dirty set, snapshot/delta;
- property get/set and indexed access via `@ScriptObject`;
- limits and config clamping;
- auth rejection (wrong player, wrong terminal, invisible object, private reset);
- capture event parsing/rate limit;
- docs metadata/feature groups.

### Game

- bridge resolves with both type aliases and methods;
- glasses bind/equip;
- surface objects appear in Lua and return handles;
- `sync` sends a snapshot; delta updates after mutation;
- attach/detach on equip/unequip/logout/death/dimension;
- forged input from another player is dropped;
- private reset from a non-owner is rejected;
- bridge break/place preserves GUID;
- config-disabled module leaves no peripheral.

### Manual client

- armor model render;
- overlay draw at GUI scales 1/2/3/auto;
- keyboard capture key/mouse/wheel/drag;
- component click hit-testing;
- HUD hide/restore;
- multiple players and private surfaces;
- reconnect, death, dimension change;
- bridge unloaded/removed;
- performance with the object cap.

---

## 14. Risks and open questions

### Risks

1. **Renderer/network are net-new.** If W0 cannot prove a stable overlay and chunked snapshot, stop
   before drawable breadth.
2. **Helmet-slot contention.** Glasses/helmet/goggles compete with modded helmets; Baubles is
   optional.
3. **Session leaks.** Static maps plus no lifecycle hooks is the default failure mode.
4. **Thread safety.** Computer-thread Lua calls and server-tick surface updates need one owner.
5. **Packet size.** A naive `sync()` for 256 objects will exceed a single custom payload.
6. **Auth.** Client input must never be trusted; OPA's fork is the model.
7. **Scope creep.** Smart helmet, 3D, neural, kinetic and nano each double the project if allowed
   into W0/W1.
8. **Reference contamination.** `migrate/` is untracked reference source; no code/assets copying,
   and P++ is GPLv2.

### Questions to decide

1. Is OPA **script compatibility** a hard requirement, or is feature parity enough? (Recommendation:
   script compatibility; class compatibility is not a goal.)
2. Is the first wearable a **helmet-slot armor item** (OPA-compatible) or a **Baubles slot** (nicer
   but optional)? (Recommendation: helmet first; Baubles optional later.)
3. Should smart helmet, AR goggles and terminal glasses be **separate items** or one display family
   with modes? (Recommendation: separate names for compatibility; shared base/engine, one helmet
   at a time.)
4. Should the bridge expose an **`antenna` type alias** for P++ script compatibility, or only an
   OPA bridge? (Recommendation: optional alias after W3; not in W0.)
5. Is an **on-player computer** a product requirement? (Recommendation: no for the first release;
   neural link block + external computer later.)
6. Does the kinetic subsystem need **remote player input/chat**, or only mob/player movement/actions?
   (Recommendation: no remote OS input; explicitly permissioned and off by default if ever added.)
7. Is **3D/world-space AR** in the first release, or a later mode? (Recommendation: later, after
   W1–W3.)
8. Do we need **AP AR historical parity**, or only its contract ideas? (Recommendation: ideas only;
   no source in the current tree.)
9. Do we need **P++ smart-helmet API compatibility** (`antenna`, `getHUD`, `drawString`, GUI
   widgets)? (Recommendation: feature parity first; aliases only if pack demand is real.)
10. What are the default caps and whether wearables are enabled by default? (Recommendation:
    enabled but capped; neural/kinetic off by default.)

---

## 15. Recommendation to discuss

**Adopt Option A now, with Option B as the target architecture and Option E for any future
kinetic work.**

Concretely:

1. Freeze Phase 6a as **terminal glasses + wireless keyboard + bridge + 2D surface**, not smart
   helmet/AR/neural/nano.
2. Implement W0/W1 behind a `wearables` config module.
3. Preserve OPA script/event/NBT contracts; rewrite internals with explicit surface methods.
4. Reuse OPCore `@ScriptObject`/`@Property`, the player permission model and the
   `RidableTurtleEvents` network discipline.
5. Prefer terminal-capable helmets over new wearable stacks: preserve OPA's terminal marker/recipe
   so smart-helmet and AR items can bind to the same bridge.
6. Add P++ HUD widgets as W3, Plethora groups/3D as W4, and AP relative-coordinate/id-replace
   conveniences as additive surface features.
7. Move neural interface/kinetic to a separate `neural_link` design (block peripheral + external
   computer), not an item-hosted computer.
8. Do not port nano infection, P++ input forwarding, `java.awt.Robot` or AP's owner/operation
   framework.
9. Reassess after W1: if the renderer, snapshot chunking and auth lifecycle are stable, continue;
   otherwise stop and rescope before drawable breadth.

The next step after this discussion should be a **W0 implementation PR**, not a full glasses port.
