-- Inspect the neural interface host bound to this computer.
if not neural or type(neural.getComputerId) ~= "function" then
    print("No neural API on this computer.")
    print("Run this example on an active neural interface computer.")
    return
end

local function show(name, value)
    if value == nil then
        value = "none"
    end
    print(name .. ": " .. tostring(value))
end

show("computer id", neural.getComputerId())
show("host id", neural.getHostId())
show("owner", neural.getOwner())
show("owner id", neural.getOwnerId())
show("label", neural.getLabel())
show("worn", neural.isWorn())
show("glasses bound", neural.isBoundToGlasses())
show("glasses terminal", neural.getBoundGlassesTerminal())

local capabilities = neural.getCapabilities() or {}
show("capabilities.host", capabilities.host)
show("capabilities.computer", capabilities.computer)
show("capabilities.glasses", capabilities.glasses)
show("capabilities.modules", capabilities.modules)

local args = { ... }
if args[1] == "setlabel" then
    local label = args[2] or "neural"
    local ok, result = pcall(neural.setLabel, label)
    if ok then
        print("set label: " .. tostring(result))
    else
        print("set label failed: " .. tostring(result))
    end
else
    print("Pass 'setlabel <name>' to update the label. The label is not changed by default.")
end
