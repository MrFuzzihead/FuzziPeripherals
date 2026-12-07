-- Feeder turtle upgrade (id 409). Put a valid breeding item in the selected slot.
local feeder = peripheral.wrap("left")

local fed = 0
while feeder.feed() do
  fed = fed + 1
end

print("fed " .. fed .. " animal(s)")
