-- Peripheral rack: list modules and wrap the first one.
local rack = peripheral.wrap("left")
for _, module in ipairs(rack.list()) do
    print(module.index, module.type, module.name)
end
local wrapped = rack.wrap(1)
if wrapped and wrapped.getSide then
    print(wrapped.getSide())
end
