-- Dispenser turtle upgrade (id 412). The selected slot is used by default.
local dispenser = peripheral.wrap("left")

if dispenser.canDispense() then
  print("dispensed: " .. tostring(dispenser.dispense()))
else
  print("no dispenser behavior in the selected slot")
end
