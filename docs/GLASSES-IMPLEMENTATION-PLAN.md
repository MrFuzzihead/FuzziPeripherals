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

- **OPA is the compatibility backbone.** Keep the bridge, terminal GUID, global/private surfaces,
  `sync()`, drawable objects, capture events and `openperipheral_bridge` type.
- **P++ is the HUD/widget donor.** Add passive HUD mode, resolution handshake, message queue,
  buttons and text fields as a surface mode, not a separate peripheral stack.
- **Plethora is the object-model donor.** Add groups/frames, 2D/3D hierarchy, world-space objects
  and the property ergonomics after the OPA-compatible 2D surface is stable.
- **Advanced Peripherals is the convenience donor.** Add relative/virtual-screen coordinates,
  negative edge anchors, `WithId` replacement and `clearElement` if they fit the object model.
- **Neural interface, kinetic augment and nano bots are not part of the glasses bridge.** They
  form a separate entity-control track.

The first implementation is the **W0 vertical slice** in §5, not a full glasses port.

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

Keep **one keyboard item** with two possible targets, but ship only the OPA capture mode first:

1. **Primary mode (W1): OPA bridge capture.** Right-click opens the capture screen; events go to
   the bridge; component hit-testing works. This is required for the terminal surface.
2. **Optional later mode: direct-computer terminal.** Sneak-use on a block computer binds the
   keyboard to that computer and opens a terminal-style capture screen. It sends
   `key`/`char`/`key_up` directly and verifies the sender is in range and authorized. This is a
   Plethora-style convenience, not a second item.
3. **Do not implement both event contracts at once.** The binding target determines the event
   contract: bridge target -> `glasses_*`; computer target -> `key`/`char`/`key_up`.
4. **Do not make the keyboard a global keylogger.** Capture is explicit and only while the capture
   screen is open. No always-on input forwarding.

If the direct-computer mode proves confusing in practice, drop it. The OPA capture mode is the
required one.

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

- Keep both out of the glasses bridge.
- Use an **external-computer `neural_link` block** for a future kinetic subsystem. Do not port
  Plethora's item-hosted `ServerComputer`; it is a separate architecture and a helmet-slot conflict.
- Port **part** of the nano swarm as a control-lease/cosmetic feature in that entity-control track:
  visible swarm, per-entity budget/lease, mob target/navigation. Do not port infection
  persistence, mixins, remote `java.awt.Robot` input, blind chat injection or permanent control.
- Treat remote player input as a separate opt-in permissioned feature, not part of the first nano
  slice.

## 5. Phases

| Phase | Scope | Status |
|---|---|---|
| W0 | Config module, network channel + chunked snapshot, bridge with `sync`/`getGuid`/`getUsers`, glasses item with terminal key, one text object, overlay renderer, cleanup, packet test, game test | Next |
| W1 | OPA vertical slice: global/private surfaces, text/box/line/item icon, object IDs/visibility/z, surface lookup, attach/detach, capture events, component hits, caps/auth | Planned |
| W2 | OPA drawable parity: gradients, triangles/quads/polygons, fluid, anchors/rotation/userdata, chat/HUD controls | Planned |
| W3 | P++ HUD mode: passive overlay, resolution handshake, message queue, texture drawing, buttons/text fields; optional `antenna` alias | Planned |
| W4 | Plethora/AP additions: groups/frames, 2D hierarchy, 3D/world space, relative/virtual-screen coordinates, `WithId`/`clearElement` | Planned |
| W5 | Separate entity-control track: `neural_link` block + interface item, kinetic action set, partial nano lease/swarm; permissions and cleanup | Separate project |

W0 is the first PR. Stop and reassess if the overlay renderer, chunked snapshot or auth/lifecycle
are unstable.

## 6. Open decisions

1. Is OPA **script compatibility** a hard requirement? Current direction: yes, at the script/event
   level; class-level OpenModsLib compatibility is not a goal.
2. Helmet slot vs optional Baubles slot for glasses. Current direction: helmet first, Baubles
   optional.
3. Separate glasses/helmet/AR items or one display family with modes. Current direction: separate
   names for compatibility, shared base/engine, one helmet at a time.
4. Optional `antenna` type alias for P++ `getHUD` scripts. Current direction: after W3, only if
   pack demand is real.
5. Direct-computer keyboard mode: add after OPA capture, or drop it if it complicates the contract.
6. Nano scope: cosmetic swarm only, or lease + mob target/navigation. Current direction: partial
   lease/navigation, no infection or remote OS input.
7. Exact caps: surfaces, objects, text, polygon points, packet chunk, input rate.
8. Surface persistence policy: OPA does not persist object trees; decide whether ours should.

## 7. Tracking

- Design/contract: [`TERMINAL-GLASSES-ANALYSIS.md`](TERMINAL-GLASSES-ANALYSIS.md)
- Consolidated spike and options: [`WEARABLES-SPIKE.md`](WEARABLES-SPIKE.md)
- Source reports: [`spikes/wearables/README.md`](spikes/wearables/README.md)
- Phase status: [`ROADMAP.md`](ROADMAP.md) Phase 6
- Feature decisions: [`FEATURE-MATRIX.md`](FEATURE-MATRIX.md) sections G/J
