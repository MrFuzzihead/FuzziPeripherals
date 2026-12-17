package com.mrfuzzihead.fuzziperipherals.network.glasses;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import io.netty.buffer.ByteBuf;

/** Clear the client surface for one terminal. */
public final class GlassesClearMessage implements IMessage {

    private long terminalId;

    public GlassesClearMessage() {}

    public GlassesClearMessage(long terminalId) {
        this.terminalId = terminalId;
    }

    public long getTerminalId() {
        return terminalId;
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        if (buffer.readableBytes() < 8) {
            throw new IllegalArgumentException("truncated glasses clear message");
        }
        terminalId = buffer.readLong();
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeLong(terminalId);
    }
}
