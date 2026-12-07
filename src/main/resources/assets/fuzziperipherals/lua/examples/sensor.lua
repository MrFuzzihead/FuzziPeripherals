-- Read the first attached sensor and print a small snapshot.
local sensor = peripheral.find("sensor")
if not sensor then
    print("No sensor attached")
    return
end

print("sensor:", peripheral.getName(sensor))
for _, player in pairs(sensor.getPlayers()) do
    print("player:", player)
end

local ids = sensor.getEntityIds("mob")
for index = 1, math.min(#ids, 5) do
    local data = sensor.getEntityData(ids[index], "mob")
    print("mob:", ids[index], data and data.name or "?")
end

local blocks = sensor.sonicScan()
for index = 1, math.min(#blocks, 5) do
    local block = blocks[index]
    print("block:", block.x, block.y, block.z, block.type, block.color)
end
