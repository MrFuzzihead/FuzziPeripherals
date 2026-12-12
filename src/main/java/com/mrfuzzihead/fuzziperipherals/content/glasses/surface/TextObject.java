package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.adapter.Property;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptObject;

import dan200.computercraft.api.lua.LuaException;

/** One text drawable. The read-only properties are inspection-only; the setters enforce caps. */
@ScriptObject
public final class TextObject {

    private final GlassesSurface surface;
    private final int id;

    @Property(readOnly = true, getterDesc = "Text X position")
    private volatile float x;

    @Property(readOnly = true, getterDesc = "Text Y position")
    private volatile float y;

    @Property(readOnly = true, getterDesc = "Text contents")
    private volatile String text;

    @Property(readOnly = true, getterDesc = "Text colour as 0xRRGGBB")
    private volatile int color;

    @Property(readOnly = true, getterDesc = "Whether the text is drawn")
    private volatile boolean visible = true;

    TextObject(GlassesSurface surface, int id, float x, float y, String text, int color) {
        this.surface = surface;
        this.id = id;
        this.x = x;
        this.y = y;
        this.text = text;
        this.color = color;
    }

    public int getId() {
        return id;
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

    public int getColor() {
        return color;
    }

    public boolean getVisible() {
        return visible;
    }

    @ScriptCallable(name = "getId", description = "Get the stable drawable id.", returnTypes = {})
    public int scriptGetId() {
        return id;
    }

    @ScriptCallable(name = "setText", description = "Set the text contents.")
    public void setText(@Arg(name = "text", description = "Text to draw.") String value) throws LuaException {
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
    public void setPosition(@Arg(name = "x") double newX, @Arg(name = "y") double newY) throws LuaException {
        if (!isFinite(newX) || !isFinite(newY)) {
            throw new LuaException("Position must be finite");
        }
        synchronized (surface) {
            x = (float) newX;
            y = (float) newY;
            surface.markDirty();
        }
    }

    @ScriptCallable(name = "setColor", description = "Set the text colour as 0xRRGGBB.")
    public void setColor(@Arg(name = "color") int value) {
        synchronized (surface) {
            color = value & 0xFFFFFF;
            surface.markDirty();
        }
    }

    @ScriptCallable(name = "setVisible", description = "Show or hide the text.")
    public void setVisible(@Arg(name = "visible") boolean value) {
        synchronized (surface) {
            visible = value;
            surface.markDirty();
        }
    }

    @ScriptCallable(name = "delete", description = "Remove this text from its surface.")
    public void delete() {
        surface.remove(id);
    }

    private static boolean isFinite(double value) {
        return !Double.isNaN(value) && !Double.isInfinite(value);
    }

    private static float clamp(double value) {
        double clamped = Math.max(-32768.0D, Math.min(32768.0D, value));
        return (float) clamped;
    }
}
