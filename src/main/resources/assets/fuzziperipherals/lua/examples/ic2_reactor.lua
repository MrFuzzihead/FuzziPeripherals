-- IC2 nuclear reactor.
local reactor = peripheral.wrap("left")

print("heat:", reactor.getHeat(), "/", reactor.getMaxHeat())
print("EU output:", reactor.getEUOutput())
print("active:", reactor.isActive())
