package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

/** Immutable, wire/client-facing view of any drawable. */
public final class GlassesObjectEntry {

    public static final int TEXT = 1;
    public static final int BOX = 2;
    public static final int LINE = 3;
    public static final int ITEM_ICON = 4;
    public static final int GRADIENT_BOX = 5;
    public static final int TRIANGLE = 6;
    public static final int GRADIENT_TRIANGLE = 7;
    public static final int QUAD = 8;
    public static final int GRADIENT_QUAD = 9;
    public static final int POLYGON = 10;
    public static final int GRADIENT_POLYGON = 11;
    public static final int LINE_STRIP = 12;
    public static final int GRADIENT_LINE_STRIP = 13;
    public static final int FLUID_ICON = 14;
    public static final int TEXTURE = 15;
    public static final int GROUP = 16;
    public static final int BUTTON = 17;
    public static final int TEXT_FIELD = 18;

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
    public final float rotation;
    public final boolean clickable;
    public final int color2;
    public final float opacity2;
    public final int gradient;
    public final float[] points;
    public final String fluidId;
    public final String textureId;
    public final int parentId;
    public final boolean clip;
    public final boolean disabled;
    public final int maxLength;

    public GlassesObjectEntry(int type, int id, float z, boolean visible, int color, float opacity, int anchorX,
        int anchorY, float x, float y, float width, float height, float x2, float y2, String text, String itemId,
        int damage) {
        this(
            type,
            id,
            z,
            visible,
            color,
            opacity,
            anchorX,
            anchorY,
            x,
            y,
            width,
            height,
            x2,
            y2,
            text,
            itemId,
            damage,
            0,
            true,
            color,
            opacity,
            0,
            null,
            null);
    }

    public GlassesObjectEntry(int type, int id, float z, boolean visible, int color, float opacity, int anchorX,
        int anchorY, float x, float y, float width, float height, float x2, float y2, String text, String itemId,
        int damage, float rotation, boolean clickable, int color2, float opacity2, int gradient, float[] points,
        String fluidId) {
        this(
            type,
            id,
            z,
            visible,
            color,
            opacity,
            anchorX,
            anchorY,
            x,
            y,
            width,
            height,
            x2,
            y2,
            text,
            itemId,
            damage,
            rotation,
            clickable,
            color2,
            opacity2,
            gradient,
            points,
            fluidId,
            null);
    }

    public GlassesObjectEntry(int type, int id, float z, boolean visible, int color, float opacity, int anchorX,
        int anchorY, float x, float y, float width, float height, float x2, float y2, String text, String itemId,
        int damage, float rotation, boolean clickable, int color2, float opacity2, int gradient, float[] points,
        String fluidId, String textureId) {
        this(
            type,
            id,
            z,
            visible,
            color,
            opacity,
            anchorX,
            anchorY,
            x,
            y,
            width,
            height,
            x2,
            y2,
            text,
            itemId,
            damage,
            rotation,
            clickable,
            color2,
            opacity2,
            gradient,
            points,
            fluidId,
            textureId,
            0,
            false);
    }

    public GlassesObjectEntry(int type, int id, float z, boolean visible, int color, float opacity, int anchorX,
        int anchorY, float x, float y, float width, float height, float x2, float y2, String text, String itemId,
        int damage, float rotation, boolean clickable, int color2, float opacity2, int gradient, float[] points,
        String fluidId, String textureId, int parentId, boolean clip) {
        this(
            type,
            id,
            z,
            visible,
            color,
            opacity,
            anchorX,
            anchorY,
            x,
            y,
            width,
            height,
            x2,
            y2,
            text,
            itemId,
            damage,
            rotation,
            clickable,
            color2,
            opacity2,
            gradient,
            points,
            fluidId,
            textureId,
            parentId,
            clip,
            false,
            0);
    }

    public GlassesObjectEntry(int type, int id, float z, boolean visible, int color, float opacity, int anchorX,
        int anchorY, float x, float y, float width, float height, float x2, float y2, String text, String itemId,
        int damage, float rotation, boolean clickable, int color2, float opacity2, int gradient, float[] points,
        String fluidId, String textureId, int parentId, boolean clip, boolean disabled, int maxLength) {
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
        this.rotation = rotation;
        this.clickable = clickable;
        this.color2 = color2;
        this.opacity2 = opacity2;
        this.gradient = gradient;
        this.points = points == null ? null : points.clone();
        this.fluidId = fluidId;
        this.textureId = textureId;
        this.parentId = parentId;
        this.clip = clip;
        this.disabled = disabled;
        this.maxLength = maxLength;
    }
}
