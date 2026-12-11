package com.mrfuzzihead.fuzziperipherals.content.ticket;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

/** Ticket machine slots plus the player inventory. */
public final class ContainerTicketMachine extends Container {

    public static final int PAPER_X = 36;
    public static final int PAPER_Y = 35;
    public static final int INK_X = 76;
    public static final int INK_Y = 35;
    public static final int OUTPUT_X = 116;
    public static final int OUTPUT_Y = 35;
    public static final int INVENTORY_X = 8;
    public static final int INVENTORY_Y = 84;
    public static final int HOTBAR_Y = 142;

    private final TileTicketMachine tile;

    public ContainerTicketMachine(InventoryPlayer playerInventory, TileTicketMachine tile) {
        this.tile = tile;
        for (int slot = 0; slot < TileTicketMachine.SLOT_COUNT; slot++) {
            addSlotToContainer(new Slot(tile, slot, slotX(slot), slotY(slot)) {

                @Override
                public boolean isItemValid(ItemStack stack) {
                    return tile.isItemValidForSlot(getSlotIndex(), stack);
                }

                @Override
                public int getSlotStackLimit() {
                    return tile.getInventoryStackLimit();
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

    private static int slotX(int slot) {
        if (slot == TileTicketMachine.SLOT_OUTPUT) {
            return OUTPUT_X;
        }
        return slot == TileTicketMachine.SLOT_PAPER ? PAPER_X : INK_X;
    }

    private static int slotY(int slot) {
        return slot == TileTicketMachine.SLOT_OUTPUT ? OUTPUT_Y : PAPER_Y;
    }

    public TileTicketMachine getTile() {
        return tile;
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return tile.isUseableByPlayer(player);
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        Slot slot = index >= 0 && index < inventorySlots.size() ? (Slot) inventorySlots.get(index) : null;
        if (slot == null || !slot.getHasStack()) {
            return null;
        }
        ItemStack stack = slot.getStack();
        ItemStack result = stack.copy();
        if (index < TileTicketMachine.SLOT_COUNT) {
            if (!mergeItemStack(stack, TileTicketMachine.SLOT_COUNT, inventorySlots.size(), true)) {
                return null;
            }
        } else if (tile.isItemValidForSlot(TileTicketMachine.SLOT_PAPER, stack)) {
            if (!mergeItemStack(stack, TileTicketMachine.SLOT_PAPER, TileTicketMachine.SLOT_PAPER + 1, false)) {
                return null;
            }
        } else if (tile.isItemValidForSlot(TileTicketMachine.SLOT_INK, stack)) {
            if (!mergeItemStack(stack, TileTicketMachine.SLOT_INK, TileTicketMachine.SLOT_INK + 1, false)) {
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
