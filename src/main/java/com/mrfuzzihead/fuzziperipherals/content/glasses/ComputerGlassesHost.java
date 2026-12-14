package com.mrfuzzihead.fuzziperipherals.content.glasses;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;

import com.mrfuzzihead.fuzziperipherals.api.glasses.DisplayHost;
import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesHostRegistry;
import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesMessage;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurface;

import dan200.computercraft.api.peripheral.IComputerAccess;

/**
 * A glasses display host owned by one ComputerCraft computer.
 *
 * <p>
 * The host is keyed by the computer id and resolves its terminal and wearers from the online player wearing a
 * glasses item bound to that id. It never keys by block position or item-stack identity, so moving the computer,
 * dropping the item or replacing the binding cannot strand surface state.
 * </p>
 *
 * <p>
 * The host registers itself in {@link GlassesHostRegistry} only while a bound wearer is online. Teardown (API
 * shutdown, computer off, chunk unload, wearer detach, dimension change or binding replacement) unregisters it and
 * clears surfaces, messages, HUD values and computer references.
 * </p>
 */
public final class ComputerGlassesHost implements DisplayHost {

    private final int computerId;
    private final GlassesHostState state = new GlassesHostState(0L);
    private final Set<IComputerAccess> computers = Collections
        .newSetFromMap(new ConcurrentHashMap<IComputerAccess, Boolean>());
    private List<EntityPlayerMP> users = Collections.emptyList();
    private long activeTerminalId;
    private boolean registered;

    public ComputerGlassesHost(int computerId) {
        this.computerId = computerId;
    }

    public int getComputerId() {
        return computerId;
    }

    public boolean isSessionActive() {
        return activeTerminalId > 0L;
    }

    @Override
    public long getTerminalId() {
        return state.getTerminalId();
    }

    /**
     * Re-resolve the wearer and terminal for this computer.
     *
     * <p>
     * Called from the Lua API's {@code advance} so a binding created after the computer started is picked up
     * without a reboot, and from every host-facing Lua call so a script never observes a stale session.
     * </p>
     */
    public synchronized void refresh() {
        List<EntityPlayerMP> candidates = GlassesWearers.wearingComputer(computerId);
        long resolvedTerminal = resolveTerminal(candidates);
        if (resolvedTerminal > 0L) {
            DisplayHost owner = GlassesHostRegistry.get(resolvedTerminal);
            if (owner != null && owner != this) {
                // A copied item bound to a second computer must not steal a terminal that another host serves.
                resolvedTerminal = 0L;
            }
        }
        if (resolvedTerminal != activeTerminalId) {
            endSession();
            if (resolvedTerminal > 0L) {
                startSession(resolvedTerminal);
            }
        } else if (registered && GlassesHostRegistry.get(activeTerminalId) != this) {
            // Another host took over this terminal (for example a copied item bound to a second computer).
            endSession();
        }
        List<EntityPlayerMP> active = new ArrayList<>();
        if (activeTerminalId > 0L) {
            for (EntityPlayerMP player : candidates) {
                if (terminalOf(player) == activeTerminalId) {
                    active.add(player);
                }
            }
        }
        users = active.isEmpty() ? Collections.<EntityPlayerMP>emptyList() : Collections.unmodifiableList(active);
        if (users.isEmpty() && activeTerminalId > 0L) {
            endSession();
        }
    }

    private long resolveTerminal(List<EntityPlayerMP> candidates) {
        if (candidates.isEmpty()) {
            return 0L;
        }
        if (activeTerminalId > 0L) {
            for (EntityPlayerMP player : candidates) {
                if (terminalOf(player) == activeTerminalId) {
                    return activeTerminalId;
                }
            }
        }
        for (EntityPlayerMP player : candidates) {
            long terminal = terminalOf(player);
            if (terminal > 0L) {
                return terminal;
            }
        }
        return 0L;
    }

    private static long terminalOf(EntityPlayerMP player) {
        ItemStack worn = GlassesSlots.worn(player);
        return worn == null ? 0L : TerminalId.get(worn);
    }

    private void startSession(long terminalId) {
        activeTerminalId = terminalId;
        state.reset(terminalId, 0);
        GlassesHostRegistry.register(this);
        registered = true;
    }

    /** Drop every value owned by the current session and stop serving it. */
    public synchronized void endSession() {
        if (activeTerminalId > 0L) {
            GlassesResolutionCache.clearTerminal(activeTerminalId);
            for (EntityPlayerMP player : users) {
                try {
                    state.sendClear(player);
                } catch (RuntimeException ignored) {
                    // A disconnect must not strand the teardown.
                }
            }
            GlassesHostRegistry.unregister(this);
        }
        registered = false;
        activeTerminalId = 0L;
        users = Collections.emptyList();
        state.reset(0L, 0);
    }

    /**
     * Registers this host with the per-computer registry. The session itself resolves on the next server tick
     * ({@link #refresh()}), which keeps the worker-thread API startup off the server player list.
     */
    public synchronized void activate() {
        ComputerGlassesHosts.register(this);
    }

    /** Full teardown used on API shutdown, computer off and chunk unload. */
    public synchronized void deactivate() {
        endSession();
        ComputerGlassesHosts.unregister(this);
        computers.clear();
    }

    @Override
    public long resolveTerminalId() {
        refresh();
        return state.getTerminalId();
    }

    @Override
    public GlassesSurface getSurface() {
        return getGlobalSurface();
    }

    @Override
    public GlassesSurface getGlobalSurface() {
        refresh();
        return state.getGlobalSurface();
    }

    @Override
    public GlassesSurface getPrivateSurface(EntityPlayerMP player) {
        refresh();
        return state.getPrivateSurface(player);
    }

    @Override
    public List<GlassesSurface> getSurfaces(EntityPlayerMP player) {
        refresh();
        return state.getSurfaces(player);
    }

    @Override
    public List<EntityPlayerMP> getUsers() {
        refresh();
        return users;
    }

    @Override
    public void sync() {
        refresh();
        for (EntityPlayerMP player : users) {
            state.sendSnapshot(player);
        }
    }

    @Override
    public int addMessage(String text, int color, float alpha) {
        refresh();
        MinecraftServer server = MinecraftServer.getServer();
        int createdTick = server == null ? 0 : server.getTickCounter() & 0x7FFFFFFF;
        return state.addMessage(text, color, alpha, createdTick);
    }

    @Override
    public List<GlassesMessage> getMessages() {
        refresh();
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
        refresh();
        state.setHudBackground(color, alpha);
    }

    @Override
    public void setHudVisible(boolean visible) {
        refresh();
        state.setHudVisible(visible);
    }

    @Override
    public void sendSnapshot(EntityPlayerMP player) {
        refresh();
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
        for (EntityPlayerMP player : users) {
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

    /** Whether this host currently owns any attached computer access. */
    public boolean hasComputers() {
        return !computers.isEmpty();
    }

    /** Only used by lifecycle tests to observe that teardown drops every computer handle. */
    int computerCount() {
        return computers.size();
    }
}
