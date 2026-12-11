-- Compass turtle upgrade: report the turtle's facing direction.
local compass = peripheral.wrap("left")
print("facing:", compass.getFacing())
