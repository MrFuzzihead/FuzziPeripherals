package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Property;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptObject;

import dan200.computercraft.api.lua.LuaException;

/** A filled rectangle. */
@ScriptObject
public class BoxObject extends GlassesObject {

    @Property(readOnly = true, getterDesc = "Box X position")
    private volatile float x;
    @Property(readOnly = true, getterDesc = "Box Y position")
    private volatile float y;
    @Property(readOnly = true, getterDesc = "Box width")
    private volatile float width;
    @Property(readOnly = true, getterDesc = "Box height")
    private volatile float height;

    BoxObject(GlassesSurface surface, int id, float x, float y, float width, float height, int color) {
        this(surface, id, 0, x, y, width, height, color);
    }

    BoxObject(GlassesSurface surface, int id, int parentId, float x, float y, float width, float height, int color) {
        super(surface, id, parentId);
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        setColor(color);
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

    @Override
    public int getType() {
        return GlassesObjectEntry.BOX;
    }

    @ScriptCallable(name = "setPosition", description = "Move the box.")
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

    @ScriptCallable(name = "setSize", description = "Set the box width and height.")
    public void setSize(@Arg(name = "width", description = "Width") double newWidth,
        @Arg(name = "height", description = "Height") double newHeight) throws LuaException {
        if (!isFinite(newWidth) || !isFinite(newHeight) || newWidth < 0.0D || newHeight < 0.0D) {
            throw new LuaException("Size must be finite and non-negative");
        }
        synchronized (surface) {
            width = clampCoordinate(newWidth);
            height = clampCoordinate(newHeight);
            surface.markDirty();
        }
    }

    @Override
    public GlassesObjectEntry toEntry() {
        return entry(x, y, width, height, 0, 0, null, null, 0);
    }

    /** Replace the drawable state for an explicit-id upsert; the object instance never changes. */
    void applyState(float newX, float newY, float newWidth, float newHeight, int newColor) {
        synchronized (surface) {
            x = newX;
            y = newY;
            width = newWidth;
            height = newHeight;
            refreshColor(newColor);
            surface.markDirty();
        }
    }
}
