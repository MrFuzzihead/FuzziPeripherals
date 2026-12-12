package com.mrfuzzihead.fuzziperipherals.network.glasses;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import io.netty.buffer.ByteBuf;

/** One chunk of a versioned glasses surface snapshot. */
public final class GlassesSnapshotMessage implements IMessage {

    private static final int MAX_WIRE_CHUNK_BYTES = 32768;
    private static final int MAX_WIRE_CHUNKS = 1024;

    private long terminalId;
    private int revision;
    private int chunkIndex;
    private int chunkCount;
    private int totalLength;
    private byte[] payload = new byte[0];

    public GlassesSnapshotMessage() {}

    public GlassesSnapshotMessage(long terminalId, int revision, int chunkIndex, int chunkCount, int totalLength,
        byte[] payload) {
        this.terminalId = terminalId;
        this.revision = revision;
        this.chunkIndex = chunkIndex;
        this.chunkCount = chunkCount;
        this.totalLength = totalLength;
        this.payload = payload == null ? new byte[0] : payload;
    }

    public long getTerminalId() {
        return terminalId;
    }

    public int getRevision() {
        return revision;
    }

    public int getChunkIndex() {
        return chunkIndex;
    }

    public int getChunkCount() {
        return chunkCount;
    }

    public int getTotalLength() {
        return totalLength;
    }

    public byte[] getPayload() {
        return payload;
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        if (buffer.readableBytes() < 28) {
            throw new IllegalArgumentException("truncated glasses snapshot header");
        }
        terminalId = buffer.readLong();
        revision = buffer.readInt();
        chunkIndex = buffer.readInt();
        chunkCount = buffer.readInt();
        totalLength = buffer.readInt();
        int length = buffer.readInt();
        if (length < 0 || length > MAX_WIRE_CHUNK_BYTES
            || chunkCount <= 0
            || chunkCount > MAX_WIRE_CHUNKS
            || chunkIndex < 0
            || chunkIndex >= chunkCount
            || totalLength < 0) {
            throw new IllegalArgumentException("invalid glasses snapshot chunk");
        }
        if (length > buffer.readableBytes()) {
            throw new IllegalArgumentException("truncated glasses snapshot payload");
        }
        payload = new byte[length];
        buffer.readBytes(payload);
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeLong(terminalId);
        buffer.writeInt(revision);
        buffer.writeInt(chunkIndex);
        buffer.writeInt(chunkCount);
        buffer.writeInt(totalLength);
        buffer.writeInt(payload.length);
        buffer.writeBytes(payload);
    }
}
