package com.mrfuzzihead.fuzziperipherals.api.glasses;

import java.util.Collections;
import java.util.List;

import net.minecraft.entity.player.EntityPlayerMP;

import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesWidgetFocus;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurface;

import dan200.computercraft.api.peripheral.IComputerAccess;

/**
 * Host abstraction for a glasses terminal. The debug block is the first implementation; a computer-bound host can
 * replace it without changing surface, packet or client code.
 */
public interface DisplayHost {

    long getTerminalId();

    /**
     * Terminal id for script-visible reads. A host whose terminal depends on a lazily resolved binding refreshes
     * here; the debug host keeps the plain id.
     */
    default long resolveTerminalId() {
        return getTerminalId();
    }

    GlassesSurface getSurface();

    default GlassesSurface getGlobalSurface() {
        return getSurface();
    }

    default GlassesSurface getPrivateSurface(EntityPlayerMP player) {
        return null;
    }

    /**
     * Whether this host accepts the player as a local user. The debug host accepts any player for development and
     * test compatibility; a computer-bound host requires the player to be one of its resolved users and to wear an
     * item bound to its computer id.
     */
    default boolean acceptsUser(EntityPlayerMP player) {
        return true;
    }

    default List<GlassesSurface> getSurfaces(EntityPlayerMP player) {
        GlassesSurface global = getGlobalSurface();
        GlassesSurface privateSurface = getPrivateSurface(player);
        if (privateSurface == null) {
            return Collections.singletonList(global);
        }
        return java.util.Arrays.asList(global, privateSurface);
    }

    default void addComputer(IComputerAccess computer) {}

    default void removeComputer(IComputerAccess computer) {}

    default void onUserAttached(EntityPlayerMP player) {}

    default void onUserDetached(EntityPlayerMP player) {}

    default void queueInput(String event, Object[] args) {}

    /** Adds a passive HUD message. Returns the new message id, or 0 when rejected. */
    default int addMessage(String text, int color, float alpha) {
        return 0;
    }

    default List<GlassesMessage> getMessages() {
        return Collections.emptyList();
    }

    default int getMessageRevision() {
        return 0;
    }

    default void clearMessages() {}

    default int getHudBackground() {
        return 0;
    }

    default float getHudBackgroundAlpha() {
        return 0.0F;
    }

    default boolean isHudVisible() {
        return false;
    }

    default void setHudBackground(int color, float alpha) {}

    default void setHudVisible(boolean visible) {}

    default void onUserDimensionChanged(EntityPlayerMP player) {}

    /** Currently focused widget for a player, or null when no widget is focused. */
    default GlassesWidgetFocus getWidgetFocus(EntityPlayerMP player) {
        return null;
    }

    default void setWidgetFocus(EntityPlayerMP player, GlassesWidgetFocus focus) {}

    default void clearWidgetFocus(EntityPlayerMP player) {}

    /** Widget currently held active/pressed for a player, or null. */
    default GlassesWidgetFocus getActiveWidget(EntityPlayerMP player) {
        return null;
    }

    default void setActiveWidget(EntityPlayerMP player, GlassesWidgetFocus active) {}

    default void clearActiveWidget(EntityPlayerMP player) {}

    /** Whether the capture screen currently authorizes widget input for this player. */
    default boolean isWidgetCaptureActive(EntityPlayerMP player) {
        return false;
    }

    default void setWidgetCaptureActive(EntityPlayerMP player, boolean active) {}

    default void clearPlayerWidgetState(EntityPlayerMP player) {}

    default void clearWidgetState() {}

    List<EntityPlayerMP> getUsers();

    void sync();

    void sendSnapshot(EntityPlayerMP player);

    void sendClear(EntityPlayerMP player);
}
