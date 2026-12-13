# Manual Testing — Current Validation Queue

> **Living file.** This contains only checks that the automated suite cannot prove on its own.
> Record completed evidence in the relevant status/commit, then clear this file for the next queue.

Current validation queue: **W3a passive glasses HUD**.

Automated baseline: `./gradlew check`, `./gradlew gameTestServer` — **643 unit tests**, **1612/1612 game checks**

## W0 glasses

The block, adapter, item binding, NBT and snapshot codec are covered by unit/game tests. The overlay
itself needs a client.

- [x] Set `glasses.debugHost = true` (or launch with `-Dfuzziperipherals.debug=true`), place the hidden glasses debug host, and right-click it while holding the glasses item.
- [x] On the host computer, run a script that calls `addText`, changes the text, and then `sync()`; confirm the text appears on the client overlay.
- [x] Change the text position/color/visibility and `sync()` again; confirm the update appears.
- [x] Remove the text with `delete()`/`clear()` and `sync()`; confirm it disappears.
- [x] Disconnect and reconnect; confirm the overlay clears and resyncs.
- [x] Remove the glasses while the host is loaded; confirm the overlay clears.
- [x] Break or unload the debug host; confirm the overlay clears instead of showing stale text.
- [x] Change dimension with the glasses equipped; confirm the overlay clears and resyncs after the host heartbeat.

The CoFH RF, IC2 EU, vanilla note-block and teleporter checks were validated in-game and removed from this queue. The vanilla adapter batch and Shears/XP upgrades are covered by unit and real-block game tests; no manual validation is required.

## W1 glasses typed surfaces

W0 and W1 are validated in-game. W1 result files on computer 29: global IDS=4, private IDS=2, and detach/attach events fired with the matching terminal/player/UUID.

- [x] Place the debug host, bind/equip glasses, and connect a computer.
- [x] Run `getGlobalSurface()` and confirm the returned surface exposes `addText`, `addBox`, `addLine`, `addItemIcon`, `getById`, `getAllIds` and `clear`.
- [x] Add a text, box, line and item icon to the global surface; set z, visibility, color, opacity and anchors; `sync()` and confirm all four render in the expected order and placement.
- [x] Run `getPrivateSurface("<your name>")` and add private objects. If you use `setAnchor(1, 1)`, the text is centered around its x/y; use `x = 100` (or anchor `0, 0`) so it is not clipped at the left edge. Confirm private objects render for you and that another linked player does not receive them.
- [x] Remove objects by id and `clear()`; confirm only the intended surface clears.
- [x] Start an event listener before unequipping, then confirm `glasses_attach`/`glasses_detach` fire when the wearer becomes linked/unlinked. The session reset test now guards against server startup dropping the live host registry.
- [x] Repeat the W0 disconnect, terminal removal, host invalidation and dimension cleanup checks with typed objects present.

## W2 glasses drawables and capture

Computer 29 scripts: `w2_drawables`, `w2_capture`, `w2_control`. Results are written to `w2_drawables_result`, `w2_capture_result`, `w2_control_result`.

- [x] Add gradient box, triangle, quad, polygon, line strip and fluid icon to the global surface; confirm each renders with the expected color/gradient and z-order.
- [x] Set rotation and clickable on text/box/shape objects; confirm rotation is visual and mouse hit-testing follows the rotated bounds.
- [x] Set `userdata` on an object and confirm it never appears on the client.
- [x] Bind/equip the glasses and right-click with the wireless keyboard; confirm the capture screen opens.
- [x] Confirm key down/up, mouse down/up, wheel and drag events reach the host with `glasses_*` names.
- [x] Click a visible/clickable object and confirm `glasses_component_mouse_*` includes the object id and surface type.
- [x] Use `getCaptureControl(player)` to stop capture, change background, key repeat and drag parameters.
- [x] Chat events remain deferred in W2; confirm `toggleGuiElements` hides and restores the vanilla HUD.

W2 manual result: all seven drawables rendered with gradients; component hit returned object `7` on `global` at `(238,35)`; HUD hidden during capture and restored afterward. Automated `1597/1597` game checks now include a real ComputerCraft computer receiving `glasses_capture`, key, mouse, scroll, drag, component and release events.

## W3a passive glasses HUD

- [ ] Run `getResolution()` before and after changing GUI scale; confirm the cached width/height updates and `waitForResolution()` returns a named `width`/`height` table.
- [ ] Reconnect and change dimension; confirm the resolution cache clears and repopulates for the current terminal.
- [ ] Add several messages, run `sync()`, and confirm they stack predictably and survive sync; remove them with `clearMessages()`.
- [ ] Add a texture from an allowed namespace; confirm it renders at the requested position/size and follows z/visibility/anchors/rotation.
- [ ] Try a URL, an item registry name, a path with `..`, a disallowed namespace and an oversized texture; confirm each produces a clean Lua error or safe drop.
- [ ] Set a passive HUD background and confirm it renders with the keyboard closed, then restore the normal HUD.
- [ ] Open keyboard capture over the passive HUD; confirm capture events still work, HUD visibility is restored on close, and no stale background/messages remain after detach.
- [ ] Repeat at GUI scale auto, 2 and 3; confirm message text and texture alignment remain correct.

## Examples

- [ ] Mount `/fuzzip` on a computer and run `/fuzzip/examples/sensor.lua`, `environment_sensor.lua`, `player_interface.lua`, `teleporter.lua` and `tool_manipulator.lua` with the matching peripheral attached.
- [ ] Run `computer_upgrade.lua` and confirm the item instructions are clear.
- [ ] Run `item_selector.lua` with the deferred block disabled and confirm it reports the block is unavailable rather than throwing.
- [ ] Confirm `teleporter.lua` only moves a turtle when called with the `teleport` argument.

## TTS and local-model Lua helpers

These helpers require external services and therefore cannot be exercised by the automated game suite:

- [ ] Start FuzziTTS/Piper/ffmpeg, whitelist the endpoint host in ComputerCraft, and run `/fuzzip/examples/tts.lua` with a speaker. This uses ComputerCraft's built-in `cc.audio.tts`, not a FuzziPeripherals TTS helper.
- [ ] Confirm `cc.audio.tts.speak()` streams DFPWM without dropping audio and speaker backpressure is handled.
- [ ] Change language/voice/volume and confirm the service response matches; test a bad endpoint and confirm a clean Lua error.
- [ ] Start Ollama or an OpenAI-compatible local server, configure `/fuzzip/localai`, and run `/fuzzip/examples/localai.lua`.
- [ ] Confirm `localai.models()`, `localai.ask()`, multi-turn `localai.new()` sessions, history trimming and `reset()` work.
- [ ] Confirm missing HTTP, bad JSON, non-2xx responses, model errors and missing endpoint/model produce useful errors without hanging.

