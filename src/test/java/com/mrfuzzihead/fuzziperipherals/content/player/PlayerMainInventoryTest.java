package com.mrfuzzihead.fuzziperipherals.content.player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.Test;

class PlayerMainInventoryTest {

    @Test
    void exposesOnlyTheThirtySixMainSlots() {
        EntityPlayer player = mock(EntityPlayer.class);
        InventoryPlayer inventory = mock(InventoryPlayer.class);
        inventory.mainInventory = new ItemStack[36];
        inventory.armorInventory = new ItemStack[4];
        when(inventory.getInventoryName()).thenReturn("Player");
        when(inventory.getInventoryStackLimit()).thenReturn(64);
        player.inventory = inventory;

        PlayerMainInventory main = new PlayerMainInventory(player);
        main.setInventorySlotContents(0, new ItemStack(new Item(), 3));
        inventory.armorInventory[0] = new ItemStack(new Item(), 1);

        assertEquals(36, main.getSizeInventory());
        assertEquals(3, main.getStackInSlot(0).stackSize);
        assertNull(main.getStackInSlot(36));
        assertEquals(64, main.getInventoryStackLimit());
    }
}
