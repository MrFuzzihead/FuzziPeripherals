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

1. Looks up the item in the explicit `RackModules` registry.
2. Calls the registered provider to create a detached module handle.
3. Stores the item and, when the handle has a tile, a copy of the tile NBT.

There is **no fallback to generic inventory, fluid, energy or machine adapters**. A chest, MFSU or
other block does not become a rack module merely because it has an adapter. If a mod wants its block
to be a rack module, it must register it explicitly.

The built-in registrations are the FuzziPeripherals debug peripheral, sensor, environment sensor and
player interface, plus the CC wireless and ender modems. Computers, turtles, wired modems, monitors,
printers, disk drives, redstone relays, speakers and chat boxes are rejected because they need a live
block, network, display, disk or GUI.

On load the same registry path recreates the module and applies saved NBT. Older racks containing
modules that are no longer registered will reject those entries.

## Module API

Third-party mods can opt in through `com.mrfuzzihead.fuzziperipherals.api.rack`:

```java
RackModules.registerTile(MyBlocks.sensor);

// Or provide a custom detached-safe peripheral:
RackModules.register(MyItems.customModule, (stack, world, x, y, z) -> new RackModuleHandle() {
    @Override
    public IPeripheral getPeripheral() {
        return customPeripheral;
    }

    @Override
    public TileEntity getTileEntity() {
        return customTile;
    }
});
```

`RackModuleHandle.isTickable()` controls whether the rack ticks the contained tile. A provider can
return `null` to reject a particular metadata variant or unsupported configuration.

## Lifecycle

- Contained tiles are attached/detached with the rack's computer.
- Contained tiles are ticked only when the rack is loaded and `tick_modules` is enabled.
- Wireless and ender modem modules are intentionally not ticked while detached; FuzziPeripherals/adapter-backed
  modules use the tick path unless their provider opts out.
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
