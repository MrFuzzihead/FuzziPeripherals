-- Gardener turtle upgrade (id 418). Put bonemeal in the selected slot to fertilize.
local garden = peripheral.wrap("right")

print("front growth: " .. tostring(garden.getGrowth()) .. "%")
print("above growth: " .. tostring(garden.getGrowthUp()) .. "%")
print("below growth: " .. tostring(garden.getGrowthDown()) .. "%")
print("fertilized front: " .. tostring(garden.fertilize()))
