package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

/** Immutable, wire/client-facing view of any drawable. */
public final class GlassesObjectEntry {

    public static final int TEXT = 1;
    public static final int BOX = 2;
    public static final int LINE = 3;
    public static final int ITEM_ICON = 4;

    public final int type;
    public final int id;
    public final float z;
    public final boolean visible;
    public final int color;
    public final float opacity;
    public final int anchorX;
    public final int anchorY;
    public final float x;
    public final float y;
    public final float width;
    public final float height;
    public final float x2;
    public final float y2;
    public final String text;
    public final String itemId;
    public final int damage;

    public GlassesObjectEntry(int type, int id, float z, boolean visible, int color, float opacity, int anchorX,
        int anchorY, float x, float y, float width, float height, float x2, float y2, String text, String itemId,
        int damage) {
        this.type = type;
        this.id = id;
        this.z = z;
        this.visible = visible;
        this.color = color;
        this.opacity = opacity;
        this.anchorX = anchorX;
        this.anchorY = anchorY;
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.x2 = x2;
        this.y2 = y2;
        this.text = text;
        this.itemId = itemId;
        this.damage = damage;
    }
}
