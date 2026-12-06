package com.mrfuzzihead.fuzziperipherals.content.player;

import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;

/** Small, explicit item transfer helper for player-scoped inventories. */
final class PlayerInventoryTransfer {

    private PlayerInventoryTransfer() {}

    static int move(IInventory from, int fromSlot, IInventory to, int toSlot, int amount) {
        if (from == null || to == null || amount <= 0 || fromSlot < 0 || fromSlot >= from.getSizeInventory()) {
            return 0;
        }
        ItemStack source = from.getStackInSlot(fromSlot);
        if (source == null || source.stackSize <= 0) {
            return 0;
        }
        int requested = Math.min(amount, source.stackSize);
        int moved;
        if (toSlot >= 0) {
            moved = mergeIntoSlot(from, fromSlot, to, toSlot, requested);
        } else {
            int remaining = requested;
            for (int slot = 0; slot < to.getSizeInventory() && remaining > 0; slot++) {
                int before = remaining;
                remaining -= mergeIntoSlot(from, fromSlot, to, slot, remaining);
                if (remaining == before && !canUse(to, slot, source)) {
                    continue;
                }
            }
            moved = requested - Math.max(0, remaining);
        }
        if (moved > 0) {
            from.markDirty();
            to.markDirty();
        }
        return moved;
    }

    private static int mergeIntoSlot(IInventory from, int fromSlot, IInventory to, int toSlot, int requested) {
        if (toSlot < 0 || toSlot >= to.getSizeInventory()) {
            return 0;
        }
        ItemStack source = from.getStackInSlot(fromSlot);
        if (source == null || source.stackSize <= 0 || requested <= 0 || !canUse(to, toSlot, source)) {
            return 0;
        }
        ItemStack destination = to.getStackInSlot(toSlot);
        // A wrapper around the same underlying inventory can hand back the exact source object.
        // Treat that as the same slot rather than merging a stack into itself.
        if (destination == source) {
            return 0;
        }
        if (destination == null) {
            int moved = Math.min(requested, Math.min(to.getInventoryStackLimit(), source.getMaxStackSize()));
            if (moved <= 0) {
                return 0;
            }
            ItemStack copy = source.copy();
            copy.stackSize = moved;
            to.setInventorySlotContents(toSlot, copy);
            from.decrStackSize(fromSlot, moved);
            return moved;
        }
        if (!stackable(destination, source)) {
            return 0;
        }
        int limit = Math.min(destination.getMaxStackSize(), to.getInventoryStackLimit());
        int space = limit - destination.stackSize;
        if (space <= 0) {
            return 0;
        }
        int moved = Math.min(requested, space);
        destination.stackSize += moved;
        to.setInventorySlotContents(toSlot, destination);
        from.decrStackSize(fromSlot, moved);
        return moved;
    }

    private static boolean canUse(IInventory inventory, int slot, ItemStack stack) {
        return inventory.isItemValidForSlot(slot, stack);
    }

    private static boolean stackable(ItemStack a, ItemStack b) {
        return a.getItem() == b.getItem() && a.getItemDamage() == b.getItemDamage()
            && ItemStack.areItemStackTagsEqual(a, b);
    }
}
