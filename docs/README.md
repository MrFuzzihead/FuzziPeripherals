# FuzziPeripherals — Documentation Index

This directory is the design, implementation and validation record for **FuzziPeripherals**, a
Minecraft 1.7.10 Forge add-on for
[ComputerCraft-Legacy](https://github.com/MrFuzzihead/Computercraft-Legacy).

The mod replaces the useful overlapping parts of **CCTweaks-Legacy**, **OpenPeripheral**
(+ Addons and Integration) and **Peripherals++** in one coherent standalone mod. It is not a
GTNH-dependent mod; GTNH is supported alongside vanilla ComputerCraft packs.

> **Status: release preparation complete; first release pending packaging/tagging.** Core
> engine, generic adapters, P0/P1/P2 content, integrations, terminal glasses, neural interface and
> neural control/remote links, item selector and optional Postea migration are implemented and
> validated. Automated validation runs through `./gradlew check`, `./gradlew gameTestServer` and
> `./gradlew runServer25 -PsmokeTest`, both with Postea 1.4.0 present and with `-PwithoutPostea`.
> Post-release explorations are in [STRETCH-GOALS.md](STRETCH-GOALS.md); deferred reference
> features are in [EXTERNAL-REFERENCES.md](EXTERNAL-REFERENCES.md).

## Read in this order

| Doc | What it answers |
|---|---|
| [../README.md](../README.md) | Quick overview, requirements, build and verification commands |
| [PLAN.md](PLAN.md) | Vision, scope, architecture, constraints, licensing and locked decisions |
| [FEATURE-MATRIX.md](FEATURE-MATRIX.md) | Port / rework / merge / defer / drop decision for every source feature |
| [CONTENT-CATALOGUE.md](CONTENT-CATALOGUE.md) | Shipped blocks, items, peripheral types, upgrade IDs and Lua methods |
| [CONFIG.md](CONFIG.md) | Shipped config categories, keys, defaults, ranges and GUI rules |
| [INTEGRATIONS.md](INTEGRATIONS.md) | Mod integration matrix (AE2, IC2, Railcraft, Thaumcraft, Forestry, Binnie, BuildCraft, CoFH, …) |
| [GENERIC-PERIPHERALS.md](GENERIC-PERIPHERALS.md) | Which generic peripherals belong in ComputerCraft vs this add-on |
| [CC-UPSTREAM.md](CC-UPSTREAM.md) | What ComputerCraft provides upstream and what stays in the add-on |
| [PERIPHERAL-RACK.md](PERIPHERAL-RACK.md) | Peripheral rack storage, lifecycle, Lua API and config |
| [MIGRATION.md](MIGRATION.md) | Optional Postea-based world migration, safety contract and legacy→new mapping |
| [EXTERNAL-REFERENCES.md](EXTERNAL-REFERENCES.md) | Plethora/AdvancedPeripherals reference coverage and deferred features |
| [TESTING.md](TESTING.md) | Unit, game-test, smoke-test, self-test and Postea coverage strategy |
| [MANUAL-TESTING.md](MANUAL-TESTING.md) | In-game validation procedures and recorded client/server checks |
| [ROADMAP.md](ROADMAP.md) | Phased milestones, implementation status and release gate |
| [STRETCH-GOALS.md](STRETCH-GOALS.md) | Post-release wishlist: cross-player neural access, swarm leases and bounded nodes |
| [GLASSES-IMPLEMENTATION-PLAN.md](GLASSES-IMPLEMENTATION-PLAN.md) | Terminal glasses implementation tracker (W0–W5c, W3b, W4a/W4b) |
| [TERMINAL-GLASSES-ANALYSIS.md](TERMINAL-GLASSES-ANALYSIS.md) | Terminal glasses/keyboard/host design reference |
| [WEARABLES-SPIKE.md](WEARABLES-SPIKE.md) | Consolidated wearable/AR comparison across Plethora, OPA, P++ and Advanced Peripherals |
| [NEURAL-INTERFACE-IMPLEMENTATION-PLAN.md](NEURAL-INTERFACE-IMPLEMENTATION-PLAN.md) | Locked Option 3 neural interface contract and N1–N5 record |
| [KINETIC-MODULES-IMPLEMENTATION-PLAN.md](KINETIC-MODULES-IMPLEMENTATION-PLAN.md) | Neural module seam (K0) and Neural Control/Remote Links (K1–K7) record; K6 hard-deferred |
| [NEURAL-INTERFACE-SPIKE.md](NEURAL-INTERFACE-SPIKE.md) | Historical source-level neural interface analysis and option selection |
| [KINETIC-AUGMENT-DELTA.md](KINETIC-AUGMENT-DELTA.md) | P++ nano-bot/kinetic feature comparison and design boundaries |
| [TTS-AI-ANALYSIS.md](TTS-AI-ANALYSIS.md) | P++ TTS/AI review and the native-CC/FuzziTTS + optional local-AI direction |
| [PHASE-1-BRIEF.md](PHASE-1-BRIEF.md) | Historical Phase 1 implementation brief |
| [PHASE-1-STATUS.md](PHASE-1-STATUS.md) | Historical Phase 1 snapshot |
| [PHASE-2-STATUS.md](PHASE-2-STATUS.md) | Historical Phase 2 snapshot |
| [SOURCE-INVENTORY.md](SOURCE-INVENTORY.md) | Reference inventory of what each of the five source mods provides |
| [reference/index.md](reference/index.md) | Generated Lua reference: native and FuzziPeripherals methods |

## Status legend

| Mark | Meaning |
|---|---|
| ✅ | Implemented and validated |
| 🚧 | In progress |
| ⏳ | Planned, not started |
| ⏸ | Deferred / not necessary for the initial release |
| 🔬 | Spike / proof of concept needed first |
| ❌ | Deliberately not planned |
| ♻️ | Rework of an existing idea rather than a straight port |

## Source mods in this workspace

| Directory | Mod | License | Role |
|---|---|---|---|
| `../CCTweaks-Legacy` | CCTweaks (`cctweaks`) | MIT | Tool Host, computer upgrade, diagnostics, NEI docs |
| `../OpenPeripheral` | OpenPeripheralCore (`OpenPeripheralCore`, API `OpenPeripheralApi`) | MIT | Adapter engine, converters, metadata, docs |
| `../OpenPeripheral-Addons` | OpenPeripheral Addons (mod id `OpenPeripheral`) | MIT | Sensor, selector, proxy, PIM, glasses, ticket machine |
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
- Change config? Update [CONFIG.md](CONFIG.md) from `Config.java`.
- Change tests or validation evidence? Update [TESTING.md](TESTING.md) and
  [MANUAL-TESTING.md](MANUAL-TESTING.md).
