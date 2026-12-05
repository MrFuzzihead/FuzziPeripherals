local selector = peripheral.find("item_selector")
if not selector then
    error("No item selector attached")
end

selector.setSlot(1, { name = "minecraft:stone" })
selector.setSlot(2, { name = "minecraft:redstone" })
print("grid:", selector.getGridSize())

local event, slot = os.pullEvent("slot_click")
print("clicked slot:", slot)
