package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Property;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptObject;

import dan200.computercraft.api.lua.LuaException;

/** A straight line. */
@ScriptObject
public final class LineObject extends GlassesObject {

    @Property(readOnly = true, getterDesc = "Start X")
    private volatile float x;
    @Property(readOnly = true, getterDesc = "Start Y")
    private volatile float y;
    @Property(readOnly = true, getterDesc = "End X")
    private volatile float x2;
    @Property(readOnly = true, getterDesc = "End Y")
    private volatile float y2;

    LineObject(GlassesSurface surface, int id, float x, float y, float x2, float y2, int color) {
        this(surface, id, 0, x, y, x2, y2, color);
    }

    LineObject(GlassesSurface surface, int id, int parentId, float x, float y, float x2, float y2, int color) {
        super(surface, id, parentId);
        this.x = x;
        this.y = y;
        this.x2 = x2;
        this.y2 = y2;
        setColor(color);
    }

    public float getX() {
        return x;
    }

    public float getY() {
        return y;
    }

    public float getX2() {
        return x2;
    }

    public float getY2() {
        return y2;
    }

    @Override
    public int getType() {
        return GlassesObjectEntry.LINE;
    }

    @ScriptCallable(name = "setStart", description = "Set the line start point.")
    public void setStart(@Arg(name = "x", description = "Start X") double newX,
        @Arg(name = "y", description = "Start Y") double newY) throws LuaException {
        if (!isFinite(newX) || !isFinite(newY)) {
            throw new LuaException("Start must be finite");
        }
        synchronized (surface) {
            x = clampCoordinate(newX);
            y = clampCoordinate(newY);
            surface.markDirty();
        }
    }

    @ScriptCallable(name = "setEnd", description = "Set the line end point.")
    public void setEnd(@Arg(name = "x", description = "End X") double newX,
        @Arg(name = "y", description = "End Y") double newY) throws LuaException {
        if (!isFinite(newX) || !isFinite(newY)) {
            throw new LuaException("End must be finite");
        }
        synchronized (surface) {
            x2 = clampCoordinate(newX);
            y2 = clampCoordinate(newY);
            surface.markDirty();
        }
    }

    @Override
    public GlassesObjectEntry toEntry() {
        return entry(x, y, 0, 0, x2, y2, null, null, 0);
    }

    /** Replace the drawable state for an explicit-id upsert; the object instance never changes. */
    void applyState(float newX, float newY, float newX2, float newY2, int newColor) {
        synchronized (surface) {
            x = newX;
            y = newY;
            x2 = newX2;
            y2 = newY2;
            refreshColor(newColor);
            surface.markDirty();
        }
    }
}
