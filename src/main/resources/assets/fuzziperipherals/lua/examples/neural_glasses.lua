-- Draw a small sample HUD from a linked neural interface computer.
if not neural or type(neural.getComputerId) ~= "function" then
    print("No neural API on this computer.")
    print("Run this example on an active neural interface computer.")
    return
end
if not glasses or type(glasses.getGuid) ~= "function" then
    print("No glasses API on this computer.")
    print("Bind glasses to the neural interface, then run this example again.")
    return
end

local bound = neural.isBoundToGlasses()
print("glasses bound:", bound)
if not bound then
    print("No glasses are bound to this neural computer. Bind glasses to the interface first.")
    return
end

local ok, err = pcall(function()
    local terminal = glasses.getGuid()
    local users = glasses.getUsers() or {}
    print("glasses terminal:", terminal)
    print("users:", #users)

    local surface = glasses.getGlobalSurface()
    surface.clear()
    surface.addText(8, 8, "Neural HUD example", 0xFFFFFF)
    surface.addBox(8, 24, 120, 28, 0x224466)
    surface.addText(16, 32, "neural", 0x66DDFF)
    surface.addLine(8, 64, 128, 64, 0x44CC88)

    if #users > 0 then
        local firstName = users[1].name or tostring(users[1])
        local private = glasses.getPrivateSurface(firstName)
        if private then
            private.clear()
            private.addText(8, 96, "private: " .. firstName, 0x66DDFF)
        end
    end

    glasses.sync()
    print("surface count:", #surface.getAllIds())
end)

if not ok then
    print("Glasses HUD setup failed: " .. tostring(err))
    return
end

print("Open the wireless keyboard capture screen to send input.")
print("Listen for glasses_attach to rebuild surfaces after binding changes.")
