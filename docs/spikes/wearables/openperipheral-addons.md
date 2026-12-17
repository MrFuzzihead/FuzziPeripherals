# OpenPeripheral Addons — Terminal Glasses, Keyboard, and Bridge (Source Spike)

Status: read-only source spike. No production code was modified.
Branch: `spike/wearables-parity`
Date: 2026-12-11

Source under study: `C:/Users/Duncan/Documents/Workspace/OpenPeripheral-Addons`
(head `8dbb3cc`, the modernized GTNH 1.7.10 fork: 157 unit tests, JaCoCo gate, and the
audit fixes from `CODEBASE_ANALYSIS.md` already applied).

Reference companions:

- `docs/TERMINAL-GLASSES-ANALYSIS.md` — design analysis and product direction (read that
  first for the "what should we build" answer; this document is the "what does the source
  actually do" evidence).
- `OpenPeripheral` (Core) head `3b8e0af` — the annotation adapter engine, `IAttachable`,
  `IArchitectureAccess`, `@ScriptStruct`, metadata builders.
- `FuzziPeripherals` head `d6b82f6` — OPCore-compatible runtime we already have.

Every claim below carries a `file:line` citation relative to
`src/main/java/openperipheral/addons/` unless stated otherwise.

---

## 0. Executive summary

The glasses subsystem is **6,090 lines** across `api/` (9 files) and `glasses/` (54 files),
plus roughly 110 unit tests. It is not "an item and a renderer": it is a five-layer stack.

| Layer | Implementation | Portable? |
|---|---|---|
| Terminal identity | 8-char base-36 GUID in item NBT, pluggable getter/setter providers | Yes, cheap |
| Bridge peripheral | Tile entity + peripheral methods + per-computer event fan-out | Yes, but needs new attach/event plumbing |
| Surface object model | Flat drawable container keyed by int, per-field dirty tracking | Only the idea; the implementation is OpenMods `StructuredData` |
| Wire protocol | OpenMods `NetworkEvent` + `CommandList` (chunked, compressed) | No; replace with a dedicated channel |
| Client renderer | Overlay draw pass, GL state cache, GLU tessellation, capture GUI | Mostly yes; uses only LWJGL/vanilla |

The single most important structural finding: **the bridge's Lua surface API on the
peripheral itself is produced by OpenMods ASM interface injection**, not by any code in
this mod. `TileEntityGlassesBridge` has private methods annotated
`@IncludeInterface(IContainer.class)` (`glasses/TileEntityGlassesBridge.java:124-132`) and
OpenMods' class transformer rewrites the class at load time so that it *implements* those
interfaces
(`openmods/core/OpenModsClassTransformer.java:240-252`, `openmods/include/IncludingClassVisitor.java:47-100`).
OpenPeripheral Core never references `openmods.include` at all. Any port must replace this
with an explicit facade object (or CC composite methods), which also changes the Lua shape
(`bridge.addText(...)` versus `bridge.getSurfaceByName(...).drawablesFactory:addText(...)`).

Second finding: **nothing in this subsystem is persisted or bounded.** No range check, no
dimension check, no object count limit, no text length limit, no rate limit, no surface
state persistence beyond the block GUID. Every limit a production port needs has to be new
work, not a port.

Third finding: the four "comparable" systems (Plethora, AdvancedPeripherals AR goggles,
P++ smart helmet) overlap on *rendering and input ideas*, not on the *terminal/bridge
lifecycle*. OPA is the only one of the four that has a pairing block, a global/private
surface split, per-object hit testing, and a Lua-visible "sync" barrier.

---

## 1. Player-facing behavior

| Behavior | Where |
|---|---|
| Wear glasses in the helmet slot; the item carries a terminal key | `glasses/ItemGlasses.java:20`, `glasses/TerminalUtils.java:64-66` |
| Craft glasses from glowstone, iron, ender pearl, glass panes, redstone, duck antenna (two mirrored recipes) | `Recipes.java:88-124` |
| Craft a bridge block from stone, redstone block, ender pearl, duck antenna | `Recipes.java:56-71` |
| Craft a wireless keyboard from duck antenna, bone, redstone, ender pearl, slime ball (shapeless) | `Recipes.java:134-143` |
| Right-click the bridge to key the held terminal item to that bridge | `glasses/BlockGlassesBridge.java:16-25` |
| Sneak-right-click the bridge does nothing (deliberate guard) | `glasses/BlockGlassesBridge.java:19` |
| Craft glasses together with any helmet (armor slot 4) to copy the key onto that helmet | `glasses/TerminalAddonRecipe.java:15-18, 41-66` |
| Tooltip on glasses shows `Key: <ID>` | `glasses/ItemGlasses.java:42-46` |
| Tooltip on the bridge block item shows `Key: <ID>` | `glasses/ItemGlassesBridge.java:16-27` |
| Tooltip on any terminal-capable item shows `Terminal key: <ID>` or `No terminal key!` | `glasses/client/TerminalManagerClient.java:108-121` |
| Break the bridge → the drop keeps the GUID; normal drops are suppressed | `glasses/TileEntityGlassesBridge.java:310-322` |
| Right-click with the keyboard while wearing a bound terminal → capture screen | `glasses/ItemKeyboard.java:21-34` |
| Right-click with the keyboard without a terminal → chat message `This item can be only used with bound terminal glasses!` | `glasses/ItemKeyboard.java:29`, `assets/openperipheraladdons/lang/en_US.lang:73` |
| Armor texture changes for Valentine/Halloween/Christmas (OpenMods holiday hook) | `glasses/ItemGlasses.java:49-63` |
| Chat starting `$$` is intercepted and never reaches chat | `glasses/server/TerminalManagerServer.java:41-58` |
| All other chat from a terminal wearer can be forwarded to the bridge (`listenToAllChat`, default on) | `glasses/server/TerminalManagerServer.java:53-56`, `Config.java:20-22` |

Notes that matter for parity:

- The **keyboard is only a GUI opener**. It is not consumed, has no durability, no
  server-side effect, and does not need to remain in hand (`glasses/ItemKeyboard.java:22-33`).
  Capture is bound to the *worn* terminal, not to the keyboard item.
- The keyboard recipe is shapeless but the vanilla-shaped output is a stack size 1 item
  with no NBT, so keyboards are interchangeable (`Recipes.java:134-143`).
- `TerminalAddonRecipe` reports `getRecipeOutput() == null` (`:74-76`) and registers under
  the `SHAPELESS` sorter category (`Recipes.java:127-131`); it is invisible to NEI.
- `TerminalAddonRecipe` copies the *glasses'* GUID. If the glasses are unbound, the target
  helmet's terminal tag key is removed rather than left stale
  (`glasses/TerminalAddonRecipe.java:59-65`, `glasses/NbtGuidProviders.java:70-82`).

---

## 2. Equipment and capability model

Three orthogonal identity mechanisms coexist. This is the core of the "equipment model".

### 2.1 Item-implements-interface (`ITerminalItem`)

`api/ITerminalItem.java:5-10`:

```java
Long getTerminalGuid(ItemStack stack);
void bindToTerminal(ItemStack stack, long guid);
```

Only `ItemGlasses` implements it, storing `{openp: {guid: <long>}}`
(`glasses/ItemGlasses.java:22, 32-38, 69-82`).

### 2.2 Item-carries-NBT-capability (`OPA-Terminal`)

`glasses/NbtGuidProviders.java:15-17` defines `OPA-Terminal.Guid`. This is a *capability
marker*: any helmet with that compound is a terminal
(`glasses/NbtGuidProviders.java:53-57`). Used by `TerminalAddonRecipe` and by the item
tooltip.

Asymmetry worth knowing:

- `NbtGetter` reads any helmet with the tag (`:19-25`).
- `NbtSetter` **requires the tag to already exist** and otherwise returns false
  (`:27-40`). So right-clicking a bridge with an ordinary third-party helmet does nothing,
  while the same helmet crafted with glasses works.

### 2.3 Registry of getter/setter providers (`TerminalIdAccess`)

`glasses/TerminalIdAccess.java`:

| Piece | Detail |
|---|---|
| `getIdFrom(player)` | First present result in ascending `getPriority()` order (`:94-102`) |
| `setIdFor(player, guid)` | First accepting setter in ascending priority (`:117-122`) |
| Built-in registration order | `InterfaceGetter`, `InterfaceSetter`, `NbtGetter`, `NbtSetter` (`OpenPeripheralAddons.java:155-159`) |
| Read source | Helmet slot only: `player.inventory.armorItemInSlot(3)` (`glasses/TerminalUtils.java:64-66`) |
| Write source | Held item only: `player.getHeldItem()` (`glasses/TerminalIdAccess.java:41-49`) |
| External registration | `ITerminalIdAccess` exposed as the mod's FML API (`api/ITerminalIdAccess.java:12-21`) |

Consequence: **binding is asymmetric with respect to slot.** You bind what you hold and
the terminal is what you wear. There is no validation that the held item and the worn
terminal are related.

### 2.4 Third-party injection points

| Mechanism | File |
|---|---|
| `@ApiHolder` static fields for `ITerminalIdAccess` | `api/ApiHolder.java:19-21`, populated by OpenMods `ApiFactory` (`OpenPeripheralAddons.java:161-168`) |
| FML API version `1.1.0` via `@API` package annotation | `api/IApiInterface.java:12`, `api/package-info.java:1-2` |
| `TerminalRegisterEvent` on the Forge bus to force-register a player | `api/TerminalRegisterEvent.java:15-23`, handled at `glasses/server/TerminalManagerServer.java:79-83` |

`TerminalRegisterEvent` has no internal producer; it exists purely for addons that equip
terminals outside the vanilla flow.

---

## 3. Terminal identity

| Property | Value | Citation |
|---|---|---|
| Format | 8 random base-36 chars, parsed as a positive `long` | `glasses/TerminalUtils.java:54-60` |
| Collision handling | none; a new GUID is not checked against live bridges | `glasses/TerminalUtils.java:54-60` |
| Display format | base-36 uppercase | `glasses/TerminalUtils.java:39-42` |
| Stored format | NBT long, plus legacy base-36 string parse | `glasses/TerminalUtils.java:21-37` |
| Locale safety | `toLowerCase(Locale.ROOT)` | `glasses/TerminalUtils.java:30` |
| Bridge persistence | `guid` long on the tile entity, restored from the block item on placement | `glasses/TileEntityGlassesBridge.java:291-306` |
| Global surface pseudo-UUID | `df66eff0-1cae-11e4-8c21-0800200c9a66` | `glasses/TerminalUtils.java:62` |
| Global surface pseudo-name | `$GLOBAL$` | `glasses/TileEntityGlassesBridge.java:58` |

`getGuid()` returns the *formatted string*; there is no script accessor for the numeric
GUID (`glasses/TileEntityGlassesBridge.java:442-444`).

---

## 4. Bridge peripheral: registration and lifecycle

`glasses/TileEntityGlassesBridge.java` (490 lines) is the whole server brain.

### 4.1 Peripheral surface

| Aspect | Detail | Citation |
|---|---|---|
| Peripheral type id | `openperipheral_bridge` | `glasses/TileEntityGlassesBridge.java:53-57` |
| Feature group | `openperipheral-glasses` | `:55` |
| Doc strings | `@Doc` array, points at external docs | `:51-53` |
| Computers | `Set<IArchitectureAccess>` identity set | `:118` |
| Attach/detach | `addComputer` / `removeComputer` | `:332-341` |

Attach/detach is driven by OpenPeripheral Core:
`openperipheral/interfaces/cc/wrappers/AdapterPeripheral.java:262-287`. In 1.7.10 that is
CC's `IPeripheral.attach/detach`, so a port using native
`dan200.computercraft.api.peripheral.IComputerAccess` reproduces this exactly (our
`content/ae2/TileMEBridge.java:40-62` already has the same pattern).

### 4.2 Lazy surface creation

`ensureGlobalSurface()` (`:138-144`) builds the public surface and registers the bridge in
`TerminalManagerServer` on first use. It is called from the include-interface proxies, so
Lua cannot observe a null surface. This was an audit fix; the pre-fix code created the
surface only in `updateEntity` (`CODEBASE_ANALYSIS.md:105-112`).

Note: `CODEBASE_ANALYSIS.md:328` still claims `registerBridge` runs every tick. That is
stale; the fork registers once, at creation.

### 4.3 Player sessions

`PlayerInfo` (`:66-82`) holds `GameProfile`, a **weak** `EntityPlayerMP` reference, and a
private `SurfaceServer`. Two maps keyed by UUID and by name (`:114-115`); the name map is
rebuilt on membership change (`:149-160`).

`registerTerminal(player)` (`:170-192`):

1. new UUID → create `PlayerInfo`, rebuild names, queue `glasses_attach`, send full global
   snapshot.
2. same UUID, different `EntityPlayerMP` (respawn / dimension travel) → repoint the weak
   reference and profile, keep the surface, rebuild names, resend the snapshot.
3. same entity → return early (this is the per-tick path).

`updateEntity()` (`:235-261`) runs the removal sweep: any `PlayerInfo` whose weak reference
is dead or which fails `isPlayerValid` gets a `glasses_detach`, a clear packet for both
surfaces, and removal.

`isPlayerValid` (`:268-275`) requires a live entity **and** that the player's *current*
terminal GUID still equals this bridge's GUID. That single check implements "taking the
glasses off detaches you", and it also means a player cannot be attached to two bridges at
once.

### 4.4 Event fan-out

`queueEvent(event, profile, args...)` (`:203-228`) prepends three arguments to every event:

```
peripheralName, playerName, playerUuidString, ...extras
```

then calls `IArchitectureAccess.signal(event, args)` for every attached computer.

Because `IArchitectureAccess` does not exist in FuzziPeripherals, a port must use
`IComputerAccess.queueEvent(name, args)` per computer. Ours already does this
(`content/ae2/TileMEBridge.java:58-62`).

### 4.5 Reset requests

| Request | Direction | Handler | Response |
|---|---|---|---|
| `PrivateDrawableReset` | C2S | `handlePrivateDrawableResetRequest` (`:421-423`) | private full snapshot to sender only |
| `PublicDrawableReset` | C2S | `handlePublicDrawableResetRequest` (`:425-427`) | cached global full snapshot to sender |

These exist for the client-side consistency check described in §7.3.

---

## 5. Complete Lua API inventory

### 5.1 Bridge methods

| Lua name | Java | Returns | Citation |
|---|---|---|---|
| `sync()` | `syncContents` | — | `:369-374` (`:382-409` body) |
| `getUsers()` | `getUsers` | table of `{id, name}` | `:433-436` |
| `getGuid()` | `getGuidString` | string | `:442-444` |
| `getSurfaceByName(name)` | `getSurfaceByName` | script object | `:461-466` |
| `getSurfaceByUUID(uuid)` | `getSurfaceByUUID` | script object | `:472-477` |
| `getCaptureControl(uuid)` | `getCaptureControl` | script object or nil | `:483-489` |
| `clear()` | `clear` | — | `:448-454` |
| `addText`, `addBox`, … (whole factory) | injected `IDrawableFactory` | drawable | `:129-132` |
| `getById`/`getObjectById`, `getAllIds`, `getAllObjects`, `clear` | injected `IContainer` | — | `:124-127` |

`getSurfaceByName("$GLOBAL$")` and `getSurfaceByUUID(0xdf66eff0…)` both return the global
surface (`:358-366`). Lookup failures are `Preconditions.checkNotNull` → Java exception
surfaced as a Lua error (`:463-465`, `:474-476`).

`getUsers()` returns `List<GameProfile>`; OPCore's converter renders it as
`{ {id=<uuid>, name=<name>}, ... }` (`openperipheral/converter/TypeConverter.java`; our
`LuaTypeConverter.GameProfileConverter` at
`core/converter/LuaTypeConverter.java:436-459` matches that shape).

### 5.2 Surface objects

`glasses/server/SurfaceServer.java` is a `@ScriptObject` with two public fields
(`:7-19`):

| Field | Type | Exposed as |
|---|---|---|
| `drawablesContainer` | `DrawableContainerMaster` (`IContainer<Drawable>`) | object with container methods |
| `drawablesFactory` | `IDrawableFactory` | object with `add*` methods |

Built by `createPublicSurface(guid)` / `createPrivateSurface(guid)` (`:21-27`).

### 5.3 Factory methods (`IDrawableFactory`, `glasses/server/IDrawableFactory.java`)

All are `@ScriptCallable(returnTypes = OBJECT)`, all return the created drawable object.

| Method | Signature (Lua args in order) | Drawable | Line |
|---|---|---|---|
| `addText` | `x, y, text, [color]` | `Text` | `:18-22` |
| `addBox` | `x, y, width, height, [color], [opacity]` | `SolidBox` | `:24-30` |
| `addGradientBox` | `x, y, width, height, color, alpha, color2, alpha2, gradient` | `GradientBox` | `:32-43` |
| `addIcon` | `x, y, id, [meta]` | `ItemIcon` | `:45-49` |
| `addLiquid` / alias `addFluid` | `x, y, width, height, liquid` | `LiquidIcon` | `:51-57` |
| `addTriangle` | `p1, p2, p3, [color], [opacity]` | `SolidTriangle` | `:59-64` |
| `addGradientTriangle` | `p1, p2, p3` (color points) | `GradientTriangle` | `:66-69` |
| `addQuad` | `p1..p4, [color], [opacity]` | `SolidQuad` | `:71-77` |
| `addGradientQuad` | `p1..p4` | `GradientQuad` | `:79-83` |
| `addLine` | `p1, p2, [color], [opacity]` | `SolidLine` | `:85-89` |
| `addGradientLine` | `p1, p2` | `GradientLine` | `:91-93` |
| `addLineList` | `[color], [opacity], points...` | `SolidLineStrip` | `:95-98` |
| `addGradientLineList` | `points...` | `GradientLineStrip` | `:100-102` |
| `addPolygon` | `[color], [opacity], points...` | `SolidPolygon` | `:104-107` |
| `addGradientPolygon` | `points...` | `GradientPolygon` | `:109-111` |
| `addPoint` | `coord, [color], [opacity]` | `Point` | `:113-116` |

`gradient` is `1` horizontal, `2` vertical (`:41-43`). Defaults are applied server side:
color `0xFFFFFF`, opacity `1.0` (`glasses/server/DrawableFactory.java:30-36`).

### 5.4 Container methods (`IContainer`, `glasses/IContainer.java`)

| Lua name | Semantics | Line |
|---|---|---|
| `addObject(drawable)` | used internally by the factory | `:21` |
| `getById(idx)` / alias `getObjectById` | drawable or nil | `:23-25` |
| `getAllIds()` | set of indices | `:27-28` |
| `getAllObjects()` | map index → drawable | `:30-31` |
| `clear()` | inherited from `IClearable` | `glasses/IClearable.java:11-13` |

Indices are `Index` objects (1-based Lua values over 0-based container ids)
`glasses/server/DrawableContainerMaster.java:71-86`; `Index` itself is
`openperipheral/api/helpers/Index.java` in Core.

`@AdapterSourceName` values: container `glasses_container`, clearable `glasses_clearable`,
drawable `glasses_drawable`, shape `glasses_shape`, factory `drawable_container`, capture
`glasses_capture` (`glasses/IContainer.java:18`, `glasses/IClearable.java:8`,
`glasses/drawable/Drawable.java:31`, `glasses/drawable/BoundedShape.java:13`,
`glasses/server/IDrawableFactory.java:15`, `glasses/GuiCaptureControl.java:28-29`).

### 5.5 Drawable object model (`glasses/drawable/Drawable.java`)

Base properties (`@Property` ⇒ `getX()` / `setX()` in Lua):

| Property | Type | Default | Notes | Line |
|---|---|---|---|---|
| `z` | short | 0 | sort key, cross-surface draw order is by surface not z | `:145-147` |
| `visible` | boolean | true | | `:149-151` |
| `clickable` | boolean | true | hit-test gate | `:153-155` |
| `rotation` | float (degrees) | 0 | applied around the object anchor | `:157-159` |
| `userdata` | any (`nullable`, `ArgType.OBJECT`) | nil | **server-only**, never serialized | `:161-165` |

Base methods:

| Lua name | Semantics | Line |
|---|---|---|
| `delete()` | remove from container, mark deleted | `glasses/StructuredObjectBase.java:28-33` |
| `getId()` | `Index` in the owning container | `:35-39` |
| `getType()` | lowercase type name, e.g. `gradient_box`-style enum name | `glasses/drawable/Drawable.java:235-241` |
| `setScreenAnchor(h, v)` | anchors the object to the screen (`left/right/middle`, `top/bottom/middle`) | `:246-253` |
| `setObjectAnchor(h, v)` | anchors the object's own box | `:255-261` |
| `setAlignment(h, v)` | both at once | `:263-269` |
| `getBoundingBox()` (shapes only) | `{top, left, width, height}` | `glasses/drawable/BoundedShape.java:53-60` |

`getType()` returns `getTypeEnum().name().toLowerCase()` — so `LINE_STRIP`, `ITEM`,
`GRADIENT_TRIANGLE`, etc. (`glasses/drawable/Drawable.java:236-240`).

Any property read or write on a deleted drawable throws
(`glasses/StructuredObjectBase.java:53-82`).

### 5.6 Type-specific properties

All are plain `@Property @StructureField` public fields, i.e. each one is independently
dirty-tracked and independently sent on change.

| Type | Properties | Citation |
|---|---|---|
| `BOX` → `SolidBox` | `x, y, width, height, color, opacity` | `drawable/SolidBox.java:18-40` |
| `GRADIENT` → `GradientBox` | `x, y, width, height, color1, opacity1, color2, opacity2, gradient` | `drawable/GradientBox.java:18-52` |
| `TEXT` → `Text` | `x, y, text, color, alpha, scale` | `drawable/Text.java:23-46` |
| `ITEM` → `ItemIcon` | `x, y, scale, itemId, meta, damageBar, label` | `drawable/ItemIcon.java:34-65` |
| `LIQUID` → `LiquidIcon` | `x, y, width, height, fluid, alpha` | `drawable/LiquidIcon.java:24-46` |
| `POINT` → `Point` | `coord, color, opacity, size` | `drawable/Point.java:17-31` |
| `LINE` → `SolidLine` | `p1, p2, width` + `color, opacity` | `drawable/Line.java:12-23`, `drawable/SolidLine.java:16-22` |
| `LINE_STRIP` → `SolidLineStrip` | `points, width` + `color, opacity` | `drawable/LineStrip.java:18-25`, `drawable/SolidLineStrip.java:16-22` |
| `TRIANGLE` → `SolidTriangle` | `p1, p2, p3` + `color, opacity` | `drawable/Triangle.java:12-22`, `drawable/SolidTriangle.java:16-22` |
| `QUAD` → `SolidQuad` | `p1..p4` + `color, opacity` | `drawable/Quad.java:16-30`, `drawable/SolidQuad.java:16-22` |
| `POLYGON` → `SolidPolygon` | `points` + `color, opacity` | `drawable/Polygon.java:18-19`, `drawable/SolidPolygon.java:18-23` |
| `GRADIENT_LINE` | `p1, p2, width` (colors inside points) | `drawable/GradientLine.java:11-18` |
| `GRADIENT_LINE_STRIP` | `points, width` | `drawable/GradientLineStrip.java:11-16` |
| `GRADIENT_TRIANGLE` | `p1, p2, p3` | `drawable/GradientTriangle.java:11-18` |
| `GRADIENT_QUAD` | `p1..p4` | `drawable/GradientQuad.java:11-18` |
| `GRADIENT_POLYGON` | `points` | `drawable/GradientPolygon.java:14-19` |

Clamping happens in `onUpdate()`: opacity/alpha to `[0,1]`, scale to `>= 0`,
`damageBar` to `[0,1]`, point size to `>= 0`-ish (`drawable/Text.java:80-90`,
`drawable/ItemIcon.java:117-133`, `drawable/Point.java:69-72`,
`drawable/LiquidIcon.java:107-118`).

### 5.7 Structs on the wire

| Struct | Lua shape | Citation |
|---|---|---|
| `Point2d` | positional `{x, y}` | `glasses/utils/Point2d.java:8-27` |
| `ColorPoint2d` | `{x, y, [rgb], [opacity]}`, defaults `0xFFFFFF` / `1` | `glasses/utils/ColorPoint2d.java:42-71` |
| `SimpleBox` | `{top, left, width, height}` | `glasses/drawable/BoundedShape.java:27-51` |

`@ScriptStruct` / `@StructField(index=…)` come from `openperipheral.api.struct`, which
FuzziPeripherals does not have (§11).

### 5.8 Capture control (`glasses/GuiCaptureControl.java`)

| Lua name | Args | Effect | Line |
|---|---|---|---|
| `stopCapturing()` | — | close the capture GUI | `:62-66` |
| `setBackground(background, [alpha])` | rgb, 0-255 alpha (default `0x2A`) | blank-pad color | `:68-73` |
| `setKeyRepeat(isEnabled)` | boolean | `Keyboard.enableRepeatEvents` | `:75-78` |
| `setDragParameters(distance, delay)` | threshold px, period ticks | enforced ≥ config minima | `:81-93` |
| `toggleGuiElements(visibility)` | `{hotbar=true, ...}` | HUD element visibility | `:95-99` |

`GuiElements` enum: `OVERLAY, PORTAL, HOTBAR, CROSSHAIRS, BOSS_HEALTH, HEALTH, ARMOR, FOOD,
MOUNT_HEALTH, AIR, EXPERIENCE, JUMP_BAR, OBJECTIVES`
(`utils/GuiElements.java:7-21`).

The `WeakReference<EntityPlayerMP>` is resolved on every call; a stale reference throws
`IllegalStateException("Object is no longer valid")` (`:55-60`).

---

## 6. Events: complete contract

All computer-directed events begin with `peripheralName, playerName, playerUuid`
(`glasses/TileEntityGlassesBridge.java:203-228`).

### 6.1 Client → server (C2S), then forwarded to computers

| Lua event | Extra args after the 3 prefix args | Trigger | Java |
|---|---|---|---|
| `glasses_capture` | — | capture GUI opened | `GlassesEvent.java:264-286` |
| `glasses_release` | — | capture GUI closed | same, `captureState=false` |
| `glasses_key_down` | `code, char, isRepeat` | key pressed | `:48-78` |
| `glasses_key_up` | `code` | key released | `:81-103` |
| `glasses_mouse_down` / `glasses_mouse_up` | `button` | click not on a drawable | `:129-154` |
| `glasses_mouse_scroll` | `wheel` | wheel not on a drawable | `:105-127` |
| `glasses_mouse_drag` | `dx, dy` | drag throttled (§8.4) | `:236-262` |
| `glasses_component_mouse_down` / `_up` | `index, isPrivate, x, y, button` | click on a drawable | `:207-234` |
| `glasses_component_mouse_wheel` | `index, isPrivate, x, y, wheel` | wheel on a drawable | `:182-205` |
| `glasses_chat_command` | `text` (after `$$`) | chat intercepted | `glasses/server/TerminalManagerServer.java:45-52` |
| `glasses_chat_message` | `text` | all chat, if enabled | `:53-56` |

`isPrivate` is `SurfaceType.scriptValue`, a **boolean** kept for legacy compatibility:
`GLOBAL=false`, `PRIVATE=true` (`glasses/SurfaceType.java:3-13`).

Keys: `char` is sent as a one-character string because "CC has some problems with chars"
(`GlassesEvent.java:73-76`); private-use and unassigned characters are normalized to `0`
(`glasses/GuiCapture.java:181-190`).

### 6.2 Server → computer, server-internal

| Lua event | Extra args | Trigger | Java |
|---|---|---|---|
| `glasses_attach` | — | player session created | `TileEntityGlassesBridge.java:62, 181` |
| `glasses_detach` | — | session invalidated | `:64, 250` |

### 6.3 Server → client (S2C) control events

| Event | Payload | Consumer | Java |
|---|---|---|---|
| `GlassesStopCaptureEvent` | guid | closes capture GUI | `GlassesEvent.java:288-296`, `TerminalManagerClient.java:212-222` |
| `GlassesChangeBackgroundEvent` | guid, argb | sets pad color | `:298-310`, `TerminalManagerClient.java:164-174` |
| `GlassesSetKeyRepeatEvent` | guid, boolean | key repeat | `:312-324`, `:176-186` |
| `GlassesSetDragParamsEvent` | guid, period, threshold | drag throttle | `:326-343`, `:188-198` |
| `GlassesSetGuiVisibilityEvent` | guid, `Map<GuiElements,Boolean>` | HUD visibility | `:345-355`, `:200-210` |

### 6.4 Registration list

19 classes, registered in one place so tests can assert instantiation and registration
(`glasses/GlassesNetworkEvents.java:33-57`), called from
`OpenPeripheralAddons.java:144`.

---

## 7. Network protocol

### 7.1 Transport

| Item | Value |
|---|---|
| Channel | OpenMods `NetworkEventManager` (single shared OpenMods channel) |
| Registration | `NetworkEventManager.INSTANCE.startRegistration()` (`OpenPeripheralAddons.java:144`) |
| Direction enforcement | `@NetworkEventMeta(direction = C2S|S2C)` |
| Bulk payload | `@NetworkEventMeta(direction=S2C, chunked=true, compressed=true)` on `PrivateDrawableData` / `PublicDrawableData` (`TerminalEvent.java:168, 188`) |
| Payload type | OpenMods `CommandList` (`TerminalEvent.java:130`) |
| Serialization | `TerminalEvent`: manual `readLong` + `CommandList` (`:128-152`); `GlassesEvent`: field-annotated `@Serialize` on a `SerializableNetworkEvent` (`GlassesEvent.java:12-21`) |

The fork added public no-arg constructors to every event because
`NetworkEventRegistry.createPacketType()` uses `Class.newInstance()`
(`GlassesEvent.java:27-28`, `CODEBASE_ANALYSIS.md:61-74`); a regression test asserts every
registered event is instantiable (`GlassesNetworkEventsTest.everyRegisteredEventIsInstantiableByTheNetworkRegistry`).

### 7.2 The structured data model

The drawable stream is **not** a bespoke protocol; it is OpenMods `StructuredData`.

- Master: `openmods.structured.StructuredDataMaster` (`DrawableContainerMaster` extends it,
  `glasses/server/DrawableContainerMaster.java:18-19`).
- Slave: `openmods.structured.StructuredDataSlave` (`DrawableContainerSlave`,
  `glasses/client/DrawableContainerSlave.java:11`).
- Containers = drawables, addressed by int `containerId`.
- Elements = individual annotated fields. `FieldContainer.createElements` registers one
  element per `@StructureField`
  (`openmods/structured/FieldContainer.java:22-33`), plus the `Alignment` element
  (`glasses/drawable/Drawable.java:271-274`).
- Commands: `Reset`, `Delete`, `Create`, `UpdateSingle`, `UpdateBulk`, `ConsistencyCheck`,
  `EmptyCommand` (`openmods/structured/Command.java:54-108`).

Delta semantics from `StructuredDataMaster`:

| Operation | Effect on next update |
|---|---|
| `addContainer` | id assigned, marked new |
| `markElementModified(id)` | element queued for `UpdateSingle` |
| `removeContainer` | container + its elements queued for `Delete` |
| `removeAll` | `fullUpdateNeeded = true`, ids reset to 0, `checkCount = 0` |

Every 10th update additionally carries a `ConsistencyCheck` with container/element counts
and id ranges; deletes and creates force a check
(`openmods/structured/StructuredDataMaster.java:23, 58-84`).

On the client, a mismatch throws `ConsistencyCheckFailed` and the slave calls
`onConsistencyCheckFail()`, which sends a reset request to the server
(`openmods/structured/StructuredDataSlave.java:56-90`,
`glasses/client/DrawableContainerSlave.java:32-54`). This is the self-healing loop:
*desync → client asks for a reset → server replays a full snapshot*.

### 7.3 Full versus delta

| Packet | Built by | Contents |
|---|---|---|
| Full snapshot | `createFullDataEvent()` (`glasses/server/DrawableContainerMaster.java:46-50`) | `Reset` + all containers + consistency check |
| Delta | `createUpdateDataEvent()` (`:52-56`) | deletes / creates / modified elements / periodic check |

Snapshots are produced in three situations: first `sync()`, player registration
(`glasses/TileEntityGlassesBridge.java:191, 194-196`), and reset requests (`:421-427`).

### 7.4 Authority

| Decision | Authority | Citation |
|---|---|---|
| Which drawables exist | server only | factory is server-side |
| Which players see the global surface | server decides recipients | `:388-397` |
| Private surface recipients | owner only | `:399-408, 410-412` |
| When updates become visible | `sync()` | `:369-374` |
| Capture settings | server → client | §6.3 |
| Input | client → server, authenticated | `glasses/server/TerminalManagerServer.java:97-110` |
| Hit testing | client | `glasses/client/TerminalManagerClient.java:250-281` |
| Consistency repair | client-initiated | §7.2 |

Input authentication (`isEventOwner`, `:97-110`) is the fork's fix for
`CODEBASE_ANALYSIS.md:76-89`: the sender's *current* terminal GUID must equal the event's
`guid`/`terminalId`, otherwise the event is dropped with a warning. It is applied to
`GlassesClientEvent`, `PrivateDrawableReset`, and `PublicDrawableReset`
(`TerminalManagerServer.java:65-90`).

There is **no** authentication of `TerminalRegisterEvent` (`:79-83`): any mod or plugin
with Forge bus access can force-register any player on any bridge.

### 7.5 Caching

`globalFullDataPackets` caches the serialized global snapshot until the global container
changes (`TileEntityGlassesBridge.java:116, 382-390`) and is nulled on `clear()` (`:448-454`)
so a late joiner cannot receive a pre-clear snapshot.

Deltas are **not** cached: every `sync()` serializes the global delta once
(`:386-388`) and then sends the same packet list to each valid player individually
(`:388-397`). Private deltas are serialized per player per sync (`:399-408`).

---

## 8. Client pipeline

### 8.1 Surface store

`Table<Long terminalId, SurfaceType, SurfaceClient>` (`glasses/client/TerminalManagerClient.java:62`).

`SurfaceClient` owns a `DrawableContainerSlave` and a `StructureObserver` that maintains a
`z`-sorted list (`glasses/client/SurfaceClient.java:16-59`). The factory is
`DrawableType.TYPES[typeId]` with an explicit bounds check
(`glasses/client/DrawableContainerSlave.java:15-25`).

`terminalGuid` is recomputed from the *local* player's worn item every client tick
(`glasses/client/TerminalManagerClient.java:236-242`).

On `ClientDisconnectionFromServerEvent` all surfaces are dropped (`:232-234`). There is no
per-terminal cleanup on death or respawn.

### 8.2 Draw pass

`RenderGameOverlayEvent.Post` with `ElementType.HELMET`, only if the player has a terminal
(`glasses/client/TerminalManagerClient.java:97-106`):

1. private surface, then
2. global surface.

So **the global surface renders on top of the private surface.** Hit testing does the
opposite: it tests the private surface first
(`TerminalManagerClient.java:250-255`). That inconsistency is real and worth fixing in a
port (a click can land on the private object even though the global object is drawn above
it).

Per surface: `glPushAttrib(COLOR_BUFFER|ENABLE|LINE|POINT)`, `glShadeModel(SMOOTH)`,
`RenderState.forceKnownState()`, then every drawable with `shouldRender()` (`:66-79`),
then `glPopAttrib()`.

### 8.3 `RenderState`

A GL state cache: lighting, alpha test, depth test, texture, blend function, point size,
line width, cull, color. Calls are emitted only on transitions
(`glasses/utils/RenderState.java:136-333`). `readState()` invalidates the cache after code
that changes GL behind its back (used by `ItemIcon`, `drawable/ItemIcon.java:104`).

### 8.4 Geometry pipeline

- Lines/points/boxes draw immediate-mode in `drawContents`.
- Polygons and gradient polygons are tessellated **once per property change** by a
  GLU tessellator (`glasses/utils/PolygonBuilderBase.java:26-154`), producing a list of
  `IRenderCommand`s that are replayed each frame
  (`glasses/drawable/Polygon.java:50-62`). This is the reusable batching idea in the
  subsystem.
- Concave polygons work because of `GLU_TESS_WINDING_NONZERO` (`PolygonBuilderBase.java:99-101`).
- Degenerate shapes (fewer than 3 points, zero-length lines) become invisible rather than
  throwing (`glasses/drawable/Polygon.java:52-55`, tests
  `DrawableTest.emptyShapesAreInvisibleAndUseNullBox`).

### 8.5 Transform and hit testing

`transformToLocal` (drawable space) and `draw` (GL space) share the same anchor math:

```
worldLeft = screenAnchor(screen) + box.left
local     = R(-rotation) * (world - worldLeft) - objectAnchor(box)
```

(`glasses/drawable/Drawable.java:175-189`, `:191-221`).

Alignment is packed into one byte, 2 bits per anchor, clamped on decode
(`Drawable.Alignment.readFromStream`, `:74-83`; `valueAt` falls back to ordinal 0).

Hit testing walks the `z`-sorted list in reverse, skips `!shouldRender()` and
`!isClickable()`, transforms the click, and accepts when the point is inside
`[0,width) × [0,height)` (`TerminalManagerClient.java:257-281`).

### 8.6 Capture screen

`glasses/GuiCapture.java`:

| Aspect | Behavior | Line |
|---|---|---|
| Background | opaque-ish rect over everything, default `0x2A00FF00` | `:46, 192-195` |
| Pause | `doesGuiPauseGame() == false` (multiplayer-safe) | `:210-212` |
| Open | sends `glasses_capture(true)`, disables key repeat | `:197-201` |
| Close (Esc or forced) | sends `glasses_capture(false)`, restores HUD state | `:159-166, 203-208` |
| HUD hide | snapshot on open, restore on close; re-applied every frame because some elements (food bar) re-enable themselves | `:58-64, 235-237`; `TerminalManagerClient.java:83-95` |
| Mouse | `Mouse.getEvent*`, scaled into GUI space | `:69-110` |
| Drag | only while a button is held, at most once per `dragPeriod` ticks, only past `threshold²` | `:129-135` |
| Key | non-Esc only; Esc closes | `:159-179` |

`dragInterval` starts at 0 and is set to `dragPeriod` on reset, so the first drag after a
press is delayed by one period (`:123-127`).

---

## 9. Persistence, lifecycle, cleanup

| State | Survives | Does not survive | Citation |
|---|---|---|---|
| Bridge GUID | block item NBT, tile entity NBT, world save | — | `TileEntityGlassesBridge.java:291-306, 310-318` |
| Terminal key | item NBT | item destruction | `ItemGlasses.java:69-82` |
| Global surface drawables | — | chunk unload, server restart | in-memory only (`:122`) |
| Private surface drawables | — | logout, death+respawn (see below), chunk unload | in-memory only (`:66-82`) |
| Attached computer list | — | chunk unload / detach | in-memory (`:118`) |
| Player ↔ bridge association | — | anything | recomputed each player tick from the worn item (`:268-275`, `TerminalManagerServer.java:118-128`) |
| Client surface cache | — | disconnect, clear packet | `TerminalManagerClient.java:232-234` |

Lifecycle events:

| Transition | Behavior |
|---|---|
| Chunk unload / block break | `invalidate()` unregisters the bridge from `TerminalManagerServer` (`:325-330`); the container map entry disappears (weak-value map, `TerminalManagerServer.java:31-32`); drawables are lost |
| Server restart | new tile entity, same GUID from NBT, **empty surfaces** |
| Logout | player tick no longer resolves a GUID for a dead entity → `glasses_detach`, clear packets, `PlayerInfo` removed (`:248-258`) |
| Re-login | new `PlayerInfo`, **new empty private surface** (`:178`) |
| Respawn / dimension change | same UUID, new `EntityPlayerMP` → weak ref repointed, surface kept, `glasses_attach` **not** re-sent (`:182-191`) |
| Glasses removed / re-keyed to another bridge | `isPlayerValid` fails → detach, clear both surfaces (`:268-275`) |
| Death | treated as valid while the profile is still in the configuration manager's player list (`:271-289`) |

Two dims of note:

- **No dimension awareness at all.** `TerminalManagerServer.listeners` is a global map
  keyed by GUID, and no handler checks `worldObj`/`dimension`. A player who travels to the
  Nether keeps receiving the global surface from an overworld bridge, and the bridge keeps
  sending to them.
- **Private surface churn on relog** is a design choice, not a bug, but it means scripts
  must rebuild private state after every logout.

---

## 10. Security, permissions, range

### 10.1 What exists

| Control | Implementation |
|---|---|
| C2S events must come from the terminal they claim | `TerminalManagerServer.isEventOwner` (`:97-110`) |
| Reset requests are owner-checked | same, via `:65-77` |
| A player can only be attached to the bridge matching their worn terminal | `isPlayerValid` (`:268-275`) |
| Capture control validates drag minima | `GuiCaptureControl.java:81-93` |
| Client-side surface/type id bounds check | `DrawableContainerSlave.java:19-21` |
| Drawable deleted-state assertions | `StructuredObjectBase.java:53-62` |
| `userdata` never crosses the wire | no `@StructureField` on it (`Drawable.java:161-165`) |

### 10.2 What does not exist

| Gap | Detail |
|---|---|
| No per-computer authorization | **any** computer attached to the bridge can call `getSurfaceByName(anyone)`, read `getUsers()`, and draw on any private surface |
| No range check | pairing is permanent; there is no distance, dimension, or online-ness requirement beyond the worn item |
| No object/count/rate limits | unbounded drawables, unbounded text length, unbounded polygon points, unbounded capture event rate |
| No GUID collision detection | `generateGuid` loops only on `<= 0` (`TerminalUtils.java:54-60`); two bridges with the same GUID silently fight over one map key (`TerminalManagerServer.java:134-140`) |
| Unauthenticated `TerminalRegisterEvent` | `:79-83` trusts any bus publisher |
| Chat sniffing on by default | `Config.java:20-22` forwards all chat from terminal wearers |
| Player names/UUIDs exposed to every attached computer | `getUsers` (`:433-436`) |
| No `world`/`dimension` scoping of surfaces | §9 |

**The permission model is "attached computer = fully trusted, for every player."** That is
adequate for the original single-computer-per-base use case and completely inadequate for
a shared server. A port needs owner/trust scoping, which is new design work.

---

## 11. Performance characteristics

| Area | Observation |
|---|---|
| Tick cost | every player, every tick: head-slot lookup + `instanceof` + NBT read (`TerminalManagerServer.java:118-128`); `CODEBASE_ANALYSIS.md:330` flags it, no cache exists |
| Per-tick bridge work | map sweep, usually no allocation (`TileEntityGlassesBridge.java:235-261`) |
| Delta granularity | per annotated field, not per object (`FieldContainer.java:22-33`) — very efficient for small edits |
| Snapshot cost | one full `Reset` + all containers, serialized once and reused for the global surface (`TileEntityGlassesBridge.java:382-390`) |
| Broadcast cost | O(players) sends per `sync()`; no per-player batching by CC dispatcher |
| Client frame cost | immediate-mode GL per drawable; GLU tessellation cached across frames for polygons; GL state cached per frame by `RenderState` |
| State thrash | one `glPushAttrib`/`popAttrib` per surface per frame (`TerminalManagerClient.java:69, 77`) — cheap but coarse |
| Memory | surfaces are never bounded; private surfaces are per player per bridge |

---

## 12. Defects, quirks, and things that will bite a port

These are present in the current (post-audit) fork. Fixed issues are listed in
`CODEBASE_ANALYSIS.md` §2 and §3 and are not repeated here.

| # | Issue | Evidence |
|---|---|---|
| 1 | Global surface is drawn **over** private, but hit-tested **under** private | `TerminalManagerClient.java:100-103` vs `:250-255` |
| 2 | `getType()` returns the enum name lowercased, so names are `line_strip`, `gradient_line_strip`; scripts that expect `lineList`-style names break | `Drawable.java:236-240` |
| 3 | `getUsers()` returns profiles, not names; older documentation and many scripts expect a name array | `TileEntityGlassesBridge.java:433-436` |
| 4 | `NbtSetter` requires the `OPA-Terminal` tag to pre-exist, so bridge right-click silently fails on plain helmets | `NbtGuidProviders.java:27-40` |
| 5 | `TerminalAddonRecipe` has `getRecipeOutput() == null` and is registered as shapeless — invisible to NEI/recipe viewers | `TerminalAddonRecipe.java:74-76`, `Recipes.java:127-131` |
| 6 | GUID collision is unchecked; `registerBridge`/`unregisterBridge` silently last-wins on the same id | `TerminalUtils.java:54-60`, `TerminalManagerServer.java:134-140` |
| 7 | No dimension/range scoping; overworld bridge serves other dimensions | §9, §10 |
| 8 | Private surface state is destroyed on logout; scripts must rebuild | `TileEntityGlassesBridge.java:178` |
| 9 | `clear()` drops the snapshot cache but does not reset client surfaces for players who are offline | `:448-454` |
| 10 | `sync()` is explicitly non-async ("never, ever make this asynchronous", `:368`) — a large surface can block the server thread | `:369-374` |
| 11 | `getSurfaceByName`/`getSurfaceByUUID` throw a Java exception for unknown players rather than returning nil | `:463-465, 474-476` |
| 12 | Respawn does not re-send `glasses_attach` | `:182-191` |
| 13 | `GuiCapture` sends drag only after a button press; a pure hover-move generates nothing (by design, but not documented) | `GuiCapture.java:129-135` |
| 14 | Keyboard item does nothing server side, so a client-only mod can open capture while wearing someone else's terminal — no, the worn item is the local player's; but the item is not verified server side at all | `ItemKeyboard.java:22-33` |
| 15 | `SurfaceType.scriptValue` is a bare `Object` holding a Boolean; a future third value would leak | `SurfaceType.java:8-13` |
| 16 | `Drawable.z` is a `short` but the client sorts with `Ints.compare(o1.z, o2.z)` — no overflow risk, but the transport type caps ordering range | `Drawable.java:146`, `SurfaceClient.java:16-22` |
| 17 | `ItemIcon` resolves the item stack on `onUpdate` on the **client**, so unknown/removed mods silently render nothing | `ItemIcon.java:113-133` |
| 18 | `LiquidIcon` uses the *flowing* icon only (`getFlowingIcon`) | `LiquidIcon.java:129-135` |
| 19 | Text width is measured with the **client's** font renderer inside a `@StructureField`-driven `onUpdate`; server and client can disagree on bounding boxes | `Text.java:89-103` |
| 20 | `Alignment` decode clamps corrupt values to the first enum constant rather than rejecting | `Drawable.java:79-83` |
| 21 | `@IncludeInterface` on private methods means the peripheral's method set is decided by ASM at class load; nothing in the Java source declares `implements IContainer` | `TileEntityGlassesBridge.java:124-132` |
| 22 | `PCM`-style "surface factories" (`drawablesFactory`) are shared per surface but not per computer; two computers on one bridge share object identity | `SurfaceServer.java:10-19` |

---

## 13. Test surface (what the fork already proves)

110 tests under `src/test/java/openperipheral/addons/glasses/`:

| File | Tests | Covers |
|---|---|---|
| `TerminalUtilsTest` | 5 | base-36 round trip, legacy string parse, locale independence, malformed tags, positive GUIDs |
| `NbtGuidProvidersTest` | 5 | tag presence, get/set, unbind, no read-side NBT creation |
| `TerminalIdAccessTest` | 6 | priority ordering, first-present/first-accept, interface getter/setter |
| `ItemGlassesTest` | 4 | bind/read, legacy string, wrong tag type |
| `TerminalAddonRecipeTest` | 3 | glasses+helmet match, GUID copy, rejection cases |
| `TerminalMetaProviderTest` | 5 | `op_terminal` / `op_terminal_embedded` metadata |
| `TileEntityGlassesBridgeTest` | 11 | GUID creation, lazy surface, NBT, drops, clear, sync, surface lookup, capture control |
| `TileEntityGlassesBridgeTest` | — | (also chat and attach/detach paths) |
| `TerminalManagerServerTest` / `...ListenerTest` | 8 | ownership rejection, chat forwarding, tick registration |
| `TerminalManagerClientTest` | 4 | surface table lifecycle, tooltip, capture forwarding, null-player safety |
| `DrawableTest` | 13 | geometry, anchors, rotation, empty shapes, type mapping |
| `DrawableRenderingBehaviourTest` | 6 | clamping, visibility, item/fluid resolution |
| `DrawableContainerTest` | 5 | factory coverage, lookup, clear, private event type |
| `GlassesNetworkEventsTest` | 4 | instantiation, serialization, direction |
| `GuiCaptureTest` / `GuiCaptureControlTest` | 11 | mouse/keyboard events, Esc, drag params, stale refs |
| `SurfaceClientTest` | 1 | empty surfaces |
| `utils/*` | 21 | geometry, render-state machine, textured quad |

No game test exists for the glasses path in the Addons repo other than the shared
dedicated-server smoke test.

---

## 14. What a modern FuzziPeripherals port requires

### 14.1 OPCore runtime pieces we already have (from #10 and #11)

| Needed by OPA | FuzziPeripherals equivalent | Status |
|---|---|---|
| `@ScriptCallable`, `@Arg`, `@Optionals`, `@ReturnType`, `@Alias`, `@Env` | `api/adapter/method/*` | Present |
| `@Asynchronous` | `api/adapter/Asynchronous.java` | Present |
| `@PeripheralTypeId` | `api/peripheral/PeripheralTypeId.java` | Present |
| `@FeatureGroup` | `api/architecture/FeatureGroup.java` | Present |
| `@Property` (field → `getX`/`setX`) | `api/adapter/Property.java` + `core/adapter/PropertyComposer.java` | Present |
| `@ScriptObject` + inline object wrapping | `api/adapter/ScriptObject.java`, `api/adapter/method/ScriptObject.java`, `core/adapter/ScriptObjectWrapper.java` | Present (inline method dispatch, properties, `@Env`) |
| `IObjectAdapter` / registry | `api/adapter/IObjectAdapter.java`, `core/adapter/ObjectAdapterRegistry.java` | Present |
| `ISinglePropertyListener` / `IIndexedPropertyListener` | `api/property/*`, wired in `PropertyComposer` | Present |
| `IArchitecture.createIndex` | `core/architecture/ComputerCraftArchitecture.java:19-22` (offset 1) | Present |
| `Index` | `api/helpers/Index.java` | Present |
| UUID conversion | `LuaTypeConverter.UuidConverter` (`:288-310`) | Present |
| enum conversion (for anchors, `GuiElements` keys) | `LuaTypeConverter.EnumConverter` (`:246-269`) | Present |
| `GameProfile` / `Map` / `List` conversion | `LuaTypeConverter` (`:109-160, 436-459`) | Present |

### 14.2 Gaps that block a mechanical port

| Gap | Why it matters | Suggested fix |
|---|---|---|
| No `IArchitectureAccess` / `IAttachable` | OPA's event fan-out and attach tracking are built on them | Use CC's `IComputerAccess` directly; keep a `Set<IComputerAccess>` and `queueEvent` (pattern already in `content/ae2/TileMEBridge.java:40-62`) |
| No `@AdapterSourceName` | OPA tags drawable/container/capture adapters | Add a no-op annotation or drop it (documentation only) |
| No `@Doc` | bridge class-level docs | Optional; skip or reuse `@ScriptCallable(description=...)` |
| No `@ScriptStruct` / `@StructField` | `Point2d`, `ColorPoint2d`, `SimpleBox` are positional structs | Write a small struct converter, or accept `{x=,y=}` maps and document the difference |
| No OpenMods `@IncludeInterface` ASM injection | the entire `bridge.addText(...)` shape | Expose an explicit `GlassesBridgeFacade` script object with the factory/container methods, or make the peripheral a CC composite and hand methods through explicitly |
| No OpenMods `StructuredDataMaster/Slave` | per-field delta protocol | Either port the structured-data core (it is self-contained and small) or define our own `snapshot` / `add` / `update` / `remove` messages |
| No OpenMods `NetworkEvent` dispatcher | chunked + compressed S2C payloads, direction metadata | Dedicated `SimpleNetworkWrapper` channel + our own message classes and `IMessage` handlers |
| No keyed item metadata providers (`op_terminal`) | tooltips and metadata tables | Extend `core/meta/ItemMetadataProvider` with a keyed variant, or emit `bridge_name` inside `addDetails` |
| No `openmods.structured.FieldContainer` field→element mapping | `StructuredObjectBase` dirty tracking | Reimplement: `Map<Field,Integer>` at registration, notify on property set |
| No OpenMods `Box2d` | bounding boxes | Our own immutable box or `openmods`-equivalent |

### 14.3 Package layout for the port

Following `docs/TERMINAL-GLASSES-ANALYSIS.md` §6.1 and the repo's existing structure:

```
content/glasses/            ItemGlasses, ItemWirelessKeyboard, BlockGlassesBridge,
                            TileGlassesBridge, GlassesSession, GlassesSurface
content/glasses/drawable/   GlassesDrawable + per-type classes
content/glasses/net/        snapshot/delta/clear/capture/input messages
client/glasses/             GlassesOverlayRenderer, GlassesSurfaceClient,
                            GlassesCaptureScreen, GlassesRenderState
core/glasses/               SurfaceData (id/type/dirty), TerminalIdAccess
api/                        ITerminalItem, ITerminalIdAccess (+ getters/setters)
```

### 14.4 Non-negotiable additions the source does not have

1. Bounds on objects per surface, text length, polygon points, and total packet size.
2. Capture event rate limiting per player.
3. Range/dimension policy (config: same-dimension only, or a max distance).
4. Per-computer authorization (owner of the bridge, or an explicit trust list).
5. Surface persistence policy documented and, optionally, implemented.
6. Server-thread-only mutation of surfaces (the source relies on all calls having
   arrived on the server thread).
7. A `sync()` cost bound: split large snapshots into several bounded packets.

### 14.5 Phasing (aligned with the existing analysis doc)

| Phase | Scope | Risk |
|---|---|---|
| 0 | One item, one bridge, one text object, one overlay renderer, capture screen with key + wheel, auth, disconnect cleanup | Networking + overlay are the unknowns |
| 1 | OPI-compatible slice: full bridge method set, global/private surfaces, box/line/point/icon, sync, attach/detach, component mouse events | Medium |
| 2 | Gradient shapes, strips, polygons via tessellator, fluid icons, anchors/rotation/userdata, HUD toggles, chat events | Low, mechanical |
| 3 | Groups/frames, 3D, textures, interpolation, resolution handshake | High, new design |

---

## 15. Recommended reusable pieces

| Idea | Why it is worth keeping | Source |
|---|---|---|
| Terminal GUID + pluggable getter/setter providers | Lets other mods' helmets become terminals without touching our items | `TerminalIdAccess.java:94-136` |
| Terminal-capability NBT marker (`OPA-Terminal.Guid`) plus the crafting recipe that applies it | Cheapest possible way to widen the wearable set | `NbtGuidProviders.java:15-68`, `TerminalAddonRecipe.java` |
| Three-argument event prefix (`peripheral, playerName, playerUuid`) | Makes one script handle many players without bookkeeping | `TileEntityGlassesBridge.java:203-228` |
| Global/private surface split with `$GLOBAL$` and a fixed pseudo-UUID | Matches how shared HUD content and per-player content actually differ | `TerminalUtils.java:62`, `TileEntityGlassesBridge.java:358-366` |
| Explicit `sync()` barrier | Scripts control packet cost; no per-setter traffic | `:369-374` |
| Full-snapshot cache invalidated on clear | Cheap late-join support | `:116, 382-390, 448-454` |
| Client-initiated consistency repair (check counter → reset request → full replay) | Turns desync into a self-healing path instead of a broken screen | `StructuredDataSlave.java:56-90`, `DrawableContainerSlave.java:32-54` |
| Per-field dirty tracking | Small edits cost small packets | `FieldContainer.java:22-33`, `StructuredDataMaster.java:156-173` |
| `RenderState` GL transition cache | Large win for many small drawables | `utils/RenderState.java:136-333` |
| Tessellate once, replay command list per frame | Concave polygons at zero per-frame cost | `utils/PolygonBuilderBase.java`, `drawable/Polygon.java:50-62` |
| Alignment packed into one byte with 4 anchors | Tiny payload, expressive layout | `Drawable.java:51-143` |
| Component hit testing with local coordinates | Enables buttons without any widget framework | `TerminalManagerClient.java:250-281`, `GlassesEvent.java:156-234` |
| `userdata` as server-only per-object storage | Script state without network cost | `Drawable.java:161-165` |
| Capture-screen HUD restore (snapshot/restore + per-frame reapply) | Vanilla HUD fights back otherwise | `GuiCapture.java:58-64, 235-237`, `TerminalManagerClient.java:83-95` |
| Chat command intercept (`$$`) | Zero-UI automation entry point | `TerminalManagerServer.java:45-52` |

## 16. Do not port

| Item | Reason |
|---|---|
| OpenMods `StructuredData` + `NetworkEvent` + `CommandList` wire format | Ties us to OpenModsLib; we have our own channel and no OpenMods dependency |
| `@IncludeInterface` / `@IncludeOverride` ASM injection | OpenMods class transformer; impossible without OpenMods. Use an explicit facade |
| `openmods.structured.FieldContainer` reflection over public fields | We can keep the *idea* (field → element id) without reflection over `getClass().getFields()` |
| `MapMaker().weakValues()` bridge registry | Hides lifetime bugs; use explicit register/unregister on `validate`/`invalidate` |
| `GLOBAL_FAKE_PLAYER_NAME` string lookup as the only global accessor | Keep the name for compatibility, but add `getGlobalSurface()` |
| `SurfaceType.scriptValue` as untyped `Object` | Use a boolean-returning accessor or a typed enum converter |
| `getType()` returning lowercased enum names | Freeze a documented name table instead; the enum-name form is an accident |
| Immediate-mode GL per object with no batching layer | Keep `RenderState` and the command-list idea; add batching around them |
| Unbounded everything (no caps) | §14.4 |
| Attached-computer-trusts-all permission model | §10.2 |
| `TerminalAddonRecipe` as a shapeless recipe with null output | Rewrite as an explicit crafting recipe with a visible output and an NBT-copy handler |
| The keyboard item as a pure GUI opener with no server validation | A port should at least verify the player is wearing a terminal server side |

## 17. Open questions

1. **Does OPCore's adapter engine pick up injected interfaces?** The ASM injection makes
   the class *implement* `IContainer`, so OPCore's interface-based adapter scan should see
   it. I could not verify this end-to-end from source alone (the OpenModsLib jar is not in
   the local cache and OPCore never references `openmods.include`). A quick game test in
   the Addons repo would settle whether `bridge.addText(...)` truly works or whether
   scripts must go through `getSurfaceByName(...)`.
2. **Is the global-follows-player-across-dimensions behavior intentional?** Nothing in the
   code or comments suggests it was considered.
3. **Should private surfaces survive relog?** The source says no; scripts in the wild
   (OpenPrograms) rebuild on `glasses_attach`, which implies they expect the reset.
4. **What is the real-world object budget?** No data exists; we need a benchmark before
   setting caps.
5. **Do we need `addObject` exposed to Lua?** It is in the interface but only the factory
   uses it; exposing it would let scripts clone drawables.
6. **`drawable_container` versus `glasses_container`**: two adapter source names exist for
   the same conceptual thing (factory vs container). Confirm which name OPCore's docs and
   NEI output use before freezing ours.

---

## 18. Overlap with Plethora, AdvancedPeripherals AR goggles, and the P++ smart helmet

| Capability | OPA (this source) | Plethora glasses | AP AR goggles / smart glasses | P++ smart helmet |
|---|---|---|---|---|
| Physical model | Bridge block + helmet item + keyboard item | Neural interface module | Wearable computer + modules | Helmet item + antenna |
| Pairing | GUID in NBT, right-click bridge | None (module host) | None (module host) | Antenna registry |
| Shared surface | Global surface per bridge | Per-glasses canvas | Per-player overlay | Per-player HUD |
| Private surface | Per player per bridge | Canvas per glasses | Overlay per player | HUD per player |
| Object model | Flat, id-keyed, per-field deltas | Hierarchical groups/frames, 2D + 3D | Typed objects, 2D + world space | Widget-ish primitives |
| Positioning | screen/object anchors + rotation | frames + world origin | flags + world space | GUI pixels |
| Text | single-line, scale/alpha | 2D text | text object | text field |
| Items/fluids | item icon, fluid icon | 3D item/block models | item/block/texture | item texture |
| Polygons | tessellated concave polygons | 2D polygon | circle/line/triangle | limited |
| Hit testing | per object, local coords, z-ordered | per object, 2D/3D ray | per object | buttons by id |
| Input | keyboard + mouse + drag + component events | neural interface input | key/mouse events, hotkeys | buttons, text fields, key events |
| Capture GUI | yes, HUD hide + pad color | overlay mode | overlay + keyboard module | GUI mode open/close |
| Resolution handshake | none (uses scaled resolution) | yes | yes (`getGuiSize`) | yes |
| Sync barrier | explicit `sync()` | implicit per frame | `update()` vs auto | explicit sync |
| Persistence | GUID only | none | none | none |
| Auth | terminal ownership only | module ownership | player ownership | antenna ownership |

Reading of the overlap:

- **Plethora** contributes the object hierarchy, 2D/3D split, and property ergonomics we
  want for phase 3. It does not solve pairing, surfaces, or capture.
- **AdvancedPeripherals** contributes typed object inventory, world-space flags,
  interpolation, and a modern input event vocabulary. Its historical *AR goggles* were the
  earlier, narrower overlay feature; it never had OPA's bridge/global-surface model, so it
  is an object-model reference only, not a life-cycle reference.
- **P++ smart helmet** contributes the widget layer (stable button/text-field ids, GUI
  mode vs passive HUD, message queue, resolution handshake) that OPA lacks. Per
  `docs/TERMINAL-GLASSES-ANALYSIS.md` §4a it should land as a *surface mode*, not a
  fourth wearable.
- **OPA is the only one of the four with a pairing block, a global/private split, a sync
  barrier, and per-object component mouse events.** Those four are the compatibility core;
  everything else is additive.

---

## 19. Citation index

| Topic | Location |
|---|---|
| Item: glasses | `glasses/ItemGlasses.java:20-82` |
| Item: keyboard | `glasses/ItemKeyboard.java:16-34` |
| Item: bridge block item | `glasses/ItemGlassesBridge.java:10-30` |
| Block: bridge | `glasses/BlockGlassesBridge.java:9-26` |
| Tile: bridge | `glasses/TileEntityGlassesBridge.java` (whole file) |
| Surface: server | `glasses/server/SurfaceServer.java:7-27` |
| Surface: client | `glasses/client/SurfaceClient.java:14-97` |
| Container: master | `glasses/server/DrawableContainerMaster.java:18-124` |
| Container: slave | `glasses/client/DrawableContainerSlave.java:11-54` |
| Factory interface | `glasses/server/IDrawableFactory.java:14-117` |
| Factory impl | `glasses/server/DrawableFactory.java:26-122` |
| Drawable base | `glasses/drawable/Drawable.java:31-278` |
| Drawable types | `glasses/drawable/DrawableType.java:3-121` |
| Structured object base | `glasses/StructuredObjectBase.java:18-90` |
| Container/clearable interfaces | `glasses/IContainer.java:17-32`, `glasses/IClearable.java:7-14` |
| Owner proxy | `glasses/IOwnerProxy.java:3-21` |
| Surface type | `glasses/SurfaceType.java:3-13` |
| Network: drawable stream | `glasses/TerminalEvent.java:14-206` |
| Network: events | `glasses/GlassesEvent.java:12-355` |
| Network: registry | `glasses/GlassesNetworkEvents.java:29-57` |
| Server manager | `glasses/server/TerminalManagerServer.java:25-141` |
| Client manager | `glasses/client/TerminalManagerClient.java:41-281` |
| Capture screen | `glasses/GuiCapture.java:28-237` |
| Capture control | `glasses/GuiCaptureControl.java:29-99` |
| Terminal identity | `glasses/TerminalUtils.java:19-67`, `glasses/TerminalIdAccess.java:22-137` |
| NBT capability | `glasses/NbtGuidProviders.java:13-84` |
| Crafting transfer | `glasses/TerminalAddonRecipe.java:13-78` |
| Metadata providers | `glasses/ItemTerminalMetaProvider.java:8-19`, `glasses/NbtTerminalMetaProvider.java:10-32` |
| Rendering utils | `glasses/utils/RenderState.java`, `glasses/utils/PolygonBuilderBase.java`, `glasses/utils/GlassesRenderingUtils.java` |
| Geometry structs | `glasses/utils/Point2d.java:8-34`, `glasses/utils/ColorPoint2d.java:42-78` |
| Public API | `api/ITerminalItem.java`, `api/ITerminalIdAccess.java`, `api/ITerminalIdGetter.java`, `api/ITerminalIdSetter.java`, `api/TerminalRegisterEvent.java`, `api/ApiHolder.java`, `api/IApiInterface.java`, `api/package-info.java` |
| Registration/recipes/config | `OpenPeripheralAddons.java:131-194`, `Recipes.java:18-148`, `Config.java:20-42`, `proxy/ClientProxy.java:19-45` |
| Audit history | `CODEBASE_ANALYSIS.md` §2.1-2.4, §3.1-3.7, §4.3-4.5, §5 |
