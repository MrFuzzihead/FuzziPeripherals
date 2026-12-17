package com.mrfuzzihead.fuzziperipherals.content.glasses;

import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurfaceType;

/** Immutable value identifying one focused or active widget on a terminal surface. */
public final class GlassesWidgetFocus {

    private final long terminalId;
    private final GlassesSurfaceType surfaceType;
    private final int widgetId;

    public GlassesWidgetFocus(long terminalId, GlassesSurfaceType surfaceType, int widgetId) {
        if (terminalId <= 0L) {
            throw new IllegalArgumentException("Widget focus needs a positive terminal id");
        }
        if (widgetId <= 0) {
            throw new IllegalArgumentException("Widget focus needs a positive widget id");
        }
        this.terminalId = terminalId;
        this.surfaceType = surfaceType == null ? GlassesSurfaceType.GLOBAL : surfaceType;
        this.widgetId = widgetId;
    }

    public long getTerminalId() {
        return terminalId;
    }

    public GlassesSurfaceType getSurfaceType() {
        return surfaceType;
    }

    public int getWidgetId() {
        return widgetId;
    }

    public boolean matches(long terminalId, GlassesSurfaceType surfaceType, int widgetId) {
        return this.terminalId == terminalId
            && this.surfaceType == (surfaceType == null ? GlassesSurfaceType.GLOBAL : surfaceType)
            && this.widgetId == widgetId;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof GlassesWidgetFocus)) {
            return false;
        }
        GlassesWidgetFocus focus = (GlassesWidgetFocus) other;
        return terminalId == focus.terminalId && widgetId == focus.widgetId && surfaceType == focus.surfaceType;
    }

    @Override
    public int hashCode() {
        int result = Long.hashCode(terminalId);
        result = 31 * result + surfaceType.hashCode();
        result = 31 * result + widgetId;
        return result;
    }

    @Override
    public String toString() {
        return "GlassesWidgetFocus{terminal=" + terminalId + ",surface=" + surfaceType + ",widget=" + widgetId + '}';
    }
}
