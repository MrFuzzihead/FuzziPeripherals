-- IC2 heat and kinetic source capacity.
local source = peripheral.wrap("left")

print("heat:", source.getMaxHeat("north"))
print("kinetic:", source.getMaxKineticEnergy("up"))
