package com.mrfuzzihead.fuzziperipherals.content.turtle;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import io.netty.buffer.ByteBuf;

/** Client-to-server action request for a Ridable turtle. */
public final class RidableTurtlePacket implements IMessage {

    private int entityId;
    private int action;
    private int dimension;

    public RidableTurtlePacket() {}

    public RidableTurtlePacket(int entityId, int action, int dimension) {
        this.entityId = entityId;
        this.action = action;
        this.dimension = dimension;
    }

    public int getEntityId() {
        return entityId;
    }

    public int getAction() {
        return action;
    }

    public int getDimension() {
        return dimension;
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        entityId = buffer.readInt();
        action = buffer.readByte();
        dimension = buffer.readInt();
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeInt(entityId);
        buffer.writeByte(action);
        buffer.writeInt(dimension);
    }
}
