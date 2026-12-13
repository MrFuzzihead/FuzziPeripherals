package com.mrfuzzihead.fuzziperipherals.content.glasses;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;

import com.mrfuzzihead.fuzziperipherals.api.glasses.DisplayHost;
import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesHostRegistry;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurface;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurfaceType;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesNetwork;

import dan200.computercraft.api.peripheral.IComputerAccess;

/** Hidden, terminal-id-keyed debug host. Product code talks to DisplayHost, not this tile. */
public class TileGlassesDebugHost extends TileEntity implements DisplayHost {

    private static final String TAG_TERMINAL = "terminalId";
    private static final String TAG_REVISION = "revision";
    private final Set<IComputerAccess> computers = Collections
        .newSetFromMap(new ConcurrentHashMap<IComputerAccess, Boolean>());
    private final Map<UUID, GlassesSurface> privateSurfaces = new ConcurrentHashMap<>();
    private long terminalId;
    private int revision;
    private GlassesSurface globalSurface;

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
        return getGlobalSurface();
    }

    @Override
    public GlassesSurface getGlobalSurface() {
        if (globalSurface == null || globalSurface.getTerminalId() != getOrCreateTerminalId()) {
            globalSurface = new GlassesSurface(getOrCreateTerminalId(), GlassesSurfaceType.GLOBAL, null);
        }
        return globalSurface;
    }

    @Override
    public GlassesSurface getPrivateSurface(EntityPlayerMP player) {
        if (player == null) {
            return null;
        }
        UUID uuid = player.getUniqueID();
        return privateSurfaces
            .computeIfAbsent(uuid, key -> new GlassesSurface(getOrCreateTerminalId(), GlassesSurfaceType.PRIVATE, key));
    }

    @Override
    public List<GlassesSurface> getSurfaces(EntityPlayerMP player) {
        List<GlassesSurface> result = new ArrayList<>(2);
        result.add(getGlobalSurface());
        GlassesSurface privateSurface = getPrivateSurface(player);
        if (privateSurface != null) {
            result.add(privateSurface);
        }
        return result;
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
        GlassesSurface global = getGlobalSurface();
        sendSurface(player, global, ++revision);
        GlassesSurface privateSurface = getPrivateSurface(player);
        if (privateSurface != null) {
            sendSurface(player, privateSurface, privateSurface.nextRevision());
        }
    }

    private void sendSurface(EntityPlayerMP player, GlassesSurface surface, int surfaceRevision) {
        try {
            GlassesNetwork
                .sendTypedSnapshot(player, getOrCreateTerminalId(), surface.getType(), surfaceRevision, surface);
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
    public void addComputer(IComputerAccess computer) {
        if (computer == null) {
            return;
        }
        computers.add(computer);
        // A computer attached after the wearer still needs the current attach event.
        for (EntityPlayerMP player : getUsers()) {
            queueEvent("glasses_attach", player);
        }
    }

    @Override
    public void removeComputer(IComputerAccess computer) {
        if (computer != null) {
            computers.remove(computer);
        }
    }

    @Override
    public void onUserAttached(EntityPlayerMP player) {
        queueEvent("glasses_attach", player);
    }

    @Override
    public void onUserDetached(EntityPlayerMP player) {
        queueEvent("glasses_detach", player);
    }

    @Override
    public void queueInput(String event, Object[] args) {
        for (IComputerAccess computer : computers) {
            try {
                computer.queueEvent(event, args);
            } catch (RuntimeException ignored) {
                // A computer can detach while input is being dispatched.
            }
        }
    }

    private void queueEvent(String name, EntityPlayerMP player) {
        if (player == null) {
            return;
        }
        Object[] args = new Object[] { TerminalId.format(getTerminalId()), player.getCommandSenderName(),
            player.getUniqueID()
                .toString() };
        for (IComputerAccess computer : computers) {
            try {
                computer.queueEvent(name, args);
            } catch (RuntimeException ignored) {
                // A computer can detach while the event is being queued.
            }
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
        GlassesResolutionCache.clearTerminal(getTerminalId());
        for (EntityPlayerMP player : getUsers()) {
            try {
                sendClear(player);
            } catch (RuntimeException ignored) {
                // A player disconnect must not break tile invalidation.
            }
        }
        computers.clear();
        super.invalidate();
    }

    @Override
    public void onChunkUnload() {
        GlassesHostRegistry.unregister(this);
        GlassesResolutionCache.clearTerminal(getTerminalId());
        for (EntityPlayerMP player : getUsers()) {
            try {
                sendClear(player);
            } catch (RuntimeException ignored) {
                // A player disconnect must not break chunk unload.
            }
        }
        computers.clear();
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
        globalSurface = new GlassesSurface(terminalId);
        privateSurfaces.clear();
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setLong(TAG_TERMINAL, getOrCreateTerminalId());
        tag.setInteger(TAG_REVISION, revision);
    }
}
