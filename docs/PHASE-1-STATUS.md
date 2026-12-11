# Phase 1 status — foundation

> **Historical snapshot.** This records Phase 1 as it landed; use [ROADMAP.md](ROADMAP.md) and [FEATURE-MATRIX.md](FEATURE-MATRIX.md) for current status.

Branch: `feature/phase-1-foundation`. Target: ComputerCraft-Legacy **3.4.0**.

## What landed

| Area | Files / behaviour |
|---|---|
| Build harness | `addon.gradle.kts`: JUnit 5 platform, JaCoCo report + floor, `verifyTestSuiteExecuted`, `verifyCoverageReported`, `gameTest` source set, `verifyGameTestBytecode`, `-PsmokeTest` hook. |
| CI | `.github/workflows/game-test.yml` runs `gameTestServer` and `runServer25 -PsmokeTest` and greps the markers. |
| Bootstrap | `bootstrap/IModule`, `ModuleRegistry` (phased, duplicate-safe, `canLoad`), `Modules`, `CoreModule`. |
| Config | `Config` with `core.*` and `debug.*` categories, validation by type, debug system-property override for test runs. |
| Adapter API | `api/adapter` annotations and `IPeripheralAdapter`; `api/peripheral/PeripheralTypeId`; `api/architecture/FeatureGroup`; `api/FuzziPeripheralsAPI`. |
| Adapter engine | `AdapterRegistry` (class-keyed, superclass/interface resolution cache, duplicate source id guard), `MethodComposer`, `IndexedMethodMap`, `LuaMethod`, `AdapterPeripheral`, `LuaTypeConverter`. |
| Docs | `DocRegistry`, `getAdvancedMethodsData()` on every adapter peripheral, `/fuzzip/docs` mounted on attach, `/fuzziperipherals docs`. |
| ComputerCraft entry points | `FuzziPeripheralProvider` (pre-init, claims only adapted non-generic tiles), `FuzziPeripheralDecorator` (base-first merge), `CcCompat` single decorator probe. |
| Vertical slice | `debug_peripheral` block + tile + adapter (`getSide`, `getDebugValue`), creative tab, texture, lang key. |
| Command | `/fuzziperipherals modules|config|dump|docs`. |

## Tests

| Layer | Command | Result |
|---|---|---|
| Unit | `./gradlew test` | 32 tests (composer, registry, converter, docs, modules, main-thread helper, claimed targets) |
| Build | `./gradlew build` | Spotless, Checkstyle, unit tests, coverage floor, game-test compile + bytecode guard |
| Game | `./gradlew gameTestServer` | **34/34 checks**, exits `FUZZIPERIPHERALS_GAMETEST_OK` |
| Smoke | `./gradlew runServer25 -PsmokeTest` | exits `FUZZIPERIPHERALS_SMOKE_TEST_OK` |

### Game-test coverage

1. **Provider claim** — the debug block resolves to `debug_peripheral`; `getSide`, `getDebugValue`, docs (including the Lua-table shape of args and return types) and `getTarget()` are asserted.
2. **Decorator merge** — a chest with a game-test-only adapter stays `inventory`, keeps `size()`/`pushItems`, gains `getChestTag()`, reports both types and still forwards the chest tile.
3. **Fallback** — with `peripheral.genericProviderLast=false`, the same chest stays `inventory` and the decorator still adds the method.
4. **Unclaimed block** — a furnace with no adapter still resolves as native `inventory`.
5. **Real computer** — a ComputerCraft computer next to the debug block attaches it, exposes `getSide`, calls it, and shuts down cleanly.
6. **Command** — `/fuzziperipherals modules` runs on a live server.

## ComputerCraft gaps found

See [CC-UPSTREAM.md §11](CC-UPSTREAM.md#11-gaps-found-while-implementing-phase-1):

- `GenericCombinedPeripheral.create` reports only each module's primary `getType()`, not
  `getAdditionalTypes()`/`IMultiTypePeripheral` aliases.
- The normal peripheral method path still goes through `IPeripheral.callMethod`, not
  `callMethodResult`; the `Object[]{ MethodResult }` sentinel is what makes suspension work.

## Deliberate Phase 1 limits

- The provider does **not** claim `IInventory`/`IFluidHandler` tiles. They go to CC's native
  inventory/fluid module and the decorator extends them. Preserving a native module when claiming a
  machine is Phase 2 work.
- No access transformer, no mixins, no proxy block, no turtle/pocket upgrades.
- The `peripheral.genericProviderLast=false` assertion flips the live field after CC init; it
  documents the fallback behaviour rather than reloading the provider registration order.
