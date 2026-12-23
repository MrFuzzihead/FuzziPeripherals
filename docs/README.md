# FuzziPeripherals — Planning Docs

This directory is the working design record for **FuzziPeripherals**, a Minecraft 1.7.10
Forge add-on for [ComputerCraft-Legacy](https://github.com/MrFuzzihead/Computercraft-Legacy).

The mod is intended to become the single "peripherals pack" for 1.7.10 ComputerCraft:
the useful parts of **CCTweaks-Legacy**, **OpenPeripheral (+ Addons + Integration)** and
**Peripherals++**, reworked into one coherent mod instead of five overlapping ones.

> **Status: implementation in progress; not release-ready.** The core engine, generic adapters,
> vanilla metadata, P0/P1/P2 content and the remaining OpenPeripheral-Integration modules are
> implemented. The release gate is now migration/overlap hardening plus explicit decisions on
> deferred P++/Addons features. See [FEATURE-MATRIX.md](FEATURE-MATRIX.md),
> [ROADMAP.md](ROADMAP.md) and [EXTERNAL-REFERENCES.md](EXTERNAL-REFERENCES.md). The mod remains a
> standalone ComputerCraft add-on, not a GTNH-dependent mod. The Option 3 neural interface
> release track is implemented through N5 on `feature/neural-interface-n5` (N1–N4 merged; N5
> release hardening; release/manual validation pending); see
> [NEURAL-INTERFACE-IMPLEMENTATION-PLAN.md](NEURAL-INTERFACE-IMPLEMENTATION-PLAN.md). The neural
> module track is implemented through K7 Remote Neural Links on `feature/neural-remote-links`
> (manual validation pending on computer 34); see
> [KINETIC-MODULES-IMPLEMENTATION-PLAN.md](KINETIC-MODULES-IMPLEMENTATION-PLAN.md).

## Read in this order

| Doc | What it answers |
|---|---|
| [PLAN.md](PLAN.md) | Vision, scope, architecture, constraints, licensing, locked decisions and open questions |
| [PHASE-1-BRIEF.md](PHASE-1-BRIEF.md) | Historical Phase 1 implementation brief |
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
| [EXTERNAL-REFERENCES.md](EXTERNAL-REFERENCES.md) | Plethora and AdvancedPeripherals coverage and deferred features |
| [PHASE-1-STATUS.md](PHASE-1-STATUS.md) | Historical Phase 1 snapshot |
| [PHASE-2-STATUS.md](PHASE-2-STATUS.md) | Historical Phase 2 snapshot |
| [reference/index.md](reference/index.md) | Generated Lua reference for native and add-on methods |
| [TESTING.md](TESTING.md) | Unit, game-test, smoke-test and self-test strategy |
| [STRETCH-GOALS.md](STRETCH-GOALS.md) | Post-release wishlist: cross-player neural access, multi-host/swarm leases and infection/swarm explorations |
| [MANUAL-TESTING.md](MANUAL-TESTING.md) | Living checklist for the current slice’s in-game/manual checks |
| [TERMINAL-GLASSES-ANALYSIS.md](TERMINAL-GLASSES-ANALYSIS.md) | Terminal glasses/keyboard/bridge scope, OPI compatibility, Plethora/AdvancedPeripherals comparison and phased design |
| [WEARABLES-SPIKE.md](WEARABLES-SPIKE.md) | Consolidated wearable/AR spike across Plethora, OPA, P++ and Advanced Peripherals, with options and recommendation |
| [GLASSES-IMPLEMENTATION-PLAN.md](GLASSES-IMPLEMENTATION-PLAN.md) | Canonical tracker for the OPA-first glasses implementation, keyboard/neural/nano decisions and phases |
| [NEURAL-INTERFACE-SPIKE.md](NEURAL-INTERFACE-SPIKE.md) | Source-level analysis and options for the Plethora-style neural interface and neural control track |
| [NEURAL-INTERFACE-IMPLEMENTATION-PLAN.md](NEURAL-INTERFACE-IMPLEMENTATION-PLAN.md) | Locked Option 3 v1 contract and N1–N5 implementation/validation record for the item-hosted neural interface computer, Brain bauble and glasses link |
| [KINETIC-AUGMENT-DELTA.md](KINETIC-AUGMENT-DELTA.md) | P++ nano-bot features that go beyond Plethora’s kinetic augment |
| [TTS-AI-ANALYSIS.md](TTS-AI-ANALYSIS.md) | P++ TTS/AI review, FuzziTTS assessment and recommended self-hosted direction |

## Status legend

| Mark | Meaning |
|---|---|
| ✅ | Done / shipped |
| 🚧 | In progress |
| ⏳ | Planned, not started |
| ⏸ | Deferred or not necessary for the initial release |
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

External optional dependency: **Postea** (`postea`, MIT) is the like-block/item migration path;
the optional compatibility module is implemented under `compat/postea/` for Postea 1.4.0. See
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
