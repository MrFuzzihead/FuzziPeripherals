package com.mrfuzzihead.fuzziperipherals.client.glasses;

/**
 * Pure geometry for the capture screen chrome. Header height is fixed at 12 so widgets placed at y=12 and the
 * bottom message stack are never covered. All factories clamp negative input to empty, non-inverted rectangles.
 */
public final class GlassesCaptureLayout {

    public static final float HEADER_HEIGHT = 12.0F;
    public static final float ACCENT_LEFT = 3.0F;
    public static final float ACCENT_WIDTH = 2.0F;
    public static final float ACCENT_VERTICAL_MARGIN = 2.0F;
    public static final float CLOSE_HEIGHT = 10.0F;
    public static final float CLOSE_MIN_WIDTH = 44.0F;
    public static final float CLOSE_MAX_WIDTH = 64.0F;
    public static final float CLOSE_RIGHT_MARGIN = 4.0F;
    public static final float CLOSE_MIN_SCREEN_WIDTH = 96.0F;
    public static final float CLOSE_TEXT_GAP = 4.0F;

    /** Outcome of a left-button mouse-down decision, independent of GUI/OpenGL so it is unit-testable. */
    public enum PointerAction {
        WIDGET,
        CLOSE,
        BLUR,
        NONE
    }

    /** Half-open screen rectangle: contains(x, y) is true for left <= x < right and top <= y < bottom. */
    public static final class Rect {

        public final float left;
        public final float top;
        public final float right;
        public final float bottom;

        public Rect(float left, float top, float right, float bottom) {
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

        public boolean hasArea() {
            return right > left && bottom > top;
        }

        public boolean contains(float x, float y) {
            return x >= left && x < right && y >= top && y < bottom;
        }

        public boolean contains(double x, double y) {
            return contains((float) x, (float) y);
        }
    }

    private static final Rect EMPTY = new Rect(0.0F, 0.0F, 0.0F, 0.0F);

    private GlassesCaptureLayout() {}

    public static Rect header(float width, float height) {
        float safeWidth = Math.max(0.0F, width);
        float safeHeight = Math.min(HEADER_HEIGHT, Math.max(0.0F, height));
        if (!(safeWidth > 0.0F) || !(safeHeight > 0.0F)) {
            return EMPTY;
        }
        return new Rect(0.0F, 0.0F, safeWidth, safeHeight);
    }

    public static Rect accentMark(float width, float height) {
        Rect header = header(width, height);
        if (!header.hasArea() || header.width() < 8.0F || header.height() < 8.0F) {
            return EMPTY;
        }
        float left = Math.min(ACCENT_LEFT, Math.max(0.0F, header.right - ACCENT_WIDTH));
        float top = header.top + ACCENT_VERTICAL_MARGIN;
        float bottom = header.bottom - ACCENT_VERTICAL_MARGIN;
        if (!(bottom > top)) {
            return EMPTY;
        }
        return new Rect(left, top, left + ACCENT_WIDTH, bottom);
    }

    public static Rect closeButton(float width, float height) {
        Rect header = header(width, height);
        if (!header.hasArea() || header.width() < CLOSE_MIN_SCREEN_WIDTH || header.height() < 8.0F) {
            return EMPTY;
        }
        float buttonWidth = Math.max(CLOSE_MIN_WIDTH, Math.min(CLOSE_MAX_WIDTH, header.width() * 0.20F));
        float right = header.right - CLOSE_RIGHT_MARGIN;
        float left = Math.max(0.0F, right - buttonWidth);
        if (!(right - left >= 1.0F)) {
            return EMPTY;
        }
        float buttonHeight = Math.min(CLOSE_HEIGHT, header.height());
        float top = header.top + Math.max(0.0F, (header.height() - buttonHeight) / 2.0F);
        return new Rect(left, top, right, Math.min(header.bottom, top + buttonHeight));
    }

    /**
     * Decide the click target priority: an interactive widget always wins over the capture-close hit area, then the
     * close button closes capture even when widgets are disabled, and finally a background click blurs the focused
     * widget when widgets are enabled.
     */
    public static PointerAction pointerAction(boolean widgetsEnabled, boolean widgetHit, float x, float y, float width,
        float height) {
        if (widgetsEnabled && widgetHit) {
            return PointerAction.WIDGET;
        }
        if (closeButton(width, height).contains(x, y)) {
            return PointerAction.CLOSE;
        }
        return widgetsEnabled ? PointerAction.BLUR : PointerAction.NONE;
    }

    /** Right edge available for header text: before the close button, or before the screen margin when hidden. */
    public static float contentRight(float width, float height) {
        Rect close = closeButton(width, height);
        if (close.hasArea()) {
            return Math.max(0.0F, close.left - CLOSE_TEXT_GAP);
        }
        return Math.max(0.0F, header(width, height).right - CLOSE_RIGHT_MARGIN);
    }
}
