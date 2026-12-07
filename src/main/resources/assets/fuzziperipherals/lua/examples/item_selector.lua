-- The item selector is currently deferred and disabled by default.
local selector = peripheral.find("item_selector")
if not selector then
    print("No item selector attached (the block is deferred and disabled by default)")
    return
end

selector.setSlot(1, { name = "minecraft:stone" })
selector.setSlot(2, { name = "minecraft:redstone" })
print("grid:", selector.getGridSize())
print("slots:", selector.getSlots())
