# Glasses Implementation Plan

Status: all glasses phases W0–W5c, W3b and W4a/W4b are implemented, manually validated and merged into `main` (PR #12). No production bridge block is shipped; optional stretch items remain deferred in §9.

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
- **Runtime host direction: computer-bound, pocket computer first.** The release target is the
  glasses bound to an existing Computer, with a Pocket Computer as the preferred always-with-you
  host. A fixed Computer is supported as a fallback. No production bridge block.
- **W0 uses a temporary debug peripheral bridge.** It is a hidden development host for the
  surface/network/renderer path and is not a release feature. The core must stay host-agnostic so
  the computer-bound host can replace it.
- **Neural interface, kinetic augment and nano bots were deferred from the glasses release.**
  They are a separate entity-control track. Later work selected Option 3 for the neural interface
  (item-hosted computer + Brain bauble), implemented as N1–N5 and merged into `main`;
  kinetic augment and nano bots remain deferred.
- **Avoid OpenModsLib.** Even though it will be installed, do not depend on its structures,
  network events or class transformation.

The first implementation is the **W0 vertical slice** in §5, not a full glasses port.

Equipment direction: the default equipment slot is the vanilla helmet slot. When Baubles Expanded is
installed, a dedicated `glasses` Baubles slot is registered and used first; the vanilla helmet slot
remains the fallback. The Baubles `head` slot is not used for glasses. The later neural interface
uses a Baubles `brain` slot when available, falling back to `head`, with no vanilla helmet fallback;
the slot abstraction keeps the terminal/session model independent of the equipment slot.
Baubles rendering uses the `SetArmorModel` helmet pass so the glasses draw below a vanilla helmet.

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
peripheral engine, it is the cheapest endpoint. The bridge is a **base station**, not something the
player carries: the glasses roam freely and the bridge can sit next to the computer. Do not add a
short range limit by default; the bridge should be a terminal server, not a proximity anchor.

That said, the user-facing terminal block is not the preferred product. The viable non-bridge
options are:

| Option | How it would work | Assessment |
|---|---|---|
| **Computer-bound host** | Right-click an existing Computer (later Turtle/Pocket optionally) with the glasses to pair; the computer gets a `glasses` Lua API or peripheral; no block | **Best production target.** No extra block, external-computer model, feels free. Needs a small CC API extension or internal hook for per-computer API/peripheral injection. |
| **Glasses as their own computer** | The glasses item owns a `ServerComputer`, save dir and terminal GUI; scripts run on the glasses; keyboard opens its terminal | **Viable but a different product.** No bridge and no external computer, but a full item-hosted computer, GUI and lifecycle are a large project. |
| **Pocket computer host** | Bind the glasses to a pocket computer; the pocket computer is the host | Portable and no block, but requires a second computer item and the same API injection problem. |
| **Global Lua API** | Every computer gets `glasses.*`; pairing/consent identifies the terminal | No block, but wider security surface and still needs a CC API extension or internal hook. |
| **Debug bridge only** | Hidden block used to exercise the surface/network path during W0 | Easy and useful for development; not a release host. |
| **Production bridge** | Current OPA-style block | Simplest and most robust for multi-computer servers, but the least-liked UX. Fallback if the API path is unacceptable. |

Recommendation:

1. **Do not ship a production bridge unless the non-bridge host is rejected.**
2. Build the surface/session core behind a `DisplayHost`/`TerminalHost` interface.
3. Use a **hidden debug bridge/host for W0/W1** to prove rendering, chunking, surfaces and auth.
4. Target a **computer-bound host** for production: the player binds the glasses to an existing
   Computer (and later optionally Turtle/Pocket), and the computer exposes a `glasses` API.
5. The main technical question is the CC injection path: a small upstream
   `ComputerCraftAPI.registerAPIFactory(ILuaAPIFactory)` (clean) versus an internal
   `LuaEnvironment`/`ServerComputer.addAPI` hook (brittle). Prefer the upstream API if we can add
   it to CC-Legacy; otherwise fall back to the debug bridge or the item-hosted computer.
6. **Glasses as their own computer** is the fallback if we want zero block and do not want a CC
   API change. It is more work and changes the product from “display for a computer” to “wearable
   computer.”

### 2.2 How swappable is a debug bridge host?

A debug bridge is a good W0 harness, but it is only a cheap stepping stone if the core is built
host-agnostically.

| Migration | Difficulty | Why |
|---|---|---|
| Debug bridge -> computer-bound host | Moderate | Both use an external computer and the same surface/network/render stack. Replace the host adapter, pairing, CC injection and input authorizer; skip the bridge block. |
| Debug bridge -> glasses-as-computer | High | The glasses become the computer. Object/render code carries over, but the item-hosted `ServerComputer`, save dir, terminal GUI, keyboard target, session ownership and input lifecycle are new. |
| Computer-bound -> glasses-as-computer | High | Same reasons: external-computer assumptions disappear. |

To keep the computer-bound swap cheap, W0 must enforce these boundaries:

- `GlassesSurface`/`SurfaceStore` are keyed by terminal ID, not by block position.
- Network messages carry a terminal/surface key, not bridge coordinates.
- The client renderer is keyed by terminal/surface, not by a bridge tile.
- Input authorization is host-agnostic: resolve the sender's worn terminal, then ask the host
  whether that terminal is allowed.
- Pairing/binding lives in a `DisplayHost`/`TerminalHost` adapter, not in the surface engine.
- The debug block is a thin host implementation and is not referenced by object, packet or client
  code.
- Session cleanup is driven by host/session events, not by a tile entity being the only owner.

If those boundaries hold, a computer-bound host is a contained change. A glasses-as-computer host
is still a separate computer project, even if the surface/render code is reused. Do not choose the
debug bridge expecting an easy jump to the item-hosted computer.

### 2.3 Pocket Computer host constraints

Pocket Computer first is a good product direction, but it is not a magic always-on server:

- A Pocket Computer is an item. Its computer runs while it is held/in the player's inventory and
  alive; if it is dropped, stored in a chest, destroyed or turned off, the host is gone.
- Binding must store the Pocket Computer's **computer ID**, not its item stack identity. Copies,
  backups and creative-duplicated computers can collide; binding needs an ownership/lifecycle
  check.
- The player needs a way to start/stop programs and open the Pocket Computer terminal. The glasses
  keyboard is a display-input device, not automatically the Pocket Computer's terminal. Decide
  whether the keyboard can open the pocket terminal, or whether the normal Pocket Computer GUI is
  the programming path.
- A Pocket Computer has no fixed position, so there is no meaningful range check against the
  glasses; authorization should be by owner/computer binding, not distance. A fixed Computer host
  can use the same model, optionally with a config range.
- The `glasses` API needs to exist on the Pocket Computer. Prefer a generic CC-Legacy
  `registerAPIFactory` API over a glasses-specific CC hook.

### 2.4 Range and chunk loading

A fixed Computer does have inherent availability limits, but not as a simple block radius:

- A TileEntity only ticks while its chunk is loaded.
- CC-Legacy's `ServerComputerRegistry` keeps a computer alive while its chunk is loaded and expires
  it when the chunk unloads.
- Therefore a fixed Computer is available while its chunk is loaded, whether that is because a
  player is nearby or because a chunk loader keeps it loaded. If the chunk is unloaded, scripts stop
  and the glasses host disappears.
- A Pocket Computer is an item in the player's inventory; it is with the player and does not depend
  on a world chunk. That is its main advantage.

Recommendation: **do not add an artificial block range by default.** Host availability is already
bounded by chunk loading and computer lifecycle; authorization is by terminal/owner binding. Add an
optional `maxRange` config for fixed Computers only if a pack wants proximity control. A fixed
Computer kept loaded by a chunk loader may work remotely; that is intended, not a bug. When the host
is unavailable, the glasses should detach/blank and resync when it returns.

### 2.5 Future neural host

A later Plethora-like neural device can be a **standalone item-hosted computer**: on the player's
body, always loaded/ticking, bound to the glasses, with a keyboard for terminal input. That is a
strong future host because it solves the Pocket Computer's dropped/stored/off failure mode and the
fixed Computer's chunk dependency.

This is not part of the glasses release. It belongs to the deferred neural/entity-control track.
The glasses host abstraction should allow it as a future `DisplayHost`, but we should not build the
item-hosted computer now.

> **Later resolution:** Option 3 was chosen and recorded in
> [`NEURAL-INTERFACE-IMPLEMENTATION-PLAN.md`](NEURAL-INTERFACE-IMPLEMENTATION-PLAN.md). N1–N5 and the
> neural module/control/remote-link tracks are implemented, validated and merged into `main`: the
> Brain bauble hosts a real `ServerComputer`, and linked Glasses reuse the existing `glasses`
> API/HUD through `NeuralComputerGlassesHost`, selected by `ComputerHostResolver` only for expected
> neural computer IDs. The original deferral paragraph above is retained as history.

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

Do not port the keyboard in W0/W1:

1. **W0/W1: no keyboard.** Use the debug bridge and Computer only. Prove surfaces, snapshots,
   rendering and cleanup first.
2. **W2: OPA bridge capture.** After the basic surface works, add the keyboard and capture events.
   Right-click opens the capture screen; events go to the host; component hit-testing works.
3. **Do not implement the Plethora direct-computer mode now.** It is a useful later option only if
   packs ask for a remote ComputerCraft terminal. It would be a binding mode of the same item, not
   a second item, and would switch the event contract to `key`/`char`/`key_up`.
4. **Do not make the keyboard a global keylogger.** Capture is explicit and only while the capture
   screen is open. No always-on input forwarding.

## 4. Neural interface, kinetic augment and nano bots

These are **not the same thing as the glasses**, and they are not the same as each other.

| Feature | What it is | Relationship |
|---|---|---|
| Neural interface | Item-hosted neural computer + Brain bauble (Option 3, N1–N5 merged); linked Glasses reuse the existing `glasses` API/HUD | Host/control platform |
| Kinetic augment | A module/action set that controls the host entity (walk, look, use, swing, launch, host-specific actions) | A control feature on a neural host |
| Nano bots | A swarm projectile/remote-control system that infects or leases an entity, with a per-entity budget, player input and mob targeting | A different delivery/control model for entities |

The overlap is **entity control**. The difference is the host and the delivery:

- Kinetic: the controlled entity is the host wearing/using the interface; the computer is the
  interface host.
- Nano: the controlled entity is a target hit by a swarm and associated with an antenna; the
  computer is external and the control is remote.

Recommendation:

- **Neural interface resolved as Option 3:** an item-hosted neural computer + Brain bauble, with
  glasses linked through the shared binding model and existing `glasses` API/HUD. N1-N4 are
  implemented/validated and merged into `main`; see
  [`NEURAL-INTERFACE-IMPLEMENTATION-PLAN.md`](NEURAL-INTERFACE-IMPLEMENTATION-PLAN.md). This
  supersedes the earlier external-computer `neural_link` block recommendation; no `neural_link`
  block is planned.
- **Kinetic augment and nano bots remain deferred** in the separate entity-control track after the
  neural host foundation. If nano bots return, port **part** of the swarm as a control-lease/
  cosmetic feature: visible swarm, per-entity budget/lease, mob target/navigation. Do not port
  infection persistence, mixins, remote `java.awt.Robot` input, blind chat injection or permanent
  control.
- Treat remote player input as a separate opt-in permissioned feature, not part of the first nano
  slice.

### Baubles integration

When `Baubles|Expanded` is installed and `glasses.baublesEnabled=true`, `GlassesModule.preInit`
registers a dedicated `glasses` slot type and assigns one slot. `ItemBaublesGlasses` implements
`IBaubleExpanded` and advertises only `glasses`; it never targets the `head` slot. `GlassesSlots`
prefers the Baubles glasses slot and falls back to the vanilla helmet slot unless
`glasses.baublesOnly=true`. A client renderer draws the glasses in the Baubles slot during the
helmet armor pass so they render below a vanilla helmet.

### Crafting recipes

The `glasses.crafting` boolean (default `true`) registers:

- **Glasses** — shaped `IGI / WEI / PRP`, with `I` iron ingot, `G` glowstone, `W` ComputerCraft
  Wireless Modem, `E` ender pearl, `P` glass pane and `R` redstone.
- **Wireless Keyboard** — shapeless ComputerCraft Wireless Modem, bone, redstone, ender pearl and
  slimeball.

## 5. Phases

| Phase | Scope | Status |
|---|---|---|
| W0 | Config module, network channel + chunked snapshot, **debug host** with `sync`/`getGuid`/`getUsers`, glasses item with terminal key, one text object, overlay renderer, cleanup, packet test, game test | ✅ implemented and manually validated |
| W1 | OPA-shaped vertical slice: global/private surfaces, text/box/line/item icon, object IDs/visibility/z/opacity/anchors, surface lookup, attach/detach, caps/auth; no keyboard | ✅ implemented and manually validated |
| W2 | OPA drawable parity plus keyboard/capture: gradients, triangles/quads/polygons, fluid, anchors/rotation/userdata, capture controls, keyboard capture | ✅ implemented and manually validated |
| W3a | Passive P++ HUD: per-player resolution handshake, host-level message queue, validated texture drawable, passive background/visibility; no widgets | ✅ implemented and manually validated |
| W3b | Interactive widgets: buttons, text fields, focus and widget events; gated behind its own flag | ✅ implemented and manually validated |
| W4a | Structural 2D layer: groups/frames, fixed parent-child hierarchy, codec v2, relative/virtual-screen coordinates, negative edge anchors, `WithId`/`clearElement`; no 3D | ✅ implemented and manually validated |
| W4b | Glasses 3D/world-space rendering, interpolation and world-space objects; no separate AR item | ✅ implemented and manually validated |
| W5a | Computer-bound host foundation: per-computer `glasses` API, reusable DisplayHost state, fixed-Computer binding, host startup/shutdown and debug-host separation | ✅ implemented and manually validated |
| W5b | Pocket Computer binding via `glasses.bind()`/`unbind()`/`isBound()`, normal Pocket terminal programming path, ownership/copy/drop/stored/destroyed/off lifecycle; optional Backhand held pairing added | ✅ implemented and manually validated |
| W5c | Optional Turtle binding: bind glasses to a Turtle computer ID, reuse the fixed-Computer host, and exercise movement/chunk/break/copy lifecycle; optional Backhand offhand block binding added | ✅ implemented and manually validated |
| W6 | Deferred entity-control track: kinetic action set, partial nano lease/swarm; permissions and cleanup. The neural interface + glasses link/HUD portion was split out as Option 3 and implemented as N1–N5 and merged; the earlier external `neural_link` block recommendation is superseded | ⏸ kinetic/nano phase deferred |

W0 is complete and manually validated. W1 is implemented: global/private surfaces, typed
text/box/line/item-icon objects, stable IDs, z/visibility/color/opacity/anchors, attach/detach events,
typed snapshots and client rendering.

W2 evidence: **565 unit tests**, **1597/1597 game checks**. W2 drawables, rotation/clickable/userdata, keyboard capture, authenticated input, component hit dispatch and capture controls are implemented. The game suite includes a real ComputerCraft computer receiving keyboard, mouse, scroll, drag, component and release events. Chat events remain explicitly deferred in W2 because they need an OPA chat routing policy; vanilla HUD visibility is implemented by `toggleGuiElements`. Manual W2 client validation is complete.

W1 manual evidence: global surface with 4 typed objects, private surface with 2 objects, and
detach/attach events carrying the matching terminal/player UUID. Server startup no longer clears the
live host registry, and computer attach queues an attach event for already-linked wearers.

### W3a — Passive HUD scope and milestones

W3a is the passive P++ HUD slice on the existing surface/renderer/lifecycle. It does not add a new
wearable, host or input contract. W3b widgets remain out of scope.

**W3a.1 Resolution handshake**

- Add `getResolution()` and `waitForResolution()` host APIs.
- Cache the client's scaled GUI width/height **per player UUID + terminal ID**.
- Add an authenticated S2C request and C2S reply carrying terminal ID and a request sequence.
- Reject forged, stale, wrong-terminal and wrong-player replies.
- Refresh on initial HUD/capture open and when `ScaledResolution` changes; do not poll every tick.
- Return `{ width = ..., height = ... }`; do not reproduce P++'s inverted positional order.
- Rate-limit replies and clear the cache on detach, logout, terminal change and dimension change.

**W3a.2 Host-level message queue**

- Add `addMessage(text)`, `getMessages()` and `clearMessages()`.
- Store messages in a host-level capped list, not as surface objects.
- Messages survive `sync()` and clear on detach, host invalidation, terminal change and dimension
  change.
- Use a dedicated message snapshot rather than overloading the typed drawable codec.
- Never allow messages to consume the drawable object cap or participate in hit-testing.

**W3a.3 Texture drawable**

- Add `surface.addTexture(x, y, width, height, "namespace:textures/...png")`.
- Implement a typed texture object with the common z/visibility/color/opacity/anchor/rotation
  contract and codec/client rendering.
- Accept `ResourceLocation` textures only. Reject URLs, raw bytes, filesystem paths, item/block
  registry names and `..` traversal.
- Require `textures/` prefix and `.png` suffix; default namespace allowlist is `minecraft` and
  `fuzziperipherals`, extendable by config.
- Count textures against both `maxObjects` and a separate texture cap.

**W3a.4 Passive HUD**

- Add `setHudBackground(color, alpha)` and `setHudVisible(boolean)` host controls.
- Render the passive HUD while the keyboard is closed.
- Keep the capture overlay working above the passive layer.
- Restore/clear HUD state on detach, invalidation, dimension change, reconnect and capture close.

**W3a.5 Coverage and closeout**

- Unit tests: resolution auth/staleness/cache, message caps/lifecycle/snapshot, texture
  validation/codec/rendering data, passive HUD state, all new config caps.
- Game tests: real ComputerCraft computer receives resolution, messages and texture snapshots, and
  W2 keyboard/capture remains green.
- Manual: GUI scales 1/2/3/auto, message stacking, texture alignment, HUD restore after capture.
- Keep W0/W1/W2 green at **565 unit tests** and **1597/1597 game checks** or better.

**W3a caps**

| Config | Default | Purpose |
|---|---:|---|
| `glassesMaxMessages` | 16 | Maximum queued HUD messages |
| `glassesMaxMessageLength` | 128 | Maximum characters per message |
| `glassesMaxTextureObjects` | 32 | Maximum texture drawables per surface |
| `glassesMaxTexturePathLength` | 128 | Maximum ResourceLocation path length |
| `glassesMaxTextureSize` | 512 | Maximum texture draw width/height |
| `glassesMaxResolutionRepliesPerSecond` | 4 | Resolution reply rate limit |
| `glassesTextureNamespaces` | `minecraft,fuzziperipherals` | Allowed ResourceLocation namespaces |

W3a implementation evidence: **780 unit tests**, **1612/1612 game checks**. Resolution, host-level
messages, validated textures and passive HUD background/visibility are implemented. A real
ComputerCraft computer receives `glasses_resolution`, uses the message API and creates a texture
drawable. Manual W3a client validation is complete: resolution at Large/Small, messages, texture, passive HUD and capture-over-HUD all passed.

W3b adds interactive widgets behind its own config flag: buttons, text fields, focus, widget IDs and
widget events share the capture authorization and input limits. The flag is enabled by default and
can be disabled for packs or tests. It is required for glasses completion. The old
`openperipheral_bridge` block is dropped/superseded by the computer-bound host; OPA's external
terminal-id API is deferred indefinitely and is not a glasses PR dependency.

### W3b — Interactive widgets

W3b adds interactive buttons and single-line text fields on top of the W4a hierarchy, W3a
resolution/capture plumbing and the shared surface lifecycle. It is gated by its own config flag,
which defaults to **true** in production; packs and tests may disable it. `-Dfuzziperipherals.debug=true`
(the game-test harness) forces it on for test worlds. W3b is screen-space only; no W4b/3D work,
production bridge, Backhand dependency, OPA terminal API, item selector or item-hosted computer was
added.

**Config and caps**

| Config | Default | Purpose |
|---|---:|---|
| `glasses.widgets.widgetsEnabled` | `true` | Master flag for widget creation, focus control and input dispatch |
| `glassesMaxWidgets` | 32 | Maximum buttons + text fields per surface |
| `glassesMaxWidgetLabelLength` | 128 | Maximum button label code points |
| `glassesMaxWidgetTextLength` | 128 | Maximum text-field code points and input/state text payload |
| `glassesMaxWidgetInputsPerSecond` | 32 | Per-player per-second widget input rate limit |
| `glassesMaxWidgetInputBytes` | 1024 | Maximum UTF-8 bytes in one widget input/state payload |

Widgets also count against `glassesMaxObjects`, obey `glassesMaxId`/`glassesMaxComposedCoordinate`,
use the shared per-tick input limiter, and inherit group/frame/relative/rotation/anchor/opacity
behavior from the existing surface hierarchy.

**Surface and host API**

- Surface creation: `addButton(x, y, width, height, label[, background])`,
  `addButtonWithId(id, ...)`, `addTextField(x, y, width, height, text[, maxLength[, background]])`,
  `addTextFieldWithId(id, ...)`, plus group-scoped `group:addButton(...)` and
  `group:addTextField(...)`.
- Upserts preserve identity, userdata, children and the existing `disabled` state; a different
  object type on the same id raises a Lua error without mutating the surface. Auto ids share the
  explicit-id namespace. Removing/clearing a widget clears transient focus/active state through
  the surface removal listener.
- Button object: `setLabel`/`setText` (label), inherited `setColor` as background alias, plus
  `setPosition`, `setSize`, `setBackground`, `setDisabled`, and all common drawable setters
  (`setZ`, `setVisible`, `setOpacity`, `setAnchor`, `setRotation`, `setClickable`, `setUserdata`,
  `delete`). Its background is the entry color/opacity; labels are white and dimmed when disabled.
- Text-field object: `setText`, `setMaxLength`, plus the same shared widget/drawable methods.
  Text is validated for code points, UTF-8 byte cap, control characters and surrogate pairing.
- Host adapter helpers: `addButton(...)`, `addTextField(...)` on the global surface,
  `getWidgetFocus(player)` returning `{terminalId, surface, widgetId}` or nil,
  `setWidgetFocus(player, widgetId[, surface])`, and `clearWidgetFocus(player)`.
- Disabled widgets are skipped by both surface hit-testing and widget dispatch. Clicking an
  enabled text field emits click and focus transitions; `setWidgetFocus` validates user, surface,
  id, widget type and disabled state.

**Input and event contract**

Client capture (`GuiGlassesCapture`) keeps all W2 raw capture events and `doesGuiPauseGame() ==
false`. When widgets are enabled, left mouse down/up on the client snapshot viewport also sends
bounded C2S widget actions (`CLICK`, `RELEASE`, `FOCUS`, `TEXT`, `SUBMIT`, `BLUR`). Clicking a
text field sends `CLICK` plus `FOCUS`; clicking empty backdrop or a disabled/non-widget target
blurs the current focus. `keyTyped` appends printable non-control chars, backspaces one Unicode
code point, enters submit, respects field `maxLength` and the UTF-8 input byte cap, sends the
entire text string, and leaves Escape as close. No global key or mouse hooks exist. Focus/text/
active state is cleared on close, capture stop, terminal clear, detach, dimension change, logout
and disconnect.

Server dispatch requires an authorized wearer/terminal, host acceptance, active capture, the
config flag, rate limits and a valid focused target. Server-side authoritative field state is
updated with `TextFieldObject.setText` and broadcast as S2C `GlassesWidgetStateMessage`
(`FOCUS`, `BLUR`, `TEXT`, `ACTIVE`), which the client caches per terminal/surface/widget for
rendering. Exact script events (event argument `1` is the event name):

| Event | Arguments after event name |
| --- | --- |
| `glasses_widget_click` | `terminalGuid, playerName, playerUuid, widgetId, surface, widgetType, mouseX, mouseY, button` |
| `glasses_widget_focus` | `terminalGuid, playerName, playerUuid, widgetId, surface, widgetType` |
| `glasses_widget_blur` | `terminalGuid, playerName, playerUuid, widgetId, surface, widgetType` |
| `glasses_widget_text` | `terminalGuid, playerName, playerUuid, widgetId, surface, text` |
| `glasses_widget_submit` | `terminalGuid, playerName, playerUuid, widgetId, surface, text` |

`surface` is `"global"` or `"private"`; `widgetType` is `"button"` or `"text_field"`. `RELEASE`
clears active state without a script event. W2 capture events remain unchanged.

**Snapshot and client rendering**

The typed snapshot codec stays v2 for widget-free surfaces and uses v3 only when a surface
contains widgets; decode accepts v2/v3 and rejects widget objects in v2. Widget entries carry
geometry, disabled and text/maxLength fields while sharing z/visibility/color/opacity/anchors/
rotation/parentId. Client rendering resolves the visual state (disabled > focused > pressed/active
> hover > normal) and draws a textured 9-slice skin through the entry's geometry/anchor/rotation/
group/frame transform and inherited opacity. Labels are readable on dark chrome, focused text
fields show a cyan rim/caret, and empty unfocused fields show a local placeholder without changing
snapshot data. Flat colored rendering remains as the fallback when the atlas resource is missing.
Text-field state overrides come from `ClientGlassesWidgetState`. A local single-line editor tracks caret, selection and clipboard operations (Home/End, Left/Right, Shift selection, Ctrl+A/C/X/V, Delete/Backspace, mouse caret placement) and reports whole-text changes through the existing TEXT message. Tab/Shift+Tab traverses visible enabled widgets and Enter/Space activates a focused button through the ACTIVATE widget input action.

**Implementation evidence:** **1246 unit tests**, **2001/2001 game checks**. The dedicated-server
suite includes a real ComputerCraft computer using the fixed-computer `glasses` API with global,
group, frame and private surfaces, `WithId` updates/delete, `sync()`, authenticated capture start
and CLICK/FOCUS/TEXT/SUBMIT/BLUR input, exact event argument assertions, disabled/unauthorized/
wrong-terminal/config-off isolation, and shutdown cleanup. Manual W3b client validation is complete: widget rendering, focus/cursor, click/focus/text/submit/blur, disabled input, private/global/framed/rotated widgets, relative GUI scales, cleanup and config gate passed.

### W4a — Structural 2D hierarchy

W4a makes the flat W2/W3 surface composable without changing existing root-level objects. It is
limited to 2D screen-space; 3D/world-space remains W4b.

**Object model**

- Flat storage remains the source of truth: `GlassesObject` gains `parentId` (`0` = root).
- New `GroupObject` type:
  - `addGroup(x, y[, parentId])` — transform-only group.
  - `addFrame(x, y, width, height[, parentId])` — clipped group.
- A group owns an ordered child list; parent is fixed at creation (Plethora parity; no reparenting
  in W4a).
- Every existing drawable gets a `group:add*` sibling method so children are created with the
  group as parent.
- `group:getChildren()`, `group:clear()` (children only), and `object:delete()` are supported.
- Removing a group cascades through its descendants.
- `GlassesObjectEntry.parentId` is append-only; W2 flat objects remain parent `0`.
- Draw order is DFS over roots/children sorted by `(z, id)`. Group z orders its whole subtree;
  visibility and opacity inherit; group colour is ignored. Opacity inheritance covers text, item icons,
  fluid icons, boxes, gradients, textures and lines alike.
- Hit-testing replays that exact draw order and selects the **last painted** matching object, so a child
  `z` never lifts it above a later-painted root or sibling subtree. Deliberate W4a tie-break: equal-z flat
  objects resolve to the higher id (the later-painted one); W2 returned the first inserted object, which
  contradicted rendering.
- Cross-surface order is global first, private last. The client renderer and capture dispatch share
  `GlassesDrawOrder`, so a private drawable wins an overlapping hit against a global one.
- Groups may rotate. Clipped frames reject rotation in W4a because `glScissor` is axis-aligned. A clipped
  frame cannot be created (surface or codec) under a rotated ancestor, and rotating a group that contains a
  clipped frame is rejected, so an AABB scissor never disagrees with hit-testing.

**Coordinates**

- Object `x/y` are parent-local. Root space is the client framebuffer or the W4a virtual canvas.
- Anchors and rotation compose in the parent frame.
- `setRelativeMode(width, height)` enables a virtual canvas; `isRelativeMode()` returns
  `false` or `true, width, height`.
- When relative mode is enabled, root-level negative `x` anchors to the right edge
  (`width + x`) and negative `y` to the bottom (`height + y`). Group-local negatives remain literal
  offsets. `-0.0` is treated as zero.
- The client scales virtual coordinates to the actual GUI resolution. Component hit-testing
  converts the capture mouse position through the same scale and hierarchy.

**Codec**

- Bump the typed snapshot to v2. Decode accepts v2 only; heartbeat recovery handles mismatch.
- Add `parentId` per object and group body `(x, y, width, height, clip)`.
- Add optional relative-mode header `(width, height)`.
- Validate:
  - parent exists and precedes the child in the frame
  - no cycles
  - group depth and child caps
  - anchors in `0..2`, and finite line endpoints bounded by `glassesMaxComposedCoordinate`
  - finite bounds and coordinate bounds
  - relative dimensions within limits; a canvas must set both dimensions or neither
  - a clipped frame must not be rotated or nested under a rotated group
- A malformed snapshot is dropped; the next heartbeat replaces it.

**WithId / clearElement**

- `clearElement(id)` removes the object and descendants and returns whether anything was removed.
- `<add>WithId(id, ...)` is provided for the supported drawable constructors.
- Same id + same type updates in place, preserving identity, userdata and children.
- Same id + different type is a Lua error; the surface is unchanged. This is deliberately safer
  than AP's remove-and-append behavior.
- Explicit ids share the same namespace as automatic ids; rejected ids do not consume capacity.

**Caps**

| Config | Default | Purpose |
| --- | ---: | --- |
| `glassesMaxGroupDepth` | 8 | Maximum nesting depth |
| `glassesMaxGroups` | 64 | Maximum group objects per surface |
| `glassesMaxChildrenPerGroup` | 64 | Maximum direct children |
| `glassesMaxId` | 1048576 | Maximum explicit/automatic id |
| `glassesMaxRelativeDimension` | 4096 | Maximum virtual canvas width/height |
| `glassesMaxComposedCoordinate` | 32768 | Maximum composed coordinate |

All groups and children also count against `glassesMaxObjects`.

**Implementation evidence:** **915 unit tests**, **1689/1689 game checks**. Hierarchy, codec v2, relative coordinates, edge anchors, `WithId` and `clearElement` are implemented. Manual W4a client validation is complete; the latest hierarchy and relative screenshots confirm the corrected layout.

**Milestones**

- **W4a.1 — hierarchy:** group/frame objects, fixed parents, child creation, cascade deletion,
  codec v2, DFS renderer/hit-testing, depth/cycle/child caps, tests.
- **W4a.2 — coordinates:** relative/virtual mode, negative root edge anchors, resolution-aware
  scaling/hit conversion, tests.
- **W4a.3 — ID convenience:** `<add>WithId`, in-place update semantics, `clearElement`, tests.

W4a.2 notation used by the implementation:

- `setRelativeMode(width, height)` enables the canvas. `setRelativeMode(nil, nil)`, `setRelativeMode()` and
  `setRelativeMode(0, 0)` disable it. Any other pair must be two positive integers no larger than
  `glassesMaxRelativeDimension`; anything else raises `LuaException` and leaves the canvas untouched.
- `isRelativeMode()` returns a single `false`, or `true, width, height`.
- Root anchors resolve in the codec
  snapshot client-side (`GlassesCoordinates.resolveRootEntry`) and in server hit-testing
  (`findHit(x, y, actualWidth, actualHeight)`), so the wire format keeps authored coordinates.
- Capture hit-testing converts through `GlassesResolutionCache`; an unknown resolution
  (`findHit(x, y)`) keeps the virtual interpretation, so flat surfaces and unresolved terminals behave as before.
- Groups and frames share the `GROUP` object type, so an explicit-id upsert may switch a group to a frame
  (or back); a rotated group cannot become a clipped frame because the codec rejects rotated clips.

W4a implementation evidence: **834 unit tests**, **1624/1624 game checks**. Groups, frames, relative mode,
negative root anchors, resolution-aware hit conversion, `<add>WithId` upserts and `clearElement` are
implemented; real-client visual validation of relative scaling at GUI scale auto/1/2/3 is still manual.

**Out of scope**

- 3D/world-space, `RenderWorldLastEvent`, frame-in-frame 3D, interpolation
- reparenting or moving objects between groups
- W3b buttons/text fields/focus
- production computer-bound host (W5)
- separate AR/smart-helmet item

**Exit criteria**

- A Lua script can build a nested group tree, position children relative to parents, clip a frame,
  clear a child/group, and synchronize/restore it on the client.
- Relative coordinates and negative edge anchors behave consistently at GUI scale auto/1/2/3.
- Hit-testing matches visual transforms and never selects outside a clipped frame.
- Existing flat W2/W3 scripts remain valid.
- W0/W1/W2/W3a remain green at **780 unit tests** and **1612/1612 game checks** or better.

### W4b — World-space objects, interpolation and rendering

W4b adds a config-gated world-space layer on the existing glasses surface/snapshot/host lifecycle. It
is enabled by default and can be disabled for packs or tests. It does not add a separate AR item, a
second host, world input or an offscreen FBO. World objects use their own type namespace (19..24),
their own methods and their own snapshot section; they never participate in 2D hit-testing, widget
dispatch, component events or the 2D object/method model.

**Config and caps**

`glasses.world.worldEnabled` (config key `B:worldEnabled`) defaults to **true** in production; world
creation is rejected with a Lua error and no surface mutation while it is disabled.
`-Dfuzziperipherals.debug=true` forces it on for the game-test harness only.

| Config | Default | Purpose |
|---|---:|---|
| `glasses.world.worldEnabled` (`B:worldEnabled`) | `true` | Master flag for world-space object creation and client world rendering |
| `glassesMaxWorldObjects` | 64 | Maximum world objects (roots, anchors, groups, drawables) per surface |
| `glassesMaxWorldDepth` | 4 | Maximum world hierarchy depth, counting a root or anchor as level 1 |
| `glassesMaxWorldExtent` | 256 | Maximum local coordinate, endpoint, drawable size or scale in blocks |
| `glassesMaxWorldFrameSize` | 512 | Maximum world frame width/height in pixels |
| `glassesWorldMaxRange` | 128 | Maximum render range in blocks; `<= 0` disables range limiting |
| `glassesWorldFade` | 16 | Fade distance in blocks inside the maximum range |
| `glassesWorldDefaultInterpolationTicks` | 2 | Default per-object interpolation window |
| `glassesMaxWorldInterpolationTicks` | 20 | Maximum accepted interpolation window |

World objects also share `glassesMaxObjects`, `glassesMaxId`, `glassesMaxChildrenPerGroup` and the
content caps (`glassesMaxTextLength`, texture validation/namespace/size/path caps) with 2D objects.

**Surface and object API**

- `surface.addWorldRoot(x, y, z[, color])` / `addWorldRootWithId(id, x, y, z[, color])`: wearer-relative
  root; child positions are eye/head-relative local offsets.
- `surface.addWorldAnchor(x, y, z, dimension[, color])` /
  `addWorldAnchorWithId(id, x, y, z, dimension[, color])`: absolute world position bound to dimension
  `-128..127` (vanilla Overworld 0, Nether -1, End 1); children are anchor-local.
- World containers (`WorldRoot`, `WorldAnchor`, `WorldGroup`) expose `addGroup`, `addBox`, `addLine`,
  `addFrame` and matching `*WithId` constructors; `getChildren`, `clear`, `delete` work on every world
  object.
- `WorldBox`: `setSize(width, height, depth)`; non-negative extents, width/height/depth in blocks.
- `WorldLine`: `setStart`, `setEnd`, `setThickness`; endpoints local to the parent, thickness in blocks.
- `WorldFrame`: `setSize(widthPx, heightPx)`, `setTexture` (same validated ResourceLocation rules as
  2D textures), `setText`, `setTextColor`, `setBillboardMode` (`0` fixed, `1` camera billboard), plus
  `setScale` as blocks-per-pixel.
- Common world setters/properties: `getId`, `setPosition`, `setZ`, `setVisible`, `setColor`,
  `setBackground`, `setTextColor`, `setOpacity`, `setAnchor(horizontal, vertical, depth)`,
  `setRotation(yaw, pitch, roll)`, `setScale`, `setDepthTest`, `setInterpolation`, `setThickness`,
  `setTexture`, `setText`, `setBillboardMode`. Validation rejects non-finite values, negative sizes,
  invalid anchors/opacity/interpolation, invalid dimensions/billboard modes, oversized frames and
  type/id conflicts without mutating the surface.
- `*WithId` upserts keep identity and children for the same type; a different type on the same id is a
  Lua error. Explicit and automatic ids share one namespace across 2D and world objects.
- `remove(id)` / `clearElement(id)` cascade through world descendants; `clear()` removes both 2D and
  world objects; `getAllIds()` includes world ids; `getWorldById(id)` returns world objects only.

**Codec and client rendering**

- Typed snapshot codec bumps to **v4**. v2 (plain) and v3 (widgets) surfaces are unchanged; v4 is
  emitted when any world object is present and carries both the 2D/widget section and the world
  section. Decode accepts v2/v3/v4 with strict world validation: shared/global ids, parent ordering,
  depth/child/object/world caps, finite values, anchors, dimensions, texture ids and frame text.
  Malformed snapshots are dropped; heartbeats replace them.
- `ClientGlassesWorldState` stores per terminal+surface world snapshots, interpolates position,
  line endpoints, yaw/pitch/roll shortest arc, scale, opacity and colors, snaps discrete fields, and
  clears on clear packet, teardown, disconnect, terminal/dimension change, TTL expiry or config off.
- `GlassesWorldRenderPlanner` is a pure planner: wearer root uses the player's eye/head basis;
  anchors gate by dimension; hierarchy composes transforms/scale; frames support fixed orientation or
  camera billboard; range/fade culls and scales alpha; opaque, translucent (far-to-near) and
  depth-disabled batches sort deterministically with global before private.
- `GlassesWorldRenderer` draws boxes, lines and frames (textured/text) during `RenderWorldLastEvent`
  with camera-relative double subtraction, restored GL state, depth-test/opacity handling and no FBO.
  World objects have no input/hit-test path; widget events and component events remain 2D-only.
- Host `sync()` uses the existing global/private snapshot path, so both surfaces carry world entries
  when present. Detach unregisters the live terminal for client clear while retaining server surface
  state for reattach; rebind and host shutdown/deactivate reset world state.

**Implementation evidence:** **1398 unit tests**, **2110/2110 game checks**. Dedicated-server coverage
includes gate-off rejection of every world creation path, real ComputerCraft computer coverage of
roots/anchors/groups/boxes/lines/frames with `WithId` updates, anchors/rotation/scale/opacity/depthTest,
validation errors, caps, remove/clear/cascade, v4 encode/decode for global/private/widget surfaces,
host sync, 2D hit/widget/component isolation, detach/reattach/rebind/shutdown cleanup and client world
state clearing. W0-W5c, W3b and W4a remain green. Manual W4b validation is complete in
[`MANUAL-TESTING.md`](MANUAL-TESTING.md).

**Client UI polish (W3b/W4b)**

The client presentation now uses one bundled 128x128 RGBA atlas,
`assets/fuzziperipherals/textures/gui/glasses_ui.png`, with 16px cells and 4px 9-slice margins:

- **W3b widgets:** beveled dark-slate buttons and recessed text fields have normal, hover, pressed,
  focused and disabled cells; a derived accent wash/bar respects the authored colour, focused
  buttons get a cyan focus ring, focused text fields get a caret, empty unfocused fields show a local
  placeholder, and labels/disabled states remain readable. The client resolves hover and local
  pressed state from the same router used for clicks; no snapshot, codec or Lua API field changed.
- **Capture screen:** a compact 12px header keeps widgets at y=12 and bottom-left messages visible.
  It provides an accent mark, glasses glyph, localized title, LIVE/EDIT status dot, contextual input
  hint and a textured `Esc: Close` button. Widget hits retain priority beneath the header; closing by
  the button mirrors Escape and raw W2 capture events and widget input routing remain unchanged.
- **W4b frames:** solid frames gain a neutral 9-slice panel, top sheen and highlight/shadow border;
  textured frames keep their authored texture and gain only border/text-backing overlays. Centered
  text gets a contrast-aware rounded backing, and overlays use depth-mask-off/polygon-offset
  rendering inside the existing frame batch so opaque depth writes, translucent sorting,
  depth-disabled frames, billboards, anchors and interpolation are preserved. Boxes, lines, planner
  geometry/batches and codec versions are untouched.
- **Fallback/tests:** missing atlas resources fall back to the previous flat widget rendering; style
  geometry and colour helpers are pure/headless-testable. Unit coverage validates atlas pixels and
  gutters, 9-slice geometry/UVs, widget state precedence, capture layout and W4b part ordering/mapping;
  the dedicated-server suite checks the atlas is bundled. Manual client validation is complete in
  [`MANUAL-TESTING.md`](MANUAL-TESTING.md) (resource-pack removal of the bundled atlas is an optional deployment variant; the bundled atlas and flat fallback paths are covered).

### W5 — Computer-bound host

W5 replaces the debug host in the release path. The debug host remains a hidden development/test
fixture. No production bridge and no item-hosted glasses computer are introduced.

**Confirmed technical direction**

- CC-Legacy already supports `LuaEnvironment.instance.registerAPI(ILuaAPIFactory)` and
  `ILuaAPI`; no upstream CC-Legacy change is required for W5a.
- Inject one `glasses` global API per computer through an `ILuaAPIFactory`.
- Reuse `GlassesHostAdapter` through an adapter-backed Lua API object; do not duplicate the
  surface/message/HUD methods.
- Host state is keyed by the ComputerCraft **computer ID**, not by a block position or item-stack
  identity.
- `DisplayHost` remains the boundary; `ComputerGlassesHost` owns the surface, message/HUD state,
  users, snapshot/input dispatch and lifecycle.
- The debug host remains available only when explicitly enabled for development/tests.

**W5a — fixed-Computer foundation**

- Add a computer-bound `ComputerGlassesHost` with the same surface/message/HUD behavior as the
  debug host.
- Add a per-computer `glasses` API via a `GlassesComputerApiFactory`.
- Bind glasses to a fixed Computer by right-clicking the Computer with the glasses item; store the
  computer ID and terminal ID in the glasses item.
- On computer API startup, resolve the bound wearer/host and register the terminal host.
- On API shutdown, computer off, chunk unload, wearer detach or binding replacement, deregister and
  clear host/session state safely.
- Expose the existing host methods (`sync`, `getGuid`, `getUsers`, surfaces, resolution, messages,
  HUD and capture control) through the per-computer API.
- Keep range disabled by default for fixed Computers; availability follows chunk/computer lifecycle.

**W5a implementation evidence:** **1054 unit tests**, **1793/1793 game checks**. The reusable
`GlassesHostState` now owns the shared surface/private/message/HUD behavior for both
`TileGlassesDebugHost` and the new `ComputerGlassesHost`; the debug host keeps its existing
behavior. `GlassesComputerApiFactory` registers a per-computer `glasses` global whose methods are
the existing `GlassesHostAdapter` reached through `AdapterRegistry.peripheralFor` (no duplicated
host methods). Fixed-Computer binding stores the computer id next to the terminal id in the item
NBT, requires sneaking to replace a different binding, and clears without destroying the terminal.
Hosts resolve by the online wearer plus bound computer id, register under the terminal id only
while a session is live, and unregister/clear on API shutdown, computer off, chunk unload, wearer
detach, dimension change, binding replacement and duplicate/stale ids. The game suite runs a real
Computer using surface, message, HUD and capture/input calls and verifies shutdown cleanup with no
debug host block placed. Manual client rendering checks are recorded in [`MANUAL-TESTING.md`](MANUAL-TESTING.md).

**W5b — Pocket Computer and ownership**

- Pocket binding is the explicit `glasses.bind()` / `glasses.unbind()` / `glasses.isBound()` call
  surface. No command, GUI or right-click flow is added for W5b; the Lua calls are the pairing path.
- The holder is resolved by scanning online players' main inventories for
  `ItemPocketComputer` stacks whose `getComputerID(stack)` equals `IComputerAccess.getID()`. The
  host never keys by item-stack identity. Two matching stacks, in one inventory or split across
  players, are treated as a creative copy and rejected as ambiguous.
- `bind()` targets the holder's worn glasses first, otherwise the lowest main-inventory slot with
  a glasses stack. It replaces an existing computer binding only because the caller explicitly
  asked; the terminal id is preserved. `unbind()` clears this computer's binding from every
  glasses stack the holder wears or carries and preserves every terminal id.
- Keep the normal Pocket Computer terminal as the programming path; the wireless keyboard remains
  a glasses display-input device, not a replacement terminal.
- No Pocket Computer range check and no fixed-Computer `maxRange` work is part of W5b.

**Binding and ownership rules**

- A glasses item has one terminal ID and at most one bound computer ID.
- Binding replaces the previous computer binding only with explicit action.
- A computer may own one active glasses terminal at a time.
- The wearer must be online and wearing the item for host users/snapshots/input.
- A stale computer ID must not retain surface state after the computer is unavailable.
- The debug host must not be registered in the release path by default.

**Caps and config**

- Reuse all surface/message/HUD/capture caps.
- Add `glassesFixedHostMaxRange` only if needed; default disabled.
- No new unbounded static maps; bindings resolve from the online wearer/bound computer and clear
  with lifecycle events.

**Exit criteria**

- A real Computer receives a `glasses` API, can create/mutate/sync surfaces and receive
  glasses input events without the debug host.
- Right-click binding a fixed Computer works and can be replaced/cleared.
- Computer shutdown/chunk unload/wearer detach clears host state and the overlay.
- The debug host remains test-only and does not become the release host.
- W0-W5a remain green at **1129 unit tests** and **1873/1873 game checks** or better.
- W5b Pocket Computer UX and lifecycle are documented and either implemented or explicitly
  deferred with a concrete follow-up.

W5a implementation evidence: **1054 unit tests**, **1793/1793 game checks**. The per-computer
`glasses` API, reusable host state, fixed-Computer binding, lifecycle cleanup and debug-host
separation are implemented. Manual W5a validation is complete: fixed-Computer binding, live API, restart, wearer reattach, dimension change, loaded-chunk computer, break cleanup, rebinding and debug-host absence passed.

### W5b — Pocket Computer binding and ownership

W5b adds the Pocket Computer as a first-class glasses host. The normal Pocket Computer terminal
remains the programming/start-stop path; the wireless keyboard remains a glasses display-input
device and does not replace the pocket terminal.

**Binding API**

- Add `glasses.bind()`, `glasses.unbind()` and `glasses.isBound()` to the per-computer API when
  the computer is a Pocket Computer.
- Resolve the player holding the Pocket Computer by computer ID against online player inventories;
  do not key by item-stack identity.
- Bind the player's worn glasses, or a carried glasses item when no worn one exists.
- Store the Pocket Computer's computer ID plus the glasses terminal ID.
- `bind()` replaces an existing computer binding only through the explicit call; `unbind()`
  preserves the terminal identity.
- The normal Pocket Computer GUI remains the path for editing and starting/stopping programs.

**Lifecycle**

- Pocket Computer dropped, stored in a chest, destroyed, turned off, copied, or transferred:
  - host becomes unavailable
  - client clear is sent
  - stale surfaces/messages/HUD/input are not served
  - a returning/bound computer reattaches and resynchronizes
- Copied glasses/Pocket Computers must not duplicate access to a terminal; W5a host authorization
  and duplicate-terminal takeover rules apply.
- Ownership transfer must be explicit; no silent reassignment from a copied item.
- No artificial Pocket Computer range check.

**Held binding and Backhand (optional)**

- `content.binding.BindableItem` is the generic item contract for block and held-item binding. `HeldHands` resolves main and offhand stacks through the direct Backhand API in `BackhandAccess`/`BackhandHands`, which are isolated and loaded only when Backhand is present; there is no reflection. `HeldBindings` dispatches block and held pairing interactions, and `HeldBindingEvents` handles server right-click events. Future keyboard or neural-interface items can implement `BindableItem` and call `HeldBindings.registerBindable`.
- Sneak-right-click with glasses in either hand pairs them with a Pocket Computer in the other hand; wearing glasses and sneaking right-clicking a held Pocket Computer binds the worn glasses. Pairing goes through `GlassesBindingService.bindStack`, preserves the terminal id, validates Pocket holder ownership/copies and uses the same chat feedback path as block binding.
- Block binding with glasses in either hand is routed through the same abstraction (active hand first, then the offhand). Backhand is a `devOnlyNonPublishable` compile/runtime development dependency using its API directly (current 1.9.0 dev artifact), not a published dependency and not reflection; without Backhand at runtime only the vanilla main hand is available.
- The wireless keyboard remains dynamically linked to the worn glasses (`glasses.widgets.widgetsEnabled`); a keyboard-specific binding model remains deferred until direct-computer mode is designed.
- No debug command is planned as the Pocket binding path.

**Testing**

- Unit: player/computer resolution, bind/unbind/replace, NBT, copy/drop/stored/destroyed/off
  lifecycle, host reattach, duplicate/copy authorization, worn-versus-carried selection,
  non-pocket rejection and the API method surface.
- Game: real Pocket Computer using `glasses.bind()`, surface, restart/off, drop/store, rebind,
  copied-holder rejection and cleanup.
- Manual: pocket GUI programming, bind/unbind, drop/store/destroy/off, copied item collision,
  keyboard capture only, and no Backhand required.

W5b implementation evidence: **1156 unit tests**, **1950/1950 game checks**. Pocket bind/unbind/isBound, holder resolution, ownership/copy/drop/stored/destroyed/off cleanup, reattach and the bound-computer tooltip are implemented. Manual W5b validation is complete.

**W5c — Optional Turtle binding**

Turtle binding adds Turtles as a third computer-host form. Turtles already expose the per-computer
`glasses` API and are `TileComputerBase` subclasses, so W5c reuses `ComputerGlassesHost` rather than
adding a new host type.

- Allow right-click binding to a `TileTurtle` through the shared fixed-computer binding service.
- Preserve the Turtle's computer ID and the glasses terminal ID; normal Turtle placement and the
  normal Turtle terminal remain the programming path.
- Keep one active host per computer ID. Duplicate copied Turtle items with the same computer ID
  use the W5a last-registered-host takeover rule; the old host must clear its terminal and client.
- Exercise movement/teleport, chunk unload/reload, break/drop/re-place, Turtle death/removal,
  repeated binding and copied Turtle/glasses items.
- Do not add a new Turtle item, range check, world-space tracking or production bridge.
- Backhand sneak-right-click remains an optional stretch convenience and is not required.
- W5b remains the Pocket Computer host; W5c must not regress it.

Exit criteria:

- Right-click Turtle binding works with a clear chat message.
- The Turtle's `glasses` API and glasses surface/input lifecycle work while the Turtle is loaded.
- Movement/teleport does not duplicate or lose the host; chunk unload/reload and break/re-place
  clear and reattach correctly.
- Copied Turtle/glasses IDs cannot create duplicate terminal access; stale hosts clear.
- W0-W5b remain green at **1156 unit tests** and **1950/1950 game checks** or better.
- W5c manual validation covers binding, surface, movement, chunk unload, break/re-place, rebinding,
  copied IDs and no Backhand requirement.

W5c implementation evidence: **1156 unit tests**, **1950/1950 game checks**. Turtle right-click binding, shared host/API, teleport, chunk unload/reload, break/drop/re-place, duplicate takeover and copied-glasses denial are implemented. Manual W5c validation is complete: binding, surface, movement/teleport, chunk unload/reload, labeled break/re-place, rebinding, copied IDs and Backhand independence passed.

W5c implementation evidence: **1156 unit tests**, **1950/1950 game checks**. `ItemGlasses.onItemUse`
now binds a `TileTurtle` through the shared `TileComputerBase` path with the fixed-Computer rules
(unbound bind, same-id no-op, sneak to replace, invalid-id no mutation, terminal preservation,
debug-terminal replacement and right-click never clearing). Turtles reuse `ComputerGlassesHost` and
the existing per-computer `GlassesComputerApiFactory`; unit coverage includes Turtle binding/NBT,
replacement/no-op/invalid/persisted ids, duplicate-host last-registered takeover with client clear,
copied-glasses authorization and stale-host reclaim denial. Real game coverage uses a real Turtle
with computer id 32 for right-click binding, surface/messages/HUD/capture, `TurtleBrain.teleportTo`
host identity, chunk unload/reload, break/drop/re-place, duplicate labeled Turtle takeover, copied
glasses denial and shutdown cleanup. Manual W5c validation is complete; no Backhand, W3b/W4b,
production bridge, OpenModsLib, smart-helmet, kinetic, nano or item-hosted computer work was added.

**Held-binding implementation evidence:** **1398 unit tests**, **2110/2110 game checks**. `BindableItem`,
`HeldHands`, `HeldBindings` and `HeldBindingEvents` add main/offhand block binding and held/worn Pocket Computer
pairing without a hard Backhand dependency. Server game checks cover real Backhand offhand resolution, both-hand
pairing, worn-glasses pairing and a real Computer block binding through the event dispatcher; unit checks cover the
hand abstraction, client consume prediction, shared binding-service validation, copies/ambiguous holders, event
cancellation semantics and bindable registration/pairing edge cases. Manual client validation is complete in
[`MANUAL-TESTING.md`](MANUAL-TESTING.md).

## 6. Decisions and remaining questions

### 6.1 Resolved

- **W0 caps (question 6): accepted and configurable.** The defaults in §7.1 are the starting
  values. They must be enforced from W0; the numbers may be tuned after benchmarking. There is no
  unlimited path.
- **Surface persistence (question 7): ephemeral first.** The object tree is not persisted. Scripts
  redraw on attach/restart. The codec will have a version field so opt-in persistence can be added
  later. A future roadmap task covers persistence; see `ROADMAP.md` 6.10.
- **AP AR method compatibility (question 8): selective adoption, no AP item/API.** AP's historical
  “AR” was a flat HUD canvas, not world-space AR. The useful parts are layout conveniences, not a
  separate goggles/controller product.

#### AP AR methods assessment

| AP method/idea | Useful? | Decision |
|---|---|---|
| `isRelativeMode` / `setRelativeMode(w, h)` | Yes | Add as native glasses surface convenience |
| Negative coordinates anchor to right/bottom | Yes | Adopt in the coordinate model |
| `<draw>WithId(...)` replacement | Yes | Add native id-based replace/upsert convenience |
| `clearElement(id)` | Yes | Add native object removal by id |
| `drawCenteredString` / `drawRightboundString` | Some | OPA anchors already cover most; add helpers only if cheap |
| `drawCircle` / `fillCircle` | Some | Optional extra primitives later; not W0 |
| `clear()` | Yes | Already part of the OPA-shaped container |
| `drawItemIcon` | Some | OPA already has item icons |
| `horizontalLine` / `verticalLine` / `fill` / `fillGradient` | Some | OPA already has line/box/gradient primitives |
| `getPlayerRotationY/Z` | No | Historical stubs; do not add |
| Separate controller + goggles item | No | One glasses item only |
| Flat action list as the sole model | No | OPA object model is richer |
| Full-canvas block-entity sync / per-tick request | No | Use targeted snapshots/deltas |
| AP API compatibility | No | Native glasses API only |

The AP “AR” features are therefore **HUD layout conveniences**, not a reason to add an AR item.
Actual world-space/3D AR is a Plethora-derived optional mode on the glasses, not an AP port.

- **One glasses item:** confirmed. No smart helmet, AR goggles or other display items.
- **Keyboard:** OPA capture only for now; Plethora direct-computer mode deferred.
- **OpenModsLib:** avoid; no dependency or class transformation.
- **Kinetic augment and nano bots:** deferred; separate entity-control track.
- **Release host:** computer-bound, Pocket Computer first, fixed Computer fallback; no production
  bridge. W0 uses a hidden debug bridge only.
- **Baubles:** build the slot abstraction in W0; helmet first, Baubles later.

### 6.2 Remaining

1. **Pocket Computer pairing UX.** How does the player bind glasses to a Pocket Computer?
   Right-click a held Pocket Computer? A pairing GUI? A command? This is not as obvious as
   right-clicking a block.
2. **Pocket Computer terminal path.** Does the keyboard open the pocket terminal, or does the player
   use the normal Pocket Computer GUI to start programs? The glasses are a display/input surface,
   not a replacement terminal.
3. **CC injection path.** Prefer a small upstream
   `ComputerCraftAPI.registerAPIFactory(ILuaAPIFactory)` addition in CC-Legacy. Confirm whether we
   add it to the fork and bump the minimum CC version, or use a contained internal hook.
4. **Fixed Computer range policy.** A Pocket Computer is always with the player; a fixed Computer
   can be global or range-limited. Decide the default and config.
5. **Binding ownership/lifecycle.** What happens when the Pocket Computer is dropped, stored,
   destroyed, copied, or turned off. Who may control the glasses if a computer changes hands?
6. **W0 acceptance criteria.** Confirm the first slice: hidden debug bridge, one glasses item, one
   text object, chunked snapshot, overlay renderer, cleanup, packet test and game test.
4. **OPA compatibility level.** Resolved: OPA-shaped and script-friendly, not strict compatibility;
   do not reproduce OpenModsLib behavior.
5. **Baubles timing.** Resolved: build the slot abstraction in W0; helmet first, Baubles later.
6. **W0 acceptance criteria.** Confirmed: hidden debug host, one glasses item, one text object,
   chunked snapshot, overlay renderer, cleanup, packet test and game test; **no keyboard**.

AP relative/id convenience methods are planned for W4, not W0.

## 7. W0 caps and persistence

These defaults are accepted and configurable. They are enforced from W0; values can be tuned
after benchmarking.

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

Decision: **ephemeral for W0/W1/W2**. Emit attach/detach events and require scripts to redraw.
Design the serialization with a version field now so optional persistence can be added later
without changing the object identity/protocol shape. Do not persist arbitrary Lua user data or
object trees by default.

Future task (tracked as `ROADMAP.md` 6.10): add opt-in sticky/persistent objects after the
ephemeral surface is stable. Do not make the whole object tree persistent by default.

## 8. Tracking

- Design/contract: [`TERMINAL-GLASSES-ANALYSIS.md`](TERMINAL-GLASSES-ANALYSIS.md)
- Consolidated spike and options: [`WEARABLES-SPIKE.md`](WEARABLES-SPIKE.md)
- Source reports: [`spikes/wearables/README.md`](spikes/wearables/README.md)
- Phase status: [`ROADMAP.md`](ROADMAP.md) Phase 6
- Feature decisions: [`FEATURE-MATRIX.md`](FEATURE-MATRIX.md) sections G/J

## 9. Deferred and stretch work

These items are intentionally outside the glasses completion scope. They are preserved here so later
follow-up work has a clear starting point and does not get confused with missing release requirements.

### 9.1 Keyboard and input leftovers

| Item | Difficulty | Recommendation |
|---|---|---|
| **Plethora-style direct-computer terminal mode** | **High** | **Deferred optional stretch.** The wireless keyboard remains OPA glasses capture only. Direct mode would be a second binding mode of the same item, not a new item: bind to a fixed Computer/Turtle/neural host, open a remote CC terminal, and send `key`/`char`/`key_up` events directly to that computer. It needs keyboard-specific binding, terminal focus/session ownership, range and rate policy, capture conflict handling, and a clear security model. Only revisit if packs explicitly ask for remote ComputerCraft terminal control; the Pocket Computer remains the supported programming path. |
| **OPA chat routing (`glasses_chat_command` / `glasses_chat_message`)** | **Medium** | **Do not add global chat sniffing by default.** HUD visibility controls are already implemented; only transparent chat interception/forwarding is deferred. CC-Legacy already provides the `chatbox` peripheral and pocket/turtle upgrades, whose `chat`/`command`/`death` events can be handled by a script on the linked computer and shown on glasses through `glasses.addMessage(...)` and `glasses.sync()`. That script-level route cannot cancel messages or reproduce `$$` interception automatically, so if true OPA chat routing is ever required, implement it as an explicit opt-in per-host policy with rate limits and spoofing review rather than default server chat interception. |

### 9.2 W4b world-space stretch items

W4b is complete for its declared scope: roots, anchors, groups, boxes, lines, textured/text frames,
transforms, range/fade, sorting, interpolation and the v4 snapshot pipeline. The following are
full-Plethora parity or separate subsystems, not release blockers.

| Item | Difficulty | Recommendation |
|---|---|---|
| **FBO/frame-local 2D child panels or nested frame content** | **High** | **Skip.** Use the 2D capture surface for rich panels instead. This needs offscreen render targets or equivalent clipping/coordinate replay, nested clipping, resize/GL-state/resource cleanup, and snapshot/client model support. |
| **World-space item sprites** | **Medium** for billboard icons; **High** for true item/block models | **Optional stretch only.** A billboard item-icon object needs a new world type, codec bump, Lua API/validation and tests; real 3D item models add substantially more renderer work. Not needed for core AR display. |
| **World-space input, raycast, hit-testing and clickable objects** | **High** | **Leave out.** This is a separate gameplay/security subsystem: world-space raycast and hit-testing, occlusion/order rules, new events, ownership/auth/rate limits, and conflict handling with normal block attack/use. |
| **World-space widgets and focus** | **High** | **Defer with world input.** It depends on world-space hit-testing and focus ownership, plus text editing and widget rendering in world/frame space. |
| **World fade-out on object removal; fade-in for new objects** | **Small-Medium** | **Recommended optional polish.** Add client removal tombstones, short-lived last-known entries, fade timers and planner opacity scaling without changing the Lua or codec contract. Low architectural risk. |
| **Geometry size/text/texture changes snapping** | **Medium** | **Skip.** Position, rotation, scale, opacity and color interpolation cover useful motion. Continuous size interpolation is possible, but text/texture morphing needs crossfades or delayed swaps for little gain. |
| **Frustum/AABB occlusion culling and per-vertex fade** | **Small-Medium** | **Skip.** Caps of 64 world objects per surface and 128-block render range make culling value low; AABB occlusion is error-prone with translucency, and per-vertex fade is marginal visual polish. |
| **OptiFine/ShadersMod compatibility validation** | **External matrix** | **Do not block release.** Treat compatibility as best-effort until a concrete rendering issue is reported; validation requires testing against specific external versions and GL-state/depth behavior. |
| **Dedicated 10 Hz world dirty-flush instead of `sync()`/heartbeat** | **Medium** | **Optional follow-up.** Useful for real-time world animation, but it changes the explicit `sync()` contract and adds scheduled network/CPU load. Prefer an opt-in, rate-limited dirty flush if pack demand appears. |
