# Manual Testing — Current Validation Queue

> **Living file.** This contains only checks that the automated suite cannot prove on its own.
> Record completed evidence in the relevant status/commit, then clear this file for the next queue.

Current validation queue: **none — W3b complete; W4b next**.

Automated baseline: `./gradlew check`, `./gradlew gameTestServer` — **1246 unit tests**, **2001/2001 game checks**

## W3b interactive widgets

W3b rendering/input is implemented behind `glasses.widgetsEnabled`, which defaults to **false** in
production. Enable it for normal testing in `config/fuzziperipherals.cfg` under the `glasses`
category with `B:widgetsEnabled=true` (or add `-Dfuzziperipherals.debug=true` for a development
run; the debug property forces the flag on, so do not use it while testing the off state). Scripts
below work on a linked fixed Computer/Pocket/Turtle through the `glasses` global or on the hidden
`glasses_debug` host; they use `peripheral.find("glasses_debug") or glasses` so either host works.
Each script opens its result file with `"w"` and flushes every line.

### 1. Draw widgets and inspect the overlay

Save as `/w3b_show.lua` on the host computer and run it:

```lua
local host = peripheral.find("glasses_debug") or glasses
local users = host.getUsers()
if #users == 0 then error("no linked wearer") end
local player = users[1].name
local out = fs.open("/w3b_show_result", "w")
local function emit(line) print(line); out.write(line .. "\n"); out.flush() end
local global = host.getGlobalSurface()
local private = host.getPrivateSurface(player)
global.clear()
private.clear()
global.setRelativeMode()
local root = global.addButtonWithId(50, 20, 20, 120, 26, "Click me", 0x336699)
local field = global.addTextFieldWithId(51, 20, 58, 180, 24, "abc", 8, 0x224455)
local disabledButton = global.addButtonWithId(52, 20, 96, 140, 24, "Disabled", 0x554433)
disabledButton.setDisabled(true)
local disabledField = global.addTextFieldWithId(53, 180, 96, 160, 24, "locked", 8, 0x443322)
disabledField.setDisabled(true)
local group = global.addGroup(250, 20)
local frame = group.addFrame(10, 10, 220, 110)
local framedButton = frame.addButton(10, 10, 150, 24, "Framed", 0x225588)
local framedField = frame.addTextField(10, 50, 180, 22, "nested", 10, 0x225544)
local rotated = global.addGroup(250, 170)
rotated.setRotation(12)
local rotatedButton = rotated.addButton(0, 0, 150, 24, "Rotated", 0x663399)
local privateButton = private.addButtonWithId(1, 200, 20, 130, 26, "Private", 0x884466)
local privateField = private.addTextFieldWithId(2, 200, 58, 170, 24, "private", 8, 0x664488)
host.sync()
emit("ROOT_BUTTON=" .. tostring(root.getId()))
emit("ROOT_FIELD=" .. tostring(field.getId()))
emit("DISABLED_BUTTON=" .. tostring(disabledButton.getId()))
emit("DISABLED_FIELD=" .. tostring(disabledField.getId()))
emit("GROUP=" .. tostring(group.getId()))
emit("FRAME=" .. tostring(frame.getId()))
emit("FRAMED_BUTTON=" .. tostring(framedButton.getId()))
emit("FRAMED_FIELD=" .. tostring(framedField.getId()))
emit("ROTATED_GROUP=" .. tostring(rotated.getId()))
emit("ROTATED_BUTTON=" .. tostring(rotatedButton.getId()))
emit("PRIVATE_BUTTON=" .. tostring(privateButton.getId()))
emit("PRIVATE_FIELD=" .. tostring(privateField.getId()))
emit("SYNC=show")
emit("DONE=show")
out.close()
```

Expected `/w3b_show_result`: `ROOT_BUTTON=50`, `ROOT_FIELD=51`, `DISABLED_BUTTON=52`,
`DISABLED_FIELD=53`, positive ids for `GROUP`, `FRAME`, `FRAMED_BUTTON`, `FRAMED_FIELD`,
`ROTATED_GROUP`, `ROTATED_BUTTON`, `PRIVATE_BUTTON=1`, `PRIVATE_FIELD=2`, `SYNC=show`, `DONE=show`.
The keyboard-closed overlay shows the dark/blue buttons and text fields with white labels and
text, disabled widgets dimmed, the clipped frame containing its button/field, the rotated group
and rotated button, and the private widgets only for the linked wearer. Record a screenshot.

### 2. Listen for exact widget events and exercise capture input

Save as `/w3b_listen.lua` and run it on the host computer, then open the wireless keyboard
capture screen (right-click while holding the keyboard with the glasses equipped):

```lua
local host = peripheral.find("glasses_debug") or glasses
local out = fs.open("/w3b_events_result", "w")
local function emit(line) print(line); out.write(line .. "\n"); out.flush() end
emit("GUID=" .. host.getGuid())
emit("LISTEN=1")
local timer = os.startTimer(120)
while true do
  local args = { os.pullEvent() }
  local event = args[1]
  if event == "timer" and args[2] == timer then break end
  if type(event) == "string" and event:sub(1, 15) == "glasses_widget_" then
    local parts = {}
    for i = 2, #args do parts[#parts + 1] = tostring(args[i]) end
    emit("EVENT=" .. event)
    emit("ARGS=" .. table.concat(parts, ","))
  end
end
emit("DONE=listen")
out.close()
```

Perform these actions while capture is open (expected event lines appear in `/w3b_events_result`
as `EVENT=glasses_widget_*` plus `ARGS=<guid>,<player>,<uuid>,<id>,<surface>,...`):

- Click the root button `(30,30)`: `EVENT=glasses_widget_click`,
  `ARGS=<guid>,<player>,<uuid>,50,global,button,<x>,<y>,0`; confirm the button highlights while
  the mouse is held and returns to normal on release. Click the framed button `(270,40)` and the
  rotated button `(270,180)`: click events report `global` and the matching framed/rotated ids,
  confirming nested/frame/rotation hit-testing.
- Click the private button `(210,30)`: `EVENT=glasses_widget_click` with `private` and id `1`.
- Click the disabled button `(30,105)` and disabled field `(190,105)`: no widget event and no
  focus/cursor appears (disabled widgets ignore input).
- Click the root text field `(30,68)`: expect `EVENT=glasses_widget_click` with type `text_field`
  followed by `EVENT=glasses_widget_focus`; the field shows a focused border and cursor. Type `d`;
  expect `EVENT=glasses_widget_text` with text `abcd` (full text is sent, not just the delta).
  Press Backspace; expect `EVENT=glasses_widget_text` with `abc`. Type up to 9 characters to
  confirm updates stop at the field `maxLength=8` (extra characters are ignored). Press Enter;
  expect `EVENT=glasses_widget_submit` with the current text. Click empty background outside all
  widgets; expect `EVENT=glasses_widget_blur` with the field id/surface/type and the cursor/border
  clears. Press Esc to close capture; confirm capture closes, focus/cursor state clears and no
  widget event is emitted for Esc.
- Confirm W2 raw capture (key down/up, mouse down/up, scroll, drag, component events) still works
  by running the W2 capture procedure/scripts below; assigning/disconnecting/unequipping the
  glasses or changing dimension clears widget/focus state through the existing client clear path.

### 3. Relative coordinates, config gate and cleanup

Save and run as needed:

```lua
-- /w3b_relative.lua
local host = peripheral.find("glasses_debug") or glasses
local surface = host.getGlobalSurface()
local out = fs.open("/w3b_relative_result", "w")
local function emit(line) print(line); out.write(line .. "\n"); out.flush() end
surface.clear()
surface.setRelativeMode(320, 180)
local rightButton = surface.addButtonWithId(70, -130, 12, 120, 24, "Right edge", 0x336699)
local bottomField = surface.addTextFieldWithId(71, -180, -40, 170, 24, "bottom", 8, 0x224455)
host.sync()
emit("ENABLED=true")
emit("CANVAS=320x180")
emit("RIGHT_BUTTON=" .. tostring(rightButton.getId()))
emit("BOTTOM_FIELD=" .. tostring(bottomField.getId()))
emit("SYNC=relative")
emit("DONE=relative")
out.close()
```

```lua
-- /w3b_config_off.lua (run with B:widgetsEnabled=false)
local host = peripheral.find("glasses_debug") or glasses
local surface = host.getGlobalSurface()
local out = fs.open("/w3b_config_off_result", "w")
local function emit(line) print(line); out.write(line .. "\n"); out.flush() end
local okButton, errButton = pcall(function() return surface.addButton(0, 0, 80, 20, "off", nil) end)
local okField, errField = pcall(function() return surface.addTextField(0, 0, 80, 20, "off", 8, nil) end)
emit("BUTTON_OK=" .. tostring(okButton))
emit("BUTTON_ERR=" .. tostring(errButton))
emit("FIELD_OK=" .. tostring(okField))
emit("FIELD_ERR=" .. tostring(errField))
emit("DONE=config_off")
out.close()
```

```lua
-- /w3b_cleanup.lua
local host = peripheral.find("glasses_debug") or glasses
local users = host.getUsers()
local out = fs.open("/w3b_clear_result", "w")
local function emit(line) print(line); out.write(line .. "\n"); out.flush() end
local global = host.getGlobalSurface()
global.clear()
if #users > 0 then
  local private = host.getPrivateSurface(users[1].name)
  if private then private.clear() end
  pcall(function() host.clearWidgetFocus(users[1].name) end)
end
global.setRelativeMode()
host.sync()
emit("OBJECTS=" .. tostring(#global.getAllIds()))
emit("SYNC=clear")
emit("DONE=clear")
out.close()
```

- Run `w3b_relative`; expect `ENABLED=true`, `CANVAS=320x180`, button id `70`, field id `71`,
  `SYNC=relative`, `DONE=relative`. Screenshot at GUI scale auto, 2 and 3; confirm the button
  anchors to the right edge and the field to the bottom edge, and click/focus hit-testing matches
  at each scale. Then run `w3b_show` again to restore the main widget layout.
- Set `B:widgetsEnabled=false` in the config (ordinary launch, **not** the debug property) and
  restart/reload. Run `w3b_config_off`; expect `BUTTON_OK=false`, `BUTTON_ERR=Glasses widgets are
  disabled`, `FIELD_OK=false`, `FIELD_ERR=Glasses widgets are disabled`, `DONE=config_off`. Confirm
  existing non-widget W2/W3a surfaces and capture still work, then re-enable the flag.
- Run `w3b_cleanup`; expect `OBJECTS=0`, `SYNC=clear`, `DONE=clear`. Confirm global/private widgets
  disappear, focus/cursor clears, and `setRelativeMode()` returns to the flat canvas. Then repeat
  the existing disconnect, dimension-change, unequip/reequip and host break/unload checks and
  confirm widget/focus/text state clears and resynchronizes with no stale cursor or highlight.
- Regression: run `w2_drawables`, `w2_capture`, `w2_control` and the W3a `w3a_resolution`,
  `w3a_messages`, `w3a_texture`, `w3a_hud`, `w3a_invalid`, `w3a_clear` procedures. Expected result
  files and events are unchanged; capture-over-HUD still shows passive HUD plus widgets, and W2
  raw capture events remain intact alongside `glasses_widget_*` events.

W3b manual result: widgets rendered at normal/relative GUI scales; clicks, focus, text, backspace, maxLength, submit, blur, private/framed/rotated/disabled widgets, config gate and cleanup passed. Automated suite at this milestone: **1246 unit tests**, **2001/2001 game checks**.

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


W5a manual result: binding, real-computer `glasses` API, clear, restart, wearer detach/reattach, dimension change, loaded-chunk availability, breaking the computer and debug-host absence all passed. Automated suite: **1156 unit tests**, **1950/1950 game checks**.

## W5b Pocket Computer binding

Computer 31 scripts: `w5b_bind`, `w5b_surface`, `w5b_unbind`, `w5b_status`, `w5b_clear`. Results are written to `/w5b_*_result` on computer 31. Glasses tooltip shows the ComputerCraft computer label when known (`Bound to <name>`), falling back to `Bound to Computer <id>`, plus `Terminal: <guid>`.

- [x] Hold/open the Pocket Computer (normal Pocket Computer GUI remains the programming path), wear the glasses, and run `w5b_bind`; expect `BEFORE=false`, `BIND=true|<GUID>`, `AFTER=true`, `DONE=bind`.
- [x] Run `w5b_surface`; expect `BOX`, `TEXT`, `GUID`, `USERS=1`, `SYNC=surface`, `DONE=surface`. Screenshot the glasses overlay.
- [x] Confirm the wireless keyboard continues to capture glasses input only; it does not replace the Pocket Computer terminal.
- [x] Drop the Pocket Computer, store it in a chest, destroy it, and turn it off; confirm the glasses overlay clears and the host is unavailable.
- [x] Return/turn on/rebind the Pocket Computer; confirm the host reattaches and resynchronizes.
- [x] Copy the Pocket Computer/glasses in creative; confirm duplicate IDs cannot steal or duplicate terminal access. `w5b_bind`/`w5b_status` should report an unambiguous error or remain unavailable.
- [x] Run `w5b_unbind`; expect `BEFORE=true`, `UNBIND=true|true`, `AFTER=false`, `DONE=unbind`.
- [x] Run `w5b_clear`; expect `OBJECTS=0`, `SYNC=clear`, `DONE=clear`.
- [x] Confirm `glasses.bind()` works with no Backhand dependency; Backhand sneak-right-click is a stretch convenience only.
- [x] Turtle binding is W5c and remains rejected in W5b.


W5b manual result: bind, surface, status, drop/store/reboot cleanup and reattach, unbind, clear, turtle rejection and the bound-computer tooltip all passed.

## W5c Turtle binding

Turtle computer ID for the test is **32**. Scripts: `w5c_status`, `w5c_surface`, `w5c_clear`. Results are written to `/w5c_*_result`.

- [x] Equip the glasses and right-click the Turtle with computer ID 32; expect a binding chat message.
- [x] Run `w5c_status`; expect `GUID`, `USERS=1`, `OBJECTS`, `DONE=status`.
- [x] Run `w5c_surface`; expect `BOX`, `TEXT`, `GROUP`, `NESTED`, `GUID`, `USERS=1`, `SYNC=surface`, `DONE=surface`. Screenshot the overlay.
- [x] Move/turn the Turtle and use any teleport/transport available; confirm the host/terminal remains and the surface is stable.
- [x] Unload the Turtle chunk and return; confirm the overlay clears, then reattaches and resynchronizes.
- [x] Break the labeled Turtle, pick it up, re-place it, turn it on, and run `w5c_status` then `w5c_surface`; confirm the same GUID/users reattach and the surface is recreated. The surface is ephemeral, so the old graphics do not return until the Turtle computer is running and the script rebuilds them. Then rebind to another Turtle/Computer and confirm the old host clears.
- [x] Copy the Turtle item/glasses where possible; confirm duplicate computer/terminal IDs cannot duplicate access or leave stale hosts.
- [x] Run `w5c_clear`; expect `OBJECTS=0`, `SYNC=clear`, `DONE=clear`.
- [x] Confirm Backhand is not required and Turtle binding works without it.


W5c manual result: Turtle right-click binding, surface/API, movement, chunk unload/reload, labeled break/re-place, rebinding and Backhand independence passed. Automated suite: **1156 unit tests**, **1950/1950 game checks**.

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

