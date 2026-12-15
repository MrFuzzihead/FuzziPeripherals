package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

/**
 * Pure coordinate helpers for the W4a.2 relative/virtual canvas.
 *
 * <p>
 * Root-level negative coordinates anchor to the far edge of the virtual canvas; group-local coordinates stay literal
 * offsets. The client renders virtual coordinates through one axis-aligned scale transform, and server-side
 * hit-testing applies the inverse of that same transform before walking the hierarchy.
 * </p>
 */
public final class GlassesCoordinates {

    private GlassesCoordinates() {}

    /** Whether both virtual canvas dimensions are usable. */
    public static boolean hasCanvas(int relativeWidth, int relativeHeight) {
        return relativeWidth > 0 && relativeHeight > 0;
    }

    /** Resolve a root-level X: a negative value anchors to the right edge. {@code -0.0} counts as zero. */
    public static float rootX(float x, int relativeWidth) {
        return relativeWidth > 0 && x < 0.0F ? relativeWidth + x : x;
    }

    /** Resolve a root-level Y: a negative value anchors to the bottom edge. {@code -0.0} counts as zero. */
    public static float rootY(float y, int relativeHeight) {
        return relativeHeight > 0 && y < 0.0F ? relativeHeight + y : y;
    }

    /** Virtual-to-actual X scale; 1 when either dimension is unknown. */
    public static float scaleX(int relativeWidth, int actualWidth) {
        return relativeWidth > 0 && actualWidth > 0 ? actualWidth / (float) relativeWidth : 1.0F;
    }

    /** Virtual-to-actual Y scale; 1 when either dimension is unknown. */
    public static float scaleY(int relativeHeight, int actualHeight) {
        return relativeHeight > 0 && actualHeight > 0 ? actualHeight / (float) relativeHeight : 1.0F;
    }

    /** Convert an actual client X into virtual canvas space. */
    public static float toVirtualX(float actualX, int relativeWidth, int actualWidth) {
        float scale = scaleX(relativeWidth, actualWidth);
        return scale == 1.0F ? actualX : actualX / scale;
    }

    /** Convert an actual client Y into virtual canvas space. */
    public static float toVirtualY(float actualY, int relativeHeight, int actualHeight) {
        float scale = scaleY(relativeHeight, actualHeight);
        return scale == 1.0F ? actualY : actualY / scale;
    }

    /**
     * Apply root-level anchor resolution to a snapshot entry. Line endpoints and shape points are root coordinates
     * too, so they resolve with the same rule. The argument is returned unchanged when nothing moves, and entries of
     * nested objects must not be passed here.
     */
    public static GlassesObjectEntry resolveRootEntry(GlassesObjectEntry entry, int relativeWidth, int relativeHeight) {
        if (entry == null || !hasCanvas(relativeWidth, relativeHeight)) {
            return entry;
        }
        float x = rootX(entry.x, relativeWidth);
        float y = rootY(entry.y, relativeHeight);
        float x2 = entry.x2;
        float y2 = entry.y2;
        if (entry.type == GlassesObjectEntry.LINE) {
            x2 = rootX(x2, relativeWidth);
            y2 = rootY(y2, relativeHeight);
        }
        float[] points = entry.points;
        if (points != null) {
            float[] resolved = points.clone();
            boolean changed = false;
            for (int i = 0; i + 1 < resolved.length; i += 2) {
                float pointX = rootX(resolved[i], relativeWidth);
                float pointY = rootY(resolved[i + 1], relativeHeight);
                changed |= pointX != resolved[i] || pointY != resolved[i + 1];
                resolved[i] = pointX;
                resolved[i + 1] = pointY;
            }
            points = changed ? resolved : points;
        }
        if (x == entry.x && y == entry.y && x2 == entry.x2 && y2 == entry.y2 && points == entry.points) {
            return entry;
        }
        return new GlassesObjectEntry(
            entry.type,
            entry.id,
            entry.z,
            entry.visible,
            entry.color,
            entry.opacity,
            entry.anchorX,
            entry.anchorY,
            x,
            y,
            entry.width,
            entry.height,
            x2,
            y2,
            entry.text,
            entry.itemId,
            entry.damage,
            entry.rotation,
            entry.clickable,
            entry.color2,
            entry.opacity2,
            entry.gradient,
            points,
            entry.fluidId,
            entry.textureId,
            entry.parentId,
            entry.clip,
            entry.disabled,
            entry.maxLength);
    }
}
