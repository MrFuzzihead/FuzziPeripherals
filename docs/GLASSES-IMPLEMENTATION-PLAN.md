# Glasses Implementation Plan

Status: direction confirmed, implementation not started.

This is the canonical implementation tracker for the terminal-glasses / wearable-display work. It
records the agreed direction and the decisions still open. The detailed source evidence is in
[`WEARABLES-SPIKE.md`](WEARABLES-SPIKE.md) and [`spikes/wearables/`](spikes/wearables/); the older
[`TERMINAL-GLASSES-ANALYSIS.md`](TERMINAL-GLASSES-ANALYSIS.md) remains the detailed design
reference for the OPA contract.

## 1. Confirmed direction

Build the display platform on the OpenPeripheral Addons model, then add the strongest ideas from
the other implementations:

- **OPA-shaped, not strict OPA compatibility.** Keep the bridge concept, terminal GUID,
  global/private surfaces, `sync()`, drawable objects and capture events where they are cheap and
  useful. Do not promise OpenModsLib class compatibility. Script-level compatibility is desirable
  but not a hard product requirement.
- **One glasses item only.** No separate smart-helmet item and no AR-goggles item. P++/AP ideas are
  features of the glasses surface, not additional wearable items.
- **P++ is the HUD/widget donor.** Borrow the resolution handshake, message queue, passive HUD and
  optional interactive widget mode for the glasses overlay.
- **Plethora is the object-model donor.** Add groups/frames, 2D/3D hierarchy, world-space objects
  and the property ergonomics after the OPA-shaped 2D surface is stable.
- **Advanced Peripherals is the convenience donor.** Add relative/virtual-screen coordinates,
  negative edge anchors, `WithId` replacement and `clearElement` if they fit the object model.
- **Neural interface, kinetic augment and nano bots are deferred.** They are a separate
  entity-control track; do not spike or implement them as part of the glasses work.
- **Avoid OpenModsLib.** Even though it will be installed, do not depend on its structures,
  network events or class transformation.

The first implementation is the **W0 vertical slice** in §5, not a full glasses port.

Equipment direction: start with the helmet slot for glasses. Baubles is the likely long-term
preference because it preserves the player's armor slot; keep a slot abstraction so the item can
move to a Baubles HEAD slot later without changing the terminal/session model.

## 2. What the OPA bridge is and why we need it

The OPA bridge is a **block with a tile entity**, peripheral type `openperipheral_bridge`. It is a
pairing, identity and surface-control block, not a wireless modem or a network bridge.

It does five jobs:

1. **Stores a terminal GUID.** The GUID survives block placement and drops. Glasses and keyboards
   store the same GUID in item NBT.
2. **Pairs wearable items.** Right-clicking the bridge with a terminal-capable item binds that item
   to the bridge. The terminal key can also be copied onto another helmet via the terminal-addon
   recipe or API.
3. **Owns the surfaces.** It keeps one global surface and one private surface per linked player.
   Scripts add/modify objects; changes are invisible until `sync()`.
4. **Is the computer-visible endpoint.** A ComputerCraft computer attaches to the tile and calls
   `sync`, `getUsers`, `getGuid`, `getSurfaceByName`, `getSurfaceByUUID` and `getCaptureControl`.
5. **Owns sessions and input.** It tracks attached computers and players, emits attach/detach
   events, and forwards authenticated keyboard/mouse/component events to the computers.

Why it is needed:

- In 1.7.10 / ComputerCraft-Legacy 3.5, the adapter engine is tile-only. A worn item cannot be
  `peripheral.wrap`-ed. The bridge is the stable peripheral the computer can see.
- The terminal identity needs a stable owner. Item NBT alone cannot hold the shared surface state,
  attached-computer list or session lifecycle.
- The bridge gives us one place for global/private surface ownership, `sync` semantics, packet
  targets, input authentication and cleanup.
- It is the compatibility anchor: existing OPA scripts look for `openperipheral_bridge` and expect
  its method/event contract.

The bridge is not where the computer lives. The computer remains external. That is why the
wearable item can be cheap and why the design fits the current engine.

### 2.1 Is the bridge actually required?

Conceptually, no. Technically, under 1.7.10 + ComputerCraft-Legacy 3.5 and our current tile-only
peripheral engine, it is the cleanest endpoint. The bridge is a **base station**, not something the
player carries: the glasses roam freely and the bridge can sit next to the computer. Do not add a
short range limit by default; the bridge should be a terminal server, not a proximity anchor.

Alternatives:

| Option | How it would work | Verdict |
|---|---|---|
| Bridge block | Tile peripheral owns terminal GUID, surfaces, sessions and input | Recommended for W0/W1 |
| Direct computer binding | Right-click a computer to bind the terminal; inject a `glasses` Lua API or virtual peripheral | No public CC 3.5 registration API in `ComputerCraftAPI`; would need internal `LuaEnvironment`/`ServerComputer.addAPI` or an upstream CC API |
| Global Lua API | Every computer gets `glasses.*`; pairing/consent identifies the terminal | Same API gap; wider security surface; not W0 |
| Pocket computer host | Bind glasses to a pocket computer; the pocket computer is the host | No block, but requires a second computer item and a different host model |
| Item-hosted computer | Put the computer in the glasses | Plethora/AP smart-glasses path; rejected as too large and off-direction |

Recommendation: keep the bridge for W0/W1, but **abstract it behind a `DisplayHost`/`TerminalHost`
interface** so the surface engine does not care whether the host is a block or a future
computer-bound host. Investigate a bridge-less computer-bound host later only if the UX demand is
real; do not block the glasses work on a new CC API.

## 3. Keyboard decision

### OPA keyboard

- A held item. Right-click opens a client capture screen if the player is wearing a terminal item.
- It is not consumed and has no durability; it is effectively an interchangeable remote control.
- Capture sends `glasses_*` events to the **bridge**: keys, mouse buttons, wheel, drag and
  component/object hits.
- Capture control can set background color, key repeat, drag thresholds and vanilla HUD visibility.
- It is a **display input device**, not a ComputerCraft terminal.

### Plethora keyboard

- A held item. Sneak-use on a block computer binds it to that computer's position, dimension and
  session; use opens a computer terminal GUI.
- It can instead target a worn neural interface's embedded computer.
- It sends `key`, `char` and `key_up` directly to the **ComputerCraft computer**.
- If the interface contains the glasses module, it also emits glasses mouse events.
- It is a **remote ComputerCraft terminal**, not a bridge input device.

### Recommendation

Ship **OPA bridge capture only** for now:

1. **W1: OPA bridge capture.** Right-click opens the capture screen; events go to the bridge;
   component hit-testing works. This is required for the glasses surface.
2. **Do not implement the Plethora direct-computer mode in W0/W1.** It is a useful later option
   only if packs ask for a remote ComputerCraft terminal. It would be a binding mode of the same
   item, not a second item, and would switch the event contract to `key`/`char`/`key_up`.
3. **Do not make the keyboard a global keylogger.** Capture is explicit and only while the capture
   screen is open. No always-on input forwarding.

## 4. Neural interface, kinetic augment and nano bots

These are **not the same thing as the glasses**, and they are not the same as each other.

| Feature | What it is | Relationship |
|---|---|---|
| Neural interface | A wearable/computer host or, in our adaptation, a wearable interface item linked to a block peripheral | Host/control platform |
| Kinetic augment | A module/action set that controls the host entity (walk, look, use, swing, launch, host-specific actions) | A control feature on a neural host |
| Nano bots | A swarm projectile/remote-control system that infects or leases an entity, with a per-entity budget, player input and mob targeting | A different delivery/control model for entities |

The overlap is **entity control**. The difference is the host and the delivery:

- Kinetic: the controlled entity is the host wearing/using the interface; the computer is the
  interface host.
- Nano: the controlled entity is a target hit by a swarm and associated with an antenna; the
  computer is external and the control is remote.

Recommendation:

- **Defer spiking and implementing all three for now.**
- When the glasses track is stable, use an **external-computer `neural_link` block** for a future
  kinetic subsystem. Do not port Plethora's item-hosted `ServerComputer`; it is a separate
  architecture and a helmet-slot conflict.
- If nano bots return, port **part** of the swarm as a control-lease/cosmetic feature in that
  entity-control track: visible swarm, per-entity budget/lease, mob target/navigation. Do not port
  infection persistence, mixins, remote `java.awt.Robot` input, blind chat injection or permanent
  control.
- Treat remote player input as a separate opt-in permissioned feature, not part of the first nano
  slice.

## 5. Phases

| Phase | Scope | Status |
|---|---|---|
| W0 | Config module, network channel + chunked snapshot, bridge with `sync`/`getGuid`/`getUsers`, glasses item with terminal key, one text object, overlay renderer, cleanup, packet test, game test | Next |
| W1 | OPA vertical slice: global/private surfaces, text/box/line/item icon, object IDs/visibility/z, surface lookup, attach/detach, capture events, component hits, caps/auth | Planned |
| W2 | OPA drawable parity: gradients, triangles/quads/polygons, fluid, anchors/rotation/userdata, chat/HUD controls | Planned |
| W3 | Glasses HUD features (P++ lessons): passive overlay, resolution handshake, message queue, texture drawing, optional buttons/text fields; no separate smart-helmet item | Planned |
| W4 | Plethora/AP additions: groups/frames, 2D hierarchy, optional 3D/world-space rendering on the glasses, relative/virtual-screen coordinates, `WithId`/`clearElement`; no separate AR item | Planned |
| W5 | Deferred entity-control track: `neural_link` block + interface item, kinetic action set, partial nano lease/swarm; permissions and cleanup | Deferred |

W0 is the first PR. Stop and reassess if the overlay renderer, chunked snapshot or auth/lifecycle
are unstable.

## 6. Open decisions

1. **OPA compatibility level.** Current direction: OPA-shaped and script-friendly, but not a hard
   compatibility requirement; class-level OpenModsLib compatibility is not a goal.
2. **Helmet slot vs Baubles slot.** Current direction: helmet first, with a slot abstraction so
   Baubles can become the preferred path later. Baubles preserves the armor slot and is likely the
   better long-term UX.
3. **One glasses item.** Current direction: confirmed. No separate smart helmet, AR goggles, or
   other display items. P++/AP features are glasses surface features, not new wearables.
4. **Optional P++/AP compatibility shims.** Current direction: no. Do not add an `antenna` alias,
   `getHUD` compatibility item, or AR item. Borrow only the HUD features that improve glasses.
5. **Direct-computer keyboard mode.** Current direction: OPA capture only for now; the Plethora
   direct-computer mode is deferred and likely drop unless pack demand appears.
6. **Nano scope.** Deferred. If it returns: partial lease/navigation, no infection or remote OS
   input.
7. **W0 caps.** See §7.1. Proposed defaults must be enforced; values can be tuned later.
8. **Surface persistence.** See §7.2. Proposed default: ephemeral, with versioned serialization so
   optional persistence can be added later.

## 7. W0 caps and persistence

### 7.1 W0 caps

These are safety and performance limits, not balance knobs. They protect the server, client,
network and renderer from a buggy or hostile script.

| Cap | Proposed initial default | Why it exists |
|---|---|---|
| Objects per surface | 256 | Bounds memory, render cost and snapshot size |
| Text length | 256 characters | Bounds packet and font-render cost |
| Polygon points | 64 | Bounds tessellation/CPU cost |
| Snapshot chunk | 24 KiB | 1.7.10 custom-payload packets cannot carry an arbitrary snapshot |
| Input events per tick | 64 | Stops key/mouse floods |
| Drag events per second | 20 | Stops mouse-drag spam |
| Surfaces per bridge | global + private per player | Keeps surface lookup and packet targeting bounded |
| Object mutations per tick | optional soft cap | Prevents a script from rebuilding a huge surface every tick |

The values are deliberately conservative and configurable. The **protocol and object model must
assume limits exist from W0** even if the numbers change: chunking, validation, Lua errors on
overflow, and tests for each boundary. Do not add a hard-coded "unlimited" path.

### 7.2 Surface persistence

OPA persists only the bridge GUID; the object tree is ephemeral. Scripts rebuild it on
`glasses_attach` or after a restart. Options:

| Option | Behavior | Trade-off |
|---|---|---|
| Ephemeral (recommended) | No object tree in NBT; scripts redraw on attach/restart | Simple, no stale objects, matches OPA; blank until the script redraws |
| Persistent object tree | Save all objects in tile NBT | HUD survives restart/computer offline; stale state, versioning, migration and security complexity |
| Opt-in sticky objects | Save only objects explicitly marked persistent | More complex; useful for small status HUDs later |

Recommendation: **ephemeral for W0/W1/W2**. Emit attach/detach events and require scripts to
redraw. Design the serialization with a version field now so optional persistence can be added
later without changing the object identity/protocol shape. Do not persist arbitrary Lua user data
or object trees by default.

## 8. Tracking

- Design/contract: [`TERMINAL-GLASSES-ANALYSIS.md`](TERMINAL-GLASSES-ANALYSIS.md)
- Consolidated spike and options: [`WEARABLES-SPIKE.md`](WEARABLES-SPIKE.md)
- Source reports: [`spikes/wearables/README.md`](spikes/wearables/README.md)
- Phase status: [`ROADMAP.md`](ROADMAP.md) Phase 6
- Feature decisions: [`FEATURE-MATRIX.md`](FEATURE-MATRIX.md) sections G/J
