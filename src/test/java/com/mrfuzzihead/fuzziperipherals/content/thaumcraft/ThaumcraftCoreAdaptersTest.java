package com.mrfuzzihead.fuzziperipherals.content.thaumcraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.Test;

import dan200.computercraft.api.lua.LuaException;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aspects.IAspectContainer;
import thaumcraft.api.aspects.IEssentiaTransport;
import thaumcraft.api.nodes.INode;
import thaumcraft.api.nodes.NodeModifier;
import thaumcraft.api.nodes.NodeType;
import thaumcraft.common.tiles.TileAlembic;
import thaumcraft.common.tiles.TileArcaneBore;
import thaumcraft.common.tiles.TileDeconstructionTable;
import thaumcraft.common.tiles.TileJarBrain;
import thaumcraft.common.tiles.TileJarFillable;
import thaumcraft.common.tiles.TileSensor;

class ThaumcraftCoreAdaptersTest {

    @Test
    void aspectContainerConvertsAndCountsAspects() throws LuaException {
        IAspectContainer container = mock(IAspectContainer.class);
        AspectList aspects = new AspectList().add(Aspect.AIR, 7)
            .add(Aspect.FIRE, 3);
        when(container.getAspects()).thenReturn(aspects);

        ThaumcraftAspectContainerAdapter adapter = new ThaumcraftAspectContainerAdapter();
        List<Map<Object, Object>> list = adapter.getAspects(container);
        assertEquals(2, list.size());
        assertEquals(7, adapter.getAspectCount(container, Aspect.AIR.getTag()));
        assertEquals(3, adapter.getAspectCount(container, Aspect.FIRE.getName()));
        assertEquals(
            7,
            adapter.getAspectTable(container)
                .get(Aspect.AIR.getTag()));
        assertEquals(
            7,
            adapter.getAspectsSum(container)
                .get(Aspect.AIR.getName()));
        assertThrows(LuaException.class, () -> adapter.getAspectCount(container, "not-an-aspect"));
    }

    @Test
    void emptyJarReportsItsFilterAtZero() {
        TileJarFillable jar = mock(TileJarFillable.class);
        jar.aspectFilter = Aspect.AIR;
        when(jar.getAspects()).thenReturn(new AspectList());

        List<Map<Object, Object>> aspects = new ThaumcraftAspectContainerAdapter().getAspects(jar);
        assertEquals(1, aspects.size());
        assertEquals(
            Aspect.AIR.getName(),
            aspects.get(0)
                .get("name"));
        assertEquals(
            0,
            aspects.get(0)
                .get("quantity"));
    }

    @Test
    void essentiaTransportExposesReadOnlyState() {
        IEssentiaTransport transport = mock(IEssentiaTransport.class);
        when(transport.getEssentiaType(null)).thenReturn(Aspect.FIRE);
        when(transport.getEssentiaAmount(null)).thenReturn(12);
        when(transport.getSuctionType(null)).thenReturn(Aspect.AIR);
        when(transport.getSuctionAmount(null)).thenReturn(64);
        when(transport.getMinimumSuction()).thenReturn(32);
        when(transport.isConnectable(null)).thenReturn(true);
        when(transport.canInputFrom(null)).thenReturn(true);
        when(transport.canOutputTo(null)).thenReturn(false);
        when(transport.renderExtendedTube()).thenReturn(true);

        ThaumcraftEssentiaTransportAdapter adapter = new ThaumcraftEssentiaTransportAdapter();
        assertEquals(Aspect.FIRE.getTag(), adapter.getEssentiaType(transport, null));
        assertEquals(12, adapter.getEssentiaAmount(transport, null));
        assertEquals(Aspect.AIR.getTag(), adapter.getSuctionType(transport, null));
        assertEquals(64, adapter.getSuctionAmount(transport, null));
        assertEquals(32, adapter.getMinimumSuction(transport));
        assertTrue(adapter.isConnectable(transport, null));
        assertTrue(adapter.canInputFrom(transport, null));
        assertFalse(adapter.canOutputTo(transport, null));
        assertTrue(adapter.renderExtendedTube(transport));
    }

    @Test
    void nodeAdapterExposesTypeModifierBaseAndVis() {
        INode node = mock(INode.class);
        when(node.getNodeType()).thenReturn(NodeType.PURE);
        when(node.getNodeModifier()).thenReturn(NodeModifier.BRIGHT);
        when(node.getId()).thenReturn("node-1");
        when(node.getAspectsBase()).thenReturn(new AspectList().add(Aspect.AIR, 5));
        when(node.getNodeVisBase(Aspect.AIR)).thenReturn(5);

        ThaumcraftNodeAdapter adapter = new ThaumcraftNodeAdapter();
        assertEquals("PURE", adapter.getNodeType(node));
        assertEquals("BRIGHT", adapter.getNodeModifier(node));
        assertEquals("node-1", adapter.getNodeId(node));
        assertEquals(
            1,
            adapter.getAspectsBase(node)
                .size());
        assertEquals(5, adapter.getNodeVisBase(node, Aspect.AIR.getTag()));
    }

    @Test
    void jarAndBrainAdaptersExposeFields() {
        TileJarFillable jar = mock(TileJarFillable.class);
        jar.aspect = Aspect.FIRE;
        jar.aspectFilter = Aspect.AIR;
        jar.amount = 9;
        jar.maxAmount = 64;
        jar.lid = 2;
        ThaumcraftJarAdapter jarAdapter = new ThaumcraftJarAdapter();
        assertEquals(Aspect.AIR.getName(), jarAdapter.getAspectFilter(jar));
        assertEquals(Aspect.AIR.getTag(), jarAdapter.getAspectFilterTag(jar));
        assertEquals(Aspect.FIRE.getTag(), jarAdapter.getAspect(jar));
        assertEquals(9, jarAdapter.getAmount(jar));
        assertEquals(64, jarAdapter.getMaxAmount(jar));
        assertEquals(2, jarAdapter.getLid(jar));

        TileJarBrain brain = mock(TileJarBrain.class);
        brain.xp = 100;
        brain.xpMax = 2000;
        ThaumcraftBrainJarAdapter brainAdapter = new ThaumcraftBrainJarAdapter();
        assertEquals(100, brainAdapter.getXP(brain));
        assertEquals(2000, brainAdapter.getMaxXP(brain));
    }

    @Test
    void alembicAdapterExposesContentsAndPlacement() {
        TileAlembic alembic = mock(TileAlembic.class);
        alembic.aspect = Aspect.FIRE;
        alembic.aspectFilter = Aspect.AIR;
        alembic.amount = 4;
        alembic.maxAmount = 32;
        alembic.aboveFurnace = true;
        alembic.aboveAlembic = false;

        ThaumcraftAlembicAdapter adapter = new ThaumcraftAlembicAdapter();
        assertEquals(Aspect.FIRE.getTag(), adapter.getAspect(alembic));
        assertEquals(Aspect.AIR.getName(), adapter.getAspectFilter(alembic));
        assertEquals(4, adapter.getAmount(alembic));
        assertEquals(32, adapter.getMaxAmount(alembic));
        assertTrue(adapter.isAboveFurnace(alembic));
        assertFalse(adapter.isAboveAlembic(alembic));
    }

    @Test
    void boreAdapterReportsToolsAndRadius() {
        TileArcaneBore bore = mock(TileArcaneBore.class);
        bore.hasFocus = true;
        bore.hasPickaxe = true;
        bore.area = 1;
        bore.maxRadius = 2;
        bore.speed = 3;
        when(bore.gettingPower()).thenReturn(true);
        when(bore.getStackInSlot(1)).thenReturn(new ItemStack(new TestPickaxe()));

        ThaumcraftArcaneBoreAdapter adapter = new ThaumcraftArcaneBoreAdapter();
        assertTrue(adapter.hasFocus(bore));
        assertTrue(adapter.hasPickaxe(bore));
        assertFalse(adapter.isPickaxeBroken(bore));
        assertTrue(adapter.isWorking(bore));
        assertEquals(7, adapter.getRadius(bore));
        assertEquals(3, adapter.getSpeed(bore));
        assertFalse(adapter.hasNativeClusters(bore));
        assertEquals(0, adapter.getFortune(bore));
        assertFalse(adapter.hasSilkTouch(bore));
    }

    @Test
    void earAdapterReadsAndValidatesNoteAndTone() throws LuaException {
        TileSensor ear = mock(TileSensor.class);
        ear.note = 4;
        ear.tone = 2;
        ear.redstoneSignal = 7;
        ThaumcraftArcaneEarAdapter adapter = new ThaumcraftArcaneEarAdapter();
        assertEquals(4, adapter.getNote(ear));
        assertEquals(2, adapter.getTone(ear));
        assertEquals(7, adapter.getRedstoneSignal(ear));
        adapter.setNote(ear, 12);
        adapter.setTone(ear, 3);
        assertEquals(12, ear.note);
        assertEquals(3, ear.tone);
        assertThrows(LuaException.class, () -> adapter.setNote(ear, 25));
        assertThrows(LuaException.class, () -> adapter.setTone(ear, 5));
    }

    @Test
    void deconstructorAdapterReportsItemAspectAndProgress() {
        TileDeconstructionTable table = mock(TileDeconstructionTable.class);
        table.aspect = Aspect.AIR;
        table.breaktime = 10;
        when(table.getStackInSlot(0)).thenReturn(new ItemStack(new Item()));
        ThaumcraftDeconstructionAdapter adapter = new ThaumcraftDeconstructionAdapter();
        assertTrue(adapter.hasAspect(table));
        assertEquals(Aspect.AIR.getTag(), adapter.getAspect(table));
        assertTrue(adapter.hasItem(table));
        assertEquals(10, adapter.getBreakTime(table));
        assertEquals(75, adapter.getProgress(table));
    }

    private static final class TestPickaxe extends Item {

        @Override
        public int getMaxDamage() {
            return 100;
        }
    }
}
