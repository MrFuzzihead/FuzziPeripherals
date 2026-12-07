-- Read the first attached environment sensor.
local sensor = peripheral.find("environment_sensor")
if not sensor then
    print("No environment sensor attached")
    return
end

print("environment sensor:", peripheral.getName(sensor))
print("biome:", sensor.getBiome())
print("weather:", sensor.getWeather())
print("temperature:", sensor.getTemp())
print("sky light:", sensor.getSkyLight())
print("block light:", sensor.getBlockLight())
print("dimension:", sensor.getDimension())
print("moon phase:", sensor.getMoonPhase())
print("sleeping:", tostring(sensor.isSleeping()))
