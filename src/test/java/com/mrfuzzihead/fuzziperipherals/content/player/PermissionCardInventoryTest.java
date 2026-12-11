package com.mrfuzzihead.fuzziperipherals.content.player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.Test;

class PermissionCardInventoryTest {

    @Test
    void cardInventoryAcceptsOnlyPermissionCards() {
        PlayerInterfaceTile tile = new PlayerInterfaceTile();
        PermissionCardInventory inventory = new PermissionCardInventory(tile);

        assertEquals(PlayerInterfaceTile.CARD_SLOTS, inventory.getSizeInventory());
        assertEquals(1, inventory.getInventoryStackLimit());
        assertTrue(inventory.isItemValidForSlot(0, new ItemStack(new ItemPermissionCard())));
        assertFalse(inventory.isItemValidForSlot(0, new ItemStack(Items.paper)));

        ItemStack card = new ItemStack(new ItemPermissionCard());
        inventory.setInventorySlotContents(3, card);
        assertSame(card, inventory.getStackInSlot(3));
        assertSame(card, tile.getCard(3));

        ItemStack removed = inventory.decrStackSize(3, 1);
        assertNotNull(removed);
        assertEquals(1, removed.stackSize);
        assertNull(inventory.getStackInSlot(3));
        assertNull(tile.getCard(3));
    }

    @Test
    void nativeTileInventoryDoesNotExposeCards() {
        PlayerInterfaceTile tile = new PlayerInterfaceTile();
        tile.setCard(0, new ItemStack(new ItemPermissionCard()));

        assertEquals(0, tile.getSizeInventory());
        assertNull(tile.getStackInSlot(0));
    }
}
