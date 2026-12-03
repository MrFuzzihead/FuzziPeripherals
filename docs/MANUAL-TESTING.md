# Manual Testing — Current Slice

> **Living file.** Rewrite this file at the start of each slice. Keep completed evidence in the
> relevant status/commit, then clear it for the next slice.

Current slice: **`/fuzzip` docs mount, `docs`, `multiperipheral`**  
Automated baseline: `./gradlew check`, `./gradlew gameTestServer`, `./gradlew runServer -PsmokeTest`

## 0. Mount

Start a computer and check:

- [ ] `/fuzzip/README` exists and explains the mount.
- [ ] `/fuzzip/docs` exists and is executable/readable.
- [ ] `/fuzzip/multiperipheral` exists.
- [ ] `/fuzzip/examples/sensor.lua` exists.
- [ ] `fs.list("/fuzzip")` shows the expected entries.
- [ ] `fs.list("/fuzzip/examples")` shows `sensor.lua`.
- [ ] The mount is read-only: `fs.open("/fuzzip/test","w")` fails.
- [ ] Rebooting a computer remounts `/fuzzip` once, without duplicate entries.
- [ ] Disabling `core.docs` prevents the mount.

## 1. `docs` program

- [ ] `docs` with no arguments prints usage.
- [ ] `docs missing_side` reports no peripheral.
- [ ] `docs <side>` lists methods for a decorated/native peripheral.
- [ ] `docs <side> <method>` prints description, source, returns and arguments.
- [ ] Optional and vararg arguments display as `name?` and `name...`.
- [ ] Unknown method prints a clear message.
- [ ] A peripheral without `getAdvancedMethodsData` reports that clearly.
- [ ] The program does not crash on malformed documentation or an unavailable side.

## 2. `multiperipheral`

- [ ] `os.loadAPI("/fuzzip/multiperipheral")` returns true.
- [ ] `multiperipheral.new()` returns an object.
- [ ] `wrap("left","right")` and `getNames()` work.
- [ ] `types("sensor")` wraps every sensor.
- [ ] `multi:getEntityIds("mob")` dispatches and returns one result per target.
- [ ] A target without the requested method is skipped, not an error.
- [ ] Safe mode `new({safe=true})` returns `{ok=true,value=...}` / `{ok=false,error=...}`.
- [ ] One failing target does not abort the other safe-mode targets.
- [ ] `getNames()` returns a copy; mutating it does not change the wrapper.
- [ ] Wrapping the same target twice does not duplicate it.
- [ ] `tostring(multi)` includes the wrapped names.
- [ ] No target returns an empty result table.

## 3. Compatibility

- [ ] OpenPeripheral-style scripts can switch `/openp/multiperipheral` to `/fuzzip/multiperipheral`.
- [ ] The 12-method Tool Manipulator surface is unchanged.
- [ ] `/fuzzip/docs` agrees with `docs/reference` for adapted peripherals.
- [ ] `getAdvancedMethodsData()` remains the single source of method metadata.

## 4. Evidence

Record commit, MC/Forge/CC versions, mod list, exact Lua and any failures. For the next slice,
replace this checklist.
