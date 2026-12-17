package com.mrfuzzihead.fuzziperipherals.client.glasses;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesWidgetFocus;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurfaceType;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesWidgetStateMessage;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Minimal client-side widget focus, text and active state keyed by terminal and widget. */
@SideOnly(Side.CLIENT)
public final class ClientGlassesWidgetState {

    private static final Map<Long, GlassesWidgetFocus> FOCUS = new HashMap<>();
    private static final Map<WidgetKey, String> TEXTS = new HashMap<>();
    private static final Map<WidgetKey, Boolean> ACTIVE = new HashMap<>();

    private ClientGlassesWidgetState() {}

    public static synchronized void apply(GlassesWidgetStateMessage message) {
        if (message == null || message.getTerminalId() <= 0L) {
            return;
        }
        long terminalId = message.getTerminalId();
        GlassesSurfaceType surface = message.getSurfaceType();
        int widgetId = message.getWidgetId();
        WidgetKey key = new WidgetKey(terminalId, surface, widgetId);
        switch (message.getAction()) {
            case GlassesWidgetStateMessage.FOCUS:
                FOCUS.put(terminalId, new GlassesWidgetFocus(terminalId, surface, widgetId));
                break;
            case GlassesWidgetStateMessage.BLUR:
                GlassesWidgetFocus current = FOCUS.get(terminalId);
                if (current != null && current.matches(terminalId, surface, widgetId)) {
                    FOCUS.remove(terminalId);
                }
                break;
            case GlassesWidgetStateMessage.TEXT:
                TEXTS.put(key, message.getText());
                break;
            case GlassesWidgetStateMessage.ACTIVE:
                ACTIVE.put(key, message.isActive());
                break;
            default:
                break;
        }
    }

    public static synchronized GlassesWidgetFocus getFocus(long terminalId) {
        return FOCUS.get(terminalId);
    }

    public static synchronized int getFocusedWidgetId(long terminalId) {
        GlassesWidgetFocus focus = FOCUS.get(terminalId);
        return focus == null ? 0 : focus.getWidgetId();
    }

    /** Whether the focus for this terminal belongs to the given surface and widget. */
    public static synchronized boolean isFocused(long terminalId, GlassesSurfaceType surfaceType, int widgetId) {
        GlassesWidgetFocus focus = FOCUS.get(terminalId);
        return focus != null && focus.matches(terminalId, normalize(surfaceType), widgetId);
    }

    public static synchronized String getText(long terminalId, GlassesSurfaceType surfaceType, int widgetId) {
        return TEXTS.get(new WidgetKey(terminalId, normalize(surfaceType), widgetId));
    }

    public static synchronized boolean isActive(long terminalId, GlassesSurfaceType surfaceType, int widgetId) {
        Boolean active = ACTIVE.get(new WidgetKey(terminalId, normalize(surfaceType), widgetId));
        return active != null && active;
    }

    public static synchronized void clearWidget(long terminalId, GlassesSurfaceType surfaceType, int widgetId) {
        GlassesSurfaceType surface = normalize(surfaceType);
        WidgetKey key = new WidgetKey(terminalId, surface, widgetId);
        TEXTS.remove(key);
        ACTIVE.remove(key);
        GlassesWidgetFocus focus = FOCUS.get(terminalId);
        if (focus != null && focus.matches(terminalId, surface, widgetId)) {
            FOCUS.remove(terminalId);
        }
    }

    public static synchronized void clear(long terminalId) {
        FOCUS.remove(terminalId);
        Iterator<Map.Entry<WidgetKey, String>> textIterator = TEXTS.entrySet()
            .iterator();
        while (textIterator.hasNext()) {
            if (textIterator.next()
                .getKey().terminalId == terminalId) {
                textIterator.remove();
            }
        }
        Iterator<Map.Entry<WidgetKey, Boolean>> activeIterator = ACTIVE.entrySet()
            .iterator();
        while (activeIterator.hasNext()) {
            if (activeIterator.next()
                .getKey().terminalId == terminalId) {
                activeIterator.remove();
            }
        }
    }

    public static synchronized void clearAll() {
        FOCUS.clear();
        TEXTS.clear();
        ACTIVE.clear();
    }

    private static GlassesSurfaceType normalize(GlassesSurfaceType surfaceType) {
        return surfaceType == null ? GlassesSurfaceType.GLOBAL : surfaceType;
    }

    private static final class WidgetKey {

        private final long terminalId;
        private final GlassesSurfaceType surfaceType;
        private final int widgetId;

        private WidgetKey(long terminalId, GlassesSurfaceType surfaceType, int widgetId) {
            this.terminalId = terminalId;
            this.surfaceType = surfaceType;
            this.widgetId = widgetId;
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof WidgetKey)) {
                return false;
            }
            WidgetKey key = (WidgetKey) other;
            return terminalId == key.terminalId && widgetId == key.widgetId && surfaceType == key.surfaceType;
        }

        @Override
        public int hashCode() {
            int result = Long.hashCode(terminalId);
            result = 31 * result + surfaceType.hashCode();
            result = 31 * result + widgetId;
            return result;
        }
    }
}
