# Source Spike: Peripherals++ Wearables (Nano Bot Swarm + Smart Helmet)

Read-only source analysis of the locally owned Peripherals++ (P++) checkout at
`C:/Users/Duncan/Documents/Workspace/PeripheralsPlusPlus` (branch HEAD `f2263ff`, MC 1.7.10,
Forge 10.13.4, ComputerCraft 3.3.1). This report supports the FuzziPeripherals parity branch
`spike/wearables-parity`. No P++ files were modified.

Scope: `ItemNanoSwarm`, `EntityNanoBotSwarm`, `NanoProperties`, the nano model/renderer, recipes,
config, behaviour, ownership/persistence, and the Smart Helmet stack (`ItemSmartHelmet`,
`SmartHelmetHandler`, `GuiHelmet`, `GuiSmartHelmetOverlay`, `smarthelmet/*`, `LuaObjectHUD`,
`TileEntityAntenna`, the helmet input/scale packets, `RobotHandler`, the bundled Lua scripts), plus
the antenna block and registration plumbing they need.

All citations are `path:line` relative to
`PeripheralsPlusPlus/src/main/java/com/austinv11/peripheralsplusplus/` unless a full path is given.
Line numbers are from the checkout above.

---

## 1. Executive summary

| Area | Verdict |
| --- | --- |
| Nano Bot Swarm | A throwable-item infection mechanic with a chat-driven control surface. Concept is reusable; the implementation is a pile of transient global state, no ownership, no range, and a per-call budget that is decremented by read-only getters. |
| Smart Helmet HUD | A server-driven, NBT-serialized draw-command list rendered on the client. The command list protocol is a genuinely good idea and is the most portable piece. |
| Smart Helmet input | Client-to-server raw key/mouse/button/text events, forwarded to whichever antenna UUID the client claims. No authentication, no helmet check server-side: a full remote-input and keylogging surface. |
| Antenna | A single peripheral that acts as both HUD transport and nano-bot control authority, keyed by a UUID stored in the item NBT. No range, energy, cooldown, permission, or rate limit. |
| Client rendering | Per-player `ConcurrentHashMap<UUID, ArrayDeque<HelmetCommand>>` stacks that are never cleaned; overlay draws raw `Gui` primitives at `CROSSHAIRS`. |
| Overall | Roughly 15% reusable design, 85% "what not to do". Everything the player experiences is cheap to reimplement correctly; almost nothing should be ported verbatim. |

Biggest correctness/security findings (details in §9):

1. Helmet input is keylogged and injected globally, regardless of GUI (`SmartHelmetHandler.java:26-56`).
2. Any client can forge input events for any antenna UUID (`InputEventPacket.java:54-64`).
3. Any Lua program with antenna access can drive any player's mouse/keyboard via AWT `Robot`
   (`RobotHandler.java:34-147`).
4. Antenna has no range, dimension, energy, cooldown, or rate limit on any operation
   (`TileEntityAntenna.java:93-166`).
5. HUD command count and value ranges are unbounded; a server can OOM a client with `num`
   (`CommandPacket.java:56-57`) and stall it with huge draw rects/textures.
6. `EntityNanoBotSwarm` loses its label across save/load (`hasLabel` written, `hashLabel` read:
   `EntityNanoBotSwarm.java:76` vs `:84`).
7. `TileEntityAntenna` UUIDs are duplicated by any block-copy mechanism; the registry is
   last-write-wins (`TileEntityAntenna.java:41,48-53,177,190`).

---

## 2. Player-facing behaviour

### 2.1 Smart Helmet

| Aspect | Behaviour | Source |
| --- | --- | --- |
| Item | Iron-tier helmet, cosmetic only: zero armor points, zero absorption, never damaged | `items/ItemSmartHelmet.java:22-36`, `:74-86` |
| Craft | Shapeless: 1 ComputerCraft peripheral + 1 iron helmet | `init/Recipes.java:240-245` |
| "Reset" craft | Shapeless 1:1 helmet → helmet, used to strip the antenna NBT link | `init/Recipes.java:246` |
| Link | Right-click an antenna while holding the helmet (or a nano swarm) → writes `identifier` (UUID string) and optional `label` to the item, plus a tooltip line | `blocks/BlockAntenna.java:66-91` |
| Equip | Normal vanilla armor slot 3 (head). The mod reads `getCurrentArmor(3)` everywhere | `event/handler/SmartHelmetHandler.java:32,48,63,73`; `client/gui/GuiHelmet.java:39` |
| HUD | Full-screen overlay drawn after the crosshair; the helmet's antenna can push a command list | `client/gui/GuiSmartHelmetOverlay.java:25-41` |
| GUI mode | A program can force-open a full-screen `GuiHelmet` (non-pausing) with buttons and text fields, and force-close it | `network/GuiPacket.java:38-51`; `client/gui/GuiHandler.java:54-55`; `client/gui/GuiHelmet.java:84-87` |
| Messages | `sendMessage(text)` lines are drawn top-left, 8 px apart, white | `lua/LuaObjectHUD.java:115-117`; `smarthelmet/MessageCommand.java:40-49` |
| Input | All keys/mouse clicks the player produces are forwarded to the antenna while the helmet is worn | `event/handler/SmartHelmetHandler.java:26-56` |
| Resolution | Client reports scaled GUI width/height once per `getHUD()` call | `network/ScaleRequestPacket.java:49-65` |

### 2.2 Nano Bot Swarm

| Aspect | Behaviour | Source |
| --- | --- | --- |
| Item | `nanoSwarm`, stack size 16, creative-only (no crafting recipe anywhere in `init/Recipes.java`) | `items/ItemNanoSwarm.java:23-27`; `init/ModItems.java:24,34` |
| Link | Same antenna right-click path as the helmet; without an `identifier` tag the item does nothing | `blocks/BlockAntenna.java:66-91`; `items/ItemNanoSwarm.java:30-41` |
| Throw | Right-click anywhere spawns an `EntityNanoBotSwarm` throwable and consumes one item | `items/ItemNanoSwarm.java:30-41` |
| Dispense | Dispenser equivalent, aimed along the dispenser facing at 1.1 velocity / 6 inaccuracy | `items/ItemNanoSwarm.java:68-109` |
| Hit entity | 0-damage attack, then "infects": registers the entity with the antenna and adds `Config.numberOfInstructions` bots | `entities/EntityNanoBotSwarm.java:40-45`; `items/ItemNanoSwarm.java:43-53` |
| Hit block | Drops a fresh `nanoSwarm` item with the same identifier/label, then dies | `entities/EntityNanoBotSwarm.java:46-67` |
| Fly | Gravity 0.0075 (vanilla throwable is 0.03), so it travels far before dropping | `entities/EntityNanoBotSwarm.java:87-90` |
| Control | Antenna lists infected entity ids; per-entity Lua handle offers combat, healing, readings, pathfinding, jump, and full remote input/whisper | `tiles/TileEntityAntenna.java:143-160`; `lua/LuaObjectEntityControl.java:67-292` |
| Budget | Every handle call (including read-only getters) consumes one bot; at zero the entity is unregistered | `items/ItemNanoSwarm.java:55-66` |
| Unlimited | `numberOfInstructions < 0` decrements forever and never reaches 0 → effectively permanent infection | `items/ItemNanoSwarm.java:60-61`; `reference/Config.java:144-147` |

---

## 3. Data model and persistence

### 3.1 Antenna

| Field | Type | NBT key | Notes | Source |
| --- | --- | --- | --- | --- |
| `identifier` | `UUID` | `identifier` (string) | Random at construction, unique only against the live registry | `tiles/TileEntityAntenna.java:42,46-54,59,66` |
| `label` | `String` | `label` | Free-form, non-unique, no length limit | `:43,60,67` |
| `world` | `int` | – | Dimension id, captured in `updateEntity`, used only by `ScaleRequestPacket` | `:36,176,212-219` |
| `antenna_registry` | `static Map<UUID, TileEntityAntenna>` | – | Global, process-wide, never bounded or cleared per world | `:41` |
| `computers` | `Map<IComputerAccess, Boolean>` | – | Concurrent; the boolean is unused | `:38` |
| `huds` | `Map<Integer, LuaObjectHUD>` | – | Keyed by computer id → one HUD per computer, latest call wins | `:40,123,203` |
| `associatedEntities` | `CopyOnWriteArrayList<Entity>` | – | Live entity references, not ids; stale entries pruned only on `getInfectedEntities` | `:44,143-154` |

Persistence gaps: `associatedEntities` is **not** serialized. It is rebuilt only when an infected
entity's `NanoProperties.loadNBTData` runs and finds the antenna in the registry
(`entities/NanoProperties.java:29-49`). If the antenna chunk loads after the entity, the entity
stays infected in NBT but invisible to `getInfectedEntities` until re-hit. The reverse order works.

### 3.2 NanoProperties (per-entity extended properties)

| Field | NBT | Source |
| --- | --- | --- |
| `numOfBots` (`int`) | `NANOBOT_PROPERTIES.bots` | `entities/NanoProperties.java:16,21-27,33` |
| `antennaID` (`UUID`) | `NANOBOT_PROPERTIES.antenna` (string) | `:17,25,36` |
| `entity` (transient) | – | `:18,52-54` |

Registration: on `EntityEvent.EntityConstructing` for **every** entity, but only while
`Config.enableNanoBots` is true (`event/handler/PropertiesHandler.java:12-19`; registered at
`proxy/CommonProxy.java:87`). Turning the config off after a world already contains infection
makes every subsequent `doInstruction` NPE on `properties.numOfBots`
(`items/ItemNanoSwarm.java:59-60`).

### 3.3 Helmet

The helmet is stateless except for the item NBT written by the antenna: `identifier`, optional
`label`, and a tooltip list (`blocks/BlockAntenna.java:77-88`). No capability, no owner, no
per-player persistent HUD state. Everything else lives on the client in static maps.

### 3.4 Ownership and authority

There is no ownership model. Possession of the item is possession of the link; possession of the
antenna block is control of every linked helmet and every infected entity. Nothing binds an
`identifier` to a player, a team, or a block position. A copied antenna (schematic, WorldEdit,
MFFS, block-copy bug) shares a UUID with the original: the static registry keeps whichever tile
registered last (`TileEntityAntenna.java:177,190`), so swarms and helmets silently retarget.

---

## 4. Networking and tick flow

### 4.1 Packet registry (all in `PeripheralsPlusPlus.java`)

| Id | Packet | Direction | Purpose | Source |
| --- | --- | --- | --- | --- |
| 5 | `ScaleRequestPacket` | S→C | Ask the client for its scaled GUI resolution | `:117-121` |
| 6 | `ScaleRequestResponsePacket` | C→S | Resolution answer, includes block coords + dimension | `:122-126` |
| 7 | `CommandPacket` | S→C | HUD command batch (`doAdd`, `isGui` flags) | `:127` |
| 9 | `InputEventPacket` | C→S | Raw key/mouse/button events | `:129` |
| 10 | `GuiPacket` | S→C | Force open/close `GuiHelmet` | `:130` |
| 11 | `TextFieldInputEventPacket` | C→S | Text-field keystroke + full field text | `:131-135` |
| 13 | `RobotEventPacket` | S→C | Synthesised mouse/keyboard for the AWT `Robot` | `:141-142` |

Channel is `"ppp"` (`:109`). Every payload is a single `NBTTagCompound` written with
`ByteBufUtils.writeTag` — simple, but serializes the entire HUD twice (NBT wrapper + NBT command
body) and leaves no per-field size bounds.

### 4.2 HUD push flow

```
Lua: obj.drawString(...)          -- appended to LuaObjectHUD.renderStack (server)
Lua: obj.sync()                   -- CommandPacket(commands, antennaUUID, doAdd=false, isGui)
  -> PeripheralsPlusPlus.NETWORK.sendTo(player)
  -> CommandPacketHandler: build ArrayDeque, offer each command
  -> GuiHelmet.renderStack | GuiSmartHelmetOverlay.renderStack .put(uuid, deque)
  -> client render tick: copy deque, call each command against Gui
Lua: obj.clear() / sync()         -- clearAndReset(): drop message stack, keep only MessageCommand
```

- `sync()` and `add()` differ only in `doAdd`: `add()` appends to the existing client deque,
  `sync()` replaces it (`network/CommandPacket.java:97-120`; `lua/LuaObjectHUD.java:180-191`).
- The server-side deque is **not** drained on send (`stackToArray` iterates;
  `lua/LuaObjectHUD.java:234-237`) but is reset by `clearAndReset` (`:81-86`). So one `sync()` per
  frame of script work, and each sync re-sends everything.
- `MessageCommand` survives the reset because it is a field re-added to the deque; its payload is
  read from a **static** per-player-name stack at serialization time
  (`smarthelmet/MessageCommand.java:32,64-72`).

### 4.3 Resolution handshake

1. `getHUD(name)` looks up the player, creates `LuaObjectHUD` (width/height = -1), stores it in
   `huds` by computer id, sends `ScaleRequestPacket(tile, computerId, dimension)` and **suspends**
   the Lua coroutine on `MethodResult.pullEvent` waiting for `"resolution"`
   (`tiles/TileEntityAntenna.java:118-133`).
2. Client handler computes `ScaledResolution` and replies
   (`network/ScaleRequestPacket.java:49-65`).
3. Server resolves the tile by dimension+coords, calls `onResponse`, which stores width/height and
   queues `"resolution"` with **height first, then width** (`tiles/TileEntityAntenna.java:212-219`).
   The event argument order therefore does not match `getResolution()`'s `width, height`
   (`lua/LuaObjectHUD.java:113-114`).

### 4.4 Input flow

```
Client tick/GUI event
  SmartHelmetHandler.onClick / onKeyPressed / onButtonClick
    -> InputEventPacket(uuidFromHelmetNbt, key, state, "mouseInput"|"keyInput"|"buttonClicked", displayName)
Server InputEventPacketHandler (netty thread)
    -> antenna_registry.get(uuid) -> for each attached computer: queueEvent(event, {player, key, state})
```

`GuiHelmet.mouseClicked` and `keyTyped` duplicate this with the same events and additionally send
`TextFieldInputEventPacket` per matched text box (`client/gui/GuiHelmet.java:97-143`). The event
names the Lua program receives are `mouseInput`, `keyInput`, `buttonClicked`, `textboxEntry`, plus
`resolution` (`lua/LuaObjectHUD.java` scripts consume these; see `README`-style scripts
`assets/peripheralsplusplus/lua/antenna/helmet.lua`).

### 4.5 Tick flow

| Where | What runs | Source |
| --- | --- | --- |
| Server, antenna tick | `worldObj != null` → cache dimension, insert into registry if absent | `tiles/TileEntityAntenna.java:174-179` |
| Server, entity tick | Vanilla `EntityThrowable`; gravity override only | `entities/EntityNanoBotSwarm.java:23,87-90` |
| Client, render overlay | `RenderGameOverlayEvent.Post` at `CROSSHAIRS`: iterate a copy of the deque, call every command | `client/gui/GuiSmartHelmetOverlay.java:25-41` |
| Client, GUI render | Same deque copy for non-interactive commands, then `super.drawScreen`, then text fields | `client/gui/GuiHelmet.java:36-58` |
| Client, GUI init | Deque copy, run only button/text-field commands | `client/gui/GuiHelmet.java:60-82` |
| Client, robot queue | `ClientTickEvent`: press/release via `java.awt.Robot` | `event/handler/RobotHandler.java:29-46` |
| Network thread | `antenna_registry` reads, `queueEvent` calls | `network/InputEventPacket.java:54-64` |

No server tick work at all: no range check, no per-tick budget, no cooldown, no expiry of
infection, no pruning of dead entities except lazily inside `getInfectedEntities`.

---

## 5. Lua / peripheral API reference

### 5.1 Antenna peripheral (`antenna`)

Type name `"antenna"` (`tiles/TileEntityAntenna.java:35`), exposed through the mod's
`IPeripheralProvider` (`utils/IPlusPlusPeripheral.java:42-49`). Methods are positional and gated by
config; helmet methods are indices 0-3, nano methods 4-5
(`tiles/TileEntityAntenna.java:76-100`).

| # | Method | Args | Returns | Config gate | Notes |
| --- | --- | --- | --- | --- | --- |
| 0 | `getPlayers()` | – | table `{ [1..n] = name }` | `enableSmartHelmet` | Online players whose helmet `identifier` equals this antenna's | 
| 1 | `getHUD(playerName)` | string | HUD object (suspends until resolution) | `enableSmartHelmet` | `nil` if the player is offline; throws if the antenna is disabled |
| 2 | `setLabel(label)` | string | string (new label) | `enableSmartHelmet` | No length/format validation |
| 3 | `getLabel()` | – | string or `nil` | `enableSmartHelmet` | |
| 4 | `getInfectedEntities()` | – | table `{ [1..n] = entityId }` | `enableNanoBots` | Removes dead entities as a side effect |
| 5 | `getInfectedEntity(entityId)` | number | handle object | `enableNanoBots` | Throws "Entity with id N not found" otherwise |

Sources: `:102-160`. Details:

- `getPlayers` iterates `MinecraftServer.getServer().getConfigurationManager().playerEntityList` and
  compares the helmet NBT string to this tile's `identifier`; it calls `UUID.fromString` inside the
  loop unguarded, so a malformed NBT identifier on any helmet disconnects the computer with a raw
  exception (`:108-115`).
- `getHUD` holds `synchronized (this)` across a coroutine suspension (`:118-133`) — a long-lived
  monitor while waiting for a client that may never answer (crash, mod-less client, lag spike).
- `onResponse` queues the event to every computer with the matching id, not specifically the one
  that asked (`:212-219`).

Example:

```lua
local p = peripheral.find("antenna")
local hud = p.getHUD("Alice")          -- yields until Alice's client answers
hud.drawString("Reactor: " .. p.getLabel(), 4, 4, hud.getColorFromRGB(255, 255, 255))
hud.sync()
```

### 5.2 HUD object (`LuaObjectHUD`)

Two method tables: an overlay program (12 methods) and a GUI program (16 methods)
(`lua/LuaObjectHUD.java:94-106`). Indices are fixed; the switch is index-based
(`:109-232`).

Overlay methods: `getResolution, sendMessage, drawString, drawTexture, drawRectangle,
drawHorizontalLine, drawVerticalLine, getColorFromRGB, sync, clear, add, getGUI`.
GUI methods: same list, with `getGUI` replaced by `open, close, drawBackground, addButton,
addTextField`.

| Method | Signature | Semantics | Source |
| --- | --- | --- | --- |
| `getResolution` | `() -> width, height` | Cached client GUI size, `-1` before the handshake completes | `:113-114` |
| `sendMessage` | `(text)` | Pushes one line into the static per-player stack; rendered top-left later | `:115-117` |
| `drawString` | `(text, x, y, [color=0xFFFFFFFF], [shadow=true])` | Font draw | `:118-127` |
| `drawTexture` | `(resource, x, y, [w=256], [h=256], [u=-1], [v=-1])` | Blit a `ResourceLocation`, or render an item/block icon if `resource` names a registry entry | `:128-140` |
| `drawRectangle` | `(x1, y1, x2, y2, color, [color2])` | Solid rect, or gradient when `color2` is given | `:141-151` |
| `drawHorizontalLine` | `(x, y, length, color)` | 1 px rect; `x2 = length + 1` (length is an end coordinate, not a count) | `:152-161` |
| `drawVerticalLine` | `(x, y, length, color)` | `y2 = length` (again an end coordinate) | `:162-171` |
| `getColorFromRGB` | `(r, g, b, [a=255]) -> argbInt` | Alpha clamped 0..255, RGB not clamped | `:172-179` |
| `sync` | `()` | Replace the client's command list with the current batch, then reset | `:180-183` |
| `clear` | `()` | Send an empty list, then reset | `:184-187` |
| `add` | `()` | Append the batch to the client's existing list, then reset | `:188-191` |
| `getGUI` | `() -> hud` | New GUI-mode HUD object for the same player/antenna (overlay only) | `:192-194` |
| `open` | `()` | Force-open `GuiHelmet` on the client (GUI only) | `:193` |
| `close` | `()` | Force-close the current screen (GUI only; throws for overlay objects) | `:196-199` |
| `drawBackground` | `([default=true])` | Vanilla dirt background, or the flat gradient | `:200-205` |
| `addButton` | `(id, x, y, w, h, text)` | Adds a `GuiButton`; click comes back as `buttonClicked` | `:206-216` |
| `addTextField` | `(id, x, y, w, h, [defaultText])` | Adds a `GuiTextField`; keystrokes come back as `textboxEntry` | `:217-227` |

Colour values are ARGB ints from `java.awt.Color#getRGB`, so Lua sees e.g. `0xFFFFFFFF` as a
large negative/positive double and must pass it back untouched.

Bundled example scripts: `assets/peripheralsplusplus/lua/antenna/helmet.lua` (option-driven demo of
every overlay command), `helmetList.lua` (prints `getPlayers()`), both registered in
`lua/antenna/index.json`.

### 5.3 Entity control handle (`LuaObjectEntityControl`)

Two shapes, players and mobs, chosen at construction time
(`lua/LuaObjectEntityControl.java:45-75`).

Player handle (17 methods):
`isPlayer, hurt, heal, getHealth, getMaxHealth, isDead, getRemainingBots, getDisplayName,
getPlayerName, getUUID, getHunger, click, clickRelease, keyPress, keyRelease, mouseMove, whisper`.

Mob handle (14 methods):
`isPlayer, hurt, heal, getHealth, getMaxHealth, isDead, getRemainingBots, getDisplayName,
getEntityName, setTarget, setAttackTarget, setMovementTarget, setTurnAngle, toggleJumping`.

| Method | Args | Returns | Effect | Source |
| --- | --- | --- | --- | --- |
| `isPlayer` | – | boolean | Free (no bot cost) | `:83-84` |
| `hurt` | – | `true`/`false` | 1 damage, bypasses armor, damage source `peripheralsplusplus.nanobot` | `:86-98` |
| `heal` | – | boolean | 1 HP | `:100-109` |
| `getHealth` / `getMaxHealth` | – | number | Costs one bot each | `:111-131` |
| `isDead` | – | boolean | Costs one bot | `:133-142` |
| `getRemainingBots` | – | number | **Free** (only method that does not consume) | `:144-151` |
| `getDisplayName` | – | string | Player display name / mob custom name tag | `:153-162` |
| `getPlayerName` | – | string | Game-profile name | `:167-172` |
| `getUUID` | – | string | Player UUID | `:173-178` |
| `getHunger` | – | number | Food level | `:180-184` |
| `click` / `clickRelease` | `(button:number)` | `true` | Queues an AWT mouse press/release on the **client** | `:186-215` |
| `keyPress` / `keyRelease` | `(keyName:string)` | `true` | Resolves `KeyEvent.VK_<NAME>` and presses/releases | `:186-215`; `event/handler/RobotHandler.java:96-107` |
| `mouseMove` | `(x:number, y:number)` | `true` | Moves the OS cursor | `:198-207,217` |
| `whisper` | `(message, [from])` | `true` | Chat line to the target only, optional `<from> ` prefix | `:217-225` |
| `getEntityName` | – | string | Simple class name of the mob | `:230-234` |
| `setTarget` | `(playerName)` or `(x, y, z)` | boolean | Sets `EntityLiving.target` via mixin accessor; nearest-entity search capped at 64 blocks | `:236-254`; `:37,61-65` |
| `setAttackTarget` | `(playerName)` or `(x, y, z)` | boolean | Same, requires `EntityLivingBase` | `:255-261` |
| `setMovementTarget` | `(x, y, z)` | `true`/`false` | A* navigator path at the mob's move speed | `:264-273` |
| `setTurnAngle` | `(yaw)` | `true` | Sets body and head yaw | `:275-282` |
| `toggleJumping` | – | `true` | Toggles the jump flag | `:284-287` |

Validation: `LuaArgs` enforces types and arity with Lua-style `Bad argument #n` messages
(`lua/LuaArgs.java:58-118`). Input methods validate the argument shape before spending a bot
(`lua/LuaObjectEntityControl.java:191-207`). `setTarget` validates coordinates before acting
(`:239-245`).

Bot accounting is the central design flaw: each of `hurt, heal, getHealth, getMaxHealth, isDead,
getDisplayName, getPlayerName, getUUID, getHunger, click*, key*, mouseMove, whisper,
getEntityName, setTarget, setAttackTarget, setMovementTarget, setTurnAngle, toggleJumping` calls
`ItemNanoSwarm.doInstruction` exactly once, which decrements `numOfBots`
(`items/ItemNanoSwarm.java:55-66`). Reading health twice costs two bots.

### 5.4 Other HUD-adjacent Lua

- `LuaObjectHUD` is not wrap-able by peripheral name; it is only returned by `antenna.getHUD`
  (`tiles/TileEntityAntenna.java:122`).
- The chat box peripheral is separate (`tiles/TileEntityChatBox.java`) and does not feed
  `MessageCommand.messageStacks`; only `hud.sendMessage` does. There is therefore no in-game path to
  push "chat box" text onto the helmet.

---

## 6. Smart Helmet command protocol (wire format)

`CommandPacket` carries `uuid`, `num`, per-index `{type, command}` compounds, plus `doAdd` and
`isGui` (`network/CommandPacket.java:43-95`).

```text
uuid : String (absent => null)
num  : int
i    : { type: String, command: <command-specific NBT> }   for i in 0..num-1
doAdd: boolean
isGui: boolean
```

Command registry (name → factory), fixed and non-reflective
(`smarthelmet/HelmetCommand.java:26-78,84-137`):

| Wire name | Fields | Draw effect | Source |
| --- | --- | --- | --- |
| `DrawStringCommand` | `message, x, y, color, shadow` | `fontRenderer.drawString` | `smarthelmet/DrawStringCommand.java:10-43` |
| `DrawTextureCommand` | `resource, x, y, u, v, width, height` | Blit texture, or item/block icon | `smarthelmet/DrawTextureCommand.java:17-85` |
| `DrawRectangleCommand` | `x1, y1, x2, y2, rgb, [rgb2]` | Rect or gradient | `smarthelmet/DrawRectangleCommand.java:13-53` |
| `DrawBackgroundCommand` | `defaultBackground` | Vanilla background or flat gradient | `smarthelmet/DrawBackgroundCommand.java:13-38` |
| `AddButtonCommand` | `id, x, y, width, height, message` | Adds a button | `smarthelmet/AddButtonCommand.java:13-48` |
| `AddTextFieldCommand` | `id, x, y, width, height, message` | Adds a text field; `"@NULL@"` means empty | `smarthelmet/AddTextFieldCommand.java:14-55` |
| `MessageCommand` | `lines: list<string>` | Draws queued chat lines | `smarthelmet/MessageCommand.java:29-72` |

Design points worth keeping:

- Commands are plain data with `readFromNBT`/`writeToNBT` and a `call(Gui)` side
  (`smarthelmet/HelmetCommand.java:107-114`). Easy to add a new primitive.
- The factory registry replaced `Class.forName` on a network string
  (`smarthelmet/HelmetCommand.java:13-22,101-105`; regression test
  `src/test/java/.../smarthelmet/HelmetCommandTest.java:33-39`).
- `writeString` tolerates empty strings, which vanilla `NBTTagCompound#setString` rejects
  (`smarthelmet/HelmetCommand.java:116-131`).

Known protocol defects:

- `num` is used to size an array with no bound (`network/CommandPacket.java:56-57`), so a hostile
  or buggy server can request an arbitrary allocation.
- Only the draw commands are type-checked by class; field values (coordinates, sizes, texture
  paths, colours) are unvalidated. `DrawRectangleCommand` clamps alpha 0 to white as a special case
  (`smarthelmet/DrawRectangleCommand.java:40-41`).
- `DrawTextureCommand` resolves `Block.blockRegistry`/`Item.itemRegistry` from client-supplied
  strings and binds an arbitrary `ResourceLocation` (`:29-47,81-85`); a script can ask the client to
  render any registered item icon or any texture path.
- `MessageCommand` reads a **server-side static** map at serialization time
  (`smarthelmet/MessageCommand.java:64-72`), so two HUDs for the same player share one queue and
  the first `sync()` clears it for both.

---

## 7. Client rendering and HUD integration

| Piece | Detail | Source |
| --- | --- | --- |
| Overlay hook | `RenderGameOverlayEvent.Post` filtered to `CROSSHAIRS`, i.e. after the crosshair but before/over chat | `client/gui/GuiSmartHelmetOverlay.java:26-27` |
| Overlay state | `static Map<UUID, ArrayDeque<HelmetCommand>>` keyed by antenna UUID | `:23` |
| GUI state | A **second, independent** static map with the same key | `client/gui/GuiHelmet.java:33` |
| Render loop | Copy the deque (`new ArrayDeque<>(queued)`) then poll → array copy every frame | `client/gui/GuiSmartHelmetOverlay.java:34-39`; `GuiHelmet.java:46-54` |
| GUI lifecycle | `initGui` clears buttons/text fields then replays only `AddButton`/`AddTextField`; non-`Gui` commands (HUD primitives) are drawn by `drawScreen` | `client/gui/GuiHelmet.java:60-82,36-58` |
| GUI pause | Non-pausing | `:84-87` |
| Text fields | `HashMap<Integer, GuiTextField>`; updated in `updateScreen`; drawn after `super.drawScreen` (on top of everything) | `:34,57,113-117` |
| Mouse | `mouseClicked` dispatches to text fields and sends a raw mouse event with the antenna UUID | `:97-111` |
| Keyboard | `keyTyped` dispatches to text fields, sends `textboxEntry` per accepted character, then sends a raw key event | `:119-143` |
| Gradient helper | Mixin accessor for `Gui#drawGradientRect` | `mixins/early/GuiAccessor.java:15-19` |
| Leak | Neither map is pruned on unequip, death, logout, or world change; keys accumulate per antenna UUID for the client process lifetime | `GuiHelmet.java:33`; `GuiSmartHelmetOverlay.java:23` |
| Allocation | `getTextureManager().bindTexture(new ResourceLocation(resource))` per frame per texture command; `new RenderItem()` per icon command | `smarthelmet/DrawTextureCommand.java:31-46` |
| Item armor model | `new ModelSmartHelmet()` returned from `getArmorModel` on every render frame | `items/ItemSmartHelmet.java:88-93` |
| Nano renderer | Ignores partial ticks; per-bot Gaussian jitter seed each frame; 8 separate `push/pop` blocks | `client/models/ModelNanoBotSwarm.java:58-219`; `client/models/RenderNanoSwarm.java:19-27` |
| Nano sync rate | `EntityRegistry.registerModEntity(..., 64, 20, true)` → 1 Hz position updates, visible jitter | `PeripheralsPlusPlus.java:205` |

`ModelSmartHelmet` renders only `bipedHead`, wrapped in `GL_BLEND`, with sneak state pulled from the
entity (`client/models/ModelSmartHelmet.java:20-52`). Helmet texture path is
`peripheralsplusplus:textures/models/armor/smartHelmet.png` (`items/ItemSmartHelmet.java:38-45`).

---

## 8. Acquisition, config, and registration

| Item | Path | Source |
| --- | --- | --- |
| Helmet craft | CC peripheral + iron helmet (shapeless) | `init/Recipes.java:241-245` |
| Helmet strip | Helmet + helmet (shapeless, destroys NBT → unlinks) | `init/Recipes.java:246` |
| Antenna craft | `"sms" / " i " / "ppp"`: stone, CC peripheral, iron ingot, 3 weighted pressure plates | `init/Recipes.java:248-261` |
| Nano swarm | **No recipe**; creative tab only (`ItemPPP` → `CreativeTabPPP`) | `items/ItemPPP.java:9-19`; `init/ModItems.java:24,34` |
| Dispenser | `BlockDispenser.dispenseBehaviorRegistry` in postInit | `PeripheralsPlusPlus.java:213` |
| Entity | `registerModEntity(..., "NanoBotSwarm", 2, instance, 64, 20, true)` | `PeripheralsPlusPlus.java:204` |
| Tile | `GameRegistry.registerTileEntity(TileEntityAntenna.class, "antenna")` | `proxy/CommonProxy.java:65` |
| Renderer | `RenderNanoSwarm` for the entity; `RenderAntenna` special renderer + item renderer | `proxy/ClientProxy.java:55-64` |
| Client hooks | Overlay registered on the Forge bus; `SmartHelmetHandler` on **both** FML and Forge buses | `proxy/ClientProxy.java:67-84` |

Config surface (`reference/Config.java`):

| Key | Default | Meaning | Source |
| --- | --- | --- | --- |
| `enableSmartHelmet` | `true` | Gates helmet recipes and antenna methods 0-3 | `:120-121` |
| `enableNanoBots` | `true` | Gates entity property registration and antenna methods 4-5 | `:141-142` |
| `numberOfInstructions` | `8` | Bots granted per successful infection; negative means "unlimited" (never reaches 0) | `:144-147` |
| `secondsBeforeReversal` | `5.0` | How long a synthesised key/mouse press is held before release | `:149-152`; `event/handler/RobotHandler.java:48-69` |

There is no config for antenna range, HUD size limits, packet rate, keylogging, or robot input.

---

## 9. Edge cases, bugs, limitations, performance, and exploits

### 9.1 Correctness bugs

| # | Bug | Evidence |
| --- | --- | --- |
| 1 | Label lost on chunk reload: writes `hasLabel`, reads `hashLabel` | `entities/EntityNanoBotSwarm.java:76,84` |
| 2 | `antennaIdentifier` is not null-checked in `writeEntityToNBT`/`onImpact`; an entity spawned through commands or a bad NBT path NPEs | `entities/EntityNanoBotSwarm.java:48,75` |
| 3 | Resolution event args are `(height, width)`, reversed relative to `getResolution()` | `tiles/TileEntityAntenna.java:217` vs `lua/LuaObjectHUD.java:113-114` |
| 4 | `huds` keyed by computer id: a second `getHUD` on the same computer overwrites the first, so the first coroutine never resolves or gets the wrong size | `tiles/TileEntityAntenna.java:123,212-219` |
| 5 | `getHUD` can suspend forever if the client never answers; `synchronized (this)` is held while suspended | `tiles/TileEntityAntenna.java:118-133` |
| 6 | `NanoProperties` is only registered while `enableNanoBots` is true; toggling it off leaves live infections with a null property → NPE on the next instruction | `event/handler/PropertiesHandler.java:14-18`; `items/ItemNanoSwarm.java:59` |
| 7 | `hud.getRemainingBots()` returns a negative number for "unlimited" | `lua/LuaObjectEntityControl.java:144-151` |
| 8 | Read-only getters consume the bot budget | `lua/LuaObjectEntityControl.java:111-162` |
| 9 | `setTarget(name)` resolves players in the same world only, but ignores dimension/range entirely (only the coordinate form is capped at 64) | `lua/LuaObjectEntityControl.java:248-250`; `:37` |
| 10 | `ScaleRequestResponsePacketHandler` casts the tile at the reported coordinates with no type check → `ClassCastException` if the block was removed/replaced, and an NPE if the dimension is unloaded | `network/ScaleRequestResponsePacket.java:57-62` |
| 11 | `TileEntityAntenna.label` is null until set; `setLabel` accepts `""` and `null`-ish values from Lua (a `nil` argument raises a Lua error instead) | `tiles/TileEntityAntenna.java:134-142,221-227` |
| 12 | `antenna_registry` is process-global and populated from `updateEntity`, `validate`, and entity NBT load; entries survive world unloads that skip `invalidate` | `tiles/TileEntityAntenna.java:41,177,184,190`; `entities/NanoProperties.java:44-47` |
| 13 | Entity hits always spawn a bot payload even if the swarm's antenna no longer exists: `addSwarmForEntity` silently no-ops but the throwable is still consumed | `items/ItemNanoSwarm.java:44-52` |
| 14 | 0-damage `attackEntityFrom` on impact can still trigger hurt animation/aggro on some entities and is not a "harmless" probe | `entities/EntityNanoBotSwarm.java:44` |
| 15 | `MessageCommand`'s per-player queue is only cleared by `sync`/`clear`; if a program dies, lines persist and are re-sent by the next HUD | `lua/LuaObjectHUD.java:81-86`; `smarthelmet/MessageCommand.java:32` |

### 9.2 Exploits and security risks

| Severity | Risk | Evidence |
| --- | --- | --- |
| Critical | A Lua program with antenna access can synthesise OS-level keyboard and mouse input on a linked player's machine (`java.awt.Robot`), including keys outside Minecraft | `lua/LuaObjectEntityControl.java:186-215`; `network/RobotEventPacket.java:61-98`; `event/handler/RobotHandler.java:16-147` |
| Critical | While a helmet is worn, **every** keystroke and click is forwarded to the antenna, not just while a helmet GUI is open → server-side keylogging of the player | `event/handler/SmartHelmetHandler.java:26-56` |
| Critical | Client input packets are trusted: no check that the sender is the player named inside, wears a helmet, or owns the antenna UUID. Any client can inject `keyInput`/`mouseInput`/`textboxEntry` into any antenna it can guess/observe | `network/InputEventPacket.java:54-64`; `network/TextFieldInputEventPacket.java:52-63` |
| High | Any client can report an arbitrary HUD resolution (including `0`, negative, or huge values) for any antenna, poisoning `getResolution()` | `network/ScaleRequestResponsePacket.java:53-62`; `tiles/TileEntityAntenna.java:212-219` |
| High | Unbounded `num` in `CommandPacket` → large array allocation from a network-controlled int | `network/CommandPacket.java:56-57` |
| High | HUD draw commands are unbounded in count, size, and texture path → client GPU/CPU stall, texture thrash, arbitrary item/block icon disclosure | `lua/LuaObjectHUD.java:128-171`; `smarthelmet/DrawTextureCommand.java:29-47` |
| High | `UUID.fromString` on packet strings without guards → netty-thread exception on malformed input | `network/InputEventPacket.java:36`; `network/TextFieldInputEventPacket.java:34` |
| High | No range/energy/cooldown/rate limit on antenna methods, robot input, whispers, or HUD pushes → remote control from any distance and dimension with unlimited throughput | `tiles/TileEntityAntenna.java:93-166` (no checks) |
| Medium | Antenna UUID duplication by block copy silently retargets helmets/swarms (registry last-write-wins) | `tiles/TileEntityAntenna.java:48-53,177,190` |
| Medium | `DrawTexture` item/block lookup + render is a cross-mod item oracle for any item in the pack | `smarthelmet/DrawTextureCommand.java:81-85` |
| Medium | `getPlayers()` leaks online player names (and implicitly helmet links) to any attached computer | `tiles/TileEntityAntenna.java:103-117` |
| Low | Force-open full-screen GUI (`GuiPacket`) can be used for a client-side soft-lock / phishing UI | `network/GuiPacket.java:38-51` |
| Low | Whisper injects arbitrary chat lines with a spoofable `<from>` prefix | `lua/LuaObjectEntityControl.java:217-225` |

### 9.3 Performance concerns

- Per-frame `new ArrayDeque<>(queued)` copy of the whole HUD list, twice per client tick when both
  GUI and overlay are active (`GuiHelmet.java:48`, `GuiSmartHelmetOverlay.java:36`).
- Per-frame `new ResourceLocation` and `new RenderItem` for texture/icon commands
  (`smarthelmet/DrawTextureCommand.java:31-46`).
- `getArmorModel` allocates a `ModelSmartHelmet` every frame (`items/ItemSmartHelmet.java:91`).
- Nano renderer runs `rng.nextGaussian()` 24 times per entity per frame and issues 8 matrix
  push/pop pairs (`client/models/ModelNanoBotSwarm.java:60-203,215-219`).
- Static client maps grow without bound per antenna UUID; the server-side static message map grows
  per player name and is never removed on logout (`smarthelmet/MessageCommand.java:32`).
- `associatedEntities` is a `CopyOnWriteArrayList` mutated on the entity-load path and read on the
  computer thread; correct but O(n) copy per add (`tiles/TileEntityAntenna.java:44,149`).
- `getPlayers` scans the full player list and parses a UUID string per player per call
  (`tiles/TileEntityAntenna.java:106-115`).
- HUD `sync()` serializes the entire command list on every call, including a fresh NBT compound per
  command (`network/CommandPacket.java:78-95`).

### 9.4 Limitations

- Only a helmet in armor slot 3 counts; no baubles/curios/other equipment slots.
- Only one antenna link per item; re-linking overwrites the UUID with no confirmation.
- HUD is fixed at the client's scaled resolution; no per-monitor or GUI-scale-specific layout.
- `MessageCommand` is fixed to top-left, white, 8 px line height, no wrapping or length cap.
- Buttons and text fields are replayed only on `initGui`; adding them at runtime without reopening
  the GUI has no effect.
- No server-side validation that a HUD command is drawable on the client's protocol version; adding
  a command type requires a client update with no version handshake.
- Nano swarm has no visual/particle feedback besides the throwable model and no infection indicator
  on the target.

---

## 10. Reusable ideas vs. implementation details not to copy

### Recommended reusable pieces

1. **Declarative draw-command list** (`smarthelmet/HelmetCommand.java:23-137`). A closed registry of
   `{name, fields, serialize, draw}` commands, replaced atomically per push, is a clean HUD model.
   Port it with a version field, bounds, and a command-count cap.
2. **Two-tier HUD API** (overlay vs. interactive GUI) with a method table per mode
   (`lua/LuaObjectHUD.java:94-106`). Explicitly separating "draw only" from "draw + buttons/text
   fields" keeps the permission story simple.
3. **Antenna as the single authority/peripheral for a wearable** (`tiles/TileEntityAntenna.java:33-166`).
   One block that both enumerates wearers and feeds their HUD is easier to secure than letting a
   helmet's own item act as a peripheral.
4. **Item-NBT linkage token** (`blocks/BlockAntenna.java:66-91`), i.e. right-click-to-pair with a
   UUID plus a human label. Keep the idea; replace the raw UUID with a server-issued, revocable
   link record.
5. **Resolution handshake with a coroutine yield** (`tiles/TileEntityAntenna.java:127-132`). Yielding
   instead of blocking the computer thread is the right pattern; add a timeout and correlation id.
6. **Per-player error messages and type validation helper** (`lua/LuaArgs.java:23-118`) and the
   "cannot be interacted with" gate pattern (`lua/LuaObjectEntityControl.java:113-118`).
7. **Bot/instruction budget as a resource** (`items/ItemNanoSwarm.java:55-66`) — conceptually good
   (a consumable control budget), but must charge only for mutating actions.
8. **Creative-tab-only availability plus a config gate** (`reference/Config.java:120-152`) — good
   pattern for a deliberately exotic/optional feature.
9. **Tests for the command registry and NBT round trip**
   (`src/test/java/.../smarthelmet/HelmetCommandTest.java:24-115`) — the registry test and the
   "unknown name is ignored" test should be carried over directly.

### Do not port

- Global static registries keyed by network-supplied UUIDs with no lifecycle
  (`antenna_registry`, `renderStack`, `messageStacks`).
- Client input forwarding from `InputEvent.FML` handlers (`SmartHelmetHandler`) — keylogging by
  construction.
- `java.awt.Robot` input synthesis anywhere in a Minecraft mod.
- 0-damage `attackEntityFrom` as an "infection" tag (`EntityNanoBotSwarm.java:44`).
- Bot-as-ammo charged per read.
- 1 Hz entity tracking plus per-frame `nextGaussian` jitter as a visual.
- `Class.forName`-style deserialization, or its `num`-sized array (`CommandPacket.java:56-57`).
- Vanilla `NBTTagCompound` set/get asymmetry (`hasLabel`/`hashLabel`) and the `"@NULL@"` sentinel.
- Full-screen `GuiHelmet` that force-opens from the server with no user affordance.
- A "reset" 1:1 crafting recipe that silently destroys NBT (`init/Recipes.java:246`).
- Antenna-as-UUID-holder with no block-position binding.

---

## 11. What a modern FuzziPeripherals port would require

Conventions to follow in this repo: `ContentRegistry` registration
(`content/ContentRegistry.java:63-120`), `IPeripheralAdapter` + `@ScriptCallable` +
`@PeripheralTypeId` + `@FeatureGroup` (`content/player/PlayerInterfaceAdapter.java:28-70`),
generated docs from metadata (`docs/reference/feeder.md`), packet classes as plain `IMessage` on
`ByteBuf` (`content/turtle/RidableTurtlePacket.java`), client-only helpers under `client/`
(`client/turtle/RidableTurtleInput.java`), and game tests under `src/gameTest`.

Suggested layout: `content/wearable/` (items, tile, entities, adapter, lua objects, packets),
`client/wearable/` (overlay, GUI, renderers, input), docs in `docs/reference/`.

### 11.1 Items and crafting

| Need | Notes |
| --- | --- |
| `ItemSmartHelmet` | Extend `ItemArmor` with a real material (decide: cosmetic vs. iron-tier). Override `getArmorTexture` (1.7.10 signature) and `getArmorModel`; cache the model instead of allocating per frame. |
| Link token | Item NBT should store a **server-side link id** (short opaque token), not a raw antenna UUID. Include a tooltip line via `ItemBlockTooltip`-style helpers. |
| `ItemNanoSwarm` | Keep stack size and dispenser behavior if the mechanic is kept. Add a cooldown (`Item#setMaxDamage`/`getMaxItemUseDuration` or an NBT tick stamp) and a "no antenna" failure message. |
| Recipes | Two shapeless crafts in `ContentRegistry` or a recipe registrar. Do **not** ship a 1:1 NBT-reset recipe; use a dedicated "unlink" action (sneak-right-click) or a crafting recipe with an explicit tag-clearing item. Gate on `Config.wearablesEnabled`. |
| Creative tab | Follow the existing content-tab pattern only if FuzziPeripherals has one; otherwise mirror how `ItemPermissionCard` is exposed. |

### 11.2 Entities

| Need | Notes |
| --- | --- |
| Throwable | `EntityThrowable` subclass with a small box, no gravity hacks beyond a config value, and a `writeEntityToNBT` that writes **all** fields (`linkId`, `label`, `owner`) with matching read keys. Guard the link id on read. |
| Infection | Do not bolt state onto `IExtendedEntityProperties` for every entity in the world. Options: a per-world `WorldSavedData` map `entityId -> infection`, or a capability if the target platform supports it. If extended properties are kept, register them unconditionally and make the config gate a runtime check, not a registration-time one. |
| Ownership | Store `ownerUUID` (linking player) and `antennaPos` (dimension + block coords) in the infection record. Reject control from a different antenna or a different owner. |
| Persistence | Serialize the antenna's `Set<UUID>` of infected entities in tile NBT so ordering bugs disappear, or resolve on demand by scanning loaded entities once per tick with a cache. |
| Visuals | Interpolate positions (`lastTickPosX/Y/Z`), render a small swarm with a single matrix push, reuse one `Random` per entity, and register the entity at 10-20 Hz update rate. |

### 11.3 Block and peripheral

| Need | Notes |
| --- | --- |
| `WearableControlTile` (antenna successor) | `TileEntity` + adapter, `@PeripheralTypeId("wearable_control")`, methods for `getWearers`, `getHud`, `setLabel`, `getLabel`, `getInfected`, `getInfectedEntity`, matching P++ semantics but with a better nameset. |
| Link binding | Bind on block position + dimension, not a floating UUID. Generate a UUID per tile but validate on load that no live tile already claims it; log and regenerate on collision. Keep the registry per-`World` (`WorldSavedData` or a `Map<World, Map<UUID, Tile>>`) and clear it on `invalidate`, `unload`, and server stop. |
| Range and energy | Add `Config.wearableRange` (default ~32 blocks), checked per operation against the wearer/entity distance. Optional RF/energy per operation if the pack expects it; at minimum a per-tick operation budget and a per-second packet budget (mirror `utils/RateLimiter` usage in `TileEntityChatBox.java:36`). |
| Permissions | Reuse the `ItemPermissionCard` model (`content/player/ItemPermissionCard.java`) or a new wearable permission card with flags `hud`, `input`, `control`, `infection`. Require a card (or the linking owner's UUID) on every mutating call: robot input, whisper, hurt/heal, target setting, HUD push. |
| Config | `wearablesEnabled`, `enableNanoBots`, `enableHelmetHud`, `enableHelmetInput`, `maxHudCommands`, `maxHudTextureSize`, `hudPushRate`, `wearableRange`, `botsPerSwarm`, and a hard `allowSyntheticInput` (default **false**). |

### 11.4 Lua API

| Need | Notes |
| --- | --- |
`getWearers() -> { [1..n] = name }` | Sorted for determinism; do not leak UUIDs.
`getHud(player) -> hud` | Return `nil` + a reason when the player is offline or not wearing a linked helmet. Coroutine yields with a ~5 s timeout and a correlation id.
`hud.getResolution() -> w, h` | Clamped to `1..16384`; returned as a table or two ints consistently.
`hud.drawString/texture/rect/line/background`, `hud.addButton/addTextField`, `hud.sync/clear/add` | Same surface, but every numeric field clamped and every string length-capped (`maxHudStringLength`), command count capped, texture paths restricted to a whitelist of namespaces or resource-pack-safe `ResourceLocation`s. Reject item/block icon lookup by default.
`hud.sendMessage(text, [color])` | Bound to the HUD instance, not a static map; cap lines (e.g. 16) and length.
Entity handle | `getHealth`, `getMaxHealth`, `isDead`, `getDisplayName`, `getBots` must be **free**. Charge one bot only for `hurt`, `heal`, `setTarget`, `setAttackTarget`, `setMovementTarget`, `setTurnAngle`, `toggleJumping`, `whisper`, and input synthesis. Return `false`/`nil` with a reason instead of throwing for denied actions.
Input synthesis | Gate behind a permission card **and** a config flag; send a client-side prompt ("program X wants to control your input") before the first synthesis per session; auto-expire the grant. Prefer injecting into Minecraft's key bindings (`KeyBinding.setKeyBindState`, `Minecraft.thePlayer.swingItem`) rather than OS-level `Robot`.
Whisper | Send via `EntityPlayer.addChatMessage`, no spoofed `<from>` unless the card allows it.

Documentation: annotate with `@ScriptCallable(name, description, returnTypes)` and `@Arg` so
`./gradlew generateDocs` produces `docs/reference/wearable_control.md`, matching
`docs/reference/feeder.md`.

### 11.5 Packets and client

| Need | Notes |
| --- | --- |
| `HudPushPacket` | Raw `ByteBuf` (precedent: `RidableTurtlePacket`): `int linkId`, `byte mode` (replace/append/clear), `short count`, then per-command `byte type` + fixed fields. Cap count (e.g. 256), lengths, and coordinates. No NBT-in-NBT.
| `HudInputPacket` | Client→server: only while the helmet GUI is open, or behind an explicit opt-in flag. Include `int linkId`, `byte kind`, `int key`, `boolean state`, `String text` truncated. Server validates: sender is online, wearing the helmet linked to `linkId`, within range of the tile, and holds input permission.
| `HudResolutionPacket` | Include a request id; server validates the request exists and the sender owns that HUD handle. Clamp to sane values, ignore unknown ids.
| `HudOpenPacket` | Only in response to a script call that the player has previously approved, or require the player to press a key to accept.
| Client overlay | `RenderGameOverlayEvent.Post` on `CROSSHAIRS` is fine, but keep a **single** per-link command list (no separate GUI/overlay maps), prune it on `ClientConnectedToServerEvent`/`ClientDisconnectedFromServerEvent`, on `LivingUpdateEvent` when the helmet is missing, and when a new replace push arrives.
| Client GUI | Reuse the command list; do not maintain a second render stack. Rebuild buttons/text fields from the list on `initGui`, and cap both counts.
| Textures | Cache `ResourceLocation` and `RenderItem` per command instance (created once at deserialization, not per frame). Bind only whitelisted namespaces.
| Renderers | `RenderNanoSwarm` with interpolation and one shared `Random`; `ModelSmartHelmet` cached as a static in the item; register renderers in the client proxy's `registerRenderers`.
| Input privacy | Do **not** subscribe to global `InputEvent.KeyInputEvent` unless a HUD is focused and the player opted in. When the GUI is open, forward events only to that GUI's link.

### 11.6 Tests and game tests

| Layer | Tests |
| --- | --- |
| JUnit (fast) | Command registry round-trip and unknown-type rejection (port `HelmetCommandTest`); command field clamping; packet encode/decode for each command with boundary values; link-id parsing from malformed NBT; infected-set NBT round trip; bot budget accounting (free reads, charged writes); `getWearers` sorting/filtering; permission-denial paths; config-gate matrix (helmet vs. nano, both on/off/one-off); rate limiter behaviour. |
| Game tests (`src/gameTest/.../WearableChecks`) | Place tile + computer, assert `getWearers` empty; equip a linked helmet on a fake player, assert listed; push a HUD, assert the client-side list is replaced and capped; simulate an out-of-range player and assert denial; simulate a forged input packet from another player and assert no event; assert tile NBT round trip preserves infections and labels; assert the entity label survives save/load; assert `Robot`-style synthesis is refused when the config flag is off. |
| Manual | Helmet GUI open/close, text field typing, button click, overlay draw at multiple GUI scales, two players with two helmets (no cross-talk), helmet removed mid-HUD (overlay disappears), antenna broken (HUD stops), server restart with infected entities. |

### 11.7 Migration and deprecation

- Add a `DEPRECATION-SCORECARD`-style note only if a P++ compatibility shim is desired; otherwise
  ship as new content with distinct ids (`fuzziperipherals:smart_helmet`, `:nano_swarm`,
  `:wearable_control`) to avoid NBT collisions with P++ worlds.
- If P++ worlds must migrate, map `identifier` (UUID string) to the new `linkId` table by scanning
  antenna tiles on first load, and drop the old `NANOBOT_PROPERTIES` tag after import.

---

## 12. Open questions

1. Is the Smart Helmet meant to be armor (protect) or purely a computer peripheral? P++ makes it
   cosmetic (`items/ItemSmartHelmet.java:74-86`), which is surprising for an "iron helmet" craft.
2. Should infection survive player death? P++ relies on the player entity's NBT; a modern port must
   decide explicitly (death = clear, or a persistent per-player record).
3. Should the HUD survive the antenna being broken/unloaded? P++ leaves the client's static stack
   rendering stale commands forever; a port should define a TTL or explicit clear.
4. Is cross-dimension control intended? P++ never checks, so a mechanism exists by accident. A port
   needs a config decision and a documented distance rule.
5. Should `drawTexture` support item/block icons at all, given the cross-mod disclosure risk? If
   yes, restrict to a config whitelist.
6. Is synthetic OS input in scope? If yes, it needs a consent flow and probably a separate mod
   ("input bridge") rather than being bundled with a HUD.
7. Is the nano-bot budget per-item, per-player, or per-antenna? P++ makes it per-entity, which
   allows one swarm to be split across many targets only by re-throwing.
8. Does FuzziPeripherals already have a wearable/equipment abstraction (baubles, armor slots) that
   the helmet should join, rather than reading `getCurrentArmor(3)` directly?
9. Should the antenna peripheral be `antenna` for compatibility, or a new type id? Compatibility
   affects existing Lua scripts and `peripheral.find("antenna")`.
10. Are there existing config keys (`Config` parity) that must be preserved for pack authors?

---

## 13. Exact file index

| Area | Files |
| --- | --- |
| Nano bot | `items/ItemNanoSwarm.java`, `entities/EntityNanoBotSwarm.java`, `entities/NanoProperties.java`, `event/handler/PropertiesHandler.java`, `client/models/ModelNanoBotSwarm.java`, `client/models/RenderNanoSwarm.java` |
| Smart helmet | `items/ItemSmartHelmet.java`, `client/models/ModelSmartHelmet.java`, `event/handler/SmartHelmetHandler.java`, `client/gui/GuiHelmet.java`, `client/gui/GuiSmartHelmetOverlay.java`, `client/gui/GuiHandler.java`, `smarthelmet/{HelmetCommand,AddButtonCommand,AddTextFieldCommand,DrawBackgroundCommand,DrawRectangleCommand,DrawStringCommand,DrawTextureCommand,MessageCommand}.java`, `lua/LuaObjectHUD.java`, `lua/LuaObjectEntityControl.java`, `lua/LuaArgs.java`, `mixins/early/GuiAccessor.java` |
| Antenna / peripheral | `blocks/BlockAntenna.java`, `tiles/TileEntityAntenna.java`, `tiles/MountedTileEntity.java`, `utils/IPlusPlusPeripheral.java` |
| Networking | `network/{CommandPacket,GuiPacket,InputEventPacket,TextFieldInputEventPacket,ScaleRequestPacket,ScaleRequestResponsePacket,RobotEventPacket,ChatPacket}.java`, `event/handler/RobotHandler.java`, `PeripheralsPlusPlus.java:109-152,204-205,213` |
| Registration / config / recipes | `init/ModItems.java`, `init/Recipes.java:240-261`, `reference/Config.java:120-152`, `reference/Reference.java:46-53`, `proxy/CommonProxy.java:65,87`, `proxy/ClientProxy.java:55-84`, `creativetab/CreativeTabPPP.java` |
| Assets / scripts | `src/main/resources/assets/peripheralsplusplus/lua/antenna/{helmet.lua,helmetList.lua,index.json}`, `assets/peripheralsplusplus/lang/en_US.lang:32-33`, `assets/peripheralsplusplus/textures/items/smartHelmet.png`, `assets/peripheralsplusplus/textures/models/armor/smartHelmet.png`, `assets/peripheralsplusplus/textures/models/nanoBotSwarm.png` |
| Tests | `src/test/java/com/austinv11/peripheralsplusplus/smarthelmet/HelmetCommandTest.java` |
