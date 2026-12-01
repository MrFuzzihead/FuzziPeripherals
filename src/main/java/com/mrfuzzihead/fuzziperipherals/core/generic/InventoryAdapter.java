package com.mrfuzzihead.fuzziperipherals.core.generic;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Env;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Optionals;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IComputerAccess;

/**
 * Extra methods for any {@link IInventory}. These are merged onto ComputerCraft's native {@code inventory}
 * peripheral, never replace it: {@code size}, {@code list}, {@code getItemDetail}, {@code getItemLimit},
 * {@code pushItems} and {@code pullItems} remain ComputerCraft's.
 */
@Asynchronous
@PeripheralTypeId("inventory")
@FeatureGroup("fuzziperipherals-generic-inventory")
public final class InventoryAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return IInventory.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_generic_inventory";
    }

    @ScriptCallable(
        name = "find",
        description = "Find slots whose item name or display name contains the filter. An empty filter lists every occupied slot.",
        returnTypes = { ReturnType.TABLE })
    public List<Map<Object, Object>> find(IInventory inventory,
        @Arg(
            name = "filter",
            description = "Case-insensitive item name or display-name substring.",
            isNullable = true) String filter) {
        List<Map<Object, Object>> result = new ArrayList<>();
        for (int slot = 0; slot < inventory.getSizeInventory(); slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (stack != null && matches(stack, filter)) {
                Map<Object, Object> entry = new LinkedHashMap<>();
                entry.put("slot", slot + 1);
                entry.put("item", itemDetail(stack));
                result.add(entry);
            }
        }
        return result;
    }

    @ScriptCallable(
        name = "count",
        description = "Count items matching the filter. An empty filter counts every item.",
        returnTypes = { ReturnType.NUMBER })
    public int count(IInventory inventory,
        @Arg(
            name = "filter",
            description = "Case-insensitive item name or display-name substring.",
            isNullable = true) String filter) {
        int total = 0;
        for (int slot = 0; slot < inventory.getSizeInventory(); slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (stack != null && matches(stack, filter)) {
                total += stack.stackSize;
            }
        }
        return total;
    }

    @ScriptCallable(
        name = "sort",
        description = "Merge compatible stacks and compact the inventory into the lowest slots.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean sort(IInventory inventory) {
        int size = inventory.getSizeInventory();
        List<ItemStack> merged = new ArrayList<>();
        for (int slot = 0; slot < size; slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (stack != null) {
                merged.add(stack.copy());
            }
        }

        List<ItemStack> result = new ArrayList<>();
        for (ItemStack stack : merged) {
            int remaining = stack.stackSize;
            for (ItemStack existing : result) {
                if (!canMerge(existing, stack)) {
                    continue;
                }
                int limit = Math.min(existing.getMaxStackSize(), inventory.getInventoryStackLimit());
                int space = limit - existing.stackSize;
                if (space <= 0) {
                    continue;
                }
                int moved = Math.min(space, remaining);
                existing.stackSize += moved;
                remaining -= moved;
                if (remaining == 0) {
                    break;
                }
            }
            if (remaining > 0) {
                ItemStack copy = stack.copy();
                copy.stackSize = remaining;
                result.add(copy);
            }
        }

        boolean changed = false;
        for (int slot = 0; slot < size; slot++) {
            ItemStack next = slot < result.size() ? result.get(slot) : null;
            if (!sameSlot(inventory.getStackInSlot(slot), next)) {
                changed = true;
            }
            inventory.setInventorySlotContents(slot, next);
        }
        if (changed) {
            inventory.markDirty();
        }
        return changed;
    }

    @ScriptCallable(
        name = "transfer",
        description = "Move matching stacks into another attached inventory peripheral.",
        returnTypes = { ReturnType.NUMBER })
    public int transfer(IInventory inventory, @Env("computer") IComputerAccess computer,
        @Arg(name = "toName", description = "Attachment name of the target inventory peripheral.") String toName,
        @Optionals @Arg(
            name = "fromSlot",
            description = "1-based source slot; omitted means every slot.",
            isNullable = true) Integer fromSlot,
        @Arg(
            name = "toSlot",
            description = "1-based target slot; omitted means the first slot that accepts the item.",
            isNullable = true) Integer toSlot,
        @Arg(
            name = "amount",
            description = "Maximum number of items to move; omitted means as many as fit.",
            isNullable = true) Integer amount)
        throws LuaException {
        if (computer == null) {
            throw new LuaException("transfer needs an attached computer");
        }
        dan200.computercraft.api.peripheral.IPeripheral targetPeripheral = computer.getAvailablePeripheral(toName);
        if (targetPeripheral == null) {
            throw new LuaException("No peripheral named '" + toName + "'");
        }
        Object target = targetPeripheral instanceof dan200.computercraft.api.peripheral.IPeripheralTargeted
            ? ((dan200.computercraft.api.peripheral.IPeripheralTargeted) targetPeripheral).getTarget()
            : null;
        if (!(target instanceof IInventory)) {
            throw new LuaException("Peripheral '" + toName + "' is not backed by a tile inventory");
        }
        IInventory destination = (IInventory) target;
        if (destination == inventory) {
            return 0;
        }

        int budget = amount == null ? Integer.MAX_VALUE : Math.max(0, amount);
        if (budget == 0) {
            return 0;
        }

        int fromStart = 1;
        int fromEnd = inventory.getSizeInventory();
        if (fromSlot != null) {
            checkSlot(fromSlot, fromEnd, "fromSlot");
            fromStart = fromSlot;
            fromEnd = fromSlot;
        }
        if (toSlot != null) {
            checkSlot(toSlot, destination.getSizeInventory(), "toSlot");
        }

        int movedTotal = 0;
        for (int slot = fromStart; slot <= fromEnd && budget > 0; slot++) {
            ItemStack source = inventory.getStackInSlot(slot - 1);
            if (source == null) {
                continue;
            }
            ItemStack moving = source.copy();
            moving.stackSize = Math.min(source.stackSize, budget);
            int moved = insert(destination, moving, toSlot);
            if (moved > 0) {
                inventory.decrStackSize(slot - 1, moved);
                budget -= moved;
                movedTotal += moved;
            }
        }

        if (movedTotal > 0) {
            inventory.markDirty();
            destination.markDirty();
        }
        return movedTotal;
    }

    @ScriptCallable(
        name = "getItemMeta",
        description = "Get basic metadata for the item in a 1-based slot.",
        returnTypes = { ReturnType.TABLE })
    public Map<Object, Object> getItemMeta(IInventory inventory,
        @Arg(name = "slot", description = "1-based slot number.") int slot) throws LuaException {
        checkSlot(slot, inventory.getSizeInventory(), "slot");
        ItemStack stack = inventory.getStackInSlot(slot - 1);
        return stack == null ? null : itemDetail(stack);
    }

    @ScriptCallable(
        name = "getInventoryName",
        description = "Get the inventory's localised name.",
        returnTypes = { ReturnType.STRING })
    public String getInventoryName(IInventory inventory) {
        return inventory.getInventoryName();
    }

    static Map<Object, Object> itemDetail(ItemStack stack) {
        Map<Object, Object> result = new LinkedHashMap<>();
        String name = Item.itemRegistry.getNameForObject(stack.getItem());
        result.put("name", name == null ? "" : name);
        result.put("displayName", stack.getDisplayName());
        result.put("count", stack.stackSize);
        result.put("damage", stack.getItemDamage());
        result.put("maxStackSize", stack.getMaxStackSize());
        return result;
    }

    private static boolean matches(ItemStack stack, String filter) {
        if (filter == null || filter.isEmpty()) {
            return true;
        }
        String needle = filter.toLowerCase(Locale.ENGLISH);
        String name = Item.itemRegistry.getNameForObject(stack.getItem());
        if (name != null && name.toLowerCase(Locale.ENGLISH)
            .contains(needle)) {
            return true;
        }
        String display = stack.getDisplayName();
        return display != null && display.toLowerCase(Locale.ENGLISH)
            .contains(needle);
    }

    private static int insert(IInventory destination, ItemStack moving, Integer onlySlot) throws LuaException {
        int size = destination.getSizeInventory();
        int start = onlySlot == null ? 1 : onlySlot;
        int end = onlySlot == null ? size : onlySlot;
        int moved = 0;

        for (int slot = start; slot <= end && moving.stackSize > 0; slot++) {
            int index = slot - 1;
            ItemStack existing = destination.getStackInSlot(index);
            int limit = Math.min(moving.getMaxStackSize(), destination.getInventoryStackLimit());
            if (existing == null) {
                if (!destination.isItemValidForSlot(index, moving)) {
                    continue;
                }
                int amount = Math.min(moving.stackSize, limit);
                ItemStack copy = moving.copy();
                copy.stackSize = amount;
                destination.setInventorySlotContents(index, copy);
                moving.stackSize -= amount;
                moved += amount;
            } else if (canMerge(existing, moving)) {
                int space = limit - existing.stackSize;
                if (space > 0 && destination.isItemValidForSlot(index, moving)) {
                    int amount = Math.min(space, moving.stackSize);
                    existing.stackSize += amount;
                    moving.stackSize -= amount;
                    moved += amount;
                    destination.markDirty();
                }
            }
        }
        return moved;
    }

    private static void checkSlot(int slot, int size, String name) throws LuaException {
        if (slot < 1 || slot > size) {
            throw new LuaException(name + " must be between 1 and " + size + ", got " + slot);
        }
    }

    private static boolean canMerge(ItemStack first, ItemStack second) {
        if (first == null || second == null) {
            return false;
        }
        return first.getItem() == second.getItem() && first.getItemDamage() == second.getItemDamage()
            && ItemStack.areItemStackTagsEqual(first, second);
    }

    private static boolean sameSlot(ItemStack first, ItemStack second) {
        if (first == null || second == null) {
            return first == second;
        }
        return canMerge(first, second) && first.stackSize == second.stackSize;
    }
}
