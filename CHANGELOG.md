# Changelog

All notable changes to FuzziPeripherals are documented in this file.

## 1.0.0 — First release

The first release replaces the overlapping feature surface of CCTweaks-Legacy, OpenPeripheral
(Core/Addons/Integration) and Peripherals++ with one standalone ComputerCraft-Legacy 3.5+ add-on.

### Core and API
- Annotation-driven adapter engine with OpenPeripheral-compatible annotations, method composition,
  aliases, multi-return unpacking, properties, callback properties and `@ScriptObject` support.
- ComputerCraft provider/decorator integration preserving native `inventory`, `fluid_storage` and
  `energy_storage` behavior, with `IMultiTypePeripheral` legacy aliases.
- Generic inventory, fluid, energy, machine and vanilla-block adapters; item/entity metadata
  registries with OPCore-compatible keys.
- Generated Lua reference and in-game `/fuzzip/docs` documentation, `/fuzzip/multiperipheral`,
  bundled examples, `/fuzziperipherals` diagnostic commands, config GUI and world self-test.

### Content
- Sensor block/turtle upgrade with entity/player/block scanning, events and metadata.
- Environment sensor block/turtle upgrade.
- Item selector with 12-direction placement, nine ghost slots, GUI, custom renderer/TESR, full item
  metadata and two-argument `slot_click` events.
- Player interface/PIM with permission cards, remote equipment/ender/Baubles scopes and local events.
- Teleporter anchor, warp linker and capacity upgrade.
- Peripheral rack with explicit module registration, bounded slots, `list`/`wrap` and NBT storage.
- Pocket peripheral container and motion-detector upgrades.
- Railcraft Ticket Machine and AE2 ME Bridge with storage, crafting, energy, cell and CPU access.
- Turtle upgrades: Tool Host, Tool Manipulator, Sensor, Environment Sensor, Shears, XP, Feeder,
  Gardener, Dispenser, Chunk Loader, Compass, Sign Reader and Ridable.

### Wearables and neural control
- Terminal Glasses with Wireless Keyboard capture, fixed Computer/Pocket/Turtle hosts, 2D surfaces,
  passive HUD messages, interactive widgets/editing, hierarchy/relative coordinates, world-space
  rendering with interpolation/range/fade and chooser-friendly UI theming.
- Item-hosted Neural Interface computer and Brain bauble with owner-only terminal, glasses link/HUD
  and `neural` Lua API.
- Neural module framework and physical module items: Neural Control Chip, Peripheral Bay and
  Neural Link Module; owner-only Neural Module Bay and Neural Links screens.
- Neural Control module with 54 fixed methods across player and mob hosts, bounded action budgets,
  capability/protection/range checks, runtime-state restoration and opt-out action gates.
- Owner-only Remote Neural Links for paired mob-host terminal access.

### Mod integrations
- Integrations for Applied Energistics 2, IndustrialCraft 2, Railcraft, Thaumcraft, Forestry,
  Binnie, BuildCraft, CoFH, Thermal Expansion, Thermal Dynamics, MineFactory Reloaded,
  EnderStorage, Mystcraft v2, Tinkers' Mechworks, ComputerCraft metadata and Baubles.

### World migration
- Optional Postea 1.4.0 compatibility module with 12 block mappings, 21 item mappings, stamped
  turtle/pocket upgrade-ID migration, NBT payload conversion, source/target gates and preservation
  of unsupported or unmappable data. Postea remains optional and is never bundled.

### Configuration
- Complete registered config categories and keys for all integration modules, including IC2,
  BuildCraft, CoFH, Thermal Expansion, Thermal Dynamics, EnderStorage, Tinkers' Mechworks, MFR,
  Mystcraft and ComputerCraft metadata. Glasses and neural settings are grouped into nested
  subcategories, and every declared config category/toggle is covered by round-trip tests.

### Validation
- 1,870 unit tests plus real-server game tests and dedicated-server smoke coverage, verified both
  with Postea present and with `-PwithoutPostea`.
