package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptObject;

import dan200.computercraft.api.lua.LuaException;

/** A world-space line. Start and end are local to the parent. */
@ScriptObject
public final class WorldLine extends GlassesWorldObject {

    WorldLine(GlassesSurface surface, int id, int parentId, double x1, double y1, double z1, double x2, double y2,
        double z2, int color, double thickness) {
        super(surface, id, parentId, GlassesWorldEntry.WORLD_LINE, x1, y1, z1);
        setInitialLineEnd(x2, y2, z2);
        setInitialColor(color);
        setInitialThickness(thickness);
    }

    @Override
    public int getType() {
        return GlassesWorldEntry.WORLD_LINE;
    }

    @ScriptCallable(name = "setStart", description = "Set the line start point in parent-local coordinates.")
    public void setStart(@Arg(name = "x") double x, @Arg(name = "y") double y, @Arg(name = "z") double z)
        throws LuaException {
        validateLocalCoordinate(x, "X");
        validateLocalCoordinate(y, "Y");
        validateLocalCoordinate(z, "Z");
        synchronized (surface) {
            applyPosition(x, y, z);
            surface.markDirty();
        }
    }

    @ScriptCallable(name = "setEnd", description = "Set the line end point in parent-local coordinates.")
    public void setEnd(@Arg(name = "x") double x, @Arg(name = "y") double y, @Arg(name = "z") double z)
        throws LuaException {
        validateLocalCoordinate(x, "X");
        validateLocalCoordinate(y, "Y");
        validateLocalCoordinate(z, "Z");
        synchronized (surface) {
            applyLineEnd(x, y, z);
            surface.markDirty();
        }
    }

    void applyState(double x1, double y1, double z1, double x2, double y2, double z2, int newColor,
        double newThickness) {
        synchronized (surface) {
            applyPosition(x1, y1, z1);
            applyLineEnd(x2, y2, z2);
            applyColor(newColor);
            applyThickness(newThickness);
            surface.markDirty();
        }
    }
}
