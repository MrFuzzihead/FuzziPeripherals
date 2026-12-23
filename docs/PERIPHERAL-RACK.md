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

- Wrapping a module attaches its peripheral to the requesting computer. Attach is deduplicated per computer, so wrapping
  the same module twice does not attach it twice.
- Removing or breaking the rack detaches every wrapper attached to that module, invalidates the contained tile and
  marks the old wrapper stale. Later calls on a stale wrapper throw `Peripheral module was removed from the rack`.
- Contained tiles are ticked only when the rack is loaded and `tick_modules` is enabled.
- Wireless and ender modem modules are intentionally not ticked while detached; FuzziPeripherals/adapter-backed
  modules use the tick path unless their provider opts out.
- Breaking the rack drops every contained module item.
- No static maps, no per-world tile caches, no block-ID hacks outside the saved item/NBT.

## Lua API

Type: `peripheral_rack`

| Method | Returns | Description |
|---|---|---|
| `list()` | table | Module entries with index, type and display name |
| `getTypes()` | table | Unique module peripheral types |
| `wrap(indexOrType)` | Lua object | Calls the selected module's peripheral methods |
| `getCapacity()` | number | Configured module slot capacity |
| `getContainedPeripherals()` | table | Legacy alias for `list()` |
| `wrapPeripheral(indexOrType)` | Lua object | Legacy alias for `wrap` |

The wrapper is an `ILuaObject`; it attaches the contained peripheral to the requesting computer and forwards method
calls to it. An old wrapper is invalidated when its module is removed, so it cannot keep operating after the module is
gone.

## GUI

The GUI exposes the rack's module slots plus the player inventory. Slots accept only block items explicitly registered in `RackModules` (not arbitrary blocks with a generic adapter), matching the rack inventory rules. Shift-clicking moves accepted modules to/from the player inventory.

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
