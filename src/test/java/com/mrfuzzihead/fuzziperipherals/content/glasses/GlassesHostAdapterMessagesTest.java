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

    @BeforeEach
    void captureConfig() {
        maxLength = Config.glassesMaxMessageLength;
    }

    @AfterEach
    void restoreConfig() {
        Config.glassesMaxMessageLength = maxLength;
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
