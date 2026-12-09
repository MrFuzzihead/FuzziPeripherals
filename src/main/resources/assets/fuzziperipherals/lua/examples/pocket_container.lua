-- Pocket peripheral container: list and wrap contained pocket upgrades.
local pocket = peripheral.wrap("back")
for _, module in ipairs(pocket.list()) do
    print(module.index, module.type)
end
local wrapped = pocket.wrap("speaker")
if wrapped then
    print("speaker wrapped")
end
