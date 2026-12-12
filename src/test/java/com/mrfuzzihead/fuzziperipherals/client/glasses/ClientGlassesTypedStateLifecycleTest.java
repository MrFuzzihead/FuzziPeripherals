package com.mrfuzzihead.fuzziperipherals.client.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSnapshotChunker;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurface;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurfaceType;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesTypedSnapshotCodec;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesTypedSnapshotMessage;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

/** Additional typed reassembly lifecycle coverage: pending resets, clear and cross-type revision isolation. */
class ClientGlassesTypedStateLifecycleTest {

    private int maxChunks;
    private int chunkBytes;

    @BeforeEach
    void captureConfig() {
        maxChunks = Config.glassesMaxSnapshotChunks;
        chunkBytes = Config.glassesSnapshotChunkBytes;
    }

    @AfterEach
    void restore() {
        ClientGlassesState.clearAll();
        Config.glassesMaxSnapshotChunks = maxChunks;
        Config.glassesSnapshotChunkBytes = chunkBytes;
    }

    @Test
    void clearDropsInFlightTypedChunksForThatTerminal() {
        byte[] payload = payload(surface(55L, GlassesSurfaceType.GLOBAL, "hello"), 1);
        List<byte[]> chunks = GlassesSnapshotChunker.split(payload, 4);
        assertEquals(true, chunks.size() > 1);

        ClientGlassesState.acceptTyped(message(55L, GlassesSurfaceType.GLOBAL, 1, 0, chunks, payload.length));
        ClientGlassesState.clear(55L);
        for (int i = 1; i < chunks.size(); i++) {
            ClientGlassesState.acceptTyped(message(55L, GlassesSurfaceType.GLOBAL, 1, i, chunks, payload.length));
        }
        assertNull(
            ClientGlassesState.getTyped(55L, GlassesSurfaceType.GLOBAL),
            "chunks buffered before clear must not complete a surface afterwards");
    }

    @Test
    void clearAllDropsInFlightTypedChunks() {
        byte[] payload = payload(surface(55L, GlassesSurfaceType.PRIVATE, "hello"), 1);
        List<byte[]> chunks = GlassesSnapshotChunker.split(payload, 4);
        assertEquals(true, chunks.size() > 1);

        ClientGlassesState.acceptTyped(message(55L, GlassesSurfaceType.PRIVATE, 1, 0, chunks, payload.length));
        ClientGlassesState.clearAll();
        for (int i = 1; i < chunks.size(); i++) {
            ClientGlassesState.acceptTyped(message(55L, GlassesSurfaceType.PRIVATE, 1, i, chunks, payload.length));
        }
        assertNull(ClientGlassesState.getTyped(55L, GlassesSurfaceType.PRIVATE));
    }

    @Test
    void changingChunkCountResetsPartialTypedReassembly() {
        GlassesSurface surface = surface(55L, GlassesSurfaceType.GLOBAL, "hello");
        byte[] payload = payload(surface, 1);
        List<byte[]> chunks = GlassesSnapshotChunker.split(payload, (payload.length + 1) / 2);
        assertEquals(2, chunks.size());

        // Announce three chunks but only deliver the first, then restart the same revision with two chunks.
        ClientGlassesState.acceptTyped(
            new GlassesTypedSnapshotMessage(
                55L,
                GlassesSurfaceType.GLOBAL.ordinal(),
                1,
                0,
                3,
                payload.length,
                chunks.get(0)));
        assertNull(ClientGlassesState.getTyped(55L, GlassesSurfaceType.GLOBAL));

        ClientGlassesState.acceptTyped(
            new GlassesTypedSnapshotMessage(
                55L,
                GlassesSurfaceType.GLOBAL.ordinal(),
                1,
                0,
                2,
                payload.length,
                chunks.get(0)));
        ClientGlassesState.acceptTyped(
            new GlassesTypedSnapshotMessage(
                55L,
                GlassesSurfaceType.GLOBAL.ordinal(),
                1,
                1,
                2,
                payload.length,
                chunks.get(1)));

        assertNotNull(ClientGlassesState.getTyped(55L, GlassesSurfaceType.GLOBAL));
        assertEquals("hello", ClientGlassesState.getTyped(55L, GlassesSurfaceType.GLOBAL).objects.get(0).text);
    }

    @Test
    void revisionsAreTrackedIndependentlyPerSurfaceType() {
        byte[] globalV10 = payload(surface(55L, GlassesSurfaceType.GLOBAL, "global10"), 10);
        byte[] privateV1 = payload(surface(55L, GlassesSurfaceType.PRIVATE, "private1"), 1);
        ClientGlassesState.acceptTyped(message(55L, GlassesSurfaceType.GLOBAL, 10, globalV10, globalV10.length));
        ClientGlassesState.acceptTyped(message(55L, GlassesSurfaceType.PRIVATE, 1, privateV1, privateV1.length));

        byte[] privateV2 = payload(surface(55L, GlassesSurfaceType.PRIVATE, "private2"), 2);
        ClientGlassesState.acceptTyped(message(55L, GlassesSurfaceType.PRIVATE, 2, privateV2, privateV2.length));
        assertEquals("private2", ClientGlassesState.getTyped(55L, GlassesSurfaceType.PRIVATE).objects.get(0).text);
        assertEquals(
            "global10",
            ClientGlassesState.getTyped(55L, GlassesSurfaceType.GLOBAL).objects.get(0).text,
            "private revisions must not advance the global revision");

        byte[] privateV1Again = payload(surface(55L, GlassesSurfaceType.PRIVATE, "private1-again"), 1);
        ClientGlassesState
            .acceptTyped(message(55L, GlassesSurfaceType.PRIVATE, 1, privateV1Again, privateV1Again.length));
        assertEquals("private2", ClientGlassesState.getTyped(55L, GlassesSurfaceType.PRIVATE).objects.get(0).text);

        byte[] globalV9 = payload(surface(55L, GlassesSurfaceType.GLOBAL, "global9"), 9);
        ClientGlassesState.acceptTyped(message(55L, GlassesSurfaceType.GLOBAL, 9, globalV9, globalV9.length));
        assertEquals("global10", ClientGlassesState.getTyped(55L, GlassesSurfaceType.GLOBAL).objects.get(0).text);

        byte[] globalV11 = payload(surface(55L, GlassesSurfaceType.GLOBAL, "global11"), 11);
        ClientGlassesState.acceptTyped(message(55L, GlassesSurfaceType.GLOBAL, 11, globalV11, globalV11.length));
        assertEquals("global11", ClientGlassesState.getTyped(55L, GlassesSurfaceType.GLOBAL).objects.get(0).text);
    }

    @Test
    void newerTypedRevisionReplacesAnExpiredSnapshot() {
        byte[] first = payload(surface(55L, GlassesSurfaceType.GLOBAL, "first"), 1);
        ClientGlassesState.acceptTyped(message(55L, GlassesSurfaceType.GLOBAL, 1, first, first.length));
        for (int i = 0; i < 121; i++) {
            ClientGlassesState.tick();
        }
        assertNull(ClientGlassesState.getTyped(55L, GlassesSurfaceType.GLOBAL));

        byte[] second = payload(surface(55L, GlassesSurfaceType.GLOBAL, "second"), 2);
        ClientGlassesState.acceptTyped(message(55L, GlassesSurfaceType.GLOBAL, 2, second, second.length));
        assertNotNull(ClientGlassesState.getTyped(55L, GlassesSurfaceType.GLOBAL));
        assertEquals(2, ClientGlassesState.getTyped(55L, GlassesSurfaceType.GLOBAL).revision);
    }

    @Test
    void malformedTypedPayloadForOneTerminalDoesNotAffectAnother() {
        byte[] good = payload(surface(22L, GlassesSurfaceType.GLOBAL, "good"), 1);
        ClientGlassesState.acceptTyped(message(22L, GlassesSurfaceType.GLOBAL, 1, good, good.length));

        byte[] garbage = new byte[good.length];
        ClientGlassesState.acceptTyped(message(55L, GlassesSurfaceType.GLOBAL, 5, garbage, garbage.length));

        assertNotNull(ClientGlassesState.getTyped(22L, GlassesSurfaceType.GLOBAL));
        assertEquals("good", ClientGlassesState.getTyped(22L, GlassesSurfaceType.GLOBAL).objects.get(0).text);
        assertNull(ClientGlassesState.getTyped(55L, GlassesSurfaceType.GLOBAL));
    }

    private static GlassesSurface surface(long terminalId, GlassesSurfaceType type, String text) {
        GlassesSurface surface = new GlassesSurface(
            terminalId,
            type,
            type == GlassesSurfaceType.PRIVATE ? java.util.UUID.randomUUID() : null);
        try {
            surface.addText(1, 2, text, 0xFFFFFF);
        } catch (Exception e) {
            throw new AssertionError(e);
        }
        return surface;
    }

    private static byte[] payload(GlassesSurface surface, int revision) {
        ByteBuf buffer = Unpooled.buffer();
        GlassesTypedSnapshotCodec.encode(surface, revision, buffer);
        byte[] payload = new byte[buffer.readableBytes()];
        buffer.readBytes(payload);
        return payload;
    }

    private static GlassesTypedSnapshotMessage message(long terminalId, GlassesSurfaceType type, int revision,
        int chunkIndex, List<byte[]> chunks, int totalLength) {
        return new GlassesTypedSnapshotMessage(
            terminalId,
            type.ordinal(),
            revision,
            chunkIndex,
            chunks.size(),
            totalLength,
            chunks.get(chunkIndex));
    }

    private static GlassesTypedSnapshotMessage message(long terminalId, GlassesSurfaceType type, int revision,
        byte[] payload, int totalLength) {
        return new GlassesTypedSnapshotMessage(terminalId, type.ordinal(), revision, 0, 1, totalLength, payload);
    }
}
