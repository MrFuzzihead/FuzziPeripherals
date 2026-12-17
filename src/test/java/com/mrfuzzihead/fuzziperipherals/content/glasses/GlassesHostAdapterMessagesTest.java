package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

import net.minecraft.entity.player.EntityPlayerMP;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.glasses.DisplayHost;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurface;

import dan200.computercraft.api.lua.LuaException;

/** Lua-visible message/HUD methods on {@link GlassesHostAdapter}. */
class GlassesHostAdapterMessagesTest {

    private final GlassesHostAdapter adapter = new GlassesHostAdapter();
    private int maxLength;
    private int maxMessages;

    @BeforeEach
    void captureConfig() {
        maxLength = Config.glassesMaxMessageLength;
        maxMessages = Config.glassesMaxMessages;
    }

    @AfterEach
    void restoreConfig() {
        Config.glassesMaxMessageLength = maxLength;
        Config.glassesMaxMessages = maxMessages;
    }

    @Test
    void addMessageReturnsTheHostIdAndStoresDefaults() throws Exception {
        TileGlassesDebugHost host = new TileGlassesDebugHost();

        int id = adapter.addMessage(host, "hello", null, null);

        assertTrue(id > 0);
        assertEquals(
            1,
            host.getMessages()
                .size());
        assertEquals(
            0xFFFFFF,
            host.getMessages()
                .get(0).color);
        assertEquals(
            1.0F,
            host.getMessages()
                .get(0).alpha);
    }

    @Test
    void addMessagePassesColorAndAlpha() throws Exception {
        TileGlassesDebugHost host = new TileGlassesDebugHost();

        adapter.addMessage(host, "hello", 0x112233, 0.25D);

        assertEquals(
            0x112233,
            host.getMessages()
                .get(0).color);
        assertEquals(
            0.25F,
            host.getMessages()
                .get(0).alpha);
    }

    @Test
    void addMessageRejectsEmptyText() {
        TileGlassesDebugHost host = new TileGlassesDebugHost();
        assertThrows(LuaException.class, () -> adapter.addMessage(host, "", null, null));
        assertThrows(LuaException.class, () -> adapter.addMessage(host, null, null, null));
    }

    @Test
    void addMessageRejectsOversizedText() {
        Config.glassesMaxMessageLength = 3;
        TileGlassesDebugHost host = new TileGlassesDebugHost();

        LuaException error = assertThrows(LuaException.class, () -> adapter.addMessage(host, "abcd", null, null));
        assertTrue(
            error.getMessage()
                .contains("maximum length"));
    }

    @Test
    void addMessageRejectsHostsWithoutQueueSupport() {
        assertThrows(LuaException.class, () -> adapter.addMessage(new DefaultHost(), "hello", null, null));
    }

    @Test
    void getMessagesReturnsTheExactTableShape() throws Exception {
        TileGlassesDebugHost host = new TileGlassesDebugHost();
        adapter.addMessage(host, "hello", 0x112233, 0.5D);

        List<Map<Object, Object>> tables = adapter.getMessages(host);

        assertEquals(1, tables.size());
        Map<Object, Object> table = tables.get(0);
        assertEquals(new HashSet<>(Arrays.asList("id", "text", "color", "alpha", "createdTick")), table.keySet());
        assertEquals(
            host.getMessages()
                .get(0).id,
            table.get("id"));
        assertEquals("hello", table.get("text"));
        assertEquals(0x112233, table.get("color"));
        assertEquals(0.5F, table.get("alpha"));
        assertEquals(0, table.get("createdTick"));
    }

    @Test
    void getMessagesIsEmptyForADefaultHost() {
        assertTrue(
            adapter.getMessages(new DefaultHost())
                .isEmpty());
    }

    @Test
    void clearMessagesEmptiesTheQueue() throws Exception {
        TileGlassesDebugHost host = new TileGlassesDebugHost();
        adapter.addMessage(host, "hello", null, null);

        adapter.clearMessages(host);

        assertTrue(
            host.getMessages()
                .isEmpty());
    }

    @Test
    void hudMethodsDelegateAndClampAlpha() {
        TileGlassesDebugHost host = new TileGlassesDebugHost();

        adapter.setHudBackground(host, 0x112233, 4.0D);
        adapter.setHudVisible(host, true);
        assertEquals(0x112233, host.getHudBackground());
        assertEquals(1.0F, host.getHudBackgroundAlpha());
        assertTrue(host.isHudVisible());

        adapter.setHudBackground(host, 0x445566, -1.0D);
        adapter.setHudVisible(host, false);
        assertEquals(0.0F, host.getHudBackgroundAlpha());
        assertFalse(host.isHudVisible());
    }

    @Test
    void addMessageAcceptsTheExactCapButNotOneMore() throws Exception {
        Config.glassesMaxMessageLength = 3;
        TileGlassesDebugHost host = new TileGlassesDebugHost();

        assertTrue(adapter.addMessage(host, "abc", null, null) > 0);
        assertThrows(LuaException.class, () -> adapter.addMessage(host, "abcd", null, null));
    }

    @Test
    void addMessageCountsCodePointsForSupplementaryCharacters() throws Exception {
        Config.glassesMaxMessageLength = 1;
        TileGlassesDebugHost host = new TileGlassesDebugHost();

        assertTrue(adapter.addMessage(host, "\uD83D\uDE00", null, null) > 0);
        assertThrows(LuaException.class, () -> adapter.addMessage(host, "\uD83D\uDE00\uD83D\uDE01", null, null));
    }

    @Test
    void addMessageClampsAlphaAndMasksColor() throws Exception {
        TileGlassesDebugHost host = new TileGlassesDebugHost();

        adapter.addMessage(host, "high", 0xFF112233, 2.0D);
        adapter.addMessage(host, "low", null, -1.0D);

        assertEquals(
            0x112233,
            host.getMessages()
                .get(0).color);
        assertEquals(
            1.0F,
            host.getMessages()
                .get(0).alpha);
        assertEquals(
            0.0F,
            host.getMessages()
                .get(1).alpha);
    }

    @Test
    void addMessageTreatsNaNAlphaAsTransparent() throws Exception {
        TileGlassesDebugHost host = new TileGlassesDebugHost();

        adapter.addMessage(host, "hello", null, Double.NaN);

        assertEquals(
            0.0F,
            host.getMessages()
                .get(0).alpha);
    }

    @Test
    void getMessagesKeepsQueueOrderAndReturnsFreshTables() throws Exception {
        TileGlassesDebugHost host = new TileGlassesDebugHost();
        adapter.addMessage(host, "one", null, null);
        adapter.addMessage(host, "two", null, null);

        List<Map<Object, Object>> firstRead = adapter.getMessages(host);
        assertEquals(2, firstRead.size());
        assertEquals(
            "one",
            firstRead.get(0)
                .get("text"));
        assertEquals(
            "two",
            firstRead.get(1)
                .get("text"));

        firstRead.get(0)
            .put("text", "mutated");

        assertEquals(
            "one",
            adapter.getMessages(host)
                .get(0)
                .get("text"));
    }

    @Test
    void getMessagesReflectsQueueEviction() throws Exception {
        Config.glassesMaxMessages = 2;
        TileGlassesDebugHost host = new TileGlassesDebugHost();
        adapter.addMessage(host, "one", null, null);
        adapter.addMessage(host, "two", null, null);
        adapter.addMessage(host, "three", null, null);

        List<Map<Object, Object>> tables = adapter.getMessages(host);

        assertEquals(2, tables.size());
        assertEquals(
            "two",
            tables.get(0)
                .get("text"));
        assertEquals(
            "three",
            tables.get(1)
                .get("text"));
    }

    @Test
    void clearMessagesOnADefaultHostIsSafe() {
        adapter.clearMessages(new DefaultHost());
    }

    @Test
    void setHudBackgroundDefaultsToOpaque() {
        TileGlassesDebugHost host = new TileGlassesDebugHost();

        adapter.setHudBackground(host, 0x112233, null);

        assertEquals(0x112233, host.getHudBackground());
        assertEquals(1.0F, host.getHudBackgroundAlpha());
    }

    @Test
    void setHudVisibleOnADefaultHostIsSafe() {
        adapter.setHudVisible(new DefaultHost(), true);
    }

    private static final class DefaultHost implements DisplayHost {

        private final GlassesSurface surface = new GlassesSurface(1L);

        @Override
        public long getTerminalId() {
            return 1L;
        }

        @Override
        public GlassesSurface getSurface() {
            return surface;
        }

        @Override
        public List<EntityPlayerMP> getUsers() {
            return Collections.emptyList();
        }

        @Override
        public void sync() {}

        @Override
        public void sendSnapshot(EntityPlayerMP player) {}

        @Override
        public void sendClear(EntityPlayerMP player) {}
    }
}
