package com.mrfuzzihead.fuzziperipherals.network.binding;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import io.netty.buffer.ByteBuf;

/** Versioned C2S request to run worn-to-worn pairing when vanilla skips the empty-hand air interaction event. */
public final class WornBindingRequestMessage implements IMessage {

    public static final int PROTOCOL_VERSION = 1;
    private int version = PROTOCOL_VERSION;

    public WornBindingRequestMessage() {}

    public int getVersion() {
        return version;
    }

    public boolean isSupportedVersion() {
        return version == PROTOCOL_VERSION;
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        if (buffer == null || buffer.readableBytes() != 1) {
            throw new IllegalArgumentException("worn binding request must contain exactly one version byte");
        }
        version = buffer.readUnsignedByte();
        if (!isSupportedVersion()) {
            throw new IllegalArgumentException("unsupported worn binding request version " + version);
        }
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        if (buffer == null) {
            throw new IllegalArgumentException("worn binding request buffer is null");
        }
        buffer.writeByte(PROTOCOL_VERSION);
    }
}
