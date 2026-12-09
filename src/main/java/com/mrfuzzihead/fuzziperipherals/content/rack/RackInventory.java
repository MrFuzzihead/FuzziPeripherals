package com.mrfuzzihead.fuzziperipherals.content.rack;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;

/** Inventory facade for the rack GUI; keeps the tile itself out of generic inventory adaptation. */
final class RackInventory implements IInventory {

    private final TilePeripheralRack rack;

    RackInventory(TilePeripheralRack rack) {
        this.rack = rack;
    }

    @Override
    public int getSizeInventory() {
        return rack.getSizeInventory();
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return rack.getStackInSlot(slot);
    }

    @Override
    public ItemStack decrStackSize(int slot, int amount) {
        return rack.decrStackSize(slot, amount);
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int slot) {
        return rack.getStackInSlotOnClosing(slot);
    }

    @Override
    public void setInventorySlotContents(int slot, ItemStack stack) {
        rack.setInventorySlotContents(slot, stack);
    }

    @Override
    public String getInventoryName() {
        return rack.getInventoryName();
    }

    @Override
    public boolean hasCustomInventoryName() {
        return false;
    }

    @Override
    public int getInventoryStackLimit() {
        return 1;
    }

    @Override
    public void markDirty() {
        rack.markDirty();
    }

    @Override
    public boolean isUseableByPlayer(EntityPlayer player) {
        return rack.isUseableByPlayer(player);
    }

    @Override
    public void openInventory() {}

    @Override
    public void closeInventory() {}

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        return rack.isItemValidForSlot(slot, stack);
    }
}
