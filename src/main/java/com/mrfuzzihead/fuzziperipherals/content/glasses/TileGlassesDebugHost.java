package com.mrfuzzihead.fuzziperipherals.content.glasses;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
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

import dan200.computercraft.api.peripheral.IComputerAccess;

/** Hidden, terminal-id-keyed debug host. Product code talks to DisplayHost, not this tile. */
public class TileGlassesDebugHost extends TileEntity implements DisplayHost {

    private static final String TAG_TERMINAL = "terminalId";
    private static final String TAG_REVISION = "revision";
    private final Set<IComputerAccess> computers = Collections
        .newSetFromMap(new ConcurrentHashMap<IComputerAccess, Boolean>());
    private final GlassesHostState state = new GlassesHostState(0L);
    /** Persisted mirror of {@link GlassesHostState#getRevision()}; refreshed on every NBT write. */
    private int revision;

    @Override
    public long getTerminalId() {
        return state.getTerminalId();
    }

    public long getOrCreateTerminalId() {
        if (state.getTerminalId() <= 0L) {
            state.setTerminalId(TerminalId.random());
            markDirty();
        }
        return state.getTerminalId();
    }

    @Override
    public GlassesSurface getSurface() {
        return getGlobalSurface();
    }

    @Override
    public GlassesSurface getGlobalSurface() {
        getOrCreateTerminalId();
        return state.getGlobalSurface();
    }

    @Override
    public GlassesSurface getPrivateSurface(EntityPlayerMP player) {
        getOrCreateTerminalId();
        return state.getPrivateSurface(player);
    }

    @Override
    public List<GlassesSurface> getSurfaces(EntityPlayerMP player) {
        getOrCreateTerminalId();
        return state.getSurfaces(player);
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
        return state.addMessage(text, color, alpha, createdTick);
    }

    @Override
    public List<GlassesMessage> getMessages() {
        return state.getMessages();
    }

    @Override
    public int getMessageRevision() {
        return state.getMessageRevision();
    }

    @Override
    public void clearMessages() {
        state.clearMessages();
    }

    @Override
    public int getHudBackground() {
        return state.getHudBackground();
    }

    @Override
    public float getHudBackgroundAlpha() {
        return state.getHudBackgroundAlpha();
    }

    @Override
    public boolean isHudVisible() {
        return state.isHudVisible();
    }

    @Override
    public void setHudBackground(int color, float alpha) {
        state.setHudBackground(color, alpha);
    }

    @Override
    public void setHudVisible(boolean visible) {
        state.setHudVisible(visible);
    }

    @Override
    public GlassesWidgetFocus getWidgetFocus(EntityPlayerMP player) {
        return state.getWidgetFocus(player);
    }

    @Override
    public void setWidgetFocus(EntityPlayerMP player, GlassesWidgetFocus focus) {
        state.setWidgetFocus(player, focus);
    }

    @Override
    public void clearWidgetFocus(EntityPlayerMP player) {
        state.clearWidgetFocus(player);
    }

    @Override
    public GlassesWidgetFocus getActiveWidget(EntityPlayerMP player) {
        return state.getActiveWidget(player);
    }

    @Override
    public void setActiveWidget(EntityPlayerMP player, GlassesWidgetFocus active) {
        state.setActiveWidget(player, active);
    }

    @Override
    public void clearActiveWidget(EntityPlayerMP player) {
        state.clearActiveWidget(player);
    }

    @Override
    public boolean isWidgetCaptureActive(EntityPlayerMP player) {
        return state.isWidgetCaptureActive(player);
    }

    @Override
    public void setWidgetCaptureActive(EntityPlayerMP player, boolean active) {
        state.setWidgetCaptureActive(player, active);
    }

    @Override
    public void clearPlayerWidgetState(EntityPlayerMP player) {
        state.clearPlayerWidgetState(player);
    }

    @Override
    public void clearWidgetState() {
        state.clearWidgetState();
    }

    @Override
    public void sendSnapshot(EntityPlayerMP player) {
        state.sendSnapshot(player);
    }

    @Override
    public void sendClear(EntityPlayerMP player) {
        state.sendClear(player);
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
        state.sendHudConfig(player);
    }

    @Override
    public void onUserDetached(EntityPlayerMP player) {
        queueEvent("glasses_detach", player);
        GlassesWidgetEvents.clearPlayerState(this, player, getTerminalId());
        state.resetPassiveHud();
    }

    @Override
    public void onUserDimensionChanged(EntityPlayerMP player) {
        state.resetPassiveHud();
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
        GlassesWidgetEvents.clearTerminal(getTerminalId(), this);
        state.resetPassiveHud();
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
        GlassesWidgetEvents.clearTerminal(getTerminalId(), this);
        state.resetPassiveHud();
        super.onChunkUnload();
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        long restoredTerminal = tag.getLong(TAG_TERMINAL);
        if (restoredTerminal <= 0L) {
            restoredTerminal = TerminalId.random();
        }
        revision = tag.getInteger(TAG_REVISION);
        state.reset(restoredTerminal, revision);
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        revision = state.getRevision();
        tag.setLong(TAG_TERMINAL, getOrCreateTerminalId());
        tag.setInteger(TAG_REVISION, revision);
    }
}
