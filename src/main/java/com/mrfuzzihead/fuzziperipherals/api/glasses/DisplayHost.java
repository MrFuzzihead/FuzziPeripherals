package com.mrfuzzihead.fuzziperipherals.api.glasses;

import java.util.Collections;
import java.util.List;

import net.minecraft.entity.player.EntityPlayerMP;

import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurface;

import dan200.computercraft.api.peripheral.IComputerAccess;

/**
 * Host abstraction for a glasses terminal. The debug block is the first implementation; a computer-bound host can
 * replace it without changing surface, packet or client code.
 */
public interface DisplayHost {

    long getTerminalId();

    GlassesSurface getSurface();

    default GlassesSurface getGlobalSurface() {
        return getSurface();
    }

    default GlassesSurface getPrivateSurface(EntityPlayerMP player) {
        return null;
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

    List<EntityPlayerMP> getUsers();

    void sync();

    void sendSnapshot(EntityPlayerMP player);

    void sendClear(EntityPlayerMP player);
}
