-- Inspect the target of the first attached tool manipulator.
local tool = peripheral.find("tool_manipulator")
if not tool then
    print("No tool manipulator attached")
    return
end

print("tool manipulator:", peripheral.getName(tool))
local target = tool.getTarget()
if not target then
    print("No target")
elseif target.type == "block" then
    print("block:", target.name, target.meta, "protected=" .. tostring(target.protected))
    print("canUse:", tostring(tool.canUse()))
    print("canSwing:", tostring(tool.canSwing()))
else
    print("entity:", target.entityType, target.displayName)
    print("canUse:", tostring(tool.canUse()))
    print("canSwing:", tostring(tool.canSwing()))
end
