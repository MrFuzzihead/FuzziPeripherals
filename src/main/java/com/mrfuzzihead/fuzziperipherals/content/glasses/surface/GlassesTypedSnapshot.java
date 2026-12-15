package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Immutable typed surface snapshot used by W1, extended with world-space objects in W4b. */
public final class GlassesTypedSnapshot {

    public final long terminalId;
    public final GlassesSurfaceType surfaceType;
    public final int revision;
    public final int relativeWidth;
    public final int relativeHeight;
    public final List<GlassesObjectEntry> objects;
    /** World-space entries in wire order; empty for v2/v3 snapshots. */
    public final List<GlassesWorldEntry> worldObjects;

    public GlassesTypedSnapshot(long terminalId, GlassesSurfaceType surfaceType, int revision,
        List<GlassesObjectEntry> objects) {
        this(terminalId, surfaceType, revision, 0, 0, objects, Collections.<GlassesWorldEntry>emptyList());
    }

    public GlassesTypedSnapshot(long terminalId, GlassesSurfaceType surfaceType, int revision,
        List<GlassesObjectEntry> objects, List<GlassesWorldEntry> worldObjects) {
        this(terminalId, surfaceType, revision, 0, 0, objects, worldObjects);
    }

    public GlassesTypedSnapshot(long terminalId, GlassesSurfaceType surfaceType, int revision, int relativeWidth,
        int relativeHeight, List<GlassesObjectEntry> objects) {
        this(
            terminalId,
            surfaceType,
            revision,
            relativeWidth,
            relativeHeight,
            objects,
            Collections.<GlassesWorldEntry>emptyList());
    }

    public GlassesTypedSnapshot(long terminalId, GlassesSurfaceType surfaceType, int revision, int relativeWidth,
        int relativeHeight, List<GlassesObjectEntry> objects, List<GlassesWorldEntry> worldObjects) {
        this.terminalId = terminalId;
        this.surfaceType = surfaceType == null ? GlassesSurfaceType.GLOBAL : surfaceType;
        this.revision = revision;
        this.relativeWidth = relativeWidth;
        this.relativeHeight = relativeHeight;
        this.objects = Collections.unmodifiableList(new ArrayList<>(objects));
        this.worldObjects = worldObjects == null ? Collections.<GlassesWorldEntry>emptyList()
            : Collections.unmodifiableList(new ArrayList<>(worldObjects));
    }

    /** Immutable world entries carried by this snapshot; sufficient for the client renderer to read W4b data. */
    public List<GlassesWorldEntry> getWorldObjects() {
        return worldObjects;
    }

    public boolean hasWorldObjects() {
        return !worldObjects.isEmpty();
    }
}
