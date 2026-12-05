# Manual Testing — Current Validation Queue

> **Living file.** This contains only checks that the automated suite cannot prove on its own.
> Record completed evidence in the relevant status/commit, then clear this file for the next queue.

Current validation queue: **CoFH RF + IC2 EU energy adapters** and the **vanilla note-block adapter**
Automated baseline: `./gradlew check`, `./gradlew gameTestServer` — **107 unit tests**, **469/469 game checks**

Neither slice is considered fully validated until this checklist has been run in a real game session.

## 0. Setup

- [ ] Install CoFH Core and Thermal Expansion (or another RF machine) in a test client/server.
- [ ] Install IC2 with at least one generator, one electric machine, one EU storage block and one cable.
- [ ] Confirm `generic.enabled=true`, `generic.energy=true` and `generic.noteBlock=true`.
- [ ] Put a computer next to an RF machine and an RF energy cell.
- [ ] Put a computer next to an IC2 generator, machine, storage block and cable (one at a time).
- [ ] Place a vanilla note block next to a computer, with **air above it**.
- [ ] Put a block below the note block to select an instrument: stone, sand, glass, wood, or something else.
- [ ] Confirm `peripheral.wrap(side)` reports `energy_storage` for the RF cell.
- [ ] For IC2, confirm `peripheral.hasType(side, "energy_storage")` or that the EU methods below are present.
- [ ] For the note block, confirm `peripheral.getType(side) == "note_block"` and `peripheral.hasType(side, "noteBlock")`.

Useful shell check. `peripheral.getType` returns every type, not just the primary one, so capture them
all:

```lua
for _, name in ipairs(peripheral.getNames()) do
  local types = { peripheral.getType(name) }
  local methods = {}
  for _, method in ipairs(peripheral.getMethods(name) or {}) do
    methods[method] = true
  end
  print(
    name,
    table.concat(types, ","),
    "inventory=" .. tostring(methods.getItemDetail ~= nil),
    "nativeEnergy=" .. tostring(methods.getEnergy ~= nil),
    "cofhExtra=" .. tostring(methods.getEnergyStored ~= nil),
    "machine=" .. tostring(methods.isRunning ~= nil)
  )
end
```

Wired-modem names are `<primary type>_<id>`. A machine whose primary type is `inventory` can still
also answer `energy_storage`; use `peripheral.hasType(name, "energy_storage")` rather than counting
names. A bare duplicate such as `inventory` is usually exposed by a hub/alias, not by FuzziPeripherals.

## 1. Native compatibility (RF)

- [ ] Native `getEnergy()` still returns the stored RF.
- [ ] Native `getEnergyCapacity()` still returns the capacity.
- [ ] The machine/cell is not claimed by FuzziPeripherals in a way that loses native methods.
- [ ] A non-energy inventory is unchanged.
- [ ] No duplicate method-name error appears in the log.

## 2. CoFH RF methods

- [ ] `getEnergyStored()` works with no side.
- [ ] `getEnergyStored(side)` works for all six valid sides.
- [ ] `getMaxEnergyStored()` and `getMaxEnergyStored(side)` work.
- [ ] An invalid side falls back consistently rather than crashing.
- [ ] Values change after the machine receives or extracts RF.
- [ ] Thermal Expansion Redstone Furnace: use the `inventory_1` peripheral, not a separate
      `energy_storage` name; `getEnergy()` / `getEnergyCapacity()` and the CoFH extras should be on
      that same peripheral.
- [ ] On an `IEnergyInfo` machine, `getEnergyPerTick()` returns the current rate.
- [ ] `getMaxEnergyPerTick()` returns the configured maximum.
- [ ] On a storage-only block without `IEnergyInfo`, both return `0` rather than throwing.
- [ ] Per-tick values update while the machine is running and idle, without perturbing state.

## 3. IC2 EU methods

- [ ] EU storage block: `getEUStored()` and `getEUCapacity()` match the block's own GUI/state.
- [ ] EU storage block: `getEUOutputPerTick()` returns the expected output rate.
- [ ] Electric machine/sink: `getDemandedEnergy()` returns the current demand.
- [ ] Electric machine/sink: `getEUSinkTier()` reports LV/MV/HV/EV correctly.
- [ ] Generator/source: `getOfferedEnergy()` returns the current offered EU.
- [ ] Generator/source: `getEUSourceTier()` reports the correct tier.
- [ ] Cable/conductor: all four conductor methods return sensible loss/breakdown values.
- [ ] Values change after the machine runs, charges or discharges.
- [ ] A tile implementing several IC2 energy interfaces exposes the union of methods without a duplicate-name error.
- [ ] An IC2 machine that is also an inventory keeps `size`/`list`/`getItemDetail` alongside the EU methods.
- [ ] `/fuzziperipherals dump` lists the four IC2 adapter source ids when IC2 is present.

## 4. Vanilla note-block adapter

This is an adapter on `TileEntityNote`; there is no new block, item, texture or recipe to test.

```lua
local nb = peripheral.wrap("left")
print(peripheral.getType("left"))
print(nb.getNote(), nb.getInstrument(), nb.getInstrumentId())
print(nb.setNote(12), nb.getNote())
print(nb.playNote())
nb.setNote(24)
print(nb.changeNote())  -- should print 0
```

- [ ] `getNote()` returns the note the vanilla block shows.
- [ ] `setNote(n)` stores the note and `getNote()` returns it.
- [ ] `setNote(-1)` and `setNote(25)` raise an error rather than silently clamping.
- [ ] `changeNote()` advances one step and wraps from `24` to `0`.
- [ ] `setPitch(n)` behaves like `setNote(n)`.
- [ ] `incrementPitch()` behaves like `changeNote()`.
- [ ] The note survives a world save/load round-trip.
- [ ] With `stone` below, `getInstrument()` is `basedrum` and `getInstrumentId()` is `1`.
- [ ] With `sand` below, `getInstrument()` is `snare` and the id is `2`.
- [ ] With `glass` below, `getInstrument()` is `hat` and the id is `3`.
- [ ] With wood below, `getInstrument()` is `bass` and the id is `4`.
- [ ] With another block below, `getInstrument()` is `harp` and the id is `0`.
- [ ] With air above, `playNote()` returns `true` and the note is audible.
- [ ] With a solid block above, `playNote()` returns `false` and no note is played.
- [ ] `triggerNote()` behaves like `playNote()`.
- [ ] The vanilla block still works with right-click, redstone and normal note-block tuning.
- [ ] Breaking/replacing the note block does not leave a stale peripheral.
- [ ] A note-change event handler that cancels a change causes `setNote()` to return `false`.
- [ ] The adapter does **not** expose `playSound`; use CC's `speaker` for arbitrary sounds.

## 5. Optional dependency and config

- [ ] Without CoFH Core, the mod starts normally and no CoFH adapter is registered.
- [ ] Without IC2, the mod starts normally and no IC2 adapter is registered.
- [ ] With `generic.energy=false`, both RF and EU extras disappear.
- [ ] With `generic.energy=false`, native RF `energy_storage` still works.
- [ ] With `generic.noteBlock=false`, the note-block adapter disappears and the vanilla block remains vanilla.
- [ ] With `generic.enabled=false`, no generic adapter is registered.
- [ ] Toggling the config after restart behaves as documented.
- [ ] `/fuzziperipherals selftest` still passes with each combination of CoFH/IC2 present or absent.

## 6. Integration and lifecycle checks

- [ ] Thermal Expansion machine: storage, capacity, side query and per-tick info.
- [ ] Thermal Expansion energy cell: storage/capacity and side query.
- [ ] IC2 batbox/MFE/MFSU: stored, capacity and output per tick.
- [ ] IC2 generator: offered energy and source tier.
- [ ] IC2 macerator/compressor or another sink: demand and sink tier.
- [ ] IC2 cable: conduction loss and breakdown values.
- [ ] A machine with an inventory also keeps `inventory` methods.
- [ ] A machine with fluid handling keeps `fluid_storage` methods.
- [ ] Breaking/replacing any energy block does not cause stale values or attach/detach churn.
- [ ] Breaking/replacing the note block does not cause stale values or attach/detach churn.
- [ ] A computer reboot reattaches the energy and note-block peripherals cleanly.

## 7. Evidence

Record:

- commit
- MC/Forge/CC/CoFH/TE/IC2 versions
- mod list
- relevant Lua output
- any failures or unexpected log lines
