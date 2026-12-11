package com.mrfuzzihead.fuzziperipherals.content.rack;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

/** Rack module slots plus the player inventory. */
public final class ContainerPeripheralRack extends Container {

    public static final int SLOT_X = 35;
    public static final int SLOT_Y = 18;
    public static final int INVENTORY_X = 8;
    public static final int INVENTORY_Y = 84;
    public static final int HOTBAR_Y = 142;

    private final TilePeripheralRack tile;

    public ContainerPeripheralRack(InventoryPlayer playerInventory, TilePeripheralRack tile) {
        this.tile = tile;
        RackInventory modules = new RackInventory(tile);
        for (int i = 0; i < tile.getSizeInventory(); i++) {
            addSlotToContainer(new Slot(modules, i, SLOT_X + (i % 3) * 18, SLOT_Y + (i / 3) * 18) {

                @Override
                public boolean isItemValid(ItemStack stack) {
                    return stack == null || tile.isItemValidForSlot(getSlotIndex(), stack);
                }

                @Override
                public int getSlotStackLimit() {
                    return 1;
                }
            });
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlotToContainer(
                    new Slot(playerInventory, col + row * 9 + 9, INVENTORY_X + col * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlotToContainer(new Slot(playerInventory, col, INVENTORY_X + col * 18, HOTBAR_Y));
        }
    }

    public TilePeripheralRack getTile() {
        return tile;
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return tile.isUseableByPlayer(player);
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        ItemStack result = null;
        Slot slot = index >= 0 && index < inventorySlots.size() ? (Slot) inventorySlots.get(index) : null;
        if (slot == null || !slot.getHasStack()) {
            return null;
        }
        ItemStack stack = slot.getStack();
        result = stack.copy();
        if (index < tile.getSizeInventory()) {
            if (!mergeItemStack(stack, tile.getSizeInventory(), inventorySlots.size(), true)) {
                return null;
            }
        } else if (tile.isItemValidForSlot(0, stack)) {
            if (!mergeItemStack(stack, 0, tile.getSizeInventory(), false)) {
                return null;
            }
        } else {
            return null;
        }
        if (stack.stackSize == 0) {
            slot.putStack(null);
        } else {
            slot.onSlotChanged();
        }
        return result;
    }
}
