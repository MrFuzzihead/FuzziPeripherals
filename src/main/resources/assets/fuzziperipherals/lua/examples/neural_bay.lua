-- Manual K2 Neural Peripheral Bay check and hardware runner for Neural Computer 34.
--
-- Requirements:
--   * Run on an active worn neural interface computer (for example computer 34).
--   * Install a physical Peripheral Bay module item ("fuzziperipherals:peripheral_bay")
--     in a module slot of that neural interface using the Neural Module Bay GUI.
--   * Enable the neural module on the server:
--       [neural]
--       enabled=true
--     Keep fuzziperipherals:peripheral_bay allowed by moduleAllowlist/moduleDenylist.
--   * The Peripheral Bay accepts detached-safe hardware items (sensor, debug peripheral,
--     environment sensor, player interface and wireless/ender modems). Install hardware in
--     the bay hardware slots before using list/call/methods. status and selftest do not
--     require any installed hardware.
--
-- Usage:
--   neural_bay.lua status
--   neural_bay.lua selftest
--   neural_bay.lua count
--   neural_bay.lua list
--   neural_bay.lua methods <selector>
--   neural_bay.lua call <selector> <method> [args...]
--
-- Selector is a 1-based hardware index or a peripheral type name (for example 1 or "sensor").
-- Numeric arguments to call are converted with tonumber; other arguments remain strings.

local args = { ... }
local MODULE_ID = "fuzziperipherals:peripheral_bay"
local FIXED_METHODS = { "list", "wrap" }
-- The shared adapter docs helper may be present when server docs are enabled; it is not part
-- of the Peripheral Bay fixed-method surface.
local OPTIONAL_HELPERS = { getAdvancedMethodsData = true }

local function printUsage()
    print("Usage: neural_bay.lua <status|selftest|count|list|methods|call> [arguments]")
    print("  status")
    print("  selftest")
    print("  count")
    print("  list")
    print("  methods <selector>")
    print("  call <selector> <method> [args...]")
end

local function reportMissing(reason)
    print("K2_PERIPHERAL_BAY_MISSING: module " .. MODULE_ID .. " is unavailable"
        .. (reason and (" (" .. tostring(reason) .. ")") or ""))
    print("Install a Peripheral Bay module item (fuzziperipherals:peripheral_bay) in a neural "
        .. "interface module slot, enable the neural interface/config ([neural] enabled=true), "
        .. "and ensure " .. MODULE_ID .. " is allowed.")
end

local function getBay()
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
        return nil, "disabled or not installed"
    end
    return result
end

local function inspectMethods(handle, required, optional)
    local names = {}
    local present = {}
    local ok, err = pcall(function()
        for key, value in pairs(handle) do
            if type(key) == "string" and type(value) == "function" and not (optional and optional[key]) then
                present[key] = true
                names[#names + 1] = key
            end
        end
    end)
    if not ok then
        return false, names, err
    end
    table.sort(names)
    for _, name in ipairs(required) do
        if not present[name] then
            return false, names, "missing method " .. name
        end
    end
    for _, name in ipairs(names) do
        local expected = false
        for _, fixed in ipairs(required) do
            if name == fixed then
                expected = true
                break
            end
        end
        if not expected then
            return false, names, "unexpected method " .. name
        end
    end
    return true, names, nil
end

local function parseSelector(value)
    if value == nil then
        return nil
    end
    local number = tonumber(value)
    if number ~= nil then
        return number
    end
    return value
end

local function formatValue(value, depth)
    local kind = type(value)
    if kind == "nil" then
        return "nil"
    end
    if kind == "table" then
        if (depth or 0) >= 3 then
            return "{table}"
        end
        local parts = {}
        local count = 0
        local ok, err = pcall(function()
            for key, entry in pairs(value) do
                count = count + 1
                if count > 32 then
                    parts[#parts + 1] = "..."
                    break
                end
                parts[#parts + 1] = tostring(key) .. "=" .. formatValue(entry, (depth or 0) + 1)
            end
        end)
        if not ok then
            return "{table:" .. tostring(err) .. "}"
        end
        table.sort(parts)
        return "{" .. table.concat(parts, ", ") .. "}"
    end
    local ok, text = pcall(tostring, value)
    if not ok then
        return "<" .. kind .. ">"
    end
    return tostring(text)
end

local function runStatus()
    local bay, reason = getBay()
    if not bay then
        reportMissing(reason)
        return false
    end
    local methodsOk, names, methodErr = inspectMethods(bay, FIXED_METHODS, OPTIONAL_HELPERS)
    if not methodsOk then
        print("K2_PERIPHERAL_BAY_STATUS_FAILED methods=" .. table.concat(names, ",")
            .. " error=" .. tostring(methodErr))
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
    print("K2_PERIPHERAL_BAY_STATUS_OK computer=" .. tostring(computerOk and computerId or "?")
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

    local bay, reason = getBay()
    if not bay then
        verify("module " .. MODULE_ID .. " exists", false, reason)
        reportMissing(reason)
        print("K2_PERIPHERAL_BAY_SELFTEST_FAILED failures=" .. tostring(failures))
        return false
    end
    verify("module " .. MODULE_ID .. " exists", true)

    local methodsOk, names, methodErr = inspectMethods(bay, FIXED_METHODS, OPTIONAL_HELPERS)
    verify("fixed methods are exactly list,wrap", methodsOk,
        methodErr and (methodErr .. " got=" .. table.concat(names, ",")) or table.concat(names, ","))

    local invalidSelectors = {
        { name = "wrap rejects selector 0", selector = 0 },
        { name = "wrap rejects selector 999", selector = 999 },
        { name = "wrap rejects missing type", selector = "missing_type" },
    }
    for _, case in ipairs(invalidSelectors) do
        local called, result = pcall(function()
            return bay.wrap(case.selector)
        end)
        verify(case.name, not called, called and ("returned " .. tostring(result)) or nil)
    end

    if failures == 0 then
        print("K2_PERIPHERAL_BAY_SELFTEST_OK")
    else
        print("K2_PERIPHERAL_BAY_SELFTEST_FAILED failures=" .. tostring(failures))
    end
    return failures == 0
end

local function bayList(bay)
    local called, entries = pcall(function()
        return bay.list()
    end)
    if not called then
        print("K2_PERIPHERAL_BAY_LIST_FAILED error=" .. tostring(entries))
        return nil
    end
    if type(entries) ~= "table" then
        print("K2_PERIPHERAL_BAY_LIST_FAILED error=list returned " .. type(entries))
        return nil
    end
    return entries
end

local function printEntries(entries)
    local count = 0
    for _, entry in ipairs(entries) do
        count = count + 1
        if type(entry) == "table" then
            print(tostring(entry.index or count), tostring(entry.type or "?"), tostring(entry.name or "?"))
        else
            print(tostring(count), formatValue(entry, 0))
        end
    end
    return count
end

local function runCount(bay)
    local entries = bayList(bay)
    if not entries then
        return false
    end
    local count = printEntries(entries)
    print("K2_PERIPHERAL_BAY_COUNT count=" .. tostring(count))
    return true
end

local function runList(bay)
    local entries = bayList(bay)
    if not entries then
        return false
    end
    local count = printEntries(entries)
    print("K2_PERIPHERAL_BAY_LIST_OK count=" .. tostring(count))
    return true
end

local function runMethods(bay, selectorValue)
    local selector = parseSelector(selectorValue)
    if selector == nil then
        print("K2_PERIPHERAL_BAY_USAGE_ERROR: methods requires a selector")
        return false
    end
    local called, wrapped = pcall(function()
        return bay.wrap(selector)
    end)
    if not called or wrapped == nil then
        print("K2_PERIPHERAL_BAY_METHODS_FAILED selector=" .. tostring(selector)
            .. " error=" .. tostring(wrapped))
        return false
    end
    local names = {}
    local ok, err = pcall(function()
        for key, value in pairs(wrapped) do
            if type(key) == "string" and type(value) == "function" then
                names[#names + 1] = key
            end
        end
    end)
    if not ok then
        print("K2_PERIPHERAL_BAY_METHODS_FAILED selector=" .. tostring(selector)
            .. " error=" .. tostring(err))
        return false
    end
    table.sort(names)
    for _, name in ipairs(names) do
        print(name)
    end
    print("K2_PERIPHERAL_BAY_METHODS_OK count=" .. tostring(#names))
    return true
end

local function runCall(bay, selectorValue, methodName, rawArgs)
    local selector = parseSelector(selectorValue)
    if selector == nil or methodName == nil then
        print("K2_PERIPHERAL_BAY_USAGE_ERROR: call requires <selector> <method> [args...]")
        return false
    end
    local called, wrapped = pcall(function()
        return bay.wrap(selector)
    end)
    if not called or wrapped == nil then
        print("K2_PERIPHERAL_BAY_CALL_FAILED method=" .. tostring(methodName)
            .. " selector=" .. tostring(selector) .. " error=" .. tostring(wrapped))
        return false
    end
    local method = nil
    local lookupOk, lookupErr = pcall(function()
        method = wrapped[methodName]
    end)
    if not lookupOk or type(method) ~= "function" then
        print("K2_PERIPHERAL_BAY_CALL_FAILED method=" .. tostring(methodName)
            .. " error=" .. tostring(lookupOk and ("missing method " .. tostring(methodName)) or lookupErr))
        return false
    end
    local callArgs = {}
    for i, value in ipairs(rawArgs) do
        local number = tonumber(value)
        if number ~= nil then
            callArgs[i] = number
        else
            callArgs[i] = value
        end
    end
    local packed = { pcall(function()
        return method(unpack(callArgs))
    end) }
    if not packed[1] then
        print("K2_PERIPHERAL_BAY_CALL_FAILED method=" .. tostring(methodName)
            .. " error=" .. tostring(packed[2]))
        return false
    end
    local count = #packed - 1
    if count <= 0 then
        print("result=nil (0 results)")
    elseif count == 1 then
        print("result=" .. formatValue(packed[2], 0) .. " type=" .. type(packed[2]))
    else
        for i = 2, #packed do
            print("result[" .. tostring(i - 1) .. "]=" .. formatValue(packed[i], 0)
                .. " type=" .. type(packed[i]))
        end
    end
    print("K2_PERIPHERAL_BAY_CALL_OK method=" .. tostring(methodName))
    return true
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

local bay, reason = getBay()
if not bay then
    reportMissing(reason)
    return
end

if command == "count" then
    runCount(bay)
elseif command == "list" then
    runList(bay)
elseif command == "methods" then
    runMethods(bay, args[2])
elseif command == "call" then
    local tail = {}
    for i = 4, #args do
        tail[#tail + 1] = args[i]
    end
    runCall(bay, args[2], args[3], tail)
else
    print("K2_PERIPHERAL_BAY_USAGE_ERROR: unknown command " .. tostring(command))
    printUsage()
end
