# ComputerCraft Upstream Track

What we want from ComputerCraft-Legacy, what we do **not** want from it, and how to avoid blocking
FuzziPeripherals on upstream review.

> **Revised 2026-11-28** after verifying every claim against the CC-Legacy source
> (`Computercraft-Legacy@fdbacc5`) and the vendored CC:Tweaked 1.120.2 tree
> (`migrate/CC-Tweaked-1.20.1-1.120.2`). See §8 for the evidence and §9 for what changed. The
> important corrections: **provider order is a load-order property, not a fixed fact** (§2.2), and
> the highest-value CC change is **publishing the generic peripheral modules**, not the decorator
> API (§3.1, §3.2).

---

## 1. Recommendation

**Prototype the `preInit` provider first; that is the only CC-side spike that can change the
architecture. Everything else is optional polish.**

| Do first | Do in parallel | Do not block on |
|---|---|---|
| Prove the `preInit` provider + `GenericCombinedPeripheral` merge on stock CC | FuzziPeripherals Phase 1 (engine, decorator, debug) | CC review/merge latency |
| Write the API proposals below against that finding | FuzziPeripherals Phase 2 (sensor, Tool Manipulator, computer upgrade) | A custom CC fork becoming the minimum version |
| Prototype the generic-module publication in a CC branch | FuzziPeripherals Phase 3/4 content and integrations | Upstream accepting every helper |

Why not serialize:

- A **proxy block is not required**: the decorator extends tiles a third party already claimed, and
  the pre-init provider handles non-native tiles (see §2.2). CC's full-block wired modem covers remote access.
- Building FuzziPeripherals first **proves the API requirements** with a real consumer instead of
  guessing in the abstract.
- CC review may change or reject a proposal; a blocked add-on is worse than the provider/decorator fallback.
- A custom CC fork must not become a hidden dependency. FuzziPeripherals must work on stock
  CC-Legacy 3.3.1+.

---

## 2. The core problem, stated correctly

There are **two independent facts**. Conflating them is what made the first revision of this
document aim at the wrong fix.

### 2.1 CC's generic capacity modules claim every `IInventory` / `IFluidHandler` / RF tile

`DefaultPeripheralProvider.getPeripheral` returns CC's own `IPeripheralTile` first, then computers
and turtles, then builds a module list: `InventoryPeripheral` for any `IInventory`,
`GenericFluidPeripheral` for any `IFluidHandler`, `EnergyStoragePeripheral` for any tile an
`IEnergyAdapterFactory` accepts, merging them into `GenericCombinedPeripheral`. Only tiles matching
none of those fall through to an add-on provider.

Consequence: **once CC's provider has been consulted, an add-on cannot add a method to that
peripheral.** It cannot wrap it, extend it, or ask what CC would have returned. That is the real
gap, and it is what §3 exists to close.

### 2.2 Provider order depends on *when* you register, not on your mod dependency

`ComputerCraft.getPeripheralAt` walks `peripheralProviders` in insertion order and returns the first
non-null. CC registers **its** providers during `init` — `ComputerCraft.init` →
`proxy.init()` → `registerTileEntities()` → `ComputerCraftAPI.registerPeripheralProvider(...)`.

FML runs **every** mod's `preInit` before **every** mod's `init`. Therefore a mod declaring
`required-after:ComputerCraft` that registers its provider from **`preInit`** is *ahead* of CC's
generic modules, on stock CC, with no fork and no new API. `ComputerCraftAPI.registerPeripheralProvider`
resolves a plain static append, and `ComputerCraft` has no static initialiser that reads config, so
calling it from `preInit` is safe.

> **Correction to the previous revision.** It said "our `init` runs after CC's, so CC's provider is
> always first, therefore we need a decorator". The premise was wrong: it described `init`
> registration, which is a choice, not a constraint.

What that buys, and what it costs:

| | Register in `init` (today's plan) | Register in `preInit` |
|---|---|---|
| Sees `IInventory` machines | ❌ never | ✅ first |
| `peripheral_proxy` needed for those | ✅ required | ❌ not required |
| Must reproduce CC's `inventory` module | — | ✅ **only if** you claim the tile |
| Risk | — | scoped: claim only tiles you have an adapter for, return `null` for everything else |

The last row is why this is not the "rich provider changes every chest on the server" scenario that
D4 rejected. A provider that claims only tiles it has an adapter for leaves every other block exactly
as CC resolved it. The remaining cost is that a claimed tile loses CC's module unless we ask it for
the module — which is precisely why §3.1 is the highest-value CC change.

### 2.3 The merge point already exists and is already correct

`GenericCombinedPeripheral` already merges an ordered module list into one `IPeripheral`, implements
`IMultiTypePeripheral` and `IPeripheralTargeted`, partitions method indices per module, forwards
`attach`/`detach`, and reports a target-based `equals`. Two of those properties are load-bearing for
anything we build:

- **`getTarget()`** — `pushItems`/`pullItems` resolve the peer through
  `IComputerAccess.getAvailablePeripherals()` + `IPeripheralTargeted.getTarget()`, and
  `pushFluid`/`pullFluid` do the same through `IFluidHandlerPeripheral`. A wrapper that does not
  forward the target silently breaks item and fluid transfer between peripherals.
- **`equals`** — `Computer.setPeripheral` compares `existing.equals(peripheral)` and keeps the
  **existing object** when they compare equal. `PeripheralAPI.PeripheralWrapper` snapshots the type
  and method list at construction. So a peripheral that is equal but has a different method set is
  never refreshed, and state living on a "fresh" wrapper instance is dead.

Nothing here needs inventing. It needs to be *reachable*.

---

## 3. Proposals

Ordered by value-to-risk. Every one is additive: no existing call site changes.

### 3.1 Publish the generic peripheral modules (highest value)

**Problem:** the module types are `public` but live in `shared.peripheral.generic`, reached through
an unexported `DefaultPeripheralProvider` instance. An add-on can neither build a module list nor
register a module.

**Proposal:** expose the existing pieces as API, no behaviour change:

```java
// dan200.computercraft.api.peripheral.generic (moved, or aliased)
IPeripheral inventoryModule(TileEntity tile);                 // InventoryPeripheral
IPeripheral fluidModule(IFluidHandler handler, ForgeDirection face);   // GenericFluidPeripheral
IPeripheral energyModule(TileEntity tile);                    // EnergyStoragePeripheral via adapter
IPeripheral merge(List<IPeripheral> modules, Object target);  // GenericCombinedPeripheral.create
IEnergyAdapterFactory / IEnergyStorageAdapter (public, as today)
```

With that, a `preInit` provider can return
`merge([inventoryModule(tile), myAdapterModule(tile)], tile)` and get CC's exact `inventory`
semantics plus its own methods, with no proxy block and no reimplementation. It is also the 1.7.10
shape of what upstream already ships publicly (`GenericSource`, `GenericPeripheral`,
`GenericPeripheralProvider.registerLookup`, `registerGenericSource`) — see §8.3.

**Why not the decorator first:** the decorator needs the same thing plus a wrapper protocol
(§3.2). Publishing the modules is strictly smaller, has no new call sites, and solves the common
case completely.

**Also propose, same ticket:** split `DefaultPeripheralProvider` into "CC tiles + computers" and
"generic capacity modules", and register the generic one **last** — which is upstream's order
(capability → registered providers → generic). This is a behaviour change and needs a config flag
and an "unregistered ⇒ today" test, but it is the structural fix that makes provider order
non-surprising for every add-on, not just ours.

**And, unconditionally:** stop swallowing provider exceptions in `getPeripheralAt`
(`catch (Exception) {}` → log once, like upstream's `LOG.error`). Today an add-on provider bug is
invisible.

### 3.2 Peripheral decorator (still wanted, second)

**Problem:** nothing can extend a peripheral CC already resolved — including CC's own blocks
(`IPeripheralTile`) and other mods' provider results, which §3.1 does not reach.

**Proposal:** run a decorator chain after the provider chain resolves a non-null peripheral, and
have **CC own the wrapper**:

```java
public interface IPeripheralDecorator {
    int getPriority(); // higher first; ties keep registration order

    /**
     * @param base the peripheral CC resolved (never null)
     * @return the decorated peripheral, or base to leave it unchanged
     */
    IPeripheral decorate(World world, int x, int y, int z, int side, IPeripheral base);
}
// ComputerCraftAPI.registerPeripheralDecorator(new MyDecorator());
```

**Rules, learned from §2.3.** The first three are correctness, not style; the previous revision was
missing all three:

1. **CC owns the wrapper.** CC forwards `getTarget()`, `attach`/`detach` (exactly once to the base),
   `equals` (target + method set), and the type list. If decorators return raw wrappers, every
   decorator author has to get the `IPeripheralTargeted` forwarding right or item/fluid transfer
   silently stops working.
2. **The decorated surface must be a pure function of `(target, side)` and hold no per-instance
   state.** `Computer.setPeripheral` keeps the first instance when `equals` holds, and
   `PeripheralWrapper` caches type and method names at construction. A "fresh wrapper, equal to the
   last" is fine only if it is stateless; otherwise the computer keeps calling a stale object.
3. **A method-set change must change `equals`.** Otherwise the computer never re-attaches and never
   sees the new methods. (CC's own `GenericCombinedPeripheral.equals` compares only the target, so
   this is a live trap, not a theoretical one.)
4. Only called when `base != null`; a decorator never manufactures a peripheral from nothing.
   Return `base`/`null` to leave it unchanged.
5. Decorators run in priority order; one's result is the next one's input. A decorator that throws
   is logged once and skipped.
6. Config can disable decorators; packs can opt out per mod.

Because decoration happens inside `getPeripheralAt`, it also applies to `TileCable`'s local
peripheral and therefore to the wired-network view. That is desirable (`pushItems` over a modem on a
decorated chest), but it must be a named test case, not a side effect.

**Not proposed:** a priority parameter on `registerPeripheralProvider`. Priority alone still cannot
produce "CC's `inventory` plus one more method", so it does not fix the problem, and §2.2 already
gives us the ordering.

### 3.3 Public energy adapter registration (third)

**Problem:** CC owns `energy_storage`, but `IEnergyAdapterFactory` / `IEnergyStorageAdapter` live in
`shared.peripheral.generic` and are registered through the internal
`DefaultPeripheralProvider.addEnergyFactory`, on an instance nothing can reach. Only CoFH RF is
supported (`RFIntegration`, CoFH Core only).

**Proposal:** publish the two interfaces and add
`ComputerCraftAPI.registerEnergyAdapterFactory(IEnergyAdapterFactory)`.

**Scope note the previous revision missed:** a *pure* EU or MJ tile is not claimed by CC at all, so
a `preInit` provider can already return its own `energy_storage` peripheral for it. This API matters
for the narrower case — a tile that is **both** RF and EU, where CC's RF module claims it and our EU
adapter would otherwise be lost. Worth having; not urgent.

### 3.4 What stays in the add-on: the query helpers

The previous revision proposed `inventory.find/count/sort` and
`fluid_storage.getTank/compare/fill/drain` to CC. They are **not upstream surface**: 1.120's
`inventory` is exactly `size, list, getItemDetail, getItemLimit, pushItems, pullItems` and
`fluid_storage` is exactly `tanks, pushFluid, pullFluid`. Adding them to CC would invent a
compatibility surface that CC:Tweaked does not have and would then have to keep, which is the
opposite of the fork's stated goal.

They belong in the add-on composite/proxy, where they already are. See
[GENERIC-PERIPHERALS.md §5.6](GENERIC-PERIPHERALS.md).

### 3.5 Small parity items worth taking while we are there

Cheap, upstream-aligned, and each removes a trap we would otherwise document around:

| Item | Why |
|---|---|
| `api/peripheral/AttachedComputerSet` + `NotAttachedException` | Upstream `api` classes. `sensor`, `peripheral_rack` and future chat/event peripherals all need "track attached computers safely"; today every add-on hand-rolls it and hits `getAttachmentName()` throwing after detach. |
| `IPeripheral.getAdditionalTypes()` (default `Set<String>`) | 1.120 API. `IMultiTypePeripheral` is our fork's shape; a 1.120-authored add-on calls `getAdditionalTypes()` and will not compile. Union both in `PeripheralAPI`/`TileCable`. |
| Public `IPeripheralTile` (or `registerTilePeripheral(Class, factory)`) | Our own tile can be an `IInventory` **and** have a custom type. Today that needs an internal interface or an AT. |
| `ComputerCraftAPI.getPeripheralAt(world, x, y, z, side)` | The proxy needs it; today it reaches `ComputerCraft.getPeripheralAt` directly, which is the mod class, not the API. |

### 3.6 Chat box: upstream the missing policy, do not add a block

CC-Legacy 3.4 already ships a `chatbox` block, turtle upgrade and pocket upgrade with
`say`/`tell`, range and label arguments, `chat`/`command`/`death` events, CustomNPCs forwarding and a
global `chatbox_max_range` cap. A separate FuzziPeripherals `chat_box` block would duplicate almost
all of that, and its proposed `say(text, range, unlimitedY, label)` argument order conflicts with
CC's existing `say(text, range, label)`.

The old enhanced-chat-box proposal adds these things that CC 3.4 does **not** have:

| Missing from CC | Why it matters | Upstream? |
|---|---|---|
| Per-box `sayRate` limiting | CC has no throttle; a Lua loop can flood chat at server tick speed | **Yes** |
| Event read range | CC's `ChatBoxManager` dispatches every chat/command/death event to every registered receiver, regardless of distance | **Yes** |
| `unlimitedY` range mode | CC only does a three-dimensional distance check; a vertical-only exemption is useful for towers and shaft bases | **Yes** |
| Coordinate logging (`logCoords`) | A server operator can identify the sending box; when enabled it should replace, not append to, the label | **Yes** |
| Persistent per-box label/range state (`getLabel`, `setLabel`, `getRange`, `setRange`) | CC stores neither; label/range are per-call arguments | **Maybe**, only with a real requirement |
| Boolean success return | CC's `say`/`tell` return nothing | No, not worth an API break |

The missing policy cannot be added correctly through the decorator: `say` and `tell` already exist, and
CC's decorator/merge path rejects duplicate method names. Rate limiting and event filtering must wrap
the existing implementation, which means changing CC itself. Do **not** add a second chat-box block.

#### Plethora chat recorder

Checked against Plethora's `MethodsChat` / `ChatListener` (`minecraft-1.12` branch). Plethora uses a
module attached to a neural interface or manipulator, not a chat-box block:

- `say(message)` broadcasts globally; `tell(message)` sends to the operator.
- `capture(pattern)`, `uncapture(pattern)` and `clearCaptures()` use Lua patterns to intercept
  matching chat, cancel the original `ServerChatEvent`, and emit `chat_capture`.
- `chat_message` and `chat_capture` events include sender display name, message, and UUID.
- It posts through `ServerChatEvent`, so other mods can observe or cancel the message.
- It supports fake-player identity/owner binding, message length limits, optional formatting codes,
  mob senders, and offline owner profiles.

The genuinely distinct Plethora features are **capture/cancel** and **identity binding**. Capture is
powerful and easy to abuse; it should not be copied into CC without an explicit permission model.

#### AdvancedPeripherals chat box

Checked against AdvancedPeripherals' `ChatBoxPeripheral` and `ChatBoxEntity` (current 1.21 source).
It exposes a different method family rather than `say`/`tell`:

- `sendMessage` and `sendFormattedMessage`, plus `sendMessageToPlayer` and
  `sendFormattedMessageToPlayer`.
- `sendToastToPlayer` and `sendFormattedToastToPlayer` (client toast packets).
- Optional prefix, bracket pair, bracket colour, range, and UTF-8 byte-string handling.
- A `chat` event carrying username, message, UUID, hidden flag, and UTF-8 byte string.
- Block, turtle and pocket variants; message-size, range, multi-dimensional and operation-cost
  configuration.

AdvancedPeripherals is the richest formatting/toast surface, but it is not a drop-in extension of
CC's `chatbox` API. JSON components, UTF-8 mode and toasts are separate API design choices, not
missing CC policy. They should not be used as a reason to add another chat-box block.

**Decision:** no separate `chat_box` block. If the missing policy is wanted, add rate limiting,
optional event read range, `unlimitedY`, `logCoords` and optionally persistent label/range to CC's
existing chat box and keep the `chatbox` type compatible.

### 3.7 Note block: the speaker already covers the sound API

CC-Legacy 3.4 already ships a `speaker` block, turtle upgrade and pocket upgrade with:

```lua
playNote(instrument, volume?, pitch?)   -> boolean
playSound(sound, volume?, pitch?)       -> boolean
playAudio(audio, volume?)               -> boolean
stop()                                  -> boolean
```

That is the same Lua surface an "iron note block" would provide. The speaker supports note
instruments, arbitrary sound names, volume/pitch validation, per-tick note limits, and block/turtle/
pocket forms. A separate `note_block` with `playNote`/`playSound` would duplicate it.

Checked against the same reference implementations:

| Implementation | Target | Distinct behaviour |
|---|---|---|
| CC 3.4 `speaker` | speaker block/turtle/pocket | `playNote`, `playSound`, `playAudio`, `stop`; block/turtle/pocket already covered |
| Plethora `MethodsNoteblock` | vanilla note block module | `playNote(instrument, pitch, volume)` and `playSound(sound, pitch, volume)`; validates instruments/pitch/volume, plays the note particle, runs on the next tick |
| AdvancedPeripherals `NoteBlockIntegration` | vanilla note block integration | `changeNote()`, `changeNoteBy(note)`, `getNote()`, `playNote()` using the vanilla block's instrument; no arbitrary sound method |

Plethora and AdvancedPeripherals both extend the **vanilla note block** rather than adding an iron
note block. FuzziPeripherals follows that model: `NoteBlockAdapter` targets `TileEntityNote` and
exposes `getNote`, `setNote`, `changeNote`, `getInstrument`, `getInstrumentId` and `playNote`, with
OpenPeripheral-compatible `setPitch`/`incrementPitch`/`triggerNote` aliases. There is no new block and
no duplicate `playSound`; CC's speaker remains the arbitrary-sound surface. A separate iron note block
is not planned.

---

## 4. What we do **not** ask CC for

| Feature | Why not CC |
|---|---|
| `machine` | No common 1.7.10 machine interface; needs CoFH/IC2/RC/MFR/BC integration. CC would become an integration hub. |
| `sensor` | New block/turtle upgrade; gameplay, range, permissions, performance policy. |
| Vanilla adapters (sign, furnace, beacon, …) | Content adapters, not capability types. CC can take them later if it wants them. |
| `peripheral_proxy` | Closed by design: the provider/decorator covers local composition and CC's full-block wired modem covers remote access. |
| `peripheral_rack` | Gameplay/UX feature. |
| A separate `chat_box` block | CC already ships the chat box; the missing policy is upstream work (§3.6). `tts_speaker` remains gameplay/content and is still deferred. |
| Inventory/fluid/energy **helper methods** (§3.4) | Not upstream surface; would become a CC compatibility burden. |
| Provider **priority parameter** | Does not solve "extend the resolved peripheral"; ordering already reachable (§2.2). |
| `getAdvancedMethodsData` / `IPeripheralDocProvider` | Per-peripheral documentation is add-on territory; we ship our own and drive `/fuzzip/docs` + NEI from it. |
| AE2/IC2/Railcraft/Thaumcraft/Forestry/CoFH/MFR/etc. | Mod-specific integrations; add-on territory. |
| OpenComputers support | Out of scope. |

---

## 5. Implementation plan for the CC spike

1. **Spike A — `preInit` provider on stock CC (half a day).** Register a provider from `preInit`,
   mock a machine adapter, and check with a chest, a furnace and a CC cable that:
   - the provider is consulted before CC's generic modules;
   - a chest you do *not* claim is still exactly `inventory`;
   - a claimed `IInventory` tile loses `inventory` unless you rebuild it (the §3.1 justification);
   - the wired modem sees the same instance, and `pushItems` between two chests still works.
2. **Spike B — merge without a proxy.** Build `GenericCombinedPeripheral.create([InventoryPeripheral,
   myModule], tile)` from an add-on and confirm the method list, types, `attach`/`detach` and
   `equals` behaviour. This is the code §3.1 would make supported.
3. **Prototype the module publication** in a CC branch: move the types, add the four factory
   entry points, keep the old package as deprecated aliases, add a test.
4. **Prototype the decorator** with a CC-owned wrapper and the six rules in §3.2; test a chest + a
   decorator that adds one method, a throwing decorator, `IMultiTypePeripheral` merging,
   `pushItems` through a decorated pair, and detach on world unload.
5. **File small PRs**: (a) log provider exceptions; (b) module publication; (c) generic provider
   last + config flag; (d) energy adapter registration; (e) decorator; (f) §3.5 parity items.
   Each independently useful, backwards compatible, with tests and docs.
6. **Keep FuzziPeripherals moving**: the provider/decorator and the adapter engine are Phase 1/2 work either way.
7. **Switch when available**: `CcNativeModulesStrategy` / `CcNativeDecoratorStrategy` behind feature
   detection; keep the provider/decorator as the default until the API is in the minimum supported CC version.

---

## 6. Feature detection and fallback

FuzziPeripherals must work on stock CC-Legacy 3.3.1+. Do not compile against a custom branch.

| CC capability | Detection | FuzziPeripherals behaviour |
|---|---|---|
| `preInit` provider ordering | none needed — it is a stock behaviour | Claim tiles that have adapters; use the merge helper where available, the provider/decorator where not |
| Published generic modules (§3.1) | Reflective lookup of the factory entry point / a marker class | Merge CC's modules natively; otherwise proxy or reimplement the six `inventory` methods |
| Generic provider registered last (§3.1) | Probe order at runtime (cheap: resolve one chest once, log which provider won) | Log the detected order at startup; it changes which fallback is needed |
| Decorator API (§3.2) | Reflective lookup of `ComputerCraftAPI.registerPeripheralDecorator` | Use native decoration; otherwise the pre-init provider. No proxy block. |
| Public energy adapter API (§3.3) | Reflective lookup of `registerEnergyAdapterFactory` | Register EU/MJ adapters; otherwise use add-on energy methods |
| `AttachedComputerSet` (§3.5) | Class presence | Use it; otherwise our own tracker |
| `getAdditionalTypes()` (§3.5) | Method presence on `IPeripheral` | Implement both it and `IMultiTypePeripheral` |
| `IMultiTypePeripheral` (already present) | `instanceof` | Always use it for aliases |

Reflection belongs only at the boundary; keep a small `CcCompat` class with cached `Method` handles
and one log line per missing capability.

---

## 7. Decision

| Question | Answer |
|---|---|
| Do CC work first? | **A one-day spike first; not a full CC-first phase.** |
| Block FuzziPeripherals on CC? | **No.** Provider/decorator and adapter engine proceed in parallel. |
| Do we register our provider in `init` or `preInit`? | **`preInit`**, scoped to tiles we have adapters for. (§2.2) |
| Highest-value CC change? | **Publish the generic peripheral modules** (§3.1), plus stop swallowing provider exceptions. |
| Second? | **Peripheral decorator with a CC-owned wrapper** (§3.2). |
| Third? | **Public energy adapter registration** (§3.3), then the §3.5 parity items. |
| Not asked for at all? | Helper methods, provider priority, per-peripheral docs. (§3.4, §4) |
| If CC rejects them? | FuzziPeripherals ships the `preInit` provider + decorator fallbacks and remains standalone. |
| If CC accepts them? | FuzziPeripherals detects and uses them; the decorator covers tiles already claimed by third-party providers. |

---

## 8. Evidence

Verified against `Computercraft-Legacy@fdbacc5` unless stated otherwise.

### 8.1 The fork today

| Fact | Where |
|---|---|
| Providers are an insertion-ordered list, first non-null wins | `ComputerCraft.java:184`, `:588` |
| CC registers its providers during `init` | `ComputerCraft.java:352` → `ComputerCraftProxyCommon.registerTileEntities():673-677` |
| Generic modules claim `IInventory` / `IFluidHandler` / RF before add-ons | `shared/peripheral/common/DefaultPeripheralProvider.java:47-100` |
| `addEnergyFactory` is unreachable; only CoFH RF is supported | `DefaultPeripheralProvider.java:35`, `generic/energy/rf/RFIntegration.java` |
| Provider exceptions are silently dropped | `ComputerCraft.java:588-601` |
| `GenericCombinedPeripheral` already merges modules, is `IMultiTypePeripheral` + `IPeripheralTargeted` | `generic/GenericCombinedPeripheral.java` |
| `pushItems`/`pullItems` resolve the peer via `IPeripheralTargeted` | `shared/peripheral/inventory/InventoryPeripheral.java` (`resolveInventoryPeripheral`) |
| `setPeripheral` keeps the existing object when `equals` holds; wrapper caches type + methods | `core/computer/Computer.java:314`, `core/apis/PeripheralAPI.java:304-320` |
| `GenericCombinedPeripheral.equals` compares the target only | `generic/GenericCombinedPeripheral.java` |
| Turtle ids: `<64` reserved, `<32767` enforced, duplicates throw | `CCTurtleProxyCommon.java:70`, `:186-193` |
| `IPeripheralTile` is internal; multi-type is `IMultiTypePeripheral`; no `getAdditionalTypes()` | `api/peripheral/IPeripheral.java` |

### 8.2 Where the fork diverges from upstream (both worth fixing anyway)

| Area | CC:Tweaked 1.120.2 | Fork |
|---|---|---|
| Resolution order | capability → registered providers → generic provider | CC's blocks + generic modules in one provider, registered first |
| Provider errors | `LOG.error("Peripheral provider ... errored")` and continue | `catch (Exception) {}` |

### 8.3 What upstream already publishes (the 1.7.10 shape of §3.1)

`migrate/CC-Tweaked-1.20.1-1.120.2/projects/core-api/.../api`:

- `lua/GenericSource` and `peripheral/GenericPeripheral` — add-on methods injected onto objects the
  add-on does not own; `ComputerCraftAPI.registerGenericSource(GenericSource)`.
- `shared/peripheral/generic/GenericPeripheralProvider.registerLookup(ComponentLookup)` — the
  registry the built-in `inventory`/`fluid_storage`/`energy_storage` methods go through.
- `peripheral/AttachedComputerSet`, `peripheral/NotAttachedException`, `peripheral/PeripheralType`
  and `IPeripheral.getAdditionalTypes()`.

That is the strongest argument for §3.1: CC:Tweaked treats "add-on methods on a peripheral you do not
own" as platform API. The fork simply has not exposed its equivalent.

---

## 9. Change log

| Date | Change | Reason |
|---|---|---|
| 2026-11-27 | Initial version: decorator first, energy API second, helpers third | — |
| 2026-11-28 | Added §10: the CC-side work landed on `feature/addon-peripheral-api` | Branch built straight from this document's §3 list |
| 2026-11-28 | Added §2.2 (`preInit` registration beats CC's provider); demoted the decorator to second place behind module publication; demoted the helper methods to add-on only and removed them from the ask; added the `getTarget()`/statelessness/`equals`-on-method-change rules; added §3.5 parity items and §8 evidence; corrected the §2 premise | Verified against the CC-Legacy and CC:T 1.120.2 source |

---

## 10. Status — what ComputerCraft now provides

Branch `feature/addon-peripheral-api` in `Computercraft-Legacy` (PR pending) lands most of §3. FuzziPeripherals can
now be written against a supported surface instead of `shared.*` internals or the proxy-for-everything plan.

| Ask | Landed | What changed on the CC side |
|---|---|---|
| §3.1 publish the generic modules | **partly, better** | The merge primitive is public (`api.peripheral.generic.GenericCombinedPeripheral.create`), so an add-on merges `base` + its own module without needing CC's `inventory`/`fluid_storage`/`energy_storage` classes at all. The module classes stay internal; `InventoryPeripheral` et al. are only needed to build a peripheral from scratch, which an add-on no longer has to do. |
| §3.1 generic provider last | ✅ | `GenericPeripheralProvider` is a separate provider consulted in a second pass, so an add-on provider wins over `inventory` **regardless of when it registered**. `peripheral.genericProviderLast=false` restores the old order. Pinned by a game test. |
| §3.1 log provider exceptions | ✅ | Logged once per provider, then that provider is skipped, instead of `catch (Exception) {}`. |
| §3.2 decorator | ✅ | `IPeripheralDecorator` + `ComputerCraftAPI.registerPeripheralDecorator`, in CC, with the chain isolated (a throwing decorator is logged once and skipped) and re-entrancy guarded. CC does not own a wrapper: it publishes the merge primitive the decorator body should return, which is where the `getTarget()`/statelessness/`equals` rules come from. |
| §3.3 energy adapter registration | ✅ | `ComputerCraftAPI.registerEnergyAdapterFactory` + `IEnergyAdapterFactory`/`IEnergyStorageAdapter` in `api`. Useful from `preInit`; the registry is mod-wide. |
| §3.5 `AttachedComputerSet` / `NotAttachedException` | ✅ | Ported from CC:T 1.120.2. `IComputerAccess` now throws `NotAttachedException` when detached. |
| §3.5 `IPeripheral.getAdditionalTypes()` | ✅ | 1.120 shape, unioned with the fork's `IMultiTypePeripheral` by `PeripheralTypes`. |
| §3.5 public `IPeripheralTile` | ❌ withdrawn | Not needed: an add-on provider registered in `init` now runs before the generic layer, so it can claim its own tile and build the modules with the merge primitive. |
| §3.5 `ComputerCraftAPI.getPeripheralAt` | ✅ | The proxy/composite no longer reaches `ComputerCraft` (the mod class). |
| §3.4 helper methods (`find`/`count`/`sort`/…) | ❌ still add-on only | Unchanged: not upstream surface, so they ride on the composite. |

**What this means for the plan**

- `peripheral_proxy` is closed by design: register the pre-init provider for non-native tiles, or use the decorator
  if CC already claims the tile. The full-block wired modem covers remote access; no block is built.
- `CompositePeripheral` should be **`GenericCombinedPeripheral`**, not a reimplementation: it already forwards
  `getTarget()`, reports every type, and has the `equals`-changes-with-the-method-set behaviour that
  `Computer.setPeripheral` requires. The adapter engine still decides which methods to add; the merge is CC's.
- The `CcCompat` layer collapses to one probe: does `ComputerCraftAPI.registerPeripheralDecorator` exist? If yes, use
  it; if not (stock 3.3.1), use the `preInit` provider path. The energy adapter and module probes become unnecessary
  for the common case.
- `peripheral_rack` still needs its own `IComputerAccess` per inner peripheral; `AttachedComputerSet` covers the outer
  bookkeeping.
---

## 11. Gaps found while implementing Phase 1

These are observed against ComputerCraft-Legacy 3.4.0 while building the FuzziPeripherals foundation. They are
recorded here rather than worked around with reflection.

### 11.1 `GenericCombinedPeripheral` drops additional types

`GenericCombinedPeripheral.getTypes()` is built from each module's `getType()` only. A module that answers to more
than one type (`IMultiTypePeripheral.getTypes()` or `IPeripheral.getAdditionalTypes()`) loses every alias when it is
merged. The base module keeps its own primary type, so a decorated native peripheral is fine today; the loss bites
when the add-on introduces legacy aliases on an adapter module.

Requested change: build `m_types` from `PeripheralTypes.typesOf(module)` and de-duplicate, primary first. Until then,
keep aliases on the base peripheral or on a module that is not merged away.

### 11.2 The normal peripheral call path still uses `callMethod`

The API documentation for `ILuaContext`/`MethodResult` says the Lua bridge calls `IPeripheral.callMethodResult`. The
runtime path used by the `peripheral` Lua API is still `PeripheralAPI.PeripheralWrapper.call` →
`IPeripheral.callMethod`; `ArgumentDelegator.delegatePeripheral` (which prefers `callMethodResult`) is used for
`ILuaObject` arguments, not for a wrapped peripheral's own method table.

Consequence: suspension works only through the legacy `return new Object[] { MethodResult }` sentinel. The adapter
engine returns that sentinel from `callMethod`, so `@Asynchronous` methods function, but a peripheral that returns a
bare `MethodResult` from `callMethodResult` and does not also implement the sentinel in `callMethod` will not suspend
when called from the ordinary peripheral table.

Requested change: route `PeripheralWrapper.call` through `ArgumentDelegator.delegatePeripheral`, as the method's
documentation already promises. This is additive for existing peripherals because `callMethodResult` defaults to
`callMethod`.


## Known CC-Legacy gap: the delayed-task queue

ComputerCraft-Legacy 3.4.0 ticks `MainThread.executePendingTasks()` and the server computer
registry, but not `DelayedTasks.update()`. `LuaEnvironment.issueTask`/`sleep` queue into
`DelayedTasks`, so a `MethodResult` waiting for `cctweaks_task` never resumes. CCTweaks 3.3.0 had
the same workaround in `FmlEvents.onServerTick`; its source comment explicitly says it is the only
caller and must be removed if CC starts ticking the queue.

FuzziPeripherals currently works around this with `ToolHostTickHandler`. This is not something a
downstream add-on should have to pump: the delayed-task queue is CC engine state, and `os.sleep` or
any add-on using `ILuaEnvironment.issueTask` is affected. CC-Legacy should call
`DelayedTasks.update()` once per server tick (or move delayed tasks onto the new
`MethodResult`/`ComputerThread` scheduler) and add a regression test that a delayed task resumes.
When that lands, remove `ToolHostTickHandler` to avoid running every delayed task twice per tick.

### ServerComputerRegistry concurrent modification during world load

`ServerComputerRegistry.update()` iterates the live `values()` view of a `HashMap`. A wired-modem/computer
attach can add or remove a registry entry from another thread during that same server tick, producing a
`ConcurrentModificationException` while the world is loading. The observed stack is entirely CC-owned
(`ServerComputerRegistry.update` -> `ComputerCraftProxyCommon.onServerTick`); it is a race, not an adapter
composition failure.

Requested CC fix: snapshot the computer collection before iterating, and remove timed-out computers through
the registry instead of the live iterator. Until that lands, FuzziPeripherals replaces the registry's backing
map with a concurrent ordered map during `preInit`. The replacement preserves the registry API and supports
the iterator's `remove()` call; remove this workaround when CC fixes the registry.

### The watchdog does not stop a tight Lua loop

Observed with `computerThreadTimeout=7000` and `timeoutError=false`: a saved `startup.lua` containing
`while true do print("Hi!") end` keeps a worker lane busy, floods terminal output, and contributes to the
server falling behind. No `Too long without yielding` / hard-abort path is visible in the log.

The intended ladder is: soft abort at the timeout, hard abort 1.5s later, then an interrupt. There are two
problems to investigate in CC:

- `CobaltMachine.softAbort` only throws when `timeoutError=true`; with the default `false` it only sets a flag.
- The subsequent `hardAbort` should always be fatal, but the loop is not observably stopped. Cobalt's interrupt
  handler must be reached inside a native/instruction loop, and the abort/close path should log the hard abort so
  this is diagnosable.

Requested CC tests: a Lua `while true do end`, a `while true do print("Hi!") end`, and a `pcall` loop against the
soft abort. The hard-abort path must terminate the machine regardless of `timeoutError`, and the queue lane must be
released.

### `PeripheralAPI` queues attach/detach work on the shared default lane

`PeripheralAPI.onPeripheralChanged` calls `ComputerThread.queueTask(..., null)` for both the detach and attach
tasks. The task's `getOwner()` returns the correct computer, but the queue key is `null`, so every computer's
peripheral churn lands in the global default lane (capacity 256) and can starve unrelated computers. A busy or
repeatedly-changing computer then produces the observed `dropped N task(s)` warnings and server stall while the
server thread keeps queuing attach/detach work.

Requested CC fix: pass `m_environment.getComputer()` as the lane owner, and coalesce duplicate attach/detach
requests for the same computer/side. Until that lands, the server-side symptom is a CC queue-policy problem, not
an adapter method being slow.

### `TileCable` reads block metadata from the computer worker thread

`TileCable.Peripheral.attach` -> `getLocalPeripheralName` -> `TileCable.getDirection` -> `TileGeneric.getMetadata`
reaches `World.getBlockMetadata` on the ComputerCraft worker thread. Hodgepodge logs the off-thread read and serves
a snapshot; on a cold chunk this path can also trigger chunk lookup while the server tick is mutating the computer
registry. Requested CC fix: cache the cable direction from the tile's server-side metadata, or resolve the local
peripheral name on the server thread before attach. The wired modem should never read world metadata from the
computer worker.

### Peripheral provider NPE during turtle destruction

`DefaultPeripheralProvider` calls `TileTurtle.createServerComputer()` while a turtle is being removed.
`TileComputerBase.getFamily()` then dereferences a null `getBlock()`, producing the
`TileComputerBase.getFamily ... getBlock() is null` NPE. This is CC-owned code, not FuzziPeripherals;
the provider should guard `getBlock()`/`hasMoved()` or skip turtle resolution during destruction.
It can be reported independently of any add-on change.
