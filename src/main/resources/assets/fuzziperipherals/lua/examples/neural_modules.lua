-- Inspect the K0 neural module discovery API on an active neural computer.
--
-- Usage:
--   neural_modules.lua
--   neural_modules.lua expect <module-id>
--
-- With no modules installed this still passes. With the optional expect argument it also
-- verifies that the named stable module ID is installed and returns a typed handle.
-- Run this example on an active neural interface computer (for example computer 34).
local function check(name, ok, detail)
    if ok then
        print("PASS " .. name .. (detail and (" (" .. tostring(detail) .. ")") or ""))
    else
        print("FAIL " .. name .. (detail and (" (" .. tostring(detail) .. ")") or ""))
    end
end

local failures = 0
local function verify(name, ok, detail)
    if not ok then
        failures = failures + 1
    end
    check(name, ok, detail)
end

print("K0 neural module discovery example")

if neural == nil then
    verify("neural API exists", false, "no neural global on this computer")
    print("K0_NEURAL_MODULES_FAILED failures=" .. tostring(failures))
    return
end

local requiredMethods = {
    "listModules",
    "hasModule",
    "getModule",
    "getComputerId",
    "getHostId",
    "getOwner",
    "getOwnerId",
    "getLabel",
    "setLabel",
    "isWorn",
    "isBoundToGlasses",
    "getBoundGlassesTerminal",
    "getCapabilities",
}
for _, name in ipairs(requiredMethods) do
    local readOk, value = pcall(function()
        return neural[name]
    end)
    verify("neural." .. name .. " is a function", readOk and type(value) == "function", readOk and nil or value)
end

local hostOk, computerId = pcall(function()
    return neural.getComputerId()
end)
verify("neural.getComputerId() succeeds", hostOk, hostOk and nil or computerId)
if hostOk then
    print("computer id: " .. tostring(computerId))
end

local ownerOk, owner = pcall(function()
    return neural.getOwner()
end)
verify("neural.getOwner() succeeds", ownerOk, ownerOk and nil or owner)
if ownerOk then
    print("owner: " .. tostring(owner))
end

local capabilitiesOk, capabilities = pcall(function()
    return neural.getCapabilities()
end)
verify("neural.getCapabilities() returns a table", capabilitiesOk and type(capabilities) == "table",
    capabilitiesOk and type(capabilities) or capabilities)
if capabilitiesOk and type(capabilities) == "table" then
    verify("capabilities.modules is true", capabilities.modules == true, tostring(capabilities.modules))
    print("capabilities.modules: " .. tostring(capabilities.modules))
end

local listOk, modules = pcall(function()
    return neural.listModules()
end)
verify("neural.listModules() succeeds", listOk, listOk and nil or modules)
if not listOk then
    print("K0_NEURAL_MODULES_FAILED failures=" .. tostring(failures))
    return
end
verify("neural.listModules() returns a table", type(modules) == "table", type(modules))
if type(modules) ~= "table" then
    print("K0_NEURAL_MODULES_FAILED failures=" .. tostring(failures))
    return
end

local listedCount = 0
local seen = {}
for _, id in ipairs(modules) do
    listedCount = listedCount + 1
    verify("module #" .. tostring(listedCount) .. " id is a string", type(id) == "string", type(id))
    if type(id) == "string" then
        verify("module id #" .. tostring(listedCount) .. " is unique", seen[id] == nil, id)
        seen[id] = true
    end
end
for key in pairs(modules) do
    verify("listModules entry key is a positive integer", type(key) == "number" and key >= 1 and key <= listedCount,
        tostring(key))
end
print("module count: " .. tostring(listedCount))
for i, id in ipairs(modules) do
    print("module " .. tostring(i) .. ": " .. tostring(id))
end

local repeatOk, modulesAgain = pcall(function()
    return neural.listModules()
end)
local deterministic = repeatOk and type(modulesAgain) == "table" and #modulesAgain == listedCount
if deterministic then
    for i = 1, listedCount do
        if modules[i] ~= modulesAgain[i] then
            deterministic = false
            break
        end
    end
end
verify("neural.listModules() repeats in deterministic order", deterministic)

for _, id in ipairs(modules) do
    if type(id) == "string" then
        local hasOk, has = pcall(function()
            return neural.hasModule(id)
        end)
        verify("hasModule(" .. id .. ") is true", hasOk and has == true, hasOk and tostring(has) or has)

        local getOk, handle = pcall(function()
            return neural.getModule(id)
        end)
        verify("getModule(" .. id .. ") returns a handle", getOk and handle ~= nil,
            getOk and type(handle) or handle)
    end
end

local missingId = "fuzziperipherals:k0_missing"
local missingHasOk, missingHas = pcall(function()
    return neural.hasModule(missingId)
end)
verify("hasModule unknown id is false", missingHasOk and missingHas == false,
    missingHasOk and tostring(missingHas) or missingHas)

local missingGetOk, missingHandle = pcall(function()
    return neural.getModule(missingId)
end)
verify("getModule unknown id is nil", missingGetOk and missingHandle == nil,
    missingGetOk and tostring(missingHandle) or missingHandle)

local args = { ... }
if args[1] == "expect" then
    local expected = args[2]
    verify("expect argument supplies a module id", type(expected) == "string", tostring(expected))
    if type(expected) == "string" then
        local expectedHasOk, expectedHas = pcall(function()
            return neural.hasModule(expected)
        end)
        verify("expected module " .. expected .. " is installed", expectedHasOk and expectedHas == true,
            expectedHasOk and tostring(expectedHas) or expectedHas)
        local expectedGetOk, expectedHandle = pcall(function()
            return neural.getModule(expected)
        end)
        verify("expected module " .. expected .. " returns a handle", expectedGetOk and expectedHandle ~= nil,
            expectedGetOk and type(expectedHandle) or expectedHandle)
    end
elseif args[1] ~= nil then
    print("usage: neural_modules.lua [expect <module-id>]")
end

if failures == 0 then
    print("K0_NEURAL_MODULES_OK modules=" .. tostring(listedCount))
else
    print("K0_NEURAL_MODULES_FAILED failures=" .. tostring(failures))
end
