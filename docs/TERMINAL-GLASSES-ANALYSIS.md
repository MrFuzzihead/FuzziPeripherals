# Terminal Glasses, Keyboard, and Bridge — Analysis

Status: direction confirmed for an OPA-first hybrid. This is the detailed design and contract
reference; the implementation tracker is [`GLASSES-IMPLEMENTATION-PLAN.md`](GLASSES-IMPLEMENTATION-PLAN.md).

> **Historical design reference.** The Option 3 neural host and the terminal-glasses/keyboard/host
> track (W0–W5c, W3b, W4a/W4b; N1–N5; K0–K5b/K7) were implemented, validated and merged into `main`.
> See [`GLASSES-IMPLEMENTATION-PLAN.md`](GLASSES-IMPLEMENTATION-PLAN.md),
> [`NEURAL-INTERFACE-IMPLEMENTATION-PLAN.md`](NEURAL-INTERFACE-IMPLEMENTATION-PLAN.md) and
> [`KINETIC-MODULES-IMPLEMENTATION-PLAN.md`](KINETIC-MODULES-IMPLEMENTATION-PLAN.md). Where this
> historical analysis describes deferred work or the legacy bridge block, the implementation trackers
> supersede it.

Scope: the OpenPeripheral-Addons terminal-glasses subsystem, compared with Plethora's
overlay glasses and AdvancedPeripherals' smart glasses/keyboard modules.

## 1. Short answer on direction

The target should be an **OPI-compatible terminal system**, with Plethora and
AdvancedPeripherals used as design references:

- Keep the OPI physical model: wearable glasses, wireless keyboard, and a bridge block.
- Keep the OPI peripheral type, method names, events, terminal-ID model and NBT where
  compatibility matters.
- Use a **hierarchical object model** internally so groups and optional 3D/world-space
  objects can be added without rewriting the surface protocol.
- Do not turn this into Plethora's neural interface or AdvancedPeripherals' smart
  glasses/pocket-computer/module system. Those are different products and would expand
  the scope into entity control, module composition, and a wearable computer.

The first implementation should be a vertical slice, not a full 1:1 port of the old
OpenModsLib implementation.

## 2. What OPI actually provides

OPI's glasses subsystem is about 5,000 lines across the glasses package, drawable
package, client renderer, GUI capture, and network events. It is not just an item and a
renderer.

### 2.1 Terminal glasses item

- Helmet-slot armor item (`ItemArmor`, chain material in the original).
- Stores a terminal GUID in item NBT (`openp.guid` in the Addons implementation).
- Renders as an armor model, with optional seasonal textures.
- Binds to a bridge by right-clicking the bridge while holding the appropriate item.
- The worn helmet is the source of the player's current terminal ID.

### 2.2 Glasses bridge block

> Direction update: a production bridge is no longer the preferred UX. A hidden debug bridge is
> used for W0; the release target is a computer-bound host, with a Pocket Computer as the preferred
> always-with-you host and a fixed Computer as fallback. See
> [`GLASSES-IMPLEMENTATION-PLAN.md`](GLASSES-IMPLEMENTATION-PLAN.md) for the host details.

This is **not** a wireless peripheral bridge. It is a terminal pairing/control block.

- Stores a generated terminal GUID; the GUID survives block placement and drops.
- On right-click, binds the player's held terminal item to the bridge GUID.
- Is a ComputerCraft peripheral, type `openperipheral_bridge`.
- Maintains:
  - one global/public surface shared by all linked viewers
  - one private surface per player
- Tracks attached computers and queues terminal events to them.
- Generates a full snapshot and update deltas; changes are not visible until `sync()`.
- Tracks player attach/detach, including logout and respawn.

### 2.3 Lua surface API

The bridge exposes approximately:

- `sync()`
- `getUsers()`
- `getGuid()`
- `getSurfaceByName(name)`
- `getSurfaceByUUID(uuid)`
- `getCaptureControl(uuid)`

Each surface exposes a drawable factory and a drawable container:

- Factory: `addText`, `addBox`, `addGradientBox`, `addIcon`, `addLiquid`/`addFluid`,
  `addTriangle`, `addGradientTriangle`, `addQuad`, `addGradientQuad`, `addLine`,
  `addGradientLine`, `addLineList`, `addGradientLineList`, `addPolygon`,
  `addGradientPolygon`, `addPoint`
- Container: `getById`/`getObjectById`, `getAllIds`, `getAllObjects`, `clear`

Every drawable is a Lua object with:

- `getType`, `getId`
- `z`, `visible`, `clickable`, `rotation`, `userdata`
- screen/object alignment anchors
- type-specific geometry, color, opacity and item/fluid fields

The original uses OpenPeripheral `@Property` getters/setters. Compatibility therefore
means exposing `getX`/`setX` accessors, not an unrelated property syntax.

### 2.4 Input and events

The wireless keyboard item opens a client capture screen. Capture sends:

- `glasses_capture` / `glasses_release`
- `glasses_key_down` / `glasses_key_up`
- `glasses_mouse_down` / `glasses_mouse_up`
- `glasses_mouse_scroll`
- `glasses_mouse_drag`
- component-specific mouse events with object ID, surface type, local coordinates and
  button/wheel

State events:

- `glasses_attach`
- `glasses_detach`

Chat events:

- `glasses_chat_command` for messages beginning with `$$`
- `glasses_chat_message` for ordinary messages, if enabled

Capture control adds:

- stop capture
- background color
- key repeat
- drag threshold/period
- vanilla HUD element visibility

All events include the source peripheral name, player name and player UUID as their
first three arguments.

### 2.5 OPI implementation problems worth avoiding

The OPI-Addons fork's audit lists real issues that should be designed out:

- Client input events must be authenticated against the sender's current terminal ID.
- Player logout/respawn must not leave stale bridges or invalid weak references.
- Full-surface packet caches must be invalidated on clear.
- Surface factories must distinguish public and private resets correctly.
- Invisible objects must not be click targets.
- Terminal IDs must be parsed with a stable locale.
- Network events need valid no-argument construction/serialization.
- The bridge must work before its first server tick.

## 3. Plethora comparison

Plethora is the strongest reference for the **drawing model**, but not for the
terminal/bridge lifecycle.

### 3.1 What Plethora does better

- **2D and 3D canvases**: `canvas()` and `canvas3d()`.
- **Object hierarchy**: groups, frames, and nested object placement rather than a flat
  list.
- **Property-oriented object API**: position, size, scale, color, alpha, rotation and
  other properties are changed on returned objects.
- **World-space 3D objects**: boxes, lines, item models, depth testing and a world
  origin/frame, not only screen-space GUI coordinates.
- **Method introspection**: objects expose documentation (`getDocs()`), which is useful
  for large dynamic APIs.
- **Tighter object model**: object IDs and parenting are explicit, rather than relying
  on a flat structured-data container.

### 3.2 What Plethora does not solve for us

- Plethora's glasses are a **module in a neural interface**, not a bridge block plus
  armor item.
- It has no OPI-style global/private surface split.
- Its 1.12 branch does not provide an OPI-compatible wireless keyboard capture flow.
- It has no per-object click hit-testing/component mouse events like OPI.
- Adopting its module/context/cost framework would duplicate our adapter engine and
  violate the external-reference rules.

**Decision:** borrow the canvas hierarchy, groups, property style and optional 3D
concepts. Do not adopt the neural interface or module framework.

## 4. AdvancedPeripherals comparison

AdvancedPeripherals is the strongest reference for a modern **overlay object API** and
input ergonomics.

### 4.1 What AdvancedPeripherals does better

- A clear object model with typed renderable objects: text, rectangle, circle, line,
  item, block, box, sphere, torus, triangle, texture.
- Both GUI/HUD space and world space via object flags.
- Per-object fields with getters/setters, including color, opacity, position, rotation,
  size, culling/depth flags and interpolation (`lerp`) steps.
- Explicit object creation/removal and object lookup.
- Texture objects with pixel read/write and image loading.
- Automatic update versus manual `update()`.
- `getGuiSize()` and `getEyePosition()` helpers.
- A keyboard module with:
  - hotkey opening
  - key/mouse capture
  - `player_interaction`, `player_mouse_click`, `player_mouse_up`,
    `player_mouse_move`, `player_mouse_scroll` events
  - interaction interception (attack/use/pick)

### 4.2 What AdvancedPeripherals does not solve for us

- Its smart glasses are a wearable **pocket computer/module host**, not an OPI bridge
  surface.
- It requires a separate smart-glasses interface and module registry.
- It is a modern NeoForge architecture; copying its framework would be wrong for 1.7.10.
- It has no OPI global/private surface or per-object component mouse events.
- Its texture/image and 3D features are significantly beyond the first OPI-compatible
  slice.

**Decision:** borrow the object property model, world-space option, object types,
auto-update/interpolation ideas and input ergonomics. Do not adopt the smart-glasses
computer or module framework.

## 4a. P++ Smart Helmet feature delta

Direction update: there will be no separate smart-helmet item. The P++ lessons apply only to the
glasses HUD/surface where they are useful. P++'s Smart Helmet is not being ported as a separate
feature. The parts worth carrying over are:

- Helmet-linked HUD handles rather than a single shared surface.
- Antenna-style player/HUD registry, with a label and `getPlayers`/`getHUD` lookups.
- Resolution handshake so Lua can draw against the actual client GUI size.
- GUI mode as a distinct surface from the passive HUD overlay:
  - `open()` / `close()`
  - background drawing
  - buttons with stable IDs
  - text fields with stable IDs
  - button-click events and key/mouse input events
- Texture drawing from a resource location or an item/block registry name.
- A queued message area for chat-style lines.
- Explicit `sync`/`clear`/`add` semantics and a per-player render stack.

These are additive to the OPA-compatible bridge/keyboard contract:

- OPA supplies the terminal ID, bridge, global/private surface, capture events and
  component hit-testing.
- P++ contributes the GUI-widget requirement and resolution/message details.
- Plethora contributes groups, 3D/world-space objects and object-property ergonomics.
- AdvancedPeripherals contributes the modern typed object model, texture objects and
  interpolation/auto-update ideas.

The helmet is therefore a **surface mode**, not a fourth incompatible wearable stack. The
glasses/keyboard/host implementation landed and carries the merged smart-helmet HUD features.

## 5. Recommended contract

### 5.1 Keep for OPI compatibility

- `glasses` armor item
- `keyboard`/wireless keyboard item
- `glasses_bridge` block
- terminal GUID model and `getGuid` string format
- global + private surfaces
- `sync()` requirement
- OPI event names and argument order
- OPI factory/container method names
- `getX`/`setX` property accessors
- OPI terminal NBT keys where practical:
  - `openp.guid` for glasses
  - bridge GUID in block item NBT
- legacy peripheral type alias `openperipheral_bridge`

### 5.2 Add for a better system

- Hierarchical surface objects with parent/group IDs from the start.
- 2D screen-space objects first; optional 3D world-space objects later.
- Object snapshot/update/remove messages rather than one monolithic update packet.
- Per-object hit testing based on transformed bounds and visibility.
- Configurable limits and rate limits.
- Optional object-level `remove`/`getObject`/`getAllObjects`.
- Optional modern additions after parity:
  - groups/frames
  - 3D boxes/lines/items
  - texture objects
  - interpolation/auto-update
  - hotkey-style keyboard opening

### 5.3 Do not add in the first pass

- Neural interface or kinetic augment.
- Smart glasses as a pocket computer.
- Plethora module/context/cost framework.
- AdvancedPeripherals module registry or owner/plugin framework.
- Full image download/decoding (texture objects) before the core renderer is proven.
- A second separate keyboard API alongside the OPI event names.

## 6. Proposed architecture

### 6.1 Server side

`content/glasses/`

- `ItemGlasses` — armor item, terminal NBT, armor texture.
- `ItemWirelessKeyboard` — opens capture GUI on the client.
- `BlockGlassesBridge` — block, drops GUID, binds held terminal item.
- `TileGlassesBridge` — GUID, attached computers, player sessions, global/private
  surfaces, event queue.
- `GlassesSurface` — object map, parent/child index, dirty tracking, snapshot/delta
  generation.
- `GlassesObject` — base ID/parent/visibility/clickability/z/rotation/alignment/userdata.
- Drawable subclasses — text, box, gradient box, line, polyline, polygon, point,
  triangle, quad, item icon, fluid icon, group.
- `GlassesAccess` — terminal ID from worn/held items, bridge lookup, player sessions.
- `GlassesEvents` — server chat and player tick integration.

### 6.2 Network

Add a dedicated `SimpleNetworkWrapper` channel, e.g. `fuzziperipherals:glasses`.

Messages:

- S2C surface snapshot (chunked if needed)
- S2C surface delta (added/updated/removed objects)
- S2C surface clear
- S2C capture configuration (background, repeat, drag, HUD visibility)
- C2S capture state/input events
- C2S reset request

Rules:

- Validate every C2S event sender against the current terminal ID.
- Send private surfaces only to their owner.
- Send global surfaces only to players currently linked to that bridge.
- Handle packets on the server/client main thread.
- Chunk or compress snapshots; never assume one packet fits.
- Drop stale packets on disconnect and bridge invalidation.

### 6.3 Client

- `GlassesOverlayRenderer` — `RenderGameOverlayEvent` for the 2D surface.
- Optional `GlassesWorldRenderer` — `RenderWorldLastEvent` for 3D objects later.
- `ClientGlassesSurface` — mirror of server objects, sorted by z.
- `GlassesCaptureScreen` — key/mouse capture, drag thresholds, background, HUD hiding.
- Keyboard opening via the item; no global keybind required for OPI parity.
- Render armor/item icons, text, shapes and optional fluid icons.
- Clear surfaces on disconnect and on terminal changes.

## 7. Security and performance requirements

These are non-negotiable, not polish:

- Authenticate all client input against the sender's terminal ID.
- Never let a client reset another player's private surface.
- Bound object counts per surface, text length, polygon point counts, object IDs and
  packet sizes.
- Bound capture event rate; drop excess events rather than queueing without limit.
- Handle logout, respawn, dimension changes, bridge removal and chunk unload.
- Keep `userdata` server-only; never send it to clients.
- Do not expose arbitrary item/NBT data through drawables.
- Use server-thread scheduling for world/player mutations.
- Add config caps from the beginning so a bad script cannot exhaust the server.

## 8. Compatibility and migration

- Preserve OPI event names and arguments for scripts.
- Preserve the bridge peripheral type alias.
- Read OPI-style terminal NBT where practical; write our own keys carefully and avoid
  clobbering unrelated NBT.
- Old OPI blocks/items have different registry names; a drop-in world migration is a
  separate Postea concern.
- The item selector is a supported released block and is outside the scope of this
  glasses/OPI work.

## 9. Phased implementation

### Phase 0 — Spike

No full content release. Prove the risky parts:

- Network channel with main-thread dispatch
- One client overlay renderer
- One text object and one rectangle object
- One bridge + one glasses item + terminal binding
- One capture screen with key and mouse-wheel events
- Auth and disconnect cleanup
- One real game test and one manual client check

Stop and reassess if client rendering or networking is unstable.

### Phase 1 — OPI-compatible vertical slice

- Glasses item, keyboard item, bridge block, recipes, textures
- Terminal ID bind/persist/drop
- Global and private surfaces
- Text, box, line, item icon, point
- Object IDs, visibility, z, color, opacity, basic alignment
- `sync`, `getUsers`, `getGuid`, surface lookup
- Attach/detach and capture events
- Click hit testing and component mouse events
- Config limits and docs

### Phase 2 — OPI drawable parity

- Gradient shapes
- Triangles, quads, line strips, polygons
- Fluid icons
- Full anchor/rotation/userdata behavior
- Chat events and HUD visibility controls
- All OPI event names and compatibility tests
- Manual client validation

### Phase 3 — Modern enhancements

Only after the OPI contract is stable:

- Groups/frames
- 3D world-space objects
- Texture objects and image handling
- Auto-update/interpolation
- Hotkey-opening keyboard mode
- Optional object introspection/docs improvements

## 10. Testing

Unit:

- Object serialization and identity
- Dirty/snapshot/delta generation
- Hit testing with rotation, visibility and z-order
- Terminal-ID auth and reset rejection
- Capture event parsing and limits
- Packet chunking and stale-surface handling
- NBT round trips and block drops

Game:

- Register/bind/equip glasses
- Bridge attachment and surface access
- Player attach/detach and respawn/logout
- Real event delivery to a computer
- Auth rejection of forged input
- Bridge block break/place with GUID preservation

Manual client:

- Armor model and overlay rendering
- Keyboard/mouse capture
- HUD hiding/restoring
- Multiple players and private surfaces
- Reconnect, death, dimension change
- Performance with many objects
- Optional 3D renderer, if added

## 11. Recommendation

Proceed with a **compatibility-first hybrid**:

1. Build the OPI bridge/glasses/keyboard contract.
2. Use a hierarchical object model and a small set of well-tested drawables first.
3. Add Plethora-style groups/3D and AdvancedPeripherals-style object properties as
   additive phases, not as replacements for the OPI contract.
4. Treat the first milestone as a spike, not a full port. The renderer and network are
   the risk; do not spend weeks on drawable breadth before proving them.

The ticket machine is a separate, small Railcraft-only block: paper + black ink in,
Railcraft routing tickets out, with `createTicket(destination, amount?)` and
`getOwner`. It is not a prerequisite for the glasses work.
