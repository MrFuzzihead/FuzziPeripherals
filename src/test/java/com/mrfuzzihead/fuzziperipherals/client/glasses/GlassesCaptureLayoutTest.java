package com.mrfuzzihead.fuzziperipherals.client.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Pure capture chrome layout invariants and half-open hit testing. */
class GlassesCaptureLayoutTest {

    @Test
    void headerAccentAndCloseLayoutAtCommonSizes() {
        float[][] sizes = { { 320.0F, 180.0F }, { 854.0F, 480.0F }, { 160.0F, 60.0F } };
        for (float[] size : sizes) {
            float width = size[0];
            float height = size[1];
            GlassesCaptureLayout.Rect header = GlassesCaptureLayout.header(width, height);
            assertNoNegativeOrInverted(header);
            assertEquals(0.0F, header.left);
            assertEquals(0.0F, header.top);
            assertEquals(width, header.right);
            assertEquals(GlassesCaptureLayout.HEADER_HEIGHT, header.height());
            assertTrue(header.hasArea());
            assertTrue(header.contains(0.0F, 0.0F));
            assertTrue(header.contains(width - 0.01F, 11.99F));
            assertFalse(header.contains(width, 0.0F));
            assertFalse(
                header.contains(0.0F, GlassesCaptureLayout.HEADER_HEIGHT),
                "widgets at y=12 are not covered by the header");

            GlassesCaptureLayout.Rect accent = GlassesCaptureLayout.accentMark(width, height);
            assertNoNegativeOrInverted(accent);
            assertTrue(accent.hasArea());
            assertTrue(accent.left >= header.left && accent.right <= header.right);
            assertTrue(accent.top >= header.top && accent.bottom <= header.bottom);
            assertEquals(GlassesCaptureLayout.ACCENT_WIDTH, accent.width());
            assertEquals(GlassesCaptureLayout.ACCENT_VERTICAL_MARGIN, accent.top);
            assertEquals(header.bottom - GlassesCaptureLayout.ACCENT_VERTICAL_MARGIN, accent.bottom);
            assertTrue(accent.contains(accent.left, accent.top));
            assertFalse(accent.contains(accent.right, accent.top));

            GlassesCaptureLayout.Rect close = GlassesCaptureLayout.closeButton(width, height);
            assertNoNegativeOrInverted(close);
            assertTrue(close.hasArea());
            assertTrue(close.left >= 0.0F && close.right <= width);
            assertTrue(close.top >= header.top && close.bottom <= header.bottom);
            assertEquals(width - GlassesCaptureLayout.CLOSE_RIGHT_MARGIN, close.right);
            assertEquals(GlassesCaptureLayout.CLOSE_HEIGHT, close.height());
            assertEquals(1.0F, close.top);
            assertTrue(close.width() >= GlassesCaptureLayout.CLOSE_MIN_WIDTH);
            assertTrue(close.width() <= GlassesCaptureLayout.CLOSE_MAX_WIDTH);
            assertTrue(close.contains(close.left, close.top));
            assertTrue(close.contains(close.right - 0.01F, close.bottom - 0.01F));
            assertFalse(close.contains(close.right, close.top));
            assertFalse(close.contains(close.left, close.bottom));
            assertFalse(close.contains(close.left - 0.01F, close.top));
            assertFalse(close.contains(close.left, close.top - 0.01F));

            float contentRight = GlassesCaptureLayout.contentRight(width, height);
            assertTrue(contentRight >= 0.0F);
            assertEquals(close.left - GlassesCaptureLayout.CLOSE_TEXT_GAP, contentRight);
        }
    }

    @Test
    void closeHiddenOnVeryNarrowAndTinyScreensWithSafeRects() {
        float[][] sizes = { { 60.0F, 40.0F }, { 95.0F, 30.0F }, { 40.0F, 20.0F }, { 8.0F, 8.0F }, { 4.0F, 6.0F } };
        for (float[] size : sizes) {
            float width = size[0];
            float height = size[1];
            GlassesCaptureLayout.Rect header = GlassesCaptureLayout.header(width, height);
            assertNoNegativeOrInverted(header);
            assertEquals(width, header.right);
            assertEquals(Math.min(GlassesCaptureLayout.HEADER_HEIGHT, height), header.height());

            GlassesCaptureLayout.Rect close = GlassesCaptureLayout.closeButton(width, height);
            assertNoNegativeOrInverted(close);
            assertFalse(close.hasArea(), "close hidden at width " + width);
            assertFalse(close.contains(0.0F, 0.0F));
            assertFalse(close.contains(width - 1.0F, 1.0F));
            assertEquals(
                Math.max(0.0F, width - GlassesCaptureLayout.CLOSE_RIGHT_MARGIN),
                GlassesCaptureLayout.contentRight(width, height));

            GlassesCaptureLayout.Rect accent = GlassesCaptureLayout.accentMark(width, height);
            assertNoNegativeOrInverted(accent);
            if (width < 8.0F || height < 8.0F) {
                assertFalse(accent.hasArea(), "accent hidden when too small");
            } else {
                assertTrue(accent.hasArea());
                assertTrue(accent.left >= header.left && accent.right <= header.right);
                assertTrue(accent.top >= header.top && accent.bottom <= header.bottom);
            }
        }
    }

    @Test
    void zeroAndNegativeScreensYieldEmptySafeRects() {
        float[][] emptySizes = { { 0.0F, 0.0F }, { -100.0F, -100.0F }, { -0.5F, 50.99F }, { 50.5F, -1.0F },
            { 0.0F, 50.0F }, { 50.0F, 0.0F } };
        for (float[] size : emptySizes) {
            float width = size[0];
            float height = size[1];
            GlassesCaptureLayout.Rect header = GlassesCaptureLayout.header(width, height);
            GlassesCaptureLayout.Rect accent = GlassesCaptureLayout.accentMark(width, height);
            GlassesCaptureLayout.Rect close = GlassesCaptureLayout.closeButton(width, height);
            assertNoNegativeOrInverted(header);
            assertNoNegativeOrInverted(accent);
            assertNoNegativeOrInverted(close);
            assertFalse(header.hasArea(), "header empty at " + width + "x" + height);
            assertFalse(accent.hasArea());
            assertFalse(close.hasArea());
            assertFalse(header.contains(0.0F, 0.0F));
            assertEquals(0.0F, GlassesCaptureLayout.contentRight(width, height));
        }
    }

    @Test
    void pointerPriorityPrefersWidgetThenCloseThenBlurOrNone() {
        float width = 320.0F;
        float height = 180.0F;
        GlassesCaptureLayout.Rect close = GlassesCaptureLayout.closeButton(width, height);
        float closeX = close.left + 1.0F;
        float closeY = close.top + 1.0F;
        assertEquals(
            GlassesCaptureLayout.PointerAction.WIDGET,
            GlassesCaptureLayout.pointerAction(true, true, closeX, closeY, width, height),
            "a widget under the close button wins the click");
        assertEquals(
            GlassesCaptureLayout.PointerAction.CLOSE,
            GlassesCaptureLayout.pointerAction(true, false, closeX, closeY, width, height));
        assertEquals(
            GlassesCaptureLayout.PointerAction.CLOSE,
            GlassesCaptureLayout.pointerAction(false, true, closeX, closeY, width, height),
            "widget hit is ignored when widgets are disabled and close still works");
        assertEquals(
            GlassesCaptureLayout.PointerAction.BLUR,
            GlassesCaptureLayout.pointerAction(true, false, 100.0F, 100.0F, width, height));
        assertEquals(
            GlassesCaptureLayout.PointerAction.NONE,
            GlassesCaptureLayout.pointerAction(false, false, 100.0F, 100.0F, width, height));
        assertEquals(
            GlassesCaptureLayout.PointerAction.BLUR,
            GlassesCaptureLayout.pointerAction(true, false, 100.0F, 100.0F, 0.0F, 0.0F),
            "hidden close on degenerate screens cannot consume the click");
        assertEquals(
            GlassesCaptureLayout.PointerAction.NONE,
            GlassesCaptureLayout.pointerAction(false, false, 100.0F, 100.0F, 0.0F, 0.0F));
    }

    @Test
    void rectContainsIsHalfOpen() {
        GlassesCaptureLayout.Rect rect = new GlassesCaptureLayout.Rect(1.0F, 2.0F, 5.0F, 6.0F);
        assertTrue(rect.contains(1.0F, 2.0F));
        assertTrue(rect.contains(1.0, 2.0));
        assertTrue(rect.contains(4.999F, 5.999F));
        assertFalse(rect.contains(5.0F, 2.0F));
        assertFalse(rect.contains(1.0F, 6.0F));
        assertFalse(rect.contains(0.999F, 2.0F));
        assertFalse(rect.contains(1.0F, 1.999F));
        assertEquals(4.0F, rect.width());
        assertEquals(4.0F, rect.height());

        GlassesCaptureLayout.Rect empty = new GlassesCaptureLayout.Rect(3.0F, 3.0F, 3.0F, 7.0F);
        assertFalse(empty.hasArea());
        assertFalse(empty.contains(3.0F, 3.0F));
    }

    private static void assertNoNegativeOrInverted(GlassesCaptureLayout.Rect rect) {
        assertTrue(rect.left >= 0.0F, "left non-negative");
        assertTrue(rect.top >= 0.0F, "top non-negative");
        assertTrue(rect.right >= rect.left, "right not left of left");
        assertTrue(rect.bottom >= rect.top, "bottom not above top");
        assertTrue(rect.width() >= 0.0F, "width non-negative");
        assertTrue(rect.height() >= 0.0F, "height non-negative");
    }
}
