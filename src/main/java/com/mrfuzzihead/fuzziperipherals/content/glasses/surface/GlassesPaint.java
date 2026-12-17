package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

/** Pure colour/opacity composition shared by every drawable family so inherited group opacity applies uniformly. */
public final class GlassesPaint {

    private GlassesPaint() {}

    /** Effective opacity of a drawable: its own opacity multiplied by the inherited group opacity, clamped. */
    public static float opacity(float localOpacity, float inheritedOpacity) {
        float composed = clamp(localOpacity) * clamp(inheritedOpacity);
        return clamp(composed);
    }

    /** Effective opacity of an entry under an inherited group opacity. */
    public static float opacity(GlassesObjectEntry entry, float inheritedOpacity) {
        return entry == null ? 0.0F : opacity(entry.opacity, inheritedOpacity);
    }

    /** Pack an {@code 0xRRGGBB} colour and a 0..1 opacity into ARGB. */
    public static int argb(int rgb, float opacity) {
        int alpha = Math.round(clamp(opacity) * 255.0F);
        return (alpha << 24) | (rgb & 0xFFFFFF);
    }

    private static float clamp(float value) {
        if (Float.isNaN(value)) {
            return 0.0F;
        }
        return Math.max(0.0F, Math.min(1.0F, value));
    }
}
