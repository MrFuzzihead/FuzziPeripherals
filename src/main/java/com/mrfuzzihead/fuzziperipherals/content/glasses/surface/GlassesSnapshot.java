package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Immutable decoded surface snapshot. */
public final class GlassesSnapshot {

    public final long terminalId;
    public final int revision;
    public final List<GlassesTextEntry> texts;

    public GlassesSnapshot(long terminalId, int revision, List<GlassesTextEntry> texts) {
        this.terminalId = terminalId;
        this.revision = revision;
        this.texts = Collections.unmodifiableList(new ArrayList<>(texts));
    }
}
