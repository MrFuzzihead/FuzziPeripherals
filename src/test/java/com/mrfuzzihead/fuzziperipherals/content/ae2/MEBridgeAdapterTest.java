package com.mrfuzzihead.fuzziperipherals.content.ae2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.Map;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.google.common.collect.ImmutableSet;

import appeng.api.implementations.tiles.IChestOrDrive;
import appeng.api.networking.IGrid;
import appeng.api.networking.IGridNode;
import appeng.api.networking.IMachineSet;
import appeng.api.networking.crafting.ICraftingCPU;
import appeng.api.networking.crafting.ICraftingGrid;
import appeng.api.networking.energy.IEnergyGrid;
import appeng.api.networking.storage.IStorageGrid;
import appeng.api.storage.IMEMonitor;
import appeng.api.storage.data.IAEItemStack;
import appeng.api.storage.data.IItemList;
import dan200.computercraft.api.lua.LuaException;

class MEBridgeAdapterTest {

    private static final class TestItem extends Item {
    }

    private final MEBridgeAdapter adapter = new MEBridgeAdapter();
    private TileMEBridge bridge;
    private IGrid grid;
    private IStorageGrid storage;
    private IMEMonitor<IAEItemStack> monitor;
    private IItemList<IAEItemStack> items;
    private IAEItemStack stack;

    @BeforeEach
    void setUp() {
        bridge = mock(TileMEBridge.class);
        grid = mock(IGrid.class);
        storage = mock(IStorageGrid.class);
        monitor = mock(IMEMonitor.class);
        items = mock(IItemList.class);
        stack = mock(IAEItemStack.class);
        when(bridge.getGrid()).thenReturn(grid);
        when(grid.getCache(IStorageGrid.class)).thenReturn(storage);
        when(storage.getItemInventory()).thenReturn(monitor);
        when(monitor.getStorageList()).thenReturn(items);
        when(items.iterator()).thenAnswer(
            invocation -> Collections.singletonList(stack)
                .iterator());
        when(stack.getItemStack()).thenReturn(new ItemStack(new TestItem(), 1));
        when(stack.getStackSize()).thenReturn(12L);
        when(stack.getCountRequestable()).thenReturn(3L);
        when(stack.isCraftable()).thenReturn(true);
        when(stack.getItemDamage()).thenReturn(0);
    }

    @Test
    void listMethodsFilterAndFormatEntries() throws Exception {
        Map<Integer, Map<Object, Object>> all = adapter.listAll(bridge);
        assertEquals(1, all.size());
        assertEquals(
            12L,
            all.get(1)
                .get("amount"));
        assertEquals(
            3L,
            all.get(1)
                .get("requestable"));
        assertEquals(
            Boolean.TRUE,
            all.get(1)
                .get("craftable"));
        assertEquals(
            1,
            adapter.listItems(bridge)
                .size());
        assertEquals(
            1,
            adapter.listCraft(bridge)
                .size());

        when(stack.isCraftable()).thenReturn(false);
        assertTrue(
            adapter.listCraft(bridge)
                .isEmpty());
    }

    @Test
    void energyComesFromTheGridEnergyCache() throws Exception {
        IEnergyGrid energy = mock(IEnergyGrid.class);
        when(grid.getCache(IEnergyGrid.class)).thenReturn(energy);
        when(energy.getStoredPower()).thenReturn(100.0D);
        when(energy.getMaxStoredPower()).thenReturn(400.0D);
        when(energy.isNetworkPowered()).thenReturn(true);

        Map<Object, Object> result = adapter.getEnergy(bridge);
        assertEquals(100.0D, result.get("stored"));
        assertEquals(400.0D, result.get("maxStored"));
        assertEquals(Boolean.TRUE, result.get("powered"));
    }

    @Test
    void cellMethodsWalkGridMachines() throws Exception {
        IChestOrDrive drive = mock(IChestOrDrive.class);
        IGridNode node = mock(IGridNode.class);
        IMachineSet machines = mock(IMachineSet.class);
        when(grid.getNodes()).thenReturn(machines);
        when(machines.iterator()).thenAnswer(
            invocation -> Collections.singletonList(node)
                .iterator());
        when(node.getMachine()).thenReturn(drive);
        when(drive.getCellCount()).thenReturn(10);
        when(drive.getCellStatus(0)).thenReturn(2);
        when(drive.getCellType(0)).thenReturn(0);

        assertEquals(10, adapter.getCellCount(bridge));
        assertEquals(2, adapter.getCellStatus(bridge, 1));
        assertEquals(
            10,
            adapter.getCells(bridge)
                .size());
    }

    @Test
    void craftingCpuDetailsComeFromTheCraftingGrid() throws Exception {
        ICraftingGrid crafting = mock(ICraftingGrid.class);
        ICraftingCPU cpu = mock(ICraftingCPU.class);
        when(grid.getCache(ICraftingGrid.class)).thenReturn(crafting);
        when(crafting.getCpus()).thenReturn(ImmutableSet.of(cpu));
        when(cpu.getName()).thenReturn("CPU");
        when(cpu.isBusy()).thenReturn(true);

        assertEquals(
            1,
            adapter.getCraftingCPUs(bridge)
                .size());
        assertEquals(
            "CPU",
            adapter.getCraftingCPUs(bridge)
                .get(0)
                .get("name"));
    }

    @Test
    void missingGridRaisesALuaError() {
        when(bridge.getGrid()).thenReturn(null);

        assertFalse(
            adapter.getAdditionalTypes()
                .isEmpty());
        org.junit.jupiter.api.Assertions.assertThrows(LuaException.class, () -> adapter.listAll(bridge));
    }
}
