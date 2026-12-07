-- Inspect the first attached teleporter anchor.
-- Run with the argument "teleport" to jump the turtle in front to link 1.
local args = { ... }
local anchor = peripheral.find("teleporter")
if not anchor then
    print("No teleporter attached")
    return
end

print("teleporter:", peripheral.getName(anchor))
print("links:", anchor.getLinkCount() .. "/" .. anchor.getMaxLinks())
for index, link in pairs(anchor.getLinks()) do
    print(index, link.name, link.dim, link.x, link.y, link.z)
end
print("cost(1):", anchor.getTeleportCost(1))
print("canTeleport(1):", tostring(anchor.canTeleport(1)))

if args[1] == "teleport" then
    local ok, result = pcall(anchor.teleport, 1)
    print("teleport:", ok, result)
else
    print("Run with argument 'teleport' to jump link 1")
end
