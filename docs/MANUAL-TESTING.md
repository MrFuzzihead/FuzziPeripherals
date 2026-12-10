# Manual Testing — Current Validation Queue

> **Living file.** This contains only checks that the automated suite cannot prove on its own.
> Record completed evidence in the relevant status/commit, then clear this file for the next queue.

Current validation queue: **peripheral rack and pocket container client/GUI lifecycle**, **NEI turtle-upgrade rendering**, **config GUI**, the new P2 module categories, and the remaining **player interface permission, transfer and PIM paths**

Automated baseline: `./gradlew check`, `./gradlew gameTestServer` — **313 unit tests**, **1497/1497 game checks**

The CoFH RF, IC2 EU, vanilla note-block and teleporter checks were validated in-game and removed from this queue. The vanilla adapter batch and Shears/XP upgrades are covered by unit and real-block game tests; no manual validation is required.

## Examples

- [ ] Mount `/fuzzip` on a computer and run `/fuzzip/examples/sensor.lua`, `environment_sensor.lua`, `player_interface.lua`, `teleporter.lua` and `tool_manipulator.lua` with the matching peripheral attached.
- [ ] Run `computer_upgrade.lua` and confirm the item instructions are clear.
- [ ] Run `item_selector.lua` with the deferred block disabled and confirm it reports the block is unavailable rather than throwing.
- [ ] Confirm `teleporter.lua` only moves a turtle when called with the `teleport` argument.

## Peripheral rack

Automated coverage already checks the block/tile, module insertion, invalid-module rejection, NBT round-trip, `list`/`wrap`, wrapper method names, container slot validation and module dropping. These client/UI and real-computer paths still need manual validation:

- [ ] Place a peripheral rack and right-click it. Confirm the block icon, GUI texture, title, six module slots and player inventory align correctly.
- [ ] Insert a debug or sensor block item through the GUI. Close and reopen the GUI; confirm the module remains.
- [ ] Shift-click modules from the player inventory into the rack and back out. Confirm no module is duplicated or lost.
- [ ] Remove a module through the GUI, then reinsert it. Confirm the contained module is recreated.
- [ ] Insert a non-peripheral block through the GUI and confirm it is rejected.
- [ ] Insert a chest and a generic energy/inventory block and confirm they are rejected: they are not registered rack modules.
- [ ] Insert a computer or turtle and confirm it is rejected without crashing the server.
- [ ] Insert a wireless modem and an ender modem. Confirm both are accepted and their modem methods are available through `wrap`.
- [ ] Insert a wired modem, disk drive, monitor, printer, redstone relay, speaker and chat box. Confirm each is rejected: detached blocks would have no live network/display/disk/GUI/world connection.
- [ ] From a real computer, call `list()`, `getTypes()` and `getCapacity()`:

```lua
local rack = peripheral.wrap("left")
assert(rack, "No rack")
for _, module in ipairs(rack.list()) do
    print(module.index, module.type, module.name)
end
print("capacity", rack.getCapacity())
print("types", table.concat(rack.getTypes(), ","))
```

- [ ] Wrap an actual module with `wrap(1)` or `wrap("debug_peripheral")`, call a real method through the returned object, then remove that module and confirm the old wrapper throws `Peripheral module was removed from the rack` instead of continuing against stale state.
- [ ] Save and reload the world. Confirm rack contents and module-specific NBT survive.
- [ ] Break the rack. Confirm every stored module drops and can be reinserted.
- [ ] Confirm contained FuzziPeripherals/adapter module tiles tick while the rack is loaded. Disable `peripheral_rack.tick_modules`, restart, and confirm they stop ticking. The wireless modem module is intentionally not ticked while detached.
- [ ] Test with at least one adapter-backed module (sensor/player interface) and one direct `IPeripheral` module if available.

## Ridable turtle

The upgrade, entity registration, spawn path and Lua method surface are game-tested. These client and riding paths remain manual:

- [ ] Craft and equip the Ridable turtle upgrade (saddle). Confirm the turtle adjective/icon and NEI recipe appear.
- [ ] Hold a stick or carrot on a stick, or hold left control, and right-click the turtle. Confirm the mount entity appears and can be entered.
- [ ] Ride with W/A/D/S/X. Confirm forward/turn/up/down, fuel consumption, air-only movement and turtle direction stay in sync.
- [ ] Call `getEntity()`, `mountNearbyEntity()`, `unmount()` and `up()` from a computer and confirm the Lua results match the visible rider/mount.
- [ ] Dismount, log out and reconnect, then confirm the entity and rider state recover or clean up correctly.
- [ ] Remove the upgrade and confirm the mount entity disappears; break the turtle and confirm no orphan entity remains.
- [ ] Confirm the client renderer, texture, nametag/riding offset and collision hitbox look correct.

## TTS and local-model Lua helpers

These helpers require external services and therefore cannot be exercised by the automated game suite:

- [ ] Start FuzziTTS/Piper/ffmpeg, whitelist the endpoint host in ComputerCraft, and run `/fuzzip/examples/tts.lua` with a speaker. This uses ComputerCraft's built-in `cc.audio.tts`, not a FuzziPeripherals TTS helper.
- [ ] Confirm `cc.audio.tts.speak()` streams DFPWM without dropping audio and speaker backpressure is handled.
- [ ] Change language/voice/volume and confirm the service response matches; test a bad endpoint and confirm a clean Lua error.
- [ ] Start Ollama or an OpenAI-compatible local server, configure `/fuzzip/localai`, and run `/fuzzip/examples/localai.lua`.
- [ ] Confirm `localai.models()`, `localai.ask()`, multi-turn `localai.new()` sessions, history trimming and `reset()` work.
- [ ] Confirm missing HTTP, bad JSON, non-2xx responses, model errors and missing endpoint/model produce useful errors without hanging.

## Motion detector pocket upgrade

Registration and the peripheral surface are game-tested; the event path is unit-tested. These in-game paths remain manual:

- [ ] Craft the motion detector and install it on a pocket computer.
- [ ] Hold the pocket computer and run a loop over `locationChanged`, `rotationChanged`, `worldChanged`, `blockHit` and `rightClick`. Confirm deltas, look angles, dimension IDs and interaction events are sensible.
- [ ] Confirm no events are emitted while the computer is in a chest, dropped, or the player is logged out.
- [ ] Confirm detaching the upgrade removes the event listener and does not leak events.
- [ ] Confirm the item name, texture, recipe and pocket-upgrade adjective render correctly in NEI/client.

## Railcraft ticket machine

The block, adapter, NBT, recipe registration and real Railcraft ticket creation are game-tested. These GUI/visual paths remain manual:

- [ ] Craft and place the ticket machine. Confirm its front texture changes when the output slot contains a ticket.
- [ ] Open the GUI and confirm the paper, ink and output slots, labels, player inventory and shift-click behavior.
- [ ] Insert paper and black dye, call `createTicket("My Base", 4)` from a computer, and confirm four valid routing tickets appear with the machine owner and destination.
- [ ] Confirm non-paper, non-black-ink and non-ticket items are rejected by the GUI and sided automation.
- [ ] Break the machine and confirm all three slots drop and can be recovered.
- [ ] Save/reload and confirm the owner, slots and full/empty texture state persist.

## MFR machines and writing desk

MFR deep storage, representative machine resolution and the Mystcraft v2 writing desk are game-tested. These real interaction paths are not:

- [ ] Place an MFR auto-anvil, auto-disenchanter, auto-enchanter, auto-jukebox, auto-spawner, chronotyper, chunk loader, ejector and harvester. Confirm each resolves to its `mfr_*` type and the getter returns the GUI's current value.
- [ ] Toggle each setting through Lua and reopen the machine GUI; confirm the change persists.
- [ ] Fill an MFR deep-storage unit; confirm `getStoredItems()` returns the item table and `getMaxStoredItems()` matches the configured capacity.
- [ ] Catch a mob in an MFR Safari Net, inspect it through an inventory peripheral, and confirm the `safari_net` metadata shows type and captured entity.
- [ ] Place a Mystcraft writing desk with ink and notebooks. Confirm `getMaxNotebookCount()`, `getNotebookName()`, `getNotebookSize()`, `getNotebookStackInSlot()` and `getLastNotebookSlot()` match the desk GUI.
- [ ] Use `pushNotebookPage`/`pullNotebookPage` against an adjacent chest and confirm pages move without loss or duplication.
- [ ] Put a symbol page in a notebook and call `writeSymbol`; confirm the desk surface receives the symbol and consumes ink as expected.
- [ ] Inspect Mystcraft symbol pages, link panels, linkbooks and agebooks through an inventory peripheral and confirm `symbol`, `link_panel` and `myst_book` metadata.
- [ ] Place a Tinkers' Mechworks drawbridge; confirm `hasExtended()` and `getPlacementDirection()` follow the block state.

## EnderStorage client and linking

The adapter and frequency round-trip are automated. These visual/linking paths are not:

- [ ] Place an EnderStorage chest and tank. Confirm the frequency/colour GUI still renders and links correctly.
- [ ] Set frequency/colours through the GUI, then read them through the adapter.
- [ ] Set a frequency through `setFrequency`/`setColors` and confirm the chest/tank updates and links to a matching frequency.
- [ ] Confirm invalid frequency and colour inputs return Lua errors without changing the block.

## ComputerCraft item metadata

The computer item metadata is game-tested; turtle, disk and printout providers are unit-tested. Manually inspect real items:

- [ ] Inspect a computer, turtle, floppy/disk and printed page in an inventory or NEI. Confirm the `computer`, `turtle`, `disk` and `printout` metadata is present and the client does not error.
- [ ] Confirm a printout's title/pages/text and a turtle's left/right upgrade and fuel values match the item.

## Compass and sign-reader turtle upgrades

Server registration and reads are game-tested. These client/recipe paths are not:

- [ ] Craft and equip the Compass upgrade. Confirm the turtle upgrade icon, adjective and NEI recipe appear.
- [ ] Craft and equip the Sign Reader. Confirm its icon, adjective and NEI recipe appear.
- [ ] Read signs ahead/up/down from several turtle facings; confirm the returned 1-based lines match the sign text.
- [ ] Disable `turtle_upgrades.compass` or `turtle_upgrades.sign_reader`, restart, and confirm the upgrade/recipe disappears.

## Pocket peripheral container

Automated coverage checks the recipe install/append/dedup paths, namespaced NBT, contained peripheral creation, wrapper dispatch and registration. These real pocket-computer and client paths remain manual:

- [ ] Craft a `peripheral_rack` item and combine it with a pocket computer. Confirm the resulting item name/adjective and NEI recipe.
- [ ] Combine the container-equipped pocket computer with a regular pocket upgrade (wireless modem, speaker or chat box). Confirm the contained upgrade is added, the container remains installed, and re-crafting the same upgrade is rejected.
- [ ] Equip the pocket computer, open its Lua shell, and run:

```lua
local p = peripheral.wrap("back")
assert(p, "No back peripheral")
for _, module in ipairs(p.list()) do
    print(module.index, module.type)
end
print("capacity", p.getCapacity())
local wrapped = p.wrap("speaker")
print("wrapped", wrapped)
```

- [ ] Call a real method through the wrapped contained peripheral and confirm it behaves like the upgrade installed alone.
- [ ] Unequip and re-equip the pocket computer; confirm contained upgrades persist and reattach.
- [ ] Save and reload the world with the pocket computer in a chest and in a player inventory; confirm the contained list and upgrades survive.
- [ ] Confirm the contained-upgrade list respects the configured cap and that a missing/unregistered upgrade ID is ignored safely.
- [ ] Confirm the client renders the pocket item name and does not error when opening the pocket computer.

## NEI turtle-upgrade recipes

- [ ] Search NEI for a ComputerCraft turtle and press **U**. Confirm the handler shows **Normal (left)** and **Advanced (left)** entries.
- [ ] Search NEI for **Shearing** and **Experienced**; confirm only the left-upgraded turtle variants are listed in the item panel.
- [ ] Confirm the base ComputerCraft **Mining**, **Felling**, **Digging**, **Farming**, and **Melee** turtles still appear after the FuzziPeripherals variants.
- [ ] Press **R** on a Shearing or Experienced turtle. Confirm the result matches that exact family.
- [ ] Press **U** on shears and on an enchanting table. Confirm the matching left-upgrade recipes appear.
- [ ] Disable `turtle_upgrades.shears` or `turtle_upgrades.xp`, restart, and confirm the corresponding recipes disappear.

## Chunk Loader reload

- [ ] Equip a Chunk Loader turtle, move it away from spawn, save and restart the world.
- [ ] Confirm the turtle's ticket is adopted after reload and the configured radius is loaded again.
- [ ] Remove the upgrade, wait a few seconds, and confirm its chunks unload and no stale ticket remains.

## Config GUI

- [ ] Open **Mods → FuzziPeripherals → Config**.
- [ ] Confirm all top-level categories are present, including core, generic, featureGroups, sensor, environment_sensor, item_selector, player_interface, peripheral_rack, pocket_container, teleporter, vanilla, tool_host, computer_upgrade, debug, enderstorage and computercraft.
- [ ] Toggle a boolean, change an integer and a float, then click Done.
- [ ] Reopen the GUI and confirm the values persisted.
- [ ] Confirm `config/fuzziperipherals.cfg` contains the same values.
- [ ] Change `teleporter.fuelPenalty` and confirm the new cost after reopening/restarting as required.
- [ ] Confirm module-registration settings still require a restart and runtime settings reload on GUI close.

## 0. Setup

- [ ] Place a `player_interface` next to an output inventory (chest or hopper) and an input inventory.
- [ ] Put at least one item in each chest used by the runner so native pull/push checks have work to do.
- [ ] Have one real player online with a bound permission card.
- [ ] Confirm `player_interface.enabled=true`, `crafting=true`, `requireCard=true` and `localAccess=true`.
- [ ] Use the GTNH Baubles-Expanded runtime dependency (`Baubles|Expanded`) for the `getPlayerBaubles` checks.
      The compatibility bridge also checks the legacy `Baubles` id, but expanded slot types require GTNH Baubles-Expanded.

Use these constants in every script:

```lua
local IFACE = "back"       -- computer side touching the interface
local INPUT_SIDE = "north" -- interface side facing the input chest
local OUTPUT_SIDE = "south" -- interface side facing the empty output chest
local PLAYER = "Developer" -- replace with an online player name
```

The scripts use 1-based slots.

### Automated in-game runner

Computer 19 in `Test World` now has `test-player-interface.lua` and the short launcher `test2.lua`.
Run:

```lua
test2
```

It writes `/player-interface-test-results.txt` and also prints the result path. Set Developer's card to
`read + withdraw + deposit` before running so the positive remote paths can execute. Put at least one item in
Developer's inventory or in the input chest. The current chests are adjacent to the interface, so interface
side-transfer can reach them, but the native chest checks have no left/right chest peripheral; keep one chest
beside the computer if you also want those. Stay on the interface until the script asks you to step off. The terminal now prints the PIM prompts. If you
start while already standing, the runner still performs the local/native checks and prompts you to step off, but
the `player_on` event check is skipped; start off the interface and rerun if you need that event covered.

## 1. GUI card-slot behaviour

GUI appearance and alignment were validated manually. Only the functional card-slot checks remain:

- [ ] Insert a bound permission card into any card slot. Confirm only permission cards can go in, and shift-click
      moves cards between the card row and the player inventory.
- [ ] Confirm cards in the GUI are not exposed through the block's native `inventory` peripheral.

## 2. Permission card

- [ ] Bind a fresh card by right-clicking it. Confirm the tooltip shows the player name and flags.
- [ ] Sneak-right-click while bound. Confirm the cycle is:
      `read` -> `read + withdraw` -> `read + withdraw + deposit` -> none.
- [ ] Put the card in the interface and run the test under section 3.1.
- [ ] Remove the card while a Lua inventory object is open and confirm further read/transfer calls fail; permissions
      must not be cached by the Lua object.

## 3. Remote main inventory and side transfer

### 3.1 Read-only card

Card preset: **read only** (`read`, no withdraw/deposit). Put at least one item in the player's inventory.

```lua
local IFACE = "back"
local INPUT_SIDE = "north"
local OUTPUT_SIDE = "south"
local PLAYER = "Developer"

local p = peripheral.wrap(IFACE)
assert(p, "No peripheral on " .. IFACE)
assert(peripheral.hasType(IFACE, "player_interface"), "Not a player_interface")

p.setInputSide(INPUT_SIDE)
p.setOutputSide(OUTPUT_SIDE)
print("sides", p.getInputSide(), p.getOutputSide())

local online = {}
for _, name in pairs(p.getPlayerNames()) do
    online[name] = true
    print("online", name)
end
assert(online[PLAYER], "Set PLAYER to one of the online names")

print("owner card", p.hasPermission(PLAYER))

local function firstItem(inv)
    for slot = 1, inv.getSize() do
        local item = inv.getStackInSlot(slot)
        if item then
            return slot, item
        end
    end
end

local function expectError(label, fn)
    local ok, err = pcall(fn)
    if ok then
        print("FAIL", label, "did not error")
    else
        print("PASS", label, tostring(err))
    end
end

local inv = p.getPlayerInv(PLAYER)
print("main size", inv.getSize())

local slot, item = firstItem(inv)
assert(slot, "Put at least one item in the player's inventory")
print("first item", slot, item.name, item.count)

expectError("slot 0", function()
    return inv.getStackInSlot(0)
end)
expectError("read-only withdraw", function()
    return inv.retrieveFromSlot(slot, 1)
end)
expectError("read-only deposit", function()
    return inv.push(1, 1)
end)

```

Expected:

- `main size` is `36`.
- `owner card` is `true`.
- `slot 0`, withdraw and deposit all report `PASS` for error cases.
- The player's item count is unchanged.

### 3.2 Withdraw

Card preset: **read + withdraw**. Leave the output chest empty and keep at least two items in the player's inventory.

```lua
local p = peripheral.wrap("back")
local PLAYER = "Developer"

local function firstItem(inv)
    for slot = 1, inv.getSize() do
        local item = inv.getStackInSlot(slot)
        if item then
            return slot, item
        end
    end
end

local inv = p.getPlayerInv(PLAYER)
local slot, item = firstItem(inv)
assert(slot, "Put an item in the player's inventory")

local before = item.count
local moved = inv.retrieveFromSlot(slot, 1)
print("withdraw moved", moved, "expected 1")

local after = inv.getStackInSlot(slot)
print("player count after", after and after.count or 0, "expected", before - 1)

local ok, err = pcall(function()
    return inv.push(1, 1)
end)
print("deposit still denied", not ok, err)
```

Expected:

- `withdraw moved` is `1`.
- The player stack count decreases by exactly one.
- The output chest gains exactly one item; inspect it visually.
- Deposit still raises the deposit-permission error.

### 3.3 Deposit

Card preset: **read + withdraw + deposit**. Put one known item in input chest slot 1 and a second known item in input
chest slot 2. Leave at least two player slots empty.

```lua
local p = peripheral.wrap("back")
local PLAYER = "Developer"

local function firstEmpty(inv)
    for slot = 1, inv.getSize() do
        if not inv.getStackInSlot(slot) then
            return slot
        end
    end
end

local inv = p.getPlayerInv(PLAYER)

local moved = inv.push(1, 1)
print("push moved", moved, "expected 1")

local target = firstEmpty(inv)
local movedToSlot = target and inv.pushToSlot(target, 2, 1) or 0
print("pushToSlot moved", movedToSlot, "expected 1")

for slot = 1, inv.getSize() do
    local item = inv.getStackInSlot(slot)
    if item then
        print("player slot", slot, item.name, item.count)
    end
end
```

Expected:

- `push moved` is `1`; input chest slot 1 loses one item.
- `pushToSlot moved` is `1`; input chest slot 2 loses one item.
- Both items appear in the player's inventory, with no duplication.

### 3.4 Error paths

With read + withdraw, load a player item, then point the output side at air (no adjacent inventory):

```lua
local p = peripheral.wrap("back")
local inv = p.getPlayerInv("Developer")

local slot
for i = 1, inv.getSize() do
    if inv.getStackInSlot(i) then
        slot = i
        break
    end
end
assert(slot, "Put an item in the player's inventory")

local oldSide = p.getOutputSide()
p.setOutputSide("up") -- make sure there is no inventory above the interface
local ok, err = pcall(function()
    return inv.retrieveFromSlot(slot, 1)
end)
print("missing output inventory", not ok, err)
p.setOutputSide(oldSide)
```

Expected: `missing output inventory` is `true` with a “No inventory on the output side” error.

## 4. Equipment, ender chest and Baubles scopes

Card preset: **read** at minimum; use withdraw/deposit for transfers.

```lua
local p = peripheral.wrap("back")
local PLAYER = "Developer"

local equipment = p.getPlayerEquipment(PLAYER)
print("equipment size", equipment.getSize()) -- 5
for slot = 1, equipment.getSize() do
    local item = equipment.getStackInSlot(slot)
    print("equipment", slot, equipment.getSlotType(slot), item and item.name or "-", item and item.count or 0)
end

local ender = p.getPlayerEnder(PLAYER)
print("ender size", ender.getSize()) -- 27
print("ender slot 1", ender.getStackInSlot(1))

local okBaubles, baubles = pcall(function()
    return p.getPlayerBaubles(PLAYER)
end)
if okBaubles then
    print("baubles size", baubles.getSize())
    for slot = 1, baubles.getSize() do
        local item = baubles.getStackInSlot(slot)
        if item then
            print("bauble", slot, baubles.getSlotType(slot), item.name, item.count)
        end
    end
else
    print("baubles unavailable", baubles) -- expected when Baubles is absent
end
```

Expected:

- Equipment size is `5`; slots 1–4 report `armor`, slot 5 reports `held`.
- Ender size is `27`.
- With Baubles installed, slot types are strings such as `ring`, `amulet`, `belt`, etc.
- Without Baubles: a clear `Baubles is not installed` error.

Put an **iron chestplate** in input chest slot 1 and run:

```lua
local p = peripheral.wrap("back")
local equipment = p.getPlayerEquipment("Developer")
print("equipment push", equipment.push(1, 1)) -- expected 1
for slot = 1, equipment.getSize() do
    local item = equipment.getStackInSlot(slot)
    print(slot, equipment.getSlotType(slot), item and item.name or "-")
end
```

Expected: the chestplate moves into the matching armour slot and the player's armour visibly updates.

Put a valid **bauble** in input chest slot 1 and, with Baubles installed, run:

```lua
local p = peripheral.wrap("back")
local ok, baubles = pcall(function()
    return p.getPlayerBaubles("Developer")
end)
if ok then
    print("bauble push", baubles.push(1, 1)) -- expected 1
    for slot = 1, baubles.getSize() do
        local item = baubles.getStackInSlot(slot)
        if item then
            print(slot, baubles.getSlotType(slot), item.name, item.count)
        end
    end
else
    print("baubles unavailable", baubles)
end
```

Expected: one bauble is equipped, the equip callback runs and no item is duplicated.

Put any item in input chest slot 1 and run:

```lua
local p = peripheral.wrap("back")
local ender = p.getPlayerEnder("Developer")
print("ender push", ender.push(1, 1)) -- expected 1
print("ender slot 1", ender.getStackInSlot(1))
```

Expected: the item appears in the player's ender chest and is removed from the input chest.

## 5. Local PIM access and real events

Set `localAccess=true`, start the script **while off the block**, then follow the prompts.

```lua
local p = peripheral.wrap("back")
local PLAYER = "Developer"

assert(p.getStandingPlayer() == nil, "Start off the block")

print("Step on the block now")
local event, name, uuid = os.pullEvent("player_on")
print("event", event, name, uuid)
assert(name == PLAYER)

local localInv = p.getPlayerInv()
print("local size", localInv.getSize())
print("native size", type(p.size) == "function" and p.size() or "missing")

if type(p.getItemDetail) == "function" then
    print("native slot 1", p.getItemDetail(1))
end
print("standing", textutils.serialize(p.getStandingPlayer()))

print("Step off the block now")
local event2, name2, uuid2 = os.pullEvent("player_off")
print("event", event2, name2, uuid2)

local ok, err = pcall(function()
    return localInv.getSize()
end)
print("old local object after step-off", ok, err)

print("native size after", type(p.size) == "function" and p.size() or "missing")
print("standing after", p.getStandingPlayer())
```

Expected:

- `player_on` fires with the player name and UUID.
- While standing: local size is `36`, native size is `36`, and native slot details are readable.
- `player_off` fires after stepping off.
- The previously acquired local object raises `Player is no longer standing on the interface`.
- Native size returns to `0`; standing player is `nil`.

## 6. Config toggles

Restart the client/server after changing `config/fuzziperipherals.cfg`.

With `localAccess=false`:

```lua
local p = peripheral.wrap("back")
local ok, err = pcall(function()
    return p.getPlayerInv()
end)
print("local disabled", ok, err) -- expected false

local remote = p.getPlayerInv("Developer")
print("remote still works", remote.getSize()) -- expected 36
```

Expected: local access fails with a local-access-disabled error; remote card access still works.

With `requireCard=false` and no card inserted:

```lua
local p = peripheral.wrap("back")
local inv = p.getPlayerInv("Developer")
print("no card allowed", inv.getSize())
print("first item", inv.getStackInSlot(1))
```

Expected: remote access works without a card and no flags are required.

## 7. Native inventory and runtime docs

Card/type registration, recipes and NBT round-trips are already covered by the automated harness. These checks are not:

```lua
local p = peripheral.wrap("back")

local methods = {}
for _, name in ipairs(peripheral.getMethods("back")) do
    methods[name] = true
end
for _, name in ipairs({ "size", "list", "getItemDetail", "pushItems", "pullItems" }) do
    print("native method", name, methods[name] == true)
end

if type(p.size) == "function" then
    for slot = 1, p.size() do
        local item = p.getItemDetail(slot)
        if item and item.id == "fuzziperipherals:permission_card" then
            print("FAIL card leaked into native inventory at", slot)
        end
    end
end

local docs = p.getAdvancedMethodsData()
for _, name in ipairs({
    "getPlayerInv",
    "getPlayerEquipment",
    "getPlayerEnder",
    "getPlayerBaubles",
    "getPlayerNames",
    "getStandingPlayer",
    "setInputSide",
    "setOutputSide",
    "getInputSide",
    "getOutputSide",
}) do
    print("docs", name, docs[name] ~= nil)
end
```

Expected:

- All five native inventory methods report `true`.
- No permission card appears in the native inventory.
- Every listed player-interface method appears in `getAdvancedMethodsData()`.
- `/fuzzip/docs` lists the player-interface methods and the scoped inventory methods.

## 8. Evidence

Record:

- commit
- MC/Forge/CC/Baubles versions
- mod list
- relevant Lua output
- any failures or unexpected log lines
