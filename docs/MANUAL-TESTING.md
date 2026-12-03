# Manual Testing — Current Slice

> **Living file.** Rewrite this checklist at the start of each slice. Keep completed evidence in the
> relevant status/commit, then clear it for the next slice.

Current slice: **`/fuzziperipherals selftest`**  
Automated baseline: `./gradlew check`, `./gradlew gameTestServer`, `./gradlew runServer -PsmokeTest`

## 0. Setup

- [ ] Use a dedicated server with the normal config.
- [ ] Ensure the command sender is op level 2, or set `debug.commandsRequireOp=false`.
- [ ] Note the blocks/tiles around world spawn so you can confirm restoration.

## 1. Command

- [ ] `/fuzziperipherals selftest` is listed in tab completion.
- [ ] `/fuzziperipherals selftest` emits a start line, PASS lines, a RESULT line and `33 passed, 0 failed`.
- [ ] Running it twice in a row gives the same result.
- [ ] Running it from a player and from the server console both work.
- [ ] With `commandsRequireOp=true`, a non-op cannot run it.
- [ ] With a deliberately disabled module, the corresponding check is skipped or reported honestly.
- [ ] No exception escapes to the server log.

## 2. Content checks

- [ ] Core, generic, sensor, environment, docs, tool host and computer-upgrade modules report loaded.
- [ ] Sensor and environment adapters are registered.
- [ ] Sensor and environment blocks exist and resolve to the expected peripheral types.
- [ ] Sensor range is readable; environment sensor returns a biome.
- [ ] A chest keeps native inventory methods and gains generic `find`.
- [ ] The computer upgrade target is found; applying the upgrade changes the family and keeps the tile.
- [ ] Upgrade IDs 400, 401, 402 and 410 are present.
- [ ] `/fuzzip` README, docs and multiperipheral resources are packaged.

## 3. Restore

- [ ] Mark the scratch area with a distinctive block before running.
- [ ] After the run, the block is back in its original position.
- [ ] Existing chests/other tile inventories and NBT are unchanged.
- [ ] Air blocks remain air; no scratch platforms or test tiles are left behind.
- [ ] No items, entities, computers or turtles are left in the area.
- [ ] Neighbouring blocks outside the scratch area are unchanged.

## 4. Dedicated-server smoke

- [ ] Start a dedicated server with the test build.
- [ ] Run `/fuzziperipherals selftest`.
- [ ] Confirm the log marker `FUZZIP-SELFTEST RESULT 33 passed, 0 failed`.
- [ ] Reconnect a client and verify no visible leftover blocks.
- [ ] Stop and restart the server; the scratch area is still clean.

## 5. Evidence

Record commit, MC/Forge/CC versions, mod list, command output, any failures and screenshots of the
restored area. Replace this file when the next slice begins.
