package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

/** Immutable client-facing text entry. */
public final class GlassesTextEntry {

    public final int id;
    public final float x;
    public final float y;
    public final int color;
    public final boolean visible;
    public final String text;

    public GlassesTextEntry(int id, float x, float y, int color, boolean visible, String text) {
        this.id = id;
        this.x = x;
        this.y = y;
        this.color = color;
        this.visible = visible;
        this.text = text;
    }
}
