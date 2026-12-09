package com.mrfuzzihead.fuzziperipherals.core.generic;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Env;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Optionals;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;
import com.mrfuzzihead.fuzziperipherals.core.meta.ItemMetadata;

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
        name = "getInventorySize",
        description = "Get the number of slots in this inventory.",
        returnTypes = { ReturnType.NUMBER })
    public int getInventorySize(IInventory inventory) {
        return inventory.getSizeInventory();
    }

    @ScriptCallable(
        name = "getStackInSlot",
        description = "Get item details from a 1-based slot, or nil when the slot is empty.",
        returnTypes = { ReturnType.TABLE })
    public Map<Object, Object> getStackInSlot(IInventory inventory,
        @Arg(name = "slot", description = "1-based slot number.") int slot) throws LuaException {
        checkSlot(slot, inventory.getSizeInventory(), "slot");
        ItemStack stack = inventory.getStackInSlot(slot - 1);
        return stack == null ? null : itemDetail(stack);
    }

    @ScriptCallable(
        name = "getAllStacks",
        description = "Get every occupied slot, keyed by its 1-based slot number.",
        returnTypes = { ReturnType.TABLE })
    public Map<Object, Object> getAllStacks(IInventory inventory) {
        Map<Object, Object> result = new LinkedHashMap<>();
        for (int slot = 0; slot < inventory.getSizeInventory(); slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (stack != null) {
                result.put(slot + 1, itemDetail(stack));
            }
        }
        return result;
    }

    @ScriptCallable(
        name = "condenseItems",
        description = "Alias for sort(): merge compatible stacks and compact them into the lowest slots.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean condenseItems(IInventory inventory) {
        return sort(inventory);
    }

    @ScriptCallable(
        name = "swapStacks",
        description = "Swap the contents of two 1-based slots.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean swapStacks(IInventory inventory, @Arg(name = "from", description = "First 1-based slot.") int from,
        @Arg(name = "to", description = "Second 1-based slot.") int to) throws LuaException {
        checkSlot(from, inventory.getSizeInventory(), "from");
        checkSlot(to, inventory.getSizeInventory(), "to");
        if (from == to) {
            return false;
        }
        int fromIndex = from - 1;
        int toIndex = to - 1;
        ItemStack first = inventory.getStackInSlot(fromIndex);
        ItemStack second = inventory.getStackInSlot(toIndex);
        if ((second != null && !inventory.isItemValidForSlot(fromIndex, second))
            || (first != null && !inventory.isItemValidForSlot(toIndex, first))) {
            throw new LuaException("One of the slots does not accept the other stack");
        }
        inventory.setInventorySlotContents(fromIndex, second);
        inventory.setInventorySlotContents(toIndex, first);
        inventory.markDirty();
        return true;
    }

    @ScriptCallable(
        name = "destroyStack",
        description = "Delete the stack in a 1-based slot. Returns whether anything was destroyed.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean destroyStack(IInventory inventory,
        @Arg(name = "slot", description = "1-based slot number.") int slot) throws LuaException {
        checkSlot(slot, inventory.getSizeInventory(), "slot");
        if (inventory.getStackInSlot(slot - 1) == null) {
            return false;
        }
        inventory.setInventorySlotContents(slot - 1, null);
        inventory.markDirty();
        return true;
    }

    @ScriptCallable(
        name = "expandStack",
        description = "Return a full item table for an item table or item name argument.",
        returnTypes = { ReturnType.TABLE })
    public ItemStack expandStack(@Arg(name = "stack", description = "Item table to expand.") ItemStack stack) {
        return stack;
    }

    @ScriptCallable(
        name = "pullItem",
        description = "Pull an item from a 1-based slot in an adjacent inventory into this inventory.",
        returnTypes = { ReturnType.NUMBER })
    public int pullItem(IInventory inventory,
        @Arg(name = "direction", description = "Adjacent inventory direction.") ForgeDirection direction,
        @Arg(name = "fromSlot", description = "1-based source slot in the adjacent inventory.") int fromSlot,
        @Optionals @Arg(
            name = "maxAmount",
            description = "Maximum number of items to move; defaults to 64.",
            isNullable = true) Integer maxAmount,
        @Optionals @Arg(
            name = "intoSlot",
            description = "1-based destination slot; omitted means the first accepting slot.",
            isNullable = true) Integer intoSlot)
        throws LuaException {
        TileEntity tile = requireTile(inventory);
        IInventory source = neighbor(tile, direction);
        checkSlot(fromSlot, source.getSizeInventory(), "fromSlot");
        if (intoSlot != null) {
            checkSlot(intoSlot, inventory.getSizeInventory(), "intoSlot");
        }
        int budget = maxAmount == null ? 64 : maxAmount;
        if (budget <= 0) {
            return 0;
        }
        int moved = move(
            source,
            fromSlot - 1,
            inventory,
            intoSlot,
            budget,
            direction.getOpposite()
                .ordinal(),
            direction.ordinal());
        if (moved > 0) {
            inventory.markDirty();
            source.markDirty();
        }
        return moved;
    }

    @ScriptCallable(
        name = "pullItemIntoSlot",
        description = "OpenPeripheral-compatible alias for pullItem().",
        returnTypes = { ReturnType.NUMBER })
    public int pullItemIntoSlot(IInventory inventory,
        @Arg(name = "direction", description = "Adjacent inventory direction.") ForgeDirection direction,
        @Arg(name = "fromSlot", description = "1-based source slot in the adjacent inventory.") int fromSlot,
        @Optionals @Arg(
            name = "maxAmount",
            description = "Maximum number of items to move; defaults to 64.",
            isNullable = true) Integer maxAmount,
        @Optionals @Arg(
            name = "intoSlot",
            description = "1-based destination slot; omitted means the first accepting slot.",
            isNullable = true) Integer intoSlot)
        throws LuaException {
        return pullItem(inventory, direction, fromSlot, maxAmount, intoSlot);
    }

    @ScriptCallable(
        name = "pushItem",
        description = "Push an item from a 1-based slot in this inventory into an adjacent inventory.",
        returnTypes = { ReturnType.NUMBER })
    public int pushItem(IInventory inventory,
        @Arg(name = "direction", description = "Adjacent inventory direction.") ForgeDirection direction,
        @Arg(name = "fromSlot", description = "1-based source slot in this inventory.") int fromSlot,
        @Optionals @Arg(
            name = "maxAmount",
            description = "Maximum number of items to move; defaults to 64.",
            isNullable = true) Integer maxAmount,
        @Optionals @Arg(
            name = "intoSlot",
            description = "1-based destination slot; omitted means the first accepting slot.",
            isNullable = true) Integer intoSlot)
        throws LuaException {
        TileEntity tile = requireTile(inventory);
        IInventory destination = neighbor(tile, direction);
        checkSlot(fromSlot, inventory.getSizeInventory(), "fromSlot");
        if (intoSlot != null) {
            checkSlot(intoSlot, destination.getSizeInventory(), "intoSlot");
        }
        int budget = maxAmount == null ? 64 : maxAmount;
        if (budget <= 0) {
            return 0;
        }
        int moved = move(
            inventory,
            fromSlot - 1,
            destination,
            intoSlot,
            budget,
            direction.ordinal(),
            direction.getOpposite()
                .ordinal());
        if (moved > 0) {
            inventory.markDirty();
            destination.markDirty();
        }
        return moved;
    }

    @ScriptCallable(
        name = "pushItemIntoSlot",
        description = "OpenPeripheral-compatible alias for pushItem().",
        returnTypes = { ReturnType.NUMBER })
    public int pushItemIntoSlot(IInventory inventory,
        @Arg(name = "direction", description = "Adjacent inventory direction.") ForgeDirection direction,
        @Arg(name = "fromSlot", description = "1-based source slot in this inventory.") int fromSlot,
        @Optionals @Arg(
            name = "maxAmount",
            description = "Maximum number of items to move; defaults to 64.",
            isNullable = true) Integer maxAmount,
        @Optionals @Arg(
            name = "intoSlot",
            description = "1-based destination slot; omitted means the first accepting slot.",
            isNullable = true) Integer intoSlot)
        throws LuaException {
        return pushItem(inventory, direction, fromSlot, maxAmount, intoSlot);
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

    private static TileEntity requireTile(IInventory inventory) throws LuaException {
        if (!(inventory instanceof TileEntity)) {
            throw new LuaException("World inventory methods require a tile entity inventory");
        }
        TileEntity tile = (TileEntity) inventory;
        if (tile.getWorldObj() == null) {
            throw new LuaException("Inventory has no world");
        }
        return tile;
    }

    private static IInventory neighbor(TileEntity tile, ForgeDirection direction) throws LuaException {
        if (direction == null || direction == ForgeDirection.UNKNOWN) {
            throw new LuaException("A valid adjacent direction is required");
        }
        World world = tile.getWorldObj();
        TileEntity neighbor = world.getTileEntity(
            tile.xCoord + direction.offsetX,
            tile.yCoord + direction.offsetY,
            tile.zCoord + direction.offsetZ);
        if (!(neighbor instanceof IInventory)) {
            throw new LuaException("No adjacent inventory in that direction");
        }
        return (IInventory) neighbor;
    }

    private static int move(IInventory source, int sourceSlot, IInventory destination, Integer destinationSlot,
        int budget, int sourceSide, int destinationSide) throws LuaException {
        ItemStack sourceStack = source.getStackInSlot(sourceSlot);
        if (sourceStack == null || !canExtract(source, sourceSlot, sourceStack, sourceSide)) {
            return 0;
        }
        ItemStack moving = sourceStack.copy();
        moving.stackSize = Math.min(budget, sourceStack.stackSize);
        int moved = insert(destination, moving, destinationSlot, destinationSide);
        if (moved > 0) {
            source.decrStackSize(sourceSlot, moved);
        }
        return moved;
    }

    private static boolean canExtract(IInventory inventory, int slot, ItemStack stack, int side) {
        if (side == ForgeDirection.UNKNOWN.ordinal()) {
            return true;
        }
        if (!(inventory instanceof ISidedInventory)) {
            return true;
        }
        ISidedInventory sided = (ISidedInventory) inventory;
        return contains(sided.getAccessibleSlotsFromSide(side), slot) && sided.canExtractItem(slot, stack, side);
    }

    private static boolean canInsert(IInventory inventory, int slot, ItemStack stack, int side) {
        if (side == ForgeDirection.UNKNOWN.ordinal()) {
            return inventory.isItemValidForSlot(slot, stack);
        }
        if (!(inventory instanceof ISidedInventory)) {
            return inventory.isItemValidForSlot(slot, stack);
        }
        ISidedInventory sided = (ISidedInventory) inventory;
        return contains(sided.getAccessibleSlotsFromSide(side), slot) && sided.canInsertItem(slot, stack, side);
    }

    private static boolean contains(int[] slots, int slot) {
        if (slots == null) {
            return false;
        }
        for (int candidate : slots) {
            if (candidate == slot) {
                return true;
            }
        }
        return false;
    }

    public static Map<Object, Object> itemDetail(ItemStack stack) {
        Map<Object, Object> result = new LinkedHashMap<>();
        String registryName = Item.itemRegistry.getNameForObject(stack.getItem());
        if (registryName == null) {
            registryName = "";
        }
        String modId = "minecraft";
        String shortName = registryName;
        int separator = registryName.indexOf(':');
        if (separator >= 0) {
            modId = registryName.substring(0, separator);
            shortName = registryName.substring(separator + 1);
        }
        String displayName = stack.getDisplayName();
        String rawName = stack.getUnlocalizedName();
        if (rawName == null) {
            rawName = "";
        }

        // OpenPeripheral-compatible basic keys, alongside the original flat-table keys.
        result.put("id", registryName);
        result.put("name", shortName);
        result.put("mod_id", modId);
        result.put("display_name", displayName);
        result.put("raw_name", rawName.toLowerCase(Locale.ENGLISH));
        result.put("qty", stack.stackSize);
        result.put("dmg", stack.getItemDamage());
        result.put("max_dmg", stack.getMaxDamage());
        result.put("max_size", stack.getMaxStackSize());
        if (stack.getItem()
            .showDurabilityBar(stack)) {
            result.put(
                "health_bar",
                stack.getItem()
                    .getDurabilityForDisplay(stack));
        }

        // Keep the existing FuzziPeripherals keys for current programs.
        result.put("registryName", registryName);
        result.put("displayName", displayName);
        result.put("count", stack.stackSize);
        result.put("damage", stack.getItemDamage());
        result.put("maxStackSize", stack.getMaxStackSize());
        ItemMetadata.append(stack, result);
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
        return insert(destination, moving, onlySlot, ForgeDirection.UNKNOWN.ordinal());
    }

    private static int insert(IInventory destination, ItemStack moving, Integer onlySlot, int side)
        throws LuaException {
        int size = destination.getSizeInventory();
        int start = onlySlot == null ? 1 : onlySlot;
        int end = onlySlot == null ? size : onlySlot;
        int moved = 0;

        for (int slot = start; slot <= end && moving.stackSize > 0; slot++) {
            int index = slot - 1;
            ItemStack existing = destination.getStackInSlot(index);
            int limit = Math.min(moving.getMaxStackSize(), destination.getInventoryStackLimit());
            if (existing == null) {
                if (!canInsert(destination, index, moving, side)) {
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
                if (space > 0 && canInsert(destination, index, moving, side)) {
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
