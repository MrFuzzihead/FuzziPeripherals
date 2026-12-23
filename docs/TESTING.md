# Testing Strategy

FuzziPeripherals has four automated layers plus the recorded in-game validation record. Each layer
targets a different class of failure and all release checks pass with optional Postea 1.4.0 present
and with `-PwithoutPostea`.

| Layer | Runs on | Catches |
|---|---|---|
| **Unit** | Plain JVM, JUnit Jupiter 5.8.2 + Mockito 4.8.0 | Adapter metadata, argument conversion, config, NBT, registries, docs, geometry, codecs |
| **Game test** | Real dedicated server + real ComputerCraft computers/turtles/mobs | Registration, provider/decorator, worlds, GUI containers, upgrades, integrations, neural/glasses host lifecycles, Postea registrations/transformers |
| **Smoke** | Real dedicated server | Clean FML load, mod dependency ordering, optional module skips, AT wiring, clean shutdown marker |
| **In-world self-test** | Live server via `/fuzziperipherals selftest` | Scratch-area block features, upgrades, recipes, integration modules; restores the scratch area |

Recorded client/in-game checks (theme rendering, glasses overlays, item selector orientation,
keyboard capture, etc.) are kept in [MANUAL-TESTING.md](MANUAL-TESTING.md).

---

## 1. Commands and baseline

```bash
./gradlew check                       # compile, unit tests, coverage, style, docs verification, game-test compilation
./gradlew gameTestServer              # real dedicated server game checks; marker FUZZIPERIPHERALS_GAMETEST_OK
./gradlew runServer25 -PsmokeTest     # clean dedicated boot/shutdown; marker FUZZIPERIPHERALS_SMOKE_TEST_OK
./gradlew check -PwithoutPostea
./gradlew gameTestServer -PwithoutPostea
./gradlew runServer25 -PsmokeTest -PwithoutPostea
./gradlew generateDocs                # regenerate docs/reference from adapter metadata
./gradlew verifyDocs                  # fail if docs/reference drifted
```

Release baseline: **1,869 unit tests** (`./gradlew check`), **2,746/2,746 game checks** with Postea
1.4.0 present and **2,535/2,535** with `-PwithoutPostea`, and `FUZZIPERIPHERALS_SMOKE_TEST_OK` in
both smoke runs. `check` also runs `verifyTestSuiteExecuted`, coverage regression guards,
`verifyGameTestBytecode` (game-test classes must be Java 8 bytecode) and `verifyDocs`.

### 1.1 Tool chain and traps

- Unit tests use JUnit Jupiter 5.8.2 and Mockito 4.8.0 (`mockito-core` / `mockito-junit-jupiter`).
  Tests live in `src/test/java/com/mrfuzzihead/fuzziperipherals/**`.
- The game-test source set compiles with `--release 8`; FML 1.7.10's ASM 5.0.3 silently ignores
  newer class files, so `verifyGameTestBytecode` fails the build if any game-test class is newer
  than Java 8.
- `net.minecraft.init.Items` / `Blocks` are not bootstrapped in a plain JUnit JVM. Construct items
  directly (`new Item()`, `new ItemFood(...)`, `new ItemBow()`) or assert constructor-set fields.
- `World.isRemote` is a field, not a method; stub it by assignment.
- Mockito forbids nested stubbing; build/stub helper mocks before passing them to `when(...)`.
- `GuiScreen` static initialization needs LWJGL. Test config GUI wiring by class literals/reflection
  rather than constructing screens.
- Cobalt/Lua tests need CC's Lua compiler; skip cleanly if CC is absent.

### 1.2 Coverage guard

`jacocoTestCoverageVerification` enforces a **regression floor** of 20% line / 10% branch coverage.
That is intentionally low because large registry/metadata classes inflate the denominator; the
release gate is the test count plus the focused unit/game coverage described below, not the floor.
`verifyCoverageReported` fails if JaCoCo produces missing or zero-covered execution data.

---

## 2. Unit coverage by area

| Area | Representative coverage |
|---|---|
| Adapter engine and API | Annotation scanning, inheritance, overrides, aliases, method composition/collisions, stable order, `MethodResult` suspension, properties/callbacks, `@ScriptObject`, OPCore property/object/script types, feature groups, blacklist (config/IMC/marker) |
| Converters and metadata | Every supported argument/return type, nullable handling, recursion guard, 1-based Index; item/entity metadata providers and vanilla fields; NEI help resource/lang mapping |
| Generic adapters | Inventory, fluid, energy, machine, note block, vanilla block adapters; decorator composition, target forwarding, identity/equality; provider claim rules |
| Content | Sensor ranges/events/scans/metadata, environment sensor, player interface/PIM, teleporter/linker/upgrade, ticket machine, ME Bridge, peripheral rack, pocket container/motion detector, turtle upgrades (shears/XP/feeder/gardener/dispenser/chunk loader/compass/sign reader/ridable), computer upgrade/tool host/manipulator |
| Item selector | `BlockItemSelectorTest`, `SelectorOrientationTest`, `SelectorLayoutTest`, `TileItemSelectorTest`, `ItemSelectorAdapterTest`, `ContainerItemSelectorTest`, `TileItemSelectorRendererTest`, `SelectorResourceTest`, `ItemSelectorConfigTest`, `ItemSelectorModuleTest`: 12-direction metadata order, basis/yaw/pitch/hit tests, grid sizing, ghost slots/NBT legacy `slotN`+canonical `StackN`, six Lua methods/boolean returns/input schemas, GUI clicks/shift/creative clone, full-brightness TESR, recipe/resource gating |
| Glasses | Object/surface model and caps; snapshot codecs v1-v4; widgets/buttons/text fields/focus/input/clipboard; groups/frames/relative coords; world-space interpolation/range/fade/planner; host binding fixed Computer/Pocket/Turtle, Copy/drop/destroy/off lifecycle, duplicate takeover; Backhand main/offhand; UI atlas/geometry/state/theme; client state/router |
| Neural interface and modules | N1–N5 host identity/claim/duplicate/terminal/glasses bindings/events/selftest/cleanup; K0 module ID/allow-deny/NBT schema/bounded data/stale handles; K1/K2 physical module items, Neural Module Bay GUI/atomic slot install/NBT, Peripheral Bay `list`/`wrap`/stale wrappers; K3 mob slots/claim/eject/death/head render/connector/GUI 53/advanced actions/runtime restoration; K4 default interactions/gates; K5a digging/mob use; K5b 54-method surface, queries/movement/combat/vitals/capabilities/extensions; K7 `neural_link` storage/pairing/state/action codecs/client state/keybind and debug-connector gate |
| Config | Defaults, registered categories/keys, ranges, round-trip values, module gates, `reloadFromDisk`, config GUI presence; no previously published key schema to migrate |
| Docs and resources | Generated docs shape, args/returns, `verifyDocs` coverage, example packaging/load checks, textures/lang/recipe resources |
| Postea compatibility | `LegacyMappingTableTest`, `LegacyNbtTest`, `LegacyNbtCoverageTest`, `LegacyRuntimeContextTest`, `LegacyUpgradeIdsTest`, `LegacyUpgradeNbtTest`, `LegacyUpgradeTransformerPosteaTest`, `PosteaCompatModuleTest`, `PosteaCompatReportTest`, `PosteaMigrationConfigTest`, `PosteaTargetHelpersTest`: every mapping row, meta/NBT conversion, malformed/unresolved preservation, all-or-nothing payloads, source/target/config gates, upgrade ID collision/stamp/idempotence, real Postea versioned transformer execution and absent-Postea isolation |

---

## 3. Real-server game tests

`src/gameTest/java` runs on a real dedicated server with real ComputerCraft. Checks log per-feature
results and end with `FUZZIPERIPHERALS_GAMETEST_OK` (failure writes
`FUZZIPERIPHERALS_GAMETEST_FAILED` and exits non-zero).

| Area | Game-test coverage |
|---|---|
| Core and registration | Every block/item registration, creative tab/recipes, provider/decorator composition, wired-modem remote access, docs mount/examples, `/fuzziperipherals` command, selftest scratch-area checks |
| Sensor/environment/PIM | Real computer Lua calls, events from two computers sharing a sensor, environment values, player interface permission card and local/remote access |
| Tool/manipulator | Real turtle Lua calls for dig/use/swing/inspect, bucket and drop behavior, protection denial, food/portal-gun paths |
| Item selector | Placement/rotation on surfaces, tile registration, all six methods, world hit tests/clicks, `slot_click` two-arg event, legacy/canonical NBT, container routing, no display drops, recipe gating |
| Teleporter/rack/pocket | Real teleports/fuel/cooldown/safe arrival, rack modules/GUI/NBT/wrappers, pocket container install/wrap, motion detector events |
| Integrations | Per-mod checks for AE2, IC2, Railcraft, Thaumcraft, Forestry, Binnie, BuildCraft, CoFH/TE/TD, MFR, EnderStorage, Mystcraft, Tinkers' Mechworks, Baubles, plus integration matrix load/skip verification |
| Glasses | Real fixed/Pocket/Turtle hosts, surfaces/widgets/world objects/capture/input, lifecycle/copy/reload cleanup, Backhand and no-Backhand paths |
| Neural interface | Real NeuralComputer startup/terminal/bindings/HUD/events/selftest/server-stop cleanup; Baubles/no-Baubles and Backhand/no-Backhand environments |
| Neural modules/control | Physical items/bay/listing/stale handles, mob host lifecycle/claim/rendering/connector GUI 53, all 54 methods and opt-out gates, world interaction/digging/mob use, restoration/cleanup, Remote Neural Links GUI 54/pairing/remote terminal auth/invalidation |
| Postea **present** | `PosteaMigrationChecks` verifies module state, registration counts (12 block / 21 item / 14 turtle / 2 pocket), every block-row tile transformer and item handler through real Postea registries, selector/ticket/PIM/rack/teleporter/ME payloads and placement snapshots, versioned upgrade transformer (string/numeric/custom data, newer-version failure), and source/config gating. `PosteaHandlerChecks` executes all registered handlers and checks preserve/reject edges. |
| Postea **absent** (`-PwithoutPostea`) | Same suite asserts the optional module is inactive, zero mappings are registered and worlds/server boot cleanly without Postea classes; unit checks confirm no Postea reference escapes `compat/postea`/`PosteaCompatModule`. |

---

## 4. Smoke and in-world selftest

- `./gradlew runServer25 -PsmokeTest` boots a real dedicated server, confirms mod load and optional
  module skips, and prints `FUZZIPERIPHERALS_SMOKE_TEST_OK` after a clean shutdown.
- The game-test/smoke harness injects `-Dfuzziperipherals.debug=true` to enable the non-shipped debug
  block and debug fixtures without changing normal config defaults.
- `/fuzziperipherals selftest` creates/restores a scratch area and checks core peripheral
  registration, sensor, tool manipulator, buckets, computer upgrade, turtle upgrades, teleporter,
  docs, integration modules, neural items/recipes/examples and model/registry consistency.
  Output is one `FUZZIPERIPHERALS-SELFTEST PASS|FAIL <name>` per check plus
  `RESULT n passed, m failed`; any `FAIL` fails the smoke command.

---

## 5. Postea migration test detail

Postea 1.4.0 is optional (`compileOnly` + `devOnlyNonPublishable`; excluded by `-PwithoutPostea`).
The automated layers cover:

- **Mappings and NBT:** every matrix row in [MIGRATION.md](MIGRATION.md), named/numeric/extended
  legacy stacks, selector `StackN`, ticket machine, player interface, teleporter T1/T2, ME Bridge,
  bare tiles, rack modules/cards, malformed/unresolved preservation, T2/repeater/container item
  payloads, selector count normalization, side preservation.
- **Upgrade IDs:** every audited turtle/pocket ID, target/live collision skips, source-loaded skips,
  unknown/CC-builtin preservation, pocket container list rename/dedup, stamp/idempotence and
  newer-version atomic failure.
- **Runtime registry path:** `PosteaMigrationChecks` + `PosteaHandlerChecks` run against real Postea
  registries in the real game server. With `-PwithoutPostea` the module/registrations remain inactive
  and no Postea class is loaded outside the isolated optional paths.

---

## 6. CI and release gate

`.github/workflows/game-test.yml` runs on PR/push/manual dispatch:

- **game-test:** Java 25, `./gradlew gameTestServer --stacktrace`, marker check and log artifact.
- **server-smoke:** Java 25, `./gradlew runServer25 -PsmokeTest --stacktrace`, marker check and log
  artifact.

`.github/workflows/build-and-test.yml` delegates unit/build checks to the shared GTNH workflow.
`.github/workflows/wiki.yml` mirrors `docs/reference/*.md` into the GitHub wiki when `WIKI_TOKEN`
is configured and `docs/reference/**` changes on `main`. `./gradlew check` verifies committed docs
before merging.

Release gate (all satisfied for the first release):

1. `./gradlew check` and `./gradlew gameTestServer` pass with Postea present and absent.
2. `./gradlew runServer25 -PsmokeTest` passes with Postea present and absent.
3. Generated docs verify clean and bundled examples are listed/loadable.
4. All five source mods' shipped features are implemented, explicitly dropped, or documented as
   not needed for the first release in [FEATURE-MATRIX.md](FEATURE-MATRIX.md).
5. Optional migration is gated and preserves unconvertible data.
6. Dedicated-server CI and manual client/feature validation records are complete.
