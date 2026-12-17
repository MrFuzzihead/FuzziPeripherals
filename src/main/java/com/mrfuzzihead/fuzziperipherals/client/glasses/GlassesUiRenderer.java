package com.mrfuzzihead.fuzziperipherals.client.glasses;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.util.StatCollector;

import org.lwjgl.opengl.GL11;

import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesGeometry;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesObjectEntry;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesPaint;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Atlas-backed 2D renderer for widget bodies and capture chrome. Every public entry point is defensive: if the
 * atlas is missing the widget call returns false so the caller can use the flat renderer fallback, while panel/icon
 * calls fail silently and the caller can draw a solid fallback.
 */
@SideOnly(Side.CLIENT)
public final class GlassesUiRenderer {

    private static final int ATTRIB_MASK = GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT
        | GL11.GL_CURRENT_BIT
        | GL11.GL_TEXTURE_BIT;

    private GlassesUiRenderer() {}

    public static String localize(String key, String fallback) {
        try {
            if (StatCollector.canTranslate(key)) {
                String translated = StatCollector.translateToLocal(key);
                if (translated != null && !translated.isEmpty()) {
                    return translated;
                }
            }
        } catch (RuntimeException ignored) {
            // Localization is best-effort during early client startup.
        }
        return fallback;
    }

    /**
     * Draw one widget using the atlas body cell, rounded accent wash, accent bar, focus ring and text/caret.
     *
     * @return false only when the atlas is unavailable so the caller can keep the flat fallback path
     */
    public static boolean drawWidget(Minecraft minecraft, FontRenderer font, GlassesObjectEntry object,
        float inheritedOpacity, GlassesUiTheme.WidgetState state, boolean focused, String displayText,
        boolean placeholderVisible) {
        return drawWidget(
            minecraft,
            font,
            object,
            inheritedOpacity,
            state,
            focused,
            displayText,
            placeholderVisible,
            false,
            -1,
            -1);
    }

    public static boolean drawWidget(Minecraft minecraft, FontRenderer font, GlassesObjectEntry object,
        float inheritedOpacity, GlassesUiTheme.WidgetState state, boolean focused, String displayText,
        boolean placeholderVisible, boolean activeEditor, int caret, int selectionAnchor) {
        if (minecraft == null) {
            return false;
        }
        int previousTexture = previousTexture();
        if (!GlassesUiTextures.bind(minecraft)) {
            return false;
        }
        GL11.glPushAttrib(ATTRIB_MASK);
        try {
            configureOverlay();
            if (object == null || font == null) {
                return true;
            }
            GlassesUiTheme.WidgetState resolved = state == null ? GlassesUiTheme.WidgetState.NORMAL : state;
            float width = object.width;
            float height = object.height;
            if (!(width > 0.0F) || !(height > 0.0F)) {
                return true;
            }
            float opacity = GlassesUiTheme
                .clamp01(GlassesPaint.opacity(object, inheritedOpacity) * GlassesUiTheme.stateOpacityFactor(resolved));
            if (opacity <= 0.0F) {
                return true;
            }
            float left = object.x + GlassesGeometry.anchorOffsetX(object.anchorX, width);
            float top = object.y + GlassesGeometry.anchorOffsetY(object.anchorY, height);
            boolean textField = GlassesWidgetAppearance.isTextField(object);

            drawTexturedQuads(
                GlassesUiGeometry
                    .nineSlice(left, top, width, height, GlassesUiTheme.regionForState(resolved, textField)),
                GlassesUiTheme.argb(0xFFFFFF, opacity));

            int accent = GlassesUiTheme.accentColor(object.color);
            int stateAccent = GlassesUiTheme.accentForState(accent, resolved);
            drawTexturedQuads(
                GlassesUiGeometry.nineSlice(left, top, width, height, GlassesUiTheme.Region.ROUNDED_MASK),
                GlassesUiTheme.argb(stateAccent, opacity * GlassesUiTheme.bodyTintAlpha(resolved)));

            if (resolved != GlassesUiTheme.WidgetState.DISABLED) {
                drawAccentBar(left, top, width, height, stateAccent, opacity);
            }

            if (focused && GlassesWidgetAppearance.showFocusRing(object, resolved)) {
                float inflate = 1.0F;
                drawTexturedQuads(
                    GlassesUiGeometry.nineSlice(
                        left - inflate,
                        top - inflate,
                        width + inflate * 2.0F,
                        height + inflate * 2.0F,
                        GlassesUiTheme.Region.FOCUS_RING),
                    GlassesUiTheme.argb(0xFFFFFF, opacity));
            }

            if (resolved == GlassesUiTheme.WidgetState.DISABLED) {
                drawTexturedQuads(
                    GlassesUiGeometry.nineSlice(left, top, width, height, GlassesUiTheme.Region.ROUNDED_MASK),
                    GlassesUiTheme.argb(0x000000, opacity * 0.20F));
            }

            String text = displayText == null ? "" : displayText;
            boolean empty = text.isEmpty();
            boolean drawPlaceholder = placeholderVisible && empty;
            String shown = drawPlaceholder ? localize("glasses.widget.placeholder", "Type here...") : text;
            int color = drawPlaceholder ? GlassesUiTheme.placeholderColor(opacity)
                : GlassesUiTheme.labelColor(resolved, opacity);
            float padding = GlassesUiGeometry.horizontalPadding(width);
            int maxTextWidth = Math.max(0, (int) Math.floor(GlassesUiGeometry.textMaxWidth(width, padding)));
            shown = font.trimStringToWidth(shown, maxTextWidth);
            float textLeft = textField ? GlassesUiGeometry.textLeft(left, width, padding)
                : left + (width - font.getStringWidth(shown)) / 2.0F;
            float textX = textLeft;
            float textY = top + Math.max(0.0F, (height - font.FONT_HEIGHT) / 2.0F);

            if (activeEditor && textField && !drawPlaceholder && !empty) {
                int selStart = GlassesTextEdit.clampBoundary(text, Math.min(caret, selectionAnchor));
                int selEnd = GlassesTextEdit.clampBoundary(text, Math.max(caret, selectionAnchor));
                if (selEnd > selStart) {
                    float x0 = textLeft
                        + Math.min(maxTextWidth, (float) font.getStringWidth(text.substring(0, selStart)));
                    float x1 = textLeft
                        + Math.min(maxTextWidth, (float) font.getStringWidth(text.substring(0, selEnd)));
                    if (x1 > x0) {
                        float selTop = top + Math.max(1.0F, (height - 10.0F) / 2.0F);
                        float selHeight = Math.min(height - 2.0F, 10.0F);
                        drawSolidGeometry(
                            x0,
                            selTop,
                            x1 - x0,
                            selHeight,
                            GlassesUiTheme.argb(GlassesUiTheme.FOCUS_COLOR, opacity * 0.35F));
                    }
                }
            }

            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            if (!shown.isEmpty()) {
                font.drawStringWithShadow(shown, Math.round(textX), Math.round(textY), color);
                GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            }

            if (focused && GlassesWidgetAppearance.showCaret(object, resolved)) {
                float rightLimit = Math.max(left, left + width - padding - 1.0F);
                float caretX;
                if (activeEditor && textField) {
                    int safeCaret = GlassesTextEdit.clampBoundary(text, caret);
                    caretX = textLeft
                        + Math.min(maxTextWidth, (float) font.getStringWidth(text.substring(0, safeCaret)));
                    caretX = Math.min(rightLimit, Math.max(textLeft, caretX));
                } else {
                    String caretText = drawPlaceholder ? "" : shown;
                    caretX = textLeft + font.getStringWidth(caretText) + 1.0F;
                    caretX = Math.min(rightLimit, Math.max(left, caretX));
                }
                drawSolidGeometry(
                    caretX,
                    GlassesUiGeometry.caretY(top, height),
                    1.0F,
                    GlassesUiGeometry.caretHeight(height),
                    GlassesUiTheme.caretColor(opacity));
            }
            return true;
        } finally {
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            GL11.glPopAttrib();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, previousTexture);
        }
    }

    private static void drawAccentBar(float left, float top, float width, float height, int rgb, float opacity) {
        float inset = Math.min(3.0F, width * 0.12F);
        float barWidth = width - inset * 2.0F;
        if (!(barWidth > 0.0F)) {
            return;
        }
        float barHeight = Math.max(1.0F, Math.min(2.0F, height * 0.14F));
        float barBottom = top + height - Math.max(1.0F, Math.min(2.0F, height * 0.10F));
        float barTop = Math.max(top, barBottom - barHeight);
        if (!(barBottom > barTop)) {
            return;
        }
        drawSolidGeometry(left + inset, barTop, barWidth, barBottom - barTop, GlassesUiTheme.argb(rgb, opacity));
    }

    /** Draw a nine-slice panel/button region; baked colored regions should pass rgb 0xFFFFFF. */
    public static boolean drawPanel(Minecraft minecraft, GlassesUiTheme.Region region, float x, float y, float width,
        float height, int rgb, float alpha) {
        if (minecraft == null) {
            return false;
        }
        int previousTexture = previousTexture();
        if (!GlassesUiTextures.bind(minecraft)) {
            return false;
        }
        GL11.glPushAttrib(ATTRIB_MASK);
        try {
            configureOverlay();
            if (region == null || !(width > 0.0F) || !(height > 0.0F)) {
                return true;
            }
            float opacity = GlassesUiTheme.clamp01(alpha);
            if (opacity <= 0.0F) {
                return true;
            }
            List<GlassesUiGeometry.Quad> quads = GlassesUiGeometry.nineSlice(x, y, width, height, region);
            drawTexturedQuads(quads, GlassesUiTheme.argb(rgb, opacity));
            return true;
        } finally {
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            GL11.glPopAttrib();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, previousTexture);
        }
    }

    /** Draw one full atlas region as an icon; neutral glyph regions should pass the desired tint rgb. */
    public static boolean drawIcon(Minecraft minecraft, GlassesUiTheme.Region region, float x, float y, float width,
        float height, int rgb, float alpha) {
        if (minecraft == null) {
            return false;
        }
        int previousTexture = previousTexture();
        if (!GlassesUiTextures.bind(minecraft)) {
            return false;
        }
        GL11.glPushAttrib(ATTRIB_MASK);
        try {
            configureOverlay();
            if (region == null || !(width > 0.0F) || !(height > 0.0F)) {
                return true;
            }
            float opacity = GlassesUiTheme.clamp01(alpha);
            if (opacity <= 0.0F) {
                return true;
            }
            List<GlassesUiGeometry.Quad> quads = new java.util.ArrayList<>(1);
            GlassesUiGeometry.Quad quad = GlassesUiGeometry.rect(x, y, width, height, region);
            if (quad != null) {
                quads.add(quad);
            }
            drawTexturedQuads(quads, GlassesUiTheme.argb(rgb, opacity));
            return true;
        } finally {
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            GL11.glPopAttrib();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, previousTexture);
        }
    }

    /** Draw an untextured solid rectangle in the current GL matrix. */
    public static void drawSolidRect(Minecraft minecraft, float left, float top, float width, float height, int rgb,
        float alpha) {
        int previousTexture = previousTexture();
        GL11.glPushAttrib(ATTRIB_MASK);
        try {
            configureOverlay();
            float opacity = GlassesUiTheme.clamp01(alpha);
            if (!(width > 0.0F) || !(height > 0.0F) || opacity <= 0.0F) {
                return;
            }
            drawSolidGeometry(left, top, width, height, GlassesUiTheme.argb(rgb, opacity));
        } finally {
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            GL11.glPopAttrib();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, previousTexture);
        }
    }

    private static int previousTexture() {
        try {
            return GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        } catch (RuntimeException noContext) {
            return 0;
        }
    }

    private static void configureOverlay() {
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
    }

    private static void drawTexturedQuads(List<GlassesUiGeometry.Quad> quads, int color) {
        if (quads == null || quads.isEmpty()) {
            return;
        }
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        setColor(color);
        GL11.glBegin(GL11.GL_QUADS);
        for (GlassesUiGeometry.Quad quad : quads) {
            GL11.glTexCoord2f(quad.u0, quad.v0);
            GL11.glVertex2f(quad.x0, quad.y0);
            GL11.glTexCoord2f(quad.u0, quad.v1);
            GL11.glVertex2f(quad.x0, quad.y1);
            GL11.glTexCoord2f(quad.u1, quad.v1);
            GL11.glVertex2f(quad.x1, quad.y1);
            GL11.glTexCoord2f(quad.u1, quad.v0);
            GL11.glVertex2f(quad.x1, quad.y0);
        }
        GL11.glEnd();
    }

    /** Solid quad helper used inside an already configured overlay block; keeps texture enabled for later quads. */
    private static void drawSolidGeometry(float left, float top, float width, float height, int color) {
        if (!(width > 0.0F) || !(height > 0.0F)) {
            return;
        }
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        setColor(color);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glVertex2f(left, top);
        GL11.glVertex2f(left, top + height);
        GL11.glVertex2f(left + width, top + height);
        GL11.glVertex2f(left + width, top);
        GL11.glEnd();
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
    }

    private static void setColor(int argb) {
        GL11.glColor4f(
            ((argb >> 16) & 0xFF) / 255.0F,
            ((argb >> 8) & 0xFF) / 255.0F,
            (argb & 0xFF) / 255.0F,
            ((argb >>> 24) & 0xFF) / 255.0F);
    }
}
