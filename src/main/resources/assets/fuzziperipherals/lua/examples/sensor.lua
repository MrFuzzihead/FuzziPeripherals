-- Example: read every sensor on the computer.
os.loadAPI("/fuzzip/multiperipheral")
local sensors = multiperipheral.new():types("sensor")
for _, ids in ipairs(sensors.getEntityIds("mob")) do
    for _, id in ipairs(ids) do
        print(id)
    end
end
