-- Manual K1 kinetic neural module check and action runner for Neural Computer 34.
--
-- Requirements:
--   * Run on an active worn neural interface computer (for example computer 34).
--   * Install a physical Kinetic Augment module item ("fuzziperipherals:kinetic_augment")
--     in a module slot of that neural interface using the Neural Module Bay GUI.
--   * Enable the kinetic module in the server config:
--       [neural]
--       kineticEnabled=true
--     kineticEnabled defaults to false. The physical Kinetic Augment item is required;
--     config alone no longer activates kinetic.
--
-- Usage:
--   neural_kinetic.lua status
--   neural_kinetic.lua selftest
--   neural_kinetic.lua look <yaw> <pitch>
--   neural_kinetic.lua launch <yaw> <pitch> <power>
--   neural_kinetic.lua swing
--   neural_kinetic.lua use <duration>
--   neural_kinetic.lua walk <x> <y> <z> <speed>

local args = { ... }
local MODULE_ID = "fuzziperipherals:kinetic"
local FIXED_METHODS = { "launch", "look", "swing", "use", "walk" }
-- The shared adapter docs helper may be present when server docs are enabled; it is not part of the
-- kinetic fixed-method surface.
local OPTIONAL_HELPERS = { getAdvancedMethodsData = true }

local function printUsage()
    print("Usage: neural_kinetic.lua <status|selftest|look|launch|swing|use|walk> [arguments]")
    print("  status")
    print("  selftest")
    print("  look <yaw> <pitch>")
    print("  launch <yaw> <pitch> <power>")
    print("  swing")
    print("  use <duration>")
    print("  walk <x> <y> <z> <speed>")
end

local function reportMissing(reason)
    print("K1_KINETIC_MISSING: module " .. MODULE_ID .. " is unavailable"
        .. (reason and (" (" .. tostring(reason) .. ")") or ""))
    print("Install the physical Kinetic Augment module item (fuzziperipherals:kinetic_augment) in a "
        .. "neural interface module slot, set [neural] kineticEnabled=true (default false), and wear the active neural interface.")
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
    print("K1_KINETIC_STATUS_OK computer=" .. tostring(computerOk and computerId or "?")
        .. " host=" .. tostring(hostOk and hostId or "?")
        .. " owner=" .. tostring(ownerOk and owner or "?")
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
    verify("fixed methods are exactly launch,look,swing,use,walk", methodsOk,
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
        verify(case.name, rejected, detail)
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

if command == "look" then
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
    print("Note: kinetic.use requires a held item; an empty hand returns false.")
    runAction(kinetic, "use", function()
        return kinetic.use(duration)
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
else
    print("K1_KINETIC_USAGE_ERROR: unknown command " .. tostring(command))
    printUsage()
end
