> **Historical Phase 1 handover — superseded.** This brief records the original Phase 1 scope and
> assumptions (including the early ComputerCraft 3.4 target and proxy fallback). Current architecture,
> versions and shipped status are in [`PLAN.md`](PLAN.md), [`ROADMAP.md`](ROADMAP.md) and [`CONFIG.md`](CONFIG.md).

# Phase 1 Brief — start here

You are picking up **FuzziPeripherals**, a standalone Minecraft 1.7.10 Forge add-on for
[ComputerCraft-Legacy](https://github.com/MrFuzzihead/Computercraft-Legacy). Phase 0 (planning) is
complete and the ComputerCraft-side work it depended on has **landed**; this brief is the handover for
Phase 1.

Read in this order, and treat them as the source of truth:

1. [PLAN.md](PLAN.md) — vision, scope, locked decisions, design principles.
2. [CC-UPSTREAM.md §10](CC-UPSTREAM.md) — **what ComputerCraft now provides**, item by item. This is
   new since the rest of the docs were written and it changes three of the plan's decisions.
3. [ROADMAP.md §Phase 1](ROADMAP.md) — the task list you are executing.
4. [FEATURE-MATRIX.md](FEATURE-MATRIX.md) — per-feature decisions.
5. [CONFIG.md](CONFIG.md), [TESTING.md](TESTING.md) — the config shape and the test layers.

---

## 1. What already exists

| Thing | State |
|---|---|
| `FuzziPeripherals` repo | GTNH boilerplate, `modid=fuzziperipherals`, package `com.mrfuzzihead.fuzziperipherals`. `src/main` holds only the mod entry point, proxies and a `Config` stub. |
| Planning docs | Complete, in `docs/`. They describe the new CC reality (see §2). |
| ComputerCraft-side API | **Landed** on `Computercraft-Legacy` branch `feature/addon-peripheral-api` (PR #33), shipping as **ComputerCraft-Legacy 3.4.0**. |
| Gameplay code | **None.** Phase 1 is where the first line is written. |

Nothing in `src/main` is worth preserving except the `@Mod` annotation, the module/proxy split and
`mcmod.info`.

---

## 2. What ComputerCraft now provides (and what it replaces)

Before the CC work, an add-on provider **never saw** a tile that had an inventory: CC wrapped it as
`inventory` first, and nothing could add a method to the result. That is no longer true, and three
plan decisions changed accordingly:

| Plan said | Now |
|---|---|
| `peripheral_proxy` is P0 and load-bearing | **Fallback only (P2).** Our provider claims the tile, or a decorator extends what CC resolved. Keep the block for third-party claims and opt-in packs. |
| Build a `CompositePeripheral` | **Use CC's `GenericCombinedPeripheral.create(modules, target)`.** It forwards `getTarget()`, reports every module's type, fans out attach/detach, rejects duplicate method names, and has an `equals` that moves with the method set. Do not reimplement it. |
| Reflective compat probes for decorator/energy/helpers | **One probe:** does `ComputerCraftAPI.registerPeripheralDecorator` exist? If yes, use the decorator path; if not (stock 3.3.1), use the pre-init provider path only. |

The API you will actually call, all in `dan200.computercraft.api`:

```java
// api.peripheral
ComputerCraftAPI.getPeripheralAt(world, x, y, z, side);            // what peripheral.wrap would give
ComputerCraftAPI.registerPeripheralDecorator(IPeripheralDecorator); // extend a resolved peripheral
ComputerCraftAPI.registerEnergyAdapterFactory(IEnergyAdapterFactory); // EU/MJ -> energy_storage
ComputerCraftAPI.registerPeripheralProvider(IPeripheralProvider);   // claim a tile

IPeripheralDecorator.decorate(world, x, y, z, side, base)           // getPriority() defaults to 0
PeripheralTypes.typesOf(peripheral)                                 // primary + IMultiTypePeripheral + getAdditionalTypes
AttachedComputerSet, NotAttachedException                           // per-computer bookkeeping, typed detach

// api.peripheral.generic
GenericCombinedPeripheral.create(List<IPeripheral> modules, Object target);
IFluidHandlerPeripheral, IEnergyAdapterFactory, IEnergyStorageAdapter
```

**Resolution order** (`ComputerCraft.getPeripheralAt`): CC's own blocks and computers → every
registered provider → the generic `inventory`/`fluid_storage`/`energy_storage` provider → the
decorator chain. `peripheral.genericProviderLast=false` restores the pre-3.4 order; the default is
the order above, and it is what makes our provider work.

**Build dependency.** `dependencies.gradle` currently points at
`com.github.MrFuzzihead:Computercraft-Legacy:3.3.1:dev`, which predates the API. The target is
**3.4.0** — this release is `3.3.1` + the peripheral add-on API (minor bump: additive API, one
config-gated behavioural change, no removals):

```groovy
api("com.github.MrFuzzihead:Computercraft-Legacy:3.4.0:dev")   // once 3.4.0 is tagged
```

Until the tag exists, use the branch snapshot:

```groovy
api("com.github.MrFuzzihead:Computercraft-Legacy:feature-addon-peripheral-api-SNAPSHOT:dev")
```

Confirm the artifact resolves before writing code against it (`./gradlew dependencies
--configuration compileClasspath | grep -i computercraft`). If JitPack cannot build it, ping the
maintainer rather than working around it with reflection — the reflection belongs in `CcCompat`, at
the boundary, and only for *older* CC versions. Set the mod's declared CC dependency from
`required-after:ComputerCraft` alone to
`required-after:ComputerCraft@[3.4.0,)` where the decorator is used, so a 3.3.1 install fails loudly
instead of silently losing the decorator.

---

## 3. Locked decisions — do not relitigate

- **MIT only.** Behaviour from CCTweaks, OpenPeripheral (+Addons, +Integration) and Peripherals++ is
  reimplemented as new code. MIT sources are a *specification*; a verbatim copy needs its copyright
  header and a `NOTICE` line. **Peripherals++ is GPLv2 and is never copied.**
- **Standalone ComputerCraft add-on.** No dependency on OpenPeripheral, OpenModsLib, Peripherals++ or
  CCTweaks. GTNH is a pack we support, not a requirement.
- **No mixins in the first release.** One access transformer, and only for the Tool Host (Phase 2).
- **Stable ids.** Turtle upgrades 400–499, pocket upgrades 20–29, validated at preInit. Never
  renumber; they live in world/item NBT.
- **Java 8 bytecode** via the GTNH convention (the boilerplate is already configured). Any class FML
  scans must be ≤ class file 52 — the same trap documented in CC's `addon.gradle.kts`.
- **Everything documented at runtime**: every method has `@ScriptCallable` metadata that feeds
  `getAdvancedMethodsData()` and `/fuzzip/docs`.
- **No per-file licence headers.** Provenance goes in `NOTICE`.

---

## 4. Phase 1 scope

Goal: a mod that boots on a dedicated server, registers a provider **and** a decorator, exposes one
trivial peripheral through the adapter engine, has unit tests and a game test, and has a `/fuzzip`
docs entry. No gameplay content.

### 4.1 Infrastructure (ROADMAP 1.1.2 – 1.1.5)

- JUnit 5 + Mockito in `src/test/java`; JaCoCo with a floor; `check` wired to both.
- A `gameTest` source set with a non-shipped `@Mod` that boots a real server, runs assertions and
  exits with `FUZZIPERIPHERALS_GAMETEST_OK` / `_FAILED`; plus a `-PsmokeTest` boot hook.
- CI: build+test, game test, server smoke.

**CC's own repo solved all of this already and is the reference implementation** — copy the *shape*,
not the code: `addon.gradle.kts` (JaCoCo against the downgraded classes, `verifyTestSuiteExecuted`,
`verifyCoverageReported`, the `gameTest` source set with `--release 8` and `verifyGameTestBytecode`,
`-PsmokeTest`), `src/gameTest/java/dan200/computercraft/gametest/*`, `docs/TEST_HARNESS.md`,
`.github/workflows/game-test.yml`. Adapt names; do not copy the CC-specific assertions.

### 4.2 Core framework (ROADMAP 1.2.1 – 1.2.10)

`bootstrap/ModuleRegistry` (phased, duplicate-safe), `Config`, the adapter engine
(`@ScriptCallable`, `@Arg`, `@Optionals`, `@ReturnType`, `@Env`, `@Asynchronous`, `@PeripheralTypeId`,
`@FeatureGroup` — keep OpenPeripheral's annotation names so MIT adapters port mechanically),
`MethodComposer`/`IndexedMethodMap`, `LuaTypeConverter`, `DocRegistry`, `/fuzziperipherals modules`.

### 4.3 The two CC entry points (the part this branch changed)

```java
// 1. Claims tiles we have adapters for, registered from preInit so it is ahead of CC's generic layer.
public final class FuzziPeripheralProvider implements IPeripheralProvider {
    @Override
    public IPeripheral getPeripheral(World world, int x, int y, int z, int side) {
        TileEntity tile = world.getTileEntity(x, y, z);
        if (tile == null) return null;
        List<IPeripheral> modules = AdapterRegistry.modulesFor(tile, side);   // empty if we have none
        if (modules.isEmpty()) return null;                                   // never claim an unadapted tile
        claimedTargets.add(tile);                                             // see the decorator below
        return GenericCombinedPeripheral.create(modules, tile);
    }
}

// 2. Extends a peripheral CC (or another mod) already resolved — the case a provider cannot reach.
public final class FuzziPeripheralDecorator implements IPeripheralDecorator {
    @Override
    public IPeripheral decorate(World world, int x, int y, int z, int side, IPeripheral base) {
        TileEntity tile = world.getTileEntity(x, y, z);
        if (tile == null || claimedTargets.contains(tile)) return base;        // ours already
        List<IPeripheral> modules = AdapterRegistry.modulesFor(tile, side);
        if (modules.isEmpty()) return base;                                    // nothing to add
        List<IPeripheral> all = new ArrayList<>(modules);
        all.add(base);                                                         // base last: see below
        return GenericCombinedPeripheral.create(all, tile);
    }
}
```

Rules that are not optional:

- **`GenericCombinedPeripheral.create` is the only wrapper.** A hand-written one will drop
  `IPeripheralTargeted.getTarget()` and break `pushItems`/`pushFluid` between peripherals with no
  error message.
- **Never claim a tile you have no adapter for.** `null` means "not mine"; CC then resolves it
  exactly as stock, which is what keeps the change safe for every other block on the server.
- **Module order decides the primary type and collision winner.** Put our specific module first for
  a machine (so `machine` is primary), or the base first when extending an existing type and we want
  it to stay `inventory`. Collisions are *rejected* by `create` — resolve them in the adapter engine
  (rename or drop), never by catching the exception.
- **Do not add main-thread work to `decorate`/`getPeripheral`.** They run per side per neighbour
  change. Adapter lookups must be a class-keyed map hit.
- **`getTarget()` must be the tile** — pass `tile`, not a holder.

### 4.4 Vertical slice (ROADMAP 1.3)

A `debug_peripheral` block whose adapter is registered through the engine, reachable three ways and
asserted in a game test:

1. placed next to a computer → our provider claims it, `peripheral.wrap("left").getSide()` works;
2. a `chest` with the debug adapter registered for `TileEntityChest` → the decorator merges the
   adapter onto CC's `inventory`, and both `size()` and the adapter method work;
3. the same chest with `peripheral.genericProviderLast=false` → still `inventory` only (documents the
   fallback; the decorator still adds the method).

---

## 5. Acceptance criteria

```
./gradlew build          # Spotless, Checkstyle, unit tests, coverage floor
./gradlew gameTestServer # boots, asserts, exits FUZZIPERIPHERALS_GAMETEST_OK
./gradlew runServer25 -PsmokeTest   # FUZZIPERIPHERALS_SMOKE_TEST_OK
```

- A dedicated server with **only** ComputerCraft + FuzziPeripherals boots with no errors.
- `/fuzziperipherals modules` lists the core module.
- Every registered peripheral has a `/fuzzip/docs` entry with args and return types.
- The game test covers the three cases in §4.4 plus: a non-adapted block still resolves to whatever
  CC said it was (a chest is `inventory` when no adapter is registered for it).
- No client class loads on a dedicated server.

---

## 6. Traps

- **Do not** touch `ILuaContext.pullEvent`/`yield` — they do not exist. Methods that wait return
  `MethodResult` (from `callMethodResult`), never `Thread.sleep`.
- **Do not** touch world or tile state off the main thread: `ILuaContext.executeMainThreadTask`
  returns a `MethodResult`; `issueMainThreadTask` is fire-and-forget.
- `IComputerAccess.getAttachmentName()` throws (`NotAttachedException`) once detached — track
  computers with `AttachedComputerSet`, never call it from `detach` or from an async callback.
- `equals` must be stable **and** must change when the visible method set changes:
  `Computer.setPeripheral` keeps the existing object while `equals` holds, and the method list is
  snapshotted at attach.
- A tile that implements `IInventory` and needs a custom type: claim it from our provider and merge
  `inventory`-preserving modules; do not rely on `IPeripheralTile` (CC internal).
- Do not add `find`/`count`/`sort`/`getTank` to CC — they live in our composite, on purpose.
- Keep the mod id, package and creative tab stable from the first commit.

---

## 7. Working agreement

- One concern per commit; the message says **why**, not what.
- Every new peripheral or adapter: an `@ScriptCallable` metadata entry, a `/fuzzip/docs` entry, a unit
  test for argument/return behaviour, and a game-test assertion if it touches the world.
- If a CC behaviour looks wrong or missing, **write it down in `CC-UPSTREAM.md`** rather than working
  around it silently with reflection. Reflection belongs in `CcCompat`, at the boundary, cached.
- Report back with: what landed, what the game test covers, and any CC-side gap you hit.
