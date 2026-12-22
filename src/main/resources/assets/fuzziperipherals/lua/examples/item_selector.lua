-- Item Selector example.
-- The item_selector block is enabled by default ([item_selector] enabled=true).
-- Slots are ghost/display-only: stored stacks are copied and forced to count 1,
-- nothing is consumed, and breaking the block drops only the selector block.
local selector = peripheral.find("item_selector")
if not selector then
    print("No item selector attached. Place an item_selector block next to this computer.")
    return
end

local function showSlot(label, slot)
    local item = selector.getSlot(slot)
    if item then
        print(label .. " slot " .. slot .. ":", item.displayName or item.name, "qty=" .. tostring(item.qty or item.count))
    else
        print(label .. " slot " .. slot .. ": empty")
    end
end

-- Set two slots using item tables (id/name, count/qty and damage/dmg accepted).
print("setSlot:", selector.setSlot(1, { name = "minecraft:stone", count = 16 }))
print("setSlot:", selector.setSlot(2, { id = "minecraft:redstone", dmg = 0 }))

local grid = selector.getGridSize()
print("grid size:", grid, "(0 empty, 1 single slot 1, 2 for 2x2, 3 for 3x3)")

showSlot("readback", 1)
showSlot("readback", 2)

-- getSlots() is a sparse table keyed by 1-based slot number.
local slots = selector.getSlots()
for slot = 1, 9 do
    if slots[slot] then
        print("getSlots entry:", slot, slots[slot].displayName or slots[slot].name)
    end
end

-- slot_click(slot, name) fires when a player right-clicks a displayed slot.
-- For example: os.pullEvent("slot_click") returns the 1-based slot and the
-- computer attachment/peripheral name. Sneak-clicks and empty slots do not fire.
print("clear:", selector.clear())
print("grid after clear:", selector.getGridSize())
