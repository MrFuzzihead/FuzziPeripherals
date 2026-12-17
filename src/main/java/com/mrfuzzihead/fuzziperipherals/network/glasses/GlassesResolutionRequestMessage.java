package com.mrfuzzihead.fuzziperipherals.network.glasses;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import io.netty.buffer.ByteBuf;

/** S2C request for the client's current scaled GUI resolution. */
public final class GlassesResolutionRequestMessage implements IMessage {

    private long terminalId;
    private int sequence;

    public GlassesResolutionRequestMessage() {}

    public GlassesResolutionRequestMessage(long terminalId, int sequence) {
        this.terminalId = terminalId;
        this.sequence = sequence;
    }

    public long getTerminalId() {
        return terminalId;
    }

    public int getSequence() {
        return sequence;
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        if (buffer.readableBytes() < 12) {
            throw new IllegalArgumentException("truncated glasses resolution request");
        }
        terminalId = buffer.readLong();
        sequence = buffer.readInt();
        if (sequence < 0) {
            throw new IllegalArgumentException("negative glasses resolution sequence");
        }
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeLong(terminalId);
        buffer.writeInt(sequence);
    }
}
