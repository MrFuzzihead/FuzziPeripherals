package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptObject;

/** A wearer-relative world root. Child coordinates are eye-relative local offsets. */
@ScriptObject
public final class WorldRoot extends WorldContainer {

    WorldRoot(GlassesSurface surface, int id, double x, double y, double z, int color) {
        super(surface, id, 0, GlassesWorldEntry.WORLD_ROOT, x, y, z);
        setInitialColor(color);
    }

    @Override
    public int getType() {
        return GlassesWorldEntry.WORLD_ROOT;
    }

    void applyState(double newX, double newY, double newZ, int newColor) {
        synchronized (surface) {
            applyPosition(newX, newY, newZ);
            applyColor(newColor);
            surface.markDirty();
        }
    }
}
