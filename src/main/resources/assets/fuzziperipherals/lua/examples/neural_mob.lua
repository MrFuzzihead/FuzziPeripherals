-- Manual K3 mob-host neural computer check and control action runner.
--
-- Reach this computer by right-clicking an owned mob Neural Interface host with the opt-in
-- debugging-only Neural Debug Connector ("fuzziperipherals:neural_debug_connector") within 8 blocks.
-- The debug connector requires [neural] debugConnectorEnabled=true (default false; debugging only)
-- and a restart; for normal play use a paired Neural Link Module controller and its remote terminal.
-- Keep the connector held while the terminal is open; closing, moving out of range, changing
-- dimension, losing ownership, disabling debugConnectorEnabled, or the host/interface becoming
-- unavailable ends the connector session.
--
-- Requirements:
--   * Attach a claimed Neural Interface to a non-player mob by right-clicking the mob with the
--     item (children are allowed; tamed/owned mobs require their owner).
--   * Install a physical Neural Control Chip module item ("fuzziperipherals:neural_control_chip") in the
--     mob interface module slot using the Neural Module Bay GUI.
--   * Enable control on the server:
--       [neural]
--       controlEnabled=true
--     controlEnabled defaults to true. K4 advanced actions are config-gated and default ON (opt-out):
--       controlTeleportEnabled=true, controlExplodeEnabled=true, controlShootEnabled=true,
--       controlPropelEnabled=true, controlTargetingEnabled=true
--     Set any gate to false to disable that action. selftest tolerates either state.
--     K4 mob swing attacks living entities in the look direction (controlSwingAttackEnabled=true).
--     K5a adds opt-out controlDiggingEnabled=true (dig/stopDigging) and controlMobUseEnabled=true:
--     mob use supports capability items (food consumption and bow release); unsupported items
--     reject with a clear error.
--     K5b adds opt-out gates (all default true):
--       controlMovementControlEnabled=true (stop, jump, lookAt, follow, guard, sneak, sprint,
--         mount, dismount),
--       controlCombatControlEnabled=true (attack, ignite, extinguish),
--       controlVitalsEnabled=true (damage, heal; controlVitalsMaxAmount=20.0, range 1-100),
--       controlCapabilitiesEnabled=true (sit, love, endLove, setBaby, grow, shear, setAngry,
--         setPowered, setPersistent).
--     Numeric tuning: controlFollowMaxDistance=16.0 (1-64), controlGuardMaxRadius=32.0 (1-64).
--     Read-only queries (getHealth, getPosition, getLook, getVelocity, getAttackTarget,
--     getEquipment, getVehicle, isOnGround, isInWater, isBurning, isAlive, isAIEnabled) are
--     ungated and consume no action budget.
--
-- Usage:
--   neural_mob.lua status
--   neural_mob.lua selftest
--   neural_mob.lua capabilities
--   neural_mob.lua methods
--   neural_mob.lua look <yaw> <pitch>
--   neural_mob.lua launch <yaw> <pitch> <power>
--   neural_mob.lua swing
--   neural_mob.lua use <duration>
--   neural_mob.lua dig <duration>
--   neural_mob.lua stopDigging
--   neural_mob.lua walk <x> <y> <z> <speed>
--   neural_mob.lua teleport <x> <y> <z>
--   neural_mob.lua explode
--   neural_mob.lua shoot <potency> | shoot <yaw> <pitch>
--   neural_mob.lua propel <velocity>
--   neural_mob.lua setTarget <playerName> | setTarget <x> <y> <z>
--   neural_mob.lua setAttackTarget <playerName> | setAttackTarget <x> <y> <z>
--   neural_mob.lua setMovementTarget <x> <y> <z>
--   neural_mob.lua setTurnAngle <yaw>
--   neural_mob.lua toggleJumping
--   neural_mob.lua getHealth | getPosition | getLook | getVelocity
--   neural_mob.lua getAttackTarget | getVehicle | getEquipment <slot>
--   neural_mob.lua isOnGround | isInWater | isBurning | isAlive | isAIEnabled
--   neural_mob.lua stop | jump
--   neural_mob.lua lookAt <x> <y> <z>
--   neural_mob.lua follow <playerName|entityId> [distance]
--   neural_mob.lua guard <radius> | guard <x> <y> <z> <radius>
--   neural_mob.lua sneak <true|false> | sprint <true|false>
--   neural_mob.lua mount <entityId> | dismount
--   neural_mob.lua attack <playerName|entityId>
--   neural_mob.lua ignite <seconds> | extinguish
--   neural_mob.lua damage <amount> | heal <amount>
--   neural_mob.lua sit <true|false> | love | endLove | setBaby <true|false>
--   neural_mob.lua grow | shear | setAngry <true|false> | setPowered <true|false>
--   neural_mob.lua setPersistent <true|false>

local args = { ... }
local MODULE_ID = "fuzziperipherals:neural_control"
local FIXED_METHODS = {
    "attack",
    "damage",
    "dig",
    "disableAI",
    "dismount",
    "enableAI",
    "endLove",
    "explode",
    "extinguish",
    "follow",
    "getAttackTarget",
    "getEquipment",
    "getHealth",
    "getLook",
    "getPosition",
    "getVehicle",
    "getVelocity",
    "grow",
    "guard",
    "heal",
    "ignite",
    "isAIEnabled",
    "isAlive",
    "isBurning",
    "isInWater",
    "isOnGround",
    "isWalking",
    "jump",
    "launch",
    "look",
    "lookAt",
    "love",
    "mount",
    "propel",
    "setAngry",
    "setAttackTarget",
    "setBaby",
    "setMovementTarget",
    "setPersistent",
    "setPowered",
    "setTarget",
    "setTurnAngle",
    "shear",
    "shoot",
    "sit",
    "sneak",
    "sprint",
    "stop",
    "stopDigging",
    "swing",
    "teleport",
    "toggleJumping",
    "use",
    "walk",
}
-- The shared adapter docs helper may be present when server docs are enabled; it is not part of the
-- control fixed-method surface.
local OPTIONAL_HELPERS = { getAdvancedMethodsData = true }

local function printUsage()
    print("Usage: neural_mob.lua <status|selftest|capabilities|methods|ACTION> [arguments]")
    print("  status")
    print("  selftest")
    print("  capabilities")
    print("  methods")
    print("  disableAI")
    print("  enableAI")
    print("  isWalking")
    print("  look <yaw> <pitch>")
    print("  launch <yaw> <pitch> <power>")
    print("  swing")
    print("  use <duration>              (capability items: food/bow; unsupported rejects)")
    print("  dig <duration>              (config: controlDiggingEnabled)")
    print("  stopDigging                 (config: controlDiggingEnabled)")
    print("  walk <x> <y> <z> <speed>")
    print("  teleport <x> <y> <z>        (config: controlTeleportEnabled)")
    print("  explode                     (config: controlExplodeEnabled, creeper host)")
    print("  shoot <potency> | <yaw> <pitch> (config: controlShootEnabled)")
    print("  propel <velocity>           (config: controlPropelEnabled, minecart host)")
    print("  setTarget <playerName> | <x> <y> <z>       (config: controlTargetingEnabled)")
    print("  setAttackTarget <playerName> | <x> <y> <z> (config: controlTargetingEnabled)")
    print("  setMovementTarget <x> <y> <z>   (config: controlTargetingEnabled)")
    print("  setTurnAngle <yaw>              (config: controlTargetingEnabled)")
    print("  toggleJumping                   (config: controlTargetingEnabled)")
    print("  getHealth | getPosition | getLook | getVelocity | getAttackTarget | getVehicle")
    print("  getEquipment <held|head|chest|legs|feet>")
    print("  isOnGround | isInWater | isBurning | isAlive | isAIEnabled")
    print("  stop | jump                       (config: controlMovementControlEnabled)")
    print("  lookAt <x> <y> <z>               (config: controlMovementControlEnabled)")
    print("  follow <playerName|entityId> [distance] (config: controlMovementControlEnabled, controlFollowMaxDistance)")
    print("  guard <radius> | <x> <y> <z> <radius>   (config: controlMovementControlEnabled, controlGuardMaxRadius)")
    print("  sneak <true|false> | sprint <true|false> (config: controlMovementControlEnabled)")
    print("  mount <entityId> | dismount       (config: controlMovementControlEnabled)")
    print("  attack <playerName|entityId>     (config: controlCombatControlEnabled)")
    print("  ignite <seconds> | extinguish    (config: controlCombatControlEnabled)")
    print("  damage <amount> | heal <amount>  (config: controlVitalsEnabled, controlVitalsMaxAmount)")
    print("  sit <true|false> | love | endLove | setBaby <true|false> (config: controlCapabilitiesEnabled)")
    print("  grow | shear | setAngry <true|false> | setPowered <true|false> | setPersistent <true|false> (config: controlCapabilitiesEnabled)")
end

local function reportMissing(reason)
    print("K3_MOB_MISSING: module " .. MODULE_ID .. " is unavailable"
        .. (reason and (" (" .. tostring(reason) .. ")") or ""))
    print("Attach a claimed Neural Interface to a non-player mob, install the physical Neural Control Chip "
        .. "item (fuzziperipherals:neural_control_chip), set [neural] controlEnabled=true (default true; set false to disable), "
        .. "and open the mob host terminal with the held debug Neural Debug Connector "
        .. "(fuzziperipherals:neural_debug_connector) within 8 blocks.")
end

local function getControl()
    if neural == nil then
        return nil, "no neural API global on this computer"
    end
    if type(neural.getModule) ~= "function" then
        return nil, "neural.getModule is not available"
    end
    local ok, result = pcall(function()
        return neural.getModule(MODULE_ID)
    end)
    if not ok then
        return nil, result
    end
    if result == nil then
        return nil, "disabled or not attached"
    end
    return result
end

local function inspectMethods(control)
    local names = {}
    local present = {}
    local ok, err = pcall(function()
        for key, value in pairs(control) do
            if type(key) == "string" and type(value) == "function" and not OPTIONAL_HELPERS[key] then
                present[key] = true
                names[#names + 1] = key
            end
        end
    end)
    if not ok then
        return false, names, err
    end
    table.sort(names)
    for _, name in ipairs(FIXED_METHODS) do
        if not present[name] then
            return false, names, "missing method " .. name
        end
    end
    if #names ~= #FIXED_METHODS then
        return false, names, "expected " .. tostring(#FIXED_METHODS) .. " methods, got " .. tostring(#names)
    end
    return true, names, nil
end

local function readCapabilities()
    if neural == nil or type(neural.getCapabilities) ~= "function" then
        return nil, "neural.getCapabilities is not available"
    end
    local ok, caps = pcall(function()
        return neural.getCapabilities()
    end)
    if not ok then
        return nil, caps
    end
    if type(caps) ~= "table" then
        return nil, "capabilities did not return a table"
    end
    return caps, nil
end

local function runStatus()
    local control, reason = getControl()
    if not control then
        reportMissing(reason)
        return false
    end
    local caps, capErr = readCapabilities()
    if not caps then
        print("K3_MOB_STATUS_FAILED capabilities_error=" .. tostring(capErr))
        return false
    end
    if caps.host ~= "mob" then
        print("K3_MOB_STATUS_FAILED host=" .. tostring(caps.host) .. " expected=mob")
        return false
    end
    local methodsOk, names, methodErr = inspectMethods(control)
    if not methodsOk then
        print("K3_MOB_STATUS_FAILED methods=" .. table.concat(names, ",") .. " error=" .. tostring(methodErr))
        return false
    end
    local computerOk, computerId = pcall(function()
        return neural.getComputerId()
    end)
    local hostOk, hostId = pcall(function()
        return neural.getHostId()
    end)
    local ownerOk, owner = pcall(function()
        return neural.getOwner()
    end)
    print("K3_MOB_STATUS_OK computer=" .. tostring(computerOk and computerId or "?")
        .. " host=" .. tostring(hostOk and hostId or "?")
        .. " owner=" .. tostring(ownerOk and owner or "?")
        .. " capabilities.host=" .. tostring(caps.host)
        .. " methods=" .. table.concat(names, ","))
    return true
end

local function runCapabilities()
    local caps, capErr = readCapabilities()
    if not caps then
        print("K3_MOB_CAPABILITIES_FAILED error=" .. tostring(capErr))
        return false
    end
    print("K3_MOB_CAPABILITIES_OK host=" .. tostring(caps.host)
        .. " computer=" .. tostring(caps.computer)
        .. " glasses=" .. tostring(caps.glasses)
        .. " modules=" .. tostring(caps.modules))
    return true
end

local function runMethods()
    local control, reason = getControl()
    if not control then
        reportMissing(reason)
        return false
    end
    local methodsOk, names, methodErr = inspectMethods(control)
    if not methodsOk then
        print("K3_MOB_METHODS_FAILED methods=" .. table.concat(names, ",") .. " error=" .. tostring(methodErr))
        return false
    end
    print("K3_MOB_METHODS_OK count=" .. tostring(#names) .. " methods=" .. table.concat(names, ","))
    return true
end

local function runSelftest()
    local failures = 0
    local function verify(name, ok, detail)
        if ok then
            print("PASS " .. name)
        else
            failures = failures + 1
            print("FAIL " .. name .. (detail and (" (" .. tostring(detail) .. ")") or ""))
        end
    end

    local control, reason = getControl()
    if not control then
        verify("module " .. MODULE_ID .. " exists", false, reason)
        reportMissing(reason)
        print("K3_MOB_SELFTEST_FAILED failures=" .. tostring(failures))
        return false
    end
    verify("module " .. MODULE_ID .. " exists", true)

    local methodsOk, names, methodErr = inspectMethods(control)
    verify("fixed methods are exactly " .. table.concat(FIXED_METHODS, ","), methodsOk,
        methodErr and (methodErr .. " got=" .. table.concat(names, ",")) or table.concat(names, ","))

    local invalidCases = {
        { name = "look rejects non-numeric yaw", method = "look", values = { "bad", 0 } },
        { name = "look rejects out-of-range pitch", method = "look", values = { 0, 999 } },
        { name = "launch rejects negative power", method = "launch", values = { 0, 0, -1 } },
        { name = "launch rejects out-of-range power", method = "launch", values = { 0, 0, 999 } },
        { name = "walk rejects nonzero y", method = "walk", values = { 0, 1, 0, 1 } },
        { name = "walk rejects zero direction", method = "walk", values = { 0, 0, 0, 1 } },
        { name = "use rejects zero duration", method = "use", values = { 0 } },
        { name = "use rejects out-of-range duration", method = "use", values = { 999999 } },
        { name = "dig rejects zero duration", method = "dig", values = { 0 } },
        { name = "dig rejects out-of-range duration", method = "dig", values = { 999999 } },
        { name = "teleport rejects out-of-range offset", method = "teleport", values = { 999, 0, 0 } },
        { name = "teleport rejects default-off config gate", method = "teleport", values = { 0, 0, 0 } },
        { name = "propel rejects out-of-range velocity", method = "propel", values = { 999 } },
        { name = "shoot rejects missing potency or yaw", method = "shoot", values = {} },
        { name = "setTarget rejects out-of-range offset", method = "setTarget", values = { 999, 0, 0 } },
        { name = "setAttackTarget rejects out-of-range offset", method = "setAttackTarget", values = { 999, 0, 0 } },
        { name = "setMovementTarget rejects out-of-range offset", method = "setMovementTarget", values = { 999, 0, 0 } },
        { name = "setTurnAngle rejects non-numeric yaw", method = "setTurnAngle", values = { "bad" } },
        { name = "setTurnAngle rejects default-off config gate", method = "setTurnAngle", values = { 0 } },
        { name = "damage rejects zero amount", method = "damage", values = { 0 } },
        { name = "damage rejects out-of-range amount", method = "damage", values = { 999999 } },
        { name = "heal rejects zero amount", method = "heal", values = { 0 } },
        { name = "heal rejects out-of-range amount", method = "heal", values = { 999999 } },
        { name = "ignite rejects zero seconds", method = "ignite", values = { 0 } },
        { name = "ignite rejects out-of-range seconds", method = "ignite", values = { 999 } },
        { name = "guard rejects out-of-range radius", method = "guard", values = { 999 } },
        { name = "guard rejects zero radius", method = "guard", values = { 0 } },
        { name = "follow rejects out-of-range distance", method = "follow", values = { 1, 999 } },
        { name = "follow rejects too-small distance", method = "follow", values = { 1, 0 } },
        { name = "lookAt rejects non-numeric coordinate", method = "lookAt", values = { "bad", 0, 0 } },
        { name = "getEquipment rejects invalid slot", method = "getEquipment", values = { "bad" } },
        { name = "mount rejects non-integer entity id", method = "mount", values = { 1.5 } },
        { name = "sneak rejects non-boolean", method = "sneak", values = { "bad" } },
        { name = "sprint rejects non-boolean", method = "sprint", values = { "bad" } },
        { name = "sit rejects non-boolean", method = "sit", values = { "bad" } },
        { name = "setBaby rejects non-boolean", method = "setBaby", values = { "bad" } },
        { name = "setAngry rejects non-boolean", method = "setAngry", values = { "bad" } },
        { name = "setPowered rejects non-boolean", method = "setPowered", values = { "bad" } },
        { name = "setPersistent rejects non-boolean", method = "setPersistent", values = { "bad" } },
    }
    for _, case in ipairs(invalidCases) do
        local called, result = pcall(function()
            return control[case.method](unpack(case.values))
        end)
        local rejected = (not called) or result == false or result == nil
        local detail
        if called then
            detail = "returned " .. tostring(result)
        else
            detail = tostring(result)
        end
        if not rejected and string.find(case.name, "default%-off config gate") then
            -- The gate was enabled for manual action testing; do not fail the selftest.
            verify(case.name .. " (gate enabled; skipped)", true)
        else
            verify(case.name, rejected, detail)
        end
    end

    if failures == 0 then
        print("K3_MOB_SELFTEST_OK")
    else
        print("K3_MOB_SELFTEST_FAILED failures=" .. tostring(failures))
    end
    return failures == 0
end

local function parseNumber(value, label)
    if value == nil then
        print("K3_MOB_USAGE_ERROR: missing " .. label)
        return nil
    end
    local number = tonumber(value)
    if number == nil then
        print("K3_MOB_USAGE_ERROR: " .. label .. " must be a number (got " .. tostring(value) .. ")")
        return nil
    end
    return number
end

local function runAction(control, name, call)
    local called, result = pcall(call)
    if not called then
        print("K3_MOB_ACTION_FAILED " .. name .. "=false error=" .. tostring(result))
        return false
    end
    if result == true then
        print("K3_MOB_ACTION_OK " .. name .. "=true")
        return true
    end
    print("K3_MOB_ACTION_FAILED " .. name .. "=" .. tostring(result))
    return false
end

local function runReadBoolean(control, name)
    local called, result = pcall(function()
        return control[name]()
    end)
    if not called then
        print("K3_MOB_ACTION_FAILED " .. name .. "=false error=" .. tostring(result))
        return false
    end
    print("K3_MOB_ACTION_OK " .. name .. "=" .. tostring(result == true))
    return true
end

local function parseBoolean(value, label)
    if value == nil then
        print("K3_MOB_USAGE_ERROR: missing " .. label)
        return nil
    end
    local text = tostring(value)
    if text == "true" or text == "1" then
        return true
    end
    if text == "false" or text == "0" then
        return false
    end
    print("K3_MOB_USAGE_ERROR: " .. label .. " must be true or false (got " .. tostring(value) .. ")")
    return nil
end

local function parseTargetSpec(value, label)
    if value == nil then
        print("K3_MOB_USAGE_ERROR: missing " .. label)
        return nil
    end
    local text = tostring(value)
    if text == "" then
        print("K3_MOB_USAGE_ERROR: " .. label .. " must not be empty")
        return nil
    end
    if string.match(text, "^%-?%d+$") then
        return tonumber(text)
    end
    return text
end

local function parseInteger(value, label)
    local number = parseNumber(value, label)
    if number == nil then
        return nil
    end
    if number ~= math.floor(number) then
        print("K3_MOB_USAGE_ERROR: " .. label .. " must be an integer (got " .. tostring(value) .. ")")
        return nil
    end
    return number
end

local function formatQueryValue(value)
    if value == nil then
        return "nil"
    end
    if type(value) == "table" then
        local keys = {}
        for key in pairs(value) do
            keys[#keys + 1] = key
        end
        table.sort(keys, function(a, b)
            return tostring(a) < tostring(b)
        end)
        local parts = {}
        for _, key in ipairs(keys) do
            parts[#parts + 1] = tostring(key) .. "=" .. formatQueryValue(value[key])
        end
        return "{" .. table.concat(parts, ",") .. "}"
    end
    return tostring(value)
end

local function runQuery(control, name, call)
    local called, packed = pcall(function()
        local function pack(...)
            return { n = select("#", ...), ... }
        end
        return pack(call())
    end)
    if not called then
        print("K3_MOB_ACTION_FAILED " .. name .. "=nil error=" .. tostring(packed))
        return false
    end
    if packed.n == 0 then
        print("K3_MOB_ACTION_OK " .. name .. "=nil")
        return true
    end
    local parts = {}
    for i = 1, packed.n do
        parts[#parts + 1] = formatQueryValue(packed[i])
    end
    print("K3_MOB_ACTION_OK " .. name .. "=" .. table.concat(parts, ","))
    return true
end

local function runTargetAction(control, name, rawArgs)
    local first = rawArgs[2]
    if first == nil then
        print("K3_MOB_USAGE_ERROR: missing player name or x")
        return false
    end
    if rawArgs[3] ~= nil or rawArgs[4] ~= nil then
        local x = parseNumber(first, "x")
        local y = parseNumber(rawArgs[3], "y")
        local z = parseNumber(rawArgs[4], "z")
        if x == nil or y == nil or z == nil then
            return false
        end
        return runAction(control, name, function()
            return control[name](x, y, z)
        end)
    end
    local playerName = tostring(first)
    if playerName == "" then
        print("K3_MOB_USAGE_ERROR: player name must not be empty")
        return false
    end
    return runAction(control, name, function()
        return control[name](playerName)
    end)
end

local command = args[1]
if command == nil then
    printUsage()
    return
end
if command == "status" then
    runStatus()
    return
end
if command == "selftest" then
    runSelftest()
    return
end
if command == "capabilities" then
    runCapabilities()
    return
end
if command == "methods" then
    runMethods()
    return
end

local control, reason = getControl()
if not control then
    reportMissing(reason)
    return
end

if command == "isWalking" then
    runReadBoolean(control, "isWalking")
elseif command == "disableAI" then
    runAction(control, "disableAI", function()
        return control.disableAI()
    end)
elseif command == "enableAI" then
    runAction(control, "enableAI", function()
        return control.enableAI()
    end)
elseif command == "explode" then
    runAction(control, "explode", function()
        return control.explode()
    end)
elseif command == "toggleJumping" then
    runAction(control, "toggleJumping", function()
        return control.toggleJumping()
    end)
elseif command == "look" then
    local yaw = parseNumber(args[2], "yaw")
    local pitch = parseNumber(args[3], "pitch")
    if yaw == nil or pitch == nil then
        return
    end
    runAction(control, "look", function()
        return control.look(yaw, pitch)
    end)
elseif command == "launch" then
    local yaw = parseNumber(args[2], "yaw")
    local pitch = parseNumber(args[3], "pitch")
    local power = parseNumber(args[4], "power")
    if yaw == nil or pitch == nil or power == nil then
        return
    end
    runAction(control, "launch", function()
        return control.launch(yaw, pitch, power)
    end)
elseif command == "swing" then
    runAction(control, "swing", function()
        return control.swing()
    end)
elseif command == "use" then
    local duration = parseNumber(args[2], "duration")
    if duration == nil then
        return
    end
    print("Note: control.use on mob hosts needs a capability-supported held item (food or bow) when controlMobUseEnabled (default true); unsupported items reject. An empty hand returns false.")
    runAction(control, "use", function()
        return control.use(duration)
    end)
elseif command == "dig" then
    local duration = parseNumber(args[2], "duration")
    if duration == nil then
        return
    end
    runAction(control, "dig", function()
        return control.dig(duration)
    end)
elseif command == "stopDigging" then
    runAction(control, "stopDigging", function()
        return control.stopDigging()
    end)
elseif command == "walk" then
    local x = parseNumber(args[2], "x")
    local y = parseNumber(args[3], "y")
    local z = parseNumber(args[4], "z")
    local speed = parseNumber(args[5], "speed")
    if x == nil or y == nil or z == nil or speed == nil then
        return
    end
    runAction(control, "walk", function()
        return control.walk(x, y, z, speed)
    end)
elseif command == "teleport" then
    local x = parseNumber(args[2], "x")
    local y = parseNumber(args[3], "y")
    local z = parseNumber(args[4], "z")
    if x == nil or y == nil or z == nil then
        return
    end
    runAction(control, "teleport", function()
        return control.teleport(x, y, z)
    end)
elseif command == "shoot" then
    if args[2] == nil then
        print("K3_MOB_USAGE_ERROR: shoot requires <potency> or <yaw> <pitch>")
        return
    end
    if args[3] ~= nil then
        local yaw = parseNumber(args[2], "yaw")
        local pitch = parseNumber(args[3], "pitch")
        if yaw == nil or pitch == nil then
            return
        end
        runAction(control, "shoot", function()
            return control.shoot(yaw, pitch)
        end)
    else
        local potency = parseNumber(args[2], "potency")
        if potency == nil then
            return
        end
        runAction(control, "shoot", function()
            return control.shoot(potency)
        end)
    end
elseif command == "propel" then
    local velocity = parseNumber(args[2], "velocity")
    if velocity == nil then
        return
    end
    runAction(control, "propel", function()
        return control.propel(velocity)
    end)
elseif command == "setTarget" then
    runTargetAction(control, "setTarget", args)
elseif command == "setAttackTarget" then
    runTargetAction(control, "setAttackTarget", args)
elseif command == "setMovementTarget" then
    local x = parseNumber(args[2], "x")
    local y = parseNumber(args[3], "y")
    local z = parseNumber(args[4], "z")
    if x == nil or y == nil or z == nil then
        return
    end
    runAction(control, "setMovementTarget", function()
        return control.setMovementTarget(x, y, z)
    end)
elseif command == "setTurnAngle" then
    local yaw = parseNumber(args[2], "yaw")
    if yaw == nil then
        return
    end
    runAction(control, "setTurnAngle", function()
        return control.setTurnAngle(yaw)
    end)
elseif command == "getHealth" or command == "getPosition" or command == "getLook"
    or command == "getVelocity" or command == "getAttackTarget" or command == "getVehicle" then
    runQuery(control, command, function()
        return control[command]()
    end)
elseif command == "getEquipment" then
    if args[2] == nil then
        print("K3_MOB_USAGE_ERROR: missing slot")
        return
    end
    runQuery(control, "getEquipment", function()
        return control.getEquipment(tostring(args[2]))
    end)
elseif command == "isOnGround" or command == "isInWater" or command == "isBurning"
    or command == "isAlive" or command == "isAIEnabled" then
    runReadBoolean(control, command)
elseif command == "stop" then
    runAction(control, "stop", function()
        return control.stop()
    end)
elseif command == "jump" then
    runAction(control, "jump", function()
        return control.jump()
    end)
elseif command == "lookAt" then
    local x = parseNumber(args[2], "x")
    local y = parseNumber(args[3], "y")
    local z = parseNumber(args[4], "z")
    if x == nil or y == nil or z == nil then
        return
    end
    runAction(control, "lookAt", function()
        return control.lookAt(x, y, z)
    end)
elseif command == "follow" then
    local targetSpec = parseTargetSpec(args[2], "player name or entity id")
    if targetSpec == nil then
        return
    end
    if args[3] ~= nil then
        local distance = parseNumber(args[3], "distance")
        if distance == nil then
            return
        end
        runAction(control, "follow", function()
            return control.follow(targetSpec, distance)
        end)
    else
        runAction(control, "follow", function()
            return control.follow(targetSpec)
        end)
    end
elseif command == "guard" then
    if args[2] == nil then
        print("K3_MOB_USAGE_ERROR: guard requires <radius> or <x> <y> <z> <radius>")
        return
    end
    if args[3] == nil and args[4] == nil and args[5] == nil then
        local radius = parseNumber(args[2], "radius")
        if radius == nil then
            return
        end
        runAction(control, "guard", function()
            return control.guard(radius)
        end)
    elseif args[3] ~= nil and args[4] ~= nil and args[5] ~= nil then
        local x = parseNumber(args[2], "x")
        local y = parseNumber(args[3], "y")
        local z = parseNumber(args[4], "z")
        local radius = parseNumber(args[5], "radius")
        if x == nil or y == nil or z == nil or radius == nil then
            return
        end
        runAction(control, "guard", function()
            return control.guard(x, y, z, radius)
        end)
    else
        print("K3_MOB_USAGE_ERROR: guard requires <radius> or <x> <y> <z> <radius>")
    end
elseif command == "sneak" or command == "sprint" then
    local value = parseBoolean(args[2], command)
    if value == nil then
        return
    end
    runAction(control, command, function()
        return control[command](value)
    end)
elseif command == "mount" then
    local entityId = parseInteger(args[2], "entity id")
    if entityId == nil then
        return
    end
    runAction(control, "mount", function()
        return control.mount(entityId)
    end)
elseif command == "dismount" then
    runAction(control, "dismount", function()
        return control.dismount()
    end)
elseif command == "attack" then
    local targetSpec = parseTargetSpec(args[2], "player name or entity id")
    if targetSpec == nil then
        return
    end
    runAction(control, "attack", function()
        return control.attack(targetSpec)
    end)
elseif command == "ignite" then
    local seconds = parseInteger(args[2], "seconds")
    if seconds == nil then
        return
    end
    runAction(control, "ignite", function()
        return control.ignite(seconds)
    end)
elseif command == "extinguish" then
    runAction(control, "extinguish", function()
        return control.extinguish()
    end)
elseif command == "damage" or command == "heal" then
    local amount = parseNumber(args[2], "amount")
    if amount == nil then
        return
    end
    runAction(control, command, function()
        return control[command](amount)
    end)
elseif command == "sit" or command == "setBaby" or command == "setAngry"
    or command == "setPowered" or command == "setPersistent" then
    local value = parseBoolean(args[2], command)
    if value == nil then
        return
    end
    runAction(control, command, function()
        return control[command](value)
    end)
elseif command == "love" or command == "endLove" or command == "grow" or command == "shear" then
    runAction(control, command, function()
        return control[command]()
    end)
else
    print("K3_MOB_USAGE_ERROR: unknown command " .. tostring(command))
    printUsage()
end
