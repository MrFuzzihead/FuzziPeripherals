package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.adapter.Property;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptObject;

import dan200.computercraft.api.lua.LuaException;

/** An interactive single-line text field widget. */
@ScriptObject
public final class TextFieldObject extends WidgetObject {

    public static final int DEFAULT_BACKGROUND = 0x202020;

    @Property(readOnly = true, getterDesc = "Current text field contents")
    private volatile String text;
    @Property(readOnly = true, getterDesc = "Maximum accepted Unicode code points")
    private volatile int maxLength;

    TextFieldObject(GlassesSurface surface, int id, int parentId, float x, float y, float width, float height,
        String text, int maxLength, int background, boolean disabled) {
        super(surface, id, parentId, x, y, width, height, background);
        this.maxLength = maxLength;
        this.text = text;
        if (disabled) {
            setDisabled(true);
        }
    }

    public String getText() {
        return text;
    }

    public int getMaxLength() {
        return maxLength;
    }

    @Override
    public int getType() {
        return GlassesObjectEntry.TEXT_FIELD;
    }

    @ScriptCallable(name = "setText", description = "Set the text field contents.")
    public void setText(@Arg(name = "text", description = "Text contents") String value) throws LuaException {
        String normalized = validateWidgetText(value, maxLength, "Text field text");
        synchronized (surface) {
            text = normalized;
            surface.markDirty();
        }
    }

    @ScriptCallable(name = "setMaxLength", description = "Set the maximum accepted text length.")
    public void setMaxLength(@Arg(name = "length", description = "Maximum code points") int value) throws LuaException {
        int limit = Math.max(1, Config.glassesMaxWidgetTextLength);
        if (value < 1 || value > limit) {
            throw new LuaException("Text field maxLength must be between 1 and " + limit);
        }
        synchronized (surface) {
            if (text != null && text.codePointCount(0, text.length()) > value) {
                throw new LuaException("Current text exceeds the new maxLength");
            }
            maxLength = value;
            surface.markDirty();
        }
    }

    @Override
    public GlassesObjectEntry toEntry() {
        return widgetEntry(getX(), getY(), getWidth(), getHeight(), text, isDisabled(), maxLength);
    }

    void applyState(float newX, float newY, float newWidth, float newHeight, String newText, int newMaxLength,
        int newBackground) {
        synchronized (surface) {
            text = newText;
            maxLength = newMaxLength;
            applyGeometry(newX, newY, newWidth, newHeight, newBackground, isDisabled());
        }
    }
}
