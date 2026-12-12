# Advanced Peripherals — AR Goggles and Wearable Design Spike

Status: read-only source spike. No production code changed. Branch: `spike/wearables-parity`.
Report path: `docs/spikes/wearables/advanced-peripherals.md`.

Scope: what the vendored Advanced Peripherals tree actually contains today, what the removed
AR Goggles feature was, and which adjacent systems are worth reusing or adapting for a
FuzziPeripherals wearable/AR track.

---

## 1. Method and evidence classes

Three distinct evidence classes are kept separate throughout this report, because they do not
have the same authority.

| Class | Meaning | How it was gathered |
|---|---|---|
| **Local code** | Facts verifiable in this checkout | `grep`/`find`/`read` over `migrate/advancedperipherals` |
| **Upstream code (historical)** | Removed code, only reachable from upstream git branches | `raw.githubusercontent.com` fetch of `IntelligenceModding/AdvancedPeripherals` at `release/1.18`, `dev/0.8-1.20.1` |
| **Published docs** | The mod's own wiki/docs prose | `docs.advanced-peripherals.de` (0.7 and 0.8 doc trees) |

Two local constraints worth stating up front:

1. `migrate/` is listed in the repository `.gitignore` (line `migrate/`), and
   `git ls-files migrate/advancedperipherals` returns **0** tracked files. There is therefore
   **no local git history** for the vendored tree. All "what was removed" statements come from
   upstream GitHub branches, not from local history.
2. The vendored tree is **upstream `dev/1.21.1`**, not a modified copy. Spot check: upstream
   `dev/1.21.1` `PeripheralsConfig.java` has `enableARGoggles` at line 66 and the definition at
   line 173 — byte-for-byte the same line numbers as the local file. So the remnants documented
   below are Advanced Peripherals' own leftovers, not artifacts introduced by this project.

### Version reality check (important for "borrow vs port")

| Fact | Value | Source |
|---|---|---|
| FuzziPeripherals target | Minecraft **1.7.10**, Forge 10.13.4.1614 | `gradle.properties` (`minecraftVersion`, `forgeVersion`) |
| FuzziPeripherals Java files | 389 | `find src/main/java -name "*.java"` |
| AP tree target | **NeoForge 1.21.x** (data components, `DeferredHolder`, `CustomPacketPayload`) | `migrate/.../AdvancedPeripherals.java`, `common/setup/DataComponents.java` |
| AP tree Java files | 237 | `find migrate/advancedperipherals -name "*.java"` |
| Historical goggles baseline | Forge 1.16.x–1.18.x, removed for 1.19+ | upstream `release/1.16`, `release/1.18` vs `release/1.19.2` |

Conclusion: **nothing here can be ported.** A 1.7.10 CC 3.5.0 add-on can only take *ideas and
contracts* from this code. This matches the existing rule in `docs/EXTERNAL-REFERENCES.md`
("No runtime or compile dependency", "Behavioural reference only").

---

## 2. Short answer

The local tree contains **five remnants and zero implementation** of AR Goggles:

- an item model, a worn-armor texture, an orphan block item model, one config flag, and one
  Patchouli cross-reference;
- no item class, no armor item, no renderer, no HUD overlay handler, no peripheral, no
  block, no block entity, no packet, no recipe, no lang key for the goggles themselves.

The historical feature was small and concrete: a **helmet-slot armor item** storing
`controller_pos` + `controller_level` in NBT, linked by right-clicking an **AR Controller**
block; the controller is a CC peripheral that accumulates a flat list of *draw actions*
(`ARRenderAction`) and renders them as a fullscreen HUD overlay on the wearing client.

Its design weaknesses are exactly the ones a FuzziPeripherals version must not reproduce:
no ownership or permission check anywhere, canvas state broadcast to every chunk-tracking
client, client-side state refreshed by a per-tick request when the block entity is not in
view, two permanently stubbed API methods, and a flat non-hierarchical canvas with no
hit-testing and no input.

---

## 3. What exists today (remnant inventory)

Exhaustive search: `grep -rn "ARGoggle|ar_goggles|ARGOGGLE|AR_CONTROLLER|ARController"
--include=*.java .` returns **only** the config field, and only because the field is named
`enableARGoggles`.

| # | Path | Line(s) | What it is | Status |
|---|---|---|---|---|
| R1 | `migrate/advancedperipherals/main/java/de/srendi/advancedperipherals/common/configuration/PeripheralsConfig.java` | 65–66, 171–173 | `// AR Controller` comment, `public final ModConfigSpec.BooleanValue enableARGoggles;`, `pop("AR_Controller", builder);`, `enableARGoggles = ... .define("enableARGoggles", true)` | **Stale flag.** No consumer anywhere. It is not even a valid gate any more: no item/peripheral reads it. |
| R2 | `.../resources/assets/advancedperipherals/models/item/ar_goggles.json` | 1–6 | `item/generated` model, `layer0 = advancedperipherals:item/ar_goggles` | **Broken model.** `textures/item/` contains only `book.png`, `chunk_controller.png`, `computer_tool.png`, `memory_card.png`, `metaphysics/`. `textures/item/ar_goggles.png` does **not** exist. |
| R3 | `.../resources/assets/advancedperipherals/textures/models/ar_goggles.png` | — | Worn-armor layer texture (exists) | **Orphan asset.** Referenced only by historical `ARGogglesItem#getArmorTexture`. |
| R4 | `.../resources/assets/advancedperipherals/models/item/ar_controller.json` | 1–6 | `"parent": "advancedperipherals:block/ar_controller"` | **Broken model.** There is no `models/block/` entry and no `blockstates/` directory at all in this tree. |
| R5 | `.../resources/assets/advancedperipherals/lang/en_us.json` | 19 | `"block.advancedperipherals.ar_controller": "Ar Controller"` | **Orphan lang key**, duplicated across every locale file (e.g. `af_za.json:19`, `ar_sa.json:19`, `az_az.json:19`, `be_by.json:19`, `bg_bg.json:19`, …). There is **no** `item.advancedperipherals.ar_goggles` key and no goggles tooltip key in any locale. |
| R6 | `.../resources/assets/advancedperipherals/patchouli_books/manual/en_us/entries/items/memory_card.json` | 8 | Text page says the "AR Goggles" work with the Inventory Manager and links `items/ar_goggles` plus `https://docs.advanced-peripherals.de/items/ar_goggles/` | **Stale doc link.** `patchouli_books/.../entries/items/` has `chunk_controller`, `computer_tool`, `memory_card`, `pocket_computers` — no `ar_goggles` entry, so the internal link is dead. |

### Things that look like goggles remnants but are not

| Path | Line | Finding |
|---|---|---|
| `.../common/data/RecipesProvider.java` | 84 | `ModItems.buildGoggles` is **MineColonies** `minecolonies:build_goggles` (see `generated/resources/data/advancedperipherals/recipe/colony_integrator.json:15`). Unrelated to AR. |
| `.../common/setup/Items.java` | 1–22 | Registers 9 items; **no** goggles item. |
| `.../common/setup/Blocks.java` | 18–29 | Registers 12 blocks; **no** `AR_CONTROLLER`. |
| `.../common/setup/BlockEntityTypes.java` | 12 `register(...)` calls | **No** `AR_CONTROLLER` block entity type. |
| `generated/resources/data/advancedperipherals/recipe/` | 19 files | **No** `ar_goggles.json` / `ar_controller.json`. `grep -rl "ar_controller\|ar_goggles" generated/` returns nothing. |
| `.../network/toclient/ToastToClientPacket.java` | whole file | Survives, but is now the transport for `chat_box.sendToastToPlayer`, not AR. It was authored in the AR era (`SystemToast`-style transient notification), so it is the one *live* piece of client-notification infrastructure with AR lineage. |

Remnant count: **6** (R1–R6) if the stale Memory Card documentation page is counted, **5** if only
code/assets are counted.

---

## 4. The historical AR Goggles feature (0.5b → 1.18.x)

Introduced in **0.5b** ("Added the AR Controller and AR Goggles, made by Olfi01#6413"), extended in
**0.5.2b** (`fillCircle`, `drawCircle`, `drawItemIcon`), "slightly buggy" through 1.18, and
**completely disabled in 1.19.x**. It was reworked into **Smart Glasses** in the unreleased 0.8
line.

Presence by upstream branch:

| Branch | `ARGogglesItem` | `ARControllerPeripheral` | `SmartGlassesItem` |
|---|---|---|---|
| `release/1.16` | yes | yes | no |
| `release/1.17` | (yes, not separately verified) | (yes) | no |
| `release/1.18` | yes | yes | no |
| `release/1.19.2` | **no** | **no** | no |
| `release/1.20.1` | **no** | **no** | no |
| `release/1.21.1` / `dev/1.21.1` | **no** | **no** | no |
| `dev/0.8-1.20.1` | no | no | **yes** |

### 4.1 Item and equipment model

`release/1.18:src/main/java/de/srendi/advancedperipherals/common/items/ARGogglesItem.java`

| Aspect | Implementation |
|---|---|
| Class | `ARGogglesItem extends ArmorItem` |
| Material / slot | `ArmorMaterials.LEATHER`, `EquipmentSlot.HEAD`, `stacksTo(1)` |
| Worn texture | `advancedperipherals:textures/models/ar_goggles.png` via `getArmorTexture` |
| Binding NBT | `controller_pos` = `int[3]`; `controller_level` = dimension id string (`level.dimension().toString()`) |
| Binding action | `useOn` on the `AR_CONTROLLER` block: writes both NBT keys, shows action bar `text.advancedperipherals.linked_goggles` |
| Secondary slot | Curios support via `initCapabilities` → `CuriosHelper.createARGogglesProvider(stack)` when Curios is loaded |
| Tooltip | `item.advancedperipherals.tooltip.ar_goggles`, plus `... .binding` = "Bound to controller at %d %d %d." |
| Gating | Tooltip only: appends `item.advancedperipherals.tooltip.disabled` when `enableARGoggles` is false. **The item is not actually prevented from working.** |
| Client tick | `onArmorTick` → `clientTick(LocalPlayer, ItemStack)`; server side is a no-op (`SideHelper.isClientPlayer`) |

Critical detail — the goggles hold **only a block position and dimension**, not an owner, not a
controller id, not a link list, and not a security token. Multiple goggles can bind to one
controller; one pair of goggles binds to exactly one controller (last click wins).

### 4.2 AR Controller block and canvas state

`release/1.18:.../common/blocks/blockentities/ARControllerEntity.java`

- `List<ARRenderAction> canvas` plus `Optional<int[]> virtualScreenSize`.
- `addToCanvas(action)`:
  - rejects the action if `canvas.contains(action)` (uses `ARRenderAction#equals`);
  - if the new action has a non-null `id`, removes any existing action with the same id first;
  - appends, then `blockChanged()`.
- `blockChanged()` = `setChanged()` + `level.sendBlockUpdated(pos, state, state, 3)`.
- Persistence: `saveAdditional` writes `canvas` as a `ListTag` of action compounds plus
  `virtual_screen_size` `int[2]`; `deserializeNBT` reverses it.
- Sync: `getUpdateTag`/`handleUpdateTag`/`getUpdatePacket`/`onDataPacket` all funnel through the
  same NBT, i.e. **the whole canvas is resent on every change** as a block-entity data packet.
- `getCanvas()` returns a copy with the virtual screen size stamped into every action
  (`copyWithVirtualScreenSize`), which is how relative-mode scaling reaches the client without
  the client knowing about relative mode at all.

### 4.3 Lua API (complete, `arController` / `ar_controller`)

`release/1.18:.../common/addons/computercraft/peripheral/ARControllerPeripheral.java`.
Peripheral type string in the historical build: `arController`. The 0.7 docs note the 1.21.1+
type is `ar_controller`; both names appear in the docs table.

| Method | Args | Notes |
|---|---|---|
| `isRelativeMode()` | — | returns `true` alone, or `true, width, height` when relative mode is on |
| `setRelativeMode(enabled, w?, h?)` | bool, int?, int? | throws `LuaException` if enabling without width/height |
| `drawString(text, x, y, color)` | | |
| `drawStringWithId(id, text, x, y, color)` | | replace-in-place by id |
| `drawCenteredString(text, x, y, color)` | | |
| `drawCenteredStringWithId(id, text, x, y, color)` | | |
| `drawRightboundString(text, x, y, color)` | | right-aligned |
| `drawRightboundStringWithId(id, text, x, y, color)` | | |
| `horizontalLine(minX, maxX, y, color)` | | |
| `horizontalLineWithId(id, minX, maxX, y, color)` | | |
| `verticalLine(x, minY, maxY, color)` | | |
| `verticalLineWithId(id, x, minY, maxY, color)` | | |
| `fill(minX, minY, maxX, maxY, color)` | | rect |
| `fillWithId(id, minX, minY, maxX, maxY, color)` | | |
| `fillGradient(minX, minY, maxX, maxY, colorFrom, colorTo)` | | |
| `fillGradientWithId(id, ..., colorFrom, colorTo)` | | |
| `drawCircle(x, y, radius, color)` | | added 0.5.2b |
| `drawCircleWithId(id, x, y, radius, color)` | | |
| `fillCircle(x, y, radius, color)` | | added 0.5.2b |
| `fillCircleWithId(id, x, y, radius, color)` | | |
| `drawItemIcon(itemId, x, y)` | | added 0.5.2b |
| `drawItemIconWithId(id, itemId, x, y)` | | |
| `clear()` | — | clears entire canvas |
| `clearElement(id)` | | removes one id |
| `getPlayerRotationY()` | — | **stub, always returns 0** (upstream issue #307) |
| `getPlayerRotationZ()` | — | **stub, always returns 0** (upstream issue #307) |

Every drawing method is `@LuaFunction(mainThread = true)` and, importantly, **does not go through
`withOperation`** — there is no fuel cost, no cooldown, no rate limit, and no argument-count
validation on the peripheral side. Colors are raw `int` (documented as hex, e.g. `0xff00ff`).

### 4.4 Rendering / UI

`release/1.18:.../common/argoggles/ARRenderAction.java`, `RenderActionType.java`,
`client/HudOverlayHandler.java`

- `RenderActionType` enum with a required-int-arg count per type:
  `DRAW_CENTERED_STRING(3)`, `DRAW_STRING(3)`, `FILL(5)`, `HORIZONTAL_LINE(4)`,
  `VERTICAL_LINE(4)`, `FILL_GRADIENT(6)`, `DRAW_RIGHTBOUND_STRING(3)`, `DRAW_CIRCLE(4)`,
  `FILL_CIRCLE(4)`, `DRAW_ITEM_ICON(2)`. `ensureArgs` logs and skips malformed actions.
- `ARRenderAction` = `id?` + `type` + `stringArg` + `int[] intArgs` + `Optional<int[]>
  virtualScreenSize`. NBT keys: `type`, `string_arg`, `int_args`, `virtualScreenSize`.
- Coordinate transform in `relativeX/relativeY/relativeAverage`:
  - relative mode: negative coordinate is measured from the far edge (`size + x`), then scaled
    `x / virtualSize * windowSize`;
  - absolute mode: negative coordinate is measured from the window edge.
  This "negative coordinates anchor to the right/bottom" rule is the single most reusable UI idea
  in the whole feature, and the docs call it out explicitly.
- Painting: `HudOverlayHandler` subscribes to `RenderGameOverlayEvent.Post` at
  `EventPriority.LOWEST`, iterates the action list, and calls `action.draw(mc, poseStack, w, h)`
  with the **window** width/height. It re-binds `GUI_ICONS_LOCATION` afterwards. Canvas is cleared
  on `PlayerLoggedInEvent` "to prevent old renders from other worlds/servers".
- There is no clipping, no z-order control beyond list order, no opacity field, no font scaling,
  no texture/image drawing, and no mouse or keyboard input of any kind. It is a one-way HUD.

### 4.5 Networking

`release/1.18:.../network/messages/`

| Message | Direction | Payload | Handler |
|---|---|---|---|
| `UpdateHudCanvasMessage` | S→C | whole canvas as NBT (`NbtIo` over `FriendlyByteBuf`) | `HudOverlayHandler.updateCanvas(list)` |
| `RequestHudCanvasMessage` | C→S | `BlockPos` + dimension key string | looks up the `ARControllerEntity` in that dimension, replies with `UpdateHudCanvasMessage` |
| `ClearHudCanvasMessage` | S→C | empty | `HudOverlayHandler.clearCanvas()` |

Two independent delivery paths exist, and this is the design's biggest structural weakness:

1. **Passive (block-entity sync).** Every canvas mutation calls `sendBlockUpdated(..., 3)`, so
   every client tracking that chunk receives the full canvas. The goggles client simply reads the
   block entity in `ARGogglesItem.clientTick` (`level.getBlockEntity(pos)` → `getCanvas()` →
   `HudOverlayHandler.updateCanvas`).
2. **On-demand (request/response).** If the block entity is absent (unloaded chunk, different
   dimension, out of view distance), the goggles client sends `RequestHudCanvasMessage` **every
   client tick** and stops rendering until a response arrives.

Consequences: the canvas is visible to clients that are not wearing goggles (data exposure);
updates are full-state, never deltas; there is no server-side "who is wearing goggles" registry;
and out-of-range behaviour is per-tick request spam rather than a subscription.

### 4.6 Security model

There is **none**, and this is documented for the record rather than as a suggestion:

| Vector | Historical behaviour |
|---|---|
| Who may draw | Any computer attached to the controller peripheral. No owner, no `getOwner()`, no memory card. |
| Who may link | Any player who right-clicks the controller while holding goggles. No permission, no sneak-gate, no cooldown. |
| Who may read the canvas | Any client tracking the chunk receives it via block-entity sync, goggles or not. |
| Cross-dimension | Supported implicitly by `controller_level`; the request message resolves any dimension. |
| Canvas size | Unbounded `List<ARRenderAction>`; each action is unbounded `stringArg` length. No cap. |
| Rebind | Re-clicking a different controller silently overwrites `controller_pos`. |
| Config gate | `enableARGoggles` is only checked for the *tooltip*; the item and peripheral remain functional. |

The 0.7 docs themselves flag the system as buggy and describe a rework, which is consistent with
the absence of any permission model.

### 4.7 Known limitations (code-visible)

| Limitation | Evidence |
|---|---|
| `getPlayerRotationY`/`Z` are hardcoded `return 0` | `ARControllerPeripheral.java`, marked `//TODO - 0.8r: These two functions do not work` with issue #307 |
| Identical draw calls with different ids collapse | `addToCanvas` uses `canvas.contains(action)`; `ARRenderAction#equals` compares `type`, `stringArg`, `intArgs` and **ignores `id`** |
| Duplicate `equals`/`hashCode` asymmetry | `hashCode` includes `id` and `virtualScreenSize`; `equals` includes neither |
| No argument validation | `drawString` etc. accept `int`/`String` and rely on CC's type coercion; only `ensureArgs` at *render* time guards, logging client-side |
| Full-state sync | `getUpdatePacket` serializes the entire canvas |
| Request spam | `clientTick` sends a request per tick while the block entity is unloaded |
| Rendering on the wrong thread assumptions | All Lua functions are `mainThread = true`; fine, but every call also triggers a block update packet |
| Disabled in 1.19 | upstream branch evidence; docs state "completely disabled in 1.19x" |

### 4.8 Crafting and registration (historical)

Recipes at `release/1.18:src/generated/resources/data/advancedperipherals/recipes/`:

- `ar_goggles`: shaped `"GSG" / " E "`, `G = forge:glass/black`, `S = forge:rods/wooden`,
  `E = forge:ender_pearls`.
- `ar_controller`: shaped `"GEG" / "ECE" / "GEG"`, `G = minecraft:smooth_stone`,
  `E = forge:ender_pearls`, `C = advancedperipherals:peripheral_casing`.

Lang keys in `release/1.18:src/main/resources/assets/advancedperipherals/lang/en_us.json`:
`item.advancedperipherals.ar_goggles`, `item.advancedperipherals.tooltip.ar_goggles`,
`item.advancedperipherals.tooltip.ar_goggles.binding`,
`item.advancedperipherals.tooltip.ar_controller`, `block.advancedperipherals.ar_controller`,
`text.advancedperipherals.linked_goggles`.

Only `block.advancedperipherals.ar_controller` survives in the local tree (R5).

### 4.9 What replaced it: Smart Glasses (0.8 line)

Fetched from `dev/0.8-1.20.1`; this is the modern direction and is a *different product*:

- `SmartGlassesItem extends ArmorItem implements IComputerItem, IMedia` — a **pocket computer worn
  on the head**, with `InstanceId`/`SessionId` NBT, a `SmartGlassesComputer`, `SmartGlassesMenuProvider`,
  `SmartGlassesItemHandler`, `SmartGlassesSlot`, `SmartGlassesSideAccess`.
- Curios integration via `SmartGlassesCurio`; `NBT_ON`/`NBT_LIGHT` state.
- A module system: `smartglasses/modules/` with `IModule`, `IModuleItem`, `ModulePeripheral`,
  `ModulePeripheralOwner`, and module families `hotkey/`, `keyboard/`, `nightvision/`, `overlay/`.
- Docs (0.8): `isEquipped() -> boolean`, `getOwner() -> table|nil`, and a `smartglasses` Lua API that
  exists only on that device so scripts can detect where they run.

This matters for the parity discussion: **AP's own answer to the AR Goggles' weaknesses was to
stop building an overlay and instead build a wearable computer with modules.** FuzziPeripherals
should not copy that either (see `docs/TERMINAL-GLASSES-ANALYSIS.md` §4.2), but the escalation is
informative: overlay-only was not sufficient, and the missing piece was *interaction and
identity*, not drawing primitives.

---

## 5. Related current systems in the vendored tree

These are the pieces that a wearable/AR design would actually lean on. All line numbers are from
`migrate/advancedperipherals/main/java/de/srendi/advancedperipherals/`.

### 5.1 Inventory Manager + Memory Card (ownership model)

| Piece | Path:line | Behaviour |
|---|---|---|
| Memory Card item | `common/items/MemoryCardItem.java:18-60` | `stacksTo(1)`; right-click toggles `DataComponents.OWNER` (a `UUID` data component) on/off; action-bar feedback; client tooltip resolves UUID→name through `ClientUUIDCache` |
| Owner component | `common/setup/DataComponents.java:24` | `OWNER = registerUUID("owner_id")` — persistent + network-synchronized |
| Inventory Manager block entity | `common/blocks/blockentities/InventoryManagerEntity.java:29-72` | single-slot inventory; only accepts `MemoryCardItem` (`canPlaceItemThroughFace`); on `setItem` it **copies the card's owner UUID into the block entity and then strips `OWNER` from the card**; `loadAdditional`/`saveAdditional` persist `ownerId` |
| Owner resolution | `InventoryManagerEntity.java:94-99` | `ServerLifecycleHooks.getCurrentServer().getPlayerList().getPlayer(owner)` — **online-only** |
| Guard | `common/addons/computercraft/peripheral/InventoryManagerPeripheral.java:200-204` | `getOwnerPlayer()` throws `LuaException("The Inventory Manager doesn't have a memory card or it isn't bound to a player.")` |
| Player inventory access | same file, `:100-197` | `getItems`, `list`/`getItems` aliases, `getItemsChest`, `getArmor`, `isPlayerEquipped`, `isWearing`, `getEmptySpace`, `isSpaceAvailable`, `getFreeSlot`, `getItemInHand`, `getItemInOffHand` |
| Slot mapping | same file, `:206-222` | `100–103` = armor via `PlayerArmorInvWrapper` (index rebased by `-100`), `36` = offhand via `PlayerOffhandInvWrapper`, everything else `PlayerInvWrapper`; `ArmorSlot` enum maps `103/102/101/100` to HEAD/CHEST/LEGS/FEET |
| Transfer | `addItemToPlayer` / `removeItemFromPlayer` (`:60-99`) | builds an `ItemFilter` from a Lua table, resolves the target container from a relative side, then `InventoryUtil.moveItem` |

Observations for a wearable design:

- This is a **card-as-credential** model, and it is deliberately one-directional: the block holds
  the identity, the card is scrubbed, so revoking means removing the card.
- There is no per-capability split — a bound Inventory Manager can withdraw from the owner's
  inventory with no separate permission flag. It is all-or-nothing.
- Online-only owner resolution means offline players' inventories are unreachable by design.
- The armor-slot numbering (`100..103`) plus offhand (`36`) is the closest thing in AP to a
  "worn items" contract, and it is 1.21-specific in detail but sound as a *concept*.

### 5.2 Player Detector (player sensing, privacy)

`common/addons/computercraft/peripheral/PlayerDetectorPeripheral.java`

| Method | Line | Note |
|---|---|---|
| `getOnlinePlayers()` | 63 | global enumeration |
| `getPlayersInCoords(first, second)` | 68 | two-corner region |
| `getPlayersInCubic(x, y, z)` | 79 | centred cube |
| `getPlayersInRange(range)` | 88 | radius |
| `isPlayerInCoords` / `isPlayerInCubic` / `isPlayerInRange` | 110–131 | booleans |
| `getPlayerPos` / `getPlayer` | 133 | `playerSpy` gate at 134; range clamp; optional random error at 148–163; `morePlayerInformation` at 187 adds uuid, name, yaw, pitch, dimension, eyeHeight, health, maxHealth, airSupply, respawnPosition/Dimension/Angle |

Three constructors — `PeripheralBlockEntity` (47), `ITurtleAccess + TurtleSide` (51),
`IPocketAccess` (55) — show the owner-abstraction pattern in practice: **one peripheral class, three
physical hosts.**

Relevance to wearables: a head-worn device is *the* natural source of accurate player pose
(yaw/pitch/eye height). AP's fuzzing options (`playerSpyRandError`, `playerSpyPreciseMaxRange`,
`playerSpyRandErrorAmount`, `PeripheralsConfig.java:110-114`) exist precisely because pose/position
is sensitive; a wearable that reports its own wearer's pose is a much narrower — and more
defensible — feature than a block that spies on everyone.

### 5.3 Chat Box (per-player delivery, safety filters)

`common/addons/computercraft/peripheral/ChatBoxPeripheral.java`

| Method | Line | Scope |
|---|---|---|
| `sendMessage` | 168 | public chat |
| `sendFormattedMessage` | 112 | JSON component chat |
| `sendMessageToPlayer` | 367 | targeted chat |
| `sendFormattedMessageToPlayer` | 223 | targeted, JSON |
| `sendToastToPlayer` | 424 | transient client toast via `ToastToClientPacket` |
| `sendFormattedToastToPlayer` | 287 | formatted toast |

Every method funnels through `withChatOperation` (line 69), which is where the **safety policy**
lives:

- `chatBoxMessageSize` length check (default 1024, max 8192) — comment explicitly notes oversized
  messages can disconnect players;
- `chatBoxMaxRange` (default -1 = infinite) and `chatBoxMultiDimensional`;
- `chatBoxPreventRunCommand`, `chatBoxWrapCommand` ("wrap and execute with zero permission, in
  order to prevent operators accidentally running dangerous commands");
- `chatBoxBannedCommands` prefix/regex list (`PeripheralsConfig.java:81-99`): `/execute`, `/op`,
  `/deop`, `/gamemode`, `/gamerule`, `/stop`, `/give`, `/fill`, `/setblock`, `/summon`,
  `/whitelist`, `^/ban-(?:ip)?\s*`, `^/pardon-(?:ip)?\s*`, `^/save-(?:on|off)\s*`.

The chat event feed is a static `EvictingQueue` pair in `common/events/Events.java:30-32`
(`messageQueue` size 50, `playerMessageQueue` size 50) with monotonic ids, `$`-prefix
hidden-message convention (lines 88–92), and `traverseChatMessages`/`traversePlayerMessages`
cursor walkers (126, 140).

Relevance to wearables: this is the closest existing **per-player push channel** plus the closest
existing **text-safety policy**. A HUD feed should reuse the policy shape (`maxLength`, `maxRange`,
dimension gate, forbidden-content list) rather than inventing one.

### 5.4 Environment / geo / block reader (overlap with wearable sensing)

| Peripheral | Path | Overlap with a head-worn sensor |
|---|---|---|
| `environment_detector` | `.../peripheral/EnvironmentDetectorPeripheral.java:95-237` | biome, sky/block/day light, time, slime chunk, dimension list, moon phase/name, weather, `scanEntities(radius)`, `scanCost(radius)`, `canSleepHere`/`canSleepPlayer` |
| `geo_scanner` | `.../peripheral/GeoScannerPeripheral.java:94-142` | `cost(radius)`, `chunkAnalyze()`, `scan(...)` |
| `block_reader` | `.../peripheral/BlockReaderPeripheral.java` | single-block NBT read |
| `energy_detector`, `nbt_storage`, `compass` | `.../peripheral/` | unrelated host shapes but same owner pattern |

Note `scanCost(radius)` / `cost(radius)` — these are the *queryable* counterparts to the operation
system, which is the right ergonomic: Lua can ask what a scan will cost before performing it.

### 5.5 Owner / ability architecture and operation costs

The abstraction worth understanding, because it is the only genuinely portable *idea* here:

```
IPeripheralOwner                      (lib/peripherals/IPeripheralOwner.java)
├── BasePeripheralOwner               (ability map; attachAbility/getAbility/getAbilities)
│   ├── BlockEntityPeripheralOwner    (NBT storage; FUEL via TileEntityFuelAbility; ops via NBT "cooldowns")
│   ├── PocketPeripheralOwner         (data-component storage; InfinitePocketFuelAbility if configured)
│   └── TurtlePeripheralOwner         (FUEL via TurtleFuelAbility; fake player; movement)
PeripheralOwnerAbility<T>             (typed ability keys: FUEL, OPERATION)
OperationAbility                      (lib/peripherals/... owner/OperationAbility.java)
FuelAbility<T>                        (owner/FuelAbility.java)
```

| Concept | Path:line | Detail |
|---|---|---|
| Ability registry | `owner/BasePeripheralOwner.java:14-30` | `Map<PeripheralOwnerAbility<?>, IOwnerAbility>`; typed keys are plain marker objects (`PeripheralOwnerAbility.FUEL`, `.OPERATION`) |
| Plugin/operation attachment | `lib/peripherals/BasePeripheral.java:65-90` | plugins contribute `BoundMethod`s; plugin operations are auto-registered onto the owner's `OperationAbility`; attaching an operation to a non-operational owner throws |
| Operation gate | `lib/peripherals/BasePeripheral.java:158-166` → `owner/OperationAbility.java:92-133` | order: **cooldown → check → fuel cost → method → success callback → set cooldown** |
| Failure surface | `owner/OperationAbility.java:153` | `FailReason{ COOLDOWN, NOT_ENOUGH_FUEL, CHECK_FAILED }`; returns `(nil, "… is on cooldown" / "Not enough fuel for operation")` |
| Cost curves | `common/addons/computercraft/operations/SingleOperation.java:23-60` | per-operation base cooldown/cost × `DistancePolicy{IGNORED, LINEAR, SQRT}` × `CountPolicy{MULTIPLY}`; e.g. `DIG(1000,1)`, `CAPTURE_ANIMAL(50000,100)`, `WARP(1000,…,1)`, `ACCURE_PLACE(1000,…,1)` |
| Fuel economy | `owner/FuelAbility.java:44-76` | consumption multiplier `2^(rate-1)`; `consumeFuel(count, simulate)`; cooldown is *reduced* by the consumption rate (`cooldown / rate`) — i.e. "pay more fuel, act faster" |
| Initial cooldown | `lib/LibConfig.java:9-31` | cooldowns ≥ 6000 ms are applied on peripheral registration to stop import-time bursts |
| Queryable surface | `owner/OperationAbility.java:145-151` + `BasePeripheral.java:120-123` | `getOperationCooldown(name)` and `getConfiguration()` returning every operation's `computerDescription()` |

Two concrete bugs to avoid copying if this pattern is ever re-implemented:

1. `OperationAbility.setCooldown` (`:33-51`) runs **both** the block-entity NBT branch and the
   data-component branch — missing `else`/`return`.
2. `FuelAbility.setConsumptionRate` (`:52-59`) builds a `PatchedDataComponentMap`, sets
   `FUEL_CONSUMPTION_RATE`, and **never calls `owner.putDataStorage(...)`** — the rate is not
   persisted.

### 5.6 Client, key bindings and network

Current state (thin, because the AR client code is gone):

| Piece | Path | Detail |
|---|---|---|
| Key binding | `client/KeyBindings.java:8` | exactly one: `DESCRIPTION_KEYBINDING`, default `LEFT_CONTROL`, used only for item tooltips (`common/items/base/BaseItem.java:55-63`) |
| Client registry | `client/ClientRegistry.java:27-46` | menu screens + turtle upgrade modellers + key mappings; **no** HUD overlay, **no** armor renderer |
| Turtle modellers | `client/MetaTurtleUpgradeModeller.java`, plus `TurtleUpgradeModeller.sided/flatItem` registrations | per-upgrade item/sided models |
| Network | `network/APNetworking.java:26-38` | three payloads only: `toasttoclient`, `usernametocache` (S→C), `retrieveusername` (C→S) |
| UUID cache | `client/ClientUUIDCache.java`, `network/toclient/UsernameToCachePacket.java` | client keeps UUID→name; server answers profile-cache lookups |
| Toast | `common/util/ToastUtil.java:15-25` | deliberately outsourced "so we do not class-load client code on the server"; guard in `ToastToClientPacket.handle` checks `FMLEnvironment.dist.isClient()` |

Relevance: there is **no existing player-bound client render state machine** left to reuse. The
`toasttoclient` channel is the only S→C per-player push, and it is fire-and-forget.

### 5.7 Config and registration patterns

| Pattern | Evidence |
|---|---|
| Config split | `common/configuration/APConfig.java` plus `GeneralConfig`, `PeripheralsConfig`, `MetaphysicsConfig`, `WorldConfig`, `UnsafeConfig`; each is a `ModConfig.Type` with its own file name (`PeripheralsConfig.getFileName() = "peripherals"`) |
| Feature flag per peripheral | `enableInventoryManager`, `enableChatBox`, `enablePlayerDetector`, … each attached to the item/block via `APItem`/`APBlockItem` supplier and checked in `peripheral.isEnabled()` |
| Disabled peripheral shim | `lib/peripherals/DisabledPeripheral.java` returned by `lib/pocket/BasePocketUpgrade.java:30-35` when `isEnabled()` is false |
| Deferred registration | `common/setup/Registration.java` + `Blocks`/`Items`/`BlockEntityTypes`/`DataComponents`/`CCRegistration`/`ContainerTypes`/`CreativeTabs` |
| Addon gating | `common/addons/APAddon.java` + `ModLoadedCondition` in recipes (`RecipesProvider.java:84`) |
| Data components for item state | `common/setup/DataComponents.java:18-42` — `OWNER`, `ABILITY_COOLDOWN`, `FUEL_CONSUMPTION_RATE`, `TURTLE_UPGRADE_STORED_DATA`, … always `persistent(...).networkSynchronized(...)` |
| Docs | Patchouli manual (`assets/.../patchouli_books/manual/en_us/entries/{items,peripherals,metaphysics}/`) — the surviving Memory Card page is the one that still mentions goggles (R6) |

---

## 6. Overlap matrix

| Capability | AP AR Goggles (historical) | Plethora glasses (`migrate/plethora/.../modules/glasses/`) | OPA terminal glasses (target) | P++ smart helmet (merged track) | FuzziPeripherals today |
|---|---|---|---|---|---|
| Physical form | helmet armor item + controller block | module in neural interface | armor item + bridge block + wireless keyboard | helmet + antenna registry | **none** |
| Identity | `controller_pos` + dimension in item NBT | via neural interface host | terminal GUID (`openp.guid`) + bridge GUID | per-player HUD handle | `ItemPermissionCard` profile+flags (`content/player/ItemPermissionCard.java:19-22`) |
| Ownership/authz | **none** | module container per host | bridge users + capture control | antenna label scope | permission card, union of grants, re-read per call (`PlayerAccess.java:56-73`) |
| Draw model | flat `ARRenderAction` list, 10 primitives, id-replace | object hierarchy, 2D + 3D, groups, properties, `getDocs()` | object factory + container, ~15 drawables, `getX`/`setX` | GUI widgets + queued message area | none |
| Coordinate model | absolute px or virtual-screen relative; negative anchors to right/bottom | screen + world frames | anchors/alignment per object | resolution handshake | none |
| Input | **none** | none in 1.12 branch | capture + key/mouse/component hit-test events | buttons/text fields + input events | `GuiPlayerInterface` container only |
| Sync | full canvas via BE update packet + request/response | add/remove/update messages | snapshot + delta, `sync()` gate | per-player render stack | `PlayerInventorySync` (inventory only) |
| Rendering hook | `RenderGameOverlayEvent.Post`, `LOWEST` | own Framebuffer overlay | GUI + overlay layers | GUI + overlay modes | **no `RenderGameOverlayEvent` usage at all** (`grep` over `src/main/java`) |
| Cost/fuel | none | module costs | none | none | none |
| Offline safety | fails to resolve, no cleanup | — | logout/respawn cleanup required | registry cleanup | online-only resolution (`PlayerInventoryTile`-style) |

Positioning summary:

- **AP AR Goggles** = the *thinnest possible* overlay: a remote framebuffer of primitives, one
  writer, no reader identity. Excellent minimal contract, unacceptable security and interaction.
- **Plethora** = the best object model (hierarchy, 3D, properties) and the wrong host (neural
  interface).
- **OPA terminal glasses** = the right lifecycle (bridge, GUID, global/private surfaces, capture
  control) and the compatibility target already chosen in `docs/TERMINAL-GLASSES-ANALYSIS.md`.
- **P++ smart helmet** = the right *surface modes* (passive HUD vs interactive GUI) and the right
  resolution-handshake idea.

A FuzziPeripherals wearable should be **one** wearable stack with AP's primitive simplicity as the
floor and OPA's identity/surface model as the contract — never a fourth parallel wearable.

---

## 7. What a FuzziPeripherals implementation could borrow

Ranked by value-per-risk. "Borrow" means re-implement from the contract, in 1.7.10 idioms, not copy.

| Idea | Source | Why it fits |
|---|---|---|
| **Draw-action list with id-replace** | AP `ARControllerEntity.addToCanvas` + `*WithId` method pairs | Dead simple for Lua authors: draw, then redraw by id. No object handles needed for the common "update one line of text" case. |
| **Negative coordinates anchor to the far edge** | AP `ARRenderAction.relativeX/relativeY`; documented | Lets HUD layouts be robust without knowing the user's GUI scale. |
| **Virtual-screen relative mode** | AP `setRelativeMode(w, h)` + per-action `virtualScreenSize` stamp | Resolution independence without a client handshake; pairs well with a later P++-style handshake. |
| **`isRelativeMode()` returning `(true, w, h)`** | AP | Lua can restore state on reload; multi-return is idiomatic. |
| **Explicit `clear()` / `clearElement(id)`** | AP | Cheap, unambiguous lifecycle. |
| **Item-NBT binding to a controller position + dimension** | AP `ARGogglesItem.useOn` | Familiar "right-click the block with the item" pairing, no GUI needed. |
| **Equip-slot identity read on the server** | AP `EquipmentSlot.HEAD` armor item | A 1.7.10 equivalent is `player.inventory.armorInventory[3]` (see Fuzzi `PlayerEquipmentInventory.java:20-27`); Baubles head slot is the GTNH-friendly extra (`BaublesCompat.java`). |
| **Feature flag + `DisabledPeripheral` shim** | AP `isEnabled()` / `DisabledPeripheral` | Consistent with Fuzzi's per-feature `Config` booleans. |
| **Cost-query before action** | AP `scanCost(radius)` / `cost(radius)` | If a wearable adds any throttle, expose the number first. |
| **Chat safety policy shape** | AP `withChatOperation` + banned-command list | Reuse the *policy categories* for any HUD text/notification surface. |
| **Card-as-credential ownership** | AP `MemoryCardItem` + `InventoryManagerEntity.setItem` | Already improved in Fuzzi by `ItemPermissionCard` per-capability flags; a wearable should reuse the Fuzzi card, not AP's UUID-only model. |

---

## 8. What not to copy

| Do not port | Reason | Evidence |
|---|---|---|
| `BasePeripheral`/`IPeripheralOwner`/`PeripheralOwnerAbility`/`OperationAbility`/`FuelAbility` framework | NeoForge architecture; duplicates Fuzzi's adapter/module registry; carries the two persistence bugs in §5.5 | `docs/EXTERNAL-REFERENCES.md` already says this; `OperationAbility.java:33-51`, `FuelAbility.java:52-59` |
| Whole-canvas block-entity sync | Exposes canvas to non-wearers and resends full state on every draw call | `ARControllerEntity.blockChanged`, `getUpdatePacket` |
| Per-tick `RequestHudCanvasMessage` loop | Packet spam; wrong shape for a subscription | `ARGogglesItem.clientTick` |
| Config flag as tooltip-only gate | `enableARGoggles` did not actually gate anything | `ARGogglesItem.appendHoverText` |
| `getPlayerRotationY/Z` stubs | Shipping dead API is worse than shipping none | `ARControllerPeripheral` TODO/#307 |
| `ARRenderAction.equals` ignoring `id` | Collapses distinct elements; `equals`/`hashCode` asymmetric | `ARRenderAction.java` |
| Flat unbounded canvas with no cap | Memory/packet DoS by a Lua script | no size check in `addToCanvas` |
| Smart Glasses as a wearable pocket computer + module registry | Out of scope and explicitly rejected for the terminal track | `docs/TERMINAL-GLASSES-ANALYSIS.md` §4.2; `dev/0.8-1.20.1` `smartglasses/` |
| Curios-specific capability plumbing | 1.21-only; Fuzzi already has reflection-only Baubles bridging | `ARGogglesItem.initCapabilities`, `BaublesCompat.java` |
| Any AP asset | Rule in `docs/EXTERNAL-REFERENCES.md` §4 ("Never copy assets") | `textures/models/ar_goggles.png` is AP's art |
| `SystemToast`-based notification as the HUD channel | Toasts are transient and cannot carry a persistent overlay | `ToastUtil.java`, `ToastToClientPacket.java` |

---

## 9. Implementation requirements and risks (if this becomes a track)

### 9.1 Requirements

1. **One wearable identity path.** Server must be able to answer "which players are currently
   wearing a device, and which surface does it see?" without trusting the client. Sources:
   `player.inventory.armorInventory[3]` (1.7.10 helmet slot) and/or Baubles head slot via
   `BaublesCompat`.
2. **Server-authoritative canvas.** The canvas lives in the tile/peripheral, is mutated only on
   the server thread through the module/adapter engine, and is pushed as deltas.
3. **Delta sync, not full-canvas sync.** Add/update/remove by element id, plus one explicit
   snapshot for (re)subscribe. `ClearHudCanvasMessage`-equivalent stays.
4. **Subscription, not polling.** Server keeps a player→surface set, refreshed on
   equip/unequip/login/logout/respawn/dimension change. No client tick requests.
5. **Authorization on every mutation and on subscribe.** Reuse the `ItemPermissionCard` model
   (`PlayerAccess`-style: re-read per call, union of grants, explicit `read`/`draw`/`input` flags
   rather than AP's all-or-nothing card).
6. **Bounded canvas.** Max element count, max string length, max elements per tick, and a
   cooldown or FUEL-analogue charged *per mutation batch*, not per draw call.
7. **Rate-limit and size-limit errors must be Lua-visible** (`nil, "reason"`), not silent drops.
8. **Client renderer is a passive overlay** that never mutates server state and never assumes the
   owning tile is loaded — it renders whatever the last delta described, and clears on
   world join/dimension change/respawn.
9. **Resolution story from day one.** Either virtual-screen relative mode (AP) or an explicit
   client→server GUI-size handshake (P++), and `getGuiSize()`-style reporting.
10. **No third wearable stack.** Whatever ships must be the OPA-compatible terminal track's
    physical item, or a *mode* of it, per `docs/TERMINAL-GLASSES-ANALYSIS.md` §4a.
11. **Feature flag + `enabled` config + crafting flag**, matching `Config.playerInterface*`
    (`playerInterfaceEnabled`, `playerInterfaceCrafting`, `playerInterfaceRequireCard`,
    `playerInterfaceLocalAccess`) and the `FeatureGroup`/module registry.
12. **Docs**: reference page under `docs/reference/`, manual page, and a Lua surface table.

### 9.2 Risks

| Risk | Severity | Notes / mitigation |
|---|---|---|
| Privilege escalation via HUD-adjacent features (inventory, teleport, command) | **High** | AP drew a HUD with no authz; the moment a wearable can *act*, the permission card must gate it. Never let a canvas subscription imply inventory access. |
| Data exposure: canvas visible to non-wearers | High | Delta push must be per-player targeted, not chunk broadcast. |
| C2S input forgery (if input is added) | High | Authenticate every input packet against the sender's current terminal/device id; OPA's fork audit lists exactly this bug. |
| Stale sessions (logout/respawn/dimension) | Medium | Mirrors OPI problems already catalogued; needs an explicit session table with cleanup hooks. |
| Render-thread bugs (1.7.10 immediate-mode GL) | Medium | Overlay must bind/unbind its own texture/GL state and restore; AP's `RenderSystem.setShaderTexture(0, GUI_ICONS_LOCATION)` is the analogue. |
| Packet volume from "live" HUDs (clocks, inventories) | Medium | Delta + coalescing per tick; document that per-tick redraw is unsupported. |
| GUI-scale / resolution mismatch | Medium | Relative mode or handshake; otherwise every HUD looks wrong on one machine. |
| Scope creep into wearable computer / modules / entity control | Medium | Explicitly out of scope; smart glasses and neural interface both rejected in prior docs. |
| Cross-mod slot conflicts (Baubles vs armor slot) | Low | Follow `BaublesCompat`'s reflection-only pattern so packs without Baubles still load. |
| Asset/orphan cleanup confusion | Low | If AR remnants are ever removed from the vendored tree, remove R1–R6 together; half-removal is what produced them. |

---

## 10. Suggested tests

Written as behavior-level cases; adapt to the existing `src/test` (JUnit) and `src/gameTest`
harnesses.

### 10.1 Peripheral API (unit / adapter level)

1. `setRelativeMode(true)` without `w`/`h` returns `nil, "reason"` (parity with AP's `LuaException`).
2. `isRelativeMode()` returns `false` when disabled; `true, w, h` when enabled.
3. Draw → `clearElement(id)` removes exactly that element and leaves siblings intact.
4. Draw twice with the same id → one element, second definition wins.
5. Draw twice with **different** ids and identical arguments → both survive (this is the AP
   `equals`-ignores-`id` bug; assert we do not have it).
6. Draw with a non-numeric color / missing argument → `nil, "reason"`, no partial mutation.
7. Exceed the element cap → `nil, "reason"`; canvas unchanged.
8. Exceed the per-tick mutation budget → cooldown error surfaced, canvas unchanged.
9. `clear()` empties the canvas and bumps a revision counter.
10. A canvas operation from an unauthorized computer (no card / wrong flags) is rejected and
    logged; the canvas is unchanged.

### 10.2 Ownership and identity

11. Device bound to controller A renders A's canvas; rebinding to B stops A immediately.
12. Removing the permission card revokes an already-connected computer on the next call
    (`PlayerAccess`-style dynamic re-read).
13. Player logs out: subscription removed; no further packets queued for them; re-login does not
    resurrect a stale surface.
14. Player respawns / changes dimension: subscription re-established or explicitly dropped; no
    stale render on the client after the change.
15. Two players wearing two devices see two independent canvases (no cross-talk).
16. A non-wearing player never receives canvas payloads (packet-level assertion).

### 10.3 Networking

17. Delta add/update/remove round-trips through the codec; a full snapshot restores identical
    state.
18. Malformed/truncated payload is rejected without a server crash and without clearing canvas.
19. Rapid mutation burst (N draws in one tick) produces a bounded number of packets.
20. Client that misses a delta recovers via snapshot on resubscribe.

### 10.4 Client / rendering (game test or manual script)

21. HUD renders at GUI scale 1, 2, 3 and "auto" with the same relative layout.
22. Negative coordinates anchor to right/bottom edges as documented.
23. Overlay does not corrupt vanilla GUI state afterwards (hotbar/chat still draw).
24. Canvas clears on world join and on dimension change.
25. Rendering continues correctly when the controller tile is **not** loaded (last-known canvas,
    no per-tick requests).
26. Device worn in the Baubles head slot renders identically to the helmet slot; with Baubles
    absent the mod still loads.

### 10.5 Compatibility / non-regression

27. Feature disabled in config → item not craftable, peripheral reports disabled
    (`DisabledPeripheral`-style), no packets sent.
28. Existing player interface / inventory manager / sensor tests still pass unchanged.
29. `docs`/NEI documentation page regenerates with the method table (Fuzzi has NEI doc tooling
    under `client/nei/doc`).

---

## 11. Recommended reusable pieces / do not port / open questions

### 11.1 Recommended reusable pieces

- **Contract**: `isRelativeMode`, `setRelativeMode(w,h)`, the `<draw>WithId` pairing,
  `clear`, `clearElement(id)`, negative-coordinate anchoring, virtual-screen stamping per
  element. (AP, historical.)
- **Lifecycle**: bridge/controller block + GUID-or-position pairing + explicit subscribe/unsubscribe
  + snapshot-then-delta + `sync()`-style explicit flush. (OPA.)
- **Object model**: hierarchical groups + property accessors + optional world-space. (Plethora.)
- **Surface modes**: passive HUD vs interactive GUI, resolution handshake, queued message area.
  (P++.)
- **FuzziPeripherals-local**: `ItemPermissionCard` flags + `PlayerAccess` dynamic re-read;
  `PlayerEquipmentInventory` slot mapping; `PlayerInterfaceTile`'s local/remote split;
  `BaublesCompat` reflection bridge; `bootstrap/ModuleRegistry` + `FeatureGroup`; `Config`
  per-feature `enabled`/`crafting` booleans; `PlayerInventorySync` as the model for a targeted
  state push.
- **Policy shape**: chat-box style size/range/forbidden-content configuration for any
  text-carrying surface.

### 11.2 Do not port

- The AP owner/ability/operation/fuel framework, in any form.
- Whole-canvas block-entity sync; client tick request loops.
- Smart Glasses as a wearable pocket computer; the module registry.
- The AR-era flat canvas as the *only* model (no ids-as-objects, no hit testing, no input).
- MineColonies `buildGoggles` confusion (R-adjacent): do not treat the recipe reference as AP code.
- Any AP texture/model/lang asset.
- Config flags that are not wired to a real gate.

### 11.3 Open questions

1. **Is the wearable a new item or a mode of the OPA-compatible terminal item?**
   `docs/TERMINAL-GLASSES-ANALYSIS.md` §4a says surface mode, not a fourth stack. If terminal
   glasses stay deferred, does AR work stay deferred with them?
2. **Where does identity live?** Item NBT binding (AP), GUID on the bridge (OPA), or the Fuzzi
   permission card? Recommendation: card for authorization, bridge/controller for surface
   identity, item NBT for the physical pairing.
3. **Do we want a HUD without a block?** AP required a controller block. A wearable could be
   *self-hosted* (peripheral reachable through the worn item) which is closer to Plethora/OPI
   and removes the "controller must be loaded" problem entirely — at the cost of needing an
   item-hosted peripheral, which 1.7.10 CC 3.5.0 does not support directly.
4. **Cost model**: none (AP), fuel (Automata/Plethora), or a simple per-player mutation budget?
   The prior docs lean to a `maxScanBlocks`/`maxEntities`-style cap over a fuel economy.
5. **Input**: if any input is ever added, what is the authz contract, and does it reuse OPI's
   capture events verbatim (compatibility) or AP's `player_interaction`-style events (ergonomics)?
6. **Text safety**: do HUD text surfaces inherit the chat-box banned-content policy, or is HUD
   text treated as trusted because it comes from an attached computer?
7. **Remnant ownership**: should the six stale artifacts (R1–R6) be reported upstream, and should
   the vendored copy carry a known-issues note so future spikes do not re-discover them?
8. **Persistence**: canvas survives chunk unload / server restart (AP persisted it to block NBT).
   Is that desirable for a wearable surface, or should the canvas be ephemeral per subscription?

---

## 12. Appendix — reproduction commands

Local remnant verification (run from repository root):

```bash
# 1. Only the config field mentions goggles in Java
grep -rn "ARGoggle\|ar_goggles\|ARGOGGLE\|AR_CONTROLLER\|ARController" \
  --include=*.java migrate/advancedperipherals

# 2. Models and textures
find migrate/advancedperipherals -iname "*goggle*" -o -iname "*ar_*"
ls migrate/advancedperipherals/main/resources/assets/advancedperipherals/textures/item/
# -> book.png chunk_controller.png computer_tool.png memory_card.png metaphysics/  (no ar_goggles.png)

# 3. Lang: block key only, no item key
grep -in "goggle" migrate/advancedperipherals/main/resources/assets/advancedperipherals/lang/en_us.json
grep -in "ar_controller" migrate/advancedperipherals/main/resources/assets/advancedperipherals/lang/en_us.json

# 4. No registry entries
grep -n "register(\"" migrate/advancedperipherals/main/java/de/srendi/advancedperipherals/common/setup/Blocks.java
grep -n "register(\"" migrate/advancedperipherals/main/java/de/srendi/advancedperipherals/common/setup/Items.java

# 5. No generated recipes
ls migrate/advancedperipherals/generated/resources/data/advancedperipherals/recipe/
grep -rl "ar_controller\|ar_goggles" migrate/advancedperipherals/generated/

# 6. migrate/ is untracked, so there is no local history
git ls-files migrate/advancedperipherals | wc -l   # -> 0
grep -n "^/migrate/$" .gitignore
```

Upstream historical sources used (all fetched read-only):

| URL | Purpose |
|---|---|
| `raw.githubusercontent.com/IntelligenceModding/AdvancedPeripherals/release/1.18/src/main/java/.../items/ARGogglesItem.java` | item/equipment model |
| `.../release/1.18/src/main/java/.../addons/computercraft/peripheral/ARControllerPeripheral.java` | full Lua API, stubs |
| `.../release/1.18/src/main/java/.../blocks/blockentities/ARControllerEntity.java` | canvas state, sync, persistence |
| `.../release/1.18/src/main/java/.../common/argoggles/ARRenderAction.java`, `RenderActionType.java` | render primitives, coordinate transform |
| `.../release/1.18/src/main/java/.../client/HudOverlayHandler.java` | overlay hook |
| `.../release/1.18/src/main/java/.../network/messages/{Request,Update,Clear}HudCanvasMessage.java` | packet design |
| `.../release/1.18/src/generated/resources/data/advancedperipherals/recipes/ar_*.json` | recipes |
| `.../dev/0.8-1.20.1/src/main/java/.../items/SmartGlassesItem.java` + `common/smartglasses/` | the 0.8 rework |
| `api.github.com/.../contents/...?ref=release/1.19.2|1.20.1|1.21.1` | absence proof per branch |

Published docs used:

| URL | Purpose |
|---|---|
| `https://docs.advanced-peripherals.de/0.7/items/ar_goggles/` | goggles description, linking hint, "buggy in 1.18x, disabled in 1.19x", 0.5b origin |
| `https://docs.advanced-peripherals.de/0.7/peripherals/ar_controller/` | the authoritative Lua method list, relative-mode semantics, negative-coordinate rule, examples, 0.5.2b additions |
| `https://docs.advanced-peripherals.de/0.8/items/smart_glasses/` | Smart Glasses rework, `isEquipped`/`getOwner`, `smartglasses` API |
