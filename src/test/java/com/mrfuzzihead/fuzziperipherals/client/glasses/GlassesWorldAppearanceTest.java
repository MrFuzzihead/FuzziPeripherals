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

    @Test
    void colorMixLightenLuminanceAndFrameTintHelpersAreClamped() {
        assertEquals(0x000000, GlassesWorldAppearance.mix(0x000000, 0xFFFFFF, -1.0F));
        assertEquals(0x808080, GlassesWorldAppearance.mix(0x000000, 0xFFFFFF, 0.5F));
        assertEquals(0xFFFFFF, GlassesWorldAppearance.mix(0x000000, 0xFFFFFF, 2.0F));
        assertEquals(0x00FF00, GlassesWorldAppearance.mix(0x00FF00, 0xFF0000, Float.NaN));

        assertEquals(0x000000, GlassesWorldAppearance.lighten(0x000000, 0.0F));
        assertEquals(0x808080, GlassesWorldAppearance.lighten(0x000000, 0.5F));
        assertEquals(0xFFFFFF, GlassesWorldAppearance.lighten(0xFF0000, 1.0F));
        assertEquals(0x000000, GlassesWorldAppearance.lighten(0x000000, Float.NaN));

        assertEquals(0.0F, GlassesWorldAppearance.luminance(0x000000), 0.0001F);
        assertEquals(1.0F, GlassesWorldAppearance.luminance(0xFFFFFF), 0.0001F);
        assertEquals(0.2126F, GlassesWorldAppearance.luminance(0xFF0000), 0.0002F);
        assertEquals(0.7152F, GlassesWorldAppearance.luminance(0x00FF00), 0.0002F);
        assertEquals(0.0722F, GlassesWorldAppearance.luminance(0x0000FF), 0.0002F);

        GlassesWorldEntry frame = entryWithColors(0x112233, 0xFFFFFF, true, 1.0F);
        assertEquals(0, GlassesWorldAppearance.framePanelTint(null, 1.0F));
        assertEquals(0, GlassesWorldAppearance.frameBorderTint(null, 1.0F));
        assertEquals(0, GlassesWorldAppearance.frameHeaderColor(null, 1.0F));
        assertEquals(0, GlassesWorldAppearance.frameTextBackingColor(null, 1.0F));

        assertEquals(0x80112233, GlassesWorldAppearance.framePanelTint(frame, 0.5F));
        assertEquals(
            GlassesWorldAppearance.argb(GlassesWorldAppearance.lighten(0x112233, 0.4F), 0.45F),
            GlassesWorldAppearance.frameBorderTint(frame, 0.5F));
        assertEquals(
            GlassesWorldAppearance.argb(GlassesWorldAppearance.lighten(0x112233, 0.55F), 0.55F),
            GlassesWorldAppearance.frameHeaderColor(frame, 1.0F));
        assertEquals(
            GlassesWorldAppearance.frameBorderTint(frame, 1.0F),
            GlassesWorldAppearance.frameBorderTint(frame, 5.0F));
        assertEquals(
            GlassesWorldAppearance.argb(GlassesWorldAppearance.lighten(0x112233, 0.4F), 0.0F),
            GlassesWorldAppearance.frameBorderTint(frame, -1.0F));
        assertEquals(0, GlassesWorldAppearance.frameBorderTint(frame, -1.0F) >>> 24);
        assertEquals(0, GlassesWorldAppearance.frameBorderTint(frame, Float.NaN) >>> 24);
        assertEquals(0, GlassesWorldAppearance.frameHeaderColor(frame, Float.NaN) >>> 24);
    }

    @Test
    void frameTextBackingScrimIsContrastAwareAndOpacityClamped() {
        GlassesWorldEntry lightText = entryWithColors(0x112233, 0xFFFFFF, true, 1.0F);
        GlassesWorldEntry darkText = entryWithColors(0x112233, 0x000000, true, 1.0F);
        int darkScrim = GlassesWorldAppearance.frameTextBackingColor(lightText, 1.0F);
        int lightScrim = GlassesWorldAppearance.frameTextBackingColor(darkText, 1.0F);
        assertEquals(GlassesWorldAppearance.argb(0x0B1016, 0.58F), darkScrim);
        assertEquals(GlassesWorldAppearance.argb(0xF3F7FC, 0.68F), lightScrim);
        assertTrue((darkScrim & 0xFFFFFF) != (lightScrim & 0xFFFFFF));
        assertEquals(
            GlassesWorldAppearance.argb(0x0B1016, 0.29F),
            GlassesWorldAppearance.frameTextBackingColor(lightText, 0.5F));
        assertEquals(darkScrim, GlassesWorldAppearance.frameTextBackingColor(lightText, 4.0F));
        assertEquals(0, GlassesWorldAppearance.frameTextBackingColor(lightText, 0.0F) >>> 24);
        assertEquals(0, GlassesWorldAppearance.frameTextBackingColor(lightText, -1.0F) >>> 24);
        assertEquals(0, GlassesWorldAppearance.frameTextBackingColor(lightText, Float.NaN) >>> 24);
    }

    private static GlassesWorldEntry entryWithColors(int color, int color2, boolean depthTested, float opacity) {
        return new GlassesWorldEntry(
            GlassesWorldEntry.WORLD_FRAME,
            1,
            0,
            0.0F,
            true,
            color,
            color2,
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
