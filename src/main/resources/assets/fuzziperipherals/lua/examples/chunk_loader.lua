-- Chunk Loader turtle upgrade (id 413). It has no methods.
local loader = peripheral.wrap("left")

if loader then
  print("chunk loader type: " .. loader.getType())
else
  print("no chunk loader on the left")
end
