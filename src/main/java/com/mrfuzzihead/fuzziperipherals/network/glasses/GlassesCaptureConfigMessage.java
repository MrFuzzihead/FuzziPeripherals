package com.mrfuzzihead.fuzziperipherals.network.glasses;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import io.netty.buffer.ByteBuf;

/** S2C capture configuration. */
public final class GlassesCaptureConfigMessage implements IMessage {

    public static final int BACKGROUND = 1;
    public static final int KEY_REPEAT = 2;
    public static final int DRAG = 3;
    public static final int HUD = 4;
    public static final int STOP = 5;

    private long terminalId;
    private int type;
    private int value;
    private int value2;

    public GlassesCaptureConfigMessage() {}

    public GlassesCaptureConfigMessage(long terminalId, int type, int value, int value2) {
        this.terminalId = terminalId;
        this.type = type;
        this.value = value;
        this.value2 = value2;
    }

    public long getTerminalId() {
        return terminalId;
    }

    public int getType() {
        return type;
    }

    public int getValue() {
        return value;
    }

    public int getValue2() {
        return value2;
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        if (buffer.readableBytes() < 17) {
            throw new IllegalArgumentException("truncated capture config");
        }
        terminalId = buffer.readLong();
        type = buffer.readByte();
        value = buffer.readInt();
        value2 = buffer.readInt();
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeLong(terminalId);
        buffer.writeByte(type);
        buffer.writeInt(value);
        buffer.writeInt(value2);
    }
}
