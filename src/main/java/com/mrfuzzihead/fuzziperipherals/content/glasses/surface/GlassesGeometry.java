package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

/**
 * Pure geometry helpers shared by client drawing and server hit-testing so both agree on anchors and shape bounds.
 */
public final class GlassesGeometry {

    private GlassesGeometry() {}

    /** Horizontal anchor offset for a drawable of {@code width}: 0 left, -width/2 centered, -width right. */
    public static float anchorOffsetX(int anchorX, float width) {
        if (anchorX == 1) {
            return -width / 2.0F;
        }
        if (anchorX == 2) {
            return -width;
        }
        return 0.0F;
    }

    /** Vertical anchor offset for a drawable of {@code height}: 0 top, -height/2 middle, -height bottom. */
    public static float anchorOffsetY(int anchorY, float height) {
        if (anchorY == 1) {
            return -height / 2.0F;
        }
        if (anchorY == 2) {
            return -height;
        }
        return 0.0F;
    }

    /**
     * Bounding box of a flat x/y point list as {@code {left, top, width, height}}. Returns a zero box when the list
     * has no complete point.
     */
    public static float[] pointBounds(float[] points) {
        if (points == null || points.length < 2) {
            return new float[] { 0.0F, 0.0F, 0.0F, 0.0F };
        }
        float minX = Float.MAX_VALUE;
        float minY = Float.MAX_VALUE;
        float maxX = -Float.MAX_VALUE;
        float maxY = -Float.MAX_VALUE;
        for (int i = 0; i + 1 < points.length; i += 2) {
            minX = Math.min(minX, points[i]);
            minY = Math.min(minY, points[i + 1]);
            maxX = Math.max(maxX, points[i]);
            maxY = Math.max(maxY, points[i + 1]);
        }
        return new float[] { minX, minY, maxX - minX, maxY - minY };
    }
}
