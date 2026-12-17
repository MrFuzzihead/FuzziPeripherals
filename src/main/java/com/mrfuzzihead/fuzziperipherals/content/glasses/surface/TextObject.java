package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.adapter.Property;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptObject;

import dan200.computercraft.api.lua.LuaException;

/** A text drawable. */
@ScriptObject
public final class TextObject extends GlassesObject {

    @Property(readOnly = true, getterDesc = "Text X position")
    private volatile float x;
    @Property(readOnly = true, getterDesc = "Text Y position")
    private volatile float y;
    @Property(readOnly = true, getterDesc = "Text contents")
    private volatile String text;

    TextObject(GlassesSurface surface, int id, float x, float y, String text, int color) {
        this(surface, id, 0, x, y, text, color);
    }

    TextObject(GlassesSurface surface, int id, int parentId, float x, float y, String text, int color) {
        super(surface, id, parentId);
        this.x = x;
        this.y = y;
        this.text = text;
        setColor(color);
    }

    public float getX() {
        return x;
    }

    public float getY() {
        return y;
    }

    public String getText() {
        return text;
    }

    @Override
    public int getType() {
        return GlassesObjectEntry.TEXT;
    }

    @ScriptCallable(name = "setText", description = "Set the text contents.")
    public void setText(@Arg(name = "text", description = "Text to draw") String value) throws LuaException {
        if (value == null) {
            value = "";
        }
        if (value.length() > Config.glassesMaxTextLength) {
            throw new LuaException("Text is longer than " + Config.glassesMaxTextLength + " characters");
        }
        synchronized (surface) {
            text = value;
            surface.markDirty();
        }
    }

    @ScriptCallable(name = "setPosition", description = "Move the text to a screen position.")
    public void setPosition(@Arg(name = "x", description = "Screen X") double newX,
        @Arg(name = "y", description = "Screen Y") double newY) throws LuaException {
        if (!isFinite(newX) || !isFinite(newY)) {
            throw new LuaException("Position must be finite");
        }
        synchronized (surface) {
            x = clampCoordinate(newX);
            y = clampCoordinate(newY);
            surface.markDirty();
        }
    }

    @Override
    public GlassesObjectEntry toEntry() {
        return entry(x, y, 0, 0, 0, 0, text, null, 0);
    }

    /** Replace the drawable state for an explicit-id upsert; the object instance never changes. */
    void applyState(float newX, float newY, String newText, int newColor) {
        synchronized (surface) {
            x = newX;
            y = newY;
            text = newText;
            refreshColor(newColor);
            surface.markDirty();
        }
    }
}
