package com.mrfuzzihead.fuzziperipherals.network.glasses;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

class GlassesSnapshotMessageTest {

    @Test
    void roundTripsChunk() {
        byte[] payload = new byte[] { 1, 2, 3, 4 };
        GlassesSnapshotMessage message = new GlassesSnapshotMessage(99L, 4, 0, 1, payload.length, payload);
        ByteBuf buffer = Unpooled.buffer();
        message.toBytes(buffer);
        GlassesSnapshotMessage decoded = new GlassesSnapshotMessage();
        decoded.fromBytes(buffer);
        assertEquals(99L, decoded.getTerminalId());
        assertEquals(4, decoded.getRevision());
        assertEquals(0, decoded.getChunkIndex());
        assertEquals(1, decoded.getChunkCount());
        assertEquals(4, decoded.getTotalLength());
        assertArrayEquals(payload, decoded.getPayload());
    }

    @Test
    void rejectsInvalidChunkMetadata() {
        ByteBuf buffer = Unpooled.buffer();
        buffer.writeLong(1L);
        buffer.writeInt(1);
        buffer.writeInt(2);
        buffer.writeInt(1);
        buffer.writeInt(4);
        buffer.writeInt(0);
        assertThrows(IllegalArgumentException.class, () -> new GlassesSnapshotMessage().fromBytes(buffer));
    }

    @Test
    void rejectsTruncatedPayload() {
        GlassesSnapshotMessage message = new GlassesSnapshotMessage(1L, 1, 0, 1, 4, new byte[] { 1, 2, 3, 4 });
        ByteBuf buffer = Unpooled.buffer();
        message.toBytes(buffer);
        buffer.writerIndex(buffer.writerIndex() - 2);
        assertThrows(IllegalArgumentException.class, () -> new GlassesSnapshotMessage().fromBytes(buffer));
    }

    @Test
    void rejectsPayloadOverWireLimit() {
        byte[] payload = new byte[32769];
        GlassesSnapshotMessage message = new GlassesSnapshotMessage(1L, 1, 0, 1, payload.length, payload);
        ByteBuf buffer = Unpooled.buffer();
        message.toBytes(buffer);
        assertThrows(IllegalArgumentException.class, () -> new GlassesSnapshotMessage().fromBytes(buffer));
    }

    @Test
    void rejectsTruncatedHeader() {
        assertThrows(IllegalArgumentException.class, () -> new GlassesSnapshotMessage().fromBytes(Unpooled.buffer()));

        ByteBuf shortHeader = Unpooled.buffer();
        shortHeader.writeLong(1L);
        shortHeader.writeInt(1);
        shortHeader.writeInt(0);
        shortHeader.writeInt(1);
        shortHeader.writeInt(0);
        // 24 of the 28 required header bytes.
        assertThrows(IllegalArgumentException.class, () -> new GlassesSnapshotMessage().fromBytes(shortHeader));
    }

    @Test
    void rejectsBadChunkMetadata() {
        assertThrows(IllegalArgumentException.class, () -> decode(1L, 1, 0, 0, 0, new byte[0]));
        assertThrows(IllegalArgumentException.class, () -> decode(1L, 1, 0, 1025, 0, new byte[0]));
        assertThrows(IllegalArgumentException.class, () -> decode(1L, 1, -1, 1, 0, new byte[0]));
        assertThrows(IllegalArgumentException.class, () -> decode(1L, 1, 1, 1, 0, new byte[0]));
        assertThrows(IllegalArgumentException.class, () -> decode(1L, 1, 0, 1, -1, new byte[0]));
    }

    @Test
    void rejectsNegativePayloadLengthField() {
        ByteBuf buffer = Unpooled.buffer();
        buffer.writeLong(1L);
        buffer.writeInt(1);
        buffer.writeInt(0);
        buffer.writeInt(1);
        buffer.writeInt(0);
        buffer.writeInt(-1);
        assertThrows(IllegalArgumentException.class, () -> new GlassesSnapshotMessage().fromBytes(buffer));
    }

    @Test
    void acceptsZeroLengthPayload() {
        GlassesSnapshotMessage decoded = decode(1L, 1, 0, 1, 0, new byte[0]);
        assertEquals(0, decoded.getPayload().length);
    }

    private static GlassesSnapshotMessage decode(long terminalId, int revision, int chunkIndex, int chunkCount,
        int totalLength, byte[] payload) {
        ByteBuf buffer = Unpooled.buffer();
        new GlassesSnapshotMessage(terminalId, revision, chunkIndex, chunkCount, totalLength, payload).toBytes(buffer);
        GlassesSnapshotMessage decoded = new GlassesSnapshotMessage();
        decoded.fromBytes(buffer);
        return decoded;
    }
}
