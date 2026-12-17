package com.mrfuzzihead.fuzziperipherals.network.glasses;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

class GlassesTypedSnapshotMessageTest {

    @Test
    void roundTripsChunkWithSurfaceType() {
        byte[] payload = new byte[] { 9, 8, 7, 6, 5 };
        GlassesTypedSnapshotMessage message = new GlassesTypedSnapshotMessage(99L, 1, 4, 1, 3, 12, payload);
        ByteBuf buffer = Unpooled.buffer();
        message.toBytes(buffer);

        GlassesTypedSnapshotMessage decoded = new GlassesTypedSnapshotMessage();
        decoded.fromBytes(buffer);
        assertEquals(99L, decoded.getTerminalId());
        assertEquals(1, decoded.getSurfaceType());
        assertEquals(4, decoded.getRevision());
        assertEquals(1, decoded.getChunkIndex());
        assertEquals(3, decoded.getChunkCount());
        assertEquals(12, decoded.getTotalLength());
        assertArrayEquals(payload, decoded.getPayload());
    }

    @Test
    void roundTripsGlobalSurfaceTypeAndZeroPayload() {
        ByteBuf buffer = Unpooled.buffer();
        new GlassesTypedSnapshotMessage(1L, 0, 2, 0, 1, 0, new byte[0]).toBytes(buffer);

        GlassesTypedSnapshotMessage decoded = new GlassesTypedSnapshotMessage();
        decoded.fromBytes(buffer);
        assertEquals(0, decoded.getSurfaceType());
        assertEquals(2, decoded.getRevision());
        assertEquals(0, decoded.getPayload().length);
    }

    @Test
    void treatsNullPayloadAsEmpty() {
        GlassesTypedSnapshotMessage message = new GlassesTypedSnapshotMessage(1L, 0, 1, 0, 1, 0, null);
        assertEquals(0, message.getPayload().length);
    }

    @Test
    void rejectsTruncatedHeader() {
        assertThrows(
            IllegalArgumentException.class,
            () -> new GlassesTypedSnapshotMessage().fromBytes(Unpooled.buffer()));

        ByteBuf shortHeader = Unpooled.buffer();
        shortHeader.writeLong(1L);
        shortHeader.writeByte(0);
        shortHeader.writeInt(1);
        shortHeader.writeInt(0);
        shortHeader.writeInt(1);
        shortHeader.writeInt(0);
        // 25 of the 29 required header bytes.
        assertThrows(IllegalArgumentException.class, () -> new GlassesTypedSnapshotMessage().fromBytes(shortHeader));
    }

    @Test
    void rejectsTruncatedPayload() {
        GlassesTypedSnapshotMessage message = new GlassesTypedSnapshotMessage(
            1L,
            0,
            1,
            0,
            1,
            4,
            new byte[] { 1, 2, 3, 4 });
        ByteBuf buffer = Unpooled.buffer();
        message.toBytes(buffer);
        buffer.writerIndex(buffer.writerIndex() - 2);
        assertThrows(IllegalArgumentException.class, () -> new GlassesTypedSnapshotMessage().fromBytes(buffer));
    }

    @Test
    void rejectsBadChunkMetadata() {
        assertThrows(IllegalArgumentException.class, () -> decode(1L, 0, 1, 0, 0, 0, new byte[0]));
        assertThrows(IllegalArgumentException.class, () -> decode(1L, 0, 1, 0, 1025, 0, new byte[0]));
        assertThrows(IllegalArgumentException.class, () -> decode(1L, 0, 1, -1, 1, 0, new byte[0]));
        assertThrows(IllegalArgumentException.class, () -> decode(1L, 0, 1, 1, 1, 0, new byte[0]));
        assertThrows(IllegalArgumentException.class, () -> decode(1L, 0, 1, 0, 1, -1, new byte[0]));
    }

    @Test
    void rejectsPayloadOverWireLimit() {
        byte[] payload = new byte[32769];
        GlassesTypedSnapshotMessage message = new GlassesTypedSnapshotMessage(1L, 0, 1, 0, 1, payload.length, payload);
        ByteBuf buffer = Unpooled.buffer();
        message.toBytes(buffer);
        assertThrows(IllegalArgumentException.class, () -> new GlassesTypedSnapshotMessage().fromBytes(buffer));
    }

    @Test
    void rejectsNegativePayloadLengthField() {
        ByteBuf buffer = Unpooled.buffer();
        buffer.writeLong(1L);
        buffer.writeByte(0);
        buffer.writeInt(1);
        buffer.writeInt(0);
        buffer.writeInt(1);
        buffer.writeInt(0);
        buffer.writeInt(-1);
        assertThrows(IllegalArgumentException.class, () -> new GlassesTypedSnapshotMessage().fromBytes(buffer));
    }

    @Test
    void surfaceTypeRoundTripsAsUnsignedByte() {
        ByteBuf buffer = Unpooled.buffer();
        new GlassesTypedSnapshotMessage(1L, 255, 1, 0, 1, 0, new byte[0]).toBytes(buffer);

        GlassesTypedSnapshotMessage decoded = new GlassesTypedSnapshotMessage();
        decoded.fromBytes(buffer);
        assertEquals(255, decoded.getSurfaceType());
    }

    private static GlassesTypedSnapshotMessage decode(long terminalId, int surfaceType, int revision, int chunkIndex,
        int chunkCount, int totalLength, byte[] payload) {
        ByteBuf buffer = Unpooled.buffer();
        new GlassesTypedSnapshotMessage(terminalId, surfaceType, revision, chunkIndex, chunkCount, totalLength, payload)
            .toBytes(buffer);
        GlassesTypedSnapshotMessage decoded = new GlassesTypedSnapshotMessage();
        decoded.fromBytes(buffer);
        return decoded;
    }
}
