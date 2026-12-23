# FuzziPeripherals

An all-in-one peripherals add-on for **ComputerCraft-Legacy** on Minecraft 1.7.10. It is a
standalone ComputerCraft mod that also works in GTNH.

FuzziPeripherals is the replacement track for the overlapping parts of
[CCTweaks-Legacy](https://github.com/MrFuzzihead/CCTweaks-Legacy),
[OpenPeripheral](https://github.com/MrFuzzihead/OpenPeripheral) (+ Addons and Integration) and
[Peripherals++](https://github.com/MrFuzzihead/PeripheralsPlusPlus):

- **Generic peripherals** for inventories, fluids, energy and machines, merged onto ComputerCraft's
  native peripherals through the provider and decorator. The proxy block is closed by design;
  CC's full-block wired modem supersedes it for remote access.
- **Specific peripherals** for sensors, environment state, player access/PIM, teleporters, the
  peripheral rack, pocket container, ME Bridge, Railcraft ticket machine and the item selector (nine ghost display slots with a GUI and click events).
- **Turtle and pocket upgrades** for tools, sensors, environment, shears, XP, feeding, gardening,
  dispensers, chunk loading, compass, sign reading, ridable mounts, motion detection and pocket peripheral aggregation.
- **Mod integrations** for AE2, IC2, Railcraft, Thaumcraft, Forestry, Binnie, BuildCraft,
  CoFH/Thermal Expansion/Thermal Dynamics, MFR, EnderStorage, Mystcraft, Tinkers' Mechworks and
  ComputerCraft item metadata.
- **In-game docs** (`/fuzzip/docs`), examples and a `/fuzziperipherals` diagnostic command.

> **Status: implementation in progress; not release-ready.** The core engine, generic adapters,
> vanilla metadata, P0/P1/P2 content and the remaining OpenPeripheral-Integration modules are
> implemented. The release gate is now migration/overlap hardening plus explicit decisions on
> deferred P++/Addons features. See [`docs/FEATURE-MATRIX.md`](docs/FEATURE-MATRIX.md),
> [`docs/ROADMAP.md`](docs/ROADMAP.md) and [`docs/EXTERNAL-REFERENCES.md`](docs/EXTERNAL-REFERENCES.md).

## Read the plan

| Doc | Contents |
|---|---|
| [docs/PLAN.md](docs/PLAN.md) | Vision, architecture, ComputerCraft constraints, licensing, decisions |
| [docs/SOURCE-INVENTORY.md](docs/SOURCE-INVENTORY.md) | What each of the five reference mods provides |
| [docs/FEATURE-MATRIX.md](docs/FEATURE-MATRIX.md) | Port / rework / merge / defer / drop for every feature |
| [docs/CONTENT-CATALOGUE.md](docs/CONTENT-CATALOGUE.md) | Target peripheral types, blocks, items, upgrade ids and Lua methods |
| [docs/GENERIC-PERIPHERALS.md](docs/GENERIC-PERIPHERALS.md) | Which generic peripherals belong in ComputerCraft vs this add-on |
| [docs/CC-UPSTREAM.md](docs/CC-UPSTREAM.md) | What to propose to ComputerCraft and what stays in the add-on |
| [docs/CONFIG.md](docs/CONFIG.md) | Proposed config categories, keys, ids and GUI rules |
| [docs/MIGRATION.md](docs/MIGRATION.md) | Postea-based world migration and old→new registry mapping |
| [docs/PERIPHERAL-RACK.md](docs/PERIPHERAL-RACK.md) | Clean peripheral rack design and lifecycle |
| [docs/INTEGRATIONS.md](docs/INTEGRATIONS.md) | Mod integration matrix |
| [docs/ROADMAP.md](docs/ROADMAP.md) | Phased milestones and acceptance criteria |
| [docs/TESTING.md](docs/TESTING.md) | Unit, game, smoke and in-world test strategy |
| [docs/EXTERNAL-REFERENCES.md](docs/EXTERNAL-REFERENCES.md) | Plethora and AdvancedPeripherals as behavioural references |
| [docs/PHASE-1-STATUS.md](docs/PHASE-1-STATUS.md) | Historical Phase 1 snapshot |
| [docs/PHASE-2-STATUS.md](docs/PHASE-2-STATUS.md) | Historical Phase 2 snapshot |
| [docs/reference/index.md](docs/reference/index.md) | Generated Lua reference: native and FuzziPeripherals methods |

## Requirements

| Dependency | Version |
|---|---|
| Minecraft | 1.7.10 |
| Minecraft Forge | 10.13.4.1614 |
| ComputerCraft-Legacy | `[3.5.0, )` |
| lwjgl3ify | Required by ComputerCraft 3.x at runtime (Java 17+) |
| Postea | Optional migration target; compatibility module implemented for Postea 1.4.0 |

## Building

The project uses the GTNH convention plugin. `./gradlew build` compiles, runs the unit tests, the
coverage floor and the format/checkstyle checks. The game layers are separate:

```bash
mkdir -p run/server && echo "eula=true" > run/server/eula.txt
./gradlew gameTestServer                  # FUZZIPERIPHERALS_GAMETEST_OK
./gradlew runServer25 -PsmokeTest         # FUZZIPERIPHERALS_SMOKE_TEST_OK
```

Run tasks use the modern JVM variants (`runClient25` / `runServer25`) because ComputerCraft 3.x
requires lwjgl3ify. The plain `runServer` task forwards to `runServer25` so the shared GTNH CI
workflow cannot boot a server without ComputerCraft on the classpath. `-PgameTest`/`-PsmokeTest` add the non-shipped game-test mod and enable the
debug block for the harness.

## License

MIT. Behaviour from the source mods is reimplemented as new code (pseudo-cleanroom); MIT code is
reference only unless explicitly noted. Peripherals++ is GPLv2 and is never copied. See
[docs/PLAN.md § Licensing](docs/PLAN.md#9-licensing) and [NOTICE](NOTICE).
