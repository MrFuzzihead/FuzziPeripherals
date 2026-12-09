package com.mrfuzzihead.fuzziperipherals.content.mystcraft;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.common.util.ForgeDirection;

import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Optionals;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;
import com.xcompwiz.mystcraft.api.item.IItemPageCollection;
import com.xcompwiz.mystcraft.tileentity.TileEntityDesk;

import dan200.computercraft.api.lua.ILuaObject;
import dan200.computercraft.api.lua.LuaException;

/** Mystcraft writing desk notebook and symbol-page integration. */
@PeripheralTypeId("mystcraft_writing_desk")
@FeatureGroup("fuzziperipherals-mystcraft")
public final class MystcraftWritingDeskAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileEntityDesk.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_mystcraft_desk";
    }

    @ScriptCallable(
        name = "getMaxNotebookCount",
        description = "Maximum notebooks this desk can store.",
        returnTypes = { ReturnType.NUMBER })
    public int getMaxNotebookCount(TileEntityDesk desk) {
        return desk.getMaxSurfaceTabCount();
    }

    @ScriptCallable(
        name = "getNotebook",
        description = "Get a notebook wrapper by 1-based desk slot.",
        returnTypes = { ReturnType.OBJECT })
    public ILuaObject getNotebook(TileEntityDesk desk,
        @Arg(name = "slot", description = "1-based notebook surface slot.") int slot) throws LuaException {
        return notebook(desk, slot);
    }

    @ScriptCallable(
        name = "getNotebookName",
        description = "Display name of a notebook in a 1-based desk slot.",
        returnTypes = { ReturnType.STRING })
    public String getNotebookName(TileEntityDesk desk,
        @Arg(name = "slot", description = "1-based notebook surface slot.") int slot) throws LuaException {
        return notebook(desk, slot).name();
    }

    @ScriptCallable(
        name = "getNotebookSize",
        description = "Page count of a notebook in a 1-based desk slot.",
        returnTypes = { ReturnType.NUMBER })
    public int getNotebookSize(TileEntityDesk desk,
        @Arg(name = "slot", description = "1-based notebook surface slot.") int slot) throws LuaException {
        return notebook(desk, slot).pages()
            .size();
    }

    @ScriptCallable(
        name = "getNotebookStackInSlot",
        description = "One page from a notebook, 1-based slot.",
        returnTypes = { ReturnType.TABLE })
    public ItemStack getNotebookStackInSlot(TileEntityDesk desk,
        @Arg(name = "slot", description = "1-based notebook surface slot.") int slot,
        @Arg(name = "page", description = "1-based page slot.") int page) throws LuaException {
        List<ItemStack> pages = notebook(desk, slot).pages();
        int index = page - 1;
        if (index < 0 || index >= pages.size()) {
            throw new LuaException("page out of range");
        }
        return pages.get(index);
    }

    @ScriptCallable(
        name = "getLastNotebookSlot",
        description = "Highest occupied notebook slot, or 0 when empty.",
        returnTypes = { ReturnType.NUMBER })
    public int getLastNotebookSlot(TileEntityDesk desk) {
        for (int slot = desk.getMaxSurfaceTabCount() - 1; slot >= 0; slot--) {
            if (desk.getTabItem((byte) slot) != null) {
                return slot + 1;
            }
        }
        return 0;
    }

    @ScriptCallable(
        name = "writeSymbol",
        description = "Copy a notebook page symbol onto the desk surface.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean writeSymbol(TileEntityDesk desk,
        @Arg(name = "deskSlot", description = "1-based notebook slot.") int deskSlot,
        @Arg(name = "notebookSlot", description = "1-based page slot in that notebook.") int notebookSlot)
        throws LuaException {
        if (MystcraftAccess.pageApi == null) {
            throw new LuaException("Mystcraft page API is unavailable");
        }
        MystcraftNotebookWrapper notebook = notebook(desk, deskSlot);
        List<ItemStack> pages = notebook.pages();
        int index = notebookSlot - 1;
        if (index < 0 || index >= pages.size()) {
            throw new LuaException("notebookSlot out of range");
        }
        String symbol = MystcraftAccess.pageApi.getPageSymbol(pages.get(index));
        if (symbol == null) {
            return false;
        }
        EntityPlayer player = FakePlayerFactory.getMinecraft(world(desk));
        desk.writeSymbol(player, symbol);
        return true;
    }

    @ScriptCallable(
        name = "pushNotebookPage",
        description = "Move a page from a notebook into an adjacent inventory.",
        returnTypes = { ReturnType.NUMBER })
    public int pushNotebookPage(TileEntityDesk desk,
        @Arg(name = "deskSlot", description = "1-based notebook slot.") int deskSlot,
        @Arg(name = "direction", description = "Direction of the destination inventory.") ForgeDirection direction,
        @Arg(name = "fromSlot", description = "1-based page slot in the notebook.") int fromSlot,
        @Optionals @Arg(name = "intoSlot", description = "Optional 1-based destination slot.") Integer intoSlot)
        throws LuaException {
        MystcraftNotebookWrapper notebook = notebook(desk, deskSlot);
        List<ItemStack> pages = notebook.pages();
        int index = fromSlot - 1;
        if (index < 0 || index >= pages.size()) {
            throw new LuaException("fromSlot out of range");
        }
        ItemStack page = pages.get(index);
        ItemStack removed = notebook.removePage(page);
        if (removed == null) {
            throw new LuaException("No page in notebook slot");
        }
        int moved = insert(adjacentInventory(desk, direction), removed, intoSlot == null ? -1 : intoSlot - 1);
        if (moved < removed.stackSize) {
            ItemStack remainder = removed.copy();
            remainder.stackSize -= moved;
            notebook.addPage(remainder);
        }
        return moved;
    }

    @ScriptCallable(
        name = "pullNotebookPage",
        description = "Pull a page from an adjacent inventory into a notebook.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean pullNotebookPage(TileEntityDesk desk,
        @Arg(name = "deskSlot", description = "1-based notebook slot.") int deskSlot,
        @Arg(name = "direction", description = "Direction of the source inventory.") ForgeDirection direction,
        @Arg(name = "fromSlot", description = "1-based source slot.") int fromSlot) throws LuaException {
        IInventory inventory = adjacentInventory(desk, direction);
        int index = fromSlot - 1;
        if (index < 0 || index >= inventory.getSizeInventory()) {
            throw new LuaException("fromSlot out of range");
        }
        ItemStack stack = inventory.getStackInSlot(index);
        if (stack == null) {
            throw new LuaException("Source inventory slot is empty");
        }
        MystcraftNotebookWrapper notebook = notebook(desk, deskSlot);
        ItemStack remainder = notebook.addPage(stack.copy());
        inventory.setInventorySlotContents(index, remainder);
        inventory.markDirty();
        return remainder == null;
    }

    private static MystcraftNotebookWrapper notebook(TileEntityDesk desk, int slot) throws LuaException {
        int index = slot - 1;
        if (index < 0 || index >= desk.getMaxSurfaceTabCount()) {
            throw new LuaException("slot out of range");
        }
        ItemStack stack = desk.getTabItem((byte) index);
        if (stack == null) {
            throw new LuaException("Empty notebook slot");
        }
        Item item = stack.getItem();
        if (!(item instanceof IItemPageCollection)) {
            throw new LuaException("Item in slot is not a page collection");
        }
        return new MystcraftNotebookWrapper(world(desk), (IItemPageCollection) item, stack);
    }

    private static WorldServer world(TileEntityDesk desk) throws LuaException {
        if (!(desk.getWorldObj() instanceof WorldServer)) {
            throw new LuaException("Writing desk is not on a server world");
        }
        return (WorldServer) desk.getWorldObj();
    }

    private static IInventory adjacentInventory(TileEntityDesk desk, ForgeDirection direction) throws LuaException {
        if (direction == null || direction == ForgeDirection.UNKNOWN) {
            throw new LuaException("Invalid direction");
        }
        TileEntity tile = desk.getWorldObj()
            .getTileEntity(
                desk.xCoord + direction.offsetX,
                desk.yCoord + direction.offsetY,
                desk.zCoord + direction.offsetZ);
        if (!(tile instanceof IInventory)) {
            throw new LuaException("Target direction is not a valid inventory");
        }
        return (IInventory) tile;
    }

    private static int insert(IInventory inventory, ItemStack stack, int preferredSlot) {
        int remaining = stack.stackSize;
        if (preferredSlot >= 0 && preferredSlot < inventory.getSizeInventory()) {
            remaining = insertIntoSlot(inventory, stack, preferredSlot, remaining);
        } else {
            for (int slot = 0; slot < inventory.getSizeInventory() && remaining > 0; slot++) {
                remaining = insertIntoSlot(inventory, stack, slot, remaining);
            }
        }
        inventory.markDirty();
        return stack.stackSize - remaining;
    }

    private static int insertIntoSlot(IInventory inventory, ItemStack stack, int slot, int remaining) {
        if (remaining <= 0 || !inventory.isItemValidForSlot(slot, stack)) {
            return remaining;
        }
        ItemStack existing = inventory.getStackInSlot(slot);
        int limit = Math.min(inventory.getInventoryStackLimit(), stack.getMaxStackSize());
        if (existing == null) {
            int amount = Math.min(remaining, limit);
            ItemStack placed = stack.copy();
            placed.stackSize = amount;
            inventory.setInventorySlotContents(slot, placed);
            return remaining - amount;
        }
        if (!existing.isItemEqual(stack) || !ItemStack.areItemStackTagsEqual(existing, stack)) {
            return remaining;
        }
        int space = limit - existing.stackSize;
        if (space <= 0) {
            return remaining;
        }
        int amount = Math.min(space, remaining);
        existing.stackSize += amount;
        inventory.setInventorySlotContents(slot, existing);
        return remaining - amount;
    }
}
