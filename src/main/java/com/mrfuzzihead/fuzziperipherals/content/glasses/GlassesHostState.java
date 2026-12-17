package com.mrfuzzihead.fuzziperipherals.content.glasses;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.entity.player.EntityPlayerMP;

import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesMessage;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurface;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurfaceType;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesHudConfigMessage;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesNetwork;

/**
 * Surface, private-surface, message and passive-HUD state shared by every glasses host.
 *
 * <p>
 * The debug host and the computer-bound host differ only in how they resolve a terminal id and a set of wearers.
 * Everything that is keyed by the terminal lives here so the two hosts cannot drift apart. The server thread owns
 * the instance; the collections still tolerate a snapshot request racing a teardown.
 * </p>
 */
public final class GlassesHostState {

    private final Map<UUID, GlassesSurface> privateSurfaces = new ConcurrentHashMap<>();
    private final GlassesMessageQueue messageQueue = new GlassesMessageQueue();
    private final GlassesWidgetState widgetState = new GlassesWidgetState();
    private long terminalId;
    private int revision;
    private GlassesSurface globalSurface;
    private int hudBackground;
    private float hudBackgroundAlpha;
    private boolean hudVisible;

    public GlassesHostState(long terminalId) {
        this.terminalId = terminalId;
    }

    public synchronized long getTerminalId() {
        return terminalId;
    }

    /** Adopt a new terminal, dropping every surface and passive-HUD value owned by the previous one. */
    public synchronized void setTerminalId(long terminalId) {
        if (this.terminalId == terminalId) {
            return;
        }
        this.terminalId = terminalId;
        clearState();
    }

    /** Force a fresh session: always rebuilds the global surface, even when the terminal id is unchanged. */
    public synchronized void reset(long terminalId, int revision) {
        clearState();
        this.terminalId = terminalId;
        this.revision = revision;
    }

    public synchronized int getRevision() {
        return revision;
    }

    public synchronized void setRevision(int revision) {
        this.revision = revision;
    }

    public synchronized GlassesSurface getGlobalSurface() {
        if (globalSurface == null) {
            globalSurface = newSurface(GlassesSurfaceType.GLOBAL, null);
        }
        return globalSurface;
    }

    private GlassesSurface newSurface(GlassesSurfaceType type, UUID owner) {
        GlassesSurface surface = new GlassesSurface(terminalId, type, owner);
        surface.setRemovalListener(widgetId -> widgetState.clearWidget(type, widgetId));
        return surface;
    }

    public GlassesSurface getPrivateSurface(EntityPlayerMP player) {
        if (player == null) {
            return null;
        }
        UUID uuid = player.getUniqueID();
        if (uuid == null) {
            return null;
        }
        return privateSurfaces.computeIfAbsent(uuid, key -> newSurface(GlassesSurfaceType.PRIVATE, key));
    }

    public List<GlassesSurface> getSurfaces(EntityPlayerMP player) {
        List<GlassesSurface> result = new ArrayList<>(2);
        result.add(getGlobalSurface());
        GlassesSurface privateSurface = getPrivateSurface(player);
        if (privateSurface != null) {
            result.add(privateSurface);
        }
        return result;
    }

    public synchronized int addMessage(String text, int color, float alpha, int createdTick) {
        return messageQueue.add(text, color, alpha, createdTick);
    }

    public synchronized List<GlassesMessage> getMessages() {
        return messageQueue.snapshot();
    }

    public synchronized int getMessageRevision() {
        return messageQueue.getRevision();
    }

    public synchronized void clearMessages() {
        messageQueue.clear();
    }

    public synchronized int getHudBackground() {
        return hudBackground;
    }

    public synchronized float getHudBackgroundAlpha() {
        return hudBackgroundAlpha;
    }

    public synchronized boolean isHudVisible() {
        return hudVisible;
    }

    public synchronized void setHudBackground(int color, float alpha) {
        hudBackground = color & 0xFFFFFF;
        hudBackgroundAlpha = Math.max(0.0F, Math.min(1.0F, alpha));
    }

    public synchronized void setHudVisible(boolean visible) {
        hudVisible = visible;
    }

    /** Clears queued messages, passive-HUD values and transient widget state; surfaces survive. */
    public synchronized void resetPassiveHud() {
        messageQueue.clear();
        hudBackground = 0;
        hudBackgroundAlpha = 0.0F;
        hudVisible = false;
        widgetState.clearAll();
    }

    /** Clears surfaces, messages, passive HUD and transient widget state. Call when a session ends. */
    public synchronized void clearState() {
        globalSurface = null;
        privateSurfaces.clear();
        revision = 0;
        resetPassiveHud();
    }

    public synchronized GlassesWidgetFocus getWidgetFocus(EntityPlayerMP player) {
        return widgetState.getFocus(player);
    }

    public synchronized void setWidgetFocus(EntityPlayerMP player, GlassesWidgetFocus focus) {
        widgetState.setFocus(player, focus);
    }

    public synchronized void clearWidgetFocus(EntityPlayerMP player) {
        widgetState.clearFocus(player);
    }

    public synchronized GlassesWidgetFocus getActiveWidget(EntityPlayerMP player) {
        return widgetState.getActive(player);
    }

    public synchronized void setActiveWidget(EntityPlayerMP player, GlassesWidgetFocus active) {
        widgetState.setActive(player, active);
    }

    public synchronized void clearActiveWidget(EntityPlayerMP player) {
        widgetState.clearActive(player);
    }

    public synchronized boolean isWidgetCaptureActive(EntityPlayerMP player) {
        return widgetState.isCaptureActive(player);
    }

    public synchronized void setWidgetCaptureActive(EntityPlayerMP player, boolean active) {
        widgetState.setCaptureActive(player, active);
    }

    public synchronized void clearPlayerWidgetState(EntityPlayerMP player) {
        widgetState.clearPlayer(player);
    }

    public synchronized void clearWidgetState() {
        widgetState.clearAll();
    }

    public synchronized void clearWidget(GlassesSurfaceType type, int widgetId) {
        widgetState.clearWidget(type, widgetId);
    }

    public void sendSnapshot(EntityPlayerMP player) {
        if (!canSend(player)) {
            return;
        }
        long currentTerminal = getTerminalId();
        if (currentTerminal <= 0L) {
            return;
        }
        GlassesSurface global = getGlobalSurface();
        sendSurface(player, currentTerminal, global, nextRevision());
        GlassesSurface privateSurface = getPrivateSurface(player);
        if (privateSurface != null) {
            sendSurface(player, currentTerminal, privateSurface, privateSurface.nextRevision());
        }
        sendMessages(player, currentTerminal);
        sendHudConfig(player, currentTerminal);
    }

    /** Sends only the passive-HUD configuration, as the debug host does on user attach. */
    public void sendHudConfig(EntityPlayerMP player) {
        long currentTerminal = getTerminalId();
        if (!canSend(player) || currentTerminal <= 0L) {
            return;
        }
        sendHudConfig(player, currentTerminal);
    }

    /** Sends a clear packet for the session's terminal; does nothing when no session exists. */
    public void sendClear(EntityPlayerMP player) {
        long currentTerminal = getTerminalId();
        if (canSend(player) && currentTerminal > 0L) {
            GlassesNetwork.sendClear(player, currentTerminal);
        }
    }

    /** A player without a network handler (fake player, disconnecting player) cannot receive packets. */
    private static boolean canSend(EntityPlayerMP player) {
        return player != null && player.playerNetServerHandler != null;
    }

    public synchronized int nextRevision() {
        return ++revision;
    }

    private void sendMessages(EntityPlayerMP player, long currentTerminal) {
        try {
            GlassesNetwork.sendMessages(player, currentTerminal, messageQueue.getRevision(), messageQueue.snapshot());
        } catch (RuntimeException ignored) {
            // A message snapshot must never break the surface snapshot path.
        }
    }

    private void sendHudConfig(EntityPlayerMP player, long currentTerminal) {
        try {
            GlassesNetwork.sendHudConfig(
                player,
                currentTerminal,
                GlassesHudConfigMessage.BACKGROUND,
                hudBackground,
                Math.round(hudBackgroundAlpha * 255.0F),
                0);
            GlassesNetwork
                .sendHudConfig(player, currentTerminal, GlassesHudConfigMessage.VISIBLE, 0, 0, hudVisible ? 1 : 0);
        } catch (RuntimeException ignored) {
            // A HUD config must never break the surface snapshot path.
        }
    }

    private void sendSurface(EntityPlayerMP player, long currentTerminal, GlassesSurface surface, int surfaceRevision) {
        try {
            GlassesNetwork.sendTypedSnapshot(player, currentTerminal, surface.getType(), surfaceRevision, surface);
        } catch (RuntimeException e) {
            GlassesNetwork.sendClear(player, currentTerminal);
        }
    }
}
