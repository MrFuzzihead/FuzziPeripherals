# Manual Testing — Current Slice

> **Living file.** Rewrite this checklist at the start of each slice. Keep completed evidence in the
> relevant status/commit, then clear it for the next slice.

Current slice: **energy adapter / CoFH RF extras**  
Automated baseline: `./gradlew check`, `./gradlew gameTestServer`, `./gradlew runServer -PsmokeTest`

This slice is **not yet validated in a CoFH/Thermal Expansion game session**.

## 0. Setup

- [ ] Install CoFH Core and Thermal Expansion (or another RF machine) in a test client/server.
- [ ] Confirm `generic.enabled=true` and `generic.energy=true`.
- [ ] Put a computer next to an RF machine and an RF energy cell.
- [ ] Confirm `peripheral.wrap(side)` reports the native `energy_storage` type.

## 1. Native compatibility

- [ ] Native `getEnergy()` still returns the stored RF.
- [ ] Native `getEnergyCapacity()` still returns the capacity.
- [ ] The machine/cell is not claimed by FuzziPeripherals in a way that loses native methods.
- [ ] A non-energy inventory is unchanged.
- [ ] No duplicate method-name error appears in the log.

## 2. Side-aware methods

- [ ] `getEnergyStored()` works with no side.
- [ ] `getEnergyStored(side)` works for all six valid sides.
- [ ] `getMaxEnergyStored()` and `getMaxEnergyStored(side)` work.
- [ ] An invalid side falls back consistently rather than crashing.
- [ ] Values change after the machine receives or extracts RF.

## 3. Per-tick information

- [ ] On an `IEnergyInfo` machine, `getEnergyPerTick()` returns the current rate.
- [ ] `getMaxEnergyPerTick()` returns the configured maximum.
- [ ] On a storage-only block without `IEnergyInfo`, both return `0` rather than throwing.
- [ ] The values update while the machine is running and idle.
- [ ] Per-tick methods do not perturb the machine state.

## 4. Optional dependency and config

- [ ] Without CoFH Core, the mod starts normally and no energy adapter is registered.
- [ ] With `generic.energy=false`, the extra methods disappear; native `energy_storage` still works.
- [ ] Toggling the config after restart behaves as documented.
- [ ] `/fuzziperipherals dump` lists the CoFH adapter only when CoFH is present.
- [ ] `/fuzziperipherals selftest` still passes with and without CoFH.

## 5. Integration checks

- [ ] Thermal Expansion machine: storage, capacity, side query and per-tick info.
- [ ] Thermal Expansion energy cell: storage/capacity and side query.
- [ ] A machine with an inventory also keeps `inventory` methods.
- [ ] A machine with fluid handling keeps `fluid_storage` methods.
- [ ] Breaking/replacing the machine does not cause stale energy values or attach/detach churn.

## 6. Evidence

Record commit, MC/Forge/CC/CoFH/TE versions, mod list, Lua output and any failures. Replace this
file when the next slice begins.
