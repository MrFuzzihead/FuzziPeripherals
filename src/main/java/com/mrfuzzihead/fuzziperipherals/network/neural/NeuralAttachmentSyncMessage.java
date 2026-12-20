package com.mrfuzzihead.fuzziperipherals.network.neural;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import io.netty.buffer.ByteBuf;

/** S2C attachment state for a non-player entity's custom Neural Interface slot. */
public final class NeuralAttachmentSyncMessage implements IMessage {

    public static final int PROTOCOL_VERSION = 1;
    private int version = PROTOCOL_VERSION;
    private int entityId;
    private boolean attached;

    public NeuralAttachmentSyncMessage() {}

    public NeuralAttachmentSyncMessage(int entityId, boolean attached) {
        this.entityId = entityId;
        this.attached = attached;
    }

    public int getEntityId() {
        return entityId;
    }

    public boolean isAttached() {
        return attached;
    }

    public boolean isSupportedVersion() {
        return version == PROTOCOL_VERSION;
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        if (buffer == null || buffer.readableBytes() != 6) {
            throw new IllegalArgumentException("neural attachment sync must contain exactly six bytes");
        }
        version = buffer.readUnsignedByte();
        if (!isSupportedVersion()) {
            throw new IllegalArgumentException("unsupported neural attachment sync version " + version);
        }
        entityId = buffer.readInt();
        attached = buffer.readUnsignedByte() != 0;
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        if (buffer == null) {
            throw new IllegalArgumentException("neural attachment sync buffer is null");
        }
        buffer.writeByte(PROTOCOL_VERSION);
        buffer.writeInt(entityId);
        buffer.writeByte(attached ? 1 : 0);
    }
}
