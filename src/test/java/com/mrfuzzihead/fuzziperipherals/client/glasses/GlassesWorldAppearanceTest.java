package com.mrfuzzihead.fuzziperipherals.client.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.client.glasses.GlassesWorldAppearance.Batch;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesWorldEntry;

/** Pure renderer appearance/batch/order helper tests. */
class GlassesWorldAppearanceTest {

    @Test
    void batchSelectionClassifiesDepthAndOpacity() {
        assertEquals(Batch.OPAQUE, GlassesWorldAppearance.batchFor(entry(true, 1.0F), 1.0F));
        assertEquals(Batch.TRANSLUCENT, GlassesWorldAppearance.batchFor(entry(true, 0.5F), 0.5F));
        assertEquals(Batch.OPAQUE, GlassesWorldAppearance.batchFor(null, 1.0F));
        GlassesWorldEntry noDepthTest = entry(false, 1.0F);
        assertEquals(Batch.DEPTH_DISABLED, GlassesWorldAppearance.batchFor(noDepthTest, 0.25F));
    }

    @Test
    void opacityColorAndShadeHelpersClamp() {
        assertEquals(0.25F, GlassesWorldAppearance.composedOpacity(0.5F, 0.5F, 1.0F), 0.0001F);
        assertEquals(0.125F, GlassesWorldAppearance.composedOpacity(0.5F, 0.5F, 0.5F), 0.0001F);
        assertEquals(0.0F, GlassesWorldAppearance.composedOpacity(Float.NaN, 1.0F, 1.0F), 0.0001F);
        assertEquals(0x80FF0000, GlassesWorldAppearance.argb(0xFF0000, 0.5F));
        assertEquals(0x808080, GlassesWorldAppearance.shade(0xFFFFFF, 0.5F));
        assertEquals(0x000000, GlassesWorldAppearance.shade(0xFFFFFF, -1.0F));
        assertEquals(0xFFFFFF, GlassesWorldAppearance.shade(0xFFFFFF, 5.0F));
    }

    @Test
    void lineWidthIsClampedAndFaceShadesAreOrdered() {
        assertEquals(GlassesWorldAppearance.MIN_LINE_WIDTH, GlassesWorldAppearance.lineWidth(0.0F, 1.0F), 0.0F);
        assertEquals(GlassesWorldAppearance.MIN_LINE_WIDTH, GlassesWorldAppearance.lineWidth(0.001F, 1.0F), 0.0F);
        assertEquals(GlassesWorldAppearance.MAX_LINE_WIDTH, GlassesWorldAppearance.lineWidth(100.0F, 10.0F), 0.0F);
        assertEquals(4.0F, GlassesWorldAppearance.lineWidth(0.5F, 1.0F), 0.0001F);
        assertEquals(GlassesWorldAppearance.MIN_LINE_WIDTH, GlassesWorldAppearance.lineWidth(Float.NaN, 1.0F), 0.0F);
        assertEquals(1.0F, GlassesWorldAppearance.boxFaceShade(1), 0.0F);
        assertEquals(0.5F, GlassesWorldAppearance.boxFaceShade(0), 0.0F);
        assertEquals(0.75F, GlassesWorldAppearance.boxFaceShade(99), 0.0F);
    }

    @Test
    void frameAppearanceColorsUseConfiguredFieldsAndFallback() {
        GlassesWorldEntry frame = entry(true, 1.0F);
        assertEquals(0x00112233, GlassesWorldAppearance.frameBackdropColor(frame, 0.0F));
        assertEquals(0x80112233, GlassesWorldAppearance.frameBackdropColor(frame, 0.5F));
        assertEquals(
            (0x80 << 24) | GlassesWorldAppearance.FALLBACK_TEXTURE_COLOR,
            GlassesWorldAppearance.frameFallbackColor(frame, 0.5F));
        assertEquals(0x80FFFFFF, GlassesWorldAppearance.frameTextureTint(frame, 0.5F));
        assertEquals(0x80445566, GlassesWorldAppearance.frameTextColor(frame, 0.5F));
        assertEquals(0, GlassesWorldAppearance.frameBackdropColor(null, 1.0F));
        assertEquals(0, GlassesWorldAppearance.frameFallbackColor(null, 1.0F));
        assertEquals(0, GlassesWorldAppearance.frameTextureTint(null, 1.0F));
        assertEquals(0, GlassesWorldAppearance.frameTextColor(null, 1.0F));
        assertTrue(GlassesWorldAppearance.frameTextColor(frame, 1.0F) >>> 24 == 255);
    }

    @Test
    void additionalClampBatchArgbAndLineWidthEdgesAreSafe() {
        assertEquals(Batch.DEPTH_DISABLED, GlassesWorldAppearance.batchFor(entry(false, 1.0F), 0.0F));
        assertEquals(Batch.DEPTH_DISABLED, GlassesWorldAppearance.batchFor(entry(false, 1.0F), Float.NaN));
        assertEquals(Batch.TRANSLUCENT, GlassesWorldAppearance.batchFor(entry(true, 1.0F), 0.999F));
        assertEquals(Batch.TRANSLUCENT, GlassesWorldAppearance.batchFor(entry(true, 1.0F), Float.NaN));
        assertEquals(Batch.OPAQUE, GlassesWorldAppearance.batchFor(entry(true, 1.0F), 1.0F));
        assertEquals(Batch.OPAQUE, GlassesWorldAppearance.batchFor(entry(true, 1.0F), 2.0F));

        assertEquals(0.0F, GlassesWorldAppearance.composedOpacity(Float.NaN, 1.0F, 1.0F), 0.0F);
        assertEquals(0.0F, GlassesWorldAppearance.composedOpacity(1.0F, -1.0F, 1.0F), 0.0F);
        assertEquals(0.0F, GlassesWorldAppearance.composedOpacity(1.0F, 1.0F, Float.NaN), 0.0F);
        assertEquals(1.0F, GlassesWorldAppearance.composedOpacity(2.0F, 2.0F, 2.0F), 0.0F);
        assertEquals(0x80FFFFFF, GlassesWorldAppearance.argb(-1, 0.5F));
        assertEquals(0x00FF0000, GlassesWorldAppearance.argb(0xFF0000, Float.NaN));
        assertEquals(0xFFFF0000, GlassesWorldAppearance.argb(0xFF0000, 5.0F));
        assertEquals(0x00FF0000, GlassesWorldAppearance.argb(0xFF0000, -1.0F));
        assertEquals(0x402010, GlassesWorldAppearance.shade(0x804020, 0.5F));

        assertEquals(1.0F, GlassesWorldAppearance.lineWidth(0.125F, 1.0F), 0.0F);
        assertEquals(8.0F, GlassesWorldAppearance.lineWidth(1.0F, 1.0F), 0.0F);
        assertEquals(10.0F, GlassesWorldAppearance.lineWidth(1.25F, 1.0F), 0.0F);
        assertEquals(GlassesWorldAppearance.MIN_LINE_WIDTH, GlassesWorldAppearance.lineWidth(-1.0F, 1.0F), 0.0F);
        assertEquals(
            GlassesWorldAppearance.MIN_LINE_WIDTH,
            GlassesWorldAppearance.lineWidth(1.0F, Float.POSITIVE_INFINITY),
            0.0F);

        GlassesWorldEntry frame = entry(true, 1.0F);
        assertEquals(0xBF112233, GlassesWorldAppearance.frameBackdropColor(frame, 0.75F));
        assertEquals(0xFF112233, GlassesWorldAppearance.frameBackdropColor(frame, 5.0F));
        assertEquals(0x00112233, GlassesWorldAppearance.frameBackdropColor(frame, Float.NaN));
        assertEquals(0x00112233, GlassesWorldAppearance.frameBackdropColor(frame, -1.0F));
    }

    private static GlassesWorldEntry entry(boolean depthTested, float opacity) {
        return new GlassesWorldEntry(
            GlassesWorldEntry.WORLD_FRAME,
            1,
            0,
            0.0F,
            true,
            0x112233,
            0x445566,
            opacity,
            depthTested,
            2,
            0,
            0,
            0,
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
            16.0F,
            16.0F,
            0.0F,
            0.0F,
            null,
            "",
            0);
    }
}
