package com.mrfuzzihead.fuzziperipherals.client.glasses;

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
