-- IC2 electric machine. Place the computer next to an electric furnace or macerator.
local machine = peripheral.wrap("left")

print("running:", machine.isRunning())
print("progress:", machine.getProgress() .. "%")
print("EU:", machine.getEnergy(), "/", machine.getEnergyCapacity())
