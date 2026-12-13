package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesHostRegistry;
import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesMessage;

/** Host-owned passive HUD state: queue delegation plus NBT and invalidation clears. */
class TileGlassesDebugHostMessagesTest {

    private static final String TEST_MAPPING = "fuzziperipherals:test_glasses_debug_host_messages";

    private int maxMessages;
    private int maxLength;

    @BeforeAll
    static void mapTileEntity() {
        try {
            TileEntity.addMapping(TileGlassesDebugHost.class, TEST_MAPPING);
        } catch (IllegalArgumentException alreadyMapped) {
            // Another test class already mapped the tile class.
        }
    }

    @BeforeEach
    void captureConfig() {
        maxMessages = Config.glassesMaxMessages;
        maxLength = Config.glassesMaxMessageLength;
    }

    @AfterEach
    void restore() {
        Config.glassesMaxMessages = maxMessages;
        Config.glassesMaxMessageLength = maxLength;
        GlassesHostRegistry.clear();
    }

    @Test
    void addMessageFillsTheHostQueue() {
        TileGlassesDebugHost tile = new TileGlassesDebugHost();

        int id = tile.addMessage("hello", 0x123456, 0.5F);

        assertTrue(id > 0);
        List<GlassesMessage> messages = tile.getMessages();
        assertEquals(1, messages.size());
        assertEquals(id, messages.get(0).id);
        assertEquals("hello", messages.get(0).text);
        assertEquals(0x123456, messages.get(0).color);
        assertEquals(0.5F, messages.get(0).alpha);
        assertEquals(0, messages.get(0).createdTick);
        assertEquals(1, tile.getMessageRevision());
    }

    @Test
    void addMessageRejectsEmptyAndOversizedText() {
        Config.glassesMaxMessageLength = 3;
        TileGlassesDebugHost tile = new TileGlassesDebugHost();

        assertEquals(0, tile.addMessage("", 0xFFFFFF, 1.0F));
        assertEquals(0, tile.addMessage(null, 0xFFFFFF, 1.0F));
        assertEquals(0, tile.addMessage("abcd", 0xFFFFFF, 1.0F));
        assertTrue(
            tile.getMessages()
                .isEmpty());
    }

    @Test
    void queueEvictsOldestAtTheConfiguredCap() {
        Config.glassesMaxMessages = 2;
        TileGlassesDebugHost tile = new TileGlassesDebugHost();

        tile.addMessage("one", 0xFFFFFF, 1.0F);
        tile.addMessage("two", 0xFFFFFF, 1.0F);
        tile.addMessage("three", 0xFFFFFF, 1.0F);

        List<GlassesMessage> messages = tile.getMessages();
        assertEquals(2, messages.size());
        assertEquals("two", messages.get(0).text);
        assertEquals("three", messages.get(1).text);
    }

    @Test
    void messagesSurviveSync() {
        TileGlassesDebugHost tile = new TileGlassesDebugHost();
        tile.addMessage("hello", 0xFFFFFF, 1.0F);

        tile.sync();

        assertEquals(
            1,
            tile.getMessages()
                .size());
    }

    @Test
    void clearMessagesBumpsRevision() {
        TileGlassesDebugHost tile = new TileGlassesDebugHost();
        tile.addMessage("hello", 0xFFFFFF, 1.0F);
        int revision = tile.getMessageRevision();

        tile.clearMessages();

        assertTrue(
            tile.getMessages()
                .isEmpty());
        assertEquals(revision + 1, tile.getMessageRevision());
    }

    @Test
    void readFromNbtClearsMessagesAndHudState() {
        TileGlassesDebugHost tile = new TileGlassesDebugHost();
        tile.getOrCreateTerminalId();
        tile.addMessage("hello", 0xFFFFFF, 1.0F);
        tile.setHudBackground(0x112233, 0.5F);
        tile.setHudVisible(true);

        tile.readFromNBT(new NBTTagCompound());

        assertTrue(
            tile.getMessages()
                .isEmpty());
        assertEquals(0, tile.getHudBackground());
        assertEquals(0.0F, tile.getHudBackgroundAlpha());
        assertFalse(tile.isHudVisible());
    }

    @Test
    void invalidationClearsMessagesAndHudState() {
        TileGlassesDebugHost tile = new TileGlassesDebugHost();
        tile.addMessage("hello", 0xFFFFFF, 1.0F);
        tile.setHudBackground(0x112233, 0.5F);
        tile.setHudVisible(true);

        tile.invalidate();

        assertTrue(
            tile.getMessages()
                .isEmpty());
        assertFalse(tile.isHudVisible());
        assertEquals(0, tile.getHudBackground());
        assertEquals(0.0F, tile.getHudBackgroundAlpha());
    }

    @Test
    void chunkUnloadClearsMessagesAndHudState() {
        TileGlassesDebugHost tile = new TileGlassesDebugHost();
        tile.addMessage("hello", 0xFFFFFF, 1.0F);
        tile.setHudVisible(true);

        tile.onChunkUnload();

        assertTrue(
            tile.getMessages()
                .isEmpty());
        assertFalse(tile.isHudVisible());
    }

    @Test
    void detachAndDimensionChangeClearHostState() {
        TileGlassesDebugHost tile = new TileGlassesDebugHost();
        EntityPlayerMP player = org.mockito.Mockito.mock(EntityPlayerMP.class);
        org.mockito.Mockito.when(player.getUniqueID())
            .thenReturn(java.util.UUID.randomUUID());
        tile.addMessage("hello", 0xFFFFFF, 1.0F);
        tile.setHudVisible(true);

        tile.onUserDimensionChanged(player);
        assertTrue(
            tile.getMessages()
                .isEmpty());
        assertFalse(tile.isHudVisible());

        tile.addMessage("again", 0xFFFFFF, 1.0F);
        tile.setHudBackground(0x112233, 1.0F);
        tile.setHudVisible(true);
        tile.onUserDetached(player);
        assertTrue(
            tile.getMessages()
                .isEmpty());
        assertEquals(0, tile.getHudBackground());
        assertEquals(0.0F, tile.getHudBackgroundAlpha());
        assertFalse(tile.isHudVisible());
    }

    @Test
    void hudConfigIsClampedAndReadBack() {
        TileGlassesDebugHost tile = new TileGlassesDebugHost();

        tile.setHudBackground(0x112233, 2.0F);
        assertEquals(0x112233, tile.getHudBackground());
        assertEquals(1.0F, tile.getHudBackgroundAlpha());

        tile.setHudBackground(0x445566, -1.0F);
        assertEquals(0.0F, tile.getHudBackgroundAlpha());
    }

    @Test
    void hudBackgroundColorIsMaskedToRgb() {
        TileGlassesDebugHost tile = new TileGlassesDebugHost();

        tile.setHudBackground(0xFF112233, 0.5F);

        assertEquals(0x112233, tile.getHudBackground());
    }

    @Test
    void createdTickUsesTheWorldTime() {
        TileGlassesDebugHost tile = new TileGlassesDebugHost();
        World world = mock(World.class);
        when(world.getTotalWorldTime()).thenReturn(0x100000007L);
        setWorld(tile, world);

        tile.addMessage("hello", 0xFFFFFF, 1.0F);

        assertEquals(
            7,
            tile.getMessages()
                .get(0).createdTick);
    }

    @Test
    void configCapsFloorAtOne() {
        Config.glassesMaxMessages = 0;
        Config.glassesMaxMessageLength = 0;
        TileGlassesDebugHost tile = new TileGlassesDebugHost();

        assertEquals(0, tile.addMessage("ab", 0xFFFFFF, 1.0F));
        assertEquals(1, tile.addMessage("a", 0xFFFFFF, 1.0F));
        assertEquals(2, tile.addMessage("b", 0xFFFFFF, 1.0F));

        assertEquals(
            1,
            tile.getMessages()
                .size());
        assertEquals(
            "b",
            tile.getMessages()
                .get(0).text);
    }

    @Test
    void idsKeepIncreasingAcrossClear() {
        TileGlassesDebugHost tile = new TileGlassesDebugHost();

        int first = tile.addMessage("one", 0xFFFFFF, 1.0F);
        tile.clearMessages();
        int second = tile.addMessage("two", 0xFFFFFF, 1.0F);

        assertEquals(1, first);
        assertEquals(2, second);
    }

    @Test
    void writtenNbtDoesNotPersistMessagesOrHudState() {
        TileGlassesDebugHost tile = new TileGlassesDebugHost();
        long terminalId = tile.getOrCreateTerminalId();
        tile.addMessage("hello", 0xFFFFFF, 1.0F);
        tile.setHudBackground(0x112233, 0.5F);
        tile.setHudVisible(true);

        NBTTagCompound stored = new NBTTagCompound();
        tile.writeToNBT(stored);

        TileGlassesDebugHost restored = new TileGlassesDebugHost();
        restored.readFromNBT(stored);

        assertEquals(terminalId, restored.getTerminalId());
        assertTrue(
            restored.getMessages()
                .isEmpty());
        assertEquals(0, restored.getHudBackground());
        assertEquals(0.0F, restored.getHudBackgroundAlpha());
        assertFalse(restored.isHudVisible());
    }

    @Test
    void getMessagesReturnsAnUnmodifiableSnapshot() {
        TileGlassesDebugHost tile = new TileGlassesDebugHost();
        tile.addMessage("hello", 0xFFFFFF, 1.0F);

        List<GlassesMessage> messages = tile.getMessages();

        assertThrows(UnsupportedOperationException.class, messages::clear);
    }

    @Test
    void getUsersIsEmptyWithoutAServer() {
        TileGlassesDebugHost tile = new TileGlassesDebugHost();

        assertEquals(
            0,
            tile.getUsers()
                .size());
    }

    @Test
    void dimensionsAndDetachClearHudEvenWithoutMessages() {
        TileGlassesDebugHost tile = new TileGlassesDebugHost();
        EntityPlayerMP player = mock(EntityPlayerMP.class);
        when(player.getUniqueID()).thenReturn(UUID.randomUUID());
        tile.setHudBackground(0x112233, 1.0F);
        tile.setHudVisible(true);

        tile.onUserDimensionChanged(player);

        assertEquals(0, tile.getHudBackground());
        assertEquals(0.0F, tile.getHudBackgroundAlpha());
        assertFalse(tile.isHudVisible());
    }

    private static void setWorld(TileEntity tile, World world) {
        for (java.lang.reflect.Field field : TileEntity.class.getDeclaredFields()) {
            if (field.getType() == World.class) {
                try {
                    field.setAccessible(true);
                    field.set(tile, world);
                    return;
                } catch (IllegalAccessException e) {
                    throw new AssertionError(e);
                }
            }
        }
        throw new AssertionError("TileEntity has no World field to inject");
    }
}
