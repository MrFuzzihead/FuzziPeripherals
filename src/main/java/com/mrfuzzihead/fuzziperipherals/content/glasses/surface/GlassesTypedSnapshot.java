package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Immutable typed surface snapshot used by W1. */
public final class GlassesTypedSnapshot {

    public final long terminalId;
    public final GlassesSurfaceType surfaceType;
    public final int revision;
    public final List<GlassesObjectEntry> objects;

    public GlassesTypedSnapshot(long terminalId, GlassesSurfaceType surfaceType, int revision,
        List<GlassesObjectEntry> objects) {
        this.terminalId = terminalId;
        this.surfaceType = surfaceType == null ? GlassesSurfaceType.GLOBAL : surfaceType;
        this.revision = revision;
        this.objects = Collections.unmodifiableList(new ArrayList<>(objects));
    }
}
