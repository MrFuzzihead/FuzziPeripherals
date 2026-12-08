package com.mrfuzzihead.fuzziperipherals.content.ae2;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Future;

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
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import appeng.api.AEApi;
import appeng.api.config.Actionable;
import appeng.api.implementations.tiles.IChestOrDrive;
import appeng.api.networking.IGrid;
import appeng.api.networking.IGridHost;
import appeng.api.networking.IGridNode;
import appeng.api.networking.crafting.ICraftingCPU;
import appeng.api.networking.crafting.ICraftingCallback;
import appeng.api.networking.crafting.ICraftingGrid;
import appeng.api.networking.crafting.ICraftingJob;
import appeng.api.networking.crafting.ICraftingLink;
import appeng.api.networking.energy.IEnergyGrid;
import appeng.api.networking.security.MachineSource;
import appeng.api.networking.storage.IStorageGrid;
import appeng.api.storage.IMEMonitor;
import appeng.api.storage.data.IAEItemStack;
import appeng.api.storage.data.IAEStack;
import cpw.mods.fml.common.registry.GameRegistry;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IComputerAccess;

/** The ME Bridge's Lua surface. */
@Asynchronous
@PeripheralTypeId("me_bridge")
@FeatureGroup("fuzziperipherals-ae2")
public final class MEBridgeAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileMEBridge.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_ae2_me_bridge";
    }

    @Override
    public Set<String> getAdditionalTypes() {
        return new java.util.LinkedHashSet<>(Arrays.asList("meBridge"));
    }

    @Override
    public void attach(Object target, IComputerAccess computer) {
        if (target instanceof TileMEBridge) {
            ((TileMEBridge) target).addComputer(computer);
        }
    }

    @Override
    public void detach(Object target, IComputerAccess computer) {
        if (target instanceof TileMEBridge) {
            ((TileMEBridge) target).removeComputer(computer);
        }
    }

    @ScriptCallable(
        name = "listAll",
        description = "List every item known to the ME network, including craftable and requestable entries.",
        returnTypes = { ReturnType.TABLE })
    public Map<Integer, Map<Object, Object>> listAll(TileMEBridge bridge) throws LuaException {
        return list(bridge, EntryFilter.ALL);
    }

    @ScriptCallable(
        name = "listItems",
        description = "List items with a positive stored amount.",
        returnTypes = { ReturnType.TABLE })
    public Map<Integer, Map<Object, Object>> listItems(TileMEBridge bridge) throws LuaException {
        return list(bridge, EntryFilter.STORED);
    }

    @ScriptCallable(
        name = "listCraft",
        description = "List items that the network can craft.",
        returnTypes = { ReturnType.TABLE })
    public Map<Integer, Map<Object, Object>> listCraft(TileMEBridge bridge) throws LuaException {
        return list(bridge, EntryFilter.CRAFTABLE);
    }

    @ScriptCallable(
        name = "getItemDetail",
        description = "Get one item's stored, requestable and craftable amounts.",
        returnTypes = { ReturnType.TABLE })
    public Map<Object, Object> getItemDetail(TileMEBridge bridge,
        @Arg(name = "item", description = "Item name, optionally followed by metadata.") String spec)
        throws LuaException {
        IAEItemStack stack = find(monitor(bridge), parseItem(spec));
        return stack == null ? null : itemDetail(stack);
    }

    @ScriptCallable(
        name = "getAvailableItemCount",
        description = "Count how many of an item are currently stored.",
        returnTypes = { ReturnType.NUMBER })
    public long getAvailableItemCount(TileMEBridge bridge,
        @Arg(name = "item", description = "Item name, optionally followed by metadata.") String spec)
        throws LuaException {
        IAEItemStack stack = find(monitor(bridge), parseItem(spec));
        return stack == null ? 0L : stack.getStackSize();
    }

    @ScriptCallable(
        name = "retrieve",
        description = "Extract items from the ME network into an adjacent inventory.",
        returnTypes = { ReturnType.NUMBER })
    public int retrieve(TileMEBridge bridge,
        @Arg(name = "item", description = "Item name, optionally followed by metadata.") String spec,
        @Arg(name = "amount", description = "Maximum number of items to retrieve.") int amount,
        @Arg(name = "direction", description = "Direction of the destination inventory.") ForgeDirection direction)
        throws LuaException {
        if (amount <= 0) {
            return 0;
        }
        IMEMonitor<IAEItemStack> monitor = monitor(bridge);
        IAEItemStack stored = find(monitor, parseItem(spec));
        if (stored == null) {
            return 0;
        }
        IInventory destination = adjacent(bridge, direction);
        int side = direction.getOpposite()
            .ordinal();
        ItemStack template = stored.getItemStack()
            .copy();
        template.stackSize = 1;
        int capacity = capacity(destination, template, side);
        int request = Math.min(amount, (int) Math.min(Integer.MAX_VALUE, stored.getStackSize()));
        request = Math.min(request, capacity);
        if (request <= 0) {
            return 0;
        }

        IAEItemStack requestStack = stored.copy();
        requestStack.setStackSize(request);
        MachineSource source = new MachineSource(bridge);
        IAEItemStack extracted = monitor.extractItems(requestStack, Actionable.MODULATE, source);
        if (extracted == null || extracted.getStackSize() <= 0) {
            return 0;
        }
        int remaining = (int) extracted.getStackSize();
        for (int slot = 0; slot < destination.getSizeInventory() && remaining > 0; slot++) {
            if (!canInsert(destination, slot, template, side)) {
                continue;
            }
            ItemStack existing = destination.getStackInSlot(slot);
            if (existing != null && !sameItem(existing, template)) {
                continue;
            }
            int limit = Math.min(template.getMaxStackSize(), destination.getInventoryStackLimit());
            int room = existing == null ? limit : limit - existing.stackSize;
            if (room <= 0) {
                continue;
            }
            int moved = Math.min(room, remaining);
            if (existing == null) {
                ItemStack copy = template.copy();
                copy.stackSize = moved;
                destination.setInventorySlotContents(slot, copy);
            } else {
                existing.stackSize += moved;
            }
            remaining -= moved;
        }
        destination.markDirty();
        if (remaining > 0) {
            IAEItemStack refund = extracted.copy();
            refund.setStackSize(remaining);
            monitor.injectItems(refund, Actionable.MODULATE, source);
        }
        return (int) extracted.getStackSize() - remaining;
    }

    @ScriptCallable(
        name = "craft",
        description = "Start an ME crafting job for an item.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean craft(TileMEBridge bridge,
        @Arg(name = "item", description = "Item name, optionally followed by metadata.") String spec,
        @Arg(name = "amount", description = "Number of items to craft.") int amount) throws LuaException {
        if (amount <= 0) {
            throw new LuaException("amount must be positive");
        }
        IGrid grid = requireGrid(bridge);
        IMEMonitor<IAEItemStack> monitor = monitor(bridge);
        IAEItemStack stored = find(monitor, parseItem(spec));
        if (stored == null || !stored.isCraftable()) {
            return false;
        }
        ICraftingGrid crafting = grid.getCache(ICraftingGrid.class);
        if (crafting == null) {
            throw new LuaException("The network has no crafting grid");
        }
        final IAEItemStack request = stored.copy();
        request.setStackSize(amount);
        final MachineSource source = new MachineSource(bridge);
        final String requestedSpec = spec;
        try {
            Future<ICraftingJob> future = crafting
                .beginCraftingJob(bridge.getWorldObj(), grid, source, request, new ICraftingCallback() {

                    @Override
                    public void calculationComplete(ICraftingJob job) {
                        if (job == null) {
                            bridge.queueEvent("craftingFailed", requestedSpec);
                            return;
                        }
                        ICraftingLink link = crafting.submitJob(job, null, null, false, source, true);
                        if (link == null) {
                            bridge.queueEvent("craftingFailed", requestedSpec);
                            return;
                        }
                        bridge.queueEvent("craftingComplete", stackDetail(job.getOutput()), job.getByteTotal());
                    }
                });
            return future != null;
        } catch (RuntimeException e) {
            throw new LuaException("Could not start crafting: " + e.getMessage());
        }
    }

    @ScriptCallable(
        name = "getEnergy",
        description = "Get the ME network's stored power and recent usage.",
        returnTypes = { ReturnType.TABLE })
    public Map<Object, Object> getEnergy(TileMEBridge bridge) throws LuaException {
        IGrid grid = requireGrid(bridge);
        IEnergyGrid energy = grid.getCache(IEnergyGrid.class);
        if (energy == null) {
            throw new LuaException("The network has no energy grid");
        }
        Map<Object, Object> result = new LinkedHashMap<>();
        result.put("stored", energy.getStoredPower());
        result.put("maxStored", energy.getMaxStoredPower());
        result.put("avgUsage", energy.getAvgPowerUsage());
        result.put("avgInjection", energy.getAvgPowerInjection());
        result.put("idleUsage", energy.getIdlePowerUsage());
        result.put("powered", energy.isNetworkPowered());
        return result;
    }

    @ScriptCallable(
        name = "getCellCount",
        description = "Get the number of storage-cell slots visible on the network.",
        returnTypes = { ReturnType.NUMBER })
    public int getCellCount(TileMEBridge bridge) throws LuaException {
        return cells(bridge).size();
    }

    @ScriptCallable(
        name = "getCellStatus",
        description = "Get one storage cell's status code (0 empty, 1-4 as AE defines them).",
        returnTypes = { ReturnType.NUMBER })
    public int getCellStatus(TileMEBridge bridge,
        @Arg(name = "index", description = "1-based cell slot index.") int index) throws LuaException {
        List<CellRef> cells = cells(bridge);
        checkIndex(index, cells.size(), "index");
        CellRef cell = cells.get(index - 1);
        return cell.drive.getCellStatus(cell.slot);
    }

    @ScriptCallable(
        name = "getCells",
        description = "List storage cells with their drive slot and status.",
        returnTypes = { ReturnType.TABLE })
    public List<Map<Object, Object>> getCells(TileMEBridge bridge) throws LuaException {
        List<Map<Object, Object>> result = new ArrayList<>();
        for (CellRef cell : cells(bridge)) {
            Map<Object, Object> entry = new LinkedHashMap<>();
            entry.put("slot", cell.slot + 1);
            entry.put("status", cell.drive.getCellStatus(cell.slot));
            entry.put("type", cell.drive.getCellType(cell.slot));
            entry.put("powered", cell.drive.isPowered());
            result.add(entry);
        }
        return result;
    }

    @ScriptCallable(
        name = "getCraftingCPUs",
        description = "List the crafting CPUs on the network.",
        returnTypes = { ReturnType.TABLE })
    public List<Map<Object, Object>> getCraftingCPUs(TileMEBridge bridge) throws LuaException {
        IGrid grid = requireGrid(bridge);
        ICraftingGrid crafting = grid.getCache(ICraftingGrid.class);
        if (crafting == null) {
            throw new LuaException("The network has no crafting grid");
        }
        List<Map<Object, Object>> result = new ArrayList<>();
        for (ICraftingCPU cpu : crafting.getCpus()) {
            Map<Object, Object> entry = new LinkedHashMap<>();
            entry.put("name", cpu.getName());
            entry.put("busy", cpu.isBusy());
            entry.put("availableStorage", cpu.getAvailableStorage());
            entry.put("usedStorage", cpu.getUsedStorage());
            entry.put("coProcessors", cpu.getCoProcessors());
            entry.put("remaining", cpu.getRemainingItemCount());
            entry.put("start", cpu.getStartItemCount());
            entry.put("elapsed", cpu.getElapsedTime());
            entry.put("suspended", cpu.isSuspended());
            IAEStack<?> output = cpu.getFinalMultiOutput();
            if (output != null) {
                entry.put("output", stackDetail(output));
            }
            result.add(entry);
        }
        return result;
    }

    private static Map<Integer, Map<Object, Object>> list(TileMEBridge bridge, EntryFilter filter) throws LuaException {
        Map<Integer, Map<Object, Object>> result = new LinkedHashMap<>();
        int index = 1;
        for (IAEItemStack stack : monitor(bridge).getStorageList()) {
            if (!filter.accepts(stack)) {
                continue;
            }
            result.put(index++, itemDetail(stack));
        }
        return result;
    }

    private static IAEItemStack find(IMEMonitor<IAEItemStack> monitor, ItemStack template) {
        IAEItemStack wanted = AEApi.instance()
            .storage()
            .createItemStack(template);
        for (IAEItemStack stack : monitor.getStorageList()) {
            if (stack.isSameType(wanted)) {
                return stack;
            }
        }
        return null;
    }

    private static IMEMonitor<IAEItemStack> monitor(TileMEBridge bridge) throws LuaException {
        IStorageGrid storage = requireGrid(bridge).getCache(IStorageGrid.class);
        if (storage == null || storage.getItemInventory() == null) {
            throw new LuaException("The ME Bridge is not connected to an item storage network");
        }
        return storage.getItemInventory();
    }

    private static IGrid requireGrid(TileMEBridge bridge) throws LuaException {
        if (bridge.getGrid() == null) {
            throw new LuaException("The ME Bridge is not connected to a network");
        }
        return bridge.getGrid();
    }

    private static List<CellRef> cells(TileMEBridge bridge) throws LuaException {
        List<CellRef> result = new ArrayList<>();
        IGrid grid = requireGrid(bridge);
        for (IGridNode node : grid.getNodes()) {
            IGridHost machine = node.getMachine();
            if (!(machine instanceof IChestOrDrive)) {
                continue;
            }
            IChestOrDrive drive = (IChestOrDrive) machine;
            for (int slot = 0; slot < drive.getCellCount(); slot++) {
                result.add(new CellRef(drive, slot));
            }
        }
        return result;
    }

    private static IInventory adjacent(TileMEBridge bridge, ForgeDirection direction) throws LuaException {
        if (direction == null || direction == ForgeDirection.UNKNOWN) {
            throw new LuaException("A destination direction is required");
        }
        World world = bridge.getWorldObj();
        if (world == null) {
            throw new LuaException("The ME Bridge has no world");
        }
        TileEntity tile = world.getTileEntity(
            bridge.xCoord + direction.offsetX,
            bridge.yCoord + direction.offsetY,
            bridge.zCoord + direction.offsetZ);
        if (!(tile instanceof IInventory)) {
            throw new LuaException("No adjacent inventory in that direction");
        }
        return (IInventory) tile;
    }

    private static int capacity(IInventory inventory, ItemStack template, int side) {
        int capacity = 0;
        int limit = Math.min(template.getMaxStackSize(), inventory.getInventoryStackLimit());
        for (int slot = 0; slot < inventory.getSizeInventory(); slot++) {
            if (!canInsert(inventory, slot, template, side)) {
                continue;
            }
            ItemStack existing = inventory.getStackInSlot(slot);
            if (existing == null) {
                capacity += limit;
            } else if (sameItem(existing, template)) {
                capacity += Math.max(0, limit - existing.stackSize);
            }
        }
        return capacity;
    }

    private static boolean canInsert(IInventory inventory, int slot, ItemStack stack, int side) {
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

    private static boolean sameItem(ItemStack first, ItemStack second) {
        return first.getItem() == second.getItem() && first.getItemDamage() == second.getItemDamage()
            && ItemStack.areItemStackTagsEqual(first, second);
    }

    private static ItemStack parseItem(String spec) throws LuaException {
        if (spec == null || spec.trim()
            .isEmpty()) {
            throw new LuaException("An item name is required");
        }
        String[] parts = spec.trim()
            .split("\\s+");
        String[] name = parts[0].split(":", 2);
        if (name.length != 2) {
            throw new LuaException("Item must be written as 'mod:name' or 'mod:name meta'");
        }
        Item item = GameRegistry.findItem(name[0], name[1]);
        if (item == null) {
            throw new LuaException("Unknown item " + spec);
        }
        int meta = 0;
        if (parts.length > 1) {
            try {
                meta = Integer.parseInt(parts[1]);
            } catch (NumberFormatException e) {
                throw new LuaException("Invalid metadata in " + spec);
            }
        }
        return new ItemStack(item, 1, meta);
    }

    private static Map<Object, Object> itemDetail(IAEItemStack stack) {
        return detail(stack.getItemStack(), stack.getStackSize(), stack.getCountRequestable(), stack.isCraftable());
    }

    private static Map<Object, Object> stackDetail(IAEStack<?> stack) {
        if (stack instanceof IAEItemStack) {
            return itemDetail((IAEItemStack) stack);
        }
        Map<Object, Object> detail = new LinkedHashMap<>();
        detail.put("amount", stack == null ? 0L : stack.getStackSize());
        detail.put(
            "type",
            stack == null ? ""
                : stack.getStackType()
                    .getId());
        return detail;
    }

    private static Map<Object, Object> detail(ItemStack stack, long amount, long requestable, boolean craftable) {
        Map<Object, Object> detail = new LinkedHashMap<>();
        String name = stack == null || stack.getItem() == null ? ""
            : String.valueOf(Item.itemRegistry.getNameForObject(stack.getItem()));
        detail.put("name", name);
        detail.put("displayName", stack == null ? "" : stack.getDisplayName());
        detail.put("meta", stack == null ? 0 : stack.getItemDamage());
        detail.put("amount", amount);
        detail.put("requestable", requestable);
        detail.put("craftable", craftable);
        return detail;
    }

    private static void checkIndex(int index, int size, String name) throws LuaException {
        if (index < 1 || index > size) {
            throw new LuaException(name + " must be between 1 and " + size + ", got " + index);
        }
    }

    private enum EntryFilter {

        ALL,
        STORED,
        CRAFTABLE;

        boolean accepts(IAEItemStack stack) {
            if (this == STORED) {
                return stack.getStackSize() > 0;
            }
            if (this == CRAFTABLE) {
                return stack.isCraftable();
            }
            return true;
        }
    }

    private static final class CellRef {

        private final IChestOrDrive drive;
        private final int slot;

        private CellRef(IChestOrDrive drive, int slot) {
            this.drive = drive;
            this.slot = slot;
        }
    }
}
