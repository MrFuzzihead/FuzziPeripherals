package com.mrfuzzihead.fuzziperipherals.client.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSnapshotChunker;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSnapshotCodec;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurface;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesSnapshotMessage;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

class ClientGlassesStateTest {

    @AfterEach
    void clear() {
        ClientGlassesState.clearAll();
    }

    @Test
    void reassemblesChunksAndIgnoresDuplicates() {
        GlassesSurface surface = surface(55L, "hello");
        byte[] payload = payload(surface, 3);
        List<byte[]> chunks = GlassesSnapshotChunker.split(payload, 5);
        for (int i = 0; i < chunks.size(); i++) {
            ClientGlassesState
                .accept(new GlassesSnapshotMessage(55L, 3, i, chunks.size(), payload.length, chunks.get(i)));
        }
        assertNotNull(ClientGlassesState.get(55L));
        assertEquals("hello", ClientGlassesState.get(55L).texts.get(0).text);

        ClientGlassesState.accept(new GlassesSnapshotMessage(55L, 3, 0, chunks.size(), payload.length, chunks.get(0)));
        assertEquals(1, ClientGlassesState.get(55L).texts.size());
        ClientGlassesState.accept(new GlassesSnapshotMessage(55L, 2, 0, 1, payload.length, payload));
        assertEquals(3, ClientGlassesState.get(55L).revision);
    }

    @Test
    void assemblesOutOfOrderChunks() {
        GlassesSurface surface = surface(55L, "hello");
        byte[] payload = payload(surface, 1);
        List<byte[]> chunks = GlassesSnapshotChunker.split(payload, 4);
        for (int i = chunks.size() - 1; i >= 0; i--) {
            ClientGlassesState
                .accept(new GlassesSnapshotMessage(55L, 1, i, chunks.size(), payload.length, chunks.get(i)));
        }
        assertNotNull(ClientGlassesState.get(55L));
        assertEquals("hello", ClientGlassesState.get(55L).texts.get(0).text);
    }

    @Test
    void snapshotExpiresAfterSnapshotTtl() {
        byte[] payload = payload(surface(55L, "hello"), 1);
        ClientGlassesState.accept(new GlassesSnapshotMessage(55L, 1, 0, 1, payload.length, payload));
        assertNotNull(ClientGlassesState.get(55L));

        for (int i = 0; i < 120; i++) {
            ClientGlassesState.tick();
        }
        assertNotNull(ClientGlassesState.get(55L), "snapshot must survive exactly 120 ticks");

        ClientGlassesState.tick();
        assertNull(ClientGlassesState.get(55L), "snapshot must expire after 120 ticks");
    }

    @Test
    void incompletePendingChunksExpireAfterPendingTtl() {
        byte[] payload = payload(surface(55L, "hello"), 1);
        List<byte[]> chunks = GlassesSnapshotChunker.split(payload, 4);
        assertEquals(true, chunks.size() > 1);
        ClientGlassesState.accept(new GlassesSnapshotMessage(55L, 1, 0, chunks.size(), payload.length, chunks.get(0)));
        assertNull(ClientGlassesState.get(55L));

        for (int i = 0; i < 101; i++) {
            ClientGlassesState.tick();
        }
        for (int i = 1; i < chunks.size(); i++) {
            ClientGlassesState
                .accept(new GlassesSnapshotMessage(55L, 1, i, chunks.size(), payload.length, chunks.get(i)));
        }
        assertNull(ClientGlassesState.get(55L), "expired chunk 0 must not complete the snapshot");

        ClientGlassesState.accept(new GlassesSnapshotMessage(55L, 1, 0, chunks.size(), payload.length, chunks.get(0)));
        assertNotNull(ClientGlassesState.get(55L), "a fresh chunk 0 must complete the snapshot");
    }

    @Test
    void clearRemovesSnapshotAndLatestRevision() {
        byte[] payload = payload(surface(55L, "hello"), 5);
        ClientGlassesState.accept(new GlassesSnapshotMessage(55L, 5, 0, 1, payload.length, payload));
        assertNotNull(ClientGlassesState.get(55L));

        ClientGlassesState.clear(55L);
        assertNull(ClientGlassesState.get(55L));
        assertEquals(0, ClientGlassesState.get(55L) == null ? 0 : 1);
    }

    @Test
    void clearAllowsTheSameRevisionToBeAcceptedAgain() {
        byte[] payload = payload(surface(55L, "hello"), 5);
        ClientGlassesState.accept(new GlassesSnapshotMessage(55L, 5, 0, 1, payload.length, payload));
        assertNotNull(ClientGlassesState.get(55L));

        ClientGlassesState.clear(55L);
        ClientGlassesState.accept(new GlassesSnapshotMessage(55L, 5, 0, 1, payload.length, payload));
        assertNotNull(ClientGlassesState.get(55L), "clear must drop the stored latest revision");
        assertEquals(5, ClientGlassesState.get(55L).revision);
    }

    @Test
    void clearAllRemovesEveryTerminal() {
        byte[] first = payload(surface(1L, "one"), 1);
        byte[] second = payload(surface(2L, "two"), 1);
        ClientGlassesState.accept(new GlassesSnapshotMessage(1L, 1, 0, 1, first.length, first));
        ClientGlassesState.accept(new GlassesSnapshotMessage(2L, 1, 0, 1, second.length, second));
        assertNotNull(ClientGlassesState.get(1L));
        assertNotNull(ClientGlassesState.get(2L));

        ClientGlassesState.clearAll();
        assertNull(ClientGlassesState.get(1L));
        assertNull(ClientGlassesState.get(2L));
    }

    @Test
    void malformedPayloadDoesNotReplaceExistingSnapshot() {
        byte[] valid = payload(surface(55L, "hello"), 1);
        ClientGlassesState.accept(new GlassesSnapshotMessage(55L, 1, 0, 1, valid.length, valid));
        assertEquals("hello", ClientGlassesState.get(55L).texts.get(0).text);

        byte[] garbage = new byte[valid.length];
        ClientGlassesState.accept(new GlassesSnapshotMessage(55L, 2, 0, 1, garbage.length, garbage));
        assertNotNull(ClientGlassesState.get(55L));
        assertEquals(1, ClientGlassesState.get(55L).revision, "malformed payload must not advance the revision");

        byte[] retry = payload(surface(55L, "hello"), 2);
        ClientGlassesState.accept(new GlassesSnapshotMessage(55L, 2, 0, 1, retry.length, retry));
        assertEquals(2, ClientGlassesState.get(55L).revision);
    }

    @Test
    void payloadForAnotherTerminalIsRejected() {
        byte[] payload = payload(surface(55L, "hello"), 1);
        ClientGlassesState.accept(new GlassesSnapshotMessage(77L, 1, 0, 1, payload.length, payload));
        assertNull(ClientGlassesState.get(77L));
        assertNull(ClientGlassesState.get(55L));
    }

    @Test
    void localTotalLengthMismatchIsRejected() {
        byte[] payload = payload(surface(55L, "hello"), 1);
        ClientGlassesState.accept(new GlassesSnapshotMessage(55L, 1, 0, 1, payload.length + 1, payload));
        assertNull(ClientGlassesState.get(55L), "over-claimed total length must be rejected");

        ClientGlassesState.accept(new GlassesSnapshotMessage(55L, 1, 0, 1, payload.length - 1, payload));
        assertNull(ClientGlassesState.get(55L), "under-claimed total length must be rejected");

        ClientGlassesState.accept(new GlassesSnapshotMessage(55L, 1, 0, 1, payload.length, payload));
        assertNotNull(ClientGlassesState.get(55L), "a correctly sized message must still be accepted");
    }

    @Test
    void rejectsMetadataOutsideLocalLimits() {
        int oldChunks = Config.glassesMaxSnapshotChunks;
        int oldBytes = Config.glassesSnapshotChunkBytes;
        try {
            Config.glassesMaxSnapshotChunks = 1;
            Config.glassesSnapshotChunkBytes = 8;
            byte[] payload = payload(surface(55L, "hello"), 1);
            ClientGlassesState.accept(new GlassesSnapshotMessage(55L, 1, 0, 2, payload.length, new byte[] { 1 }));
            assertNull(ClientGlassesState.get(55L), "chunk count above the local cap must be rejected");

            ClientGlassesState
                .accept(new GlassesSnapshotMessage(55L, 1, 0, 1, Config.glassesSnapshotChunkBytes + 1, payload));
            assertNull(ClientGlassesState.get(55L), "total length above the local cap must be rejected");

            ClientGlassesState.accept(new GlassesSnapshotMessage(55L, 1, 0, 0, payload.length, payload));
            assertNull(ClientGlassesState.get(55L), "zero chunk count must be rejected");

            ClientGlassesState.accept(new GlassesSnapshotMessage(55L, 1, -1, 1, payload.length, payload));
            assertNull(ClientGlassesState.get(55L), "negative chunk index must be rejected");

            ClientGlassesState.accept(new GlassesSnapshotMessage(55L, 1, 1, 1, payload.length, payload));
            assertNull(ClientGlassesState.get(55L), "chunk index equal to the chunk count must be rejected");

            ClientGlassesState.accept(new GlassesSnapshotMessage(55L, 1, 0, 1, -1, payload));
            assertNull(ClientGlassesState.get(55L), "negative total length must be rejected");
        } finally {
            Config.glassesMaxSnapshotChunks = oldChunks;
            Config.glassesSnapshotChunkBytes = oldBytes;
        }
    }

    @Test
    void ignoresInvalidTerminalIdsAndNullMessages() {
        byte[] payload = payload(surface(55L, "hello"), 1);
        ClientGlassesState.accept(null);
        ClientGlassesState.accept(new GlassesSnapshotMessage(0L, 1, 0, 1, payload.length, payload));
        ClientGlassesState.accept(new GlassesSnapshotMessage(-1L, 1, 0, 1, payload.length, payload));
        assertNull(ClientGlassesState.get(0L));
        assertNull(ClientGlassesState.get(-1L));
    }

    @Test
    void staleRevisionNeverReplacesNewerSnapshot() {
        byte[] first = payload(surface(55L, "newer"), 3);
        ClientGlassesState.accept(new GlassesSnapshotMessage(55L, 3, 0, 1, first.length, first));
        assertEquals(3, ClientGlassesState.get(55L).revision);

        byte[] stale = payload(surface(55L, "older"), 2);
        ClientGlassesState.accept(new GlassesSnapshotMessage(55L, 2, 0, 1, stale.length, stale));
        assertEquals(3, ClientGlassesState.get(55L).revision);
        assertEquals("newer", ClientGlassesState.get(55L).texts.get(0).text);

        byte[] duplicate = payload(surface(55L, "duplicate"), 3);
        ClientGlassesState.accept(new GlassesSnapshotMessage(55L, 3, 0, 1, duplicate.length, duplicate));
        assertEquals("newer", ClientGlassesState.get(55L).texts.get(0).text);
    }

    private static GlassesSurface surface(long terminalId, String text) {
        GlassesSurface surface = new GlassesSurface(terminalId);
        try {
            surface.addText(1, 2, text, 0xFFFFFF);
        } catch (Exception e) {
            throw new AssertionError(e);
        }
        return surface;
    }

    private static byte[] payload(GlassesSurface surface, int revision) {
        ByteBuf buffer = Unpooled.buffer();
        GlassesSnapshotCodec.encode(surface, revision, buffer);
        byte[] payload = new byte[buffer.readableBytes()];
        buffer.readBytes(payload);
        return payload;
    }
}
