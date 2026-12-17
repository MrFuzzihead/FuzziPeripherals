-- Draw a small sample surface on a linked glasses host.
local host = peripheral.find("glasses_debug") or glasses
if not host then
    print("No glasses host. Bind glasses to this computer or enable the debug host.")
    return
end

local users = host.getUsers()
print("glasses:", host.getGuid(), "users:", #users)
local surface = host.getGlobalSurface()
surface.clear()
surface.addText(8, 8, "Glasses example", 0xFFFFFF)
surface.addBox(8, 24, 120, 28, 0x224466)
surface.addLine(8, 64, 128, 64, 0x44CC88)
surface.addItemIcon(8, 72, "minecraft:diamond")

if #users > 0 then
    local private = host.getPrivateSurface(users[1].name)
    if private then
        private.clear()
        private.addText(8, 96, "private: " .. users[1].name, 0x66DDFF)
    end
end

host.sync()
print("surface objects:", #surface.getAllIds())
print("Open the wireless keyboard capture screen to send input.")
