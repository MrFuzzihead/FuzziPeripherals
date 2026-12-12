package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

/** Boundary and negative-path coverage for {@link GlassesSnapshotChunker}. */
class GlassesSnapshotChunkerBoundaryTest {

    @Test
    void exactMultipleProducesNoTrailingEmptyChunk() {
        byte[] payload = new byte[] { 1, 2, 3, 4, 5, 6 };
        List<byte[]> chunks = GlassesSnapshotChunker.split(payload, 3);

        assertEquals(2, chunks.size());
        assertArrayEquals(new byte[] { 1, 2, 3 }, chunks.get(0));
        assertArrayEquals(new byte[] { 4, 5, 6 }, chunks.get(1));
        assertArrayEquals(payload, GlassesSnapshotChunker.join(chunks, payload.length));
    }

    @Test
    void chunkLargerThanPayloadProducesOneIdenticalChunk() {
        byte[] payload = new byte[] { 1, 2, 3, 4 };
        List<byte[]> chunks = GlassesSnapshotChunker.split(payload, 1024);

        assertEquals(1, chunks.size());
        assertArrayEquals(payload, chunks.get(0));
        assertNotSame(payload, chunks.get(0), "chunks must not alias the source payload");
    }

    @Test
    void chunkOfOneByteProducesOneChunkPerByte() {
        byte[] payload = new byte[] { 1, 2, 3, 4, 5 };
        List<byte[]> chunks = GlassesSnapshotChunker.split(payload, 1);

        assertEquals(payload.length, chunks.size());
        for (int i = 0; i < payload.length; i++) {
            assertArrayEquals(new byte[] { payload[i] }, chunks.get(i));
        }
        assertArrayEquals(payload, GlassesSnapshotChunker.join(chunks, payload.length));
    }

    @Test
    void laterPayloadMutationDoesNotChangeChunks() {
        byte[] payload = new byte[] { 1, 2, 3, 4 };
        List<byte[]> chunks = GlassesSnapshotChunker.split(payload, 2);
        payload[0] = 99;

        assertArrayEquals(new byte[] { 1, 2 }, chunks.get(0));
        assertArrayEquals(new byte[] { 3, 4 }, chunks.get(1));
    }

    @Test
    void joinRejectsMissingOrEmptyInput() {
        assertThrows(IllegalArgumentException.class, () -> GlassesSnapshotChunker.join(null, 0));
        assertThrows(IllegalArgumentException.class, () -> GlassesSnapshotChunker.join(Collections.emptyList(), 0));
    }

    @Test
    void joinRejectsNegativeTotalLength() {
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesSnapshotChunker.join(Collections.singletonList(new byte[0]), -1));
    }

    @Test
    void joinRejectsNullChunk() {
        List<byte[]> chunks = new ArrayList<>();
        chunks.add(new byte[] { 1 });
        chunks.add(null);

        assertThrows(IllegalArgumentException.class, () -> GlassesSnapshotChunker.join(chunks, 2));
    }

    @Test
    void joinRejectsChunksThatOverrunOrUnderfillTotalLength() {
        List<byte[]> chunks = Collections.singletonList(new byte[] { 1, 2, 3 });

        assertThrows(IllegalArgumentException.class, () -> GlassesSnapshotChunker.join(chunks, 2));
        assertThrows(IllegalArgumentException.class, () -> GlassesSnapshotChunker.join(chunks, 4));
    }

    @Test
    void joinAcceptsEmptyChunkForZeroLengthPayload() {
        byte[] joined = GlassesSnapshotChunker.join(Collections.singletonList(new byte[0]), 0);
        assertEquals(0, joined.length);
    }

    @Test
    void splitAndJoinRemainStableAcrossRepresentativeChunkSizes() {
        byte[] payload = new byte[257];
        for (int i = 0; i < payload.length; i++) {
            payload[i] = (byte) i;
        }

        for (int chunkBytes : Arrays.asList(1, 2, 7, 64, 256, 257, 4096)) {
            List<byte[]> chunks = GlassesSnapshotChunker.split(payload, chunkBytes);
            assertEquals(
                (payload.length + chunkBytes - 1) / chunkBytes,
                chunks.size(),
                "unexpected chunk count for chunkBytes=" + chunkBytes);
            assertArrayEquals(payload, GlassesSnapshotChunker.join(chunks, payload.length));
        }
    }
}
