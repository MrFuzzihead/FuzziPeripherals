-- Inspect the first attached player interface without moving any items.
local iface = peripheral.find("player_interface")
if not iface then
    print("No player interface attached")
    return
end

print("player interface:", peripheral.getName(iface))
local names = iface.getPlayerNames()
for _, name in pairs(names) do
    print("online:", name, "card=" .. tostring(iface.hasPermission(name)))
end

local standing = iface.getStandingPlayer()
if standing then
    print("standing:", standing.name, standing.uuid)
else
    print("standing: none")
end

local player = names[1]
if player and iface.hasPermission(player) then
    local ok, inv = pcall(iface.getPlayerInv, player)
    if ok then
        print("main inventory size:", inv.getSize())
        print("first slot:", inv.getStackInSlot(1))
    else
        print("main inventory:", inv)
    end
end
