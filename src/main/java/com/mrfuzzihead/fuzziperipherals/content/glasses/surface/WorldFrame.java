package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptObject;

import dan200.computercraft.api.lua.LuaException;

/** A world-space frame with pixel width/height, scale, optional texture, text and billboard mode. */
@ScriptObject
public final class WorldFrame extends GlassesWorldObject {

    WorldFrame(GlassesSurface surface, int id, int parentId, double x, double y, double z, double widthPx,
        double heightPx, double scale, int color, double opacity) {
        super(surface, id, parentId, GlassesWorldEntry.WORLD_FRAME, x, y, z);
        setInitialWidthHeight(widthPx, heightPx);
        setInitialScale(scale);
        setInitialColor(color);
        setInitialOpacity(opacity);
        setInitialText("");
        setInitialColor2(0xFFFFFF);
        setInitialBillboardMode(0);
    }

    @Override
    public int getType() {
        return GlassesWorldEntry.WORLD_FRAME;
    }

    @ScriptCallable(name = "setSize", description = "Set the frame width and height in pixels.")
    public void setSize(@Arg(name = "width") double widthPx, @Arg(name = "height") double heightPx)
        throws LuaException {
        validateFrameSize(widthPx, heightPx);
        synchronized (surface) {
            applySize(widthPx, heightPx, 0.0D);
            surface.markDirty();
        }
    }

    void applyState(double newX, double newY, double newZ, double widthPx, double heightPx, double newScale,
        int newColor, double newOpacity) {
        synchronized (surface) {
            applyPosition(newX, newY, newZ);
            applySize(widthPx, heightPx, 0.0D);
            applyScale(newScale);
            applyColor(newColor);
            applyOpacity(newOpacity);
            surface.markDirty();
        }
    }
}
