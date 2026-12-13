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
import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesMessage;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurface;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurfaceType;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesHudConfigMessage;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesNetwork;

import dan200.computercraft.api.peripheral.IComputerAccess;

/** Hidden, terminal-id-keyed debug host. Product code talks to DisplayHost, not this tile. */
public class TileGlassesDebugHost extends TileEntity implements DisplayHost {

    private static final String TAG_TERMINAL = "terminalId";
    private static final String TAG_REVISION = "revision";
    private final Set<IComputerAccess> computers = Collections
        .newSetFromMap(new ConcurrentHashMap<IComputerAccess, Boolean>());
    private final Map<UUID, GlassesSurface> privateSurfaces = new ConcurrentHashMap<>();
    private final GlassesMessageQueue messageQueue = new GlassesMessageQueue();
    private long terminalId;
    private int revision;
    private GlassesSurface globalSurface;
    private int hudBackground;
    private float hudBackgroundAlpha;
    private boolean hudVisible;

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
    public int addMessage(String text, int color, float alpha) {
        int createdTick = 0;
        if (worldObj != null) {
            createdTick = (int) (worldObj.getTotalWorldTime() & 0x7FFFFFFFL);
        }
        return messageQueue.add(text, color, alpha, createdTick);
    }

    @Override
    public List<GlassesMessage> getMessages() {
        return messageQueue.snapshot();
    }

    @Override
    public int getMessageRevision() {
        return messageQueue.getRevision();
    }

    @Override
    public void clearMessages() {
        messageQueue.clear();
    }

    @Override
    public int getHudBackground() {
        return hudBackground;
    }

    @Override
    public float getHudBackgroundAlpha() {
        return hudBackgroundAlpha;
    }

    @Override
    public boolean isHudVisible() {
        return hudVisible;
    }

    @Override
    public void setHudBackground(int color, float alpha) {
        hudBackground = color & 0xFFFFFF;
        hudBackgroundAlpha = Math.max(0.0F, Math.min(1.0F, alpha));
    }

    @Override
    public void setHudVisible(boolean visible) {
        hudVisible = visible;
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
        sendMessages(player);
        sendHudConfig(player);
    }

    private void sendMessages(EntityPlayerMP player) {
        try {
            GlassesNetwork
                .sendMessages(player, getOrCreateTerminalId(), messageQueue.getRevision(), messageQueue.snapshot());
        } catch (RuntimeException ignored) {
            // A message snapshot must never break the surface snapshot path.
        }
    }

    private void sendHudConfig(EntityPlayerMP player) {
        try {
            GlassesNetwork.sendHudConfig(
                player,
                getOrCreateTerminalId(),
                GlassesHudConfigMessage.BACKGROUND,
                hudBackground,
                Math.round(hudBackgroundAlpha * 255.0F),
                0);
            GlassesNetwork.sendHudConfig(
                player,
                getOrCreateTerminalId(),
                GlassesHudConfigMessage.VISIBLE,
                0,
                0,
                hudVisible ? 1 : 0);
        } catch (RuntimeException ignored) {
            // A HUD config must never break the surface snapshot path.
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
        if (player != null) {
            sendHudConfig(player);
        }
    }

    @Override
    public void onUserDetached(EntityPlayerMP player) {
        queueEvent("glasses_detach", player);
        resetPassiveHud();
    }

    @Override
    public void onUserDimensionChanged(EntityPlayerMP player) {
        resetPassiveHud();
    }

    private void resetPassiveHud() {
        messageQueue.clear();
        hudBackground = 0;
        hudBackgroundAlpha = 0.0F;
        hudVisible = false;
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
        resetPassiveHud();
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
        resetPassiveHud();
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
        resetPassiveHud();
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setLong(TAG_TERMINAL, getOrCreateTerminalId());
        tag.setInteger(TAG_REVISION, revision);
    }
}
