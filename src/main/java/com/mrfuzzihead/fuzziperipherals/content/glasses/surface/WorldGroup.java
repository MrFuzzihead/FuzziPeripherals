package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptObject;

/** A transform-only world group. Children use parent-local coordinates. */
@ScriptObject
public final class WorldGroup extends WorldContainer {

    WorldGroup(GlassesSurface surface, int id, int parentId, double x, double y, double z) {
        super(surface, id, parentId, GlassesWorldEntry.WORLD_GROUP, x, y, z);
    }

    @Override
    public int getType() {
        return GlassesWorldEntry.WORLD_GROUP;
    }

    void applyState(double newX, double newY, double newZ) {
        synchronized (surface) {
            applyPosition(newX, newY, newZ);
            surface.markDirty();
        }
    }
}
