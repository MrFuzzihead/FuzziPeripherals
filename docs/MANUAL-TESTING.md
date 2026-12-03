# Manual Testing — Current Slice

> **Living file.** Rewrite this checklist at the start of each slice. Keep completed evidence in the
> relevant status/commit, then clear it for the next slice.

Current slice: **brewing stand adapter + provider claim**  
Automated baseline: `./gradlew check`, `./gradlew gameTestServer`, `./gradlew runServer -PsmokeTest`

## 0. Setup

- [ ] Dedicated server with a computer next to a furnace and a brewing stand.
- [ ] Confirm `generic.enabled=true` and `generic.machine=true`.
- [ ] Confirm the computer can wrap both blocks.

## 1. Native surface preservation

- [ ] Furnace still reports primary type `inventory`.
- [ ] Brewing stand still reports primary type `inventory`.
- [ ] `size`, `list`, `getItemDetail`, `getItemLimit`, `pushItems` and `pullItems` still work on both.
- [ ] The machine type is also discoverable through `peripheral.find("machine")`.
- [ ] No duplicate method-name error appears in the log.

## 2. Furnace

- [ ] `isRunning()` is true while burning and false when idle.
- [ ] `getProgress()` is 0-100 and rises as cooking advances.
- [ ] `getProgressTime()` exposes `current`, `total`, `burnTime` and `fuelBurnTime`.
- [ ] `getMachineType()` is `vanilla_furnace`.
- [ ] `getMachineClass()` names the concrete tile class.
- [ ] Native inventory methods still work with items in the furnace.

## 3. Brewing stand

- [ ] Put a potion in a bottle slot and a valid ingredient in slot 4.
- [ ] Let it brew; `getBrewTime()` counts down from 400.
- [ ] `isRunning()` is true only while brewing.
- [ ] `getProgress()` is 0 at the start and approaches 100 at completion.
- [ ] `getProgressTime()` reports elapsed `current`, `total=400` and raw `brewTime`.
- [ ] `getMachineType()` is `vanilla_brewing_stand`.
- [ ] `getMachineClass()` names the concrete tile class.
- [ ] Native inventory methods still see bottles and the ingredient.
- [ ] Removing the ingredient stops the brew and the reported state clears.
- [ ] At completion the potion changes and the ingredient is consumed correctly.

## 4. Provider claim

- [ ] Break and replace the furnace/brewing stand; both still resolve after the neighbour update.
- [ ] Add/remove an adjacent chest; no duplicate inventory methods or lost machine methods.
- [ ] A plain chest remains decorated and never reports `machine`.
- [ ] A furnace/brewing stand with `generic.machine=false` falls back to inventory-only resolution.
- [ ] `/fuzziperipherals selftest` still passes with the new claim path.
- [ ] `/fuzziperipherals dump` shows the machine adapter for both tiles.

## 5. Evidence

Record commit, versions, mod list, Lua output and any claim/merge failures. Replace this file when
the next slice begins.
