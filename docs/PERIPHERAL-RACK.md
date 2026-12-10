# Peripheral Rack

Clean rework of Peripherals++'s `peripheralContainer` / OpenPeripheral Addons' proxy idea.

## Goals

- One block that holds several peripheral modules.
- Modules are real peripheral capabilities, not just display items.
- NBT-safe storage across save/load and block removal.
- `list` and `wrap` instead of static tile caches or off-world block placement.
- Legacy aliases for migration:
  - `getContainedPeripherals` -> `list`
  - `wrapPeripheral` -> `wrap`

## Storage model

Each rack slot holds one peripheral block item. The rack does **not** place blocks in the world.

On insertion the rack:

1. Reads the block and metadata from the item.
2. Creates the block's tile entity in memory at the rack position.
3. Resolves a peripheral using:
   - direct `IPeripheral` first;
   - otherwise the adapter registry's composed modules for that tile.
4. Stores the item, block metadata and a copy of the tile NBT.

On load the same path recreates the tile and applies the saved NBT.

Only the **wireless modem and ender modem** CC block items are accepted through `IPeripheralTile`;
they can operate from the rack's world position. Computers, turtles, wired modems, monitors, printers, disk drives, redstone
relays, speakers and chat boxes are rejected because they need a live block, network, display, disk or
GUI. Missing blocks, non-module blocks, the rack itself and invalid module stacks are rejected safely.

## Lifecycle

- Contained tiles are attached/detached with the rack's computer.
- Contained tiles are ticked only when the rack is loaded and `tick_modules` is enabled.
- Wireless and ender modem modules are intentionally not ticked while detached; FuzziPeripherals/adapter-backed
  modules use the tick path.
- Removing a module invalidates its contained tile.
- Breaking the rack drops every contained module item.
- No static maps, no per-world tile caches, no block-ID hacks outside the saved item/NBT.

## Lua API

Type: `peripheral_rack`

| Method | Returns | Description |
|---|---|---|
| `list()` | table | Module entries with index, type and display name |
| `wrap(indexOrType)` | Lua object | Calls the selected module's peripheral methods |

The wrapper is an `ILuaObject`; it forwards method calls to the contained peripheral with the requesting computer.

## GUI

The GUI exposes the rack's module slots plus the player inventory. Slots accept only block items whose tile resolves to a peripheral. Shift-clicking moves modules to/from the player inventory.

## Configuration

- `enabled`
- `crafting`
- `slots` (1-6)
- `tick_modules`

## Pocket variant

The pocket peripheral container uses the rack block as its crafting item, then aggregates other
pocket upgrades through namespaced NBT. It exposes the same list/wrap-style surface as the block
rack. See the generated `pocket_container.md` reference page.

## Deferred
- Automatic module crafting recipes
- Cross-mod transport of arbitrary peripheral block entities where creating the tile has unsafe side effects
