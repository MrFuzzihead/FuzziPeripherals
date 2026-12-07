package com.mrfuzzihead.fuzziperipherals.content.selector;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

/** Selector GUI. The nine display slots are ghost slots: clicking one sets or clears a display copy. */
public final class ContainerItemSelector extends Container {

    private final TileItemSelector tile;

    public ContainerItemSelector(InventoryPlayer playerInventory, TileItemSelector tile) {
        this.tile = tile;
        SelectorInventory display = new SelectorInventory(tile);
        for (int i = 0; i < TileItemSelector.SLOTS; i++) {
            addSlotToContainer(new GhostSlot(display, i, 62 + (i % 3) * 18, 18 + (i / 3) * 18));
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlotToContainer(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlotToContainer(new Slot(playerInventory, col, 8 + col * 18, 142));
        }
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return tile.isUseableByPlayer(player);
    }

    @Override
    public ItemStack slotClick(int slotId, int clickedButton, int mode, EntityPlayer player) {
        if (slotId >= 0 && slotId < TileItemSelector.SLOTS) {
            if (mode == 0 && (clickedButton == 0 || clickedButton == 1)) {
                ItemStack held = player.inventory.getItemStack();
                tile.setDisplay(slotId, held == null ? null : held.copy());
            }
            return null;
        }
        return super.slotClick(slotId, clickedButton, mode, player);
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        if (index < TileItemSelector.SLOTS) {
            return null;
        }
        return super.transferStackInSlot(player, index);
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
    }
}
