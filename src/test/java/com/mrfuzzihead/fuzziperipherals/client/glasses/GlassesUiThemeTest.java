package com.mrfuzzihead.fuzziperipherals.client.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Pure atlas grid, widget-state region mapping, accent derivation and color/opacity helpers. */
class GlassesUiThemeTest {

    @Test
    void regionsStayInsideAtlasAndDoNotOverlap() {
        GlassesUiTheme.Region[] regions = GlassesUiTheme.Region.values();
        for (GlassesUiTheme.Region region : regions) {
            int left = region.pixelX();
            int top = region.pixelY();
            int size = region.pixelSize();
            assertTrue(left >= 0, region + " left");
            assertTrue(top >= 0, region + " top");
            assertTrue(left + size <= GlassesUiTheme.TEXTURE_SIZE, region + " right");
            assertTrue(top + size <= GlassesUiTheme.TEXTURE_SIZE, region + " bottom");
            assertEquals(GlassesUiTheme.CELL_SIZE, size);
            assertTrue(region.u0() >= 0.0F && region.u0() < region.u1(), region + " u range");
            assertTrue(region.v0() >= 0.0F && region.v0() < region.v1(), region + " v range");
            assertTrue(region.u1() <= 1.0F && region.v1() <= 1.0F, region + " uv bounds");
        }
        for (int i = 0; i < regions.length; i++) {
            for (int j = i + 1; j < regions.length; j++) {
                GlassesUiTheme.Region first = regions[i];
                GlassesUiTheme.Region second = regions[j];
                boolean separated = first.pixelX() + first.pixelSize() <= second.pixelX()
                    || second.pixelX() + second.pixelSize() <= first.pixelX()
                    || first.pixelY() + first.pixelSize() <= second.pixelY()
                    || second.pixelY() + second.pixelSize() <= first.pixelY();
                assertTrue(separated, first + " overlaps " + second);
            }
        }
    }

    @Test
    void stateToRegionMappingMatchesButtonAndFieldCells() {
        assertEquals(
            GlassesUiTheme.Region.BUTTON_NORMAL,
            GlassesUiTheme.regionForState(GlassesUiTheme.WidgetState.NORMAL, false));
        assertEquals(
            GlassesUiTheme.Region.BUTTON_HOVER,
            GlassesUiTheme.regionForState(GlassesUiTheme.WidgetState.HOVER, false));
        assertEquals(
            GlassesUiTheme.Region.BUTTON_HOVER,
            GlassesUiTheme.regionForState(GlassesUiTheme.WidgetState.FOCUSED, false));
        assertEquals(
            GlassesUiTheme.Region.BUTTON_PRESSED,
            GlassesUiTheme.regionForState(GlassesUiTheme.WidgetState.PRESSED, false));
        assertEquals(
            GlassesUiTheme.Region.BUTTON_DISABLED,
            GlassesUiTheme.regionForState(GlassesUiTheme.WidgetState.DISABLED, false));

        assertEquals(
            GlassesUiTheme.Region.FIELD_NORMAL,
            GlassesUiTheme.regionForState(GlassesUiTheme.WidgetState.NORMAL, true));
        assertEquals(
            GlassesUiTheme.Region.FIELD_HOVER,
            GlassesUiTheme.regionForState(GlassesUiTheme.WidgetState.HOVER, true));
        assertEquals(
            GlassesUiTheme.Region.FIELD_FOCUSED,
            GlassesUiTheme.regionForState(GlassesUiTheme.WidgetState.FOCUSED, true));
        assertEquals(
            GlassesUiTheme.Region.FIELD_FOCUSED,
            GlassesUiTheme.regionForState(GlassesUiTheme.WidgetState.PRESSED, true));
        assertEquals(
            GlassesUiTheme.Region.FIELD_DISABLED,
            GlassesUiTheme.regionForState(GlassesUiTheme.WidgetState.DISABLED, true));

        assertEquals(GlassesUiTheme.Region.BUTTON_NORMAL, GlassesUiTheme.regionForState(null, false));
        assertEquals(GlassesUiTheme.Region.FIELD_NORMAL, GlassesUiTheme.regionForState(null, true));
        for (GlassesUiTheme.WidgetState state : GlassesUiTheme.WidgetState.values()) {
            assertEquals(
                GlassesUiTheme.regionForState(state, false)
                    .ordinal(),
                GlassesUiTheme.regionFor(state, false));
            assertEquals(
                GlassesUiTheme.regionForState(state, true)
                    .ordinal(),
                GlassesUiTheme.regionFor(state, true));
        }
    }

    @Test
    void accentColorFallsBackForNeutralAndClampsSaturatedHues() {
        assertEquals(GlassesUiTheme.DEFAULT_ACCENT, GlassesUiTheme.accentColor(0x808080));
        assertEquals(GlassesUiTheme.DEFAULT_ACCENT, GlassesUiTheme.accentColor(0xFFFFFF));
        assertEquals(GlassesUiTheme.DEFAULT_ACCENT, GlassesUiTheme.accentColor(0x000000));
        assertEquals(GlassesUiTheme.DEFAULT_ACCENT, GlassesUiTheme.accentColor(0x101010));

        int red = GlassesUiTheme.accentColor(0xFF0000);
        int green = GlassesUiTheme.accentColor(0x00FF00);
        int blue = GlassesUiTheme.accentColor(0x0000FF);
        assertTrue(((red >> 16) & 0xFF) > ((red >> 8) & 0xFF));
        assertTrue(((red >> 16) & 0xFF) > (red & 0xFF));
        assertTrue(((green >> 8) & 0xFF) > ((green >> 16) & 0xFF));
        assertTrue(((green >> 8) & 0xFF) > (green & 0xFF));
        assertTrue((blue & 0xFF) > ((blue >> 16) & 0xFF));
        assertTrue((blue & 0xFF) > ((blue >> 8) & 0xFF));

        int muted = GlassesUiTheme.accentColor(0x336699);
        for (int accent : new int[] { red, green, blue, muted }) {
            int max = Math.max((accent >> 16) & 0xFF, Math.max((accent >> 8) & 0xFF, accent & 0xFF));
            int min = Math.min((accent >> 16) & 0xFF, Math.min((accent >> 8) & 0xFF, accent & 0xFF));
            assertTrue(max >= 150, "accent avoids dark fill: " + Integer.toHexString(accent));
            assertTrue(max <= 215, "accent avoids neon fill: " + Integer.toHexString(accent));
            assertTrue(min >= 0 && min <= 255);
            assertTrue(max - min > 10, "saturated input retains hue: " + Integer.toHexString(accent));
            assertNotEquals(GlassesUiTheme.DEFAULT_ACCENT, accent);
        }
    }

    @Test
    void accentForStateModifiesNormalAccentAndDefaultsNullToNormal() {
        int accent = 0x5D7EA6;
        assertEquals(accent, GlassesUiTheme.accentForState(accent, null));
        assertEquals(accent, GlassesUiTheme.accentForState(accent, GlassesUiTheme.WidgetState.NORMAL));
        assertEquals(
            GlassesUiTheme.mix(accent, 0xFFFFFF, 0.16F),
            GlassesUiTheme.accentForState(accent, GlassesUiTheme.WidgetState.HOVER));
        assertEquals(
            GlassesUiTheme.mix(accent, 0x000000, 0.18F),
            GlassesUiTheme.accentForState(accent, GlassesUiTheme.WidgetState.PRESSED));
        assertEquals(
            GlassesUiTheme.mix(accent, GlassesUiTheme.FOCUS_COLOR, 0.35F),
            GlassesUiTheme.accentForState(accent, GlassesUiTheme.WidgetState.FOCUSED));
        assertEquals(
            GlassesUiTheme.mix(GlassesUiTheme.desaturate(accent), 0x30363F, 0.55F),
            GlassesUiTheme.accentForState(accent, GlassesUiTheme.WidgetState.DISABLED));
        for (GlassesUiTheme.WidgetState state : GlassesUiTheme.WidgetState.values()) {
            int result = GlassesUiTheme.accentForState(accent, state);
            assertEquals(result & 0xFFFFFF, result, "accent is opaque RGB");
        }
    }

    @Test
    void bodyTintLabelPlaceholderAndCaretColorsFollowStateAndOpacity() {
        assertEquals(0.18F, GlassesUiTheme.bodyTintAlpha(null));
        assertEquals(0.18F, GlassesUiTheme.bodyTintAlpha(GlassesUiTheme.WidgetState.NORMAL));
        assertEquals(0.24F, GlassesUiTheme.bodyTintAlpha(GlassesUiTheme.WidgetState.HOVER));
        assertEquals(0.14F, GlassesUiTheme.bodyTintAlpha(GlassesUiTheme.WidgetState.PRESSED));
        assertEquals(0.12F, GlassesUiTheme.bodyTintAlpha(GlassesUiTheme.WidgetState.FOCUSED));
        assertEquals(0.06F, GlassesUiTheme.bodyTintAlpha(GlassesUiTheme.WidgetState.DISABLED));

        assertEquals(1.0F, GlassesUiTheme.stateOpacityFactor(null));
        assertEquals(1.0F, GlassesUiTheme.stateOpacityFactor(GlassesUiTheme.WidgetState.NORMAL));
        assertEquals(1.0F, GlassesUiTheme.stateOpacityFactor(GlassesUiTheme.WidgetState.HOVER));
        assertEquals(1.0F, GlassesUiTheme.stateOpacityFactor(GlassesUiTheme.WidgetState.PRESSED));
        assertEquals(1.0F, GlassesUiTheme.stateOpacityFactor(GlassesUiTheme.WidgetState.FOCUSED));
        assertEquals(0.88F, GlassesUiTheme.stateOpacityFactor(GlassesUiTheme.WidgetState.DISABLED));

        assertEquals(0xFFF2F7FF, GlassesUiTheme.labelColor(null, 1.0F));
        assertEquals(0xFFF2F7FF, GlassesUiTheme.labelColor(GlassesUiTheme.WidgetState.NORMAL, 1.0F));
        assertEquals(0xFFFFFFFF, GlassesUiTheme.labelColor(GlassesUiTheme.WidgetState.HOVER, 1.0F));
        assertEquals(0xFFD9E4F2, GlassesUiTheme.labelColor(GlassesUiTheme.WidgetState.PRESSED, 1.0F));
        assertEquals(0xFFFFFFFF, GlassesUiTheme.labelColor(GlassesUiTheme.WidgetState.FOCUSED, 1.0F));
        assertEquals(0xE68D98A8, GlassesUiTheme.labelColor(GlassesUiTheme.WidgetState.DISABLED, 1.0F));
        assertEquals(
            GlassesUiTheme.argb(GlassesUiTheme.LABEL_NORMAL, 0.5F),
            GlassesUiTheme.labelColor(GlassesUiTheme.WidgetState.NORMAL, 0.5F));

        assertEquals(
            GlassesUiTheme.argb(GlassesUiTheme.PLACEHOLDER_COLOR, 0.9F),
            GlassesUiTheme.placeholderColor(1.0F));
        assertEquals(
            GlassesUiTheme.argb(GlassesUiTheme.PLACEHOLDER_COLOR, 0.45F),
            GlassesUiTheme.placeholderColor(0.5F));
        assertEquals(GlassesUiTheme.argb(GlassesUiTheme.CARET_COLOR, 0.5F), GlassesUiTheme.caretColor(0.5F));
        assertEquals(GlassesUiTheme.argb(GlassesUiTheme.CARET_COLOR, 0.0F), GlassesUiTheme.caretColor(0.0F));

        assertEquals(0.0F, GlassesUiTheme.clamp01(Float.NaN));
        assertEquals(0.0F, GlassesUiTheme.clamp01(-2.0F));
        assertEquals(1.0F, GlassesUiTheme.clamp01(2.0F));
        assertEquals(0.25F, GlassesUiTheme.clamp01(0.25F));
    }

    @Test
    void argbAndWithAlphaClampAndCompose() {
        assertEquals(0x00112233, GlassesUiTheme.argb(0x112233, 0.0F));
        assertEquals(0xFF112233, GlassesUiTheme.argb(0x112233, 1.0F));
        assertEquals(0x80FFFFFF, GlassesUiTheme.argb(0xFFFFFF, 0.5F));
        assertEquals(0x00112233, GlassesUiTheme.argb(0xF0112233, Float.NaN));
        assertEquals(0xFF112233, GlassesUiTheme.argb(0x112233, 5.0F));

        assertEquals(0x80112233, GlassesUiTheme.withAlpha(0xFF112233, 0.5F));
        assertEquals(0x40112233, GlassesUiTheme.withAlpha(0x80112233, 0.5F));
        assertEquals(0x00112233, GlassesUiTheme.withAlpha(0x80112233, 0.0F));
        assertEquals(0xFF112233, GlassesUiTheme.withAlpha(0xFF112233, 2.0F));
        assertEquals(0x00112233, GlassesUiTheme.withAlpha(0x80112233, Float.NaN));
        assertEquals(0xFF112233 & 0xFFFFFF, GlassesUiTheme.withAlpha(0xFF112233, 1.0F) & 0xFFFFFF);
        assertFalse((GlassesUiTheme.withAlpha(0x7F000000, 1.0F) & 0xFF000000) == 0);
    }
}
