package com.mrfuzzihead.fuzziperipherals.content.glasses;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;

import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurfaceType;

/** Per-player widget focus, active widget and capture-active state for one glasses host. */
public final class GlassesWidgetState {

    private final Map<UUID, PlayerState> players = new HashMap<>();

    public synchronized GlassesWidgetFocus getFocus(EntityPlayerMP player) {
        PlayerState state = get(player);
        return state == null ? null : state.focus;
    }

    public synchronized void setFocus(EntityPlayerMP player, GlassesWidgetFocus focus) {
        PlayerState state = stateFor(player);
        if (state == null) {
            return;
        }
        state.focus = focus;
        prune(player, state);
    }

    public synchronized void clearFocus(EntityPlayerMP player) {
        PlayerState state = get(player);
        if (state == null) {
            return;
        }
        state.focus = null;
        prune(player, state);
    }

    public synchronized GlassesWidgetFocus getActive(EntityPlayerMP player) {
        PlayerState state = get(player);
        return state == null ? null : state.active;
    }

    public synchronized void setActive(EntityPlayerMP player, GlassesWidgetFocus active) {
        PlayerState state = stateFor(player);
        if (state == null) {
            return;
        }
        state.active = active;
        prune(player, state);
    }

    public synchronized void clearActive(EntityPlayerMP player) {
        PlayerState state = get(player);
        if (state == null) {
            return;
        }
        state.active = null;
        prune(player, state);
    }

    public synchronized boolean isCaptureActive(EntityPlayerMP player) {
        PlayerState state = get(player);
        return state != null && state.captureActive;
    }

    public synchronized void setCaptureActive(EntityPlayerMP player, boolean active) {
        PlayerState state = stateFor(player);
        if (state == null) {
            return;
        }
        state.captureActive = active;
        prune(player, state);
    }

    public synchronized void clearPlayer(EntityPlayerMP player) {
        UUID uuid = uuidOf(player);
        if (uuid != null) {
            players.remove(uuid);
        }
    }

    public synchronized void clearTerminal(long terminalId) {
        Iterator<Map.Entry<UUID, PlayerState>> iterator = players.entrySet()
            .iterator();
        while (iterator.hasNext()) {
            PlayerState state = iterator.next()
                .getValue();
            if (state.focus != null && state.focus.getTerminalId() == terminalId) {
                state.focus = null;
            }
            if (state.active != null && state.active.getTerminalId() == terminalId) {
                state.active = null;
            }
            if (state.focus == null && state.active == null && !state.captureActive) {
                iterator.remove();
            }
        }
    }

    public synchronized void clearWidget(GlassesSurfaceType surfaceType, int widgetId) {
        GlassesSurfaceType type = surfaceType == null ? GlassesSurfaceType.GLOBAL : surfaceType;
        Iterator<Map.Entry<UUID, PlayerState>> iterator = players.entrySet()
            .iterator();
        while (iterator.hasNext()) {
            PlayerState state = iterator.next()
                .getValue();
            if (matches(state.focus, type, widgetId)) {
                state.focus = null;
            }
            if (matches(state.active, type, widgetId)) {
                state.active = null;
            }
            if (state.focus == null && state.active == null && !state.captureActive) {
                iterator.remove();
            }
        }
    }

    public synchronized void clearAll() {
        players.clear();
    }

    private static boolean matches(GlassesWidgetFocus focus, GlassesSurfaceType surfaceType, int widgetId) {
        return focus != null && focus.getSurfaceType() == surfaceType && focus.getWidgetId() == widgetId;
    }

    private PlayerState get(EntityPlayerMP player) {
        UUID uuid = uuidOf(player);
        return uuid == null ? null : players.get(uuid);
    }

    private PlayerState stateFor(EntityPlayerMP player) {
        UUID uuid = uuidOf(player);
        if (uuid == null) {
            return null;
        }
        return players.computeIfAbsent(uuid, ignored -> new PlayerState());
    }

    private void prune(EntityPlayerMP player, PlayerState state) {
        if (state.focus == null && state.active == null && !state.captureActive) {
            UUID uuid = uuidOf(player);
            if (uuid != null) {
                players.remove(uuid);
            }
        }
    }

    private static UUID uuidOf(EntityPlayerMP player) {
        return player == null ? null : player.getUniqueID();
    }

    private static final class PlayerState {

        private GlassesWidgetFocus focus;
        private GlassesWidgetFocus active;
        private boolean captureActive;
    }
}
