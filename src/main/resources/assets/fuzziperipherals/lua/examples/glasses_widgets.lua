-- Interactive glasses widgets. Requires glasses.widgetsEnabled (default true).
local host = peripheral.find("glasses_debug") or glasses
if not host then
    print("No glasses host. Bind glasses to this computer or enable the debug host.")
    return
end

local surface = host.getGlobalSurface()
local ok, err = pcall(function()
    surface.clear()
    surface.addButtonWithId(1, 8, 8, 120, 24, "Click me", 0x224466)
    surface.addTextFieldWithId(2, 8, 38, 160, 22, "type here", 16, 0x223344)
    surface.addFrameWithId(3, 8, 68, 180, 70)
end)
if not ok then
    print("Glasses widgets unavailable: " .. tostring(err))
    return
end

host.sync()
print("Click the button or text field in the wireless keyboard capture screen.")
print("Listening for glasses_widget_* events for 30 seconds...")
local timer = os.startTimer(30)
while true do
    local event, p1, p2, p3, p4, p5, p6 = os.pullEvent()
    if event == "glasses_widget_click" then
        print("click:", p4, p5, p4 == 2 and "text field" or "button")
    elseif event == "glasses_widget_focus" or event == "glasses_widget_blur" then
        print(event, p4, p5)
    elseif event == "glasses_widget_text" or event == "glasses_widget_submit" then
        print(event, p4, p5, p6)
    elseif event == "timer" and p1 == timer then
        break
    end
end

surface.clear()
host.sync()
print("widgets example finished")
