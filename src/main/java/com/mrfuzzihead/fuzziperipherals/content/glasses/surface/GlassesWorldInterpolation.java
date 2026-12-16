package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

/**
 * Pure interpolation rules for world-space entries: shortest-angle rotations, linear position/scale/opacity/colour and
 * target-snapped discrete fields.
 */
public final class GlassesWorldInterpolation {

    private GlassesWorldInterpolation() {}

    public static float clamp01(float value) {
        if (Float.isNaN(value)) {
            return 0.0F;
        }
        return Math.max(0.0F, Math.min(1.0F, value));
    }

    /** Normalize an angle in degrees to the half-open range [-180, 180). */
    public static float normalizeAngle(float degrees) {
        if (!Float.isFinite(degrees)) {
            return 0.0F;
        }
        double wrapped = degrees % 360.0D;
        if (wrapped < -180.0D) {
            wrapped += 360.0D;
        } else if (wrapped >= 180.0D) {
            wrapped -= 360.0D;
        }
        return (float) wrapped;
    }

    /** Shortest signed delta from {@code from} to {@code to}, in [-180, 180). */
    public static float shortestAngleDelta(float from, float to) {
        return normalizeAngle(to - from);
    }

    /** Interpolate an angle along the shortest arc; the result is normalized to [-180, 180). */
    public static float lerpAngle(float from, float to, float alpha) {
        float t = clamp01(alpha);
        if (t <= 0.0F) {
            return normalizeAngle(from);
        }
        if (t >= 1.0F) {
            return normalizeAngle(to);
        }
        return normalizeAngle(from + shortestAngleDelta(from, to) * t);
    }

    public static double lerp(double from, double to, float alpha) {
        double t = clamp01(alpha);
        return from + (to - from) * t;
    }

    public static float lerp(float from, float to, float alpha) {
        float t = clamp01(alpha);
        return from + (to - from) * t;
    }

    /** Component-wise RGB interpolation of two {@code 0xRRGGBB} colours. */
    public static int lerpColor(int from, int to, float alpha) {
        float t = clamp01(alpha);
        if (t <= 0.0F) {
            return from & 0xFFFFFF;
        }
        if (t >= 1.0F) {
            return to & 0xFFFFFF;
        }
        int r = lerpChannel((from >> 16) & 0xFF, (to >> 16) & 0xFF, t);
        int g = lerpChannel((from >> 8) & 0xFF, (to >> 8) & 0xFF, t);
        int b = lerpChannel(from & 0xFF, to & 0xFF, t);
        return (r << 16) | (g << 8) | b;
    }

    private static int lerpChannel(int from, int to, float t) {
        int value = Math.round(from + (to - from) * t);
        return Math.max(0, Math.min(255, value));
    }

    /**
     * Interpolate two same-type world entries at {@code alpha}. Position, line endpoint, rotation, scale, opacity and
     * colours interpolate; discrete fields snap to the target entry. A null/type-changed pair snaps to {@code to}.
     */
    public static GlassesWorldEntry interpolate(GlassesWorldEntry from, GlassesWorldEntry to, float alpha) {
        if (to == null) {
            return from;
        }
        if (from == null || from.type != to.type) {
            return to;
        }
        float t = clamp01(alpha);
        if (t <= 0.0F) {
            return from;
        }
        if (t >= 1.0F) {
            return to;
        }
        return new GlassesWorldEntry(
            to.type,
            to.id,
            to.parentId,
            to.order,
            to.visible,
            lerpColor(from.color, to.color, t),
            lerpColor(from.color2, to.color2, t),
            clamp01(lerp(from.opacity, to.opacity, t)),
            to.depthTested,
            to.interpolationTicks,
            to.dimension,
            to.anchorX,
            to.anchorY,
            to.anchorZ,
            lerp(from.x, to.x, t),
            lerp(from.y, to.y, t),
            lerp(from.z, to.z, t),
            lerp(from.x2, to.x2, t),
            lerp(from.y2, to.y2, t),
            lerp(from.z2, to.z2, t),
            lerpAngle(from.yaw, to.yaw, t),
            lerpAngle(from.pitch, to.pitch, t),
            lerpAngle(from.roll, to.roll, t),
            lerp(from.scale, to.scale, t),
            to.width,
            to.height,
            to.depth,
            to.thickness,
            to.textureId,
            to.text,
            to.billboardMode);
    }
}
