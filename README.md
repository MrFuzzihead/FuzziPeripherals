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
- **Specific peripherals and items** for sensors, environment state, player access/PIM, the
  teleporter, the peripheral rack, the ME Bridge, the Railcraft ticket machine, the item selector
  (nine ghost display slots with a GUI and click events), terminal glasses, the wireless keyboard,
  the neural interface/computer and its Neural Control Chip, Peripheral Bay and Neural Link
  modules, and the debug and metadata adapters.
- **Turtle and pocket upgrades** for tools, sensors, environment, shears, XP, feeding, gardening,
  dispensers, chunk loading, compass, sign reading, ridable mounts, motion detection and pocket
  peripheral aggregation.
- **Mod integrations** for AE2, IC2, Railcraft, Thaumcraft, Forestry, Binnie, BuildCraft,
  CoFH/Thermal Expansion/Thermal Dynamics, MFR, EnderStorage, Mystcraft, Tinkers' Mechworks and
  ComputerCraft item metadata.
- **World migration** through an optional **Postea 1.4.0** module that maps retired legacy
  blocks, tile entities, items and turtle/pocket upgrade IDs while preserving unmappable data.
- **In-game docs** (`/fuzzip/docs`), 31 bundled Lua examples and the `/fuzziperipherals`
  diagnostic command.

> **Status: release preparation complete; first release pending packaging/tagging.** All planned
> feature tracks are implemented and validated: the core engine, generic adapters, vanilla
> metadata, P0/P1/P2 content, mod integrations, terminal glasses, neural interface/control/remote
> links, item selector and optional Postea migration. Deliberately deferred post-release work is
> recorded in [`docs/STRETCH-GOALS.md`](docs/STRETCH-GOALS.md) and
> [`docs/EXTERNAL-REFERENCES.md`](docs/EXTERNAL-REFERENCES.md).

## Documentation

| Doc | Contents |
|---|---|
| [docs/README.md](docs/README.md) | Complete documentation index and status legend |
| [docs/PLAN.md](docs/PLAN.md) | Vision, architecture, constraints, licensing and decisions |
| [docs/FEATURE-MATRIX.md](docs/FEATURE-MATRIX.md) | Port / rework / merge / defer / drop for every feature |
| [docs/CONTENT-CATALOGUE.md](docs/CONTENT-CATALOGUE.md) | Shipped blocks, items, peripheral types, upgrade IDs and Lua methods |
| [docs/CONFIG.md](docs/CONFIG.md) | Shipped config categories, keys, defaults, ranges and GUI rules |
| [docs/TESTING.md](docs/TESTING.md) | Unit, game-test, smoke-test and self-test coverage |
| [docs/MANUAL-TESTING.md](docs/MANUAL-TESTING.md) | In-game validation procedures and recorded client/server checks |
| [docs/MIGRATION.md](docs/MIGRATION.md) | Postea-based world migration and legacy→new registry mapping |
| [docs/EXTERNAL-REFERENCES.md](docs/EXTERNAL-REFERENCES.md) | Plethora/AdvancedPeripherals reference coverage and deferred features |
| [docs/reference/index.md](docs/reference/index.md) | Generated Lua API reference |

## Requirements

| Dependency | Version |
|---|---|
| Minecraft | 1.7.10 |
| Minecraft Forge | 10.13.4.1614 |
| ComputerCraft-Legacy | `[3.5.0, )` (built against 3.7.0) |
| lwjgl3ify | Required by ComputerCraft 3.x at runtime (Java 17+) |
| Postea | Optional migration integration; tested against Postea 1.4.0 |

## Building and verification

The project uses the GTNH convention plugin. `./gradlew build` compiles, runs the unit tests,
the coverage regression guard, format/checkstyle checks and docs verification. The game layers are
separate:

```bash
mkdir -p run/server && echo "eula=true" > run/server/eula.txt
./gradlew check                            # unit tests, coverage, style and verifyDocs
./gradlew gameTestServer                   # FUZZIPERIPHERALS_GAMETEST_OK
./gradlew runServer25 -PsmokeTest          # FUZZIPERIPHERALS_SMOKE_TEST_OK
```

Postea is optional on the development classpath; verify both presence and absence:

```bash
./gradlew check -PwithoutPostea
./gradlew gameTestServer -PwithoutPostea
./gradlew runServer25 -PsmokeTest -PwithoutPostea
```

`./gradlew generateDocs` regenerates `docs/reference/`. `./gradlew verifyDocs` fails if the
committed reference pages drift from the adapter metadata. Run tasks use the modern JVM variants
(`runClient25` / `runServer25`) because ComputerCraft 3.x requires lwjgl3ify. The plain
`runServer` task forwards to `runServer25` so the shared GTNH CI workflow cannot boot a server
without ComputerCraft on the classpath. `-PgameTest`/`-PsmokeTest` add the non-shipped game-test
mod and enable the debug block for the harness.

## License

MIT. Behaviour from the source mods is reimplemented as new code (pseudo-cleanroom); MIT code is
reference only unless explicitly noted. Peripherals++ is GPLv2 and is never copied. See
[docs/PLAN.md § Licensing](docs/PLAN.md#9-licensing) and [NOTICE](NOTICE).
