package com.mrfuzzihead.fuzziperipherals.content.player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import net.minecraft.inventory.InventoryBasic;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.Test;

class PlayerInventoryTransferTest {

    @Test
    void movesIntoAnEmptySlotAndHonoursTheRequestedAmount() {
        Item item = new Item();
        InventoryBasic from = inventory(2);
        InventoryBasic to = inventory(2);
        from.setInventorySlotContents(0, new ItemStack(item, 10));

        assertEquals(4, PlayerInventoryTransfer.move(from, 0, to, 0, 4));
        assertEquals(6, from.getStackInSlot(0).stackSize);
        assertEquals(4, to.getStackInSlot(0).stackSize);
    }

    @Test
    void mergesIntoAStackWithSpace() {
        Item item = new Item();
        InventoryBasic from = inventory(1);
        InventoryBasic to = inventory(1);
        from.setInventorySlotContents(0, new ItemStack(item, 10));
        to.setInventorySlotContents(0, new ItemStack(item, 60));

        assertEquals(4, PlayerInventoryTransfer.move(from, 0, to, 0, 10));
        assertEquals(6, from.getStackInSlot(0).stackSize);
        assertEquals(64, to.getStackInSlot(0).stackSize);
    }

    @Test
    void scansForAnyMatchingDestinationWhenSlotIsMinusOne() {
        Item item = new Item();
        InventoryBasic from = inventory(1);
        InventoryBasic to = inventory(3);
        from.setInventorySlotContents(0, new ItemStack(item, 5));
        to.setInventorySlotContents(1, new ItemStack(new Item(), 1));

        assertEquals(5, PlayerInventoryTransfer.move(from, 0, to, -1, 5));
        assertNull(from.getStackInSlot(0));
        assertEquals(5, to.getStackInSlot(0).stackSize);
        assertEquals(1, to.getStackInSlot(1).stackSize);
    }

    @Test
    void refusesToMergeASlotIntoItself() {
        InventoryBasic inventory = inventory(1);
        inventory.setInventorySlotContents(0, new ItemStack(new Item(), 10));

        assertEquals(0, PlayerInventoryTransfer.move(inventory, 0, inventory, 0, 5));
        assertEquals(10, inventory.getStackInSlot(0).stackSize);
    }

    @Test
    void doesNotMergeDifferentItems() {
        InventoryBasic from = inventory(1);
        InventoryBasic to = inventory(1);
        from.setInventorySlotContents(0, new ItemStack(new Item(), 5));
        to.setInventorySlotContents(0, new ItemStack(new Item(), 1));

        assertEquals(0, PlayerInventoryTransfer.move(from, 0, to, 0, 5));
        assertEquals(5, from.getStackInSlot(0).stackSize);
    }

    private static InventoryBasic inventory(int size) {
        return new InventoryBasic("test", false, size);
    }
}
