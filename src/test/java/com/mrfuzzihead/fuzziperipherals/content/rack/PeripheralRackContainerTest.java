package com.mrfuzzihead.fuzziperipherals.content.rack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.Test;

class PeripheralRackContainerTest {

    @Test
    void containerExposesModuleAndPlayerSlotsWithRackValidation() {
        TilePeripheralRack tile = mock(TilePeripheralRack.class);
        when(tile.getSizeInventory()).thenReturn(2);
        when(tile.isItemValidForSlot(anyInt(), any())).thenReturn(true);
        InventoryPlayer player = mock(InventoryPlayer.class);
        ContainerPeripheralRack container = new ContainerPeripheralRack(player, tile);
        assertEquals(2 + 36, container.inventorySlots.size());
        ItemStack stack = new ItemStack(new Item());
        assertTrue(
            container.getSlot(0)
                .isItemValid(stack));
        assertEquals(
            1,
            container.getSlot(0)
                .getSlotStackLimit());

        when(tile.isItemValidForSlot(anyInt(), any())).thenReturn(false);
        assertFalse(
            container.getSlot(1)
                .isItemValid(stack));
    }
}
