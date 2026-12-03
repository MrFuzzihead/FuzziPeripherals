# Manual Testing — Current Slice

> **Living file.** Rewrite this file at the start of each slice. Keep completed evidence in the
> relevant status/commit, then clear the list for the next slice. Do not let old unchecked items
> accumulate indefinitely.

Current slice: **Tool Host + Tool Manipulator**  
Last updated for commit: `7c5eacb` / follow-up test commit `cd4c908`  
Automated baseline: `./gradlew check`, `./gradlew gameTestServer`, `./gradlew runServer -PsmokeTest`

## 0. Setup

- [ ] Start a **dedicated server** and a **client**.
- [ ] Give the items:
  - `fuzziperipherals:tool_host` meta `0` — Tool Host
  - `fuzziperipherals:tool_host` meta `1` — Tool Manipulator
- [ ] Confirm the Tool Host creates turtle upgrade id `400`.
- [ ] Confirm the Tool Manipulator creates turtle upgrade id `401`.
- [ ] Confirm both recipes:
  - gold + diamond + obsidian → meta 0
  - gold + diamond + meta 0 in the centre → meta 1
- [ ] Check the client icons, names and tooltips for both meta values.

## 1. Tool Host — digging

- [ ] Turtle with Tool Host, diamond pickaxe in selected slot, stone below or in front.
- [ ] `turtle.dig()` breaks the stone.
- [ ] Cobblestone appears in the turtle inventory, not on the ground.
- [ ] Pickaxe durability decreases.
- [ ] Try a modded pickaxe (Tinkers’ Construct or equivalent): block breaks, drop is collected, tool NBT/durability is correct.
- [ ] Try a bare hand: the turtle digs with bare-hand speed and collects the drop.
- [ ] Try a non-tool item: no unexpected block break or item loss.
- [ ] Try a liquid: no dig, no item loss.
- [ ] Try bedrock: refused, no durability loss, no block change.
- [ ] Try a protected block/claim: refused before any world change.
- [ ] Set `tool_host.allowDig=false`; restart/reload; `turtle.dig()` is refused.

## 2. Tool Host — attacking

- [ ] Selected sword, pig/cow in front.
- [ ] `turtle.attack()` damages the entity.
- [ ] Weapon durability decreases.
- [ ] Entity drops are captured into the turtle.
- [ ] Set `tool_host.allowAttack=false`; attack is refused and the entity takes no damage.
- [ ] Try a player target with PvP/protection rules: the fake player must not bypass the server’s policy.

## 3. Manipulator — basic peripheral

- [ ] Install meta 1 on the turtle; use the turtle’s own shell.
- [ ] `peripheral.wrap("left")` or `peripheral.wrap("right")` returns `tool_manipulator`.
- [ ] `getTarget()` reports a block/entity/none table.
- [ ] `canUse()` and `canSwing()` return without changing the world.
- [ ] `swing()` digs/attacks the target.
- [ ] `use()` right-clicks a lever/button/container.
- [ ] `use()` with a block item places against the target.
- [ ] `use()` with an empty hand interacts with a tile entity.
- [ ] With the default `allowEmptyHandEntity=true`, empty-hand right-click a villager; verify the trade session closes and a real player can immediately trade normally.
- [ ] Empty-hand right-click a tamed horse while sneaking; verify its inventory does not remain open or locked to the turtle.
- [ ] Empty-hand right-click an item frame; verify the rotation interaction and that no GUI is left open.
- [ ] Empty-hand right-click a chest, furnace, hopper, crafting table, enchanting table, anvil, beacon and modded container; verify the GUI closes and the block is not left with a fake occupant.
- [ ] Empty-hand right-click a chest minecart/donkey/mule inventory; verify it does not stay open or locked.
- [ ] Empty-hand right-click a modded merchant; verify it does not remain locked to the turtle (the generic `IMerchant` reset handles this when the mod uses Forge's merchant interface).
- [ ] Set `allowEmptyHandEntity=false`; empty-hand entity interaction is refused.
- [ ] Verify `EntityInteractEvent` cancellation by a protection mod prevents the interaction.
- [ ] Keep `allowEmptyHandEntityPlayers=false`; an empty-hand player target is refused.
- [ ] Enable `allowEmptyHandEntityPlayers=true`; player-target interaction is allowed only when both switches are on and the protection event permits it.
- [ ] `getTarget()` reports `protected=true` for a protected block and `canHarvest=false` for an unsuitable tool.
- [ ] Rename a skeleton to `Robert`; `getTarget()` reports `entityType="minecraft:skeleton"`, `mod="minecraft"`, `entityName="Skeleton"`, `displayName="Robert"`, `customName=true`, and the full `class` path.
- [ ] Rename a modded entity; verify its `mod` namespace and `entityType` are stable.
- [ ] Watch the log while calling `getTarget()`: there must be no `ServerThreadLongHashMap` off-thread warning.

## 4. Manipulator — duration and item use (regression)

- [ ] Cooked chicken in selected slot:
  - [ ] `tool.use(32)` finishes eating, consumes one chicken, restores hunger.
  - [ ] `tool.use(20)` returns instead of hanging; it should not hang the turtle.
  - [ ] `tool.use()` / `tool.use(0)` returns without hanging.
- [ ] Bow + arrows:
  - [ ] `tool.use(20)` fires the arrow and returns.
  - [ ] The command does not remain suspended forever.
  - [ ] Rebooting the turtle is not required.
- [ ] During a long `use(duration)`:
  - [ ] the turtle computer still responds to other events;
  - [ ] moving the turtle or removing the upgrade cancels cleanly;
  - [ ] no item-use state remains stuck;
  - [ ] no partial action is committed after cancellation.
- [ ] Potion/drink item: use duration completes and the bottle/container is handled correctly.

## 5. Manipulator — buckets and fluids

- [ ] Empty bucket + water source: `use()` fills it and removes only the source.
- [ ] Filled bucket + supported air cell: `use()` pours water.
- [ ] Filled bucket + wall/side face: pours into the clicked-side cell.
- [ ] Lava bucket: fill and pour.
- [ ] Modded `IFluidBlock` source: fill works.
- [ ] Forge `IFluidContainerItem`: fill and pour, no container duplication.
- [ ] Protected source/target: refused before changes.
- [ ] Set `tool_host.allowBucket=false`: bucket use is refused.

## 6. Manipulator — policies

Change each key in `config/fuzziperipherals.cfg` under `[tool_host]`, then reload/restart:

- [ ] `allowDig=false` — no digging.
- [ ] `allowAttack=false` — no entity damage.
- [ ] `allowUse=false` — no right-click interaction.
- [ ] `allowPlace=false` — no block placement.
- [ ] `allowBucket=false` — no bucket fill/pour.
- [ ] `manipulator=false` — upgrade id 401 is not registered; meta 1 item exists but cannot be used if already installed.
- [ ] `enabled=false` — Tool Host id 400 is not registered.

## 7. Compatibility and migration

- [ ] CCTweaks-style 12 method names and tuple returns work.
- [ ] `getTarget[Up/Down]` is additive and does not change the old method order.
- [ ] A turtle with CCTweaks upgrade id 332/333 is migrated to 400/401 by the future Postea transformer; until then, install the new upgrade manually.
- [ ] Confirm the old `cctweaks:toolHost` item maps to `fuzziperipherals:tool_host` with matching meta.

## 8. Client-only checks

- [ ] Tooltip on `debug_peripheral`.
- [ ] Tooltip on `sensor`.
- [ ] Tooltip on `environment_sensor`.
- [ ] Tooltip on `computer_upgrade`.
- [ ] Tooltip on `tool_host` meta 0 and meta 1.
- [ ] Inventory icon for meta 0 and meta 1.
- [ ] Correct display names and tooltips.
- [ ] Turtle side icon for Tool Host and Tool Manipulator.
- [ ] NEI/HEI recipe display.
- [ ] No missing texture or model warning in the log.

## 9. Evidence

Record:

- commit tested;
- Minecraft/Forge/CC versions;
- mod list;
- any failures with exact Lua and log lines;
- server/client screenshots for rendering checks.

For the next slice, delete the checked lists above and replace the title/setup with that slice.
