package com.mrfuzzihead.fuzziperipherals.content.selector;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

/**
 * Selector GUI. The nine display slots are ghost slots: clicking one sets or clears a display copy. No real item is
 * consumed, taken out or transferred.
 */
public final class ContainerItemSelector extends Container {

    public static final int SELECTOR_X = 62;
    public static final int SELECTOR_Y = 18;
    public static final int INVENTORY_X = 8;
    public static final int INVENTORY_Y = 84;
    public static final int HOTBAR_Y = 142;

    private final TileItemSelector tile;
    private final SelectorInventory displayInventory;

    public ContainerItemSelector(InventoryPlayer playerInventory, TileItemSelector tile) {
        this.tile = tile;
        this.displayInventory = new SelectorInventory(tile);
        for (int i = 0; i < TileItemSelector.SLOTS; i++) {
            addSlotToContainer(
                new GhostSlot(displayInventory, i, SELECTOR_X + (i % 3) * 18, SELECTOR_Y + (i / 3) * 18));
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

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return player != null && tile.isUseableByPlayer(player);
    }

    public int getGridSize() {
        return tile.getGridSize();
    }

    public boolean isSlotDisplayed(int slot) {
        return SelectorLayout.isDisplayed(tile.getGridSize(), slot);
    }

    @Override
    public ItemStack slotClick(int slotId, int clickedButton, int mode, EntityPlayer player) {
        if (slotId >= 0 && slotId < TileItemSelector.SLOTS) {
            if (mode == 0 && (clickedButton == 0 || clickedButton == 1)) {
                ItemStack held = player.inventory.getItemStack();
                Slot slot = getSlot(slotId);
                if (held == null) {
                    slot.putStack(null);
                } else {
                    ItemStack place = held.copy();
                    place.stackSize = 1;
                    slot.putStack(place);
                }
                return null;
            }
            if (mode == 3) {
                if (player.capabilities.isCreativeMode && player.inventory.getItemStack() == null) {
                    ItemStack current = tile.getDisplay(slotId);
                    if (current != null) {
                        ItemStack clone = current.copy();
                        clone.stackSize = clone.getMaxStackSize();
                        player.inventory.setItemStack(clone);
                    }
                }
                return null;
            }
            if (mode == 5) {
                // Keep vanilla drag bookkeeping consistent; canDragIntoSlot rejects selector slots.
                return super.slotClick(slotId, clickedButton, mode, player);
            }
            return null;
        }
        return super.slotClick(slotId, clickedButton, mode, player);
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        // Selector slots cannot be shifted in or out, and player slots must not shift into the ghost grid.
        return null;
    }

    @Override
    public boolean canDragIntoSlot(Slot slot) {
        if (slot == null || slot.slotNumber < TileItemSelector.SLOTS) {
            return false;
        }
        return super.canDragIntoSlot(slot);
    }

    private static final class GhostSlot extends Slot {

        private GhostSlot(net.minecraft.inventory.IInventory inventory, int index, int x, int y) {
            super(inventory, index, x, y);
        }

        @Override
        public boolean canTakeStack(EntityPlayer player) {
            return false;
        }

        @Override
        public int getSlotStackLimit() {
            return 1;
        }

        @Override
        public void onSlotChanged() {
            // TileItemSelector.setDisplay already marks dirty and sends one batched block update.
        }
    }
}
