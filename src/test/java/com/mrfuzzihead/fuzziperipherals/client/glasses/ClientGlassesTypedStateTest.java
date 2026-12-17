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
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesTypedSnapshot;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesTypedSnapshotCodec;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesTypedSnapshotMessage;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

class ClientGlassesTypedStateTest {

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
    void reassemblesTypedChunksAndIgnoresDuplicates() {
        GlassesSurface surface = surface(55L, GlassesSurfaceType.GLOBAL, "hello");
        byte[] payload = payload(surface, 3);
        List<byte[]> chunks = GlassesSnapshotChunker.split(payload, 5);
        for (int i = 0; i < chunks.size(); i++) {
            ClientGlassesState.acceptTyped(message(55L, GlassesSurfaceType.GLOBAL, 3, i, chunks, payload.length));
        }
        GlassesTypedSnapshot snapshot = ClientGlassesState.getTyped(55L, GlassesSurfaceType.GLOBAL);
        assertNotNull(snapshot);
        assertEquals("hello", snapshot.objects.get(0).text);

        ClientGlassesState.acceptTyped(message(55L, GlassesSurfaceType.GLOBAL, 3, 0, chunks, payload.length));
        assertEquals(1, ClientGlassesState.getTyped(55L, GlassesSurfaceType.GLOBAL).objects.size());

        byte[] stale = payload(surface, 2);
        ClientGlassesState.acceptTyped(
            new GlassesTypedSnapshotMessage(55L, GlassesSurfaceType.GLOBAL.ordinal(), 2, 0, 1, stale.length, stale));
        assertEquals(3, ClientGlassesState.getTyped(55L, GlassesSurfaceType.GLOBAL).revision);
    }

    @Test
    void assemblesOutOfOrderTypedChunks() {
        GlassesSurface surface = surface(55L, GlassesSurfaceType.GLOBAL, "hello");
        byte[] payload = payload(surface, 1);
        List<byte[]> chunks = GlassesSnapshotChunker.split(payload, 4);
        for (int i = chunks.size() - 1; i >= 0; i--) {
            ClientGlassesState.acceptTyped(message(55L, GlassesSurfaceType.GLOBAL, 1, i, chunks, payload.length));
        }
        assertNotNull(ClientGlassesState.getTyped(55L, GlassesSurfaceType.GLOBAL));
        assertEquals("hello", ClientGlassesState.getTyped(55L, GlassesSurfaceType.GLOBAL).objects.get(0).text);
    }

    @Test
    void staleRevisionNeverReplacesNewerTypedSnapshot() {
        byte[] newer = payload(surface(55L, GlassesSurfaceType.GLOBAL, "newer"), 3);
        ClientGlassesState.acceptTyped(message(55L, GlassesSurfaceType.GLOBAL, 3, newer, newer.length));
        assertEquals(3, ClientGlassesState.getTyped(55L, GlassesSurfaceType.GLOBAL).revision);

        byte[] older = payload(surface(55L, GlassesSurfaceType.GLOBAL, "older"), 2);
        ClientGlassesState.acceptTyped(message(55L, GlassesSurfaceType.GLOBAL, 2, older, older.length));
        assertEquals(3, ClientGlassesState.getTyped(55L, GlassesSurfaceType.GLOBAL).revision);
        assertEquals("newer", ClientGlassesState.getTyped(55L, GlassesSurfaceType.GLOBAL).objects.get(0).text);

        byte[] duplicate = payload(surface(55L, GlassesSurfaceType.GLOBAL, "duplicate"), 3);
        ClientGlassesState.acceptTyped(message(55L, GlassesSurfaceType.GLOBAL, 3, duplicate, duplicate.length));
        assertEquals("newer", ClientGlassesState.getTyped(55L, GlassesSurfaceType.GLOBAL).objects.get(0).text);
    }

    @Test
    void typedSnapshotExpiresAfterSnapshotTtl() {
        byte[] payload = payload(surface(55L, GlassesSurfaceType.GLOBAL, "hello"), 1);
        ClientGlassesState.acceptTyped(message(55L, GlassesSurfaceType.GLOBAL, 1, payload, payload.length));
        assertNotNull(ClientGlassesState.getTyped(55L, GlassesSurfaceType.GLOBAL));

        for (int i = 0; i < 120; i++) {
            ClientGlassesState.tick();
        }
        assertNotNull(
            ClientGlassesState.getTyped(55L, GlassesSurfaceType.GLOBAL),
            "typed snapshot must survive exactly 120 ticks");

        ClientGlassesState.tick();
        assertNull(
            ClientGlassesState.getTyped(55L, GlassesSurfaceType.GLOBAL),
            "typed snapshot must expire after 120 ticks");
    }

    @Test
    void incompleteTypedPendingChunksExpireAfterPendingTtl() {
        byte[] payload = payload(surface(55L, GlassesSurfaceType.GLOBAL, "hello"), 1);
        List<byte[]> chunks = GlassesSnapshotChunker.split(payload, 4);
        assertEquals(true, chunks.size() > 1);
        ClientGlassesState.acceptTyped(message(55L, GlassesSurfaceType.GLOBAL, 1, 0, chunks, payload.length));
        assertNull(ClientGlassesState.getTyped(55L, GlassesSurfaceType.GLOBAL));

        for (int i = 0; i < 101; i++) {
            ClientGlassesState.tick();
        }
        for (int i = 1; i < chunks.size(); i++) {
            ClientGlassesState.acceptTyped(message(55L, GlassesSurfaceType.GLOBAL, 1, i, chunks, payload.length));
        }
        assertNull(
            ClientGlassesState.getTyped(55L, GlassesSurfaceType.GLOBAL),
            "expired chunk 0 must not complete the typed snapshot");

        ClientGlassesState.acceptTyped(message(55L, GlassesSurfaceType.GLOBAL, 1, 0, chunks, payload.length));
        assertNotNull(
            ClientGlassesState.getTyped(55L, GlassesSurfaceType.GLOBAL),
            "a fresh chunk 0 must complete the typed snapshot");
    }

    @Test
    void malformedTypedPayloadKeepsLastGoodSurface() {
        byte[] valid = payload(surface(55L, GlassesSurfaceType.GLOBAL, "hello"), 1);
        ClientGlassesState.acceptTyped(message(55L, GlassesSurfaceType.GLOBAL, 1, valid, valid.length));
        assertEquals("hello", ClientGlassesState.getTyped(55L, GlassesSurfaceType.GLOBAL).objects.get(0).text);

        byte[] garbage = new byte[valid.length];
        ClientGlassesState.acceptTyped(message(55L, GlassesSurfaceType.GLOBAL, 2, garbage, garbage.length));
        assertEquals(
            1,
            ClientGlassesState.getTyped(55L, GlassesSurfaceType.GLOBAL).revision,
            "malformed payload must not advance the revision");
        assertEquals("hello", ClientGlassesState.getTyped(55L, GlassesSurfaceType.GLOBAL).objects.get(0).text);

        byte[] retry = payload(surface(55L, GlassesSurfaceType.GLOBAL, "hello"), 2);
        ClientGlassesState.acceptTyped(message(55L, GlassesSurfaceType.GLOBAL, 2, retry, retry.length));
        assertEquals(2, ClientGlassesState.getTyped(55L, GlassesSurfaceType.GLOBAL).revision);
    }

    @Test
    void privateAndGlobalSurfacesAreIsolated() {
        byte[] global = payload(surface(55L, GlassesSurfaceType.GLOBAL, "global"), 1);
        byte[] privatePayload = payload(surface(55L, GlassesSurfaceType.PRIVATE, "private"), 2);
        ClientGlassesState.acceptTyped(message(55L, GlassesSurfaceType.GLOBAL, 1, global, global.length));
        ClientGlassesState
            .acceptTyped(message(55L, GlassesSurfaceType.PRIVATE, 2, privatePayload, privatePayload.length));

        assertEquals("global", ClientGlassesState.getTyped(55L, GlassesSurfaceType.GLOBAL).objects.get(0).text);
        assertEquals("private", ClientGlassesState.getTyped(55L, GlassesSurfaceType.PRIVATE).objects.get(0).text);
        assertEquals(
            "global",
            ClientGlassesState.getTyped(55L, null).objects.get(0).text,
            "a null type must read the global surface");

        byte[] globalUpdate = payload(surface(55L, GlassesSurfaceType.GLOBAL, "global-updated"), 3);
        ClientGlassesState.acceptTyped(message(55L, GlassesSurfaceType.GLOBAL, 3, globalUpdate, globalUpdate.length));
        assertEquals("global-updated", ClientGlassesState.getTyped(55L, GlassesSurfaceType.GLOBAL).objects.get(0).text);
        assertEquals(
            "private",
            ClientGlassesState.getTyped(55L, GlassesSurfaceType.PRIVATE).objects.get(0).text,
            "a global update must not touch the private surface");
    }

    @Test
    void clearRemovesBothSurfaceTypesForOneTerminal() {
        byte[] global = payload(surface(11L, GlassesSurfaceType.GLOBAL, "global"), 1);
        byte[] privatePayload = payload(surface(11L, GlassesSurfaceType.PRIVATE, "private"), 1);
        byte[] other = payload(surface(22L, GlassesSurfaceType.GLOBAL, "other"), 1);
        ClientGlassesState.acceptTyped(message(11L, GlassesSurfaceType.GLOBAL, 1, global, global.length));
        ClientGlassesState
            .acceptTyped(message(11L, GlassesSurfaceType.PRIVATE, 1, privatePayload, privatePayload.length));
        ClientGlassesState.acceptTyped(message(22L, GlassesSurfaceType.GLOBAL, 1, other, other.length));

        ClientGlassesState.clear(11L);
        assertNull(ClientGlassesState.getTyped(11L, GlassesSurfaceType.GLOBAL));
        assertNull(ClientGlassesState.getTyped(11L, GlassesSurfaceType.PRIVATE));
        assertNotNull(ClientGlassesState.getTyped(22L, GlassesSurfaceType.GLOBAL));
    }

    @Test
    void clearAllRemovesEveryTypedSurface() {
        byte[] first = payload(surface(1L, GlassesSurfaceType.GLOBAL, "one"), 1);
        byte[] second = payload(surface(2L, GlassesSurfaceType.PRIVATE, "two"), 1);
        ClientGlassesState.acceptTyped(message(1L, GlassesSurfaceType.GLOBAL, 1, first, first.length));
        ClientGlassesState.acceptTyped(message(2L, GlassesSurfaceType.PRIVATE, 1, second, second.length));
        assertNotNull(ClientGlassesState.getTyped(1L, GlassesSurfaceType.GLOBAL));
        assertNotNull(ClientGlassesState.getTyped(2L, GlassesSurfaceType.PRIVATE));

        ClientGlassesState.clearAll();
        assertNull(ClientGlassesState.getTyped(1L, GlassesSurfaceType.GLOBAL));
        assertNull(ClientGlassesState.getTyped(2L, GlassesSurfaceType.PRIVATE));
    }

    @Test
    void clearAllowsTheSameTypedRevisionToBeAcceptedAgain() {
        byte[] payload = payload(surface(55L, GlassesSurfaceType.PRIVATE, "hello"), 5);
        ClientGlassesState.acceptTyped(message(55L, GlassesSurfaceType.PRIVATE, 5, payload, payload.length));
        assertNotNull(ClientGlassesState.getTyped(55L, GlassesSurfaceType.PRIVATE));

        ClientGlassesState.clear(55L);
        ClientGlassesState.acceptTyped(message(55L, GlassesSurfaceType.PRIVATE, 5, payload, payload.length));
        assertNotNull(
            ClientGlassesState.getTyped(55L, GlassesSurfaceType.PRIVATE),
            "clear must drop the stored latest revision");
        assertEquals(5, ClientGlassesState.getTyped(55L, GlassesSurfaceType.PRIVATE).revision);
    }

    @Test
    void changingRevisionResetsPartialTypedReassembly() {
        byte[] firstPayload = payload(surface(55L, GlassesSurfaceType.GLOBAL, "first"), 1);
        List<byte[]> firstChunks = GlassesSnapshotChunker.split(firstPayload, 4);
        assertEquals(true, firstChunks.size() > 1);
        ClientGlassesState.acceptTyped(message(55L, GlassesSurfaceType.GLOBAL, 1, 0, firstChunks, firstPayload.length));

        byte[] secondPayload = payload(surface(55L, GlassesSurfaceType.GLOBAL, "second"), 2);
        List<byte[]> secondChunks = GlassesSnapshotChunker.split(secondPayload, 4);
        ClientGlassesState
            .acceptTyped(message(55L, GlassesSurfaceType.GLOBAL, 2, 0, secondChunks, secondPayload.length));
        for (int i = 1; i < secondChunks.size(); i++) {
            ClientGlassesState
                .acceptTyped(message(55L, GlassesSurfaceType.GLOBAL, 2, i, secondChunks, secondPayload.length));
        }
        assertNotNull(ClientGlassesState.getTyped(55L, GlassesSurfaceType.GLOBAL));
        assertEquals(2, ClientGlassesState.getTyped(55L, GlassesSurfaceType.GLOBAL).revision);
        assertEquals("second", ClientGlassesState.getTyped(55L, GlassesSurfaceType.GLOBAL).objects.get(0).text);
    }

    @Test
    void rejectsTypedMetadataOutsideLocalLimits() {
        Config.glassesMaxSnapshotChunks = 1;
        Config.glassesSnapshotChunkBytes = 8;
        byte[] payload = payload(surface(55L, GlassesSurfaceType.GLOBAL, "hello"), 1);

        ClientGlassesState
            .acceptTyped(new GlassesTypedSnapshotMessage(55L, 0, 1, 0, 2, payload.length, new byte[] { 1 }));
        assertNull(ClientGlassesState.getTyped(55L, GlassesSurfaceType.GLOBAL), "chunk count cap");

        ClientGlassesState.acceptTyped(new GlassesTypedSnapshotMessage(55L, 0, 1, 0, 1, 9, payload));
        assertNull(ClientGlassesState.getTyped(55L, GlassesSurfaceType.GLOBAL), "total length cap");

        ClientGlassesState.acceptTyped(new GlassesTypedSnapshotMessage(55L, 0, 1, 0, 0, payload.length, payload));
        assertNull(ClientGlassesState.getTyped(55L, GlassesSurfaceType.GLOBAL), "zero chunk count");

        ClientGlassesState.acceptTyped(new GlassesTypedSnapshotMessage(55L, 0, 1, -1, 1, payload.length, payload));
        assertNull(ClientGlassesState.getTyped(55L, GlassesSurfaceType.GLOBAL), "negative chunk index");

        ClientGlassesState.acceptTyped(new GlassesTypedSnapshotMessage(55L, 0, 1, 1, 1, payload.length, payload));
        assertNull(ClientGlassesState.getTyped(55L, GlassesSurfaceType.GLOBAL), "chunk index equal to count");

        ClientGlassesState.acceptTyped(new GlassesTypedSnapshotMessage(55L, 0, 1, 0, 1, -1, payload));
        assertNull(ClientGlassesState.getTyped(55L, GlassesSurfaceType.GLOBAL), "negative total length");

        ClientGlassesState
            .acceptTyped(new GlassesTypedSnapshotMessage(55L, 0, 1, 0, 1, 8, new byte[] { 1, 2, 3, 4, 5, 6, 7, 8, 9 }));
        assertNull(ClientGlassesState.getTyped(55L, GlassesSurfaceType.GLOBAL), "payload chunk cap");
    }

    @Test
    void ignoresInvalidTerminalIdsAndNullMessages() {
        byte[] payload = payload(surface(55L, GlassesSurfaceType.GLOBAL, "hello"), 1);
        ClientGlassesState.acceptTyped(null);
        ClientGlassesState.acceptTyped(new GlassesTypedSnapshotMessage(0L, 0, 1, 0, 1, payload.length, payload));
        ClientGlassesState.acceptTyped(new GlassesTypedSnapshotMessage(-1L, 0, 1, 0, 1, payload.length, payload));
        assertNull(ClientGlassesState.getTyped(0L, GlassesSurfaceType.GLOBAL));
        assertNull(ClientGlassesState.getTyped(-1L, GlassesSurfaceType.GLOBAL));
    }

    @Test
    void payloadSurfaceTypeMismatchIsRejected() {
        byte[] privatePayload = payload(surface(55L, GlassesSurfaceType.PRIVATE, "private"), 1);
        ClientGlassesState
            .acceptTyped(message(55L, GlassesSurfaceType.GLOBAL, 1, privatePayload, privatePayload.length));
        assertNull(ClientGlassesState.getTyped(55L, GlassesSurfaceType.GLOBAL));
        assertNull(ClientGlassesState.getTyped(55L, GlassesSurfaceType.PRIVATE));

        ClientGlassesState
            .acceptTyped(message(55L, GlassesSurfaceType.PRIVATE, 1, privatePayload, privatePayload.length));
        assertNotNull(ClientGlassesState.getTyped(55L, GlassesSurfaceType.PRIVATE));
        assertNull(ClientGlassesState.getTyped(55L, GlassesSurfaceType.GLOBAL));
    }

    @Test
    void payloadForAnotherTerminalIsRejected() {
        byte[] payload = payload(surface(55L, GlassesSurfaceType.GLOBAL, "hello"), 1);
        ClientGlassesState.acceptTyped(message(77L, GlassesSurfaceType.GLOBAL, 1, payload, payload.length));
        assertNull(ClientGlassesState.getTyped(77L, GlassesSurfaceType.GLOBAL));
        assertNull(ClientGlassesState.getTyped(55L, GlassesSurfaceType.GLOBAL));
    }

    @Test
    void localTotalLengthMismatchIsRejected() {
        byte[] payload = payload(surface(55L, GlassesSurfaceType.GLOBAL, "hello"), 1);
        ClientGlassesState.acceptTyped(message(55L, GlassesSurfaceType.GLOBAL, 1, payload, payload.length + 1));
        assertNull(
            ClientGlassesState.getTyped(55L, GlassesSurfaceType.GLOBAL),
            "over-claimed total length must be rejected");

        ClientGlassesState.acceptTyped(message(55L, GlassesSurfaceType.GLOBAL, 1, payload, payload.length - 1));
        assertNull(
            ClientGlassesState.getTyped(55L, GlassesSurfaceType.GLOBAL),
            "under-claimed total length must be rejected");

        ClientGlassesState.acceptTyped(message(55L, GlassesSurfaceType.GLOBAL, 1, payload, payload.length));
        assertNotNull(
            ClientGlassesState.getTyped(55L, GlassesSurfaceType.GLOBAL),
            "a correctly sized message must still be accepted");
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
