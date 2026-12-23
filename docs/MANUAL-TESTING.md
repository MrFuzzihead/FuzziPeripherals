# Manual Testing — Current Validation Queue

> **Living file.** This contains only checks that the automated suite cannot prove on its own.
> Record completed evidence in the relevant status/commit, then clear this file for the next queue.

Current validation queue: **Postea migration on a copied old-mod world** (automated validation done; see checklist below); **Neural interface N5 — release hardening and examples**; **neural modules K2, K3 and K7 Remote Neural Links — manual validation pending on computer 34** (K0/K1 manual validation complete).

Automated baseline (release prep + Postea migration): `./gradlew check` - **1,841 unit tests**; `./gradlew gameTestServer` - **2,559/2,559 checks** with Postea 1.4.0 present (**2,535/2,535** with `-PwithoutPostea`); `./gradlew runServer25 -PsmokeTest` - `FUZZIPERIPHERALS_SMOKE_TEST_OK` (passes both with and without Postea). Earlier K2/K3 manual validation queue items remain listed below.

## Postea world migration (release prep)

Postea 1.4.0 migration is implemented and automated-tested; it needs a real copied old-mod world
because the old mods are not shipped with the repo. Follow the complete step-by-step procedure and
fixture list in [MIGRATION.md §4](MIGRATION.md#4-manual-validation-on-a-copied-world).

- [ ] Prepare a creative test world with CCTweaks + OpenPeripheral Addons + Peripherals++ and one
  fixture of every mapped block/item in MIGRATION.md §2, plus populated selector/ticket/player
  interface/rack/teleporter/T2/ME Bridge NBT, mapped turtle/pocket upgrades, and deliberately
  unmapped blocks/items. Save and copy the world.
- [ ] Boot the copy with FuzziPeripherals + ComputerCraft-Legacy + lwjgl3ify/GTNHLib + Postea 1.4.0,
  old mods removed, `[migration] postea=true` (optional `verbose=true`).
- [ ] Confirm log summary `Postea migration module: 12 block mappings, 21 item mappings, 14 turtle
  upgrade ids, 2 pocket upgrade ids` and no unexpected `left old ... unchanged` warnings.
- [ ] Verify blocks/meta: selector orientation/display slots, teleporter facing and links (T2 8
  links), ticket machine content/owner/state, player interface cards, rack module list/order and
  working modules, ME Bridge node, sensors/environment/PIM/debug block.
- [ ] Verify items/upgrades: T2 and rack item placement snapshots, permission card/glasses/motion/
  crafting items, old repeater pending link becomes Warp Linker, turtle/pocket upgrade ids and
  `fuzziperipherals:pocket_upgrades` list, old pocket upgrades still work.
- [ ] Confirm unmapped dropped/deferred content was not converted/deleted; unsupported container
  fixtures stayed untouched with warnings; save, reload, rerun `/fuzziperipherals selftest`.
- [ ] Smoke the migration-disabled (`postea=false`), Postea-absent, and one-old-source-still-loaded
  cases to confirm the module reports inactive/skipped and makes no changes.
- [ ] Record the world copy details and results in the branch/PR; clear this queue item.

## W4b world-space objects, interpolation and rendering

W4b is implemented behind `glasses.worldEnabled`, which defaults to **true** in production. It can be
disabled for config-off testing in `config/fuzziperipherals.cfg` under the `glasses` category with
`B:worldEnabled=false` (the exact generated key is `worldEnabled`; in the cfg file it appears as
`B:worldEnabled=false`). For a development run, `-Dfuzziperipherals.debug=true` forces the debug host,
widgets and world rendering on; **do not use the debug property while testing the config-off state**.
World objects are available only on surfaces (`surface.addWorldRoot`, `surface.addWorldAnchor`,
container `addGroup`/`addBox`/`addLine`/`addFrame` and `*WithId` variants). There is no separate AR
item, no FBO and no world input: world objects never participate in 2D hit-testing, component events
or `glasses_widget_*` events.

Scripts below work on a linked fixed Computer/Pocket/Turtle through the `glasses` global or on the
hidden `glasses_debug` host; they use `peripheral.find("glasses_debug") or glasses` so either host
works. Each script opens its result file with `"w"` and flushes every line.

### 1. Draw the W4b scene and inspect all object types

Before running the script, stand at the overworld anchor test area so the absolute anchor is in view:
`/tp @s 100 65 94 0 0` (feet at y=65, facing +Z). If you use different coordinates, edit `ax, ay,
az, adim` in the script. Save as `/w4b_show.lua` and run it:

```lua
local host = peripheral.find("glasses_debug") or glasses
local users = host.getUsers()
if #users == 0 then error("no linked wearer") end
local player = users[1].name
local out = fs.open("/w4b_show_result", "w")
local function emit(line) print(line); out.write(line .. "\n"); out.flush() end

local global = host.getGlobalSurface()
local private = host.getPrivateSurface(player)
global.clear()
private.clear()
global.setRelativeMode()

-- Wearer-relative root: local coordinates are eye/head-relative offsets in blocks.
local root = global.addWorldRootWithId(100, 0.0, -0.2, 4.0, 0x224466)
root.setDepthTest(true)
root.setInterpolation(10)

local group = root.addGroupWithId(101, -0.6, 0.0, 0.0)
group.setRotation(10, 0, 0)
group.setScale(1.0)

local box = group.addBoxWithId(102, 0.0, 0.0, 0.0, 0.45, 0.45, 0.45, 0x4488CC, 0.85)
box.setAnchor(1, 1, 1)
box.setRotation(15, 20, 10)
box.setScale(1.0)
box.setOpacity(0.85)
box.setDepthTest(true)

local line = root.addLineWithId(103, 0.6, 0.0, 0.0, 1.4, 0.4, 0.0, 0xFFCC44, 0.05)
line.setThickness(0.05)

local frame = root.addFrameWithId(104, -0.1, 0.35, 0.0, 160, 90, 0.012, 0x223344, 0.8)
frame.setTexture("fuzziperipherals:textures/gui/w3a_test.png")
frame.setText("W4b root frame")
frame.setTextColor(0xFFFFFF)
frame.setAnchor(1, 1, 0)
frame.setBillboardMode(1)
frame.setRotation(0, 0, 8)
frame.setScale(0.012)
frame.setOpacity(0.8)
frame.setDepthTest(true)

-- Absolute world anchor bound to dimension 0 (overworld).
local ax, ay, az, adim = 100.5, 66.0, 100.5, 0
local anchor = global.addWorldAnchorWithId(110, ax, ay, az, adim, 0x884422)
anchor.setDimension(adim)
anchor.setInterpolation(10)

local abox = anchor.addBoxWithId(111, 0.0, 0.0, 0.0, 0.6, 0.6, 0.6, 0x8844CC, 1.0)
abox.setAnchor(1, 1, 1)
abox.setDepthTest(true)

local aline = anchor.addLineWithId(112, -1.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0x44CC88, 0.04)
aline.setThickness(0.04)

local aframe = anchor.addFrameWithId(113, 0.0, 0.9, 0.0, 160, 60, 0.014, 0x332211, 0.85)
aframe.setText("Anchor dim " .. tostring(adim))
aframe.setAnchor(1, 1, 0)
aframe.setBillboardMode(1)

-- Private world object visible only to the linked wearer.
local panchor = private.addWorldAnchorWithId(120, ax, ay + 1.5, az, adim, 0x225522)
local pbox = panchor.addBox(0.0, 0.0, 0.0, 0.35, 0.35, 0.35, 0x55CC55, 1.0)
pbox.setAnchor(1, 1, 1)

host.sync()
emit("ROOT=" .. tostring(root.getId()))
emit("ANCHOR=" .. tostring(anchor.getId()))
emit("GROUP=" .. tostring(group.getId()))
emit("BOX=" .. tostring(box.getId()))
emit("LINE=" .. tostring(line.getId()))
emit("FRAME=" .. tostring(frame.getId()))
emit("PRIVATE=" .. tostring(panchor.getId()))
emit("SYNC=show")
emit("DONE=show")
out.close()
```

Expected `/w4b_show_result`: `ROOT=100`, `ANCHOR=110`, `GROUP=101`, `BOX=102`, `LINE=103`,
`FRAME=104`, `PRIVATE=120`, `SYNC=show`, `DONE=show`. With world rendering enabled (the default):
- In front of you is the wearer-relative root: a semi-transparent blue box with a rotated group, an
  orange line, and a camera-facing textured frame showing `W4b root frame` (fallback magenta only if
  the texture path is unavailable). It stays anchored to your eye/head as you look and move.
- Near `(100.5, 66, 100.5)` is the absolute anchor: a purple box, green line, and camera-facing frame
  showing `Anchor dim 0`. It stays fixed in the world while you move/fly/look around.
- The private green box/anchor is visible to you and not to another linked player.
- Note: both `w4b_show` and `w3b_show` call `global.clear()`/`private.clear()` at the start, so running one
  replaces the other's test surface; this is script setup, not an engine limitation. To test coexistence,
  add W4b objects after `w3b_show` or remove the `clear()` calls from a combined script.
- Confirm anchors (`setAnchor` centers/lower-left/right framing), rotation, scale, opacity, depth
  testing against terrain (box hidden when behind a wall; `setDepthTest(false)` draws through terrain
  when toggled in a test edit) and texture/text rendering. Record screenshots.

### 2. Exercise interpolation, range and fade

With the scene from step 1 active, save as `/w4b_anim.lua` and run it to verify smooth shortest-arc
rotation, position, opacity and scale interpolation (`setInterpolation(10)` = 500 ms window):

```lua
local host = peripheral.find("glasses_debug") or glasses
local global = host.getGlobalSurface()
local out = fs.open("/w4b_anim_result", "w")
local function emit(line) print(line); out.write(line .. "\n"); out.flush() end
local box = global.getWorldById(102)
local frame = global.getWorldById(104)
local anchor = global.getWorldById(110)
local abox = global.getWorldById(111)
if not (box and frame and anchor and abox) then error("run w4b_show first") end
box.setInterpolation(10)
frame.setInterpolation(10)
anchor.setInterpolation(10)
abox.setInterpolation(10)
for i = 1, 12 do
  local t = i / 12
  box.setPosition(-0.25 + t * 0.5, 0.0, 0.0)
  box.setRotation(i * 15, i * 10, i * 5)
  frame.setOpacity(1.0 - t * 0.5)
  anchor.setPosition(100.5 + t * 2.0, 66.0, 100.5)
  abox.setPosition(0.0, t * 0.5, 0.0)
  host.sync()
  emit("STEP=" .. tostring(i))
  sleep(0.2)
end
emit("DONE=anim")
out.close()
```

Expected `/w4b_anim_result`: `STEP=1` through `STEP=12`, `DONE=anim`. Observe the box moving and
rotating smoothly between syncs, the frame opacity easing down, and the anchor/child gliding smoothly
(no jump/teleport snap or wild long-way rotation). Then save as `/w4b_range.lua` and run it with you
still near `(100, 65, 94)`:

```lua
local host = peripheral.find("glasses_debug") or glasses
local global = host.getGlobalSurface()
local out = fs.open("/w4b_range_result", "w")
local function emit(line) print(line); out.write(line .. "\n"); out.flush() end
local anchor = global.getWorldById(110)
if not anchor then error("run w4b_show first") end
local baseX, baseY, baseZ = 100.5, 66.0, 100.5
for _, d in ipairs({ 0, 96, 112, 120, 127, 129 }) do
  anchor.setPosition(baseX, baseY, baseZ + d)
  host.sync()
  emit("DIST=" .. tostring(d))
  sleep(0.4)
end
anchor.setPosition(baseX, baseY, baseZ)
host.sync()
emit("RESTORED=true")
emit("DONE=range")
out.close()
```

Expected `/w4b_range_result`: `DIST=0`, `DIST=96`, `DIST=112`, `DIST=120`, `DIST=127`, `DIST=129`,
`RESTORED=true`, `DONE=range`. The anchor box/frame/line stay fully visible through `DIST=96`, fade
progressively around `DIST=112`–`120`, nearly vanish at `DIST=127`, and are gone at `DIST=129`
(default range 128, fade 16 blocks). Confirm `RESTORED=true` brings the anchor back.

### 3. Third-person, water/fog/rain, GUI scale and W3b/capture isolation

Using the scene from step 1:

- Press **F5** repeatedly to cycle first-person, third-person back and third-person front. Confirm the
  absolute anchor remains world-fixed, the wearer root follows the player's head/eye orientation (not
  the camera orbit), and nothing clips or leaves stale GL state (no missing HUD/textures after
  returning to first person). Record a third-person screenshot.
- Stand in water so water fog/overlay covers the screen; go underwater and surface. Then run
  `/weather rain` and wait through rain; also test normal distance fog at render distance and
  `/effect @s blindness 10 0` if available. Confirm world boxes/lines/frames still render with their
  own opacity/fog-independent color, 2D HUD text/widgets remain correct, and no fog/depth/color state
  leaks into the vanilla HUD after the world pass.
- Change GUI scale through Auto, 1, 2 and 3 and rerun `w4b_show`. World objects are in world blocks and
  must not scale or shift with GUI scale; the 2D surface still uses the GUI scale. Run `w3b_show` while
  the W4b scene is active: confirm 2D widgets and world objects coexist. With capture open
  (`w3b_listen`), click the 2D button/widget and confirm `glasses_widget_click` still fires; click a
  screen area covered only by a world object and confirm a raw `glasses_mouse_down` (not
  `glasses_component_mouse_down` and not a widget event) — world objects are excluded from 2D
  hit-testing, component and widget dispatch.
- Record screenshots at GUI scale auto and 2 showing world scene plus 2D overlay.

### 4. Config gate, cleanup and lifecycle

Set `B:worldEnabled=false` under `[glasses]` in `config/fuzziperipherals.cfg` (ordinary launch, **not**
`-Dfuzziperipherals.debug=true`) and restart. Save as `/w4b_config_off.lua` and run it:

```lua
local host = peripheral.find("glasses_debug") or glasses
local global = host.getGlobalSurface()
local out = fs.open("/w4b_config_off_result", "w")
local function emit(line) print(line); out.write(line .. "\n"); out.flush() end
global.clear()
local function attempt(name, fn)
  local ok, err = pcall(fn)
  emit(name .. "_OK=" .. tostring(ok))
  emit(name .. "_ERR=" .. tostring(err))
end
attempt("ROOT", function() return global.addWorldRoot(0, 0, 0) end)
attempt("ROOT_ID", function() return global.addWorldRootWithId(100, 0, 0, 0) end)
attempt("ANCHOR", function() return global.addWorldAnchor(100, 66, 100, 0) end)
attempt("ANCHOR_ID", function() return global.addWorldAnchorWithId(110, 100, 66, 100, 0) end)
emit("OBJECTS=" .. tostring(#global.getAllIds()))
emit("DONE=config_off")
out.close()
```

Expected `/w4b_config_off_result`: `ROOT_OK=false`, `ROOT_ERR=Glasses world objects are disabled`,
`ROOT_ID_OK=false`, `ROOT_ID_ERR=Glasses world objects are disabled`, `ANCHOR_OK=false`,
`ANCHOR_ERR=Glasses world objects are disabled`, `ANCHOR_ID_OK=false`,
`ANCHOR_ID_ERR=Glasses world objects are disabled`, `OBJECTS=0`, `DONE=config_off`. Confirm existing
2D/W2/W3a/W3b/W4a surfaces still render and capture normally, then re-enable `B:worldEnabled=true`.

Save as `/w4b_cleanup.lua` and run it with the scene active:

```lua
local host = peripheral.find("glasses_debug") or glasses
local users = host.getUsers()
local out = fs.open("/w4b_clear_result", "w")
local function emit(line) print(line); out.write(line .. "\n"); out.flush() end
local global = host.getGlobalSurface()
global.clear()
if #users > 0 then
  local private = host.getPrivateSurface(users[1].name)
  if private then private.clear() end
end
global.setRelativeMode()
host.sync()
emit("OBJECTS=" .. tostring(#global.getAllIds()))
emit("SYNC=clear")
emit("DONE=clear")
out.close()
```

Expected `/w4b_clear_result`: `OBJECTS=0`, `SYNC=clear`, `DONE=clear`. Confirm all world boxes, lines,
frames and anchors disappear and the 2D canvas returns to flat mode.

Lifecycle checks:
- Reconnect/relog with the scene active; confirm world objects clear and resynchronize when the host
  heartbeats/syncs again.
- Change dimension (for example Overworld to End dimension 1): confirm the client clears world state
  and only anchors whose `dimension` matches render; dimension-0 anchors are hidden in the Nether
  (-1), and an anchor created with `adim=-1` renders there. Return to the anchor dimension and confirm resync.
- Unequip/reequip the glasses; confirm detach clears the client and reattach resends global/private
  world snapshots.
- Rebind a fixed Computer/Pocket/Turtle to a different host; confirm old world objects are gone,
  new host starts empty, and `w4b_show` rebuilds them. Turn the host computer off/on or break/replace
  it; confirm world state clears and reattaches with no stale objects.
- Run W0-W3b/W4a regression scripts and procedures unchanged: `w2_drawables`, `w2_capture`,
  `w2_control`, `w3a_resolution`, `w3a_messages`, `w3a_texture`, `w3a_hud`, `w3a_invalid`,
  `w3a_clear`, `w3b_show`, `w3b_listen`, `w3b_relative`, `w3b_config_off`, `w3b_cleanup`,
  `w4a_hierarchy`, `w4a_relative`, `w4a_ids`, `w4a_invalid`, `w4a_clear`. Confirm expected result files
  and events are unchanged and widgets/capture remain isolated from world objects.

W4b manual result: rendering, readable frame text, interpolation, range/fade, third-person, blindness/weather, W3b coexistence, cleanup, config gate and glasses unmount/remount resync passed. Automated suite at this milestone: **1385 unit tests**, **2079/2079 game checks**.

## Baubles glasses-slot integration

Requires **Baubles Expanded** installed. Defaults: `glasses.baublesEnabled=true`,
`glasses.baublesOnly=false`. The dedicated Baubles slot is named `Glasses`; it is not the Baubles
`head` slot.

- [ ] Open the Baubles inventory and confirm a dedicated `Glasses` slot exists separately from the `Head` slot.
- [ ] Confirm the Glasses item can be placed in the `Glasses` slot and is rejected by the Baubles `Head` slot (if a head slot is enabled through manual slot configuration).
- [ ] Equip Glasses in the Baubles `Glasses` slot; confirm the glasses overlay and linked `glasses` host see the wearer and that binding via Pocket/Computer/Turtle still works.
- [ ] Equip a vanilla helmet in the helmet slot with Glasses in the Baubles slot; confirm the glasses render **below** the vanilla helmet in first-person/third-person and while sneaking, with correct head rotation and no z-fighting.
- [ ] Remove the Glasses from the Baubles slot; confirm the overlay/host clears. Re-equip them and confirm the existing W3b/W4b surface reattaches.
- [ ] Remove the Baubles Glasses and equip Glasses in the vanilla helmet slot; with `baublesOnly=false`, confirm the helmet fallback renders and serves the host.
- [ ] Set `glasses.baublesOnly=true`, restart, and confirm helmet-only Glasses no longer serve while the Baubles `Glasses` slot is empty; placing them in the Baubles slot works.
- [ ] Set `glasses.baublesEnabled=false`, restart, and confirm the dedicated slot is not registered/used and helmet fallback still works.
- [ ] Remove Baubles Expanded (or test a pack without it); confirm the helmet fallback remains functional.
- [ ] Optional manual Baubles slot config: if `manualSlotSelection=true` omits `glasses`, confirm helmet fallback works with `baublesOnly=false` and no glasses host serves with `baublesOnly=true`.

Baubles manual result: slot registration, slot priority, helmet fallback, `baublesOnly`, config gate, worn model and dedicated slot icon confirmed.

## W3b interactive widgets

W3b rendering/input is implemented behind `glasses.widgetsEnabled`, which defaults to **true** in
production. To verify the off state, set `B:widgetsEnabled=false` in `config/fuzziperipherals.cfg`
under the `glasses` category. For a development run, `-Dfuzziperipherals.debug=true` forces the debug
host, widgets and world rendering on; do not use the debug property while testing the config-off
state. Scripts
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

## W3b/W4b UI polish and capture screen

Test programs are installed on **Computer 31** (the linked Pocket Computer in the test world):
`ui_widgets_show`, `ui_widgets_listen`, `ui_capture_overlap`, `ui_w4b_frames` and `ui_cleanup`.
Run them from Computer 31's terminal/Pocket Computer GUI (type the program name and press Enter).
They write result files under `/` on Computer 31. Keep the glasses linked and worn as in the other
glasses tests. `ui_widgets_show`, `ui_capture_overlap` and `ui_w4b_frames` use explicit absolute
GUI-point coordinates (and `ui_cleanup` clears both 2D and world scenes between checks).

### 1. Static widget chrome and layout

Run `ui_widgets_show` (capture closed), then open `/ui_widgets_show_result`:

```text
HEADER_BUTTON=200
HOVER_BUTTON=201
AMBER_BUTTON=202
PLACEHOLDER_FIELD=203
TEXT_FIELD=204
DISABLED_BUTTON=205
DISABLED_FIELD=206
FRAME=207
FRAMED_BUTTON=<positive id>
FRAMED_FIELD=<positive id>
ROTATED_GROUP=<positive id>
ROTATED_BUTTON=<positive id>
PRIVATE_BUTTON=1
PRIVATE_FIELD=2
SYNC=widgets_ui
DONE=ui_widgets_show
```

The scene is laid out at these top-left GUI coordinates:

| Widget | ID | Bounds |
|---|---:|---|
| Header-safe button (`Header-safe y=12`) | 200 | x 8..148, y 12..34 |
| Private button (`Private`) | 1 | x 170..270, y 12..34 |
| Hover/press button (`Hover / Press`) | 201 | x 8..148, y 42..66 |
| Private field (`private`) | 2 | x 170..270, y 42..66 |
| Amber-accent button (`Amber accent`) | 202 | x 8..148, y 74..98 |
| Disabled button (`Disabled`) | 205 | x 170..270, y 74..98 |
| Placeholder field (empty) | 203 | x 8..148, y 106..130 |
| Disabled field (`locked`) | 206 | x 170..270, y 106..130 |
| Filled text field (`abc`) | 204 | x 8..148, y 138..162 |
| Frame + framed button/field | 207 | frame x 170..300, y 138..194 |
| Rotated group/button (`Rotated 8 deg`) | auto | x 10..140, y 176..200, rotated 8 degrees |

- [x] At GUI scale auto, 1, 2 and 3, confirm buttons have beveled slate bodies and readable labels; text fields are recessed; the amber button shows a warm accent bar while slate buttons show a cool accent; the empty field shows the dim placeholder `Type here...`; the filled field shows `abc`; the disabled button/field are dimmed and desaturated and show no placeholder; the private widgets are visible because the linked wearer is present.
- [x] Confirm the frame clips its framed button/field while the 9-slice skin corners/edges remain crisp; the rotated button rotates its textured skin and label together; the button at y=12 is fully visible when capture is closed.

### 2. Capture header, hover/press/focus, widget events and close button

Run `ui_widgets_listen 180` in Computer 31's terminal (or `ui_widgets_listen 60` for a shorter run),
then open the wireless keyboard capture screen by right-clicking while holding the Wireless Keyboard
with the linked glasses worn. The listener logs to `/ui_events_result`; event lines are flushed
immediately, so you can inspect the file while the screen is open.

- [x] Confirm the 12px header shows the glasses glyph, `Glasses Capture` title, green `LIVE` dot, hint `Click a widget or type to edit` and the textured `Esc: Close` button. The button at y=12 remains visible below the header and the bottom-left message stack remains unobstructed.
- [x] Move the pointer to the hover/press button center `(78,54)`: hover lightens the body/accent; press and hold: pressed state is visibly recessed; release: hover returns and `/ui_events_result` gets `EVENT=glasses_widget_click` with `ARGS=...,201,global,button,...`. Click the amber button center `(78,86)` and confirm its warm accent and click event.
- [x] Click the empty placeholder field center `(78,118)`: expect `glasses_widget_click` then `glasses_widget_focus`; the field shows a cyan rim, the placeholder disappears, a steady 1px caret appears and the header status changes to cyan `EDIT` with hint `Type to edit, Enter submits`. Type `x`: expect `EVENT=glasses_widget_text` with `...203,global,text_field,x`. Click blank background around `(320,160)`: expect `glasses_widget_blur`, caret clears and placeholder returns; status returns to `LIVE`.
- [x] Click the filled field center `(78,150)`: focus/caret appears after `abc`; type `d` -> `abcd`; Backspace -> `abc`; Enter -> `EVENT=glasses_widget_submit`; blur by clicking blank background. Type beyond 16 characters and confirm updates stop at `maxLength=16`.
- [x] Hover/click the disabled button `(220,86)` and disabled field `(220,118)`: no hover/press/focus/caret/placeholder and no widget event.
- [x] Click the framed button `(235,154)` and framed field `(235,178)`, the private button `(220,23)` and private field `(220,54)`, and the rotated button around `(75,188)`: expect widget events with the IDs from `/ui_widgets_show_result`, private events reporting `private`, and no hit-testing/visual offset from the frame or rotation.
- [x] Hover the visible `Esc: Close` button: it highlights; click it. Capture closes, passive HUD/state clears and `/ui_events_result` records `CAPTURE=release` with **no** widget CLICK/BLUR/SUBMIT event for the close click. Reopen capture and press Esc; confirm the same `CAPTURE=release` and no widget event.
- [x] Let the listener timer finish (or inspect flushed lines): `/ui_events_result` ends with `WIDGET_EVENTS=<n>`, `RAW_INPUT=<n>` (greater than zero from the mouse/keyboard actions), `DONE=listen`.

### 3. Header close-button/widget priority

The normal scene deliberately leaves the close-button area clear. To prove a widget under the header
still receives clicks before the header close button:

1. Run `ui_cleanup`, then run `ui_capture_overlap`. Its result `/ui_capture_overlap_result` reports
   `WIDTH`, `CLOSE_X`, `CLOSE_W`, `OVERLAP_BUTTON=301`, `HINT_BUTTON=302`, `DONE=ui_capture_overlap`.
   The script places button id `301` exactly under the close-button hit rectangle.
2. Run `ui_widgets_listen 120`, then open capture. Click the visible `Esc: Close` button area: capture
   must **remain open** and `/ui_events_result` must log `EVENT=glasses_widget_click` for id `301`,
   not `CAPTURE=release`.
3. Press Esc to close capture; confirm `CAPTURE=release` is logged. Run `ui_cleanup` before returning
   to the normal scene.

The pointer-priority decision is also covered automatically by `GlassesCaptureLayoutTest.pointerPriorityPrefersWidgetThenCloseThenBlurOrNone`; the latest manual event log did not retain an ID `301` click from this optional scene.

### 4. Config-off capture chrome and raw input

Set `B:widgetsEnabled=false` under `[glasses]` in `config/fuzziperipherals.cfg` and restart the
client. Run `ui_cleanup`, then `ui_widgets_listen 60`, and open capture with the Wireless Keyboard.

- [ ] Confirm the capture header still renders with the glasses glyph, `Glasses Capture` title, green
  `LIVE` dot, hint `Keyboard and mouse input active` and `Esc: Close` button, with no widgets visible.
- [ ] Click the close button: capture closes, `/ui_events_result` records `CAPTURE=release` and
  `RAW_INPUT` greater than zero, and `WIDGET_EVENTS=0`. Optionally run the existing `w2_capture`
  procedure to confirm raw W2 events are unchanged. Re-enable `B:widgetsEnabled=true` afterward.

### 5. W4b frame polish scene

Run `ui_cleanup`, then `ui_w4b_frames`; `/ui_w4b_frames_result` should contain `ROOT=400`,
`DARK_PANEL=401`, `LIGHT_PANEL=402`, `TEXTURED=403`, `ROTATED=404`, `TINY=405`, `SYNC=w4b_ui` and
`DONE=ui_w4b_frames`. Stand in open space looking straight ahead (the wearer-relative root sits
about 4 blocks in front at eye level) and check:

- [x] `401` dark slate panel has a rounded panel/bevel, subtle top sheen and highlight/shadow border; its light text `Light text / dark chip` has a dark rounded text chip.
- [x] `402` parchment panel has the same polished border/sheen; its dark text `Dark text / light chip` has a light rounded text chip.
- [x] `403` keeps the `w3a_test.png` texture visible (no opaque panel washing it out) with the polished border and a readable dark text chip for `Textured frame / border overlay`.
- [x] `404` is rotated 12 degrees while facing the camera, with intact border/text chip; `405` tiny 16x16 frame renders safely as a small orange panel with no garbage or crash.
- [ ] Run the existing `w4b_show`, `w4b_anim`, `w4b_range` and `w4b_config_off` procedures to confirm boxes, lines, billboards, hierarchy, interpolation, range/fade and depth-disabled frames remain unchanged; world objects remain non-interactive.

### 6. Optional atlas fallback and cleanup

- [ ] Optional resource-pack fallback: temporarily hide `assets/fuzziperipherals/textures/gui/glasses_ui.png` in a client resource pack and restart; run `ui_widgets_show` and open capture. Widgets and capture chrome must fall back to readable flat shapes without magenta/missing-texture artifacts or crashes.
- [x] Run `ui_cleanup` to clear the test surfaces/world objects. `/ui_cleanup_result` must report `OBJECTS=0`, `SYNC=clear`, `DONE=ui_cleanup`.

UI polish manual result: widget/capture hover, focus, placeholder, disabled, private/framed/rotated, close/Esc and W4b panel/text/textured/rotated/tiny frame visuals passed on Computer 31. Latest `/ui_events_result` recorded 57 widget events, 236 raw input events, capture close/Esc with no trailing widget events, and `DONE=listen`; screenshots at large and small GUI scales confirmed layout/scaling. Config-off capture was observed opening and closing with no widget events (summary line not retained). Optional missing-atlas resource-pack fallback was not run.

## W3b text editing and keyboard navigation

The W3b editor adds single-line caret movement, selection, clipboard operations, mouse caret placement, Tab/Shift+Tab
focus traversal and keyboard button activation. Test programs are on **Computer 31**:

- `w3b_input_show` — creates the input test scene and writes `/w3b_input_show_result`.
- `ui_widgets_listen [seconds]` — logs widget/capture events to `/ui_events_result` (from the UI section).
- `ui_cleanup` — clears the test surface.

1. Run `ui_cleanup`, then `w3b_input_show`. Expected `/w3b_input_show_result`:
   `FIELD_A=301`, `FIELD_B=302`, `FIELD_C=303`, `BUTTON=304`, `DISABLED_BUTTON=305`, `FRAME=306`,
   positive `FRAMED_BUTTON`, `PRIVATE_FIELD=1`, `SYNC=w3b_input`, `DONE=w3b_input_show`.
2. Run `ui_widgets_listen 240` and open capture with the Wireless Keyboard. Widgets are at:
   field A `(10,10,220,24)` = `hello world`; field B `(10,44,180,24)` = `second`; field C empty
   maxLength 8 `(10,78,180,24)`; button `(10,112,140,24)`; disabled button `(160,112,140,24)`;
   frame `(10,146,290,30)` containing a framed button; private field `(10,186,180,24)`.
3. **Tab traversal:** with no initial focus press Tab repeatedly and confirm focus moves in this order:
   field A `301` -> field B `302` -> field C `303` -> button `304` (focus ring, no text caret) ->
   framed button -> private field `1` -> wraps to field A. Shift+Tab reverses the order. Disabled button
   `305` is never focused. `/ui_events_result` should contain matching `glasses_widget_focus` and
   `glasses_widget_blur` events with the expected IDs/surface.
4. **Keyboard activation:** with button `304` focused press Enter and Space; each emits
   `glasses_widget_click` for `304,global,button` with pointer args `0,0,-1`, leaves focus on the button and
   does not emit text events. While Enter/Space is held the focused button must visibly show its pressed
   texture (a quick tap also flashes for at least five client ticks), returning to the focused/hover look on release. Tab to the framed button and repeat with
   Enter/Space; its click event uses `global` and the reported framed-button ID. Mouse-press a focused
   button as well and confirm it shows the pressed texture while held. Pressing Space in a focused text
   field inserts a space instead of activating a button.
5. **Editing field A:** click inside field A around `(120,22)` and verify the caret moves to the nearest
   character boundary. Press Home and type `>` -> `>hello world`; press End and type `<` -> `>hello world<`;
   press Left twice and Backspace -> `>hello word<`; press Delete -> `>hello wor<`; press Home, hold Shift
   and press Right four times to select `>hel` (selection highlight visible), then type `Z` -> `Zlo wor<`.
   Check `/ui_events_result` receives `glasses_widget_text` events with those exact full values; movement,
   selection and copy/cut keys alone do not emit text events.
6. **Clipboard and focus transfer:** in field A press Ctrl+A then Ctrl+C; Tab twice to empty field C and
   press Ctrl+V -> `Zlo wor<` (8 chars fits maxLength 8). Press Ctrl+A then Ctrl+X -> empty text event;
   press Ctrl+V -> restores `Zlo wor<`. Copy a multiline string containing newlines/tabs from another
   editor and Ctrl+V into field C; confirm control characters are stripped and the field remains single-line.
   Pasting text longer than 8 characters truncates at the code-point cap.
7. **Mouse caret and navigation:** click field B inside `second` around `(40,56)` and type `X`; confirm X is
   inserted at the clicked character position (for example `secXond`), not at the end. Exercise Left/Right,
   Home/End, Delete and Backspace at surrogate-safe boundaries; click blank background to blur and confirm
   caret/selection clears and field C shows its placeholder again.
8. **Submit and limits:** focus field C, type printable text up to the 8-character/UTF-8 byte caps, confirm
   overflow input is rejected; press Enter or numpad Enter to emit `glasses_widget_submit` with the current
   full text. Press Esc or click `Esc: Close` to close capture and restore HUD/focus state.
9. Let the listener timer finish; `/ui_events_result` must contain the expected widget events, a
   `RAW_INPUT` summary and `DONE=listen`. Run `ui_cleanup` when finished.

W3b input manual result: passed on Computer 31. Tab/Shift+Tab traversal, caret movement, selection, clipboard, mouse caret placement, submit, keyboard button activation and visible Enter/Space pressed feedback for focused buttons were validated in-game.

## Held binding via main/offhand (Backhand optional)

With Backhand installed, right-click actions can originate from either hand; without it only the main hand is available.
The generic binding service handles glasses block binding and Pocket Computer pairing.

- [x] Without Backhand: hold Glasses and right-click a fixed Computer/Turtle; confirm the bind chat message and host API still work with no Backhand dependency.
- [x] With Backhand: hold Glasses in the offhand and a non-computer item in the main hand, sneak-right-click a fixed Computer/Turtle; confirm the chat message says the Glasses bound to that computer and the main-hand item was not used.
- [x] With Backhand: hold Glasses in one hand and a Pocket Computer in the other, sneak-right-click air; confirm the chat message says Glasses bound to Pocket Computer `<id>` and the normal Pocket Computer GUI does **not** open.
- [x] Reverse the hands (main-hand Glasses with offhand Pocket Computer); confirm the same binding and that the Pocket Computer GUI does not open.
- [x] Wear Glasses and hold a Pocket Computer in the main hand, sneak-right-click air; confirm the worn Glasses bind to the held Pocket Computer without opening its GUI.
- [x] Right-click (without sneaking) the Pocket Computer; confirm the normal Pocket Computer GUI still opens.
- [x] Bind Glasses to the Pocket Computer by held pairing, open its normal terminal and run `glasses.bind()`/`glasses.isBound()`/`glasses.unbind()`; confirm the state matches the chat binding and the terminal GUID is preserved.
- [x] Hold Glasses in the offhand while sneaking and right-click a non-computer block with a harmless item in the main hand; confirm no binding message appears and the main-hand action still runs.
- [x] Copy the Pocket Computer in creative and repeat held pairing; confirm the duplicate-holder rejection message appears and neither Glasses stack changes binding.

Held binding manual result: confirmed in-game with Backhand main/offhand block binding, held and worn Pocket Computer pairing, duplicate-holder rejection and shared `glasses.bind()`/`unbind()` state. Automated suite at this milestone: **1385 unit tests**, **2079/2079 game checks**.

## Neural interface N3 — terminal GUI and debug hotkey

Use the existing neural interface bound to **Computer 34**. Enable `[neural] enabled=true` and
`debugHotkeyEnabled=true`, restart, and set `auditLog=true` while validating.

- [ ] Wear the Neural Interface in the Brain slot and confirm logs show `activate ... detail=34`.
- [ ] In Controls, confirm `FuzziPeripherals -> Open Neural Terminal` exists and defaults to `N`; rebind it and confirm the new key works.
- [ ] Press the hotkey with the neural item worn: the 39x13 Advanced neural terminal opens in front of the player, the cursor blinks, and keyboard input reaches the terminal.
- [ ] In the terminal Lua shell run `print(neural.getComputerId())` and confirm it prints `34`; run `neural.setLabel("Neural 34")`, close/reopen the terminal, and confirm the tooltip shows `Computer: Neural 34`.
- [ ] Close with Escape and reopen with the hotkey; confirm input/output works after reopen.
- [ ] Hold `Ctrl+T` in the terminal to shut it down; close with Escape, press the hotkey, and confirm the terminal turns back on and opens without unequipping/re-equipping.
- [ ] While the terminal is open, unequip the Neural Interface; confirm the terminal closes on the next server tick and logs show `deactivate ... detail=34`.
- [ ] Re-equip, reopen the terminal, and die/respawn; confirm the terminal closes on death and reopens cleanly after re-equipping.
- [ ] Reopen, teleport to another dimension, and confirm the terminal closes and a fresh instance can be opened after re-equip/activation with the same `detail=34`.
- [ ] With `neuralDebugHotkeyEnabled=false` (restart/reload config), confirm the hotkey sends no open request and no terminal opens.
- [ ] Confirm a non-owner/copied neural interface cannot open the owner's terminal (automated coverage); no request may target or force-open another player's GUI.
- [ ] Confirm the terminal shows a clean error rather than crashing when the host is missing/unequipped at the moment of open.

N3 manual validation uses Computer 34 for all neural Lua programs.

## Neural interface N4 — glasses link and HUD

Use the existing neural computer ID **34** for all neural Lua programs. Enable
`[neural] enabled=true`, `debugHotkeyEnabled=true`, and `auditLog=true`, restart, and wear the
Neural Interface in the Brain slot so computer 34 is claimed/active. Open its terminal with the
debug hotkey (default `N`) for the console checks below.

- [ ] **Held glasses + held neural (Backhand optional):** with Backhand installed, hold Glasses in one hand and the claimed Neural Interface in the other hand, sneak-right-click air; confirm the exact feedback `Glasses bound to Neural Interface 34 (terminal <formatted>)` and that neither item is consumed. Reverse the hands and confirm the same result. Without Backhand installed, skip this two-handed case and confirm the worn + held and worn-to-worn paths below still work with no Backhand dependency.
- [ ] **Worn neural + held glasses:** wear the claimed Neural Interface in the Brain slot, hold Glasses in the main hand, and sneak-right-click air; confirm the same binding message.
- [ ] **Worn glasses + held neural:** wear Glasses, hold the claimed Neural Interface in the main hand, and sneak-right-click air; confirm the same binding message.
- [ ] **Worn-to-worn:** wear both the Neural Interface and Glasses and sneak-right-click a solid block with empty hands (or hold a harmless non-bindable item such as a stick and sneak-right-click air); confirm the same binding message and that the block/held item was not otherwise used.
- [ ] **Repeat bind:** repeat any path against the same neural computer; confirm `These glasses are already bound to Neural Interface 34` and no duplicate terminal is created.
- [ ] **Terminal identity preserved:** on Neural Computer 34's terminal run `print(glasses.getGuid())`; confirm a non-empty terminal GUID is printed and remains stable across a repeat bind or a bind to another target then back.
- [ ] **API status and capabilities:** on Neural Computer 34 run:
  ```lua
  print(neural.isBoundToGlasses(), neural.getBoundGlassesTerminal())
  local caps = neural.getCapabilities()
  print(caps.host, caps.computer, caps.glasses, caps.modules)
  ```
  Confirm `true` and a terminal ID equal to `glasses.getGuid()`; confirm capabilities print `player true true false`.
- [ ] **Linked glasses API/HUD:** run `/fuzzip/examples/glasses.lua` on Neural Computer 34 (or in the console run `glasses.addText(2, 3, "N4 HUD", 0xFFFFFF); glasses.setHudBackground(0x123456, 0.5); glasses.setHudVisible(true); glasses.sync()`); confirm text/background/HUD render on the linked worn Glasses.
- [ ] **Link events while running:** queue a listener on Neural Computer 34 that prints `neural_link_changed` args. Bind the Glasses to neural computer 34 and confirm `true, <terminalId>, 34`; then rebind the same Glasses to another Computer/Pocket Computer/Turtle (for example sneak-right-click a fixed Computer block) and confirm neural computer 34 receives `false, nil, 34` and clears its session; rebind the Glasses back to neural computer 34 and confirm `true, <terminalId>, 34`. Restart the neural computer while bound and confirm no spurious link event is emitted at startup.
- [ ] **Unwear glasses:** unequip the bound Glasses; confirm the HUD/session clears and the `glasses` host stops serving the wearer. `neural.isBoundToGlasses()` remains true while the bound Glasses are carried in the inventory, and becomes false after dropping/rebinding them away from neural computer 34.
- [ ] **Neural unwear/death/logout/dimension/config-off:** unequip the Neural Interface, die/respawn, log out/in, change dimension, and disable `neural.enabled` (restart); confirm the neural computer unregisters, the HUD/session clears, and re-equipping/re-enabling starts cleanly on ID 34.
- [ ] **Duplicate/copy denial:** copy the Neural Interface in creative while it is worn and try binding Glasses; confirm duplicate/conflicting-host chat feedback and no Glasses NBT mutation. Copy the bound Glasses onto another player (or a second wearer) and confirm the non-owner cannot claim the owner's terminal/HUD and the owner remains the only `glasses.getUsers()` entry.
- [ ] **Standalone glasses regression:** bind a separate Glasses item to a fixed Computer, Pocket Computer, or Turtle and confirm its existing standalone `glasses` host/HUD still works unchanged.
- [ ] **No Backhand requirement:** without Backhand installed, confirm held/worn binding paths that use the main hand and worn-to-worn pairing still work.

N4 automated verification: `./gradlew check` green (1499 unit tests, coverage, checkstyle, spotless,
docs verification) and `./gradlew gameTestServer` green at 2161/2161 checks, including real glasses
+ neural binding, HUD, link event, copy denial, and cleanup checks.

## Neural interface N5 — release hardening and examples

Use the existing neural computer ID **34** for all neural Lua programs. Defaults are now
`[neural] enabled=true`, `debugHotkeyEnabled=true`, `crafting=true`, and `auditLog=false`; set
`auditLog=true` while validating audit logs, restart if changed, and wear the Neural Interface in
the Brain slot so computer 34 is claimed/active. Open its terminal with the debug hotkey (default
`N`) for the checks below.

- [ ] **Bundled examples and mount:** open the computer's `/fuzzip` mount directory and confirm the
  listing includes `examples/neural.lua` and `examples/neural_glasses.lua`. Run
  `/fuzzip/examples/neural.lua` on Neural Computer 34 and confirm it prints computer/host/owner/
  label/worn/glasses/capability fields without error; at the shell prompt run
  `/fuzzip/examples/neural.lua setlabel N5` (or open the `lua` prompt and run
  `shell.run("/fuzzip/examples/neural.lua", "setlabel", "N5")`) and confirm the label updates.
  Bind Glasses to computer 34 and run `/fuzzip/examples/neural_glasses.lua`; confirm it reports the
  bound terminal/users, draws the sample HUD on the linked worn Glasses, and prints the surface
  count.
- [ ] **Config category/GUI:** open Mods -> FuzziPeripherals -> Config and confirm the `neural`
  category appears with all five keys: `enabled`, `crafting`, `debugHotkeyEnabled`,
  `openRequestsPerSecond`, and `auditLog`, with readable labels/tooltips.
- [ ] **Commands:** run `/fuzziperipherals modules` and confirm the neural module is listed when
  enabled; run `/fuzziperipherals selftest` and confirm the neural module/adapter/item/
  `BindableItem`/packaged-example/recipe checks pass with no `FAIL`; run
  `/fuzziperipherals docs neural` from server chat/console and confirm the `neural` API docs lines
  are printed.
- [ ] **No Baubles path:** in a run without Baubles (or with neural Baubles compat unavailable),
  confirm the Neural Interface cannot be worn and stays inert in a vanilla helmet slot, while
  Glasses still work through their existing path; confirm no crash or stale neural host appears.
- [ ] **No Backhand path:** in a run without Backhand, confirm main-hand neural/glasses pairing,
  worn neural + held glasses, worn glasses + held neural, and worn-to-worn binding (sneak-right-
  click with empty hands) all work, with offhand/Backhand-specific two-handed path unavailable but
  not required.
- [ ] **Server stop/restart cleanup:** bind Glasses, open Neural Computer 34's terminal, then stop
  and restart the server. Confirm no stale neural host or terminal remains after stop, the restart
  logs show a clean reset, and re-wearing/reopening reactivates neural computer ID 34 cleanly with
  the previous label/binding behavior intact.
- [ ] **Smoke marker:** run `./gradlew runServer25 -PsmokeTest` and confirm the log contains
  `FUZZIPERIPHERALS_SMOKE_TEST_OK` with no FuzziPeripherals errors and a clean shutdown.

N5 automated verification: `./gradlew check` green (1506 unit tests, coverage, checkstyle,
spotless, docs verification); `./gradlew gameTestServer` green at 2171/2171 checks including the
extended neural selftest (40 passed, 0 failed) and recipe checks; `./gradlew runServer25 -PsmokeTest`
green with `FUZZIPERIPHERALS_SMOKE_TEST_OK`. N5 manual validation uses Computer 34 for all neural
Lua programs.

## Neural modules K0 — module seam and storage

Manual validation complete on **Neural Computer 34** using the bundled example
`/fuzzip/examples/neural_modules.lua` (source `examples/neural_modules.lua`). Defaults for the new
`[neural]` keys are `maxModules=5`, `maxModuleDataBytes=4096`, empty `moduleAllowlist` (allows all
registered modules) and empty `moduleDenylist` (always wins). K0 introduces no physical module items/GUI,
Neural Rack hardware, peripheral bridges or neural control actions. K1 registers the built-in neural control module
and the master gate `controlEnabled` now defaults to `true`; on this K0 baseline check set `controlEnabled=false` before scanning if you need 0 active modules.

- [ ] Enable `[neural] enabled=true` (default), wear the claimed Neural Interface in the Brain slot so
  computer 34 is claimed/active, and open its terminal with the debug hotkey (default `N`).
- [ ] Confirm `/fuzzip/examples/neural_modules.lua` is listed in the `/fuzzip/examples` mount, then
  run it on Neural Computer 34 with `/fuzzip/examples/neural_modules.lua` (or
  `shell.run("/fuzzip/examples/neural_modules.lua")`).
- [ ] Confirm the program checks the K0 surface without error: `neural.listModules`, `hasModule`,
  `getModule`, `getComputerId`, `getOwner` and `getCapabilities` are functions; existing host methods
  (`getHostId`, `getOwnerId`, `getLabel`, `setLabel`, `isWorn`, `isBoundToGlasses`,
  `getBoundGlassesTerminal`) remain available and work; `getCapabilities().modules` is `true`;
  `listModules()` returns a table/array and, with no modules installed in K0, its count is `0`;
  `hasModule("fuzziperipherals:k0_missing")` and other unknown IDs are `false`;
  `getModule("fuzziperipherals:k0_missing")` is `nil`.
- [ ] Confirm the program prints per-check `PASS` lines and the clear success marker
  `K0_NEURAL_MODULES_OK modules=0` (on failure it prints
  `K0_NEURAL_MODULES_FAILED failures=<n>` after the failing checks). Expected K0 result: module count
  `0`, unknown module `false`/`nil`, and existing host methods still work.
- [ ] Repeat from a fresh shell after `Ctrl+T` shutdown/restart and after unequip/re-equip; confirm the
  same `K0_NEURAL_MODULES_OK modules=0` marker and 0-module result with no stale handles or errors.
- [ ] Optional future-module check (not run on K0, which has no registered modules): the example
  accepts `neural_modules.lua expect <module-id>` to verify that a listed module reports `true` and
  returns a typed handle.
- [ ] Config sanity check: confirm the `neural` config category lists `maxModules=5`,
  `maxModuleDataBytes=4096`, empty `moduleAllowlist` and empty `moduleDenylist`; leave the defaults
  for the K0 run (no modules are registered, so allow/deny changes only gate future modules).

K0 automated verification: `./gradlew check` green (1546 unit tests, coverage, checkstyle, spotless,
docs verification); `./gradlew gameTestServer` green at 2226/2226 checks including the K0 checks in
`NeuralModuleChecks` and Lua example packaging; `./gradlew runServer25 -PsmokeTest` green with
`FUZZIPERIPHERALS_SMOKE_TEST_OK`. K0 manual validation is complete on Neural Computer 34 for the
bundled example.

## Neural modules K1 — player-host neural control module

Manual validation complete on **Neural Computer 34** using the bundled example
`/fuzzip/examples/neural_control.lua` (source `examples/neural_control.lua`). K1 introduced the
built-in config-gated module (`fuzziperipherals:neural_control`) with no NBT installation slot or rewrite
(K2 now requires the physical Neural Control Chip item; see the K2 checklist below); it is available
through `neural.listModules`/`hasModule`/`getModule` only when enabled, allowed and supported.
Wearing an active neural interface with neural control enabled and allowed automatically authorizes the
owner/wearer for safe self-control actions; no explicit attach/lease/release call is required.
`[neural] controlEnabled` now defaults to `true` (opt-out master gate), and the other K1 defaults are
`controlMaxActionsPerSecond=4`, `controlActionCooldownTicks=2`, `controlLookMaxPitch=90`,
`controlLaunchMaxPower=1.0`, `controlWalkRange=8.0`, `controlWalkMaxSpeed=1.0` and
`controlUseMaxDuration=200`. K1 excluded physical module items/GUI, Neural Rack hardware,
peripheral bridges, mob hosts, `disableAI`/`enableAI` and advanced neural control actions; K2 adds the
physical module items/GUI and Peripheral Bay.

- [ ] Back up `config/fuzziperipherals.cfg`, set `[neural] controlEnabled=true` (requires restart; the
  default is `false`), restart/reload the server, and wear the claimed Neural Interface in the Brain
  slot so Neural Computer 34 is claimed/active. Open its terminal with the debug hotkey (default
  `N`).
- [ ] Confirm `/fuzzip/examples/neural_control.lua` is listed in the `/fuzzip/examples` mount and run
  `/fuzzip/examples/neural_control.lua status` on Neural Computer 34. Confirm it reports that the
  neural neural control module exists; K1 originally validated the five safe methods (`look`, `launch`,
  `swing`, `use`, `walk`), and the current K5b example reports all 54 fixed methods. It prints
  `K1_NEURAL_CONTROL_MISSING` if the module is disabled or absent.
- [ ] Run `/fuzzip/examples/neural_control.lua selftest`. Confirm it checks that invalid calls reject
  cleanly and finishes with `K1_NEURAL_CONTROL_SELFTEST_OK`; on failure it prints
  `K1_NEURAL_CONTROL_SELFTEST_FAILED failures=<n>` after the failing checks.
- [ ] `look`: run `/fuzzip/examples/neural_control.lua look 90 15` and confirm your view rotates to
  the requested yaw/pitch with `K1_NEURAL_CONTROL_ACTION_OK look=true`. Run
  `/fuzzip/examples/neural_control.lua look 0 95` and confirm it is rejected with error details
  (default `controlLookMaxPitch=90`) and does not rotate the view.
- [ ] `launch`: in an open area (away from ceilings/ledges) run
  `/fuzzip/examples/neural_control.lua launch 0 -25 0.5` and confirm a bounded launch impulse with
  `K1_NEURAL_CONTROL_ACTION_OK launch=true`. Run
  `/fuzzip/examples/neural_control.lua launch 0 0 2` and confirm it is rejected with error details
  because the default `controlLaunchMaxPower=1.0` is exceeded.
- [ ] `walk`: run `/fuzzip/examples/neural_control.lua walk 1 0 0 0.5` and confirm a bounded
  horizontal velocity nudge (not a teleport) with `K1_NEURAL_CONTROL_ACTION_OK walk=true`. Run `/fuzzip/examples/neural_control.lua walk 0 1 0 0.5` and confirm it is rejected with
  error details because K1 walking is horizontal only (`y` must be 0).
- [ ] `swing`: run `/fuzzip/examples/neural_control.lua swing` and confirm the wearer's arm/item swing
  animation plays with `K1_NEURAL_CONTROL_ACTION_OK swing=true`, with no attack,
  digging or block interaction.
- [ ] `use`: hold a usable item (for example food or a tool) and run
  `/fuzzip/examples/neural_control.lua use 40`; confirm bounded item use starts on the held item with
  `K1_NEURAL_CONTROL_ACTION_OK use=true` and no block/entity interaction. With an
  empty hand run `use 40` and confirm it returns false rather than starting use. Run `use 0` and
  confirm it is rejected with error details (duration must be 1 to `controlUseMaxDuration`).
- [ ] Cooldown/budget: rapidly repeat a valid action (for example several `look` or `swing` calls in
  quick succession). Confirm calls exceeding `controlActionCooldownTicks=2` or the
  `controlMaxActionsPerSecond=4` window budget are rejected with cooldown/budget error details and
  that rejected calls do not mutate the wearer or consume budget.
- [ ] Cleanup: obtain the module handle (or run an action) then unwear the Neural Interface; confirm
  `neural.hasModule("fuzziperipherals:neural_control")` becomes `false`, any previously obtained handle
  throws a Lua error on use, and module-started matching item use stops. Rewear to confirm the module
  and fresh handle return. Then set `[neural] controlEnabled=false`, restart/reload, and confirm
  `neural_control.lua status` prints `K1_NEURAL_CONTROL_MISSING` (module absent from `listModules`, `false`
  from `hasModule`, `nil` from `getModule`), with clean handle cleanup and no lasting control state.
  Restore the config afterward.

K1 automated verification: `./gradlew check` green (1568 unit tests at K1, coverage, checkstyle, spotless,
docs verification) including `NeuralControlModuleTest` and neural control config defaults/ranges/round-trip
coverage in `NeuralConfigTest`; `./gradlew gameTestServer` green at 2277/2277 checks including the 49
K1 checks in `NeuralControlModuleChecks` and Lua example packaging; `./gradlew runServer25 -PsmokeTest`
green with `FUZZIPERIPHERALS_SMOKE_TEST_OK`. K1 manual validation completed on Neural Computer 34
for the bundled example.

## Neural modules K2 — physical module items, module bay GUI and Peripheral Bay

Manual validation pending on **Neural Computer 34** using the bundled examples
`/fuzzip/examples/neural_control.lua` and `/fuzzip/examples/neural_bay.lua`. K2 adds physical module
items `neural_control_chip` (module ID `fuzziperipherals:neural_control`) and `peripheral_bay` (module ID
`fuzziperipherals:peripheral_bay`), the owner-only Neural Module Bay GUI (GUI id 51, opened by
right-clicking while holding a claimed owned Neural Interface), the physical Neural Control Chip
requirement for neural control, and the Peripheral Bay fixed `list`/`wrap` hardware surface. Defaults:
`[neural] maxModules=5`, `rackSlots=3` (range 1-6); `[neural] controlEnabled=true` is the opt-out master gate (default true). K2 excludes chip variants, mob hosts, advanced neural control actions and CC
side-peripheral exposure.

- [ ] Back up `config/fuzziperipherals.cfg`, set `[neural] enabled=true`, `controlEnabled=true` and
  `rackSlots=3` (default), restart/rebuild the client/server, and wear the claimed Neural Interface
  in the Brain slot so Neural Computer 34 is claimed/active.
- [ ] Obtain/craft the **Neural Control Chip** and **Peripheral Bay** items (both recipes are gated by
  `[neural] crafting` / `neuralCrafting`; craft in a crafting table or take from the creative tab).
  Confirm display names/tooltips (`Neural Control Chip`, `Peripheral Bay`) and that crafted outputs are
  plain NBT-free items.
- [ ] Take the claimed Neural Interface out of the Brain slot and hold it in either hand (main hand or Backhand offhand); then
  right-click in air or while looking at a block. Confirm the owner-only **Neural Module Bay** GUI
  opens with 5 module slots (default `maxModules=5`), 3 hardware slots (default `rackSlots=3`) and
  the player inventory. Confirm sneak-right-click/held glasses pairing still follows the existing
  glasses pairing path instead of opening the bay. Right-clicking a fresh unclaimed Neural Interface
  without sneaking claims it and opens the bay with chat confirmation (K3 supersedes the K2 rejection
  flow); right-clicking a module item shows its helper hint and does not open a GUI. A Neural
  Interface owned by another player is rejected server-side with no item loss.
- [ ] Install the Neural Control Chip and Peripheral Bay items in module slots. Close and reopen the bay
  GUI, then restart the server/client and reopen it; confirm both modules and their exact NBT stacks
  are still installed in their slots. Remove each module and confirm the exact item stack (including
  NBT) returns to the player inventory and the slot clears; reinsert to confirm persistence.
- [ ] With the Neural Control Chip installed and `controlEnabled=true`, run
  `/fuzzip/examples/neural_control.lua status` on Neural Computer 34 and confirm it reports the
  module (K2 originally exposed five fixed methods; the current K5b example reports all 54 fixed
  methods), not `K1_NEURAL_CONTROL_MISSING`. Run `/fuzzip/examples/neural_control.lua selftest` and confirm
  `K1_NEURAL_CONTROL_SELFTEST_OK`, then run one or two quick actions (for example
  `/fuzzip/examples/neural_control.lua look 90 15` and
  `/fuzzip/examples/neural_control.lua swing`) and confirm `K1_NEURAL_CONTROL_ACTION_OK look=true` /
  `swing=true` with the expected view/animation effect.
- [ ] Remove the Neural Control Chip from its module slot and run
  `/fuzzip/examples/neural_control.lua status` again; confirm it reports `K1_NEURAL_CONTROL_MISSING` and
  the updated hint directs installing the physical Neural Control Chip item (and enabling
  `controlEnabled=true`). Reinsert the Neural Control Chip and confirm `status`/actions work again.
- [ ] With the Peripheral Bay installed, insert accepted block hardware into the bay hardware
  slots: sensor, environment sensor, debug peripheral (when debug is enabled), player interface and
  a wireless or ender modem (when available). Confirm each accepted item appears in its slot and
  survives closing/reopening the GUI and restart. Confirm rejected items such as monitor, printer,
  computer, turtle, wired modem and disk drive cannot enter a bay slot and are not consumed/lost.
- [ ] Also right-click in air or at a block while holding the physical Peripheral Bay item itself (either hand):
  confirm its standalone **Peripheral Bay** hardware GUI (3 bay slots + inventory) opens, accepts and
  removes the same accepted/rejected hardware, and persists those hardware items in the bay item
  when it is later installed in a Neural Interface module slot.
- [ ] Run `/fuzzip/examples/neural_bay.lua status` and confirm it reports the bay (not
  `K2_PERIPHERAL_BAY_MISSING`), then `/fuzzip/examples/neural_bay.lua selftest` and confirm
  `K2_PERIPHERAL_BAY_SELFTEST_OK`. Run `/fuzzip/examples/neural_bay.lua list` and confirm
  `K2_PERIPHERAL_BAY_LIST_OK count=<n>` with the inserted hardware count. Run
  `/fuzzip/examples/neural_bay.lua methods 1` (and/or `methods sensor`) and confirm
  `K2_PERIPHERAL_BAY_METHODS_OK`. Run `/fuzzip/examples/neural_bay.lua call 1 getRange` (or
  `call sensor getRange` for a sensor) and confirm `K2_PERIPHERAL_BAY_CALL_OK` with a typed result.
- [ ] In the Lua terminal (optional prompt check), obtain wrappers with
  `local bay = neural.getModule("fuzziperipherals:peripheral_bay"); local s = bay.wrap(1)`, call a
  method, then remove that hardware from the bay slot and confirm the old wrapper throws a clear
  stale-wrapper Lua error while `bay.list()` reflects the removal.
- [ ] Remove the Peripheral Bay module from its module slot and confirm the returned bay item
  preserves all nested hardware stacks and tile NBT; reinsert it and confirm `list`/`wrap` restore
  the hardware. Unwear the Neural Interface and confirm wrappers/hardware handles go stale/clean up;
  rewear and confirm the bay returns. Test config cleanup by setting `rackSlots=1` (restart) and
  confirming only one hardware slot is available without item loss, then restore `rackSlots=3`.
- [ ] Confirm invalid/overflow/duplicate module or bay insertions (duplicate module type, stack size
  >1, excess module beyond `maxModules`, excess hardware beyond `rackSlots`, wrong/foreign items)
  reject without mutating existing entries or losing the player's item stacks.
- [ ] Confirm `/fuzzip/examples/neural_bay.lua status` reports `K2_PERIPHERAL_BAY_MISSING` when the
  Peripheral Bay module is absent, and that `/fuzzip/examples/neural_control.lua status` reports
  `K1_NEURAL_CONTROL_MISSING` when the Neural Control Chip is absent (also when `controlEnabled=false` is set).
  Record expected markers/commands if the example scripts change; on a failed bay selftest expect
  `K2_PERIPHERAL_BAY_SELFTEST_FAILED`, and `call` reports `K2_PERIPHERAL_BAY_CALL_OK` or a clear
  error.

K2 automated verification: `./gradlew check` green (1584 unit tests, coverage, checkstyle, spotless,
docs verification); `./gradlew gameTestServer` green at 2344/2344 checks including K2 checks in
`NeuralModuleBayChecks`, updated physical Neural Control Chip checks and recipe/Lua packaging;
`./gradlew runServer25 -PsmokeTest` green with `FUZZIPERIPHERALS_SMOKE_TEST_OK`. K2 manual validation
uses Neural Computer 34 for `/fuzzip/examples/neural_control.lua` and `/fuzzip/examples/neural_bay.lua`.

## Neural modules K3 — mob hosts, claim flow, debug connector and advanced neural control actions

Manual validation pending on **Neural Computer 34** for player-host checks and on a **mob host
terminal** opened with the held debug connector for mob-host checks. Sources
`neural_control.lua`, `neural_mob.lua`, `neural_bay.lua` and `k3_manual_checklist.txt` are copied to
`run/client/saves/Test World/computer/34/`; the bundled mount exposes
`/fuzzip/examples/neural_control.lua`, `/fuzzip/examples/neural_mob.lua` and
`/fuzzip/examples/neural_bay.lua`. K3 adds persistent custom per-entity mob neural slots in Forge
entity data (`fuzziperipherals_neural_host.stack`, not head armor; any non-player entity including
children; right-click attach with a claimed/owned Neural Interface; sneak-right-click empty-hand
eject; death drops the exact interface stack/modules; tamed/owned mobs owner-restricted; head render
where supported), the unowned-interface claim flow (first wear/attach or first non-sneak right-click/
open claims; first right-click claims and opens the Neural Module Bay with chat confirmation; tooltip
`Unclaimed - wear or right-click to claim`; sneak-right-click glasses pairing still requires a
claimed interface), and the temporary debug-only `fuzziperipherals:neural_debug_connector` item
("Neural Debug Connector", creative tab, no recipe) that opens a mob host terminal for the owner
(GUI id 53; owner/range 8 blocks/dimension/lifetime/held-connector checks; mob capabilities
`host=mob`, `computer=true`, `glasses=false`, `modules=true`). Neural Control has 17 fixed methods:
existing `look`, `launch`, `swing`, `use`, `walk`; new safe `disableAI`, `enableAI`, read-only
`isWalking`; and config-gated `teleport`, `explode`, `shoot`, `propel`, `setTarget`,
`setAttackTarget`, `setMovementTarget`, `setTurnAngle`, `toggleJumping` behind default-off
`controlTeleportEnabled`, `controlExplodeEnabled`, `controlShootEnabled`, `controlPropelEnabled`,
`controlTargetingEnabled` plus numeric defaults `controlTeleportRange=8.0` (1-32),
`controlShootMaxPotency=1.0` (0.1-4), `controlPropelMax=2.0` (0.1-10) and
`controlTargetRange=32.0` (1-64). AI/navigation/target/look/jump overrides are runtime-only
state; disabled/missing module entries remain inertly preserved without auto-prune; committed
action effects are not rolled back.

- [ ] Back up `config/fuzziperipherals.cfg`, set `[neural] enabled=true`, `controlEnabled=true`, set
  `debugConnectorEnabled=true` (debugging only, opt-in; default false) for the K3 debug connector
  checks, keep all K3 boolean gates at their default `false` values and keep the K3 numeric defaults
  (`controlTeleportRange=8.0`, `controlShootMaxPotency=1.0`, `controlPropelMax=2.0`,
  `controlTargetRange=32.0`), restart/reload, and confirm the `neural` config category shows all K0-K3
  keys and ranges. Do not use `-Dfuzziperipherals.debug=true` for config-off checks.
- [ ] **Claim flow and tooltip:** obtain a fresh unowned Neural Interface and confirm its tooltip
  reads `Unclaimed - wear or right-click to claim`. Hold it in either hand (main or Backhand offhand)
  and right-click air or a block (not sneaking); confirm chat shows `Neural Interface claimed by
  <player>.` and the Neural Module Bay GUI (GUI id 51) opens in the same interaction. Confirm a second
  player cannot claim/open a foreign-owned interface, and that sneak-right-click glasses pairing still
  follows the glasses path and requires a claimed interface. Confirm wearing an unowned interface
  also claims it.
- [ ] **Mob attach/eject/custom slot:** with a claimed Neural Interface and a module (for example the
  Neural Control Chip) installed, right-click any non-player mob (test both an adult and a child such as a
  baby cow/pig) and confirm chat `Neural Interface attached to <name>.`. Confirm the interface is not
  in the mob's head armor slot, is removed from the player stack (or not consumed in creative), and
  renders on the mob's head for tracked clients (test biped zombie/skeleton, quadruped pig/cow/sheep,
  chicken, creeper, and optionally spider/wolf/villager/horse). Confirm it scales to the head and follows
  the mob's live head yaw/pitch while it looks/moves (for example during `neural_mob.lua look 90 15`),
  then confirm it stays attached while the mob walks/turns. Right-click the same mob again and confirm
  `This entity already has a Neural Interface.` Sneak-right-click the mob with an empty
  hand and confirm `Neural Interface removed from host.` plus return of the exact interface stack and
  module NBT. Reattach and kill the mob; confirm the exact interface stack and installed modules drop
  at the mob's death location.
- [ ] **Tamed/owned restriction:** with a tamed mob owned by player A, confirm player B cannot attach,
  eject or access the host (`This entity belongs to another player.` / `You do not control this Neural
  Interface.`) while player A can.
- [ ] **Debug connector opt-in item and terminal:** confirm `[neural] debugConnectorEnabled=true`
  (the opt-in debugging-only config) makes `fuzziperipherals:neural_debug_connector` appear in the
  creative tab as **Neural Debug Connector** with its debugging-only tooltip and no crafting recipe.
  Hold it and right-click the owned mob host within 8 blocks; confirm the mob host neural terminal
  opens at GUI id 53. Confirm it rejects when more than 8 blocks away (`Move closer to the neural host
  to connect.`), for another player's mob (`You do not control this neural host.`), and when the held
  connector is removed/swapped, the session closes, the player changes dimension, the host dies/detaches,
  or the computer is not live.
- [ ] **Debug connector off gate:** set `[neural] debugConnectorEnabled=false`, restart, and confirm
  the Neural Debug Connector is absent from registration/creative and any old held connector is
  denied with the disabled message; confirm the opt-in config comment clearly labels it as debugging
  only. Restore `debugConnectorEnabled=true`, restart, and continue the K3 connector checks.
- [ ] On the mob host terminal run `/fuzzip/examples/neural_mob.lua capabilities` and confirm
  `K3_MOB_CAPABILITIES_OK host=mob computer=true glasses=false modules=true`. Run
  `/fuzzip/examples/neural_mob.lua status` and confirm `K3_MOB_STATUS_OK ... capabilities.host=mob`
  with all 54 sorted fixed methods listed (`attack,damage,dig,disableAI,dismount,enableAI,endLove,explode,extinguish,follow,getAttackTarget,getEquipment,getHealth,getLook,getPosition,getVehicle,getVelocity,grow,guard,heal,ignite,isAIEnabled,isAlive,isBurning,isInWater,isOnGround,isWalking,jump,launch,look,lookAt,love,mount,propel,setAngry,setAttackTarget,setBaby,setMovementTarget,setPersistent,setPowered,setTarget,setTurnAngle,shear,shoot,sit,sneak,sprint,stop,stopDigging,swing,teleport,toggleJumping,use,walk`).
  Run `/fuzzip/examples/neural_mob.lua methods` and confirm `K3_MOB_METHODS_OK count=54`.
- [ ] Run `/fuzzip/examples/neural_mob.lua selftest` and confirm method presence, invalid argument
  rejection and default-off gate rejection finish with `K3_MOB_SELFTEST_OK`; on failure expect
  `K3_MOB_SELFTEST_FAILED failures=<n>`. Remove the Neural Control Chip or disable `controlEnabled` and
  confirm `status`/`selftest` report `K3_MOB_MISSING` with the attach/Augment/connector hint.
- [ ] **Mob safe actions:** run `/fuzzip/examples/neural_mob.lua look 90 15`, `launch 0 0 0.5`,
  `swing`, and `walk 1 0 0 0.5`; confirm each prints `K3_MOB_ACTION_OK <action>=true` with the expected
  mob view/velocity/swing/motion effect. Run `isWalking` and confirm `K3_MOB_ACTION_OK isWalking=true`
  or `false` succeeds without consuming actions. Run `use 20` with an empty hand and confirm it
  returns `false` (K5a adds capability-based mob use for supported held items; see the K5a checklist).
  K3 was animation-only for swing/use; K4 added real entity swings and player-host use, and K5a adds
  digging and mob capability use.
- [ ] **AI disable/runtime cleanup:** run `/fuzzip/examples/neural_mob.lua disableAI` and confirm
  `K3_MOB_ACTION_OK disableAI=true` and that the mob's autonomous AI/look/navigation/target behavior
  stops. Start/rerun another program or reopen a program while the source remains active and confirm
  AI stays disabled across new program runs. Run `enableAI` and confirm
  `K3_MOB_ACTION_OK enableAI=true` restores AI/look behavior. Re-disable AI and verify restoration on
  each invalidation path: source removed/off, Neural Control Chip/module removed, `controlEnabled=false`
  config disable, sneak-eject/detach/interface unwear, mob death, owner logout/login, dimension change,
  world unload and server stop. Confirm AI disable is not persisted in entity/module NBT (after a
  server restart while disabled, AI is restored) and that committed action effects (launch/teleport/
  explosion) are not rolled back.
- [ ] **Config-gated advanced actions (default off first):** with all K3 gates at default `false`, run
  `teleport 0 0 0`, `explode`, `shoot 0.5`, `propel 1`, `setTarget 0 0 0`, `setAttackTarget 0 0 0`,
  `setMovementTarget 0 0 0`, `setTurnAngle 0`, and `toggleJumping`; confirm each is rejected with a clear
  disabled/capability error and no world/entity effect. Also confirm `teleport 99 0 0`, `propel 99`,
  `shoot` with no value, `setMovementTarget 999 0 0` and non-numeric arguments are rejected even when
  gates are enabled, and rejected calls do not consume action budget.
- [ ] **Teleport gate:** set `controlTeleportEnabled=true`, restart, and run
  `/fuzzip/examples/neural_mob.lua teleport 1 0 0`; confirm `K3_MOB_ACTION_OK teleport=true` and the mob
  moves relative by (1,0,0). Confirm offsets beyond `controlTeleportRange` (default 8), world-height
  violations, unloaded destinations and non-finite arguments are rejected without moving the mob.
- [ ] **Creeper explode gate:** on a creeper mob host with `controlExplodeEnabled=true`, run `explode`
  and confirm `K3_MOB_ACTION_OK explode=true`, explosion radius behavior (3 unpowered / 6 powered),
  the creeper dies, and `mobGriefing=false` prevents block damage while `true` allows it. Confirm
  non-creeper hosts reject `explode` with a clear EntityCreeper capability error.
- [ ] **Shoot gate:** enable `controlShootEnabled=true`; on a skeleton host run `shoot 0.5` and confirm
  `K3_MOB_ACTION_OK shoot=true` plus arrow spawn; on a witch host run `shoot 0.25` and confirm potion
  spawn; on a blaze host run `shoot 0 0` (yaw/pitch) and confirm small fireball spawn. Confirm wrong
  signatures (skeleton/witch `shoot yaw pitch`, blaze `shoot potency`), out-of-range potency
  (`<0.1` or `>controlShootMaxPotency`), out-of-range pitch, and non-skeleton/blaze/witch hosts are
  rejected clearly.
- [ ] **Propel gate:** on a minecart host with `controlPropelEnabled=true`, run `propel 1` and confirm
  `K3_MOB_ACTION_OK propel=true` and scaled forward motion (velocity * 0.1 along facing); confirm
  `propel 99` (beyond `controlPropelMax=2`) and non-minecart hosts are rejected clearly.
- [ ] **Targeting/navigation/turn/jump gate:** enable `controlTargetingEnabled=true`; on a compatible
  EntityLiving mob host run `setTarget <playerName>` and `setTarget 1 0 0`, then `setAttackTarget
  <playerName>`/`setAttackTarget 1 0 0`, `setMovementTarget 1 0 0`, `setTurnAngle 90` and
  `toggleJumping`, confirming each prints `K3_MOB_ACTION_OK <action>=true` with the expected target,
  path, normalized turn angle and jump-state effect. Confirm out-of-range offsets, empty/missing
  targets, unreachable paths, non-EntityLiving/non-EntityLivingBase hosts and invalid arguments are
  rejected; confirm override restoration on `enableAI` and all invalidation paths, and that `setTarget`
  name lookup returns a clear false/error when no matching target exists in range.
- [ ] **Module preservation and audit:** set `moduleDenylist=fuzziperipherals:neural_control` (or
  `controlEnabled=false`), restart, and confirm the stored Neural Control Chip entry remains installed and
  inert (disabled/missing module entries are inertly preserved, no auto-prune); restore config and
  confirm the module works again. With `[neural] auditLog=true`, trigger allowed/denied advanced
  actions and confirm structured `[neural] ...` audit log entries (rate-limited denials) are written.
- [ ] **Player K0-K2 regression on Computer 34:** on Computer 34 run
  `/fuzzip/examples/neural_control.lua status` and confirm `K1_NEURAL_CONTROL_STATUS_OK` lists all 54 methods
  and player capabilities `host=player`, then `selftest` -> `K1_NEURAL_CONTROL_SELFTEST_OK`; run K1 `look 90 15`,
  `launch 0 0 0.5`, `swing`, `use 40` with a held item, and `walk 1 0 0 0.5` and confirm
  `K1_NEURAL_CONTROL_ACTION_OK ...=true`. Confirm player `disableAI` is rejected with a clear EntityLiving
  capability error, and advanced gates reject only when set false (K4 opt-out defaults). Confirm `/fuzzip/examples/neural.lua`,
  `neural_glasses.lua`, `neural_modules.lua` and `neural_bay.lua` behavior is unchanged from N5/K0/K2.
- [ ] **Cleanup/restart:** with mob terminal open and AI/targeting overrides active, stop and restart
  the server; confirm no stale host/terminal/override remains, the mob AI is restored, and reattaching/
  reopening the connector works cleanly. Unwear/eject/detach/death/dimension/config-off paths restore all
  AI/look/nav/target/jump overrides as above.
- [ ] Expected K3 markers: `K3_MOB_STATUS_OK`, `K3_MOB_CAPABILITIES_OK`, `K3_MOB_METHODS_OK`,
  `K3_MOB_SELFTEST_OK`/`K3_MOB_SELFTEST_FAILED failures=<n>`,
  `K3_MOB_ACTION_OK <action>=true`/`K3_MOB_ACTION_OK isWalking=true|false`,
  `K3_MOB_ACTION_FAILED <action>=...`, and `K3_MOB_MISSING` when the module is unavailable. K3 player
  checks preserve `K1_NEURAL_CONTROL_STATUS_OK`, `K1_NEURAL_CONTROL_SELFTEST_OK`, `K1_NEURAL_CONTROL_ACTION_OK`,
  `K1_NEURAL_CONTROL_ACTION_FAILED` and `K1_NEURAL_CONTROL_MISSING`.

K3 automated verification: `./gradlew check` green (1,651 unit tests including `NeuralControlExpansionTest`,
`MobNeuralSlotTest`, `MobNeuralHostEventsTest`, `NeuralHostManagerMobTest`,
`NeuralMobTerminalServiceTest`, `NeuralAttachmentSyncMessageTest`, `MobNeuralInterfaceRendererTest`
and `NeuralConfigTest`, plus coverage/checkstyle/spotless/docs verification); `./gradlew gameTestServer`
green at 2384/2384 checks including the new `NeuralMobHostChecks` and updated
`NeuralControlModuleChecks`/`NeuralModuleBayChecks`/`LuaGameChecks`; `./gradlew runServer25 -PsmokeTest`
green with `FUZZIPERIPHERALS_SMOKE_TEST_OK`. Bundled `/fuzzip/examples/neural_control.lua` and
`neural_mob.lua` are packaged for manual validation.

## Neural modules K4 — opt-out defaults and real swing/use world interaction

Manual validation pending on **Neural Computer 34** using the bundled examples
`/fuzzip/examples/neural_control.lua` and `/fuzzip/examples/neural_mob.lua`. K4 flips the five
K3 advanced gates to opt-out defaults of `true` (`controlTeleportEnabled`,
`controlExplodeEnabled`, `controlShootEnabled`, `controlPropelEnabled`,
`controlTargetingEnabled`), adds opt-out `controlSwingAttackEnabled=true` and
`controlUseWorldInteractionEnabled=true`, and makes `swing` attack living entities and `use`
perform real player-host item/world interaction. `[neural] controlEnabled=true` and a physical
Neural Control Chip remain required. Block digging, mob `use`, new AI methods and hybrid CC
side-peripheral exposure are deferred to K5a/K5b/K6 (hard-deferred)/later.

- [ ] Back up `config/fuzziperipherals.cfg`, set `[neural] enabled=true`, `controlEnabled=true`
  and leave all seven boolean K4 gates at their new `true` defaults, restart, wear the claimed
  Neural Interface with a Neural Control Chip installed, and run
  `/fuzzip/examples/neural_control.lua selftest`; confirm `K1_NEURAL_CONTROL_SELFTEST_OK` (the
  default-off gate cases pass as "gate enabled; skipped").
- [ ] **Default-on advanced actions (player host):** with all gates `true`, confirm
  `teleport 1 0 0`, `setTurnAngle 90` and `toggleJumping` print `K1_NEURAL_CONTROL_ACTION_OK` with
  the expected movement/turn/jump effects. On mob hosts (debug connector terminal), confirm the
  K3 action checks now pass with no gate edits: creeper `explode`, skeleton/witch `shoot`,
  blaze `shoot 0 0`, minecart `propel 1`, and targeting/navigation actions print
  `K3_MOB_ACTION_OK <action>=true`.
- [ ] **Player swing (real attack):** hold a sword, aim at a zombie/pig within reach, run
  `swing`; confirm the mob takes damage (health drops, hurt flash) and the swing animation plays.
  Aim at empty air and confirm `swing` still returns `true` with only the animation. Confirm
  swinging at a player with PvP disabled does not damage them.
- [ ] **Mob swing (real attack):** attach a Neural Interface with a Neural Control Chip to a zombie
  (or other mob), open its terminal with the debug connector, aim it at a pig within 3 blocks
  with `look`, run `swing`; confirm the pig takes damage. Confirm a tamed wolf is not attacked.
- [ ] **Player use (real interaction):** hold a bow with arrows in inventory and run `use 20`;
  confirm an arrow is fired. Hold an apple (hunger below full) and run `use 40`; confirm the
  apple is consumed and hunger rises. Hold a block item, aim at a replaceable/placeable surface
  and run `use 10`; confirm the block is placed. Aim at a chest/crafting table and run
  `use 10`; confirm no GUI opens. Hold a non-use item (e.g. a torch) and run `use 10`; confirm
  the right-click effect occurs. Run `use 10` with an empty hand and confirm it returns `false`.
- [ ] **Opt-out checks:** set each boolean gate to `false` one at a time and restart:
  `controlTeleportEnabled=false` rejects `teleport` with a clear disabled error;
  `controlExplodeEnabled=false` rejects `explode`; `controlShootEnabled=false` rejects
  `shoot`; `controlPropelEnabled=false` rejects `propel`; `controlTargetingEnabled=false`
  rejects `setTarget`/`setAttackTarget`/`setMovementTarget`/`setTurnAngle`/`toggleJumping`;
  `controlSwingAttackEnabled=false` makes `swing` animation-only (no damage); and
  `controlUseWorldInteractionEnabled=false` makes `use` animation-only (no arrow, no apple
  consumption). Restore all gates to `true` afterwards.
- [ ] **K0-K3 regressions:** repeat the K3 selftest and one K2 Peripheral Bay `list`/`wrap` run;
  confirm no behavior change apart from the new K4 defaults.

## Neural modules K5a — block digging and capability-based mob use

Manual validation pending on **Neural Computer 34** using the bundled examples
`/fuzzip/examples/neural_control.lua` and `/fuzzip/examples/neural_mob.lua`. K5a adds dedicated
server-side block digging (`dig(duration)` / `stopDigging()`; `swing` remains entity-only) behind
opt-out `controlDiggingEnabled=true` with `controlDigMaxDuration=200` (range 1-1200), and extends
`use(duration)` to mob hosts through explicit item capability handlers (food consumption and bow
release) behind opt-out `controlMobUseEnabled=true`. Hardness-zero blocks break immediately; other
blocks require enough active dig time for vanilla hardness/tool progress, apply tool durability and
vanilla drops, and deny protected, adventure/no-edit and unbreakable blocks without mutation. Mob
use is limited to capability items; unsupported items reject clearly and an empty hand returns false.
K5b AI/host-control methods are implemented; K6 external-mod capabilities are hard-deferred and
hybrid CC side exposure remains deferred.

- [ ] Back up `config/fuzziperipherals.cfg`, set `[neural] enabled=true`, `controlEnabled=true`,
  leave `controlDiggingEnabled=true`, `controlDigMaxDuration=200` and `controlMobUseEnabled=true`,
  restart, wear the claimed Neural Interface with a Neural Control Chip, and run
  `/fuzzip/examples/neural_control.lua selftest`; confirm `K1_NEURAL_CONTROL_SELFTEST_OK` (dig duration
  rejection cases pass).
- [ ] **Player dig (instant hardness-zero):** place a hardness-zero full block such as TNT within
  reach, aim at it (or look at any hardness-zero block), and run
  `/fuzzip/examples/neural_control.lua dig 10`; confirm `K1_NEURAL_CONTROL_ACTION_OK dig=true`, the block
  becomes air immediately, and its item drops.
- [ ] **Dig animation visibility:** with a second player watching the digging host (or watching the
  host while the terminal is open on another client), start a hard-block `dig` and confirm the
  host's arm/item swing animation and block-cracking stages are visible; stop/expire the dig and
  confirm the cracking overlay clears.
- [ ] **Player dig (hardness/tool progress):** aim at a stone block with a pickaxe and run
  `dig 100`; confirm `K1_NEURAL_CONTROL_ACTION_OK dig=true` and that the block breaks after enough active
  dig time with stone drops and one point of pickaxe durability. Confirm a wrong tool or bare hand
  breaks noticeably slower, and `dig 10` on a hard block expires without breaking it.
  Use `stopDigging` during an active dig; confirm `K1_NEURAL_CONTROL_ACTION_OK stopDigging=true` and the
  block remains. Confirm `swing` still only attacks entities and never digs blocks.
- [ ] **Dig denial and opt-out:** aim at bedrock and run `dig 10`; confirm a clear `unbreakable`
  error and no block change. Test a protected block (permission provider/spawn protection) or
  adventure/no-edit mode and confirm a clear `protected` / `adventure or no-edit` error, no block
  change and no drop. Set `controlDiggingEnabled=false`, restart, and confirm `dig 10` rejects with
  a clear `disabled` error; restore `true`.
- [ ] **Mob use (food and bow capabilities):** attach a Neural Interface with a Neural Control Chip to a
  pig/zombie (for example `/summon EntityZombie ~ ~ ~ {Equipment:[{id:"minecraft:cooked_beef",Count:2}]}`),
  damage it, open its terminal with the held debug Neural Debug Connector within 8 blocks, and run
  `/fuzzip/examples/neural_mob.lua use 40`; confirm `K3_MOB_ACTION_OK use=true`, one food item is
  consumed and health increases. Equip a bow and run `use 20`; confirm an arrow fires and bow
  durability increases. Equip an unsupported item (for example a stick) and run `use 10`; confirm a
  clear `not supported` error; with an empty hand confirm `use 10` returns `false`.
  Set `controlMobUseEnabled=false`, restart and confirm `use 40` rejects with a clear `disabled`
  error; restore `true`.
- [ ] **Dig lifecycle and regressions:** start `dig 100` on stone, then unwear/eject the interface,
  remove the Neural Control Chip, or disable `controlEnabled`; confirm active digging stops and the
  block remains unchanged. Repeat the K4 swing/use checks and K3 selftest; confirm no regressions
  apart from the two new fixed methods and mob capability use.

## Neural modules K5b — AI and host-control expansion

Manual validation pending on **Neural Computer 34** using the bundled examples
`/fuzzip/examples/neural_control.lua` and `/fuzzip/examples/neural_mob.lua`. K5b expands the
neural control module to **54 fixed methods** (all K5b methods remain on the Neural Control Chip) with all new
boolean gates opt-out true: `controlMovementControlEnabled=true`,
`controlCombatControlEnabled=true`, `controlCapabilitiesEnabled=true`,
`controlVitalsEnabled=true`; numeric `controlVitalsMaxAmount=20.0` (1-100),
`controlFollowMaxDistance=16.0` (1-64) and `controlGuardMaxRadius=32.0` (1-64). K6
external-mod capability registration is hard-deferred and K7 items remain excluded.

- [ ] Back up `config/fuzziperipherals.cfg`, set `[neural] enabled=true`, `controlEnabled=true`,
  leave all K5b gates at their `true` defaults and numeric keys at the defaults above, restart, wear
  the claimed Neural Interface with a Neural Control Chip installed, and run
  `/fuzzip/examples/neural_control.lua status`; confirm `K1_NEURAL_CONTROL_STATUS_OK` lists all 54
  fixed methods. Run `/fuzzip/examples/neural_control.lua selftest` and confirm
  `K1_NEURAL_CONTROL_SELFTEST_OK` (new invalid-argument cases pass).
- [ ] **Read-only queries (player host):** run `getHealth`, `getPosition`, `getLook`,
  `getVelocity`, `getEquipment held` (after holding an item), `getAttackTarget`, `getVehicle`,
  `isOnGround`, `isInWater`, `isBurning`, `isAlive` and `isAIEnabled`; confirm each prints
  `K1_NEURAL_CONTROL_ACTION_OK <name>=...` with the expected values and consumes no action budget.
  Confirm `getEquipment invalid` rejects with a clear slot error and an empty slot returns nil.
- [ ] **Movement and steering (player host):** run `stop` after `launch`/`walk` and confirm
  horizontal motion stops; `jump` while on ground and confirm upward motion; `lookAt <x> <y> <z>`
  and confirm view turns toward the point (clamped by `controlLookMaxPitch`); `sneak true`/`false`
  and `sprint true`/`false` and confirm sneaking/sprinting states change.
- [ ] **Mob movement and steering:** attach a Neural Interface with a Neural Control Chip to a pig or
  zombie, open its terminal with the debug connector within 8 blocks, and run `jump`, `stop`,
  `lookAt <x> <y> <z>`, `follow <playerName|entityId> [distance]`, `guard <radius>`,
  `guard <x> <y> <z> <radius>`, `sneak true`, `sprint true`, `mount <entityId>` and
  `dismount`; confirm `K3_MOB_ACTION_OK <action>=true` with the expected movement/pathing/riding
  effects and that `stop` clears follow/guard. Run `enableAI` and confirm follow/guard, sneak and
  sprint overrides restore. Confirm out-of-range/invalid radius/distance/arguments reject clearly.
- [ ] **Combat:** on a mob host terminal, run `attack <playerName|entityId>` against a mob within
  melee reach and confirm it takes damage; confirm the mob host cannot attack its owner, PvP-off
  players are protected, tamed mobs are not attacked and out-of-reach targets return false.
  Run `ignite 5` and confirm the host burns; run `extinguish` and confirm it clears. Confirm
  `ignite 0`/`ignite 61` reject. Set `controlCombatControlEnabled=false`, restart, and confirm
  `attack`/`ignite`/`extinguish` reject with clear disabled errors; restore `true`.
- [ ] **Vitals:** on a player host set health below max (or use a disposable mob host) and run
  `damage 5`, confirming health drops; run `heal 5` and confirm health rises (clamped to max).
  Confirm `damage 0`, `damage 21` and `heal -1` reject. Set `controlVitalsEnabled=false`,
  restart, and confirm both reject with a clear disabled error; restore `true`. Optional: on a
  disposable mob host run lethal `damage 20` and confirm normal death drops the interface stack.
- [ ] **Capabilities:** test each supported host: tamed wolf/ocelot `sit true`/`false`; cow or pig
  `love`/`endLove`; pig/cow `setBaby true`/`grow`; adult unsheared sheep `shear` (drops wool;
  second call returns false); wolf and zombie pigman `setAngry true`/`false`; creeper
  `setPowered true`/`false` (then `explode` radius reflects powered state); any EntityLiving
  `setPersistent true`/`false`. Confirm committed state persists after unwear/removal, unsupported
  hosts reject with clear capability errors, and `controlCapabilitiesEnabled=false` (restart)
  rejects capability actions as disabled; restore `true`.
- [ ] **Shoot/propel extensions:** on a ghast host run `shoot 0.5` and confirm a large fireball
  spawns; on a snow golem host run `shoot 0.5` and confirm a snowball spawns; both reject the
  yaw/pitch form and out-of-range potency. On a boat host run `propel 1` and confirm forward motion;
  existing skeleton/witch/blaze/minecart behavior remains unchanged.
- [ ] **Opt-out and regressions:** set `controlMovementControlEnabled=false`, restart, and confirm
  `stop`/`jump`/`lookAt`/`follow`/`guard`/`sneak`/`sprint`/`mount`/`dismount` reject
  with clear disabled errors; restore `true`. Run the K5a selftest, K4 swing/use checks and K3
  selftest; confirm no regressions apart from the new methods and opt-out gates.

## Remote Neural Links

Manual validation pending on **Neural Computer 34** using the existing neural interface and mob host
items. K7 adds exclusive owner-only remote Neural Links: a physical `fuzziperipherals:neural_link`
module on both a worn player controller and an attached mob endpoint, local owner-only pairing in the
Neural Links GUI (id 54, default key `L`) with multi-host list/unpair and nearby candidates, and a
remote mob terminal opened through the existing mob terminal session service with no debug connector
and no post-pair range limit. Config defaults: `[neural] enabled=true`, `linkEnabled=true`
(opt-out master gate), `linkMaxEndpoints=8` (range 1-32), `linkPairRange=8.0` (range 1.0-32.0).
Automated validation passed: `./gradlew check` (1,733 unit tests),
`./gradlew gameTestServer` (2,451/2,451 checks) and `./gradlew runServer25 -PsmokeTest`
(`FUZZIPERIPHERALS_SMOKE_TEST_OK`).
Sharing grants, cross-player access, player-to-player remote access, multi-host/swarm leases and K6
remain deferred; the debug connector remains debug-only local (8 blocks, connector held).

- [ ] Back up `config/fuzziperipherals.cfg`, set `[neural] enabled=true`, `crafting=true`,
  `linkEnabled=true`, `linkMaxEndpoints=8`, `linkPairRange=8.0` (defaults) and leave
  `debugConnectorEnabled=false` (debugging-only opt-in), restart, and confirm the `neural` config
  category shows the new keys with the descriptions/ranges and clearly labeled debugging flag. Wear the
  claimed player Neural Interface in the Baubles brain/head slot so Neural Computer 34 is active.
- [ ] Craft the **Neural Link Module** (`fuzziperipherals:neural_link`) using the shaped recipe
  `IRI / RDR / IRI` (iron ingots around redstone dust with a diamond in the center; requires
  `[neural] crafting=true`); confirm the display name/tooltip and that the crafted stack is fresh
  with no copied NBT. Obtain two additional Neural Interfaces for the two mob endpoints.
- [ ] Before attaching, install a Neural Link Module in a stored module slot on the player Neural
  Interface and on each mob Neural Interface using the Neural Module Bay (right-click while holding a
  claimed owned interface); confirm the module entries persist across close/reopen and that the mob
  interface is prepared and claimed (owner-claimed/owned) before attaching.
- [ ] Attach a prepared mob Neural Interface (with a Neural Link Module installed) to a pig by
  right-clicking it while holding the claimed interface; repeat with a second mob (for example a
  sheep). Confirm the mob hosts activate and no debug connector is in hand.
- [ ] Press `L` (Controls -> FuzziPeripherals -> Open Neural Links) while wearing the player controller
  with its Link Module; confirm GUI id 54 titled `Neural Links` opens with **Paired Hosts** and
  **Nearby Hosts** sections and Refresh. Confirm both nearby owned mob hosts appear in Nearby Hosts
  with their names/labels. If more than 8 paired hosts exist (with `linkMaxEndpoints` raised), confirm
  Paired Hosts paginates with Prev/Next and the `Page n/m` label.
- [ ] Click **Pair** on the pig in Nearby Hosts; confirm chat feedback `Paired Neural Link with ...`,
  the pig appears under Paired Hosts with status `Ready`, and unpair/pair does not require the debug
  connector. Click **Pair** on the second mob; confirm multiple paired hosts are listed, each with
  Open and Unpair and its own status.
- [ ] On the worn controller's terminal (for example Computer 34 with the controller worn), confirm the module's Lua surface reports `controller` and the current stored link count, for example run `print(neural.getModule("fuzziperipherals:neural_link").getRole(), neural.getModule("fuzziperipherals:neural_link").getLinkCount())` and confirm `controller 2` after pairing two hosts. Open a paired mob host's terminal remotely, run the same expression, and confirm `endpoint 1` while paired (after unpairing, reopen the mob terminal with the debug connector within 8 blocks to confirm `endpoint 0`). Confirm `getLinkCount`/`getRole` are the only two module methods and no pairing/terminal Lua methods exist.
- [ ] Move more than 8 blocks (`> linkPairRange`) from an unpaired nearby mob host and press Refresh;
  confirm it no longer appears in Nearby Hosts, and that attempting to pair an out-of-range host is
  rejected with `Move closer to pair that neural host.`/no link created. Confirm pairing a mob owned
  by another player (tamed/owned by a second player) or not controlled by you is rejected with
  `You do not control this neural host.` and no reciprocal records are written. With a second player
  wearing their own controller Neural Interface and Neural Link Module, confirm they cannot pair or
  open your mob host and your paired host does not appear in their Paired or Nearby lists.
- [ ] With a fresh controller (or after unpairing existing links), set `linkMaxEndpoints=1` (or 2),
  restart, pair up to the limit, then attempt another pair; confirm the clear full-capacity chat
  feedback `This Neural Link Module is full (...)` and no partial write. Re-pairing an already paired
  mob still replaces its record without exceeding the limit. Restore `linkMaxEndpoints=8`.
- [ ] Click **Unpair** on a paired host; confirm chat feedback `Unpaired Neural Link with ...`, the
  row disappears from Paired Hosts, the loaded endpoint's reciprocal `getLinkCount()` returns `0`,
  any live session for that link closes, and the unpaired candidate reappears in Nearby Hosts.
- [ ] **Remote terminal:** move far away in the same dimension (well over 8 blocks, with no Neural
  Debug Connector in hand), press `L`, confirm the paired host still shows `Ready`, click **Open**,
  and confirm the mob host's terminal opens through the existing mob terminal session service and
  accepts commands. Confirm no range restriction applies after pairing while the target remains in
  the same dimension, loaded, owner-controlled and active.
- [ ] **Debug connector path regression:** with `debugConnectorEnabled=false` confirm the Neural
  Debug Connector item is absent/inert and remote link terminals still work. Then set
  `debugConnectorEnabled=true`, restart, hold the Neural Debug Connector, right-click the mob host
  within 8 blocks and confirm its terminal still opens locally (GUI id 53); move beyond 8 blocks or
  drop the connector and confirm the debug connector path rejects with its existing range/message
  behavior. Confirm the remote link path still opens without the connector when paired. Restore
  `debugConnectorEnabled=false` afterward.
- [ ] **Unavailable/unloaded host states:** with the paired mob host chunk unloaded (or while you are
  in another dimension), press Refresh and confirm its Paired Host row shows `Unloaded` and Open is
  disabled; a direct/duplicate Open request is denied with `That paired neural host is not loaded in
  your dimension.`. With the host loaded in your dimension but inactive/dead, or its Link Module
  removed or reciprocal record mismatched, confirm the row shows `Unavailable`, Open is disabled, and
  a direct/duplicate Open request gives the corresponding clear message (for example `That paired
  neural host is not active.`, `That mob no longer has a valid Neural Link Module.` or `That Neural
  Link is no longer reciprocal. Unpair and pair it again.`).
- [ ] **Invalidation - module removal/data clear:** with a remote terminal open, unwear the
  controller interface; confirm the terminal closes and pairing/opening stops. While holding the
  interface, open the Neural Module Bay, remove the Neural Link Module (the module entry and its
  stored link data are removed), and confirm `neural.getModule("fuzziperipherals:neural_link")` is
  absent when worn and pressing `L` does not open pairing. Reinstall a Neural Link Module, rewear,
  and confirm you must pair again (fresh module has no links); repeat pairing two hosts and confirm
  operation resumes. Repeat the equivalent flow on a mob endpoint interface: sneak-eject it (remote
  session closes), remove its Link Module via Module Bay while holding it, reinstall/reattach, and
  confirm the endpoint is unavailable until paired again.
- [ ] **Invalidation - unwear/detach/unpair:** open a remote terminal, then unwear the controller
  interface; confirm the terminal closes and pairing/opening stops. Reopen, then sneak-eject/detach
  the mob endpoint interface; confirm the terminal closes and the host becomes unavailable. Reopen
  again and unpair the host from the GUI; confirm the terminal closes immediately.
- [ ] **Invalidation - death/unload/logout/dimension:** open a remote terminal and confirm it closes
  on each path: mob host death (including normal interface drop), mob host chunk unload/host unload,
  owner logout/login, owner dimension change, and world/server stop-restart (no stale paired session
  reopens until explicitly reopened). Confirm the config path below also closes sessions.
- [ ] **Invalidation - config opt-out:** set `[neural] linkEnabled=false`, restart; confirm pressing
  `L` does not open the Neural Links GUI, pairing/opening are denied with clear messaging, any open
  remote link session closes, and `neural.getModule("fuzziperipherals:neural_link")` is absent/stale
  handles fail. Set `linkEnabled=true`, restart, and confirm existing stored pairings work again.
- [ ] **Remote control regression:** through a remote mob terminal opened via **Open**, run existing
  K3/K5 checks from `/fuzzip/examples/neural_mob.lua` (for example `status`, `selftest`, `methods`,
  `look` and representative supported action commands such as `walk`, `getHealth`, `isWalking`,
  `dig`/`use` where supported) and confirm existing control gates/configs still apply (for example
  `controlEnabled=false` or individual opt-out gates still reject with clear disabled errors, and
  action budgets/cooldowns/cleanup are unchanged).
- [ ] **Existing regression suites:** confirm bundled `/fuzzip/examples/neural.lua`,
  `neural_glasses.lua`, `neural_modules.lua`, `neural_bay.lua`, `neural_control.lua` and
  `neural_mob.lua` remain present and unchanged/working; no new Lua example is required for K7
  beyond the generated `neural_link` reference page example. Confirm K0/K1/K2/K3/K4/K5a/K5b neural
  checks still pass unchanged.

## Item selector

Manual validation complete on **Computer 55** in Test World using `selector_selftest.lua`,
`selector_visual.lua`, `selector_events.lua`, `item_selector.lua` and `item_selector_checklist.txt`
in `run/client/saves/Test World/computer/55/`; displayed items render at full brightness. Automated
coverage lives in `BlockItemSelectorTest`, `SelectorOrientationTest`, `SelectorLayoutTest`,
`TileItemSelectorTest`, `ItemSelectorAdapterTest`, `ContainerItemSelectorTest`,
`TileItemSelectorRendererTest`, `SelectorResourceTest`, `ItemSelectorConfigTest` and
`ItemSelectorModuleTest`, plus game test `ItemSelectorChecks` and `RecipeChecks` gating. Config defaults:
`[item_selector] enabled=true`, `crafting=true`. Recipe: shaped `IGI / GSG / IGI` with `I` =
`ingotIron`, `G` = `paneGlass`, `S` = `dustRedstone` ore dictionary entries.

- [x] Confirm the default config shows `[item_selector] enabled=true` and `crafting=true`, and that
the recipe book/NEI displays the iron ingot, glass pane and redstone dust `IGI / GSG / IGI` recipe
(not the old OpenPeripheral recipe). Craft the block and confirm the block/item name, tooltip and
inventory preview icon render correctly.
- [x] Place the selector against a floor, wall and ceiling and from different player yaw/pitch angles;
confirm placement uses the 12-direction metadata order (0-11), the front/display face is local +Y,
the block uses the stone step sound and hardness 1.0 (`ground` material), and the front, side and
bottom textures (`item_selector.png`, `item_selector_side.png`, `item_selector_bottom.png`) map
correctly. Right-click with a tool (for example a wrench or pickaxe that calls `rotateBlock`) and
confirm it rotates predictably among the 12 orientations.
- [x] Right-click the block outside the displayed grid; confirm the Item Selector GUI opens with the
localized title, grid indicator (`empty`/`1x1`/`2x2`/`3x3`) and tiered slot backgrounds. Confirm
right-clicking a displayed item fires the click event path instead of opening the GUI, and that
sneak-right-click does nothing.
- [x] Hover displayed items in the world and confirm the selection outline matches the hovered 3D
slot box and orientation; confirm empty visible slots show no item and clicking an empty slot or
clicking outside the visible slots does not fire `slot_click`.
- [x] In the GUI, left-click a slot with an item on the cursor and confirm the ghost slot shows the
item at count 1; left-click with an empty cursor clears it. Right-click a slot and confirm the same
set/clear behavior appropriate to the button. Confirm the held stack and inventory are never
consumed or modified.
- [x] In creative mode, middle-click/pick-block a ghost slot and confirm the item is cloned to the
cursor at the item's max stack size. Confirm shift-click, dragging items between slots and
hopper/automation insertion are blocked (the tile is not an `IInventory` and exposes no automation).
- [x] From Lua, call all six methods and confirm each returns the documented shape: `getSlot(slot)`
returns an item table or `nil`; `getSlots()` returns a sparse table keyed by 1-based slot number with
non-empty slots only; `setSlot(slot[, item])` returns boolean `true` (copies item, shows count 1, `nil`
clears); `setSlots(items)` returns boolean `true` (replaces all nine slots, missing entries clear,
whole-number keys 1-9 accepted, fractional/non-number keys rejected with a clear error); `clear()`
returns boolean `true`; `getGridSize()` returns 0 empty, 1 for one item in slot 1, 2 for 2x2
(slots 1/2/4/5) and 3 for 3x3.
- [x] Verify returned item tables include both the OpenPeripheral-compatible keys (`id`, `name`,
`mod_id`, `display_name`, `raw_name`, `qty`, `dmg`, `max_dmg`, `max_size`, optional `health_bar`) and
the current aliases (`registryName`, `displayName`, `count`, `damage`, `maxStackSize`). Pass input
tables using `id`/`name`, `count`/`qty` and `damage`/`dmg`; confirm `count` and `damage` take
precedence when both forms are present.
- [x] With a computer attached, right-click a displayed slot and confirm the `slot_click` event
receives two arguments: the 1-based slot number and the computer attachment/peripheral name (for
example `5` and `"right"`). Confirm empty visible slots, sneak-clicks and clicks outside visible
slots do not fire the event.
- [x] Confirm grid sizing and ordering in both the GUI and the world: empty slots show grid 0; one
item in slot 1 shows grid 1; items in the 2x2 slots (1/2/4/5) show grid 2; any item in slots
3/6/7/8/9 forces grid 3. Confirm world-rendered items align with the GUI slot order and use the
correct per-grid scale/center and orientation transform.
- [x] Verify NBT persistence: place items in several slots, save/reload the world or unload/reload
that chunk, and confirm canonical `Stack0`..`Stack8` tags are written, stale keys are cleared when
slots become empty, and loaded stacks normalize to count 1. In a test world, edit tile NBT to use
legacy `slot0`..`slot8` keys only (and a malformed canonical `StackN`) and confirm the selector loads
the legacy slot with fallback and then rewrites canonical `Stack0`..`Stack8` only.
- [x] Break the selector and confirm only the selector block item drops; no displayed ghost items
drop and the original items are not duplicated or lost. Confirm the tile loads a stored item stack
with count > 1 as count 1 only (no duplication).
- [x] Config gates: set `[item_selector] enabled=false`, restart, and confirm the block, recipe,
peripheral, renderer/highlight registration and creative entry are unavailable/inert. Restore
`enabled=true`, set `crafting=false`, restart, and confirm the block/peripheral still work but the
recipe is absent.

## Examples

- [ ] Mount `/fuzzip` on a computer and run `/fuzzip/examples/sensor.lua`, `environment_sensor.lua`, `player_interface.lua`, `teleporter.lua` and `tool_manipulator.lua` with the matching peripheral attached.
- [ ] Run `computer_upgrade.lua` and confirm the item instructions are clear.
- [x] Run `/fuzzip/examples/item_selector.lua` on an enabled item selector (`enabled=true`) and confirm it finds/wraps the selector, sets two slots, prints grid/slot info, clears, and prints the clear result without looping.
- [ ] Run `/fuzzip/examples/glasses.lua` on a linked glasses host and confirm it prints the surface object count and draws the sample surface.
- [ ] Run `/fuzzip/examples/neural.lua` and `/fuzzip/examples/neural_glasses.lua` on Neural Computer 34 (see the N5 checklist above).
- [ ] Run `/fuzzip/examples/neural_control.lua` with `controlEnabled=true` and an installed Neural Control Chip on Neural Computer 34 (see the K1/K2/K3/K5a checklists above; K5a adds `dig`/`stopDigging` and mob capability use).
- [ ] Run `/fuzzip/examples/neural_bay.lua` with a Peripheral Bay installed on Neural Computer 34 (see the K2 checklist above).
- [ ] Run `/fuzzip/examples/neural_mob.lua` on a mob host terminal opened with the held debug Neural Debug Connector within 8 blocks (see the K3 checklist above).
- [ ] Run `/fuzzip/examples/glasses_widgets.lua` with widgets enabled (the default), click/type in capture, and confirm widget events print and cleanup runs after the timer.
- [ ] Run `/fuzzip/examples/glasses_world.lua` with world rendering enabled (the default) and confirm the wearer-relative world scene appears.
- [ ] Confirm `teleporter.lua` only moves a turtle when called with the `teleport` argument.

## TTS and local-model Lua helpers

These helpers require external services and therefore cannot be exercised by the automated game suite:

- [ ] Start FuzziTTS/Piper/ffmpeg, whitelist the endpoint host in ComputerCraft, and run `/fuzzip/examples/tts.lua` with a speaker. This uses ComputerCraft's built-in `cc.audio.tts`, not a FuzziPeripherals TTS helper.
- [ ] Confirm `cc.audio.tts.speak()` streams DFPWM without dropping audio and speaker backpressure is handled.
- [ ] Change language/voice/volume and confirm the service response matches; test a bad endpoint and confirm a clean Lua error.
- [ ] Start Ollama or an OpenAI-compatible local server, configure `/fuzzip/localai`, and run `/fuzzip/examples/localai.lua`.
- [ ] Confirm `localai.models()`, `localai.ask()`, multi-turn `localai.new()` sessions, history trimming and `reset()` work.
- [ ] Confirm missing HTTP, bad JSON, non-2xx responses, model errors and missing endpoint/model produce useful errors without hanging.

