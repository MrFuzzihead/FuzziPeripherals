-- ME Bridge block (AE2). Attach it to an AE2 network and wrap it from a computer.
local bridge = peripheral.wrap("left")

print("stored stone:", bridge.getAvailableItemCount("minecraft:stone"))
for _, entry in ipairs(bridge.listItems()) do
  print(entry.name, entry.amount)
end

print("energy:", bridge.getEnergy())
print("cells:", bridge.getCellCount())
