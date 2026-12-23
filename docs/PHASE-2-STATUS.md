# Phase 2 status — generic composition

> **Historical snapshot.** This records the Phase 2 slice; use [ROADMAP.md](ROADMAP.md) and [FEATURE-MATRIX.md](FEATURE-MATRIX.md) for current status.

Branch: `feature/phase-2-foundation`. Target: ComputerCraft-Legacy **3.5.0**.

**Status:** Phase 2 implementation is complete. CoFH/IC2 in-game validation is tracked in
[MANUAL-TESTING.md](MANUAL-TESTING.md).

This records the Phase 2 generic-composition work. It deliberately adds **no blocks and no items**: it proves that generic adapters can extend ComputerCraft's native peripherals and vanilla tiles without replacing their type or method surface.

## What landed

| Area | Behaviour |
|---|---|
| Access transformer | `META-INF/fuzziperipherals_at.cfg` exposes `ItemInWorldManager.durabilityRemainingOnBlock` for the Phase 2 Tool Host. `accessTransformersFile` is set. |
| `GenericModule` | New bootstrap module, enabled by `generic.enabled` and `core.adapters`. |
| Generic inventory adapter | Adds `find`, `count`, `sort`, `transfer`, `getItemMeta` and `getInventoryName` to any `IInventory` peripheral. CC's `size`/`list`/`getItemDetail`/`getItemLimit`/`pushItems`/`pullItems` remain untouched. |
| Generic fluid adapter | Adds `getTank`, `getTanks`, `compareTank`, `fillTank` and `drainTank` to any `IFluidHandler` peripheral. CC's `tanks`/`pushFluid`/`pullFluid` remain untouched. |
| Generic machine adapter | Adds `isRunning`, `getProgress`, `getProgressTime`, `getMachineClass` and `getMachineType` for vanilla furnaces and brewing stands. |
| Generic energy adapters | Optional CoFH RF extras: side-aware `getEnergyStored`/`getMaxEnergyStored`, plus `getEnergyPerTick`/`getMaxEnergyPerTick` when `IEnergyInfo` is present. Optional IC2 EU extras: storage (`getEUCapacity`/`getEUStored`/`getEUOutputPerTick`), sink demand/tier, source offer/tier and conductor loss/breakdown. CC native `energy_storage` remains the base where it exists. |
| Multi-type merge workaround | `AdapterRegistry` adds method-less modules for extra adapter types, because CC's `GenericCombinedPeripheral` only reports each module's primary type (CC-UPSTREAM §11.1). |
| Resolution order | Adapter lookup now collects the exact class, the superclass chain and interfaces, de-duplicated by source id. Furnace and brewing stand are claimed with CC's native `InventoryPeripheral` first, then the machine and generic inventory adapters. |
| Config | `generic.enabled`, `generic.inventory`, `generic.fluid`, `generic.machine`, `generic.energy`. |
| Tests | Unit tests for inventory/fluid/furnace/CoFH/IC2 adapters and exact+interface resolution; game tests for a decorated chest, a furnace with generic inventory/machine methods, the sensor block and a real turtle tile with the sensor upgrade. A real Lua startup script calls `peripheral.wrap`, furnace async methods and sensor scans through Cobalt. A second real turtle Lua run exercises the Tool Manipulator peripheral, `use(32)` coroutine wait, food consumption, `canSwing`, repeated `swing` and `/fuzzip`. The sensor now also has all-entity `sense()`, entity lookup by name/UUID, player range/cubic queries, position lookup, closest/line-of-sight helpers, legacy `playerSensor` aliases, event tracking and redstone output. Tests also cover item entities, blocked line of sight, range clamping/storm range/NBT, turtle range persistence, environment weather/time/moon/dimension aliases, the full computer-upgrade state/recipe matrix, and Tool Host/Manipulator digging, drops, protection, attack, buckets, target probes and recipes. The environment sensor block and id-410 turtle upgrade are also landed, along with the computer_upgrade item and its computer/turtle/pocket recipes, including CC:Tweaked-style direct gold recipes. |
| Reference docs | `docs/reference/` is generated from `@ScriptCallable`/`@Arg` metadata. `./gradlew verifyDocs` is part of `check`; native ComputerCraft surfaces live in `NativeSurfaces`. `/fuzzip` mounts the runtime `docs` and `multiperipheral` helpers; the real Lua test exercises both. |

## What the game test now covers

- Decorated chest: native `inventory` primary type, `size`/`pushItems` preserved, generic `find`/`count`/`sort`/`getInventoryName` added.
- Furnace: native `inventory` primary type, generic `find` added, `machine` type reported, `isRunning`/`getProgress`/`getProgressTime`/`getMachineType` callable, generic inventory type still discoverable.
- Brewing stand: claimed with the same native inventory module; `getBrewTime`, `getProgress`, `getProgressTime`, `getMachineClass` and `getMachineType` are callable.
- Sensor events: two real computers sharing one sensor both receive `entity_enter` and `entity_leave` for the same spawned mob.
- Existing Phase 1 provider/decorator/debug-computer checks remain green.

## Test results

| Command | Result |
|---|---|
| `./gradlew test` | 107 unit tests |
| `./gradlew build` | Spotless, Checkstyle, unit tests, coverage floor, generated-docs check, game-test compile/bytecode guard |
| `./gradlew gameTestServer` | **448/448 checks**, `FUZZIPERIPHERALS_GAMETEST_OK` |
| `./gradlew runServer25 -PsmokeTest` | `FUZZIPERIPHERALS_SMOKE_TEST_OK` |

## Deliberate limits of this slice

- No `peripheral_proxy` block: closed by design. The provider/decorator covers local composition and CC's full-block wired modem supersedes it for remote access.
- Sensor block/adapter and turtle upgrade landed; entity/player events, redstone, aliases, closest/line-of-sight and real `TileTurtle` checks are covered. Enter/leave events and name filtering are unit-tested, and the game test now drives enter/leave through two real computers sharing one sensor.
- Tool Host/Manipulator landed with selected-item fake player, buckets, protection, policy and target probes.
- Energy extras are optional and compile-time CoFH/IC2 only; they are not yet validated in a CoFH/Thermal Expansion or IC2 client/server session.
- The provider still skips `IInventory`/`IFluidHandler`; native tiles are decorated rather than claimed.
- `fillTank`/`drainTank` validate the tank index but use `IFluidHandler`'s normal side-based transfer, because the interface has no per-tank fill/drain operation.
- The access transformer is present for the next slice; no Tool Host code uses it yet.

## Next non-item work

- Phase 2 implementation is closed: the proxy is closed by design, and the docs/multiperipheral, selftest, brewing/provider-claim, energy-adapter and two-computer sensor-event slices are landed. Remaining closure work is the manual energy checklist.
- IC2 machine progress, reactor, crop, heat and kinetic adapters were not part of this snapshot and were subsequently implemented and validated (see ROADMAP Phase 4).
- Optional machine and energy integrations beyond CoFH/IC2.
- Additional machine targets: optional mod integrations after the energy adapter.
