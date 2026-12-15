package com.mrfuzzihead.fuzziperipherals.network.glasses;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurfaceType;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import io.netty.buffer.ByteBuf;

/** S2C interactive-widget focus, blur, text and active state update (W3b). */
public final class GlassesWidgetStateMessage implements IMessage {

    public static final int FOCUS = 1;
    public static final int BLUR = 2;
    public static final int TEXT = 3;
    public static final int ACTIVE = 4;

    private static final int FIXED_BYTES = 19;

    private long terminalId;
    private int action;
    private int surfaceType;
    private int widgetId;
    private boolean active;
    private String text = "";

    public GlassesWidgetStateMessage() {}

    public GlassesWidgetStateMessage(long terminalId, int action, GlassesSurfaceType surfaceType, int widgetId,
        boolean active, String text) {
        this.terminalId = terminalId;
        this.action = action;
        this.surfaceType = surfaceType == null ? GlassesSurfaceType.GLOBAL.ordinal() : surfaceType.ordinal();
        this.widgetId = widgetId;
        this.active = active;
        this.text = text == null ? "" : text;
    }

    public long getTerminalId() {
        return terminalId;
    }

    public int getAction() {
        return action;
    }

    public GlassesSurfaceType getSurfaceType() {
        return surfaceType == GlassesSurfaceType.PRIVATE.ordinal() ? GlassesSurfaceType.PRIVATE
            : GlassesSurfaceType.GLOBAL;
    }

    public int getWidgetId() {
        return widgetId;
    }

    public boolean isActive() {
        return active;
    }

    public String getText() {
        return text;
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        if (buffer.readableBytes() < FIXED_BYTES) {
            throw new IllegalArgumentException("truncated glasses widget state");
        }
        terminalId = buffer.readLong();
        action = buffer.readUnsignedByte();
        surfaceType = buffer.readUnsignedByte();
        widgetId = buffer.readInt();
        int activeByte = buffer.readUnsignedByte();
        int length = buffer.readInt();
        if (terminalId <= 0L) {
            throw new IllegalArgumentException("invalid glasses widget state terminal");
        }
        if (action < FOCUS || action > ACTIVE) {
            throw new IllegalArgumentException("invalid glasses widget state action " + action);
        }
        if (surfaceType != GlassesSurfaceType.GLOBAL.ordinal() && surfaceType != GlassesSurfaceType.PRIVATE.ordinal()) {
            throw new IllegalArgumentException("invalid glasses widget state surface type " + surfaceType);
        }
        if (widgetId <= 0 || widgetId > Config.glassesMaxId) {
            throw new IllegalArgumentException("invalid glasses widget state id " + widgetId);
        }
        if (activeByte != 0 && activeByte != 1) {
            throw new IllegalArgumentException("invalid glasses widget state active value " + activeByte);
        }
        active = activeByte == 1;
        int maxBytes = Math.max(1, Config.glassesMaxWidgetInputBytes);
        int maxChars = Math.max(1, Config.glassesMaxWidgetTextLength);
        if (length < 0 || length > maxBytes || length > maxChars * 4) {
            throw new IllegalArgumentException("invalid glasses widget state text length " + length);
        }
        if (buffer.readableBytes() < length) {
            throw new IllegalArgumentException("truncated glasses widget state text");
        }
        byte[] bytes = new byte[length];
        buffer.readBytes(bytes);
        text = decodeUtf8(bytes);
        int codePoints = 0;
        for (int i = 0; i < text.length();) {
            char current = text.charAt(i);
            int codePoint;
            if (Character.isHighSurrogate(current)) {
                if (i + 1 >= text.length() || !Character.isLowSurrogate(text.charAt(i + 1))) {
                    throw new IllegalArgumentException("glasses widget state text contains an unpaired surrogate");
                }
                codePoint = Character.toCodePoint(current, text.charAt(i + 1));
                i += 2;
            } else if (Character.isLowSurrogate(current)) {
                throw new IllegalArgumentException("glasses widget state text contains an unpaired surrogate");
            } else {
                codePoint = current;
                i++;
            }
            if (Character.isISOControl(codePoint) || Character.getType(codePoint) == Character.CONTROL) {
                throw new IllegalArgumentException("glasses widget state text contains a control character");
            }
            codePoints++;
        }
        if (codePoints > maxChars) {
            throw new IllegalArgumentException("glasses widget state text exceeds the length cap");
        }
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        byte[] bytes = (text == null ? "" : text).getBytes(StandardCharsets.UTF_8);
        buffer.writeLong(terminalId);
        buffer.writeByte(action);
        buffer.writeByte(surfaceType);
        buffer.writeInt(widgetId);
        buffer.writeBoolean(active);
        buffer.writeInt(bytes.length);
        buffer.writeBytes(bytes);
    }

    private static String decodeUtf8(byte[] bytes) {
        try {
            return StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(bytes))
                .toString();
        } catch (CharacterCodingException e) {
            throw new IllegalArgumentException("malformed UTF-8 glasses widget state text", e);
        }
    }
}
