-- IC2 crop tile.
local crop = peripheral.wrap("left")

print(crop.getName(), crop.getSize(), crop.getGrowth())
print("harvestable:", crop.canBeHarvested())
