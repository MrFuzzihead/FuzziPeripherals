package com.mrfuzzihead.fuzziperipherals.core.generic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.junit.jupiter.api.Test;

import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IPeripheralTargeted;

class InventoryAdapterTest {

    private static final Item TEST_ITEM = new Item();

    private final InventoryAdapter adapter = new InventoryAdapter();

    @Test
    void findListsOccupiedSlotsAndFiltersByName() {
        FakeInventory inventory = new FakeInventory(4);
        inventory.setInventorySlotContents(0, stack(5));
        inventory.setInventorySlotContents(2, stack(3));

        List<Map<Object, Object>> all = adapter.find(inventory, null);
        assertEquals(2, all.size());
        assertEquals(
            1,
            all.get(0)
                .get("slot"));
        assertEquals(
            3,
            all.get(1)
                .get("slot"));

        List<Map<Object, Object>> none = adapter.find(inventory, "does-not-exist");
        assertTrue(none.isEmpty());
    }

    @Test
    void countSumsMatchingStacks() {
        FakeInventory inventory = new FakeInventory(3);
        inventory.setInventorySlotContents(0, stack(5));
        inventory.setInventorySlotContents(2, stack(7));
        assertEquals(12, adapter.count(inventory, null));
        assertEquals(0, adapter.count(inventory, "does-not-exist"));
    }

    @Test
    void sortMergesAndCompactsCompatibleStacks() {
        FakeInventory inventory = new FakeInventory(4);
        inventory.setInventorySlotContents(0, stack(5));
        inventory.setInventorySlotContents(2, stack(7));

        assertTrue(adapter.sort(inventory));
        assertNotNull(inventory.getStackInSlot(0));
        assertEquals(12, inventory.getStackInSlot(0).stackSize);
        assertEquals(null, inventory.getStackInSlot(1));
        assertEquals(null, inventory.getStackInSlot(2));
        assertFalse(adapter.sort(inventory));
    }

    @Test
    void itemMetaAndNameAreExposed() throws Exception {
        FakeInventory inventory = new FakeInventory(2);
        inventory.setInventorySlotContents(0, stack(4));
        Map<Object, Object> meta = adapter.getItemMeta(inventory, 1);
        assertEquals(4, meta.get("count"));
        assertEquals(4, meta.get("qty"));
        assertNotNull(meta.get("id"));
        assertNotNull(meta.get("name"));
        assertEquals(meta.get("id"), meta.get("registryName"));
        assertNotNull(meta.get("display_name"));
        assertEquals("fake", adapter.getInventoryName(inventory));
        assertThrows(LuaException.class, () -> adapter.getItemMeta(inventory, 3));
    }

    @Test
    void transferMovesItemsIntoAnotherInventoryPeripheral() throws Exception {
        FakeInventory source = new FakeInventory(1);
        source.setInventorySlotContents(0, stack(10));
        FakeInventory destination = new FakeInventory(3);

        IComputerAccess computer = mock(IComputerAccess.class);
        IPeripheralTargeted peripheral = mock(IPeripheralTargeted.class);
        when(peripheral.getTarget()).thenReturn(destination);
        when(computer.getAvailablePeripheral("chest")).thenReturn(peripheral);

        int moved = adapter.transfer(source, computer, "chest", null, null, 4);
        assertEquals(4, moved);
        assertEquals(6, source.getStackInSlot(0).stackSize);
        assertEquals(4, destination.getStackInSlot(0).stackSize);
    }

    @Test
    void transferRejectsAMissingOrNonInventoryPeripheral() throws Exception {
        FakeInventory source = new FakeInventory(1);
        source.setInventorySlotContents(0, stack(1));
        IComputerAccess computer = mock(IComputerAccess.class);

        when(computer.getAvailablePeripheral("missing")).thenReturn(null);
        assertThrows(LuaException.class, () -> adapter.transfer(source, computer, "missing", null, null, null));

        IPeripheralTargeted notInventory = mock(IPeripheralTargeted.class);
        when(notInventory.getTarget()).thenReturn(new Object());
        when(computer.getAvailablePeripheral("other")).thenReturn(notInventory);
        assertThrows(LuaException.class, () -> adapter.transfer(source, computer, "other", null, null, null));
    }

    @Test
    void inventoryMetadataAndSlotHelpersWork() throws Exception {
        FakeInventory inventory = new FakeInventory(3);
        inventory.setInventorySlotContents(0, stack(2));
        inventory.setInventorySlotContents(2, stack(5));

        assertEquals(3, adapter.getInventorySize(inventory));
        assertEquals(
            2,
            adapter.getStackInSlot(inventory, 1)
                .get("count"));
        assertEquals(
            2,
            adapter.getAllStacks(inventory)
                .size());
        assertTrue(adapter.swapStacks(inventory, 1, 3));
        assertEquals(5, inventory.getStackInSlot(0).stackSize);
        assertEquals(2, inventory.getStackInSlot(2).stackSize);
        assertTrue(adapter.destroyStack(inventory, 1));
        assertEquals(null, inventory.getStackInSlot(0));
        ItemStack expanded = stack(2);
        assertSame(expanded, adapter.expandStack(expanded));
        assertTrue(adapter.condenseItems(inventory));
    }

    @Test
    void worldInventoryPushesAndPullsAcrossANeighbour() throws Exception {
        FakeInventory source = new FakeInventory(2);
        FakeInventory neighbour = new FakeInventory(2);
        source.setWorldObj(mock(World.class));
        neighbour.setWorldObj(source.getWorldObj());
        source.xCoord = 0;
        source.yCoord = 0;
        source.zCoord = 0;
        neighbour.xCoord = 1;
        neighbour.yCoord = 0;
        neighbour.zCoord = 0;
        when(
            source.getWorldObj()
                .getTileEntity(1, 0, 0)).thenReturn(neighbour);
        when(
            source.getWorldObj()
                .getTileEntity(0, 0, 0)).thenReturn(source);
        source.setInventorySlotContents(0, stack(5));

        assertEquals(4, adapter.pushItem(source, ForgeDirection.EAST, 1, 4, null));
        assertEquals(1, source.getStackInSlot(0).stackSize);
        assertEquals(4, neighbour.getStackInSlot(0).stackSize);

        assertEquals(4, adapter.pullItem(source, ForgeDirection.EAST, 1, null, null));
        assertEquals(5, source.getStackInSlot(0).stackSize);
    }

    @Test
    void worldInventoryRejectsMissingNeighboursAndBadDirections() {
        FakeInventory source = new FakeInventory(1);
        source.setWorldObj(mock(World.class));

        assertThrows(LuaException.class, () -> adapter.pushItem(source, ForgeDirection.EAST, 1, 1, null));
        assertThrows(LuaException.class, () -> adapter.pullItem(source, ForgeDirection.UNKNOWN, 1, 1, null));
    }

    private static ItemStack stack(int size) {
        return new ItemStack(TEST_ITEM, size);
    }

    private static final class FakeInventory extends TileEntity implements IInventory {

        private final ItemStack[] slots;
        private boolean dirty;

        private FakeInventory(int size) {
            slots = new ItemStack[size];
        }

        @Override
        public int getSizeInventory() {
            return slots.length;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return slots[slot];
        }

        @Override
        public ItemStack decrStackSize(int slot, int amount) {
            if (slots[slot] == null) {
                return null;
            }
            ItemStack result = slots[slot].splitStack(amount);
            if (slots[slot].stackSize <= 0) {
                slots[slot] = null;
            }
            return result;
        }

        @Override
        public ItemStack getStackInSlotOnClosing(int slot) {
            return slots[slot];
        }

        @Override
        public void setInventorySlotContents(int slot, ItemStack stack) {
            slots[slot] = stack;
        }

        @Override
        public String getInventoryName() {
            return "fake";
        }

        @Override
        public boolean hasCustomInventoryName() {
            return true;
        }

        @Override
        public int getInventoryStackLimit() {
            return 64;
        }

        @Override
        public void markDirty() {
            dirty = true;
        }

        @Override
        public boolean isUseableByPlayer(EntityPlayer player) {
            return true;
        }

        @Override
        public void openInventory() {}

        @Override
        public void closeInventory() {}

        @Override
        public boolean isItemValidForSlot(int slot, ItemStack stack) {
            return true;
        }
    }
}
