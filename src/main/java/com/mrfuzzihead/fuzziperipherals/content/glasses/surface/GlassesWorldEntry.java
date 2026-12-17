package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

/**
 * Immutable, wire/client-facing view of a world-space object. World objects use their own type namespace (19..24) and
 * never share 2D object state or methods.
 */
public final class GlassesWorldEntry {

    public static final int WORLD_ROOT = 19;
    public static final int WORLD_ANCHOR = 20;
    public static final int WORLD_GROUP = 21;
    public static final int WORLD_BOX = 22;
    public static final int WORLD_LINE = 23;
    public static final int WORLD_FRAME = 24;

    public final int type;
    public final int id;
    public final int parentId;
    /** Draw order (z-order) used to sort siblings. */
    public final float order;
    /** Alias for {@link #order}. */
    public final float zOrder;
    public final boolean visible;
    /** Background color as 0xRRGGBB. */
    public final int color;
    /** Frame text color as 0xRRGGBB. */
    public final int color2;
    public final float opacity;
    public final boolean depthTested;
    public final int interpolationTicks;
    /** World dimension for anchors; 0 for every other world object. */
    public final int dimension;
    public final int anchorX;
    public final int anchorY;
    public final int anchorZ;
    /** World position for anchors; local/eye-relative position for every other world object. */
    public final double x;
    public final double y;
    public final double z;
    /** Line endpoint in local coordinates. */
    public final double x2;
    public final double y2;
    public final double z2;
    public final float yaw;
    public final float pitch;
    public final float roll;
    public final float scale;
    /** Box width/height/depth in blocks, or frame width/height in pixels. */
    public final float width;
    public final float height;
    public final float depth;
    /** Line thickness in blocks. */
    public final float thickness;
    public final String textureId;
    public final String text;
    /** Frame billboard mode: 0 fixed, 1 camera billboard. */
    public final int billboardMode;

    public GlassesWorldEntry(int type, int id, int parentId, float order, boolean visible, int color, int color2,
        float opacity, boolean depthTested, int interpolationTicks, int dimension, int anchorX, int anchorY,
        int anchorZ, double x, double y, double z, double x2, double y2, double z2, float yaw, float pitch, float roll,
        float scale, float width, float height, float depth, float thickness, String textureId, String text,
        int billboardMode) {
        this.type = type;
        this.id = id;
        this.parentId = parentId;
        this.order = order;
        this.zOrder = order;
        this.visible = visible;
        this.color = color;
        this.color2 = color2;
        this.opacity = opacity;
        this.depthTested = depthTested;
        this.interpolationTicks = interpolationTicks;
        this.dimension = dimension;
        this.anchorX = anchorX;
        this.anchorY = anchorY;
        this.anchorZ = anchorZ;
        this.x = x;
        this.y = y;
        this.z = z;
        this.x2 = x2;
        this.y2 = y2;
        this.z2 = z2;
        this.yaw = yaw;
        this.pitch = pitch;
        this.roll = roll;
        this.scale = scale;
        this.width = width;
        this.height = height;
        this.depth = depth;
        this.thickness = thickness;
        this.textureId = textureId;
        this.text = text;
        this.billboardMode = billboardMode;
    }

    public boolean isContainer() {
        return type == WORLD_ROOT || type == WORLD_ANCHOR || type == WORLD_GROUP;
    }
}
