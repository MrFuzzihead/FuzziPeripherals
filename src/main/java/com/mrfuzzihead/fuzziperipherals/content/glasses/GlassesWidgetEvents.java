package com.mrfuzzihead.fuzziperipherals.content.glasses;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.glasses.DisplayHost;
import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesHostRegistry;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.ButtonObject;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesDrawOrder;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesObject;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurface;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurfaceType;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.TextFieldObject;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.WidgetObject;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesNetwork;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesWidgetInputMessage;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesWidgetStateMessage;

import dan200.computercraft.api.lua.LuaException;

/** Authenticated, rate-limited interactive-widget input dispatch and state transitions. */
public final class GlassesWidgetEvents {

    private static final Map<UUID, Long> CAPTURE_ACTIVE = new HashMap<>();
    private static final Map<UUID, RateWindow> RATE = new HashMap<>();

    private GlassesWidgetEvents() {}

    public static void enqueue(EntityPlayerMP player, GlassesWidgetInputMessage message) {
        if (player == null || message == null || !Config.glassesWidgetsEnabled) {
            return;
        }
        GlassesCaptureEvents.enqueueWidget(player, message);
    }

    static void resetForTest() {
        CAPTURE_ACTIVE.clear();
        RATE.clear();
    }

    static void setCaptureActive(DisplayHost host, EntityPlayerMP player, long terminalId, boolean active) {
        UUID uuid = uuidOf(player);
        if (uuid == null) {
            return;
        }
        if (active) {
            CAPTURE_ACTIVE.put(uuid, terminalId);
        } else {
            CAPTURE_ACTIVE.remove(uuid);
        }
        if (host != null) {
            host.setWidgetCaptureActive(player, active);
        }
    }

    static void clearPlayerState(DisplayHost host, EntityPlayerMP player, long terminalId) {
        UUID uuid = uuidOf(player);
        if (uuid != null) {
            Long activeTerminal = CAPTURE_ACTIVE.get(uuid);
            if (activeTerminal != null && (terminalId <= 0L || activeTerminal == terminalId)) {
                CAPTURE_ACTIVE.remove(uuid);
            }
        }
        if (host != null) {
            DisplayHost current = host;
            GlassesWidgetFocus focus = current.getWidgetFocus(player);
            GlassesWidgetFocus active = current.getActiveWidget(player);
            if (focus != null) {
                sendState(
                    player,
                    focus.getTerminalId(),
                    GlassesWidgetStateMessage.BLUR,
                    focus.getSurfaceType(),
                    focus.getWidgetId(),
                    false,
                    "");
            }
            if (active != null) {
                sendState(
                    player,
                    active.getTerminalId(),
                    GlassesWidgetStateMessage.ACTIVE,
                    active.getSurfaceType(),
                    active.getWidgetId(),
                    false,
                    "");
            }
            current.clearPlayerWidgetState(player);
        }
    }

    static void clearTerminal(long terminalId, DisplayHost host) {
        if (terminalId > 0L) {
            Iterator<Map.Entry<UUID, Long>> iterator = CAPTURE_ACTIVE.entrySet()
                .iterator();
            while (iterator.hasNext()) {
                if (iterator.next()
                    .getValue() == terminalId) {
                    iterator.remove();
                }
            }
        }
        if (host != null) {
            host.clearWidgetState();
        }
    }

    public static void clearPlayerState(EntityPlayerMP player) {
        UUID uuid = uuidOf(player);
        if (uuid != null) {
            CAPTURE_ACTIVE.remove(uuid);
            RATE.remove(uuid);
        }
    }

    private static boolean isCaptureActive(EntityPlayerMP player, long terminalId) {
        UUID uuid = uuidOf(player);
        if (uuid == null) {
            return false;
        }
        Long active = CAPTURE_ACTIVE.get(uuid);
        return active != null && active == terminalId;
    }

    private static boolean allow(EntityPlayerMP player) {
        UUID uuid = uuidOf(player);
        if (uuid == null) {
            return false;
        }
        long now = System.currentTimeMillis();
        RateWindow window = RATE.computeIfAbsent(uuid, ignored -> new RateWindow());
        if (window.start == 0L || now < window.start || now - window.start >= 1000L) {
            window.start = now;
            window.count = 0;
        }
        int limit = Math.max(1, Config.glassesMaxWidgetInputsPerSecond);
        if (window.count >= limit) {
            return false;
        }
        window.count++;
        return true;
    }

    static void dispatch(EntityPlayerMP player, GlassesWidgetInputMessage message) {
        if (player == null || message == null || !Config.glassesWidgetsEnabled) {
            return;
        }
        long terminalId = message.getTerminalId();
        if (!GlassesCaptureEvents.isAuthorized(player, terminalId)) {
            return;
        }
        DisplayHost host = GlassesHostRegistry.get(terminalId);
        if (host == null || !host.acceptsUser(player)) {
            return;
        }
        if (!isCaptureActive(player, terminalId)) {
            return;
        }
        if (!allow(player)) {
            return;
        }
        switch (message.getAction()) {
            case GlassesWidgetInputMessage.CLICK:
                handleClick(host, player, message);
                break;
            case GlassesWidgetInputMessage.FOCUS:
                handleFocus(host, player, message);
                break;
            case GlassesWidgetInputMessage.BLUR:
                handleBlur(host, player, message);
                break;
            case GlassesWidgetInputMessage.TEXT:
                handleText(host, player, message);
                break;
            case GlassesWidgetInputMessage.SUBMIT:
                handleSubmit(host, player, message);
                break;
            case GlassesWidgetInputMessage.RELEASE:
                handleRelease(host, player, message);
                break;
            case GlassesWidgetInputMessage.ACTIVATE:
                handleActivate(host, player, message);
                break;
            default:
                break;
        }
    }

    private static void handleClick(DisplayHost host, EntityPlayerMP player, GlassesWidgetInputMessage message) {
        long terminalId = message.getTerminalId();
        int[] resolution = GlassesResolutionCache.get(player, terminalId);
        int actualWidth = resolution == null ? 0 : resolution[0];
        int actualHeight = resolution == null ? 0 : resolution[1];
        GlassesObject hit = null;
        GlassesSurface hitSurface = null;
        for (GlassesSurface surface : GlassesDrawOrder.surfacesInDrawOrder(host.getSurfaces(player))) {
            GlassesObject candidate = surface
                .findHit(message.getMouseX(), message.getMouseY(), actualWidth, actualHeight);
            if (candidate != null) {
                hit = candidate;
                hitSurface = surface;
            }
        }
        if (!(hit instanceof WidgetObject) || hitSurface == null) {
            return;
        }
        WidgetObject widget = (WidgetObject) hit;
        if (widget.isDisabled()) {
            return;
        }
        GlassesSurfaceType surfaceType = hitSurface.getType();
        int widgetId = widget.getId();
        GlassesWidgetFocus target = new GlassesWidgetFocus(terminalId, surfaceType, widgetId);
        host.setActiveWidget(player, target);
        sendState(player, terminalId, GlassesWidgetStateMessage.ACTIVE, surfaceType, widgetId, true, "");
        queueWidgetEvent(
            host,
            "glasses_widget_click",
            player,
            terminalId,
            widgetId,
            surfaceType,
            widgetTypeName(widget),
            message.getMouseX(),
            message.getMouseY(),
            message.getButton());
        if (widget instanceof TextFieldObject) {
            applyFocus(host, player, target, true);
        }
    }

    private static void handleFocus(DisplayHost host, EntityPlayerMP player, GlassesWidgetInputMessage message) {
        WidgetObject widget = findWidget(host, player, message.getSurfaceType(), message.getWidgetId());
        if (widget == null || widget.isDisabled()) {
            return;
        }
        GlassesWidgetFocus target = new GlassesWidgetFocus(
            message.getTerminalId(),
            message.getSurfaceType(),
            message.getWidgetId());
        applyFocus(host, player, target, true);
    }

    private static void applyFocus(DisplayHost host, EntityPlayerMP player, GlassesWidgetFocus target,
        boolean emitEvents) {
        GlassesWidgetFocus current = host.getWidgetFocus(player);
        if (current != null && current.equals(target)) {
            return;
        }
        if (current != null) {
            blurFocus(host, player, current, emitEvents);
        }
        host.setWidgetFocus(player, target);
        sendState(
            player,
            target.getTerminalId(),
            GlassesWidgetStateMessage.FOCUS,
            target.getSurfaceType(),
            target.getWidgetId(),
            false,
            "");
        if (emitEvents) {
            queueWidgetEvent(
                host,
                "glasses_widget_focus",
                player,
                target.getTerminalId(),
                target.getWidgetId(),
                target.getSurfaceType(),
                widgetTypeFor(host, player, target));
        }
    }

    private static void handleBlur(DisplayHost host, EntityPlayerMP player, GlassesWidgetInputMessage message) {
        GlassesWidgetFocus current = host.getWidgetFocus(player);
        if (current == null) {
            return;
        }
        if (message.getWidgetId() > 0
            && !current.matches(message.getTerminalId(), message.getSurfaceType(), message.getWidgetId())) {
            return;
        }
        blurFocus(host, player, current, true);
    }

    private static void blurFocus(DisplayHost host, EntityPlayerMP player, GlassesWidgetFocus focus,
        boolean emitEvents) {
        String widgetType = widgetTypeFor(host, player, focus);
        host.clearWidgetFocus(player);
        GlassesWidgetFocus active = host.getActiveWidget(player);
        if (active != null && active.equals(focus)) {
            host.clearActiveWidget(player);
            sendState(
                player,
                focus.getTerminalId(),
                GlassesWidgetStateMessage.ACTIVE,
                focus.getSurfaceType(),
                focus.getWidgetId(),
                false,
                "");
        }
        sendState(
            player,
            focus.getTerminalId(),
            GlassesWidgetStateMessage.BLUR,
            focus.getSurfaceType(),
            focus.getWidgetId(),
            false,
            "");
        if (emitEvents) {
            queueWidgetEvent(
                host,
                "glasses_widget_blur",
                player,
                focus.getTerminalId(),
                focus.getWidgetId(),
                focus.getSurfaceType(),
                widgetType);
        }
    }

    private static void handleText(DisplayHost host, EntityPlayerMP player, GlassesWidgetInputMessage message) {
        GlassesWidgetFocus focus = requireFocus(host, player, message);
        if (focus == null) {
            return;
        }
        WidgetObject widget = findWidget(host, player, message.getSurfaceType(), message.getWidgetId());
        if (!(widget instanceof TextFieldObject) || widget.isDisabled()) {
            return;
        }
        TextFieldObject field = (TextFieldObject) widget;
        String text = message.getText() == null ? "" : message.getText();
        if (text.codePointCount(0, text.length()) > Math.max(1, Config.glassesMaxWidgetTextLength)) {
            return;
        }
        try {
            field.setText(text);
        } catch (LuaException rejected) {
            return;
        }
        sendState(
            player,
            message.getTerminalId(),
            GlassesWidgetStateMessage.TEXT,
            message.getSurfaceType(),
            message.getWidgetId(),
            false,
            field.getText());
        queueWidgetEvent(
            host,
            "glasses_widget_text",
            player,
            message.getTerminalId(),
            message.getWidgetId(),
            message.getSurfaceType(),
            field.getText());
    }

    private static void handleSubmit(DisplayHost host, EntityPlayerMP player, GlassesWidgetInputMessage message) {
        if (requireFocus(host, player, message) == null) {
            return;
        }
        WidgetObject widget = findWidget(host, player, message.getSurfaceType(), message.getWidgetId());
        if (!(widget instanceof TextFieldObject) || widget.isDisabled()) {
            return;
        }
        TextFieldObject field = (TextFieldObject) widget;
        queueWidgetEvent(
            host,
            "glasses_widget_submit",
            player,
            message.getTerminalId(),
            message.getWidgetId(),
            message.getSurfaceType(),
            field.getText());
    }

    private static void handleActivate(DisplayHost host, EntityPlayerMP player, GlassesWidgetInputMessage message) {
        if (requireFocus(host, player, message) == null) {
            return;
        }
        WidgetObject widget = findWidget(host, player, message.getSurfaceType(), message.getWidgetId());
        if (!(widget instanceof ButtonObject) || widget.isDisabled()) {
            return;
        }
        long terminalId = message.getTerminalId();
        GlassesSurfaceType surfaceType = message.getSurfaceType();
        int widgetId = message.getWidgetId();
        GlassesWidgetFocus target = new GlassesWidgetFocus(terminalId, surfaceType, widgetId);
        host.setActiveWidget(player, target);
        sendState(player, terminalId, GlassesWidgetStateMessage.ACTIVE, surfaceType, widgetId, true, "");
        queueWidgetEvent(
            host,
            "glasses_widget_click",
            player,
            terminalId,
            widgetId,
            surfaceType,
            "button",
            message.getMouseX(),
            message.getMouseY(),
            message.getButton());
        host.clearActiveWidget(player);
        sendState(player, terminalId, GlassesWidgetStateMessage.ACTIVE, surfaceType, widgetId, false, "");
    }

    private static void handleRelease(DisplayHost host, EntityPlayerMP player, GlassesWidgetInputMessage message) {
        GlassesWidgetFocus active = host.getActiveWidget(player);
        if (active == null) {
            return;
        }
        host.clearActiveWidget(player);
        sendState(
            player,
            active.getTerminalId(),
            GlassesWidgetStateMessage.ACTIVE,
            active.getSurfaceType(),
            active.getWidgetId(),
            false,
            "");
    }

    private static GlassesWidgetFocus requireFocus(DisplayHost host, EntityPlayerMP player,
        GlassesWidgetInputMessage message) {
        GlassesWidgetFocus focus = host.getWidgetFocus(player);
        if (focus == null || !focus.matches(message.getTerminalId(), message.getSurfaceType(), message.getWidgetId())) {
            return null;
        }
        return focus;
    }

    private static WidgetObject findWidget(DisplayHost host, EntityPlayerMP player, GlassesSurfaceType surfaceType,
        int widgetId) {
        if (widgetId <= 0) {
            return null;
        }
        GlassesSurface surface = surfaceFor(host, player, surfaceType);
        if (surface == null) {
            return null;
        }
        GlassesObject object = surface.getById(widgetId);
        return object instanceof WidgetObject ? (WidgetObject) object : null;
    }

    private static GlassesSurface surfaceFor(DisplayHost host, EntityPlayerMP player, GlassesSurfaceType surfaceType) {
        GlassesSurfaceType wanted = surfaceType == null ? GlassesSurfaceType.GLOBAL : surfaceType;
        if (host == null) {
            return null;
        }
        for (GlassesSurface surface : host.getSurfaces(player)) {
            if (surface != null && surface.getType() == wanted) {
                return surface;
            }
        }
        return null;
    }

    private static String widgetTypeFor(DisplayHost host, EntityPlayerMP player, GlassesWidgetFocus focus) {
        WidgetObject widget = findWidget(host, player, focus.getSurfaceType(), focus.getWidgetId());
        return widget == null ? "widget" : widgetTypeName(widget);
    }

    private static String widgetTypeName(WidgetObject widget) {
        if (widget instanceof ButtonObject) {
            return "button";
        }
        if (widget instanceof TextFieldObject) {
            return "text_field";
        }
        return "widget";
    }

    private static void queueWidgetEvent(DisplayHost host, String event, EntityPlayerMP player, long terminalId,
        int widgetId, GlassesSurfaceType surfaceType, Object... tail) {
        if (host == null || player == null) {
            return;
        }
        Object[] args = new Object[5 + tail.length];
        args[0] = TerminalId.format(terminalId);
        args[1] = player.getCommandSenderName();
        UUID uuid = player.getUniqueID();
        args[2] = uuid == null ? "" : uuid.toString();
        args[3] = widgetId;
        args[4] = (surfaceType == null ? GlassesSurfaceType.GLOBAL : surfaceType).name()
            .toLowerCase(java.util.Locale.ROOT);
        System.arraycopy(tail, 0, args, 5, tail.length);
        try {
            host.queueInput(event, args);
        } catch (RuntimeException ignored) {
            // A host/computer teardown must not break the server input tick.
        }
    }

    /** Broadcast focus/blur transitions after an authorized script-side focus change. */
    static void applyScriptFocus(DisplayHost host, EntityPlayerMP player, GlassesWidgetFocus target) {
        applyFocus(host, player, target, true);
    }

    static void applyScriptBlur(DisplayHost host, EntityPlayerMP player) {
        GlassesWidgetFocus current = host.getWidgetFocus(player);
        if (current != null) {
            blurFocus(host, player, current, true);
        } else {
            host.clearWidgetFocus(player);
        }
    }

    private static void sendState(EntityPlayerMP player, long terminalId, int action, GlassesSurfaceType surfaceType,
        int widgetId, boolean active, String text) {
        if (player == null || terminalId <= 0L || widgetId <= 0) {
            return;
        }
        try {
            if (player.playerNetServerHandler != null) {
                GlassesNetwork.sendWidgetState(player, terminalId, action, surfaceType, widgetId, active, text);
            }
        } catch (RuntimeException ignored) {
            // State broadcasts must never break input dispatch.
        }
    }

    private static UUID uuidOf(EntityPlayerMP player) {
        return player == null ? null : player.getUniqueID();
    }

    private static final class RateWindow {

        private long start;
        private int count;
    }
}
