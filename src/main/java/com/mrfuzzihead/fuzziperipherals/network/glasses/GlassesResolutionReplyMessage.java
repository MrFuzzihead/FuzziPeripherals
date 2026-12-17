package com.mrfuzzihead.fuzziperipherals.network.glasses;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import io.netty.buffer.ByteBuf;

/** C2S reply carrying the client's scaled GUI resolution. */
public final class GlassesResolutionReplyMessage implements IMessage {

    public static final int MAX_DIMENSION = 8192;

    private long terminalId;
    private int sequence;
    private int width;
    private int height;

    public GlassesResolutionReplyMessage() {}

    public GlassesResolutionReplyMessage(long terminalId, int sequence, int width, int height) {
        this.terminalId = terminalId;
        this.sequence = sequence;
        this.width = width;
        this.height = height;
    }

    public long getTerminalId() {
        return terminalId;
    }

    public int getSequence() {
        return sequence;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        if (buffer.readableBytes() < 20) {
            throw new IllegalArgumentException("truncated glasses resolution reply");
        }
        terminalId = buffer.readLong();
        sequence = buffer.readInt();
        width = buffer.readInt();
        height = buffer.readInt();
        if (sequence < 0 || width <= 0 || height <= 0 || width > MAX_DIMENSION || height > MAX_DIMENSION) {
            throw new IllegalArgumentException("invalid glasses resolution reply");
        }
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeLong(terminalId);
        buffer.writeInt(sequence);
        buffer.writeInt(width);
        buffer.writeInt(height);
    }
}
