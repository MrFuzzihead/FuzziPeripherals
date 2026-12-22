package com.mrfuzzihead.fuzziperipherals.content.selector;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.mrfuzzihead.fuzziperipherals.core.converter.LuaTypeConverter;

import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IComputerAccess;

class ItemSelectorAdapterTest {

    private final ItemSelectorAdapter adapter = new ItemSelectorAdapter();

    private static Map<Object, Object> itemTable(String id, Object count, Object damage) {
        Map<Object, Object> table = new LinkedHashMap<>();
        table.put("id", id);
        if (count != null) {
            table.put("qty", count);
        }
        if (damage != null) {
            table.put("dmg", damage);
        }
        return table;
    }

    @Test
    void getAndSetUseOneBasedSlotsAndBooleanReturns() throws Exception {
        TileItemSelector selector = new TileItemSelector();
        ItemStack stack = new ItemStack(new Item(), 16);
        assertTrue(adapter.setSlot(selector, 1, stack));
        assertEquals(16, stack.stackSize, "caller stack is never consumed or mutated");
        assertEquals(
            1,
            adapter.getSlot(selector, 1)
                .get("count"));
        assertEquals(
            1,
            adapter.getSlot(selector, 1)
                .get("qty"));
        assertEquals(
            1,
            adapter.getSlots(selector)
                .size());
        assertEquals(1, adapter.getGridSize(selector));
    }

    @Test
    void getSlotEmitsFullItemTableWithOriginalAndCurrentAliases() throws Exception {
        TileItemSelector selector = new TileItemSelector();
        assertTrue(adapter.setSlot(selector, 1, TestSelectorItems.stack(TestSelectorItems.STONE, 4)));

        Map<Object, Object> slot = adapter.getSlot(selector, 1);
        assertEquals("fuzziperipherals:selector_test_stone", slot.get("id"));
        assertEquals("selector_test_stone", slot.get("name"));
        assertEquals("fuzziperipherals", slot.get("mod_id"));
        assertEquals(1, slot.get("qty"));
        assertEquals(0, slot.get("dmg"));
        assertEquals(1, slot.get("count"));
        assertEquals(0, slot.get("damage"));
        assertEquals("fuzziperipherals:selector_test_stone", slot.get("registryName"));
        assertEquals(slot.get("displayName"), slot.get("display_name"));
        assertNotNull(slot.get("display_name"));
        assertNotNull(slot.get("raw_name"));
        assertEquals(64, slot.get("max_size"));
        assertEquals(64, slot.get("maxStackSize"));

        @SuppressWarnings("unchecked")
        Map<Object, Object> converted = (Map<Object, Object>) LuaTypeConverter.toLua(slot);
        assertEquals("fuzziperipherals:selector_test_stone", converted.get("id"));
        assertEquals(1, converted.get("count"));
        assertEquals(0, converted.get("damage"));

        Map<Integer, Map<Object, Object>> all = adapter.getSlots(selector);
        assertEquals(1, all.size());
        assertTrue(all.containsKey(1));
        assertEquals(
            "fuzziperipherals:selector_test_stone",
            all.get(1)
                .get("id"));
    }

    @Test
    void nilClearsAndClearRemovesAll() throws Exception {
        TileItemSelector selector = new TileItemSelector();
        adapter.setSlot(selector, 1, new ItemStack(new Item()));
        assertTrue(adapter.setSlot(selector, 1, null));
        assertNull(adapter.getSlot(selector, 1));

        adapter.setSlot(selector, 2, new ItemStack(new Item()));
        assertTrue(adapter.clear(selector));
        assertNull(adapter.getSlot(selector, 2));
        assertTrue(
            adapter.getSlots(selector)
                .isEmpty());
        assertEquals(0, adapter.getGridSize(selector));
    }

    @Test
    void setSlotsReplacesMissingSlotsWithEmpty() throws Exception {
        TileItemSelector selector = new TileItemSelector();
        adapter.setSlot(selector, 1, new ItemStack(new Item()));
        Map<Integer, ItemStack> items = new LinkedHashMap<>();
        items.put(2, new ItemStack(new Item(), 16));
        assertTrue(adapter.setSlots(selector, items));
        assertNull(adapter.getSlot(selector, 1));
        assertEquals(
            1,
            adapter.getSlot(selector, 2)
                .get("count"));
        assertEquals(2, adapter.getGridSize(selector));

        assertTrue(adapter.setSlots(selector, new LinkedHashMap<Object, Object>()));
        assertTrue(
            adapter.getSlots(selector)
                .isEmpty());
    }

    @Test
    void setSlotsAcceptsOriginalIdQtyDmgItemTables() throws Exception {
        TileItemSelector selector = new TileItemSelector();
        Map<Object, Object> items = new LinkedHashMap<>();
        items.put(1.0D, itemTable("fuzziperipherals:selector_test_stone", 7.0D, 2.0D));
        items.put(3, itemTable("fuzziperipherals:selector_test_apple", null, null));

        assertTrue(adapter.setSlots(selector, items));
        assertEquals(
            TestSelectorItems.STONE,
            selector.getDisplay(0)
                .getItem());
        assertEquals(1, selector.getDisplay(0).stackSize);
        assertEquals(
            2,
            selector.getDisplay(0)
                .getItemDamage());
        assertEquals(
            TestSelectorItems.APPLE,
            selector.getDisplay(2)
                .getItem());
        assertEquals(1, selector.getDisplay(2).stackSize);
    }

    @Test
    void setSlotsAcceptsCurrentSchemaAndPrefersCountAndDamageAliases() throws Exception {
        TileItemSelector selector = new TileItemSelector();
        Map<Object, Object> table = new LinkedHashMap<>();
        table.put("name", "fuzziperipherals:selector_test_apple");
        table.put("count", 4.0D);
        table.put("damage", 1.0D);
        table.put("qty", 9.0D);
        table.put("dmg", 3.0D);
        Map<Object, Object> items = new LinkedHashMap<>();
        items.put(1, table);

        assertTrue(adapter.setSlots(selector, items));
        assertEquals(
            TestSelectorItems.APPLE,
            selector.getDisplay(0)
                .getItem());
        assertEquals(1, selector.getDisplay(0).stackSize);
        assertEquals(
            1,
            selector.getDisplay(0)
                .getItemDamage());

        ItemStack converted = (ItemStack) LuaTypeConverter.fromLua(table, ItemStack.class, "item", false);
        assertEquals(TestSelectorItems.APPLE, converted.getItem());
        assertEquals(4, converted.stackSize);
        assertEquals(1, converted.getItemDamage());

        Map<Object, Object> qtyDmgOnly = new LinkedHashMap<>();
        qtyDmgOnly.put("id", "fuzziperipherals:selector_test_stone");
        qtyDmgOnly.put("qty", 6.0D);
        qtyDmgOnly.put("dmg", 2.0D);
        ItemStack legacy = (ItemStack) LuaTypeConverter.fromLua(qtyDmgOnly, ItemStack.class, "item", false);
        assertEquals(TestSelectorItems.STONE, legacy.getItem());
        assertEquals(6, legacy.stackSize);
        assertEquals(2, legacy.getItemDamage());
    }

    @Test
    void setSlotsRejectsInvalidItemValuesAtomically() {
        TileItemSelector selector = new TileItemSelector();
        selector.setDisplay(0, TestSelectorItems.stack(TestSelectorItems.APPLE));
        Map<Object, Object> items = new LinkedHashMap<>();
        items.put(2.0D, itemTable("fuzziperipherals:selector_test_stone", 1.0D, 0.0D));
        items.put(3.0D, "not-an-item-table");
        assertThrows(LuaException.class, () -> adapter.setSlots(selector, items));
        assertNull(selector.getDisplay(1));
        assertEquals(
            TestSelectorItems.APPLE,
            selector.getDisplay(0)
                .getItem());
    }

    @Test
    void setSlotsRejectsFractionalOutOfRangeAndNonNumericKeysAtomically() throws Exception {
        TileItemSelector selector = new TileItemSelector();
        selector.setDisplay(0, TestSelectorItems.stack(TestSelectorItems.APPLE));
        Object[] invalidKeys = { 1.5D, 0.0D, 10.0D, Double.NaN, Double.POSITIVE_INFINITY, "1", null };
        for (Object invalidKey : invalidKeys) {
            Map<Object, Object> items = new LinkedHashMap<>();
            items.put(2.0D, itemTable("fuzziperipherals:selector_test_stone", 1.0D, 0.0D));
            items.put(invalidKey, itemTable("fuzziperipherals:selector_test_stick", 1.0D, 0.0D));
            assertThrows(LuaException.class, () -> adapter.setSlots(selector, items), "key " + invalidKey);
            assertNull(selector.getDisplay(1), "atomic failure for key " + invalidKey);
            assertEquals(
                TestSelectorItems.APPLE,
                selector.getDisplay(0)
                    .getItem());
        }
    }

    @Test
    void invalidSlotsAreRejected() {
        TileItemSelector selector = new TileItemSelector();
        assertThrows(LuaException.class, () -> adapter.getSlot(selector, 0));
        assertThrows(LuaException.class, () -> adapter.getSlot(selector, 10));
        assertThrows(LuaException.class, () -> adapter.setSlot(selector, 0, null));
        assertThrows(LuaException.class, () -> adapter.setSlot(selector, 10, null));
    }

    @Test
    void attachAndDetachControlSlotClickEventsWithPeripheralName() throws Exception {
        TileItemSelector selector = new TileItemSelector();
        IComputerAccess computer = mock(IComputerAccess.class);
        when(computer.getAttachmentName()).thenReturn("right");
        adapter.attach(selector, computer);
        adapter.attach(selector, computer);
        adapter.setSlot(selector, 1, new ItemStack(new Item()));
        selector.fireSlotClick(0);

        ArgumentCaptor<Object[]> args = ArgumentCaptor.forClass(Object[].class);
        verify(computer).queueEvent(eq("slot_click"), args.capture());
        assertEquals(2, args.getValue().length);
        assertEquals(1, args.getValue()[0]);
        assertEquals("right", args.getValue()[1]);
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

    @Test
    void attachAndDetachIgnoreNullAndIncompatibleTargets() {
        TileItemSelector selector = new TileItemSelector();
        IComputerAccess computer = mock(IComputerAccess.class);
        adapter.attach(selector, null);
        adapter.detach(selector, null);
        adapter.attach(null, computer);
        adapter.detach(null, computer);
        adapter.attach("not-a-selector", computer);
        adapter.detach("not-a-selector", computer);
        selector.fireSlotClick(0);
        verify(computer, never()).queueEvent(eq("slot_click"), any(Object[].class));
    }

    @Test
    void setSlotsAcceptsNullMapAndNullValuesAsClear() throws Exception {
        TileItemSelector selector = new TileItemSelector();
        selector.setDisplay(0, TestSelectorItems.stack(TestSelectorItems.STONE));
        Map<Object, Object> items = new LinkedHashMap<>();
        items.put(1, null);
        items.put(2, itemTable("fuzziperipherals:selector_test_apple", 1.0D, 0.0D));
        assertTrue(adapter.setSlots(selector, items));
        assertNull(selector.getDisplay(0));
        assertEquals(
            TestSelectorItems.APPLE,
            selector.getDisplay(1)
                .getItem());

        assertTrue(adapter.setSlots(selector, (Map<?, ?>) null));
        assertTrue(
            adapter.getSlots(selector)
                .isEmpty());
        assertEquals(0, selector.getGridSize());
    }
}
