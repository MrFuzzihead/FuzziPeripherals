package com.mrfuzzihead.fuzziperipherals.client.glasses;

import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesWidgetFocus;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesObjectEntry;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesPaint;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurfaceType;

/** Pure client-side widget text, state and colour resolution shared by rendering and unit tests. */
public final class GlassesWidgetAppearance {

    public static final int LABEL_COLOR = 0xFFFFFF;
    public static final int DISABLED_LABEL_COLOR = 0xA0A0A0;
    public static final int FOCUS_COLOR = 0xFF66CCFF;
    public static final int ACTIVE_COLOR = 0xFFFFFF;

    private GlassesWidgetAppearance() {}

    public static boolean isWidget(GlassesObjectEntry entry) {
        return entry != null
            && (entry.type == GlassesObjectEntry.BUTTON || entry.type == GlassesObjectEntry.TEXT_FIELD);
    }

    public static boolean isTextField(GlassesObjectEntry entry) {
        return entry != null && entry.type == GlassesObjectEntry.TEXT_FIELD;
    }

    /**
     * Resolve the visual state with fixed precedence: disabled, focused, pressed (local or server active), hovered,
     * normal. Local pressed and server active share the same pressed visual so a held click matches the server echo.
     */
    public static GlassesUiTheme.WidgetState resolveState(long terminalId, GlassesSurfaceType surfaceType,
        GlassesObjectEntry entry, GlassesWidgetFocus hovered, GlassesWidgetFocus pressed) {
        if (entry == null) {
            return GlassesUiTheme.WidgetState.NORMAL;
        }
        if (entry.disabled) {
            return GlassesUiTheme.WidgetState.DISABLED;
        }
        boolean focused = isFocused(terminalId, surfaceType, entry);
        boolean localPressed = pressed != null && pressed.matches(terminalId, surfaceType, entry.id);
        boolean active = isActive(terminalId, surfaceType, entry);
        if (entry.type == GlassesObjectEntry.BUTTON && (localPressed || active)) {
            // A focused button must still look pressed while clicked or activated from the keyboard.
            return GlassesUiTheme.WidgetState.PRESSED;
        }
        if (focused) {
            return GlassesUiTheme.WidgetState.FOCUSED;
        }
        if (localPressed || active) {
            return GlassesUiTheme.WidgetState.PRESSED;
        }
        if (hovered != null && hovered.matches(terminalId, surfaceType, entry.id)) {
            return GlassesUiTheme.WidgetState.HOVER;
        }
        return GlassesUiTheme.WidgetState.NORMAL;
    }

    /** Buttons only draw the outer focus ring when they are the focused, enabled state. */
    public static boolean showFocusRing(GlassesObjectEntry entry, GlassesUiTheme.WidgetState state) {
        return entry != null && entry.type == GlassesObjectEntry.BUTTON
            && !entry.disabled
            && state == GlassesUiTheme.WidgetState.FOCUSED;
    }

    /** Text fields show the placeholder only while enabled, unfocused and still displaying no text. */
    public static boolean showPlaceholder(GlassesObjectEntry entry, GlassesUiTheme.WidgetState state,
        String displayText) {
        if (!isTextField(entry) || entry.disabled) {
            return false;
        }
        if (state == GlassesUiTheme.WidgetState.DISABLED || state == GlassesUiTheme.WidgetState.FOCUSED) {
            return false;
        }
        return displayText == null || displayText.isEmpty();
    }

    /** Caret is visible for a focused, enabled text field and stays steady. */
    public static boolean showCaret(GlassesObjectEntry entry, GlassesUiTheme.WidgetState state) {
        return isTextField(entry) && !entry.disabled && state == GlassesUiTheme.WidgetState.FOCUSED;
    }

    /** Current text for a widget: the S2C field override wins over the snapshot value. */
    public static String displayText(long terminalId, GlassesSurfaceType surfaceType, GlassesObjectEntry entry) {
        if (entry == null) {
            return "";
        }
        if (entry.type == GlassesObjectEntry.TEXT_FIELD) {
            String stateText = ClientGlassesWidgetState.getText(terminalId, surfaceType, entry.id);
            if (stateText != null) {
                return stateText;
            }
        }
        return entry.text == null ? "" : entry.text;
    }

    public static boolean isFocused(long terminalId, GlassesSurfaceType surfaceType, GlassesObjectEntry entry) {
        return entry != null && ClientGlassesWidgetState.isFocused(terminalId, surfaceType, entry.id);
    }

    public static boolean isActive(long terminalId, GlassesSurfaceType surfaceType, GlassesObjectEntry entry) {
        return entry != null && ClientGlassesWidgetState.isActive(terminalId, surfaceType, entry.id);
    }

    public static int backgroundColor(GlassesObjectEntry entry, float inheritedOpacity) {
        if (entry == null) {
            return 0;
        }
        return GlassesPaint.argb(entry.color, GlassesPaint.opacity(entry, inheritedOpacity));
    }

    public static int labelColor(GlassesObjectEntry entry, float inheritedOpacity) {
        if (entry == null) {
            return 0;
        }
        float alpha = GlassesPaint.opacity(entry, inheritedOpacity);
        if (entry.disabled) {
            alpha *= 0.7F;
            return GlassesPaint.argb(DISABLED_LABEL_COLOR, alpha);
        }
        return GlassesPaint.argb(LABEL_COLOR, alpha);
    }

    /** Translucent dark overlay used to dim disabled widget backgrounds without changing the authored colour. */
    public static int disabledOverlayColor(GlassesObjectEntry entry, float inheritedOpacity) {
        if (entry == null || !entry.disabled) {
            return 0;
        }
        return GlassesPaint.argb(0x000000, GlassesPaint.opacity(entry, inheritedOpacity) * 0.45F);
    }

    public static int borderColor(long terminalId, GlassesSurfaceType surfaceType, GlassesObjectEntry entry,
        float inheritedOpacity) {
        if (entry == null) {
            return 0;
        }
        float alpha = GlassesPaint.opacity(entry, inheritedOpacity);
        if (isFocused(terminalId, surfaceType, entry)) {
            return GlassesPaint.argb(FOCUS_COLOR, alpha);
        }
        if (isActive(terminalId, surfaceType, entry)) {
            return GlassesPaint.argb(ACTIVE_COLOR, alpha);
        }
        return 0;
    }

    public static int activeOverlayColor(long terminalId, GlassesSurfaceType surfaceType, GlassesObjectEntry entry,
        float inheritedOpacity) {
        if (entry == null || !isActive(terminalId, surfaceType, entry) || isFocused(terminalId, surfaceType, entry)) {
            return 0;
        }
        return GlassesPaint.argb(ACTIVE_COLOR, GlassesPaint.opacity(entry, inheritedOpacity) * 0.2F);
    }
}
