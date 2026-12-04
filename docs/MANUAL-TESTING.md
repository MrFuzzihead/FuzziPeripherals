# Manual Testing — Current Slice

> **Living file.** Rewrite this checklist at the start of each slice. Keep completed evidence in the
> relevant status/commit, then clear it for the next slice.

Current slice: **energy adapters / CoFH RF + IC2 EU**
Automated baseline: `./gradlew check`, `./gradlew gameTestServer`, `./gradlew runServer -PsmokeTest`

This slice is **not yet validated in a CoFH/Thermal Expansion or IC2 game session**.

## 0. Setup

- [ ] Install CoFH Core and Thermal Expansion (or another RF machine) in a test client/server.
- [ ] Install IC2 with at least one generator, one electric machine, one EU storage block and one cable.
- [ ] Confirm `generic.enabled=true` and `generic.energy=true`.
- [ ] Put a computer next to an RF machine and an RF energy cell.
- [ ] Put a computer next to an IC2 generator, machine, storage block and cable (one at a time).
- [ ] Confirm `peripheral.wrap(side)` reports `energy_storage` for the RF cell.
- [ ] For IC2, confirm `peripheral.hasType(side, "energy_storage")` or that the EU methods below are present.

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

## 4. Optional dependency and config

- [ ] Without CoFH Core, the mod starts normally and no CoFH adapter is registered.
- [ ] Without IC2, the mod starts normally and no IC2 adapter is registered.
- [ ] With `generic.energy=false`, both RF and EU extras disappear.
- [ ] With `generic.energy=false`, native RF `energy_storage` still works.
- [ ] Toggling the config after restart behaves as documented.
- [ ] `/fuzziperipherals selftest` still passes with each combination of CoFH/IC2 present or absent.

## 5. Integration checks

- [ ] Thermal Expansion machine: storage, capacity, side query and per-tick info.
- [ ] Thermal Expansion energy cell: storage/capacity and side query.
- [ ] IC2 batbox/MFE/MFSU: stored, capacity and output per tick.
- [ ] IC2 generator: offered energy and source tier.
- [ ] IC2 macerator/compressor or another sink: demand and sink tier.
- [ ] IC2 cable: conduction loss and breakdown values.
- [ ] A machine with an inventory also keeps `inventory` methods.
- [ ] A machine with fluid handling keeps `fluid_storage` methods.
- [ ] Breaking/replacing any energy block does not cause stale values or attach/detach churn.

## 6. Evidence

Record commit, MC/Forge/CC/CoFH/TE/IC2 versions, mod list, Lua output and any failures. Replace this
file when the next slice begins.
