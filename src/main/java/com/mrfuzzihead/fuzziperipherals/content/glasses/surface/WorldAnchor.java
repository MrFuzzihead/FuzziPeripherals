package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptObject;

import dan200.computercraft.api.lua.LuaException;

/** An absolute world anchor bound to a dimension. Child coordinates are local to the anchor. */
@ScriptObject
public final class WorldAnchor extends WorldContainer {

    WorldAnchor(GlassesSurface surface, int id, double x, double y, double z, int dimension, int color) {
        super(surface, id, 0, GlassesWorldEntry.WORLD_ANCHOR, x, y, z);
        setInitialDimension(dimension);
        setInitialColor(color);
    }

    @Override
    public int getType() {
        return GlassesWorldEntry.WORLD_ANCHOR;
    }

    @ScriptCallable(name = "setDimension", description = "Set the world dimension for this anchor.")
    public void setDimension(@Arg(name = "dimension", description = "Dimension -128..127") int value)
        throws LuaException {
        validateDimension(value);
        synchronized (surface) {
            applyDimension(value);
            surface.markDirty();
        }
    }

    void applyState(double newX, double newY, double newZ, int newDimension, int newColor) {
        synchronized (surface) {
            applyPosition(newX, newY, newZ);
            applyDimension(newDimension);
            applyColor(newColor);
            surface.markDirty();
        }
    }
}
