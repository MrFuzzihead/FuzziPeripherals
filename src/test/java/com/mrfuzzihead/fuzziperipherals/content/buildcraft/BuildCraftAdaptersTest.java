package com.mrfuzzihead.fuzziperipherals.content.buildcraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Collections;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.util.ForgeDirection;

import org.junit.jupiter.api.Test;

import buildcraft.api.gates.IGate;
import buildcraft.api.statements.IStatement;
import buildcraft.api.statements.StatementSlot;
import buildcraft.api.tiles.IControllable;
import buildcraft.api.tiles.IHasWork;
import buildcraft.api.transport.IPipe;
import buildcraft.api.transport.IPipeTile;
import buildcraft.api.transport.PipeWire;
import buildcraft.api.transport.pluggable.PipePluggable;

class BuildCraftAdaptersTest {

    @Test
    void pipeAdapterReadsTypeWireGateAndPluggable() {
        IPipeTile tile = mock(IPipeTile.class);
        IPipe pipe = mock(IPipe.class);
        IGate gate = mock(IGate.class);
        IStatement statement = mock(IStatement.class);
        StatementSlot slot = new StatementSlot();
        slot.statement = statement;
        PipePluggable pluggable = mock(PipePluggable.class);
        when(tile.getPipeType()).thenReturn(IPipeTile.PipeType.ITEM);
        when(tile.getPipeColor()).thenReturn(2);
        when(tile.isPipeConnected(ForgeDirection.NORTH)).thenReturn(true);
        when(tile.getPipe()).thenReturn(pipe);
        when(pipe.hasGate(ForgeDirection.NORTH)).thenReturn(true);
        when(pipe.isWired(PipeWire.RED)).thenReturn(true);
        when(pipe.isWireActive(PipeWire.RED)).thenReturn(true);
        when(pipe.getGate(ForgeDirection.NORTH)).thenReturn(gate);
        when(gate.getTriggers()).thenReturn(Collections.singletonList(statement));
        when(gate.getActions()).thenReturn(Collections.singletonList(statement));
        when(gate.getActiveActions()).thenReturn(Collections.singletonList(slot));
        when(statement.getUniqueTag()).thenReturn("buildcraft.trigger");
        when(tile.hasPipePluggable(ForgeDirection.NORTH)).thenReturn(true);
        when(tile.hasBlockingPluggable(ForgeDirection.NORTH)).thenReturn(false);
        when(tile.getPipePluggable(ForgeDirection.NORTH)).thenReturn(pluggable);
        when(pluggable.isBlocking(tile, ForgeDirection.NORTH)).thenReturn(false);

        BuildCraftPipeAdapter adapter = new BuildCraftPipeAdapter();
        assertEquals("ITEM", adapter.getPipeType(tile));
        assertEquals(2, adapter.getPipeColor(tile));
        assertTrue(adapter.isPipeConnected(tile, ForgeDirection.NORTH));
        assertTrue(adapter.hasGate(tile, ForgeDirection.NORTH));
        assertTrue(adapter.isWired(tile, PipeWire.RED));
        assertTrue(adapter.isWireActive(tile, PipeWire.RED));
        Map<Object, Object> gateData = adapter.getGate(tile, ForgeDirection.NORTH);
        assertEquals(Arrays.asList("buildcraft.trigger"), gateData.get("triggers"));
        assertEquals(Arrays.asList("buildcraft.trigger"), gateData.get("activeActions"));
        Map<Object, Object> pluggableData = adapter.getPluggable(tile, ForgeDirection.NORTH);
        assertFalse((Boolean) pluggableData.get("blocking"));
        assertEquals("", adapter.getPipeType(mock(IPipeTile.class)));
    }

    @Test
    void machineAndControllableAdaptersReadState() {
        IHasWork machine = mock(IHasWork.class);
        when(machine.hasWork()).thenReturn(true);
        assertTrue(new BuildCraftMachineAdapter().hasWork(machine));

        IControllable controllable = mock(IControllable.class);
        when(controllable.getControlMode()).thenReturn(IControllable.Mode.On);
        assertEquals("On", new BuildCraftControllableAdapter().getControlMode(controllable));
    }

    private static final class TestFacadeItem extends Item implements buildcraft.api.facades.IFacadeItem {

        @Override
        public buildcraft.api.facades.FacadeType getFacadeType(ItemStack stack) {
            return buildcraft.api.facades.FacadeType.Basic;
        }

        @Override
        public ItemStack getFacadeForBlock(Block block, int meta) {
            return null;
        }

        @Override
        public Block[] getBlocksForFacade(ItemStack stack) {
            return new Block[] { net.minecraft.init.Blocks.stone };
        }

        @Override
        public int[] getMetaValuesForFacade(ItemStack stack) {
            return new int[] { 0 };
        }
    }

    @Test
    void robotMetadataReadsEntityState() {
        buildcraft.api.robots.EntityRobotBase robot = mock(buildcraft.api.robots.EntityRobotBase.class);
        when(robot.getRobotId()).thenReturn(42L);
        when(robot.getEnergy()).thenReturn(100);
        when(robot.isMoving()).thenReturn(true);
        when(robot.containsItems()).thenReturn(false);
        when(robot.hasFreeSlot()).thenReturn(true);
        Map<Object, Object> details = new java.util.LinkedHashMap<>();
        new BuildCraftRobotMetadata().addDetails(robot, details);
        assertTrue(details.get("robot") instanceof Map);
        assertEquals(42L, ((Map<?, ?>) details.get("robot")).get("id"));
    }

    @Test
    void facadeMetadataReadsFacadeData() {
        ItemStack stack = new ItemStack(new TestFacadeItem());
        Map<Object, Object> details = new java.util.LinkedHashMap<>();
        new BuildCraftFacadeMetadata().addDetails(stack, details);
        assertTrue(details.get("facade") instanceof Map);
    }
}
