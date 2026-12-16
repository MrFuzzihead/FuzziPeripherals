package com.mrfuzzihead.fuzziperipherals.client.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

/** Pure 9-slice coverage, UV bounds and text/caret padding helpers. */
class GlassesUiGeometryTest {

    private static final float EPS = 0.001F;

    @Test
    void largeNineSliceCoversDestinationInTopDownOrder() {
        GlassesUiTheme.Region region = GlassesUiTheme.Region.BUTTON_NORMAL;
        List<GlassesUiGeometry.Quad> quads = GlassesUiGeometry.nineSlice(10.0F, 20.0F, 40.0F, 30.0F, region);
        assertEquals(9, quads.size());
        assertCoverage(quads, 10.0F, 20.0F, 40.0F, 30.0F, region);
        GlassesUiGeometry.Quad topLeft = quads.get(0);
        assertEquals(10.0F, topLeft.x0, EPS);
        assertEquals(20.0F, topLeft.y0, EPS);
        GlassesUiGeometry.Quad topRight = quads.get(2);
        assertEquals(50.0F, topRight.x1, EPS);
        assertEquals(20.0F, topRight.y0, EPS);
        GlassesUiGeometry.Quad center = quads.get(4);
        assertTrue(center.x0 > 10.0F && center.x1 < 50.0F);
        assertTrue(center.y0 > 20.0F && center.y1 < 50.0F);
        GlassesUiGeometry.Quad bottomRight = quads.get(8);
        assertEquals(50.0F, bottomRight.x1, EPS);
        assertEquals(50.0F, bottomRight.y1, EPS);
    }

    @Test
    void edgeSizedWidgetsClampSlicesWithoutGapsOrOverlap() {
        GlassesUiTheme.Region region = GlassesUiTheme.Region.FIELD_FOCUSED;
        float[][] sizes = { { 2.21F, 2.21F }, { 4.0F, 4.0F }, { 5.0F, 9.0F }, { 9.0F, 3.0F }, { 3.0F, 17.0F } };
        for (float[] size : sizes) {
            List<GlassesUiGeometry.Quad> quads = GlassesUiGeometry.nineSlice(-3.0F, 4.0F, size[0], size[1], region);
            assertCoverage(quads, -3.0F, 4.0F, size[0], size[1], region);
            assertTrue(quads.size() >= 1 && quads.size() <= 9);
        }
    }

    @Test
    void tinyZeroNegativeAndNullInputsUseFallbackOrEmpty() {
        GlassesUiTheme.Region region = GlassesUiTheme.Region.PANEL;
        List<GlassesUiGeometry.Quad> single = GlassesUiGeometry.nineSlice(2.0F, 3.0F, 1.5F, 8.0F, region);
        assertEquals(1, single.size());
        GlassesUiGeometry.Quad quad = single.get(0);
        assertEquals(2.0F, quad.x0, EPS);
        assertEquals(3.0F, quad.y0, EPS);
        assertEquals(3.5F, quad.x1, EPS);
        assertEquals(11.0F, quad.y1, EPS);
        assertEquals(region.u0(), quad.u0, EPS);
        assertEquals(region.v0(), quad.v0, EPS);
        assertEquals(region.u1(), quad.u1, EPS);
        assertEquals(region.v1(), quad.v1, EPS);

        assertTrue(
            GlassesUiGeometry.nineSlice(0.0F, 0.0F, 0.0F, 10.0F, region)
                .isEmpty());
        assertTrue(
            GlassesUiGeometry.nineSlice(0.0F, 0.0F, 10.0F, 0.0F, region)
                .isEmpty());
        assertTrue(
            GlassesUiGeometry.nineSlice(0.0F, 0.0F, -4.0F, 10.0F, region)
                .isEmpty());
        assertTrue(
            GlassesUiGeometry.nineSlice(0.0F, 0.0F, 10.0F, -4.0F, region)
                .isEmpty());
        assertTrue(
            GlassesUiGeometry.nineSlice(0.0F, 0.0F, 10.0F, 10.0F, null)
                .isEmpty());
    }

    @Test
    void customMarginClampsToHalfRegionAndHalfDestination() {
        GlassesUiTheme.Region region = GlassesUiTheme.Region.BUTTON_HOVER;
        List<GlassesUiGeometry.Quad> hugeMargin = GlassesUiGeometry
            .nineSlice(0.0F, 0.0F, 20.0F, 20.0F, region, 1000.0F);
        assertEquals(9, hugeMargin.size());
        assertCoverage(hugeMargin, 0.0F, 0.0F, 20.0F, 20.0F, region);

        List<GlassesUiGeometry.Quad> zeroMargin = GlassesUiGeometry.nineSlice(0.0F, 0.0F, 20.0F, 20.0F, region, 0.0F);
        assertCoverage(zeroMargin, 0.0F, 0.0F, 20.0F, 20.0F, region);
        assertEquals(1, zeroMargin.size());

        List<GlassesUiGeometry.Quad> negativeMargin = GlassesUiGeometry
            .nineSlice(0.0F, 0.0F, 20.0F, 20.0F, region, -5.0F);
        assertCoverage(negativeMargin, 0.0F, 0.0F, 20.0F, 20.0F, region);
        assertEquals(1, negativeMargin.size());
    }

    @Test
    void rectUsesWholeRegionAndRejectsNull() {
        GlassesUiGeometry.Quad quad = GlassesUiGeometry.rect(4.0F, 5.0F, 6.0F, 7.0F, GlassesUiTheme.Region.WHITE);
        assertNotNull(quad);
        assertEquals(4.0F, quad.x0, EPS);
        assertEquals(5.0F, quad.y0, EPS);
        assertEquals(10.0F, quad.x1, EPS);
        assertEquals(12.0F, quad.y1, EPS);
        assertEquals(GlassesUiTheme.Region.WHITE.u0(), quad.u0, EPS);
        assertEquals(GlassesUiTheme.Region.WHITE.v0(), quad.v0, EPS);
        assertEquals(GlassesUiTheme.Region.WHITE.u1(), quad.u1, EPS);
        assertEquals(GlassesUiTheme.Region.WHITE.v1(), quad.v1, EPS);
        assertNull(GlassesUiGeometry.rect(0.0F, 0.0F, 1.0F, 1.0F, null));
    }

    @Test
    void paddingAndCaretHelpersClampForSmallSizes() {
        assertEquals(3.0F, GlassesUiGeometry.horizontalPadding(-5.0F));
        assertEquals(3.0F, GlassesUiGeometry.horizontalPadding(0.0F));
        assertEquals(3.0F, GlassesUiGeometry.horizontalPadding(10.0F));
        assertEquals(3.0F, GlassesUiGeometry.horizontalPadding(20.0F));
        assertEquals(6.0F, GlassesUiGeometry.horizontalPadding(40.0F));
        assertEquals(6.0F, GlassesUiGeometry.horizontalPadding(100.0F));

        assertEquals(16.0F, GlassesUiGeometry.textLeft(10.0F, 20.0F, 6.0F));
        assertEquals(12.0F, GlassesUiGeometry.textLeft(10.0F, 20.0F, 1.0F));
        assertEquals(12.0F, GlassesUiGeometry.textLeft(10.0F, 2.0F, 6.0F));
        assertEquals(14.0F, GlassesUiGeometry.textMaxWidth(20.0F, 3.0F));
        assertEquals(0.0F, GlassesUiGeometry.textMaxWidth(4.0F, 3.0F));
        assertEquals(0.0F, GlassesUiGeometry.textMaxWidth(10.0F, 20.0F));

        assertEquals(4.0F, GlassesUiGeometry.caretHeight(2.0F));
        assertEquals(4.0F, GlassesUiGeometry.caretHeight(10.0F));
        assertEquals(6.0F, GlassesUiGeometry.caretHeight(12.0F));
        assertEquals(14.0F, GlassesUiGeometry.caretHeight(20.0F));

        assertEquals(6.0F, GlassesUiGeometry.caretY(5.0F, 2.0F));
        assertEquals(8.0F, GlassesUiGeometry.caretY(5.0F, 10.0F));
        assertEquals(8.0F, GlassesUiGeometry.caretY(5.0F, 12.0F));
        assertEquals(8.0F, GlassesUiGeometry.caretY(5.0F, 20.0F));
    }

    private static void assertCoverage(List<GlassesUiGeometry.Quad> quads, float left, float top, float width,
        float height, GlassesUiTheme.Region region) {
        assertFalse(quads.isEmpty(), "quads");
        double area = 0.0D;
        for (int i = 0; i < quads.size(); i++) {
            GlassesUiGeometry.Quad quad = quads.get(i);
            assertTrue(quad.x1 > quad.x0, "positive width");
            assertTrue(quad.y1 > quad.y0, "positive height");
            assertTrue(quad.x0 >= left - EPS && quad.x1 <= left + width + EPS, "dest x within bounds");
            assertTrue(quad.y0 >= top - EPS && quad.y1 <= top + height + EPS, "dest y within bounds");
            assertEquals(region.u0(), Math.min(region.u0(), quad.u0), EPS);
            assertEquals(region.u1(), Math.max(region.u1(), quad.u1), EPS);
            assertEquals(region.v0(), Math.min(region.v0(), quad.v0), EPS);
            assertEquals(region.v1(), Math.max(region.v1(), quad.v1), EPS);
            assertTrue(quad.u0 >= region.u0() - EPS && quad.u1 <= region.u1() + EPS, "u within region");
            assertTrue(quad.v0 >= region.v0() - EPS && quad.v1 <= region.v1() + EPS, "v within region");
            area += quad.width() * (double) quad.height();
            for (int j = i + 1; j < quads.size(); j++) {
                GlassesUiGeometry.Quad other = quads.get(j);
                float overlapX = Math.min(quad.x1, other.x1) - Math.max(quad.x0, other.x0);
                float overlapY = Math.min(quad.y1, other.y1) - Math.max(quad.y0, other.y0);
                assertFalse(overlapX > EPS && overlapY > EPS, "quads " + i + "/" + j + " overlap");
            }
        }
        assertEquals(width * (double) height, area, EPS, "quads cover destination area");
    }
}
