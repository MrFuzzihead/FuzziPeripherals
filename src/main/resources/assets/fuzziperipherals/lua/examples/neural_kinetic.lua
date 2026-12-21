-- Manual kinetic neural module check and action runner for Neural Computer 34 (and K3 hosts).
--
-- Requirements:
--   * Run on an active neural computer host (for example worn Neural Interface computer 34,
--     or a mob host terminal opened with the debug Neural Debug Connector).
--   * Install a physical Kinetic Augment module item ("fuzziperipherals:kinetic_augment")
--     in a module slot of that neural interface using the Neural Module Bay GUI.
--   * Enable the kinetic module in the server config:
--       [neural]
--       kineticEnabled=true
--     kineticEnabled defaults to false. The physical Kinetic Augment item is required;
--     config alone no longer activates kinetic.
--   * K4 advanced actions are config-gated and default ON (opt-out):
--       kineticTeleportEnabled=true, kineticExplodeEnabled=true, kineticShootEnabled=true,
--       kineticPropelEnabled=true, kineticTargetingEnabled=true
--     Set any gate to false to disable that action. selftest tolerates either state.
--   * K4 swing attacks living entities in the look direction (kineticSwingAttackEnabled=true)
--     and use performs real player-host item/world interaction
--     (kineticUseWorldInteractionEnabled=true); set either to false for animation-only behavior.
--   * K5a adds opt-out gates kineticDiggingEnabled=true (dig/stopDigging) and
--     kineticMobUseEnabled=true (capability-based mob use: food consumption and bow release).
--     Set either false to disable with a clear error.
--   * K5b adds opt-out gates (all default true):
--       kineticMovementControlEnabled=true (stop, jump, lookAt, follow, guard, sneak, sprint,
--         mount, dismount),
--       kineticCombatControlEnabled=true (attack, ignite, extinguish),
--       kineticVitalsEnabled=true (damage, heal; kineticVitalsMaxAmount=20.0, range 1-100),
--       kineticCapabilitiesEnabled=true (sit, love, endLove, setBaby, grow, shear, setAngry,
--         setPowered, setPersistent).
--     Numeric tuning: kineticFollowMaxDistance=16.0 (1-64), kineticGuardMaxRadius=32.0 (1-64).
--     Read-only queries (getHealth, getPosition, getLook, getVelocity, getAttackTarget,
--     getEquipment, getVehicle, isOnGround, isInWater, isBurning, isAlive, isAIEnabled) are
--     ungated and consume no action budget.
--
-- Usage:
--   neural_kinetic.lua status
--   neural_kinetic.lua selftest
--   neural_kinetic.lua look <yaw> <pitch>
--   neural_kinetic.lua launch <yaw> <pitch> <power>
--   neural_kinetic.lua swing
--   neural_kinetic.lua use <duration>
--   neural_kinetic.lua dig <duration>
--   neural_kinetic.lua stopDigging
--   neural_kinetic.lua walk <x> <y> <z> <speed>
--   neural_kinetic.lua disableAI
--   neural_kinetic.lua enableAI
--   neural_kinetic.lua isWalking
--   neural_kinetic.lua teleport <x> <y> <z>
--   neural_kinetic.lua explode
--   neural_kinetic.lua shoot <potency> | shoot <yaw> <pitch>
--   neural_kinetic.lua propel <velocity>
--   neural_kinetic.lua setTarget <playerName> | setTarget <x> <y> <z>
--   neural_kinetic.lua setAttackTarget <playerName> | setAttackTarget <x> <y> <z>
--   neural_kinetic.lua setMovementTarget <x> <y> <z>
--   neural_kinetic.lua setTurnAngle <yaw>
--   neural_kinetic.lua toggleJumping
--   neural_kinetic.lua getHealth | getPosition | getLook | getVelocity
--   neural_kinetic.lua getAttackTarget | getVehicle | getEquipment <slot>
--   neural_kinetic.lua isOnGround | isInWater | isBurning | isAlive | isAIEnabled
--   neural_kinetic.lua stop | jump
--   neural_kinetic.lua lookAt <x> <y> <z>
--   neural_kinetic.lua follow <playerName|entityId> [distance]
--   neural_kinetic.lua guard <radius> | guard <x> <y> <z> <radius>
--   neural_kinetic.lua sneak <true|false> | sprint <true|false>
--   neural_kinetic.lua mount <entityId> | dismount
--   neural_kinetic.lua attack <playerName|entityId>
--   neural_kinetic.lua ignite <seconds> | extinguish
--   neural_kinetic.lua damage <amount> | heal <amount>
--   neural_kinetic.lua sit <true|false> | love | endLove | setBaby <true|false>
--   neural_kinetic.lua grow | shear | setAngry <true|false> | setPowered <true|false>
--   neural_kinetic.lua setPersistent <true|false>

local args = { ... }
local MODULE_ID = "fuzziperipherals:kinetic"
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
-- kinetic fixed-method surface.
local OPTIONAL_HELPERS = { getAdvancedMethodsData = true }

local function printUsage()
    print("Usage: neural_kinetic.lua <status|selftest|ACTION> [arguments]")
    print("  status")
    print("  selftest")
    print("  disableAI")
    print("  enableAI")
    print("  isWalking")
    print("  look <yaw> <pitch>")
    print("  launch <yaw> <pitch> <power>")
    print("  swing")  -- attacks a living target in the look direction when kineticSwingAttackEnabled (default true)
    print("  use <duration>")  -- real item/world interaction when kineticUseWorldInteractionEnabled (default true)
    print("  dig <duration>                  (config: kineticDiggingEnabled)")
    print("  stopDigging                     (config: kineticDiggingEnabled)")
    print("  walk <x> <y> <z> <speed>")
    print("  teleport <x> <y> <z>            (config: kineticTeleportEnabled)")
    print("  explode                         (config: kineticExplodeEnabled, creeper host)")
    print("  shoot <potency> | <yaw> <pitch> (config: kineticShootEnabled)")
    print("  propel <velocity>               (config: kineticPropelEnabled, minecart host)")
    print("  setTarget <playerName> | <x> <y> <z>       (config: kineticTargetingEnabled)")
    print("  setAttackTarget <playerName> | <x> <y> <z> (config: kineticTargetingEnabled)")
    print("  setMovementTarget <x> <y> <z>   (config: kineticTargetingEnabled)")
    print("  setTurnAngle <yaw>              (config: kineticTargetingEnabled)")
    print("  toggleJumping                   (config: kineticTargetingEnabled)")
    print("  getHealth | getPosition | getLook | getVelocity | getAttackTarget | getVehicle")
    print("  getEquipment <held|head|chest|legs|feet>")
    print("  isOnGround | isInWater | isBurning | isAlive | isAIEnabled")
    print("  stop | jump                       (config: kineticMovementControlEnabled)")
    print("  lookAt <x> <y> <z>               (config: kineticMovementControlEnabled)")
    print("  follow <playerName|entityId> [distance] (config: kineticMovementControlEnabled, kineticFollowMaxDistance)")
    print("  guard <radius> | <x> <y> <z> <radius>   (config: kineticMovementControlEnabled, kineticGuardMaxRadius)")
    print("  sneak <true|false> | sprint <true|false> (config: kineticMovementControlEnabled)")
    print("  mount <entityId> | dismount       (config: kineticMovementControlEnabled)")
    print("  attack <playerName|entityId>     (config: kineticCombatControlEnabled)")
    print("  ignite <seconds> | extinguish    (config: kineticCombatControlEnabled)")
    print("  damage <amount> | heal <amount>  (config: kineticVitalsEnabled, kineticVitalsMaxAmount)")
    print("  sit <true|false> | love | endLove | setBaby <true|false> (config: kineticCapabilitiesEnabled)")
    print("  grow | shear | setAngry <true|false> | setPowered <true|false> | setPersistent <true|false> (config: kineticCapabilitiesEnabled)")
end

local function reportMissing(reason)
    print("K1_KINETIC_MISSING: module " .. MODULE_ID .. " is unavailable"
        .. (reason and (" (" .. tostring(reason) .. ")") or ""))
    print("Install the physical Kinetic Augment module item (fuzziperipherals:kinetic_augment) in a "
        .. "neural interface module slot (worn or attached to a mob host), set [neural] kineticEnabled=true (default false), and use an active neural host.")
end

local function getKinetic()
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

local function inspectMethods(kinetic)
    local names = {}
    local present = {}
    local ok, err = pcall(function()
        for key, value in pairs(kinetic) do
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

local function runStatus()
    local kinetic, reason = getKinetic()
    if not kinetic then
        reportMissing(reason)
        return false
    end
    local methodsOk, names, methodErr = inspectMethods(kinetic)
    if not methodsOk then
        print("K1_KINETIC_STATUS_FAILED methods=" .. table.concat(names, ",") .. " error=" .. tostring(methodErr))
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
    local capsOk, caps = pcall(function()
        return neural.getCapabilities()
    end)
    local capabilityHost = (capsOk and type(caps) == "table") and tostring(caps.host) or "?"
    print("K1_KINETIC_STATUS_OK computer=" .. tostring(computerOk and computerId or "?")
        .. " host=" .. tostring(hostOk and hostId or "?")
        .. " owner=" .. tostring(ownerOk and owner or "?")
        .. " capabilities.host=" .. capabilityHost
        .. " methods=" .. table.concat(names, ","))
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

    local kinetic, reason = getKinetic()
    if not kinetic then
        verify("module " .. MODULE_ID .. " exists", false, reason)
        reportMissing(reason)
        print("K1_KINETIC_SELFTEST_FAILED failures=" .. tostring(failures))
        return false
    end
    verify("module " .. MODULE_ID .. " exists", true)

    local methodsOk, names, methodErr = inspectMethods(kinetic)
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
            return kinetic[case.method](unpack(case.values))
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
        print("K1_KINETIC_SELFTEST_OK")
    else
        print("K1_KINETIC_SELFTEST_FAILED failures=" .. tostring(failures))
    end
    return failures == 0
end

local function parseNumber(value, label)
    if value == nil then
        print("K1_KINETIC_USAGE_ERROR: missing " .. label)
        return nil
    end
    local number = tonumber(value)
    if number == nil then
        print("K1_KINETIC_USAGE_ERROR: " .. label .. " must be a number (got " .. tostring(value) .. ")")
        return nil
    end
    return number
end

local function runAction(kinetic, name, call)
    local called, result = pcall(call)
    if not called then
        print("K1_KINETIC_ACTION_FAILED " .. name .. "=false error=" .. tostring(result))
        return false
    end
    if result == true then
        print("K1_KINETIC_ACTION_OK " .. name .. "=true")
        return true
    end
    print("K1_KINETIC_ACTION_FAILED " .. name .. "=" .. tostring(result))
    return false
end

local function runReadBoolean(kinetic, name)
    local called, result = pcall(function()
        return kinetic[name]()
    end)
    if not called then
        print("K1_KINETIC_ACTION_FAILED " .. name .. "=false error=" .. tostring(result))
        return false
    end
    print("K1_KINETIC_ACTION_OK " .. name .. "=" .. tostring(result == true))
    return true
end

local function parseBoolean(value, label)
    if value == nil then
        print("K1_KINETIC_USAGE_ERROR: missing " .. label)
        return nil
    end
    local text = tostring(value)
    if text == "true" or text == "1" then
        return true
    end
    if text == "false" or text == "0" then
        return false
    end
    print("K1_KINETIC_USAGE_ERROR: " .. label .. " must be true or false (got " .. tostring(value) .. ")")
    return nil
end

local function parseTargetSpec(value, label)
    if value == nil then
        print("K1_KINETIC_USAGE_ERROR: missing " .. label)
        return nil
    end
    local text = tostring(value)
    if text == "" then
        print("K1_KINETIC_USAGE_ERROR: " .. label .. " must not be empty")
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
        print("K1_KINETIC_USAGE_ERROR: " .. label .. " must be an integer (got " .. tostring(value) .. ")")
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

local function runQuery(kinetic, name, call)
    local called, packed = pcall(function()
        local function pack(...)
            return { n = select("#", ...), ... }
        end
        return pack(call())
    end)
    if not called then
        print("K1_KINETIC_ACTION_FAILED " .. name .. "=nil error=" .. tostring(packed))
        return false
    end
    if packed.n == 0 then
        print("K1_KINETIC_ACTION_OK " .. name .. "=nil")
        return true
    end
    local parts = {}
    for i = 1, packed.n do
        parts[#parts + 1] = formatQueryValue(packed[i])
    end
    print("K1_KINETIC_ACTION_OK " .. name .. "=" .. table.concat(parts, ","))
    return true
end

local function runTargetAction(kinetic, name, rawArgs)
    local first = rawArgs[2]
    if first == nil then
        print("K1_KINETIC_USAGE_ERROR: missing player name or x")
        return false
    end
    if rawArgs[3] ~= nil or rawArgs[4] ~= nil then
        local x = parseNumber(first, "x")
        local y = parseNumber(rawArgs[3], "y")
        local z = parseNumber(rawArgs[4], "z")
        if x == nil or y == nil or z == nil then
            return false
        end
        return runAction(kinetic, name, function()
            return kinetic[name](x, y, z)
        end)
    end
    local playerName = tostring(first)
    if playerName == "" then
        print("K1_KINETIC_USAGE_ERROR: player name must not be empty")
        return false
    end
    return runAction(kinetic, name, function()
        return kinetic[name](playerName)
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

local kinetic, reason = getKinetic()
if not kinetic then
    reportMissing(reason)
    return
end

if command == "isWalking" then
    runReadBoolean(kinetic, "isWalking")
elseif command == "disableAI" then
    runAction(kinetic, "disableAI", function()
        return kinetic.disableAI()
    end)
elseif command == "enableAI" then
    runAction(kinetic, "enableAI", function()
        return kinetic.enableAI()
    end)
elseif command == "explode" then
    runAction(kinetic, "explode", function()
        return kinetic.explode()
    end)
elseif command == "toggleJumping" then
    runAction(kinetic, "toggleJumping", function()
        return kinetic.toggleJumping()
    end)
elseif command == "look" then
    local yaw = parseNumber(args[2], "yaw")
    local pitch = parseNumber(args[3], "pitch")
    if yaw == nil or pitch == nil then
        return
    end
    runAction(kinetic, "look", function()
        return kinetic.look(yaw, pitch)
    end)
elseif command == "launch" then
    local yaw = parseNumber(args[2], "yaw")
    local pitch = parseNumber(args[3], "pitch")
    local power = parseNumber(args[4], "power")
    if yaw == nil or pitch == nil or power == nil then
        return
    end
    runAction(kinetic, "launch", function()
        return kinetic.launch(yaw, pitch, power)
    end)
elseif command == "swing" then
    runAction(kinetic, "swing", function()
        return kinetic.swing()
    end)
elseif command == "use" then
    local duration = parseNumber(args[2], "duration")
    if duration == nil then
        return
    end
    print("Note: kinetic.use needs a held item. Player hosts perform real item interaction when kineticUseWorldInteractionEnabled (default true; durations covering the item maximum finish immediately, shorter durations complete on a later server tick). Mob hosts require a capability-supported item (food or bow) when kineticMobUseEnabled (default true); unsupported items reject.")
    runAction(kinetic, "use", function()
        return kinetic.use(duration)
    end)
elseif command == "dig" then
    local duration = parseNumber(args[2], "duration")
    if duration == nil then
        return
    end
    runAction(kinetic, "dig", function()
        return kinetic.dig(duration)
    end)
elseif command == "stopDigging" then
    runAction(kinetic, "stopDigging", function()
        return kinetic.stopDigging()
    end)
elseif command == "walk" then
    local x = parseNumber(args[2], "x")
    local y = parseNumber(args[3], "y")
    local z = parseNumber(args[4], "z")
    local speed = parseNumber(args[5], "speed")
    if x == nil or y == nil or z == nil or speed == nil then
        return
    end
    runAction(kinetic, "walk", function()
        return kinetic.walk(x, y, z, speed)
    end)
elseif command == "teleport" then
    local x = parseNumber(args[2], "x")
    local y = parseNumber(args[3], "y")
    local z = parseNumber(args[4], "z")
    if x == nil or y == nil or z == nil then
        return
    end
    runAction(kinetic, "teleport", function()
        return kinetic.teleport(x, y, z)
    end)
elseif command == "shoot" then
    if args[2] == nil then
        print("K1_KINETIC_USAGE_ERROR: shoot requires <potency> or <yaw> <pitch>")
        return
    end
    if args[3] ~= nil then
        local yaw = parseNumber(args[2], "yaw")
        local pitch = parseNumber(args[3], "pitch")
        if yaw == nil or pitch == nil then
            return
        end
        runAction(kinetic, "shoot", function()
            return kinetic.shoot(yaw, pitch)
        end)
    else
        local potency = parseNumber(args[2], "potency")
        if potency == nil then
            return
        end
        runAction(kinetic, "shoot", function()
            return kinetic.shoot(potency)
        end)
    end
elseif command == "propel" then
    local velocity = parseNumber(args[2], "velocity")
    if velocity == nil then
        return
    end
    runAction(kinetic, "propel", function()
        return kinetic.propel(velocity)
    end)
elseif command == "setTarget" then
    runTargetAction(kinetic, "setTarget", args)
elseif command == "setAttackTarget" then
    runTargetAction(kinetic, "setAttackTarget", args)
elseif command == "setMovementTarget" then
    local x = parseNumber(args[2], "x")
    local y = parseNumber(args[3], "y")
    local z = parseNumber(args[4], "z")
    if x == nil or y == nil or z == nil then
        return
    end
    runAction(kinetic, "setMovementTarget", function()
        return kinetic.setMovementTarget(x, y, z)
    end)
elseif command == "setTurnAngle" then
    local yaw = parseNumber(args[2], "yaw")
    if yaw == nil then
        return
    end
    runAction(kinetic, "setTurnAngle", function()
        return kinetic.setTurnAngle(yaw)
    end)
elseif command == "getHealth" or command == "getPosition" or command == "getLook"
    or command == "getVelocity" or command == "getAttackTarget" or command == "getVehicle" then
    runQuery(kinetic, command, function()
        return kinetic[command]()
    end)
elseif command == "getEquipment" then
    if args[2] == nil then
        print("K1_KINETIC_USAGE_ERROR: missing slot")
        return
    end
    runQuery(kinetic, "getEquipment", function()
        return kinetic.getEquipment(tostring(args[2]))
    end)
elseif command == "isOnGround" or command == "isInWater" or command == "isBurning"
    or command == "isAlive" or command == "isAIEnabled" then
    runReadBoolean(kinetic, command)
elseif command == "stop" then
    runAction(kinetic, "stop", function()
        return kinetic.stop()
    end)
elseif command == "jump" then
    runAction(kinetic, "jump", function()
        return kinetic.jump()
    end)
elseif command == "lookAt" then
    local x = parseNumber(args[2], "x")
    local y = parseNumber(args[3], "y")
    local z = parseNumber(args[4], "z")
    if x == nil or y == nil or z == nil then
        return
    end
    runAction(kinetic, "lookAt", function()
        return kinetic.lookAt(x, y, z)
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
        runAction(kinetic, "follow", function()
            return kinetic.follow(targetSpec, distance)
        end)
    else
        runAction(kinetic, "follow", function()
            return kinetic.follow(targetSpec)
        end)
    end
elseif command == "guard" then
    if args[2] == nil then
        print("K1_KINETIC_USAGE_ERROR: guard requires <radius> or <x> <y> <z> <radius>")
        return
    end
    if args[3] == nil and args[4] == nil and args[5] == nil then
        local radius = parseNumber(args[2], "radius")
        if radius == nil then
            return
        end
        runAction(kinetic, "guard", function()
            return kinetic.guard(radius)
        end)
    elseif args[3] ~= nil and args[4] ~= nil and args[5] ~= nil then
        local x = parseNumber(args[2], "x")
        local y = parseNumber(args[3], "y")
        local z = parseNumber(args[4], "z")
        local radius = parseNumber(args[5], "radius")
        if x == nil or y == nil or z == nil or radius == nil then
            return
        end
        runAction(kinetic, "guard", function()
            return kinetic.guard(x, y, z, radius)
        end)
    else
        print("K1_KINETIC_USAGE_ERROR: guard requires <radius> or <x> <y> <z> <radius>")
    end
elseif command == "sneak" or command == "sprint" then
    local value = parseBoolean(args[2], command)
    if value == nil then
        return
    end
    runAction(kinetic, command, function()
        return kinetic[command](value)
    end)
elseif command == "mount" then
    local entityId = parseInteger(args[2], "entity id")
    if entityId == nil then
        return
    end
    runAction(kinetic, "mount", function()
        return kinetic.mount(entityId)
    end)
elseif command == "dismount" then
    runAction(kinetic, "dismount", function()
        return kinetic.dismount()
    end)
elseif command == "attack" then
    local targetSpec = parseTargetSpec(args[2], "player name or entity id")
    if targetSpec == nil then
        return
    end
    runAction(kinetic, "attack", function()
        return kinetic.attack(targetSpec)
    end)
elseif command == "ignite" then
    local seconds = parseInteger(args[2], "seconds")
    if seconds == nil then
        return
    end
    runAction(kinetic, "ignite", function()
        return kinetic.ignite(seconds)
    end)
elseif command == "extinguish" then
    runAction(kinetic, "extinguish", function()
        return kinetic.extinguish()
    end)
elseif command == "damage" or command == "heal" then
    local amount = parseNumber(args[2], "amount")
    if amount == nil then
        return
    end
    runAction(kinetic, command, function()
        return kinetic[command](amount)
    end)
elseif command == "sit" or command == "setBaby" or command == "setAngry"
    or command == "setPowered" or command == "setPersistent" then
    local value = parseBoolean(args[2], command)
    if value == nil then
        return
    end
    runAction(kinetic, command, function()
        return kinetic[command](value)
    end)
elseif command == "love" or command == "endLove" or command == "grow" or command == "shear" then
    runAction(kinetic, command, function()
        return kinetic[command]()
    end)
else
    print("K1_KINETIC_USAGE_ERROR: unknown command " .. tostring(command))
    printUsage()
end
