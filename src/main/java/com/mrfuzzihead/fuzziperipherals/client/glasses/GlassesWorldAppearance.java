package com.mrfuzzihead.fuzziperipherals.client.glasses;

import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesWorldEntry;

/** Pure appearance and batching helpers for the world-space renderer. */
public final class GlassesWorldAppearance {

    public static final float MIN_LINE_WIDTH = 1.0F;
    public static final float MAX_LINE_WIDTH = 10.0F;
    public static final int FALLBACK_TEXTURE_COLOR = 0xFF00FF;

    public enum Batch {
        OPAQUE,
        TRANSLUCENT,
        DEPTH_DISABLED
    }

    private GlassesWorldAppearance() {}

    public static float clamp01(float value) {
        if (Float.isNaN(value)) {
            return 0.0F;
        }
        return Math.max(0.0F, Math.min(1.0F, value));
    }

    /** Compose inherited group opacity, local opacity and range/fade alpha. */
    public static float composedOpacity(float localOpacity, float inheritedOpacity, float fadeAlpha) {
        return clamp01(clamp01(localOpacity) * clamp01(inheritedOpacity) * clamp01(fadeAlpha));
    }

    public static int argb(int rgb, float opacity) {
        int alpha = Math.round(clamp01(opacity) * 255.0F);
        return (alpha << 24) | (rgb & 0xFFFFFF);
    }

    /** Multiply an {@code 0xRRGGBB} colour's channels by a brightness factor. */
    public static int shade(int rgb, float factor) {
        float clamped = Math.max(0.0F, Math.min(1.0F, factor));
        int r = Math.round(((rgb >> 16) & 0xFF) * clamped);
        int g = Math.round(((rgb >> 8) & 0xFF) * clamped);
        int b = Math.round((rgb & 0xFF) * clamped);
        return (Math.min(255, r) << 16) | (Math.min(255, g) << 8) | Math.min(255, b);
    }

    /** Choose the render pass for a drawable given its effective opacity. */
    public static Batch batchFor(GlassesWorldEntry entry, float effectiveOpacity) {
        if (entry == null) {
            return Batch.OPAQUE;
        }
        if (!entry.depthTested) {
            return Batch.DEPTH_DISABLED;
        }
        return clamp01(effectiveOpacity) < 1.0F ? Batch.TRANSLUCENT : Batch.OPAQUE;
    }

    /** Clamp a line's physical thickness into a safe OpenGL line width. */
    public static float lineWidth(float thickness, float scale) {
        if (!Float.isFinite(thickness) || !Float.isFinite(scale)) {
            return MIN_LINE_WIDTH;
        }
        float pixels = thickness * scale * 8.0F;
        if (pixels <= MIN_LINE_WIDTH) {
            return MIN_LINE_WIDTH;
        }
        return Math.min(MAX_LINE_WIDTH, pixels);
    }

    public static int frameBackdropColor(GlassesWorldEntry frame, float opacity) {
        if (frame == null) {
            return 0;
        }
        return argb(frame.color, opacity);
    }

    public static int frameFallbackColor(GlassesWorldEntry frame, float opacity) {
        if (frame == null) {
            return 0;
        }
        return argb(FALLBACK_TEXTURE_COLOR, opacity);
    }

    public static int frameTextureTint(GlassesWorldEntry frame, float opacity) {
        if (frame == null) {
            return 0;
        }
        return argb(0xFFFFFF, opacity);
    }

    public static int frameTextColor(GlassesWorldEntry frame, float opacity) {
        if (frame == null) {
            return 0;
        }
        return argb(frame.color2, opacity);
    }

    /** Per-face brightness for the six box faces in renderer face order. */
    public static float boxFaceShade(int faceIndex) {
        switch (faceIndex) {
            case 0:
                return 0.5F; // -Y bottom
            case 1:
                return 1.0F; // +Y top
            case 2:
                return 0.7F; // -Z
            case 3:
                return 0.85F; // +Z
            case 4:
                return 0.65F; // -X
            case 5:
                return 0.8F; // +X
            default:
                return 0.75F;
        }
    }
}
