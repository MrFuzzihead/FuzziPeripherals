package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

class GlassesSnapshotChunkerTest {

    @Test
    void splitsAndJoins() {
        byte[] payload = new byte[] { 1, 2, 3, 4, 5 };
        List<byte[]> chunks = GlassesSnapshotChunker.split(payload, 2);
        assertEquals(3, chunks.size());
        assertArrayEquals(new byte[] { 1, 2 }, chunks.get(0));
        assertArrayEquals(new byte[] { 5 }, chunks.get(2));
        assertArrayEquals(payload, GlassesSnapshotChunker.join(chunks, payload.length));
    }

    @Test
    void handlesEmptyAndRejectsBadInput() {
        assertEquals(
            1,
            GlassesSnapshotChunker.split(new byte[0], 3)
                .size());
        assertThrows(IllegalArgumentException.class, () -> GlassesSnapshotChunker.split(null, 3));
        assertThrows(IllegalArgumentException.class, () -> GlassesSnapshotChunker.split(new byte[1], 0));
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesSnapshotChunker.join(Arrays.asList(new byte[] { 1, 2 }), 1));
    }
}
