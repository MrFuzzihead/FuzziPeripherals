package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

/** Pure world-space interpolation rules: shortest angles, linear scalars/colours and discrete field snapping. */
class GlassesWorldInterpolationTest {

    @Test
    void shortestAnglesWrapAndNormalize() {
        assertEquals(20.0F, GlassesWorldInterpolation.shortestAngleDelta(350.0F, 10.0F), 0.0001F);
        assertEquals(-20.0F, GlassesWorldInterpolation.shortestAngleDelta(10.0F, 350.0F), 0.0001F);
        assertEquals(0.0F, GlassesWorldInterpolation.lerpAngle(350.0F, 10.0F, 0.5F), 0.0001F);
        assertEquals(0.0F, GlassesWorldInterpolation.lerpAngle(10.0F, 350.0F, 0.5F), 0.0001F);
        assertEquals(10.0F, GlassesWorldInterpolation.lerpAngle(350.0F, 10.0F, 1.0F), 0.0001F);
        assertEquals(-10.0F, GlassesWorldInterpolation.lerpAngle(350.0F, 10.0F, 0.0F), 0.0001F);
        assertEquals(-170.0F, GlassesWorldInterpolation.normalizeAngle(190.0F), 0.0001F);
        assertEquals(180.0F, -GlassesWorldInterpolation.normalizeAngle(-180.0F), 0.0001F);
        assertEquals(0.0F, GlassesWorldInterpolation.normalizeAngle(Float.NaN), 0.0001F);
    }

    @Test
    void interpolatesPoseColorOpacityAndSnapsDiscreteFields() {
        GlassesWorldEntry from = entry(
            GlassesWorldEntry.WORLD_BOX,
            1,
            0,
            1.0F,
            true,
            0xFF0000,
            0x00FF00,
            0.2F,
            true,
            4,
            0,
            0.0D,
            0.0D,
            0.0D,
            0.0D,
            0.0D,
            0.0D,
            350.0F,
            0.0F,
            0.0F,
            1.0F,
            2.0F,
            3.0F,
            4.0F,
            0.1F,
            null,
            "from",
            0);
        GlassesWorldEntry to = entry(
            GlassesWorldEntry.WORLD_BOX,
            1,
            0,
            9.0F,
            false,
            0x0000FF,
            0xFFFFFF,
            1.0F,
            false,
            12,
            2,
            10.0D,
            20.0D,
            -5.0D,
            4.0D,
            -6.0D,
            8.0D,
            10.0F,
            30.0F,
            90.0F,
            3.0F,
            20.0F,
            30.0F,
            40.0F,
            0.5F,
            "fuzziperipherals:textures/gui/w3a_test.png",
            "to",
            1);

        GlassesWorldEntry mid = GlassesWorldInterpolation.interpolate(from, to, 0.5F);
        assertEquals(5.0D, mid.x, 0.000001D);
        assertEquals(10.0D, mid.y, 0.000001D);
        assertEquals(-2.5D, mid.z, 0.000001D);
        assertEquals(2.0D, mid.x2, 0.000001D);
        assertEquals(-3.0D, mid.y2, 0.000001D);
        assertEquals(4.0D, mid.z2, 0.000001D);
        assertEquals(0.0F, mid.yaw, 0.0001F);
        assertEquals(15.0F, mid.pitch, 0.0001F);
        assertEquals(45.0F, mid.roll, 0.0001F);
        assertEquals(2.0F, mid.scale, 0.0001F);
        assertEquals(0.6F, mid.opacity, 0.0001F);
        assertEquals(0x800080, mid.color);
        assertEquals(0x80FF80, mid.color2);
        // Discrete fields snap to the target entry.
        assertEquals(9.0F, mid.order, 0.0001F);
        assertEquals(false, mid.visible);
        assertEquals(false, mid.depthTested);
        assertEquals(12, mid.interpolationTicks);
        assertEquals(2, mid.dimension);
        assertEquals(20.0F, mid.width, 0.0001F);
        assertEquals(30.0F, mid.height, 0.0001F);
        assertEquals(40.0F, mid.depth, 0.0001F);
        assertEquals(0.5F, mid.thickness, 0.0001F);
        assertEquals("fuzziperipherals:textures/gui/w3a_test.png", mid.textureId);
        assertEquals("to", mid.text);
        assertEquals(1, mid.billboardMode);
    }

    @Test
    void nullMismatchedAndEndpointCasesSnap() {
        GlassesWorldEntry box = box(1, 1.0D, 0.0D, 0.0D);
        GlassesWorldEntry line = new GlassesWorldEntry(
            GlassesWorldEntry.WORLD_LINE,
            2,
            0,
            0.0F,
            true,
            0xFFFFFF,
            0xFFFFFF,
            1.0F,
            true,
            2,
            0,
            0,
            0,
            0,
            2.0D,
            0.0D,
            0.0D,
            0.0D,
            0.0D,
            0.0D,
            0.0F,
            0.0F,
            0.0F,
            1.0F,
            0.0F,
            0.0F,
            0.0F,
            0.1F,
            null,
            null,
            0);
        assertSame(box, GlassesWorldInterpolation.interpolate(null, box, 0.5F));
        assertSame(line, GlassesWorldInterpolation.interpolate(box, line, 0.5F));
        assertSame(box, GlassesWorldInterpolation.interpolate(box, null, 0.5F));
        assertSame(line, GlassesWorldInterpolation.interpolate(box, line, 1.0F));
    }

    @Test
    void colorAndOpacityClampSafely() {
        assertEquals(0x000000, GlassesWorldInterpolation.lerpColor(0x000000, 0xFFFFFF, -1.0F));
        assertEquals(0xFFFFFF, GlassesWorldInterpolation.lerpColor(0x000000, 0xFFFFFF, 2.0F));
        assertEquals(0x808080, GlassesWorldInterpolation.lerpColor(0x000000, 0xFFFFFF, 0.5F));
        assertEquals(0.0F, GlassesWorldInterpolation.clamp01(Float.NaN), 0.0001F);
        assertEquals(1.0F, GlassesWorldInterpolation.clamp01(5.0F), 0.0001F);
        assertEquals(0.0F, GlassesWorldInterpolation.clamp01(-5.0F), 0.0001F);
    }

    @Test
    void endpointIdentityClampingAndTargetIdentityAreStable() {
        GlassesWorldEntry from = entry(
            GlassesWorldEntry.WORLD_BOX,
            1,
            0,
            0.0F,
            true,
            0xFF0000,
            0x00FF00,
            1.0F,
            true,
            2,
            0,
            0.0D,
            0.0D,
            0.0D,
            0.0D,
            0.0D,
            0.0D,
            0.0F,
            0.0F,
            0.0F,
            1.0F,
            1.0F,
            1.0F,
            1.0F,
            0.1F,
            null,
            "from",
            0);
        GlassesWorldEntry to = entry(
            GlassesWorldEntry.WORLD_BOX,
            2,
            9,
            0.0F,
            true,
            0x0000FF,
            0x00FF00,
            1.0F,
            true,
            2,
            0,
            10.0D,
            0.0D,
            0.0D,
            0.0D,
            0.0D,
            0.0D,
            0.0F,
            0.0F,
            0.0F,
            1.0F,
            1.0F,
            1.0F,
            1.0F,
            0.1F,
            null,
            "to",
            0);
        assertSame(from, GlassesWorldInterpolation.interpolate(from, to, 0.0F));
        assertSame(from, GlassesWorldInterpolation.interpolate(from, to, -3.0F));
        assertSame(from, GlassesWorldInterpolation.interpolate(from, to, Float.NaN));
        assertSame(to, GlassesWorldInterpolation.interpolate(from, to, 1.0F));
        assertSame(to, GlassesWorldInterpolation.interpolate(from, to, 4.0F));
        GlassesWorldEntry mid = GlassesWorldInterpolation.interpolate(from, to, 0.5F);
        assertEquals(2, mid.id);
        assertEquals(9, mid.parentId);
        assertEquals(GlassesWorldEntry.WORLD_BOX, mid.type);
        assertEquals(5.0D, mid.x, 0.000001D);
        assertEquals(0x800080, mid.color);
        assertEquals(0xFFFFFF, GlassesWorldInterpolation.lerpColor(-1, 0, 0.0F));
        assertEquals(0xFFFFFF, GlassesWorldInterpolation.lerpColor(-1, 0, -1.0F));
        assertEquals(0x00FF00, GlassesWorldInterpolation.lerpColor(0, 0x00FF00, 1.5F));
        assertEquals(5.0D, GlassesWorldInterpolation.lerp(5.0D, 10.0D, -1.0F), 0.0D);
        assertEquals(10.0D, GlassesWorldInterpolation.lerp(5.0D, 10.0D, 2.0F), 0.0D);
        assertEquals(5.0F, GlassesWorldInterpolation.lerp(5.0F, 10.0F, Float.NaN), 0.0F);

        GlassesWorldEntry opaque = entry(
            GlassesWorldEntry.WORLD_BOX,
            1,
            0,
            0.0F,
            true,
            0,
            0,
            2.0F,
            true,
            2,
            0,
            0,
            0,
            0,
            0,
            0,
            0,
            0,
            0,
            0,
            1,
            1,
            1,
            1,
            0,
            null,
            null,
            0);
        GlassesWorldEntry negative = entry(
            GlassesWorldEntry.WORLD_BOX,
            1,
            0,
            0.0F,
            true,
            0,
            0,
            -1.0F,
            true,
            2,
            0,
            0,
            0,
            0,
            0,
            0,
            0,
            0,
            0,
            0,
            1,
            1,
            1,
            1,
            0,
            null,
            null,
            0);
        assertEquals(0.5F, GlassesWorldInterpolation.interpolate(opaque, negative, 0.5F).opacity, 0.0001F);
        assertEquals(1.0F, GlassesWorldInterpolation.interpolate(opaque, opaque, 0.5F).opacity, 0.0001F);
        assertEquals(0.0F, GlassesWorldInterpolation.interpolate(negative, negative, 0.5F).opacity, 0.0001F);
    }

    @Test
    void rotationWrapsAllAxesAndColorRoundingMatchesChannels() {
        GlassesWorldEntry from = entry(
            GlassesWorldEntry.WORLD_BOX,
            1,
            0,
            0.0F,
            true,
            0x000000,
            0x000000,
            1.0F,
            true,
            2,
            0,
            0,
            0,
            0,
            0,
            0,
            0,
            350.0F,
            350.0F,
            -170.0F,
            1.0F,
            1,
            1,
            1,
            0,
            null,
            null,
            0);
        GlassesWorldEntry to = entry(
            GlassesWorldEntry.WORLD_BOX,
            1,
            0,
            0.0F,
            true,
            0x010203,
            0x000000,
            1.0F,
            true,
            2,
            0,
            0,
            0,
            0,
            0,
            0,
            0,
            10.0F,
            10.0F,
            170.0F,
            1.0F,
            1,
            1,
            1,
            0,
            null,
            null,
            0);
        GlassesWorldEntry mid = GlassesWorldInterpolation.interpolate(from, to, 0.5F);
        assertEquals(0.0F, mid.yaw, 0.0001F);
        assertEquals(0.0F, mid.pitch, 0.0001F);
        assertEquals(-180.0F, mid.roll, 0.0001F);
        assertEquals(0x010102, mid.color);
        assertEquals(-180.0F, GlassesWorldInterpolation.normalizeAngle(540.0F), 0.0001F);
        assertEquals(-180.0F, GlassesWorldInterpolation.normalizeAngle(-540.0F), 0.0001F);
        assertEquals(0.0F, GlassesWorldInterpolation.normalizeAngle(Float.POSITIVE_INFINITY), 0.0F);
        assertEquals(0.0F, GlassesWorldInterpolation.normalizeAngle(Float.NEGATIVE_INFINITY), 0.0F);
    }

    private static GlassesWorldEntry box(int id, double x, double y, double z) {
        return new GlassesWorldEntry(
            GlassesWorldEntry.WORLD_BOX,
            id,
            0,
            0.0F,
            true,
            0xFFFFFF,
            0xFFFFFF,
            1.0F,
            true,
            2,
            0,
            0,
            0,
            0,
            x,
            y,
            z,
            0.0D,
            0.0D,
            0.0D,
            0.0F,
            0.0F,
            0.0F,
            1.0F,
            1.0F,
            1.0F,
            1.0F,
            0.0F,
            null,
            null,
            0);
    }

    private static GlassesWorldEntry entry(int type, int id, int parentId, float order, boolean visible, int color,
        int color2, float opacity, boolean depthTested, int interpolationTicks, int dimension, double x, double y,
        double z, double x2, double y2, double z2, float yaw, float pitch, float roll, float scale, float width,
        float height, float depth, float thickness, String textureId, String text, int billboardMode) {
        return new GlassesWorldEntry(
            type,
            id,
            parentId,
            order,
            visible,
            color,
            color2,
            opacity,
            depthTested,
            interpolationTicks,
            dimension,
            0,
            0,
            0,
            x,
            y,
            z,
            x2,
            y2,
            z2,
            yaw,
            pitch,
            roll,
            scale,
            width,
            height,
            depth,
            thickness,
            textureId,
            text,
            billboardMode);
    }
}
