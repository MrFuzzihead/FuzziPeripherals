package com.mrfuzzihead.fuzziperipherals.client.glasses;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Pure 9-slice geometry and UV helpers for the glasses UI atlas. */
public final class GlassesUiGeometry {

    public static final class Quad {

        public final float x0;
        public final float y0;
        public final float x1;
        public final float y1;
        public final float u0;
        public final float v0;
        public final float u1;
        public final float v1;

        public Quad(float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1) {
            this.x0 = x0;
            this.y0 = y0;
            this.x1 = x1;
            this.y1 = y1;
            this.u0 = u0;
            this.v0 = v0;
            this.u1 = u1;
            this.v1 = v1;
        }

        public float width() {
            return x1 - x0;
        }

        public float height() {
            return y1 - y0;
        }
    }

    private GlassesUiGeometry() {}

    /** Split one atlas region into up to nine destination quads, clamping margins for tiny widgets. */
    public static List<Quad> nineSlice(float left, float top, float width, float height, GlassesUiTheme.Region region) {
        return nineSlice(left, top, width, height, region, GlassesUiTheme.SLICE_MARGIN);
    }

    public static List<Quad> nineSlice(float left, float top, float width, float height, GlassesUiTheme.Region region,
        float margin) {
        if (region == null || !(width > 0.0F) || !(height > 0.0F)) {
            return Collections.emptyList();
        }
        float rx = region.pixelX();
        float ry = region.pixelY();
        float regionSize = region.pixelSize();
        float safeMargin = Math.max(0.0F, Math.min(margin, regionSize / 2.0F));
        if (width < 2.0F || height < 2.0F) {
            float u0 = rx / GlassesUiTheme.TEXTURE_SIZE;
            float v0 = ry / GlassesUiTheme.TEXTURE_SIZE;
            float u1 = (rx + regionSize) / GlassesUiTheme.TEXTURE_SIZE;
            float v1 = (ry + regionSize) / GlassesUiTheme.TEXTURE_SIZE;
            List<Quad> single = new ArrayList<>(1);
            single.add(new Quad(left, top, left + width, top + height, u0, v0, u1, v1));
            return single;
        }
        float mx = Math.min(safeMargin, width / 2.0F);
        float my = Math.min(safeMargin, height / 2.0F);
        float[] destX = { left, left + mx, left + width - mx, left + width };
        float[] destY = { top, top + my, top + height - my, top + height };
        float[] srcX = { rx, rx + safeMargin, rx + regionSize - safeMargin, rx + regionSize };
        float[] srcY = { ry, ry + safeMargin, ry + regionSize - safeMargin, ry + regionSize };
        List<Quad> quads = new ArrayList<>(9);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                float x0 = destX[col];
                float x1 = destX[col + 1];
                float y0 = destY[row];
                float y1 = destY[row + 1];
                if (!(x1 > x0) || !(y1 > y0)) {
                    continue;
                }
                float u0 = srcX[col] / GlassesUiTheme.TEXTURE_SIZE;
                float u1 = srcX[col + 1] / GlassesUiTheme.TEXTURE_SIZE;
                float v0 = srcY[row] / GlassesUiTheme.TEXTURE_SIZE;
                float v1 = srcY[row + 1] / GlassesUiTheme.TEXTURE_SIZE;
                quads.add(new Quad(x0, y0, x1, y1, u0, v0, u1, v1));
            }
        }
        if (quads.isEmpty()) {
            float u0 = rx / GlassesUiTheme.TEXTURE_SIZE;
            float v0 = ry / GlassesUiTheme.TEXTURE_SIZE;
            float u1 = (rx + regionSize) / GlassesUiTheme.TEXTURE_SIZE;
            float v1 = (ry + regionSize) / GlassesUiTheme.TEXTURE_SIZE;
            quads.add(new Quad(left, top, left + width, top + height, u0, v0, u1, v1));
        }
        return quads;
    }

    /** A single full-region quad for icons/white fills. */
    public static Quad rect(float left, float top, float width, float height, GlassesUiTheme.Region region) {
        if (region == null) {
            return null;
        }
        return new Quad(left, top, left + width, top + height, region.u0(), region.v0(), region.u1(), region.v1());
    }

    public static float horizontalPadding(float width) {
        return Math.max(3.0F, Math.min(6.0F, width * 0.15F));
    }

    public static float textLeft(float left, float width, float padding) {
        return left + Math.max(2.0F, Math.min(padding, width / 2.0F));
    }

    public static float textMaxWidth(float width, float padding) {
        return Math.max(0.0F, width - 2.0F * padding);
    }

    public static float caretHeight(float height) {
        return Math.max(4.0F, height - 6.0F);
    }

    public static float caretY(float top, float height) {
        return top + Math.max(1.0F, (height - caretHeight(height)) / 2.0F);
    }
}
