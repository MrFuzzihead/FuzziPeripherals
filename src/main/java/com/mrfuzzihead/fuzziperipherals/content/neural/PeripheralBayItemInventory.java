package com.mrfuzzihead.fuzziperipherals.content.neural;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

/**
 * Bounded bay-hardware inventory facade for a standalone Peripheral Bay module item. Reads/writes the held bay item's
 * own fuzziperipherals_bay NBT while preserving detached tile NBT and exact item stacks.
 */
public final class PeripheralBayItemInventory implements IInventory {

    private ItemStack bayStack;
    private final World world;
    private final Runnable onChanged;
    private final int baySlots;
    private final ItemStack[] slotCache;

    public PeripheralBayItemInventory(ItemStack bayStack, World world, Runnable onChanged) {
        this.bayStack = bayStack;
        this.world = world;
        this.onChanged = onChanged;
        this.baySlots = PeripheralBayStorage.maxSlots();
        this.slotCache = new ItemStack[baySlots];
        reload();
    }

    /** Rebinds the server-side NBT target after the held item slot is replaced by a fresh stack copy. */
    void rebindTarget(ItemStack stack) {
        if (this.bayStack == stack) {
            return;
        }
        this.bayStack = stack;
        reload();
    }

    public int getBaySlotCount() {
        return baySlots;
    }

    public ItemStack getBayStack() {
        return bayStack == null ? null : bayStack.copy();
    }

    @Override
    public int getSizeInventory() {
        return slotCache.length;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        if (!validSlot(slot)) {
            return null;
        }
        ItemStack stack = slotCache[slot];
        return stack == null ? null : stack.copy();
    }

    @Override
    public ItemStack decrStackSize(int slot, int amount) {
        if (amount <= 0 || !validSlot(slot)) {
            return null;
        }
        ItemStack current = getStackInSlot(slot);
        if (current == null) {
            return null;
        }
        if (isRemote()) {
            for (int i = slot; i < slotCache.length - 1; i++) {
                slotCache[i] = slotCache[i + 1];
            }
            slotCache[slotCache.length - 1] = null;
            rebuildBayNbtFromCache();
            markDirty();
            return current;
        }
        return setBaySlot(slot, null) ? current : null;
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int slot) {
        return getStackInSlot(slot);
    }

    @Override
    public void setInventorySlotContents(int slot, ItemStack stack) {
        if (!validSlot(slot)) {
            return;
        }
        if (isRemote()) {
            setRemoteSlot(slot, stack);
            return;
        }
        setBaySlot(slot, stack);
    }

    @Override
    public String getInventoryName() {
        return "container.fuzziperipherals.peripheral_bay";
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
        if (onChanged != null) {
            onChanged.run();
        }
    }

    @Override
    public boolean isUseableByPlayer(EntityPlayer player) {
        return bayStack != null && PeripheralBayHardwareValidation.isBayModuleItem(bayStack);
    }

    @Override
    public void openInventory() {}

    @Override
    public void closeInventory() {}

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        if (!validSlot(slot)) {
            return false;
        }
        if (stack == null) {
            return true;
        }
        if (stack.stackSize != 1) {
            return false;
        }
        if (!PeripheralBayStorage.isAcceptedHardware(stack, world)) {
            return false;
        }
        List<PeripheralBayStorage.Entry> entries = PeripheralBayStorage.readEntries(bayStack);
        return slot < entries.size() || entries.size() < PeripheralBayStorage.maxSlots();
    }

    private boolean validSlot(int slot) {
        return slot >= 0 && slot < slotCache.length;
    }

    private boolean setBaySlot(int slot, ItemStack stack) {
        if (bayStack == null || !PeripheralBayHardwareValidation.isBayModuleItem(bayStack)) {
            return false;
        }
        if (stack != null) {
            if (stack.stackSize != 1) {
                return false;
            }
            ItemStack normalized = stack.copy();
            normalized.stackSize = 1;
            if (!PeripheralBayStorage.isAcceptedHardware(normalized, world)) {
                return false;
            }
            if (!PeripheralBayStorage.setHardware(bayStack, slot, normalized, world)) {
                return false;
            }
        } else if (!PeripheralBayStorage.setHardware(bayStack, slot, null, world)) {
            return false;
        }
        reload();
        markDirty();
        return true;
    }

    private void setRemoteSlot(int slot, ItemStack stack) {
        ItemStack normalized = null;
        if (stack != null) {
            if (stack.stackSize != 1) {
                return;
            }
            ItemStack copy = stack.copy();
            copy.stackSize = 1;
            normalized = copy;
        }
        slotCache[slot] = normalized;
        rebuildBayNbtFromCache();
        markDirty();
    }

    private void rebuildBayNbtFromCache() {
        if (bayStack == null || !PeripheralBayHardwareValidation.isBayModuleItem(bayStack)) {
            return;
        }
        List<PeripheralBayStorage.Entry> oldEntries = PeripheralBayStorage.readEntries(bayStack);
        List<PeripheralBayStorage.Entry> next = new ArrayList<>();
        for (int i = 0; i < baySlots; i++) {
            ItemStack stack = slotCache[i];
            if (stack == null) {
                continue;
            }
            ItemStack copy = stack.copy();
            copy.stackSize = 1;
            if (i < oldEntries.size()) {
                PeripheralBayStorage.Entry old = oldEntries.get(i);
                if (sameDisplay(old.getItemStack(), copy)) {
                    next.add(old.withItem(copy, true));
                    continue;
                }
            }
            next.add(new PeripheralBayStorage.Entry(copy, null));
        }
        PeripheralBayStorage.write(bayStack, next);
    }

    private static boolean sameDisplay(ItemStack first, ItemStack second) {
        if (first == null || second == null) {
            return false;
        }
        return first.getItem() == second.getItem() && first.getItemDamage() == second.getItemDamage()
            && ItemStack.areItemStackTagsEqual(first, second);
    }

    private boolean isRemote() {
        return world != null && world.isRemote;
    }

    private void reload() {
        Arrays.fill(slotCache, null);
        if (bayStack == null || !PeripheralBayHardwareValidation.isBayModuleItem(bayStack)) {
            return;
        }
        List<PeripheralBayStorage.Entry> entries = PeripheralBayStorage.readEntries(bayStack);
        for (int i = 0; i < baySlots && i < entries.size(); i++) {
            ItemStack stack = entries.get(i)
                .getItemStack();
            if (stack != null) {
                stack.stackSize = 1;
                slotCache[i] = stack;
            }
        }
    }
}
