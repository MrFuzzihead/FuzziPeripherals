package com.mrfuzzihead.fuzziperipherals.content.player;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;

/** Armour slots plus the currently held item, exposed as one player equipment scope. */
final class PlayerEquipmentInventory implements IInventory {

    private final EntityPlayer player;

    PlayerEquipmentInventory(EntityPlayer player) {
        this.player = player;
    }

    @Override
    public int getSizeInventory() {
        return 5;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        if (slot >= 0 && slot < 4) {
            return player.inventory.armorInventory[slot];
        }
        return slot == 4 ? player.inventory.getCurrentItem() : null;
    }

    @Override
    public ItemStack decrStackSize(int slot, int amount) {
        ItemStack stack = getStackInSlot(slot);
        if (stack == null || amount <= 0) {
            return null;
        }
        int moved = Math.min(amount, stack.stackSize);
        ItemStack result = stack.copy();
        result.stackSize = moved;
        stack.stackSize -= moved;
        setInventorySlotContents(slot, stack.stackSize > 0 ? stack : null);
        return result;
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int slot) {
        return null;
    }

    @Override
    public void setInventorySlotContents(int slot, ItemStack stack) {
        if (slot >= 0 && slot < 4) {
            player.inventory.armorInventory[slot] = stack;
        } else if (slot == 4) {
            player.inventory.mainInventory[player.inventory.currentItem] = stack;
        }
        markDirty();
    }

    @Override
    public String getInventoryName() {
        return "player_equipment";
    }

    @Override
    public boolean hasCustomInventoryName() {
        return false;
    }

    @Override
    public int getInventoryStackLimit() {
        return 64;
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
        if (stack == null) {
            return true;
        }
        if (slot >= 0 && slot < 4) {
            return stack.getItem() instanceof ItemArmor && ((ItemArmor) stack.getItem()).armorType == 3 - slot;
        }
        return slot == 4;
    }
}
