package com.mrfuzzihead.fuzziperipherals.content.selector;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.Test;

import dan200.computercraft.api.peripheral.IComputerAccess;

class TileItemSelectorTest {

    private static ItemStack stack(int size) {
        return new ItemStack(Blocks.stone, size);
    }

    @Test
    void gridSizeGrowsWithOccupiedSlots() {
        TileItemSelector selector = new TileItemSelector();
        assertEquals(0, selector.getGridSize());

        selector.setDisplay(0, stack(1));
        assertEquals(1, selector.getGridSize());

        selector.setDisplay(1, stack(1));
        assertEquals(2, selector.getGridSize());

        selector.setDisplay(8, stack(1));
        assertEquals(3, selector.getGridSize());
    }

    @Test
    void displayCopiesAndNormalisesToOneItem() {
        TileItemSelector selector = new TileItemSelector();
        ItemStack original = stack(16);
        selector.setDisplay(4, original);

        ItemStack shown = selector.getDisplay(4);
        assertEquals(1, shown.stackSize);
        assertNotSame(original, shown);
    }

    @Test
    void topFaceClickMapsToTheDisplayedSlot() {
        TileItemSelector selector = new TileItemSelector();
        selector.setDisplay(0, stack(1));
        assertEquals(0, selector.getClickedSlot(1, 0.5F, 0.5F, 0.5F));

        selector.setDisplay(3, stack(1));
        selector.setDisplay(1, stack(1));
        assertEquals(3, selector.getClickedSlot(1, 0.3F, 0.5F, 0.3F));
        assertEquals(1, selector.getClickedSlot(1, 0.7F, 0.5F, 0.7F));
        assertEquals(-1, selector.getClickedSlot(0, 0.3F, 0.5F, 0.3F));
    }

    @Test
    void clickingADisplaySlotQueuesTheOneBasedEvent() {
        TileItemSelector selector = new TileItemSelector();
        IComputerAccess computer = mock(IComputerAccess.class);
        selector.attach(computer);
        selector.setDisplay(4, stack(1));

        selector.fireSlotClick(4);

        verify(computer).queueEvent(eq("slot_click"), any(Object[].class));
        selector.detach(computer);
        selector.fireSlotClick(4);
    }

    @Test
    void clearRemovesEverything() {
        TileItemSelector selector = new TileItemSelector();
        selector.setDisplay(0, stack(1));
        selector.clearDisplay();
        assertNull(selector.getDisplay(0));
        assertEquals(0, selector.getGridSize());
    }

    @Test
    void emptyClickSlotIsIgnored() {
        TileItemSelector selector = new TileItemSelector();
        selector.setDisplay(0, stack(1));
        assertFalse(selector.getClickedSlot(1, 0.1F, 0.5F, 0.1F) == 0);
        assertTrue(selector.getClickedSlot(1, 0.5F, 0.5F, 0.5F) == 0);
    }
}
