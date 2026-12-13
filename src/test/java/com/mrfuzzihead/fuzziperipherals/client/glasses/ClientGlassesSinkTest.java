package com.mrfuzzihead.fuzziperipherals.client.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSnapshotCodec;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurface;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesCaptureConfigMessage;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesHudConfigMessage;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesMessageSnapshotMessage;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesSnapshotMessage;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

/** The client sink routes W3a packets into the passive caches and clears them per terminal. */
class ClientGlassesSinkTest {

    private final ClientGlassesSink sink = new ClientGlassesSink();

    @AfterEach
    void reset() {
        ClientGlassesState.clearAll();
        ClientGlassesMessageState.clearAll();
        ClientGlassesHudState.clearAll();
        ClientGlassesCaptureState.resetForTest();
    }

    @Test
    void messageSnapshotIsStoredForTheTerminal() {
        sink.accept(
            new GlassesMessageSnapshotMessage(
                7L,
                2,
                Arrays.asList(new GlassesMessageSnapshotMessage.Entry(1, 10, 0x112233, 0.5F, "hello"))));

        assertEquals(
            1,
            ClientGlassesMessageState.get(7L)
                .size());
        assertEquals(
            "hello",
            ClientGlassesMessageState.get(7L)
                .get(0).text);
        assertEquals(2, ClientGlassesMessageState.getRevision(7L));
        assertTrue(
            ClientGlassesMessageState.get(8L)
                .isEmpty());
    }

    @Test
    void hudConfigIsStoredForTheTerminal() {
        sink.hudConfig(new GlassesHudConfigMessage(7L, GlassesHudConfigMessage.BACKGROUND, 0x112233, 128, 0));
        sink.hudConfig(new GlassesHudConfigMessage(7L, GlassesHudConfigMessage.VISIBLE, 0, 0, 1));

        assertEquals(7L, ClientGlassesHudState.getTerminalId());
        assertEquals(0x112233, ClientGlassesHudState.getBackground());
        assertEquals(128 / 255.0F, ClientGlassesHudState.getBackgroundAlpha());
        assertTrue(ClientGlassesHudState.isVisible());
    }

    @Test
    void captureConfigDoesNotTouchThePassiveHud() {
        sink.captureConfig(new GlassesCaptureConfigMessage(7L, GlassesCaptureConfigMessage.HUD, 0, 0));

        assertEquals(0L, ClientGlassesHudState.getTerminalId());
        assertFalse(ClientGlassesHudState.isVisible());
        assertFalse(ClientGlassesCaptureState.hudVisible);
    }

    @Test
    void clearDropsSurfaceMessageAndHudStateForTheTerminal() {
        sink.accept(snapshot(7L, "hello"));
        sink.accept(
            new GlassesMessageSnapshotMessage(
                7L,
                1,
                Arrays.asList(new GlassesMessageSnapshotMessage.Entry(1, 0, 0xFFFFFF, 1.0F, "queued"))));
        sink.hudConfig(new GlassesHudConfigMessage(7L, GlassesHudConfigMessage.VISIBLE, 0, 0, 1));

        sink.clear(7L);

        assertNull(ClientGlassesState.get(7L));
        assertTrue(
            ClientGlassesMessageState.get(7L)
                .isEmpty());
        assertEquals(0, ClientGlassesMessageState.getRevision(7L));
        assertEquals(0L, ClientGlassesHudState.getTerminalId());
        assertFalse(ClientGlassesHudState.isVisible());
    }

    @Test
    void clearLeavesOtherTerminalsAlone() {
        sink.accept(snapshot(7L, "seven"));
        sink.accept(snapshot(8L, "eight"));
        sink.accept(
            new GlassesMessageSnapshotMessage(
                8L,
                1,
                Arrays.asList(new GlassesMessageSnapshotMessage.Entry(2, 0, 0xFFFFFF, 1.0F, "other"))));

        sink.clear(7L);

        assertNull(ClientGlassesState.get(7L));
        assertNotNull(ClientGlassesState.get(8L));
        assertEquals("eight", ClientGlassesState.get(8L).texts.get(0).text);
        assertEquals(
            1,
            ClientGlassesMessageState.get(8L)
                .size());
    }

    private static GlassesSnapshotMessage snapshot(long terminalId, String text) {
        GlassesSurface surface = new GlassesSurface(terminalId);
        try {
            surface.addText(0, 0, text, 0xFFFFFF);
        } catch (Exception e) {
            throw new AssertionError(e);
        }
        ByteBuf buffer = Unpooled.buffer();
        GlassesSnapshotCodec.encode(surface, 1, buffer);
        byte[] payload = new byte[buffer.readableBytes()];
        buffer.readBytes(payload);
        return new GlassesSnapshotMessage(terminalId, 1, 0, 1, payload.length, payload);
    }
}
