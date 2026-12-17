package com.mrfuzzihead.fuzziperipherals.network.glasses;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import io.netty.buffer.ByteBuf;

/** C2S capture event. */
public final class GlassesCaptureMessage implements IMessage {

    public static final int CAPTURE_START = 1;
    public static final int CAPTURE_STOP = 2;
    public static final int KEY_DOWN = 3;
    public static final int KEY_UP = 4;
    public static final int MOUSE_DOWN = 5;
    public static final int MOUSE_UP = 6;
    public static final int MOUSE_SCROLL = 7;
    public static final int MOUSE_DRAG = 8;

    private long terminalId;
    private int type;
    private int key;
    private int character;
    private int mouseX;
    private int mouseY;
    private int wheel;
    private int button;

    public GlassesCaptureMessage() {}

    public GlassesCaptureMessage(long terminalId, int type, int key, int character, int mouseX, int mouseY, int wheel,
        int button) {
        this.terminalId = terminalId;
        this.type = type;
        this.key = key;
        this.character = character;
        this.mouseX = mouseX;
        this.mouseY = mouseY;
        this.wheel = wheel;
        this.button = button;
    }

    public long getTerminalId() {
        return terminalId;
    }

    public int getType() {
        return type;
    }

    public int getKey() {
        return key;
    }

    public int getCharacter() {
        return character;
    }

    public int getMouseX() {
        return mouseX;
    }

    public int getMouseY() {
        return mouseY;
    }

    public int getWheel() {
        return wheel;
    }

    public int getButton() {
        return button;
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        if (buffer.readableBytes() < 32) {
            throw new IllegalArgumentException("truncated capture message");
        }
        terminalId = buffer.readLong();
        type = buffer.readByte();
        key = buffer.readInt();
        character = buffer.readInt();
        mouseX = buffer.readInt();
        mouseY = buffer.readInt();
        wheel = buffer.readInt();
        button = buffer.readInt();
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeLong(terminalId);
        buffer.writeByte(type);
        buffer.writeInt(key);
        buffer.writeInt(character);
        buffer.writeInt(mouseX);
        buffer.writeInt(mouseY);
        buffer.writeInt(wheel);
        buffer.writeInt(button);
    }
}
