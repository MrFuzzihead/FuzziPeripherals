package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptObject;

import dan200.computercraft.api.lua.LuaException;

/** A world-space box. Position is parent-local; width, height and depth are in blocks. */
@ScriptObject
public final class WorldBox extends GlassesWorldObject {

    WorldBox(GlassesSurface surface, int id, int parentId, double x, double y, double z, double width, double height,
        double depth, int color, double opacity) {
        super(surface, id, parentId, GlassesWorldEntry.WORLD_BOX, x, y, z);
        setInitialWidthHeight(width, height);
        setInitialDepth(depth);
        setInitialColor(color);
        setInitialOpacity(opacity);
    }

    @Override
    public int getType() {
        return GlassesWorldEntry.WORLD_BOX;
    }

    @ScriptCallable(name = "setSize", description = "Set the box width, height and depth in blocks.")
    public void setSize(@Arg(name = "width") double width, @Arg(name = "height") double height,
        @Arg(name = "depth") double depth) throws LuaException {
        validateNonNegativeExtent(width, "Width");
        validateNonNegativeExtent(height, "Height");
        validateNonNegativeExtent(depth, "Depth");
        synchronized (surface) {
            applySize(width, height, depth);
            surface.markDirty();
        }
    }

    void applyState(double newX, double newY, double newZ, double newWidth, double newHeight, double newDepth,
        int newColor, double newOpacity) {
        synchronized (surface) {
            applyPosition(newX, newY, newZ);
            applySize(newWidth, newHeight, newDepth);
            applyColor(newColor);
            applyOpacity(newOpacity);
            surface.markDirty();
        }
    }
}
