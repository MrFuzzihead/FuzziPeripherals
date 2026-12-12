package com.mrfuzzihead.fuzziperipherals.api.glasses;

import java.util.List;

import net.minecraft.entity.player.EntityPlayerMP;

import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurface;

/**
 * Host abstraction for a glasses terminal. The debug block is the first implementation; a computer-bound host can
 * replace it without changing surface, packet or client code.
 */
public interface DisplayHost {

    long getTerminalId();

    GlassesSurface getSurface();

    List<EntityPlayerMP> getUsers();

    void sync();

    void sendSnapshot(EntityPlayerMP player);

    void sendClear(EntityPlayerMP player);
}
