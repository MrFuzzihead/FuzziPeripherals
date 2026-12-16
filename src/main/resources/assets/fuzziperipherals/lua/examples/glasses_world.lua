-- World-space glasses objects. Requires glasses.worldEnabled (default true).
local host = peripheral.find("glasses_debug") or glasses
if not host then
    print("No glasses host. Bind glasses to this computer or enable the debug host.")
    return
end

local surface = host.getGlobalSurface()
local ok, err = pcall(function()
    surface.clear()
    local root = surface.addWorldRootWithId(1, 0.0, -0.15, 3.0, 0x224466)
    root.setInterpolation(4)
    local group = root.addGroupWithId(2, -0.45, 0.0, 0.0)
    local box = group.addBoxWithId(3, 0.0, 0.0, 0.0, 0.4, 0.4, 0.4, 0x4488CC, 0.9)
    box.setAnchor(1, 1, 1)
    local line = root.addLineWithId(4, 0.4, 0.0, 0.0, 1.1, 0.3, 0.0, 0xFFCC44, 0.05)
    line.setThickness(0.05)
    local frame = root.addFrameWithId(5, 0.0, 0.3, 0.0, 160, 90, 0.012, 0x223344, 0.8)
    frame.setTexture("fuzziperipherals:textures/gui/w3a_test.png")
    frame.setText("World example")
    frame.setBillboardMode(1)
    frame.setAnchor(1, 1, 0)
end)
if not ok then
    print("Glasses world objects unavailable: " .. tostring(err))
    return
end

host.sync()
print("Wearer-relative world scene synced.")
print("Use surface.addWorldAnchor(x, y, z, dimension) for a fixed world anchor.")
