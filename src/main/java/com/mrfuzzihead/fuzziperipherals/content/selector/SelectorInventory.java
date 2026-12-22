package com.mrfuzzihead.fuzziperipherals.content.selector;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;

/** IInventory facade used only by the selector GUI; the tile itself remains display-only. */
final class SelectorInventory implements IInventory {

    private final TileItemSelector tile;

    SelectorInventory(TileItemSelector tile) {
        this.tile = tile;
    }

    @Override
    public int getSizeInventory() {
        return TileItemSelector.SLOTS;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return tile.getDisplay(slot);
    }

    @Override
    public ItemStack decrStackSize(int slot, int amount) {
        ItemStack result = tile.getDisplay(slot);
        if (result == null || amount <= 0) {
            return null;
        }
        tile.setDisplay(slot, null);
        return result;
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int slot) {
        return null;
    }

    @Override
    public void setInventorySlotContents(int slot, ItemStack stack) {
        tile.setDisplay(slot, stack);
    }

    @Override
    public String getInventoryName() {
        return "container.fuzziperipherals.item_selector";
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
        tile.markDirty();
    }

    @Override
    public boolean isUseableByPlayer(EntityPlayer player) {
        return tile.isUseableByPlayer(player);
    }

    @Override
    public void openInventory() {}

    @Override
    public void closeInventory() {}

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        return true;
    }
}
