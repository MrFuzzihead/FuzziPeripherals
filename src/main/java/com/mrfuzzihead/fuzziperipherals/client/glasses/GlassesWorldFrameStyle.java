package com.mrfuzzihead.fuzziperipherals.client.glasses;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.mrfuzzihead.fuzziperipherals.client.glasses.GlassesUiTheme.Region;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesWorldEntry;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesWorldGeometry.Vec3;

/**
 * Pure decorative overlay layout for world-space frames. Parts describe frame-pixel rectangles in top-down
 * coordinates; the renderer maps them through the frame's world corners and the shared glasses UI atlas.
 */
public final class GlassesWorldFrameStyle {

    public static final float SLICE_MARGIN = GlassesUiTheme.SLICE_MARGIN;
    public static final float HEADER_MAX_HEIGHT = 12.0F;
    public static final float HEADER_MIN_WIDTH = 8.0F;
    public static final float HEADER_MIN_HEIGHT = 12.0F;
    public static final float TEXT_BACKING_MAX_HEIGHT = 12.0F;
    public static final float TEXT_BACKING_PADDING_X = 8.0F;
    public static final float TEXT_BACKING_MARGIN = 4.0F;

    public enum Source {
        ATLAS,
        SOLID
    }

    /** One decorative layer in frame-pixel coordinates. Top-down: top is 0 at the frame's top edge. */
    public static final class Part {

        public final Source source;
        public final Region region;
        public final int argb;
        /** Alias for {@link #argb}. */
        public final int color;
        public final float left;
        public final float top;
        public final float right;
        public final float bottom;

        private Part(Source source, Region region, int argb, float left, float top, float right, float bottom) {
            this.source = source == null ? Source.SOLID : source;
            this.region = region;
            this.argb = argb;
            this.color = argb;
            this.left = left;
            this.top = top;
            this.right = right;
            this.bottom = bottom;
        }

        public float width() {
            return right - left;
        }

        public float height() {
            return bottom - top;
        }
    }

    private GlassesWorldFrameStyle() {}

    /**
     * Build ordered decorative parts for one WORLD_FRAME. Returns an empty list when the atlas is unavailable, the
     * entry is null, dimensions are non-positive/non-finite, or effective opacity is zero so the renderer keeps the
     * exact legacy drawing path.
     */
    public static List<Part> build(GlassesWorldEntry entry, float opacity, int textWidthPx, boolean textured,
        boolean atlasAvailable) {
        if (!atlasAvailable || entry == null) {
            return Collections.emptyList();
        }
        float width = entry.width;
        float height = entry.height;
        if (!Float.isFinite(width) || !Float.isFinite(height) || width <= 0.0F || height <= 0.0F) {
            return Collections.emptyList();
        }
        float effectiveOpacity = GlassesWorldAppearance.clamp01(opacity);
        if (effectiveOpacity <= 0.0F) {
            return Collections.emptyList();
        }
        List<Part> parts = new ArrayList<>(4);
        if (!textured) {
            addPart(
                parts,
                Region.FRAME_PANEL,
                GlassesWorldAppearance.framePanelTint(entry, effectiveOpacity),
                0.0F,
                0.0F,
                width,
                height,
                width,
                height);
            if (width >= HEADER_MIN_WIDTH && height >= HEADER_MIN_HEIGHT) {
                float headerBottom = Math.min(HEADER_MAX_HEIGHT, height - SLICE_MARGIN);
                addPart(
                    parts,
                    Region.FRAME_HEADER,
                    GlassesWorldAppearance.frameHeaderColor(entry, effectiveOpacity),
                    0.0F,
                    0.0F,
                    width,
                    headerBottom,
                    width,
                    height);
            }
        }
        addPart(
            parts,
            Region.FRAME_BORDER,
            GlassesWorldAppearance.frameBorderTint(entry, effectiveOpacity),
            0.0F,
            0.0F,
            width,
            height,
            width,
            height);
        if (textWidthPx > 0) {
            float availableWidth = width - TEXT_BACKING_MARGIN;
            float availableHeight = height - TEXT_BACKING_MARGIN;
            if (availableWidth > 0.0F && availableHeight > 0.0F) {
                float backingWidth = Math.min(availableWidth, textWidthPx + TEXT_BACKING_PADDING_X);
                float backingHeight = Math.min(availableHeight, TEXT_BACKING_MAX_HEIGHT);
                if (backingWidth > 0.0F && backingHeight > 0.0F) {
                    float left = (width - backingWidth) * 0.5F;
                    float top = (height - backingHeight) * 0.5F;
                    addPart(
                        parts,
                        Region.FRAME_TEXT_BACKING,
                        GlassesWorldAppearance.frameTextBackingColor(entry, effectiveOpacity),
                        left,
                        top,
                        left + backingWidth,
                        top + backingHeight,
                        width,
                        height);
                }
            }
        }
        return parts;
    }

    private static void addPart(List<Part> parts, Region region, int argb, float left, float top, float right,
        float bottom, float frameWidth, float frameHeight) {
        if (region == null || !Float.isFinite(left)
            || !Float.isFinite(top)
            || !Float.isFinite(right)
            || !Float.isFinite(bottom)) {
            return;
        }
        float clampedLeft = clamp(left, 0.0F, frameWidth);
        float clampedTop = clamp(top, 0.0F, frameHeight);
        float clampedRight = clamp(right, 0.0F, frameWidth);
        float clampedBottom = clamp(bottom, 0.0F, frameHeight);
        if (!(clampedRight > clampedLeft) || !(clampedBottom > clampedTop)) {
            return;
        }
        parts.add(new Part(Source.ATLAS, region, argb, clampedLeft, clampedTop, clampedRight, clampedBottom));
    }

    private static float clamp(float value, float min, float max) {
        if (value < min) {
            return min;
        }
        if (value > max) {
            return max;
        }
        return value;
    }

    /**
     * Map a top-down frame pixel into world space from the frame's BL, BR, TR, TL corners. The interpolation preserves
     * anchors, billboard orientation and parent scale already baked into {@code geometry}.
     */
    public static Vec3 mapFramePoint(Vec3[] geometry, double widthPx, double heightPx, double x, double topDownY) {
        if (geometry == null || geometry.length < 4
            || geometry[0] == null
            || geometry[1] == null
            || geometry[2] == null
            || geometry[3] == null) {
            return new Vec3(0.0D, 0.0D, 0.0D);
        }
        if (!Double.isFinite(widthPx) || !Double.isFinite(heightPx) || widthPx <= 0.0D || heightPx <= 0.0D) {
            return new Vec3(0.0D, 0.0D, 0.0D);
        }
        Vec3 bottomLeft = geometry[0];
        Vec3 bottomRight = geometry[1];
        Vec3 topLeft = geometry[3];
        double u = x / widthPx;
        double v = (heightPx - topDownY) / heightPx;
        return bottomLeft.add(
            bottomRight.subtract(bottomLeft)
                .multiply(u))
            .add(
                topLeft.subtract(bottomLeft)
                    .multiply(v));
    }
}
