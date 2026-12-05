package com.mrfuzzihead.fuzziperipherals.content.selector;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.Test;

import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IComputerAccess;

class ItemSelectorAdapterTest {

    private final ItemSelectorAdapter adapter = new ItemSelectorAdapter();

    @Test
    void getAndSetUseOneBasedSlots() throws Exception {
        TileItemSelector selector = new TileItemSelector();
        ItemStack stack = new ItemStack(new Item(), 16);
        assertTrue(adapter.setSlot(selector, 1, stack));
        assertEquals(1, adapter.getSlot(selector, 1).stackSize);
        assertEquals(
            1,
            adapter.getSlots(selector)
                .size());
        assertEquals(1, adapter.getGridSize(selector));
    }

    @Test
    void nilClearsAndClearRemovesAll() throws Exception {
        TileItemSelector selector = new TileItemSelector();
        adapter.setSlot(selector, 1, new ItemStack(new Item()));
        adapter.setSlot(selector, 1, null);
        assertNull(adapter.getSlot(selector, 1));

        adapter.setSlot(selector, 2, new ItemStack(new Item()));
        assertTrue(adapter.clear(selector));
        assertTrue(
            adapter.getSlots(selector)
                .isEmpty());
    }

    @Test
    void setSlotsReplacesMissingSlotsWithEmpty() throws Exception {
        TileItemSelector selector = new TileItemSelector();
        adapter.setSlot(selector, 1, new ItemStack(new Item()));
        Map<Integer, ItemStack> items = new LinkedHashMap<>();
        items.put(2, new ItemStack(new Item()));
        assertTrue(adapter.setSlots(selector, items));
        assertNull(adapter.getSlot(selector, 1));
        assertEquals(1, adapter.getSlot(selector, 2).stackSize);
        assertEquals(2, adapter.getGridSize(selector));
    }

    @Test
    void invalidSlotsAreRejected() {
        TileItemSelector selector = new TileItemSelector();
        assertThrows(LuaException.class, () -> adapter.getSlot(selector, 0));
        assertThrows(LuaException.class, () -> adapter.setSlot(selector, 10, null));
    }

    @Test
    void attachAndDetachControlSlotClickEvents() throws Exception {
        TileItemSelector selector = new TileItemSelector();
        IComputerAccess computer = mock(IComputerAccess.class);
        adapter.attach(selector, computer);
        adapter.setSlot(selector, 1, new ItemStack(new Item()));
        selector.fireSlotClick(0);
        verify(computer).queueEvent(eq("slot_click"), any(Object[].class));
        clearInvocations(computer);

        adapter.detach(selector, computer);
        selector.fireSlotClick(0);
        verify(computer, never()).queueEvent(eq("slot_click"), any(Object[].class));
    }

    @Test
    void exposesTheLegacySelectorType() {
        assertTrue(
            adapter.getAdditionalTypes()
                .contains("openperipheral_selector"));
        assertEquals("fuzziperipherals_item_selector", adapter.getSourceId());
        assertEquals(TileItemSelector.class, adapter.getTargetClass());
        assertFalse(
            adapter.getAdditionalTypes()
                .isEmpty());
    }
}
