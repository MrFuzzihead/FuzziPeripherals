package com.mrfuzzihead.fuzziperipherals.network.neural;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import io.netty.buffer.ByteBuf;

/** C2S request to open the sender's active neural terminal. The payload is fixed and contains no target id. */
public final class NeuralOpenRequestMessage implements IMessage {

    public static final int PROTOCOL_VERSION = 1;
    private int version = PROTOCOL_VERSION;

    public NeuralOpenRequestMessage() {}

    public int getVersion() {
        return version;
    }

    public boolean isSupportedVersion() {
        return version == PROTOCOL_VERSION;
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        if (buffer == null || buffer.readableBytes() != 1) {
            throw new IllegalArgumentException("neural open request must contain exactly one version byte");
        }
        version = buffer.readUnsignedByte();
        if (!isSupportedVersion()) {
            throw new IllegalArgumentException("unsupported neural open request version " + version);
        }
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        if (buffer == null) {
            throw new IllegalArgumentException("neural open request buffer is null");
        }
        buffer.writeByte(PROTOCOL_VERSION);
    }
}
