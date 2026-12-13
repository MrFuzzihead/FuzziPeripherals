package com.mrfuzzihead.fuzziperipherals.network.glasses;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import io.netty.buffer.ByteBuf;

/** S2C passive HUD configuration. Kept separate from capture configuration so the two layers stay independent. */
public final class GlassesHudConfigMessage implements IMessage {

    public static final int BACKGROUND = 1;
    public static final int VISIBLE = 2;

    private static final int WIRE_BYTES = 18;

    private long terminalId;
    private int type;
    private int color;
    private int alpha;
    private int value;

    public GlassesHudConfigMessage() {}

    public GlassesHudConfigMessage(long terminalId, int type, int color, int alpha, int value) {
        this.terminalId = terminalId;
        this.type = type;
        this.color = color & 0xFFFFFF;
        this.alpha = Math.max(0, Math.min(255, alpha));
        this.value = value;
    }

    public long getTerminalId() {
        return terminalId;
    }

    public int getType() {
        return type;
    }

    public int getColor() {
        return color;
    }

    public int getAlpha() {
        return alpha;
    }

    public int getValue() {
        return value;
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        if (buffer.readableBytes() < WIRE_BYTES) {
            throw new IllegalArgumentException("truncated glasses HUD config");
        }
        terminalId = buffer.readLong();
        type = buffer.readUnsignedByte();
        color = buffer.readInt() & 0xFFFFFF;
        alpha = buffer.readUnsignedByte();
        value = buffer.readInt();
        if (terminalId <= 0L) {
            throw new IllegalArgumentException("invalid glasses HUD terminal");
        }
        if (type != BACKGROUND && type != VISIBLE) {
            throw new IllegalArgumentException("invalid glasses HUD config type " + type);
        }
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeLong(terminalId);
        buffer.writeByte(type);
        buffer.writeInt(color & 0xFFFFFF);
        buffer.writeByte(alpha);
        buffer.writeInt(value);
    }
}
