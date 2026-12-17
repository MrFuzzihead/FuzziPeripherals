package com.mrfuzzihead.fuzziperipherals.client.glasses;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Atlas-backed capture-screen header, status, hint and close button drawn above the overlay surface. */
@SideOnly(Side.CLIENT)
public final class GlassesCaptureChromeRenderer {

    private static final int FALLBACK_HEADER_COLOR = 0x0D131C;
    private static final int FALLBACK_CLOSE_COLOR = 0x151E2A;
    private static final int FALLBACK_CLOSE_HOVER_COLOR = 0x263447;

    private GlassesCaptureChromeRenderer() {}

    public static void render(Minecraft minecraft, FontRenderer font, int screenWidth, int screenHeight,
        boolean editing, boolean widgetsEnabled, boolean closeHovered) {
        if (font == null) {
            return;
        }
        GlassesCaptureLayout.Rect header = GlassesCaptureLayout.header(screenWidth, screenHeight);
        if (!header.hasArea()) {
            return;
        }
        float headerWidth = header.width();
        float headerHeight = header.height();
        boolean panelDrawn = GlassesUiRenderer.drawPanel(
            minecraft,
            GlassesUiTheme.Region.PANEL_HEADER,
            header.left,
            header.top,
            headerWidth,
            headerHeight,
            0xFFFFFF,
            0.96F);
        if (!panelDrawn) {
            GlassesUiRenderer.drawSolidRect(
                minecraft,
                header.left,
                header.top,
                headerWidth,
                headerHeight,
                FALLBACK_HEADER_COLOR,
                0.92F);
        }

        GlassesCaptureLayout.Rect accent = GlassesCaptureLayout.accentMark(screenWidth, screenHeight);
        if (accent.hasArea()) {
            GlassesUiRenderer.drawSolidRect(
                minecraft,
                accent.left,
                accent.top,
                accent.width(),
                accent.height(),
                GlassesUiTheme.accentColor(GlassesUiTheme.DEFAULT_ACCENT),
                0.95F);
        }

        float contentRight = GlassesCaptureLayout.contentRight(screenWidth, screenHeight);
        int textY = Math.round(header.top + Math.max(0.0F, (headerHeight - font.FONT_HEIGHT) / 2.0F));
        float cursorX = accent.hasArea() ? accent.right + 3.0F : header.left + 4.0F;

        float iconSize = Math.max(0.0F, Math.min(8.0F, headerHeight - 4.0F));
        if (iconSize >= 4.0F && cursorX + iconSize <= contentRight) {
            float iconY = header.top + (headerHeight - iconSize) / 2.0F;
            if (!GlassesUiRenderer.drawIcon(
                minecraft,
                GlassesUiTheme.Region.ICON_GLASSES,
                cursorX,
                iconY,
                iconSize,
                iconSize,
                GlassesUiTheme.TITLE_COLOR,
                1.0F)) {
                GlassesUiRenderer.drawSolidRect(
                    minecraft,
                    cursorX + 1.0F,
                    iconY + 1.0F,
                    Math.max(1.0F, iconSize - 2.0F),
                    Math.max(1.0F, iconSize * 0.5F),
                    GlassesUiTheme.TITLE_COLOR,
                    0.85F);
            }
            cursorX += iconSize + 2.0F;
        }

        String title = GlassesUiRenderer.localize("glasses.capture.title", "Glasses Capture");
        int titleWidth = (int) Math.floor(contentRight - cursorX);
        if (titleWidth > 0) {
            String shownTitle = font.trimStringToWidth(title, titleWidth);
            if (!shownTitle.isEmpty()) {
                drawLabel(font, shownTitle, cursorX, textY, GlassesUiTheme.TITLE_COLOR);
                cursorX += font.getStringWidth(shownTitle);
            }
        }

        int statusRgb = editing ? GlassesUiTheme.STATUS_EDIT_COLOR : GlassesUiTheme.STATUS_LIVE_COLOR;
        String statusText = editing ? GlassesUiRenderer.localize("glasses.capture.edit", "EDIT")
            : GlassesUiRenderer.localize("glasses.capture.live", "LIVE");
        float statusStart = cursorX + 5.0F;
        float statusWidth = 6.0F + 2.0F + font.getStringWidth(statusText);
        if (cursorX > header.left && statusStart + statusWidth <= contentRight) {
            float dotSize = 8.0F;
            float dotY = header.top + (headerHeight - dotSize) / 2.0F;
            if (!GlassesUiRenderer.drawIcon(
                minecraft,
                GlassesUiTheme.Region.STATUS_DOT,
                statusStart,
                dotY,
                dotSize,
                dotSize,
                statusRgb,
                1.0F)) {
                GlassesUiRenderer.drawSolidRect(
                    minecraft,
                    statusStart + 1.0F,
                    dotY + 1.0F,
                    Math.max(1.0F, dotSize - 2.0F),
                    Math.max(1.0F, dotSize - 2.0F),
                    statusRgb,
                    0.95F);
            }
            drawLabel(font, statusText, statusStart + 8.0F, textY, statusRgb);
            cursorX = statusStart + statusWidth;
        }

        String hint;
        if (editing) {
            hint = GlassesUiRenderer.localize("glasses.capture.hintEdit", "Type to edit, Enter submits");
        } else if (widgetsEnabled) {
            hint = GlassesUiRenderer.localize("glasses.capture.hintWidgets", "Click a widget or type to edit");
        } else {
            hint = GlassesUiRenderer.localize("glasses.capture.hintPlain", "Keyboard and mouse input active");
        }
        float hintStart = cursorX + (cursorX > header.left ? 6.0F : 0.0F);
        float hintAvailable = contentRight - hintStart;
        if (hintAvailable >= 12.0F) {
            String shownHint = font.trimStringToWidth(hint, (int) Math.floor(hintAvailable));
            if (!shownHint.isEmpty()) {
                drawLabel(font, shownHint, hintStart, textY, GlassesUiTheme.HINT_COLOR);
            }
        }

        GlassesCaptureLayout.Rect close = GlassesCaptureLayout.closeButton(screenWidth, screenHeight);
        if (close.hasArea()) {
            GlassesUiTheme.WidgetState closeState = closeHovered ? GlassesUiTheme.WidgetState.HOVER
                : GlassesUiTheme.WidgetState.NORMAL;
            boolean closeDrawn = GlassesUiRenderer.drawPanel(
                minecraft,
                GlassesUiTheme.regionForState(closeState, false),
                close.left,
                close.top,
                close.width(),
                close.height(),
                0xFFFFFF,
                1.0F);
            if (!closeDrawn) {
                GlassesUiRenderer.drawSolidRect(
                    minecraft,
                    close.left,
                    close.top,
                    close.width(),
                    close.height(),
                    closeHovered ? FALLBACK_CLOSE_HOVER_COLOR : FALLBACK_CLOSE_COLOR,
                    0.96F);
            }
            int closeAccent = GlassesUiTheme
                .accentForState(GlassesUiTheme.accentColor(GlassesUiTheme.DEFAULT_ACCENT), closeState);
            float barInset = Math.min(3.0F, close.width() * 0.12F);
            float barWidth = close.width() - barInset * 2.0F;
            if (barWidth > 0.0F && close.height() >= 6.0F) {
                float barTop = Math.max(close.top, close.bottom - 1.5F);
                GlassesUiRenderer.drawSolidRect(
                    minecraft,
                    close.left + barInset,
                    barTop,
                    barWidth,
                    Math.max(0.5F, close.bottom - barTop - 0.25F),
                    closeAccent,
                    0.95F);
            }
            String closeLabel = GlassesUiRenderer.localize("glasses.capture.close", "Esc: Close");
            float padding = GlassesUiGeometry.horizontalPadding(close.width());
            int maxLabelWidth = Math.max(0, (int) Math.floor(GlassesUiGeometry.textMaxWidth(close.width(), padding)));
            String shownClose = font.trimStringToWidth(closeLabel, maxLabelWidth);
            if (!shownClose.isEmpty()) {
                float labelX = close.left + (close.width() - font.getStringWidth(shownClose)) / 2.0F;
                float labelY = close.top + Math.max(0.0F, (close.height() - font.FONT_HEIGHT) / 2.0F);
                int labelColor = closeHovered ? GlassesUiTheme.LABEL_HOVER : GlassesUiTheme.LABEL_NORMAL;
                drawLabel(font, shownClose, labelX, Math.round(labelY), labelColor);
            }
        }
    }

    private static void drawLabel(FontRenderer font, String text, float x, int y, int rgb) {
        font.drawStringWithShadow(text, Math.round(x), y, GlassesUiTheme.argb(rgb, 1.0F));
    }
}
