package com.mrfuzzihead.fuzziperipherals.client.glasses;

/**
 * Pure shared description of the glasses UI atlas, palette and widget-state visuals. Keeping the atlas grid and
 * colour maths free of OpenGL/Minecraft imports lets both the 2D overlay and the world-space frame renderer use the
 * same pixel art and lets unit tests validate layout/contrast without a client.
 */
public final class GlassesUiTheme {

    public static final String ATLAS_PATH = "textures/gui/glasses_ui.png";
    public static final int TEXTURE_SIZE = 128;
    public static final int CELL_SIZE = 16;
    public static final int CELL_STRIDE = 24;
    public static final int CELL_ORIGIN = 4;
    public static final float SLICE_MARGIN = 4.0F;

    public static final int FOCUS_COLOR = 0x66CCFF;
    public static final int STATUS_LIVE_COLOR = 0x5BE38A;
    public static final int STATUS_EDIT_COLOR = 0x66CCFF;
    public static final int DEFAULT_ACCENT = 0x5D7EA6;
    public static final int TITLE_COLOR = 0xF2F7FF;
    public static final int HINT_COLOR = 0xC7D5E8;
    public static final int PLACEHOLDER_COLOR = 0x7C8AA0;
    public static final int CARET_COLOR = 0xD9F4FF;

    public static final int LABEL_NORMAL = 0xF2F7FF;
    public static final int LABEL_HOVER = 0xFFFFFF;
    public static final int LABEL_PRESSED = 0xD9E4F2;
    public static final int LABEL_FOCUSED = 0xFFFFFF;
    public static final int LABEL_DISABLED = 0x8D98A8;

    /** Logical widget states in visual precedence order. */
    public enum WidgetState {
        NORMAL,
        HOVER,
        PRESSED,
        FOCUSED,
        DISABLED
    }

    /** Atlas cell descriptors. Every cell is 16x16 inside a 24px grid with transparent gutters. */
    public enum Region {

        BUTTON_NORMAL(0, 0),
        BUTTON_HOVER(1, 0),
        BUTTON_PRESSED(2, 0),
        BUTTON_DISABLED(3, 0),
        FIELD_NORMAL(0, 1),
        FIELD_HOVER(1, 1),
        FIELD_FOCUSED(2, 1),
        FIELD_DISABLED(3, 1),
        PANEL(0, 2),
        PANEL_HEADER(1, 2),
        FOCUS_RING(2, 2),
        WHITE(3, 2),
        ROUNDED_MASK(4, 2),
        FRAME_PANEL(0, 3),
        FRAME_BORDER(1, 3),
        FRAME_TEXT_BACKING(2, 3),
        FRAME_HEADER(3, 3),
        ICON_KEYBOARD(0, 4),
        ICON_MOUSE(1, 4),
        STATUS_DOT(2, 4),
        ICON_GLASSES(3, 4);

        public final int column;
        public final int row;

        Region(int column, int row) {
            this.column = column;
            this.row = row;
        }

        public int pixelX() {
            return CELL_ORIGIN + column * CELL_STRIDE;
        }

        public int pixelY() {
            return CELL_ORIGIN + row * CELL_STRIDE;
        }

        public int pixelSize() {
            return CELL_SIZE;
        }

        public float u0() {
            return pixelX() / (float) TEXTURE_SIZE;
        }

        public float v0() {
            return pixelY() / (float) TEXTURE_SIZE;
        }

        public float u1() {
            return (pixelX() + CELL_SIZE) / (float) TEXTURE_SIZE;
        }

        public float v1() {
            return (pixelY() + CELL_SIZE) / (float) TEXTURE_SIZE;
        }
    }

    private GlassesUiTheme() {}

    public static float clamp01(float value) {
        if (Float.isNaN(value)) {
            return 0.0F;
        }
        return Math.max(0.0F, Math.min(1.0F, value));
    }

    public static int regionFor(WidgetState state, boolean textField) {
        WidgetState resolved = state == null ? WidgetState.NORMAL : state;
        if (textField) {
            switch (resolved) {
                case DISABLED:
                    return Region.FIELD_DISABLED.ordinal();
                case FOCUSED:
                case PRESSED:
                    return Region.FIELD_FOCUSED.ordinal();
                case HOVER:
                    return Region.FIELD_HOVER.ordinal();
                case NORMAL:
                default:
                    return Region.FIELD_NORMAL.ordinal();
            }
        }
        switch (resolved) {
            case DISABLED:
                return Region.BUTTON_DISABLED.ordinal();
            case PRESSED:
                return Region.BUTTON_PRESSED.ordinal();
            case HOVER:
            case FOCUSED:
                return Region.BUTTON_HOVER.ordinal();
            case NORMAL:
            default:
                return Region.BUTTON_NORMAL.ordinal();
        }
    }

    /** Region chosen for a widget; fields use recessed cells, buttons use beveled cells. */
    public static Region regionForState(WidgetState state, boolean textField) {
        return Region.values()[regionFor(state, textField)];
    }

    /** Alpha of the subtle accent wash laid over a widget body. */
    public static float bodyTintAlpha(WidgetState state) {
        WidgetState resolved = state == null ? WidgetState.NORMAL : state;
        switch (resolved) {
            case HOVER:
                return 0.24F;
            case PRESSED:
                return 0.14F;
            case FOCUSED:
                return 0.12F;
            case DISABLED:
                return 0.06F;
            case NORMAL:
            default:
                return 0.18F;
        }
    }

    public static float stateOpacityFactor(WidgetState state) {
        return state == WidgetState.DISABLED ? 0.88F : 1.0F;
    }

    public static int labelColor(WidgetState state, float opacity) {
        WidgetState resolved = state == null ? WidgetState.NORMAL : state;
        int rgb;
        switch (resolved) {
            case HOVER:
                rgb = LABEL_HOVER;
                break;
            case PRESSED:
                rgb = LABEL_PRESSED;
                break;
            case FOCUSED:
                rgb = LABEL_FOCUSED;
                break;
            case DISABLED:
                rgb = LABEL_DISABLED;
                break;
            case NORMAL:
            default:
                rgb = LABEL_NORMAL;
                break;
        }
        return argb(rgb, opacity * (resolved == WidgetState.DISABLED ? 0.9F : 1.0F));
    }

    public static int placeholderColor(float opacity) {
        return argb(PLACEHOLDER_COLOR, opacity * 0.9F);
    }

    public static int caretColor(float opacity) {
        return argb(CARET_COLOR, opacity);
    }

    public static int argb(int rgb, float opacity) {
        int alpha = Math.round(clamp01(opacity) * 255.0F);
        return (alpha << 24) | (rgb & 0xFFFFFF);
    }

    public static int withAlpha(int argb, float alpha) {
        int existing = (argb >>> 24) & 0xFF;
        int combined = Math.round((existing / 255.0F) * clamp01(alpha) * 255.0F);
        return (combined << 24) | (argb & 0xFFFFFF);
    }

    /** Derive a readable accent from the authored widget colour while avoiding neon/dark fills. */
    public static int accentColor(int rgb) {
        float r = ((rgb >> 16) & 0xFF) / 255.0F;
        float g = ((rgb >> 8) & 0xFF) / 255.0F;
        float b = (rgb & 0xFF) / 255.0F;
        float max = Math.max(r, Math.max(g, b));
        float min = Math.min(r, Math.min(g, b));
        float delta = max - min;
        float brightness = max;
        float saturation = max <= 0.0001F ? 0.0F : delta / max;
        if (saturation < 0.10F) {
            return DEFAULT_ACCENT;
        }
        float hue;
        if (delta <= 0.0001F) {
            hue = 0.0F;
        } else if (max == r) {
            hue = ((g - b) / delta) % 6.0F;
        } else if (max == g) {
            hue = (b - r) / delta + 2.0F;
        } else {
            hue = (r - g) / delta + 4.0F;
        }
        hue /= 6.0F;
        if (hue < 0.0F) {
            hue += 1.0F;
        }
        float clampedSat = Math.max(0.28F, Math.min(0.62F, saturation));
        float clampedBrightness = Math.max(0.62F, Math.min(0.82F, brightness));
        return hsbToRgb(hue, clampedSat, clampedBrightness);
    }

    public static int accentForState(int accentRgb, WidgetState state) {
        WidgetState resolved = state == null ? WidgetState.NORMAL : state;
        switch (resolved) {
            case HOVER:
                return mix(accentRgb, 0xFFFFFF, 0.16F);
            case PRESSED:
                return mix(accentRgb, 0x000000, 0.18F);
            case FOCUSED:
                return mix(accentRgb, FOCUS_COLOR, 0.35F);
            case DISABLED:
                return mix(desaturate(accentRgb), 0x30363F, 0.55F);
            case NORMAL:
            default:
                return accentRgb;
        }
    }

    public static int desaturate(int rgb) {
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        int luma = Math.round(0.30F * r + 0.59F * g + 0.11F * b);
        return (luma << 16) | (luma << 8) | luma;
    }

    public static int mix(int firstRgb, int secondRgb, float amount) {
        float t = clamp01(amount);
        int r = Math.round(((firstRgb >> 16) & 0xFF) * (1.0F - t) + ((secondRgb >> 16) & 0xFF) * t);
        int g = Math.round(((firstRgb >> 8) & 0xFF) * (1.0F - t) + ((secondRgb >> 8) & 0xFF) * t);
        int b = Math.round((firstRgb & 0xFF) * (1.0F - t) + (secondRgb & 0xFF) * t);
        return (Math.min(255, r) << 16) | (Math.min(255, g) << 8) | Math.min(255, b);
    }

    private static int hsbToRgb(float hue, float saturation, float brightness) {
        float h = (hue - (float) Math.floor(hue)) * 6.0F;
        int sector = (int) Math.floor(h);
        float f = h - sector;
        float p = brightness * (1.0F - saturation);
        float q = brightness * (1.0F - saturation * f);
        float t = brightness * (1.0F - saturation * (1.0F - f));
        float r;
        float g;
        float b;
        switch (sector % 6) {
            case 0:
                r = brightness;
                g = t;
                b = p;
                break;
            case 1:
                r = q;
                g = brightness;
                b = p;
                break;
            case 2:
                r = p;
                g = brightness;
                b = t;
                break;
            case 3:
                r = p;
                g = q;
                b = brightness;
                break;
            case 4:
                r = t;
                g = p;
                b = brightness;
                break;
            default:
                r = brightness;
                g = p;
                b = q;
                break;
        }
        return (Math.round(r * 255.0F) << 16) | (Math.round(g * 255.0F) << 8) | Math.round(b * 255.0F);
    }
}
