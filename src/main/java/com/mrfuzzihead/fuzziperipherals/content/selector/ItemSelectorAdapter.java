package com.mrfuzzihead.fuzziperipherals.content.selector;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.item.ItemStack;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Optionals;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;
import com.mrfuzzihead.fuzziperipherals.core.converter.LuaTypeConverter;
import com.mrfuzzihead.fuzziperipherals.core.generic.InventoryAdapter;

import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IComputerAccess;

@Asynchronous
@PeripheralTypeId("item_selector")
@FeatureGroup("fuzziperipherals-item-selector")
public final class ItemSelectorAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileItemSelector.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_item_selector";
    }

    @Override
    public java.util.Set<String> getAdditionalTypes() {
        java.util.Set<String> types = new java.util.LinkedHashSet<>();
        types.add("openperipheral_selector");
        return types;
    }

    @Override
    public void attach(Object target, IComputerAccess computer) {
        if (target instanceof TileItemSelector) {
            ((TileItemSelector) target).attach(computer);
        }
    }

    @Override
    public void detach(Object target, IComputerAccess computer) {
        if (target instanceof TileItemSelector) {
            ((TileItemSelector) target).detach(computer);
        }
    }

    @ScriptCallable(
        name = "getSlot",
        description = "Get the display item in a 1-based slot as an item table, or nil when empty.",
        returnTypes = { ReturnType.TABLE })
    public Map<Object, Object> getSlot(TileItemSelector selector,
        @Arg(name = "slot", description = "Slot from 1 to 9.") int slot) throws LuaException {
        checkSlot(slot);
        ItemStack stack = selector.getDisplay(slot - 1);
        return stack == null ? null : InventoryAdapter.itemDetail(stack);
    }

    @ScriptCallable(
        name = "getSlots",
        description = "Get the non-empty display slots as a table keyed by 1-based slot number.",
        returnTypes = { ReturnType.TABLE })
    public Map<Integer, Map<Object, Object>> getSlots(TileItemSelector selector) {
        Map<Integer, Map<Object, Object>> result = new LinkedHashMap<>();
        for (int i = 0; i < TileItemSelector.SLOTS; i++) {
            ItemStack stack = selector.getDisplay(i);
            if (stack != null) {
                result.put(i + 1, InventoryAdapter.itemDetail(stack));
            }
        }
        return result;
    }

    @ScriptCallable(
        name = "setSlot",
        description = "Set or clear one display slot. The item is copied and shown at stack size 1; the held item and display inventory are never consumed.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean setSlot(TileItemSelector selector, @Arg(name = "slot", description = "Slot from 1 to 9.") int slot,
        @Optionals @Arg(
            name = "item",
            description = "Item table to display, or nil to clear.",
            isNullable = true) ItemStack item)
        throws LuaException {
        checkSlot(slot);
        selector.setDisplay(slot - 1, item);
        return true;
    }

    @ScriptCallable(
        name = "setSlots",
        description = "Replace all nine display slots from a 1-based slot-to-item table. Missing entries clear their slots.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean setSlots(TileItemSelector selector,
        @Arg(name = "items", description = "Table of whole-number slot keys (1-9) to item tables.") Map<?, ?> items)
        throws LuaException {
        ItemStack[] next = new ItemStack[TileItemSelector.SLOTS];
        if (items != null) {
            for (Map.Entry<?, ?> entry : items.entrySet()) {
                int slot = parseSlotKey(entry.getKey());
                Object value = entry.getValue();
                if (value != null) {
                    next[slot - 1] = (ItemStack) LuaTypeConverter.fromLua(value, ItemStack.class, "items", true);
                }
            }
        }
        selector.setDisplays(next);
        return true;
    }

    @ScriptCallable(name = "clear", description = "Clear every display slot.", returnTypes = { ReturnType.BOOLEAN })
    public boolean clear(TileItemSelector selector) {
        selector.clearDisplay();
        return true;
    }

    @ScriptCallable(
        name = "getGridSize",
        description = "Current visible grid size: 0 empty, 1 for one item in slot 1, 2 for 2x2 (slots 1/2/4/5), 3 for 3x3.",
        returnTypes = { ReturnType.NUMBER })
    public int getGridSize(TileItemSelector selector) {
        return selector.getGridSize();
    }

    private static int parseSlotKey(Object raw) throws LuaException {
        if (!(raw instanceof Number)) {
            throw new LuaException("Slot keys must be whole numbers between 1 and 9");
        }
        double value = ((Number) raw).doubleValue();
        if (Double.isNaN(value) || Double.isInfinite(value)
            || value < 1.0D
            || value > 9.0D
            || value != Math.rint(value)) {
            throw new LuaException("Slot keys must be whole numbers between 1 and 9");
        }
        return (int) value;
    }

    private static void checkSlot(int slot) throws LuaException {
        if (slot < 1 || slot > TileItemSelector.SLOTS) {
            throw new LuaException("Slot must be between 1 and 9");
        }
    }
}
