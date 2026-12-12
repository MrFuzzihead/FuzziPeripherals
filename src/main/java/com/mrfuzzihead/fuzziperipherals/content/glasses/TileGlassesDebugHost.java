package com.mrfuzzihead.fuzziperipherals.content.glasses;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;

import com.mrfuzzihead.fuzziperipherals.api.glasses.DisplayHost;
import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesHostRegistry;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurface;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesNetwork;

/** Hidden, terminal-id-keyed debug host. All product code talks to DisplayHost, not this tile. */
public class TileGlassesDebugHost extends TileEntity implements DisplayHost {

    private static final String TAG_TERMINAL = "terminalId";
    private static final String TAG_REVISION = "revision";
    private long terminalId;
    private GlassesSurface surface;
    private int revision;

    @Override
    public long getTerminalId() {
        return terminalId;
    }

    public long getOrCreateTerminalId() {
        if (terminalId <= 0L) {
            terminalId = TerminalId.random();
            markDirty();
        }
        return terminalId;
    }

    @Override
    public GlassesSurface getSurface() {
        if (surface == null || surface.getTerminalId() != getOrCreateTerminalId()) {
            surface = new GlassesSurface(getOrCreateTerminalId());
        }
        return surface;
    }

    @Override
    public List<EntityPlayerMP> getUsers() {
        List<EntityPlayerMP> result = new ArrayList<>();
        MinecraftServer server = MinecraftServer.getServer();
        if (server == null || server.getConfigurationManager() == null) {
            return result;
        }
        for (Object object : server.getConfigurationManager().playerEntityList) {
            if (!(object instanceof EntityPlayerMP)) {
                continue;
            }
            EntityPlayerMP player = (EntityPlayerMP) object;
            if (GlassesSlots.terminalId(player) == getOrCreateTerminalId()) {
                result.add(player);
            }
        }
        return result;
    }

    @Override
    public void sync() {
        for (EntityPlayerMP player : getUsers()) {
            sendSnapshot(player);
        }
    }

    @Override
    public void sendSnapshot(EntityPlayerMP player) {
        if (player == null) {
            return;
        }
        try {
            GlassesNetwork.sendSnapshot(player, getOrCreateTerminalId(), ++revision, getSurface());
        } catch (RuntimeException e) {
            GlassesNetwork.sendClear(player, getTerminalId());
        }
    }

    @Override
    public void sendClear(EntityPlayerMP player) {
        if (player != null) {
            GlassesNetwork.sendClear(player, getTerminalId());
        }
    }

    @Override
    public void validate() {
        super.validate();
        getOrCreateTerminalId();
        GlassesHostRegistry.register(this);
    }

    @Override
    public void invalidate() {
        GlassesHostRegistry.unregister(this);
        for (EntityPlayerMP player : getUsers()) {
            try {
                sendClear(player);
            } catch (RuntimeException ignored) {
                // A player disconnect must not break tile invalidation.
            }
        }
        super.invalidate();
    }

    @Override
    public void onChunkUnload() {
        GlassesHostRegistry.unregister(this);
        for (EntityPlayerMP player : getUsers()) {
            try {
                sendClear(player);
            } catch (RuntimeException ignored) {
                // A player disconnect must not break chunk unload.
            }
        }
        super.onChunkUnload();
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        terminalId = tag.getLong(TAG_TERMINAL);
        revision = tag.getInteger(TAG_REVISION);
        if (terminalId <= 0L) {
            terminalId = TerminalId.random();
        }
        surface = new GlassesSurface(terminalId);
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setLong(TAG_TERMINAL, getOrCreateTerminalId());
        tag.setInteger(TAG_REVISION, revision);
    }
}
