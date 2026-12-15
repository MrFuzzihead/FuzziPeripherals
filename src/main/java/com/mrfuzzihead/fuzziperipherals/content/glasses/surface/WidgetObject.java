package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import java.nio.charset.StandardCharsets;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.adapter.Property;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;

import dan200.computercraft.api.lua.LuaException;

/** Shared interactive-widget geometry, background, disabled state and text validation rules. */
public abstract class WidgetObject extends GlassesObject {

    @Property(readOnly = true, getterDesc = "Widget X position")
    private volatile float x;
    @Property(readOnly = true, getterDesc = "Widget Y position")
    private volatile float y;
    @Property(readOnly = true, getterDesc = "Widget width")
    private volatile float width;
    @Property(readOnly = true, getterDesc = "Widget height")
    private volatile float height;
    @Property(readOnly = true, getterDesc = "Widget background color as 0xRRGGBB")
    private volatile int background = 0x404040;
    @Property(readOnly = true, getterDesc = "Whether the widget ignores input")
    private volatile boolean disabled;

    protected WidgetObject(GlassesSurface surface, int id, int parentId, float x, float y, float width, float height,
        int background) {
        super(surface, id, parentId);
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.background = background & 0xFFFFFF;
    }

    public float getX() {
        return x;
    }

    public float getY() {
        return y;
    }

    public float getWidth() {
        return width;
    }

    public float getHeight() {
        return height;
    }

    public int getBackground() {
        return background;
    }

    @Override
    public int getColor() {
        return background;
    }

    @Override
    public void setColor(int value) {
        setBackground(value);
    }

    public boolean isDisabled() {
        return disabled;
    }

    public boolean getDisabled() {
        return disabled;
    }

    @ScriptCallable(name = "setPosition", description = "Move the widget.")
    public void setPosition(@Arg(name = "x", description = "Screen X") double newX,
        @Arg(name = "y", description = "Screen Y") double newY) throws LuaException {
        validatePosition(newX, newY);
        synchronized (surface) {
            x = clampWidgetCoordinate(newX);
            y = clampWidgetCoordinate(newY);
            surface.markDirty();
        }
    }

    @ScriptCallable(name = "setSize", description = "Set the widget width and height.")
    public void setSize(@Arg(name = "width", description = "Width") double newWidth,
        @Arg(name = "height", description = "Height") double newHeight) throws LuaException {
        validateSize(newWidth, newHeight);
        synchronized (surface) {
            width = clampWidgetCoordinate(newWidth);
            height = clampWidgetCoordinate(newHeight);
            surface.markDirty();
        }
    }

    @ScriptCallable(name = "setBackground", description = "Set the widget background color as 0xRRGGBB.")
    public void setBackground(@Arg(name = "color", description = "Background color as 0xRRGGBB") int value) {
        synchronized (surface) {
            background = value & 0xFFFFFF;
            surface.markDirty();
        }
    }

    @ScriptCallable(name = "setDisabled", description = "Enable or disable widget input.")
    public void setDisabled(@Arg(name = "disabled", description = "Whether the widget ignores input") boolean value) {
        synchronized (surface) {
            disabled = value;
            surface.markDirty();
        }
    }

    protected void applyGeometry(float newX, float newY, float newWidth, float newHeight, int newBackground,
        boolean newDisabled) {
        synchronized (surface) {
            x = newX;
            y = newY;
            width = newWidth;
            height = newHeight;
            background = newBackground & 0xFFFFFF;
            disabled = newDisabled;
            surface.markDirty();
        }
    }

    protected static void validatePosition(double x, double y) throws LuaException {
        if (!isFinite(x) || !isFinite(y)) {
            throw new LuaException("Position must be finite");
        }
    }

    protected static void validateSize(double width, double height) throws LuaException {
        if (!isFinite(width) || !isFinite(height) || width < 0.0D || height < 0.0D) {
            throw new LuaException("Widget size must be finite and non-negative");
        }
        double limit = Math.min(32768.0D, Config.glassesMaxComposedCoordinate);
        if (width > limit || height > limit) {
            throw new LuaException("Widget size must not exceed " + Config.glassesMaxComposedCoordinate);
        }
    }

    protected static float clampWidgetCoordinate(double value) {
        double limit = Math.min(32768.0D, Config.glassesMaxComposedCoordinate);
        return (float) Math.max(-limit, Math.min(limit, value));
    }

    /** Validate a widget label or text field value against code point, byte and control-character rules. */
    protected static String validateWidgetText(String value, int maxLength, String fieldName) throws LuaException {
        String text = value == null ? "" : value;
        if (maxLength < 1) {
            throw new LuaException(fieldName + " length limit must be positive");
        }
        int codePoints = 0;
        for (int i = 0; i < text.length();) {
            char high = text.charAt(i);
            int codePoint;
            if (Character.isHighSurrogate(high)) {
                if (i + 1 >= text.length() || !Character.isLowSurrogate(text.charAt(i + 1))) {
                    throw new LuaException(fieldName + " contains an unpaired surrogate");
                }
                codePoint = Character.toCodePoint(high, text.charAt(i + 1));
                i += 2;
            } else if (Character.isLowSurrogate(high)) {
                throw new LuaException(fieldName + " contains an unpaired surrogate");
            } else {
                codePoint = high;
                i++;
            }
            if (Character.isISOControl(codePoint) || Character.getType(codePoint) == Character.CONTROL) {
                throw new LuaException(fieldName + " must not contain control characters");
            }
            codePoints++;
            if (codePoints > maxLength) {
                throw new LuaException(fieldName + " exceeds the maximum length of " + maxLength + " characters");
            }
        }
        int maxBytes = Math.max(1, Config.glassesMaxWidgetInputBytes);
        if (text.getBytes(StandardCharsets.UTF_8).length > maxBytes) {
            throw new LuaException(fieldName + " exceeds the maximum UTF-8 size of " + maxBytes + " bytes");
        }
        return text;
    }

    protected static int validateMaxLength(Integer requested, String fieldName) throws LuaException {
        int limit = Math.max(1, Config.glassesMaxWidgetTextLength);
        int value = requested == null ? limit : requested;
        if (value < 1 || value > limit) {
            throw new LuaException(fieldName + " maxLength must be between 1 and " + limit);
        }
        return value;
    }
}
