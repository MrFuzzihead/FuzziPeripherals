# Manual Testing — Current Validation Queue

> **Living file.** This contains only checks that the automated suite cannot prove on its own.
> Record completed evidence in the relevant status/commit, then clear this file for the next queue.

Current validation queue: **W5c Turtle binding and lifecycle**.

Automated baseline: `./gradlew check`, `./gradlew gameTestServer` — **1136 unit tests**, **1889/1889 game checks**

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

Computer 29 scripts: `w3a_resolution`, `w3a_messages`, `w3a_texture`, `w3a_hud`, `w3a_invalid`, `w3a_clear`. Results are written to `/w3a_*_result` on computer 29.

- [x] Place the glasses debug host, connect computer 29, bind/equip the glasses, and confirm `host.getUsers()` is non-empty.
- [x] Run `w3a_resolution`; expect `PLAYER=Developer`, `CACHED=nil` or a resolution, and `WAITED=<width>x<height>`. Change GUI scale and rerun; expect the cached/waited values to change. Send `/w3a_resolution_result`.
- [x] Run `w3a_messages`; expect three message ids, `COUNT=3`, and three `MSG=` lines. Screenshot the bottom-left message stack while the keyboard is closed; send `/w3a_messages_result`.
- [x] Run `w3a_texture`; expect `BOX_ID`, `TEX_ID`, `TEX_PATH=fuzziperipherals:textures/gui/w3a_test.png`, `TEX_SIZE=80x80`. Screenshot the centered, rotated, checker texture and its dark box; send `/w3a_texture_result`.
- [x] Run `w3a_texture`, then `w3a_hud`; expect `BACKGROUND=112233`, `VISIBLE=true`, `MESSAGES=2`. Screenshot the passive dark background, messages and texture while the keyboard is closed.
- [x] Run `w2_control` to hide the vanilla HUD, then run `w2_capture`. Right-click with the wireless keyboard. Confirm the capture title, passive background, messages and texture are visible; press keys, click, drag and scroll; close with Esc. Confirm capture events in `/w2_capture_result`, the passive HUD remains, and the vanilla HUD returns. Send `/w3a_hud_result`, `/w2_capture_result`, and both screenshots.
- [x] Run `w3a_invalid`; expect `EXPECTED_ERROR=` for URL, registry name, traversal, namespace, oversized texture, long path, empty message and long message, followed by `MESSAGE_COUNT=16` and `DONE=invalid`. Send `/w3a_invalid_result`.
- [x] Run `w3a_clear`; confirm the texture, messages and passive background disappear and `CLEARED=true`/`DONE=clear` are printed. Send `/w3a_clear_result`.
- [x] Relog, change dimension, unequip/reequip the glasses, and break/replace the host; confirm passive HUD/messages/resolution cache clear and only the current terminal repopulates.
- [x] Repeat at GUI scale auto, 2 and 3; confirm message stacking and texture alignment remain correct.


W3a manual result: resolution matched at Large (`854x457`) and Small (`2560x1440`); messages, texture, passive HUD, invalid-input and clear checks passed. Capture-over-HUD produced 120 events including component input. Automated suite at that milestone: **780 unit tests**, **1612/1612 game checks**.

## W4a groups, frames and relative coordinates

Computer 29 scripts: `w4a_hierarchy`, `w4a_relative`, `w4a_ids`, `w4a_invalid`, `w4a_clear`. Results are written to `/w4a_*_result`.

- [x] Run `w4a_hierarchy`; expect `GROUP`, `FRAME`, `TEXT`, `BOX`, `ROTATED`, `ROTATED_BOX`, `TEX`, `CHILDREN=1,2,2`, `SYNC=hierarchy`. Screenshot the clipped frame with nested text, and the separate rotated group with box/texture.
- [x] Run `w4a_relative`; expect `ENABLED=true`, `CANVAS=320x180`, `LEFT`, `RIGHT`, `BOTTOM`, `SYNC=relative`. Screenshot at GUI scale auto, 1, 2 and 3; confirm left/right/bottom placement and component hit-testing.
- [x] Run `w4a_ids`; expect `SAME=true`, the same id on update, `TYPE_CHANGE=false|<error>`, `CLEAR_CHILD=true`, `CHILD_GONE=true`, `CLEAR_UNKNOWN=false`, `SYNC=ids`.
- [x] Run `w4a_invalid`; expect `EXPECTED_ERROR=` for relative zero/negative/oversize, clipped-frame rotation, frame under a rotated ancestor, id 0 and group type change, plus `CLEAR_UNKNOWN=false`, `DONE=invalid`.
- [x] Run `w4a_clear`; expect `ENABLED=false`, `OBJECTS=0`, `SYNC=clear`, `DONE=clear`.
- [x] Confirm a frame under a rotated ancestor is rejected cleanly.
- [x] Reconnect, change dimension, unequip/reequip and break/replace the host; confirm hierarchy/relative state clears and resynchronizes.
- [x] Run the W2/W3a scripts and confirm flat surfaces still render and capture correctly.


W4a manual result: hierarchy, clipping, rotated groups, relative coordinates, ID replacement, validation errors and cleanup passed. Automated suite at that milestone: **915 unit tests**, **1689/1689 game checks**.

## W5a computer-bound host

Computer 29 scripts: `w5a_api`, `w5a_clear`. Results are written to `/w5a_api_result` and `/w5a_clear_result`.

- [x] Place a normal Computer, hold the glasses, and right-click the Computer; confirm the chat binding message includes a computer id and terminal GUID.
- [x] Run `w5a_api` on that Computer; expect `GUID=<base36>`, `USERS=1`, a `BOX` id, a `TEXT` id, `SYNC=w5a`, `DONE=w5a`. Screenshot the overlay.
- [x] Confirm `glasses.getGlobalSurface()`, `glasses.sync()`, `glasses.getMessages()`, `glasses.setHudVisible()` and `glasses.getCaptureControl()` work without the debug host.
- [x] Turn the Computer off and on; confirm the host reattaches and the overlay resynchronizes.
- [x] Unload the Computer chunk; confirm the host clears and does not serve stale surfaces. Return and confirm reattachment.
- [x] Unequip/reequip the glasses and change dimension; confirm detach/attach and resynchronization.
- [x] Sneak-right-click a different Computer to replace the binding, then run `w5a_api` there; confirm old state is gone.
- [x] Remove the bound Computer and confirm the overlay clears; the debug host must remain disabled unless explicitly configured.
- [x] Run `w5a_clear`; expect `GUID=...`, `OBJECTS=0`, `SYNC=clear`, `DONE=clear`.
- [x] Pocket Computer pairing, dropped/stored/copied ownership and terminal path are W5b; do not claim them here.


W5a manual result: binding, real-computer `glasses` API, clear, restart, wearer detach/reattach, dimension change, loaded-chunk availability, breaking the computer and debug-host absence all passed. Automated suite: **1129 unit tests**, **1873/1873 game checks**.

## W5b Pocket Computer binding

Computer 31 scripts: `w5b_bind`, `w5b_surface`, `w5b_unbind`, `w5b_status`, `w5b_clear`. Results are written to `/w5b_*_result` on computer 31. Glasses tooltip shows the ComputerCraft computer label when known (`Bound to <name>`), falling back to `Bound to Computer <id>`, plus `Terminal: <guid>`.

- [x] Hold/open the Pocket Computer (normal Pocket Computer GUI remains the programming path), wear the glasses, and run `w5b_bind`; expect `BEFORE=false`, `BIND=true|<GUID>`, `AFTER=true`, `DONE=bind`.
- [x] Run `w5b_surface`; expect `BOX`, `TEXT`, `GUID`, `USERS=1`, `SYNC=surface`, `DONE=surface`. Screenshot the glasses overlay.
- [x] Confirm the wireless keyboard continues to capture glasses input only; it does not replace the Pocket Computer terminal.
- [x] Drop the Pocket Computer, store it in a chest, destroy it, and turn it off; confirm the glasses overlay clears and the host is unavailable.
- [x] Return/turn on/rebind the Pocket Computer; confirm the host reattaches and resynchronizes.
- [ ] Copy the Pocket Computer/glasses in creative; confirm duplicate IDs cannot steal or duplicate terminal access. `w5b_bind`/`w5b_status` should report an unambiguous error or remain unavailable.
- [x] Run `w5b_unbind`; expect `BEFORE=true`, `UNBIND=true|true`, `AFTER=false`, `DONE=unbind`.
- [x] Run `w5b_clear`; expect `OBJECTS=0`, `SYNC=clear`, `DONE=clear`.
- [x] Confirm `glasses.bind()` works with no Backhand dependency; Backhand sneak-right-click is a stretch convenience only.
- [x] Turtle binding is W5c and remains rejected in W5b.


W5b manual result: bind, surface, status, drop/store/reboot cleanup and reattach, unbind, clear, turtle rejection and the bound-computer tooltip all passed.

## W5c Turtle binding

Automated result: **1136 unit tests**, **1889/1889 game checks**. The real Turtle game check uses computer ID 32 and covers right-click binding, the per-computer `glasses` API wearer/surface/messages/HUD/capture path, teleport host/session identity, chunk unload/reload clear and reattach, break/drop/re-place with label/id persistence, duplicate labeled Turtle last-registered takeover, copied-glasses denial and shutdown cleanup. Manual checks below remain queued for the client overlay and real-player interaction; no Backhand dependency is required.

Turtle computer ID for the test is **32**. Scripts: `w5c_status`, `w5c_surface`, `w5c_clear`.

- [ ] Obtain/place a Turtle with computer ID 32. Equip the glasses and right-click the Turtle with the glasses; expect a Turtle binding chat message.
- [ ] Run `w5c_status` on Turtle 32; expect the bound computer/terminal and the wearer user.
- [ ] Run `w5c_surface`; expect a text/box surface on the glasses; screenshot it.
- [ ] Move the Turtle forward/turn and use any available teleport/transport; confirm the host remains and the surface is stable.
- [ ] Unload the Turtle chunk and return; confirm the overlay clears and reattaches/resynchronizes.
- [ ] Break the Turtle, pick it up, re-place it and confirm the binding survives/re-attaches; then rebind to another Turtle or Computer and confirm the old host clears.
- [ ] Copy the Turtle item/glasses where possible; confirm duplicate computer/terminal IDs cannot create duplicate access or stale hosts.
- [ ] Run `w5c_clear`; expect the surface to clear.
- [ ] Confirm Backhand is not required and Turtle right-click binding works without it.

## Examples
## Examples
## Examples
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

