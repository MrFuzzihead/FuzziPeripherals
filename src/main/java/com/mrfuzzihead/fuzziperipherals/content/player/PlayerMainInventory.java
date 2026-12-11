package com.mrfuzzihead.fuzziperipherals.content.player;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;

/**
 * The 36-slot main/hotbar inventory. {@link net.minecraft.entity.player.InventoryPlayer} also contains the
 * four armour slots, which belong to the separate equipment scope.
 */
final class PlayerMainInventory implements IInventory {

    private static final int SIZE = 36;

    private final EntityPlayer player;

    PlayerMainInventory(EntityPlayer player) {
        this.player = player;
    }

    @Override
    public int getSizeInventory() {
        return SIZE;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return slot >= 0 && slot < SIZE ? player.inventory.mainInventory[slot] : null;
    }

    @Override
    public ItemStack decrStackSize(int slot, int amount) {
        if (slot < 0 || slot >= SIZE || amount <= 0) {
            return null;
        }
        ItemStack stack = player.inventory.mainInventory[slot];
        if (stack == null) {
            return null;
        }
        int moved = Math.min(amount, stack.stackSize);
        ItemStack result = stack.copy();
        result.stackSize = moved;
        stack.stackSize -= moved;
        player.inventory.mainInventory[slot] = stack.stackSize > 0 ? stack : null;
        markDirty();
        return result;
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int slot) {
        return null;
    }

    @Override
    public void setInventorySlotContents(int slot, ItemStack stack) {
        if (slot >= 0 && slot < SIZE) {
            player.inventory.mainInventory[slot] = stack;
            markDirty();
        }
    }

    @Override
    public String getInventoryName() {
        return player.inventory.getInventoryName();
    }

    @Override
    public boolean hasCustomInventoryName() {
        return player.inventory.hasCustomInventoryName();
    }

    @Override
    public int getInventoryStackLimit() {
        return player.inventory.getInventoryStackLimit();
    }

    @Override
    public void markDirty() {
        PlayerInventorySync.markDirty(player);
    }

    @Override
    public boolean isUseableByPlayer(EntityPlayer player) {
        return true;
    }

    @Override
    public void openInventory() {}

    @Override
    public void closeInventory() {}

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        return slot >= 0 && slot < SIZE;
    }
}
