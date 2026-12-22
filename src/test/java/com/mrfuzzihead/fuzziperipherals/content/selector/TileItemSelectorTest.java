package com.mrfuzzihead.fuzziperipherals.content.selector;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import dan200.computercraft.api.peripheral.IComputerAccess;

class TileItemSelectorTest {

    private static final double EPSILON = 1e-9D;

    @BeforeAll
    static void mapTileEntity() {
        try {
            TileEntity.addMapping(TileItemSelector.class, "fuzziperipherals:test_item_selector");
        } catch (IllegalArgumentException alreadyMapped) {
            // Another test or a previous run already mapped the class.
        }
    }

    private static ItemStack stack(int size) {
        return TestSelectorItems.stack(TestSelectorItems.STONE, size);
    }

    private static NBTTagCompound itemTag(ItemStack stack) {
        NBTTagCompound tag = new NBTTagCompound();
        stack.writeToNBT(tag);
        return tag;
    }

    @Test
    void gridSizeGrowsWithOccupiedSlots() {
        TileItemSelector selector = new TileItemSelector();
        assertEquals(0, selector.getGridSize());

        selector.setDisplay(0, stack(1));
        assertEquals(1, selector.getGridSize());

        selector.setDisplay(1, stack(1));
        assertEquals(2, selector.getGridSize());

        selector.setDisplay(8, stack(1));
        assertEquals(3, selector.getGridSize());
        assertEquals(3, selector.calculateGridSize());
    }

    @Test
    void setDisplaysReplacesAllSlotsAndClearsMissingEntries() {
        TileItemSelector selector = new TileItemSelector();
        selector.setDisplay(8, stack(1));
        selector.setDisplays(new ItemStack[] { stack(4), TestSelectorItems.stack(TestSelectorItems.STICK) });

        assertEquals(1, selector.getDisplay(0).stackSize);
        assertNotNull(selector.getDisplay(1));
        assertNull(selector.getDisplay(8));
        assertEquals(2, selector.getGridSize());
    }

    @Test
    void displayCopiesNormalizesAndIsDefensive() {
        TileItemSelector selector = new TileItemSelector();
        ItemStack original = stack(16);
        selector.setDisplay(4, original);

        ItemStack shown = selector.getDisplay(4);
        assertEquals(1, shown.stackSize);
        assertNotSame(original, shown);
        shown.setItemDamage(3);
        assertEquals(
            0,
            selector.getDisplay(4)
                .getItemDamage());
        assertNull(selector.getDisplay(-1));
        assertNull(selector.getDisplay(9));
    }

    @Test
    void identityWorldThenLocalClickMapsToSlotsForEveryGrid() {
        TileItemSelector selector = new TileItemSelector();
        selector.setDisplay(0, stack(1));
        assertEquals(0, selector.getClickedSlot(SelectorOrientation.UP_SOUTH, 0.5D, 1.0D, 0.5D));
        assertEquals(-1, selector.getClickedSlot(SelectorOrientation.UP_SOUTH, 0.1D, 1.0D, 0.1D));

        selector.setDisplay(1, stack(1));
        assertEquals(0, selector.getClickedSlot(SelectorOrientation.UP_SOUTH, 0.33D, 1.0D, 0.33D));
        assertEquals(1, selector.getClickedSlot(SelectorOrientation.UP_SOUTH, 0.67D, 1.0D, 0.33D));
        assertEquals(3, selector.getClickedSlot(SelectorOrientation.UP_SOUTH, 0.33D, 1.0D, 0.67D));
        assertEquals(4, selector.getClickedSlot(SelectorOrientation.UP_SOUTH, 0.67D, 1.0D, 0.67D));
        assertEquals(-1, selector.getClickedSlot(SelectorOrientation.UP_SOUTH, 0.5D, 1.0D, 0.5D));

        selector.setDisplay(8, stack(1));
        for (int slot = 0; slot < 9; slot++) {
            SelectorLayout.SlotInfo info = null;
            for (SelectorLayout.SlotInfo candidate : SelectorLayout.slots(3)) {
                if (candidate.slot == slot) {
                    info = candidate;
                }
            }
            assertNotNull(info);
            assertEquals(
                slot,
                selector.getClickedSlot(SelectorOrientation.UP_SOUTH, info.x, 1.0D, info.z),
                "slot " + slot);
        }
        assertEquals(-1, selector.getClickedSlot(SelectorOrientation.UP_SOUTH, 0.375D, 1.0D, 0.25D));
    }

    @Test
    void clickMappingWorksForAllTwelveOrientationsAndFaces() {
        TileItemSelector selector = new TileItemSelector();
        selector.setDisplay(4, stack(1));
        selector.setDisplay(8, stack(1));
        assertEquals(3, selector.getGridSize());

        for (SelectorOrientation orientation : SelectorOrientation.values()) {
            for (SelectorLayout.SlotInfo info : SelectorLayout.slots(3)) {
                double worldX = orientation.toWorldX(info.x, 1.0D, info.z);
                double worldY = orientation.toWorldY(info.x, 1.0D, info.z);
                double worldZ = orientation.toWorldZ(info.x, 1.0D, info.z);
                assertEquals(
                    info.slot,
                    selector.getClickedSlot(orientation, worldX, worldY, worldZ),
                    orientation + " slot " + info.slot);
            }
        }

        // NORTH_DOWN places the front face on the north side; its center is world-relative (0.5, 0.5, 0.0).
        assertEquals(4, selector.getClickedSlot(SelectorOrientation.NORTH_DOWN, 0.5D, 0.5D, 0.0D));
        assertEquals(-1, selector.getClickedSlot(null, 0.5D, 1.0D, 0.5D));
    }

    @Test
    void emptyVisibleSlotIsStillAHitButDoesNotOpenGui() {
        TileItemSelector selector = new TileItemSelector();
        selector.setDisplay(1, stack(1));
        assertEquals(2, selector.getGridSize());

        // Grid 2x2 includes slot 0 even though it is empty.
        assertEquals(0, selector.getClickedSlot(SelectorOrientation.UP_SOUTH, 0.33D, 1.0D, 0.33D));
        assertEquals(1, selector.getClickedSlot(SelectorOrientation.UP_SOUTH, 0.67D, 1.0D, 0.33D));
        assertEquals(-1, selector.getClickedSlot(SelectorOrientation.UP_SOUTH, 0.1D, 1.0D, 0.1D));
        selector.fireSlotClick(0);
        assertNull(selector.getDisplay(0));
    }

    @Test
    void selectionBoxTracksOrientationAndTileCoordinates() {
        TileItemSelector selector = new TileItemSelector();
        selector.xCoord = 10;
        selector.yCoord = 20;
        selector.zCoord = 30;
        selector.setDisplay(4, stack(1));
        selector.setDisplay(8, stack(1));

        SelectorLayout.SlotInfo slot = null;
        for (SelectorLayout.SlotInfo candidate : SelectorLayout.slots(3)) {
            if (candidate.slot == 4) {
                slot = candidate;
            }
        }
        assertNotNull(slot);

        AxisAlignedBB selection = selector
            .getSelection(SelectorOrientation.NORTH_DOWN, Vec3.createVectorHelper(10.5D, 20.5D, 30.0D));
        assertNotNull(selection);
        assertEquals(10.0D + 0.5D - slot.size, selection.minX, EPSILON);
        assertEquals(10.0D + 0.5D + slot.size, selection.maxX, EPSILON);
        assertEquals(20.0D + 0.5D - slot.size, selection.minY, EPSILON);
        assertEquals(20.0D + 0.5D + slot.size, selection.maxY, EPSILON);
        assertEquals(30.0D - slot.size, selection.minZ, EPSILON);
        assertEquals(30.0D + slot.size, selection.maxZ, EPSILON);
        assertNull(selector.getSelection(SelectorOrientation.NORTH_DOWN, Vec3.createVectorHelper(10.5D, 20.5D, 29.0D)));
        assertNull(selector.getSelection(SelectorOrientation.NORTH_DOWN, (Vec3) null));
        assertNull(selector.getSelection(null, Vec3.createVectorHelper(10.5D, 20.5D, 30.0D)));
        assertNull(selector.getSelection(SelectorOrientation.NORTH_DOWN, 0.5D, 0.5D, 0.5D));
    }

    @Test
    void canonicalNbtWritesStackKeysAndPreservesItemTags() {
        TileItemSelector selector = new TileItemSelector();
        ItemStack marked = TestSelectorItems.stack(TestSelectorItems.STICK, 9);
        NBTTagCompound mark = new NBTTagCompound();
        mark.setString("mark", "kept");
        marked.setTagCompound(mark);
        selector.setDisplays(
            new ItemStack[] { marked, null, null, null, TestSelectorItems.stack(TestSelectorItems.APPLE, 5) });

        NBTTagCompound tag = new NBTTagCompound();
        selector.writeToNBT(tag);
        assertTrue(tag.hasKey("Stack0", 10));
        assertTrue(tag.hasKey("Stack4", 10));
        assertFalse(tag.hasKey("slot0", 10));
        assertFalse(tag.hasKey("slot4", 10));

        TileItemSelector loaded = new TileItemSelector();
        loaded.readFromNBT(tag);
        assertEquals(1, loaded.getDisplay(0).stackSize);
        assertEquals(
            "kept",
            loaded.getDisplay(0)
                .getTagCompound()
                .getString("mark"));
        assertEquals(1, loaded.getDisplay(4).stackSize);
        assertEquals(2, loaded.getGridSize());
    }

    @Test
    void legacySlotKeysAreReadAndNormalized() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setTag("slot3", itemTag(TestSelectorItems.stack(TestSelectorItems.STICK, 12)));
        tag.setTag("slot8", itemTag(TestSelectorItems.stack(TestSelectorItems.APPLE, 3)));

        TileItemSelector loaded = new TileItemSelector();
        loaded.readFromNBT(tag);
        assertEquals(1, loaded.getDisplay(3).stackSize);
        assertEquals(1, loaded.getDisplay(8).stackSize);
        assertEquals(3, loaded.getGridSize());
    }

    @Test
    void canonicalKeyWinsAndMalformedCanonicalFallsBackToLegacyKey() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setTag("Stack0", itemTag(TestSelectorItems.stack(TestSelectorItems.STONE)));
        tag.setTag("slot0", itemTag(TestSelectorItems.stack(TestSelectorItems.APPLE)));
        tag.setString("Stack1", "not-a-compound");
        tag.setTag("slot1", itemTag(TestSelectorItems.stack(TestSelectorItems.STICK)));
        tag.setTag("Stack2", new NBTTagCompound());
        tag.setTag("slot2", itemTag(TestSelectorItems.stack(TestSelectorItems.STICK)));

        TileItemSelector loaded = new TileItemSelector();
        loaded.readFromNBT(tag);
        assertEquals(
            TestSelectorItems.STONE,
            loaded.getDisplay(0)
                .getItem());
        assertEquals(
            TestSelectorItems.STICK,
            loaded.getDisplay(1)
                .getItem());
        assertEquals(
            TestSelectorItems.STICK,
            loaded.getDisplay(2)
                .getItem());
        assertEquals(3, loaded.getGridSize());
    }

    @Test
    void writeClearsStaleCanonicalAndLegacyKeys() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setTag("Stack0", itemTag(stack(1)));
        tag.setTag("slot0", itemTag(stack(1)));
        tag.setTag("Stack8", itemTag(stack(1)));
        tag.setTag("slot8", itemTag(stack(1)));

        TileItemSelector selector = new TileItemSelector();
        selector.setDisplay(2, stack(1));
        selector.writeToNBT(tag);

        assertFalse(tag.hasKey("Stack0", 10));
        assertFalse(tag.hasKey("slot0", 10));
        assertFalse(tag.hasKey("Stack8", 10));
        assertFalse(tag.hasKey("slot8", 10));
        assertFalse(tag.hasKey("slot2", 10));
        assertTrue(tag.hasKey("Stack2", 10));
    }

    @Test
    void displayUpdatesAreBatchedIntoOneBlockSync() {
        TileItemSelector selector = new TileItemSelector();
        selector.xCoord = 2;
        selector.yCoord = 3;
        selector.zCoord = 4;
        World world = mock(World.class);
        when(world.getBlockMetadata(2, 3, 4)).thenReturn(0);
        selector.setWorldObj(world);

        selector.setDisplays(new ItemStack[] { stack(1), null, null, null, stack(1) });
        verify(world, times(1)).markBlockForUpdate(2, 3, 4);
        clearInvocations(world);

        selector.setDisplay(0, stack(1));
        verify(world, times(1)).markBlockForUpdate(2, 3, 4);
        clearInvocations(world);

        selector.clearDisplay();
        verify(world, times(1)).markBlockForUpdate(2, 3, 4);
    }

    @Test
    void slotClickQueuesOneBasedSlotAndAttachmentName() {
        TileItemSelector selector = new TileItemSelector();
        IComputerAccess computer = mock(IComputerAccess.class);
        when(computer.getAttachmentName()).thenReturn("right");
        selector.attach(computer);
        selector.setDisplay(4, stack(1));

        selector.fireSlotClick(4);

        ArgumentCaptor<Object[]> args = ArgumentCaptor.forClass(Object[].class);
        verify(computer).queueEvent(eq("slot_click"), args.capture());
        assertArrayEquals(new Object[] { 5, "right" }, args.getValue());

        clearInvocations(computer);
        selector.fireSlotClick(3);
        selector.fireSlotClick(-1);
        verify(computer, never()).queueEvent(eq("slot_click"), any(Object[].class));

        selector.detach(computer);
        selector.fireSlotClick(4);
        verify(computer, never()).queueEvent(eq("slot_click"), any(Object[].class));
    }

    @Test
    void slotClickUsesComputerSnapshotAndSurvivesCallbackFailures() {
        TileItemSelector selector = new TileItemSelector();
        IComputerAccess failing = mock(IComputerAccess.class);
        IComputerAccess detachedDuringDispatch = mock(IComputerAccess.class);
        IComputerAccess remaining = mock(IComputerAccess.class);
        when(failing.getAttachmentName()).thenReturn("left");
        when(detachedDuringDispatch.getAttachmentName()).thenReturn("back");
        when(remaining.getAttachmentName()).thenReturn("right");
        doThrow(new RuntimeException("broken pipe")).when(failing)
            .queueEvent(eq("slot_click"), any(Object[].class));
        doAnswer(invocation -> {
            selector.detach(remaining);
            return null;
        }).when(detachedDuringDispatch)
            .queueEvent(eq("slot_click"), any(Object[].class));
        doThrow(new IllegalStateException("detached")).when(remaining)
            .getAttachmentName();

        selector.attach(failing);
        selector.attach(detachedDuringDispatch);
        selector.attach(remaining);
        selector.setDisplay(4, stack(1));

        selector.fireSlotClick(4);

        ArgumentCaptor<Object[]> args = ArgumentCaptor.forClass(Object[].class);
        verify(detachedDuringDispatch).queueEvent(eq("slot_click"), args.capture());
        assertArrayEquals(new Object[] { 5, "back" }, args.getValue());
        // Snapshot includes the computer detached during dispatch; its name lookup failure falls back to an empty name.
        verify(remaining).queueEvent(eq("slot_click"), args.capture());
        assertArrayEquals(new Object[] { 5, "" }, args.getValue());
        clearInvocations(remaining);
        selector.fireSlotClick(4);
        verify(remaining, never()).queueEvent(eq("slot_click"), any(Object[].class));
    }

    @Test
    void clearRemovesEverything() {
        TileItemSelector selector = new TileItemSelector();
        selector.setDisplay(0, stack(1));
        selector.clearDisplay();
        assertNull(selector.getDisplay(0));
        assertEquals(0, selector.getGridSize());
    }

    @Test
    void useableRequiresSameTileAtWorldPositionAndWithinRange() {
        TileItemSelector selector = new TileItemSelector();
        World world = mock(World.class);
        when(world.getTileEntity(0, 0, 0)).thenReturn(selector);
        selector.setWorldObj(world);

        EntityPlayer player = mock(EntityPlayer.class);
        when(player.getDistanceSq(0.5D, 0.5D, 0.5D)).thenReturn(4.0D);
        assertTrue(selector.isUseableByPlayer(player));

        when(player.getDistanceSq(0.5D, 0.5D, 0.5D)).thenReturn(64.0D);
        assertTrue(selector.isUseableByPlayer(player));

        when(player.getDistanceSq(0.5D, 0.5D, 0.5D)).thenReturn(64.1D);
        assertFalse(selector.isUseableByPlayer(player));

        when(player.getDistanceSq(0.5D, 0.5D, 0.5D)).thenReturn(1.0D);
        when(world.getTileEntity(0, 0, 0)).thenReturn(new TileItemSelector());
        assertFalse(selector.isUseableByPlayer(player));
        selector.setWorldObj(null);
        assertFalse(selector.isUseableByPlayer(player));
        assertFalse(selector.isUseableByPlayer(null));
    }

    @Test
    void outOfRangeDisplaysAndNullDisplaysAreIgnoredOrCleared() {
        TileItemSelector selector = new TileItemSelector();
        selector.setDisplay(-1, stack(1));
        selector.setDisplay(TileItemSelector.SLOTS, stack(1));
        assertNull(selector.getDisplay(0));
        assertEquals(0, selector.getGridSize());

        selector.setDisplay(0, stack(1));
        selector.setDisplays(null);
        assertNull(selector.getDisplay(0));
        assertEquals(0, selector.getGridSize());

        assertNull(selector.getSelection(SelectorOrientation.UP_SOUTH, 0.5D, 1.0D, 0.5D));
        assertEquals(-1, selector.getClickedSlot(SelectorOrientation.UP_SOUTH, 0.5D, 1.0D, 0.5D));

        selector.attach(null);
        selector.detach(null);
        selector.setDisplay(0, stack(1));
        selector.fireSlotClick(0);
        assertEquals(-1, selector.getClickedSlot(null, 0.5D, 1.0D, 0.5D));
        selector.clearDisplay();
        assertEquals(-1, selector.getClickedSlot(SelectorOrientation.UP_SOUTH, 0.5D, 1.0D, 0.5D));
    }

    @Test
    void slotClickUsesEmptyNameWhenComputerReturnsNullAttachment() {
        TileItemSelector selector = new TileItemSelector();
        IComputerAccess computer = mock(IComputerAccess.class);
        when(computer.getAttachmentName()).thenReturn(null);
        selector.attach(computer);
        selector.setDisplay(0, stack(1));

        selector.fireSlotClick(0);

        ArgumentCaptor<Object[]> args = ArgumentCaptor.forClass(Object[].class);
        verify(computer).queueEvent(eq("slot_click"), args.capture());
        assertArrayEquals(new Object[] { 1, "" }, args.getValue());
    }

    @Test
    void nullItemStackIsClearedAndNullWorldPlayerChecksAreSafe() {
        TileItemSelector selector = new TileItemSelector();
        selector.setDisplay(0, new ItemStack((net.minecraft.item.Item) null));
        assertNull(selector.getDisplay(0));

        World world = mock(World.class);
        when(world.getTileEntity(0, 0, 0)).thenReturn(selector);
        selector.setWorldObj(world);
        assertFalse(selector.isUseableByPlayer(null));

        selector.onDataPacket(null, (S35PacketUpdateTileEntity) selector.getDescriptionPacket());
        assertEquals(SelectorOrientation.UP_SOUTH, SelectorOrientation.fromMetadata(1));
    }

    @Test
    void dataPacketWithoutWorldDoesNotTouchWorld() {
        TileItemSelector selector = new TileItemSelector();
        selector.xCoord = 1;
        selector.yCoord = 2;
        selector.zCoord = 3;
        selector.setDisplay(0, stack(1));
        S35PacketUpdateTileEntity update = (S35PacketUpdateTileEntity) selector.getDescriptionPacket();

        TileItemSelector loaded = new TileItemSelector();
        loaded.onDataPacket(null, update);
        assertNotNull(loaded.getDisplay(0));
        assertEquals(1, loaded.getGridSize());
    }

    @Test
    void descriptionPacketRoundTripsToClientAndMarksBlockForUpdate() {
        TileItemSelector selector = new TileItemSelector();
        selector.xCoord = 5;
        selector.yCoord = 6;
        selector.zCoord = 7;
        selector.setDisplay(0, stack(1));

        Packet packet = selector.getDescriptionPacket();
        assertTrue(packet instanceof S35PacketUpdateTileEntity);
        S35PacketUpdateTileEntity update = (S35PacketUpdateTileEntity) packet;
        assertNotNull(update.func_148857_g());
        assertTrue(
            update.func_148857_g()
                .hasKey("Stack0", 10));

        TileItemSelector clientTile = new TileItemSelector();
        World world = mock(World.class);
        clientTile.setWorldObj(world);
        clientTile.onDataPacket(null, update);
        assertNotNull(clientTile.getDisplay(0));
        assertEquals(
            TestSelectorItems.STONE,
            clientTile.getDisplay(0)
                .getItem());
        assertEquals(1, clientTile.getGridSize());
        verify(world).markBlockForUpdate(5, 6, 7);
    }
}
