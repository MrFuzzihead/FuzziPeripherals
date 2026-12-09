-- Sign reader turtle upgrade: read the sign ahead.
local reader = peripheral.wrap("left")
for line, text in pairs(reader.read() or {}) do
    print(line, text)
end
