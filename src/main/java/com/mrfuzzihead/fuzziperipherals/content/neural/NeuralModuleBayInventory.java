package com.mrfuzzihead.fuzziperipherals.content.neural;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.Config;

/**
 * Inventory facade for the owner-only Neural Module Bay. Top-level module slots and fixed bay hardware slots map
 * directly to item NBT: module slots to the neural item's schema-1 modules list and bay hardware slots to the
 * installed Peripheral Bay item's nested bounded hardware storage. Server writes are atomic per slot without mutating
 * unrelated entries, and slot reads return defensive copies. Client-side container sync applies server slot snapshots
 * into the same NBT schema.
 */
public final class NeuralModuleBayInventory implements IInventory {

    private ItemStack neuralStack;
    private final World world;
    private final Runnable onChanged;
    private final int moduleSlots;
    private final int baySlots;
    private final ItemStack[] slotCache;

    public NeuralModuleBayInventory(ItemStack neuralStack, World world, Runnable onChanged) {
        this.neuralStack = neuralStack;
        this.world = world;
        this.onChanged = onChanged;
        this.moduleSlots = moduleSlotCount();
        this.baySlots = baySlotCount();
        this.slotCache = new ItemStack[moduleSlots + baySlots];
        reload();
    }

    /** Rebinds the server-side NBT target after the held item slot is replaced by a fresh stack copy. */
    void rebindTarget(ItemStack stack) {
        if (this.neuralStack == stack) {
            return;
        }
        this.neuralStack = stack;
        reload();
    }

    public static int moduleSlotCount() {
        return Math.max(1, Math.min(32, Config.neuralMaxModules));
    }

    public static int baySlotCount() {
        return PeripheralBayStorage.maxSlots();
    }

    public int getModuleSlotCount() {
        return moduleSlots;
    }

    public int getBaySlotCount() {
        return baySlots;
    }

    public boolean isBayInstalled() {
        return getBayModuleStack() != null;
    }

    public ItemStack getNeuralStack() {
        return neuralStack == null ? null : neuralStack.copy();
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
        if (isRemote()) {
            ItemStack current = getStackInSlot(slot);
            if (current == null) {
                return null;
            }
            // Client prediction mirrors the server's ordered-slot removal (later entries shift left).
            if (slot < moduleSlots) {
                for (int i = slot; i < moduleSlots - 1; i++) {
                    slotCache[i] = slotCache[i + 1];
                }
                slotCache[moduleSlots - 1] = null;
                rebuildModuleNbtFromCache();
                reloadBaySlotsFromTarget();
            } else {
                for (int i = slot; i < slotCache.length - 1; i++) {
                    slotCache[i] = slotCache[i + 1];
                }
                slotCache[slotCache.length - 1] = null;
                rebuildBayNbtFromCache();
            }
            markDirty();
            return current;
        }
        // Server removals must return the exact current item NBT, including tile data persisted by a live module.
        reload();
        ItemStack current = getStackInSlot(slot);
        if (current == null) {
            return null;
        }
        boolean removed;
        if (slot < moduleSlots) {
            removed = setModuleSlot(slot, null);
        } else {
            removed = setBaySlot(slot - moduleSlots, null);
        }
        return removed ? current : null;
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
        if (slot < moduleSlots) {
            setModuleSlot(slot, stack);
        } else {
            setBaySlot(slot - moduleSlots, stack);
        }
    }

    @Override
    public String getInventoryName() {
        return "container.fuzziperipherals.neural_module_bay";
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
        return neuralStack != null;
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
        if (slot < moduleSlots) {
            if (stack == null) {
                return true;
            }
            if (stack.stackSize != 1) {
                return false;
            }
            ItemStack normalized = stack.copy();
            normalized.stackSize = 1;
            List<NeuralModuleEntry> entries = NeuralModuleStorage.readEntries(neuralStack);
            return validModuleCandidate(slot, normalized, entries);
        }
        if (stack == null) {
            return true;
        }
        if (stack.stackSize != 1) {
            return false;
        }
        ItemStack bayStack = getBayModuleStack();
        if (bayStack == null) {
            return false;
        }
        int bayIndex = slot - moduleSlots;
        ItemStack normalized = stack.copy();
        normalized.stackSize = 1;
        if (!PeripheralBayStorage.isAcceptedHardware(normalized, world)) {
            return false;
        }
        int currentSize = PeripheralBayStorage.readEntries(bayStack)
            .size();
        return bayIndex < currentSize || currentSize < baySlots;
    }

    private boolean isRemote() {
        return world != null && world.isRemote;
    }

    private boolean validSlot(int slot) {
        return slot >= 0 && slot < slotCache.length;
    }

    private boolean validModuleCandidate(int moduleIndex, ItemStack normalized, List<NeuralModuleEntry> entries) {
        if (normalized == null || normalized.stackSize != 1) {
            return false;
        }
        String moduleId = NeuralModuleItems.moduleId(normalized);
        if (moduleId == null) {
            return false;
        }
        if (moduleIndex < entries.size()) {
            NeuralModuleEntry existing = entries.get(moduleIndex);
            if (existing.getStack() == null) {
                return false;
            }
            if (existing.getId()
                .equals(moduleId)) {
                return true;
            }
        }
        for (int i = 0; i < entries.size(); i++) {
            if (i == moduleIndex && moduleIndex < entries.size()) {
                continue;
            }
            if (entries.get(i)
                .getId()
                .equals(moduleId)) {
                return false;
            }
        }
        if (moduleIndex >= entries.size() && entries.size() >= moduleSlots) {
            return false;
        }
        return moduleIndex < moduleSlots;
    }

    private boolean setModuleSlot(int moduleIndex, ItemStack newStack) {
        List<NeuralModuleEntry> entries = NeuralModuleStorage.readEntries(neuralStack);
        if (moduleIndex < entries.size()) {
            NeuralModuleEntry existing = entries.get(moduleIndex);
            if (existing.getStack() == null) {
                return newStack == null;
            }
            if (newStack == null) {
                entries.remove(moduleIndex);
                if (!NeuralModuleStorage.write(neuralStack, entries)) {
                    return false;
                }
                afterWrite();
                return true;
            }
            if (newStack.stackSize != 1) {
                return false;
            }
            ItemStack normalized = newStack.copy();
            normalized.stackSize = 1;
            if (!validModuleCandidate(moduleIndex, normalized, entries)) {
                return false;
            }
            String moduleId = NeuralModuleItems.moduleId(normalized);
            entries.set(moduleIndex, new NeuralModuleEntry(moduleId, normalized, null));
            if (!NeuralModuleStorage.write(neuralStack, entries)) {
                return false;
            }
            afterWrite();
            return true;
        }
        if (newStack == null) {
            return true;
        }
        if (newStack.stackSize != 1) {
            return false;
        }
        ItemStack normalized = newStack.copy();
        normalized.stackSize = 1;
        if (!validModuleCandidate(moduleIndex, normalized, entries)) {
            return false;
        }
        String moduleId = NeuralModuleItems.moduleId(normalized);
        entries.add(new NeuralModuleEntry(moduleId, normalized, null));
        if (!NeuralModuleStorage.write(neuralStack, entries)) {
            return false;
        }
        afterWrite();
        return true;
    }

    private boolean setBaySlot(int bayIndex, ItemStack newStack) {
        if (bayIndex < 0 || bayIndex >= baySlots) {
            return false;
        }
        ItemStack bayStack = getBayModuleStack();
        if (bayStack == null) {
            return newStack == null;
        }
        if (newStack != null) {
            if (newStack.stackSize != 1) {
                return false;
            }
            ItemStack normalized = newStack.copy();
            normalized.stackSize = 1;
            if (!PeripheralBayStorage.isAcceptedHardware(normalized, world)) {
                return false;
            }
            if (!PeripheralBayStorage.setHardware(bayStack, bayIndex, normalized, world)) {
                return false;
            }
        } else if (!PeripheralBayStorage.setHardware(bayStack, bayIndex, null, world)) {
            return false;
        }
        if (!NeuralModuleStorage.setStack(neuralStack, PeripheralBayModuleDefinition.ID, bayStack)) {
            return false;
        }
        afterWrite();
        return true;
    }

    /** Client-side sync/local prediction: apply one authoritative slot snapshot and mirror it into NBT. */
    private void setRemoteSlot(int slot, ItemStack stack) {
        ItemStack normalized = null;
        if (stack != null) {
            if (slot < moduleSlots) {
                ItemStack copy = stack.copy();
                copy.stackSize = 1;
                if (NeuralModuleItems.moduleId(copy) == null) {
                    return;
                }
                normalized = copy;
            } else {
                if (stack.getItem() == null) {
                    return;
                }
                normalized = stack.copy();
                normalized.stackSize = 1;
            }
        }
        slotCache[slot] = normalized;
        if (slot < moduleSlots) {
            rebuildModuleNbtFromCache();
            reloadBaySlotsFromTarget();
        } else {
            rebuildBayNbtFromCache();
        }
        markDirty();
    }

    private void rebuildModuleNbtFromCache() {
        if (neuralStack == null) {
            return;
        }
        List<NeuralModuleEntry> oldEntries = NeuralModuleStorage.readEntries(neuralStack);
        Map<String, NBTTagCompound> dataById = new HashMap<>();
        List<NeuralModuleEntry> stackless = new ArrayList<>();
        for (NeuralModuleEntry entry : oldEntries) {
            ItemStack stack = entry.getStack();
            if (stack == null) {
                stackless.add(entry);
            } else if (!dataById.containsKey(entry.getId())) {
                dataById.put(entry.getId(), entry.getData());
            }
        }
        List<NeuralModuleEntry> next = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < moduleSlots; i++) {
            ItemStack stack = slotCache[i];
            if (stack == null) {
                continue;
            }
            String moduleId = NeuralModuleItems.moduleId(stack);
            if (moduleId == null || !seen.add(moduleId)) {
                continue;
            }
            next.add(new NeuralModuleEntry(moduleId, stack.copy(), dataById.get(moduleId)));
        }
        for (NeuralModuleEntry entry : stackless) {
            if (seen.add(entry.getId())) {
                next.add(new NeuralModuleEntry(entry.getId(), null, entry.getData()));
            }
        }
        writeBestEffort(next);
    }

    private void rebuildBayNbtFromCache() {
        if (neuralStack == null) {
            return;
        }
        NeuralModuleEntry bayEntry = NeuralModuleStorage.find(neuralStack, PeripheralBayModuleDefinition.ID);
        if (bayEntry == null) {
            return;
        }
        ItemStack bayStack = bayEntry.getStack();
        if (bayStack == null || !NeuralModuleItems.matchesModule(bayStack, PeripheralBayModuleDefinition.ID)) {
            return;
        }
        List<PeripheralBayStorage.Entry> oldEntries = PeripheralBayStorage.readEntries(bayStack);
        List<PeripheralBayStorage.Entry> next = new ArrayList<>();
        for (int i = 0; i < baySlots; i++) {
            ItemStack stack = slotCache[moduleSlots + i];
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
        ItemStack updated = bayStack.copy();
        if (PeripheralBayStorage.write(updated, next)) {
            writeNeuralModuleStack(updated);
        }
    }

    private void writeNeuralModuleStack(ItemStack bayStack) {
        if (!NeuralModuleStorage.setStack(neuralStack, PeripheralBayModuleDefinition.ID, bayStack)) {
            // A concurrent client-side rebuild may have transiently invalidated the list; try a full write.
            List<NeuralModuleEntry> entries = NeuralModuleStorage.readEntries(neuralStack);
            boolean replaced = false;
            for (int i = 0; i < entries.size(); i++) {
                if (PeripheralBayModuleDefinition.ID.equals(
                    entries.get(i)
                        .getId())) {
                    entries.set(
                        i,
                        entries.get(i)
                            .withStack(bayStack));
                    replaced = true;
                    break;
                }
            }
            if (replaced) {
                writeBestEffort(entries);
            }
        }
        syncCachedBayModuleStack(bayStack);
    }

    private void syncCachedBayModuleStack(ItemStack bayStack) {
        if (bayStack == null) {
            return;
        }
        List<NeuralModuleEntry> entries = NeuralModuleStorage.readEntries(neuralStack);
        for (int i = 0; i < entries.size() && i < moduleSlots; i++) {
            if (PeripheralBayModuleDefinition.ID.equals(
                entries.get(i)
                    .getId())) {
                ItemStack copy = bayStack.copy();
                copy.stackSize = 1;
                slotCache[i] = copy;
                return;
            }
        }
    }

    /** Mirrors nested bay hardware slots from the current target NBT after a module-slot sync. */
    private void reloadBaySlotsFromTarget() {
        for (int i = 0; i < baySlots; i++) {
            slotCache[moduleSlots + i] = null;
        }
        if (neuralStack == null) {
            return;
        }
        ItemStack bayStack = getBayModuleStack();
        if (bayStack == null) {
            return;
        }
        List<PeripheralBayStorage.Entry> hardware = PeripheralBayStorage.readEntries(bayStack);
        for (int i = 0; i < baySlots && i < hardware.size(); i++) {
            ItemStack stack = hardware.get(i)
                .getItemStack();
            if (stack != null) {
                stack.stackSize = 1;
                slotCache[moduleSlots + i] = stack;
            }
        }
    }

    private void writeBestEffort(List<NeuralModuleEntry> entries) {
        NeuralModuleStorage.write(neuralStack, entries);
    }

    private static boolean sameDisplay(ItemStack first, ItemStack second) {
        if (first == null || second == null) {
            return false;
        }
        return first.getItem() == second.getItem() && first.getItemDamage() == second.getItemDamage()
            && ItemStack.areItemStackTagsEqual(first, second);
    }

    private ItemStack getBayModuleStack() {
        if (neuralStack == null) {
            return null;
        }
        NeuralModuleEntry entry = NeuralModuleStorage.find(neuralStack, PeripheralBayModuleDefinition.ID);
        if (entry == null) {
            return null;
        }
        ItemStack stack = entry.getStack();
        if (stack == null || stack.stackSize != 1
            || !NeuralModuleItems.matchesModule(stack, PeripheralBayModuleDefinition.ID)) {
            return null;
        }
        return stack;
    }

    private void afterWrite() {
        reload();
        markDirty();
    }

    private void reload() {
        Arrays.fill(slotCache, null);
        if (neuralStack == null) {
            return;
        }
        List<NeuralModuleEntry> entries = NeuralModuleStorage.readEntries(neuralStack);
        for (int i = 0; i < moduleSlots && i < entries.size(); i++) {
            ItemStack stack = entries.get(i)
                .getStack();
            if (stack != null) {
                slotCache[i] = stack.copy();
            }
        }
        reloadBaySlotsFromTarget();
    }
}
