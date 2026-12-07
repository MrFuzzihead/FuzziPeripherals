package com.mrfuzzihead.fuzziperipherals.content.player;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;

/** Card-only inventory used by the player interface GUI. */
final class PermissionCardInventory implements IInventory {

    private final PlayerInterfaceTile tile;

    PermissionCardInventory(PlayerInterfaceTile tile) {
        this.tile = tile;
    }

    @Override
    public int getSizeInventory() {
        return PlayerInterfaceTile.CARD_SLOTS;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return tile.getCard(slot);
    }

    @Override
    public ItemStack decrStackSize(int slot, int amount) {
        ItemStack stack = tile.getCard(slot);
        if (stack == null) {
            return null;
        }
        ItemStack result = stack.copy();
        result.stackSize = Math.min(amount, stack.stackSize);
        stack.stackSize -= result.stackSize;
        tile.setCard(slot, stack.stackSize > 0 ? stack : null);
        return result;
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int slot) {
        return null;
    }

    @Override
    public void setInventorySlotContents(int slot, ItemStack stack) {
        tile.setCard(slot, stack);
    }

    @Override
    public String getInventoryName() {
        return "player_interface_cards";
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
        return stack == null || stack.getItem() instanceof ItemPermissionCard;
    }
}
