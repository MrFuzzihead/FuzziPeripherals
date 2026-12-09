# FuzziPeripherals — Planning Docs

This directory is the working design record for **FuzziPeripherals**, a Minecraft 1.7.10
Forge add-on for [ComputerCraft-Legacy](https://github.com/MrFuzzihead/Computercraft-Legacy).

The mod is intended to become the single "peripherals pack" for 1.7.10 ComputerCraft:
the useful parts of **CCTweaks-Legacy**, **OpenPeripheral (+ Addons + Integration)** and
**Peripherals++**, reworked into one coherent mod instead of four overlapping ones.

> **Status: Phase 2 in progress.** Phase 1 landed the provider, decorator, adapter engine and test
> harness. The current Phase 2 slice adds generic inventory/fluid/machine methods to existing
> peripherals with no new blocks or items. See [PHASE-1-STATUS.md](PHASE-1-STATUS.md) and
> [PHASE-2-STATUS.md](PHASE-2-STATUS.md). The mod remains a standalone ComputerCraft add-on, not a
> GTNH-dependent mod.

## Read in this order

| Doc | What it answers |
|---|---|
| [PLAN.md](PLAN.md) | Vision, scope, architecture, constraints, licensing, locked decisions and open questions |
| [PHASE-1-BRIEF.md](PHASE-1-BRIEF.md) | **Start here to implement phase 1**: what ComputerCraft now provides, the two entry points, scope, acceptance criteria, traps |
| [SOURCE-INVENTORY.md](SOURCE-INVENTORY.md) | What each of the five reference mods actually provides, feature by feature |
| [FEATURE-MATRIX.md](FEATURE-MATRIX.md) | Port / rework / merge / defer / drop decision for every feature |
| [CONTENT-CATALOGUE.md](CONTENT-CATALOGUE.md) | The target blocks, items, peripheral types, turtle upgrades, pocket upgrades and methods |
| [GENERIC-PERIPHERALS.md](GENERIC-PERIPHERALS.md) | Which generic peripherals belong in ComputerCraft vs this add-on |
| [CC-UPSTREAM.md](CC-UPSTREAM.md) | What to propose to ComputerCraft and what stays in the add-on |
| [CONFIG.md](CONFIG.md) | Proposed config categories, keys, ids and GUI rules |
| [MIGRATION.md](MIGRATION.md) | Postea-based world migration and old→new registry mapping |
| [INTEGRATIONS.md](INTEGRATIONS.md) | Mod integration matrix (AE2, IC2, Railcraft, Thaumcraft, Forestry, Binnie, BuildCraft, CoFH, …) |
| [ROADMAP.md](ROADMAP.md) | Phased milestones with checklists and acceptance criteria |
| [PERIPHERAL-RACK.md](PERIPHERAL-RACK.md) | Clean peripheral rack design and lifecycle |
| [PHASE-1-STATUS.md](PHASE-1-STATUS.md) | What Phase 1 landed, its test coverage and CC gaps |
| [PHASE-2-STATUS.md](PHASE-2-STATUS.md) | Current Phase 2 generic-adapter slice |
| [reference/index.md](reference/index.md) | Generated Lua reference for native and add-on methods |
| [TESTING.md](TESTING.md) | Unit, game-test, smoke-test and self-test strategy |
| [MANUAL-TESTING.md](MANUAL-TESTING.md) | Living checklist for the current slice’s in-game/manual checks |

## Status legend

| Mark | Meaning |
|---|---|
| ✅ | Done / shipped |
| 🚧 | In progress |
| ⏳ | Planned, not started |
| 🔬 | Spike / proof of concept needed first |
| ❌ | Deliberately not planned |
| ♻️ | Rework of an existing idea rather than a straight port |

## Source mods in this workspace

| Directory | Mod | License | Role |
|---|---|---|---|
| `../CCTweaks-Legacy` | CCTweaks (`cctweaks`) | MIT | Tool Host, computer upgrade, diagnostics, NEI docs |
| `../OpenPeripheral` | OpenPeripheralCore (`OpenPeripheralCore`, API `OpenPeripheralApi`) | MIT | Adapter engine, converters, metadata, docs |
| `../OpenPeripheral-Addons` | OpenPeripheral Addons (mod id `OpenPeripheral`!) | MIT | Sensor, selector, proxy, PIM, glasses, ticket machine |
| `../OpenPeripheral-Integration` | OpenPeripheral Integration (`OpenPeripheralIntegration`) | MIT | Adapters for ~15 mods |
| `../PeripheralsPlusPlus` | Peripherals++ (`PeripheralsPlusPlus`) | **GPLv2** | Large peripheral / turtle / pocket catalogue |

External optional dependency: **Postea** (`postea`, MIT) for like-block/item world migration; see
[MIGRATION.md](MIGRATION.md).

> **License policy:** FuzziPeripherals is MIT and pseudo-cleanroom. Behaviour from all source mods
> is reimplemented as new code; MIT code is reference only unless explicitly noted. Peripherals++
> is GPLv2 and is never copied. See [PLAN.md § Licensing](PLAN.md#9-licensing).

## Keeping this current

- Change a decision? Update [FEATURE-MATRIX.md](FEATURE-MATRIX.md) and the decision log in
  [PLAN.md](PLAN.md#12-decision-log).
- Add a peripheral? Add a row to [CONTENT-CATALOGUE.md](CONTENT-CATALOGUE.md) and a task to
  [ROADMAP.md](ROADMAP.md).
- Add an integration? Add a row to [INTEGRATIONS.md](INTEGRATIONS.md).
- Finish a milestone? Tick the checklist and record the test evidence in
  [TESTING.md](TESTING.md).
