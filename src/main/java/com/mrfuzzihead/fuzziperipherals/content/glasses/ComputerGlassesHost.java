package com.mrfuzzihead.fuzziperipherals.content.glasses;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;

import com.mrfuzzihead.fuzziperipherals.api.glasses.ComputerBinding;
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
 * The host registers itself in {@link GlassesHostRegistry} only while a bound wearer is online. Activation, normal
 * refresh and teardown are serialized onto the server tick queue; Lua-facing reads use the latest server-resolved
 * state instead of touching players, worlds or the network from a computer worker thread.
 * </p>
 */
public class ComputerGlassesHost implements DisplayHost {

    protected final int computerId;
    protected final GlassesHostState state = new GlassesHostState(0L);
    private final Set<IComputerAccess> computers = Collections
        .newSetFromMap(new ConcurrentHashMap<IComputerAccess, Boolean>());
    private final AtomicBoolean refreshQueued = new AtomicBoolean();
    protected volatile List<EntityPlayerMP> users = Collections.emptyList();
    protected volatile long activeTerminalId;
    protected volatile boolean registered;
    protected volatile boolean deactivated;
    private volatile long lastTerminalId;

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
     * On the server thread this resolves immediately. From any other thread it only schedules a server-tick refresh
     * and returns, so a Lua read can never touch the player list or send packets from a computer worker thread.
     * </p>
     */
    public synchronized void refresh() {
        if (!GlassesServerEvents.isServerThread()) {
            requestRefresh();
            return;
        }
        refreshNow();
    }

    /** Queue a refresh for the next server tick without blocking the caller. */
    public void requestRefresh() {
        if (!refreshQueued.compareAndSet(false, true)) {
            return;
        }
        GlassesServerEvents.enqueueTask(new Runnable() {

            @Override
            public void run() {
                refreshQueued.set(false);
                refreshNow();
            }
        });
    }

    private synchronized void refreshNow() {
        if (deactivated) {
            return;
        }
        refreshSession();
    }

    /**
     * Resolve the current session. Subclasses override this to add host-specific ownership rules; the default is the
     * fixed-Computer rule of an online wearer with a matching binding.
     */
    protected void refreshSession() {
        List<EntityPlayerMP> candidates = GlassesWearers.wearingComputer(computerId);
        if (candidates.isEmpty() && activeTerminalId > 0L) {
            for (EntityPlayerMP other : GlassesWearers.wearingTerminal(activeTerminalId)) {
                ItemStack worn = GlassesSlots.worn(other);
                if (worn != null && ComputerBinding.getComputerId(worn) != computerId) {
                    // The wearer moved the binding to another computer (or cleared it) without unequipping.
                    endSession(false);
                    break;
                }
            }
        }
        long resolvedTerminal = resolveTerminal(candidates);
        if (resolvedTerminal > 0L) {
            DisplayHost owner = GlassesHostRegistry.get(resolvedTerminal);
            if (owner != null && owner != this) {
                // A copied item bound to a second computer must not steal a terminal that another host serves.
                resolvedTerminal = 0L;
            }
        }
        if (resolvedTerminal > 0L && resolvedTerminal != activeTerminalId) {
            endSession();
            startSession(resolvedTerminal);
        } else if (resolvedTerminal > 0L && !registered) {
            GlassesHostRegistry.register(this);
            registered = true;
        } else if (resolvedTerminal == 0L && !candidates.isEmpty()) {
            // A wearer exists but is no longer bound to this computer; do not leave a stale session.
            endSession();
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
        setUsers(active);
        // Keep the server-side surface alive while the computer is running and only the wearer is absent,
        // but stop claiming the terminal in the global registry so another host/session cannot see a live owner.
        // GlassesServerEvents clears the client on detach; the next attach re-registers and resends this surface.
        if (users.isEmpty() && activeTerminalId > 0L && registered) {
            GlassesHostRegistry.unregister(this);
            registered = false;
        }
    }

    /** Replace the resolved user list. */
    protected void setUsers(List<EntityPlayerMP> active) {
        users = active == null || active.isEmpty() ? Collections.<EntityPlayerMP>emptyList()
            : Collections.unmodifiableList(new ArrayList<>(active));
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

    protected void startSession(long terminalId) {
        ComputerGlassesHost current = ComputerGlassesHosts.get(computerId);
        if (current != null && current != this) {
            // A stale API instance must not reclaim the terminal after a replacement host exists.
            return;
        }
        if (current == null) {
            ComputerGlassesHosts.register(this);
        }
        activeTerminalId = terminalId;
        lastTerminalId = terminalId;
        state.reset(terminalId, 0);
        GlassesHostRegistry.register(this);
        registered = true;
    }

    /** Drop every value owned by the current session and stop serving it. */
    public synchronized void endSession() {
        endSession(true);
    }

    protected synchronized void endSession(boolean notifyClients) {
        if (activeTerminalId > 0L) {
            GlassesWidgetEvents.clearTerminal(activeTerminalId, this);
            GlassesResolutionCache.clearTerminal(activeTerminalId);
            if (notifyClients) {
                for (EntityPlayerMP player : users) {
                    try {
                        state.sendClear(player);
                    } catch (RuntimeException ignored) {
                        // A disconnect must not strand the teardown.
                    }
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
     * Schedules activation on the server tick queue. The server ticks {@link #activateNow()} so worker-thread API
     * startup never touches the player list or registry directly.
     */
    public void activate() {
        GlassesServerEvents.enqueueTask(new Runnable() {

            @Override
            public void run() {
                activateNow();
            }
        });
    }

    synchronized void activateNow() {
        deactivated = false;
        ComputerGlassesHosts.register(this);
        refreshNow();
    }

    /** Schedules full teardown on the server tick queue. */
    public void deactivate() {
        GlassesServerEvents.enqueueTask(new Runnable() {

            @Override
            public void run() {
                deactivateNow();
            }
        });
    }

    synchronized void deactivateNow() {
        deactivated = true;
        endSession();
        ComputerGlassesHosts.unregister(this);
        computers.clear();
    }

    @Override
    public boolean acceptsUser(EntityPlayerMP player) {
        if (deactivated || player == null || activeTerminalId <= 0L) {
            return false;
        }
        UUID uuid = player.getUniqueID();
        boolean listed = false;
        for (EntityPlayerMP candidate : GlassesWearers.wearingComputer(computerId)) {
            if (candidate == player
                || (uuid != null && candidate.getUniqueID() != null && uuid.equals(candidate.getUniqueID()))) {
                listed = true;
                break;
            }
        }
        if (!listed) {
            return false;
        }
        ItemStack worn = GlassesSlots.worn(player);
        return worn != null && ComputerBinding.getComputerId(worn) == computerId
            && TerminalId.get(worn) == activeTerminalId;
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
        refresh();
        return state.getMessageRevision();
    }

    @Override
    public void clearMessages() {
        refresh();
        state.clearMessages();
    }

    @Override
    public int getHudBackground() {
        refresh();
        return state.getHudBackground();
    }

    @Override
    public float getHudBackgroundAlpha() {
        refresh();
        return state.getHudBackgroundAlpha();
    }

    @Override
    public boolean isHudVisible() {
        refresh();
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
    public GlassesWidgetFocus getWidgetFocus(EntityPlayerMP player) {
        refresh();
        return state.getWidgetFocus(player);
    }

    @Override
    public void setWidgetFocus(EntityPlayerMP player, GlassesWidgetFocus focus) {
        refresh();
        state.setWidgetFocus(player, focus);
    }

    @Override
    public void clearWidgetFocus(EntityPlayerMP player) {
        refresh();
        state.clearWidgetFocus(player);
    }

    @Override
    public GlassesWidgetFocus getActiveWidget(EntityPlayerMP player) {
        refresh();
        return state.getActiveWidget(player);
    }

    @Override
    public void setActiveWidget(EntityPlayerMP player, GlassesWidgetFocus active) {
        refresh();
        state.setActiveWidget(player, active);
    }

    @Override
    public void clearActiveWidget(EntityPlayerMP player) {
        refresh();
        state.clearActiveWidget(player);
    }

    @Override
    public boolean isWidgetCaptureActive(EntityPlayerMP player) {
        refresh();
        return state.isWidgetCaptureActive(player);
    }

    @Override
    public void setWidgetCaptureActive(EntityPlayerMP player, boolean active) {
        refresh();
        state.setWidgetCaptureActive(player, active);
    }

    @Override
    public void clearPlayerWidgetState(EntityPlayerMP player) {
        refresh();
        state.clearPlayerWidgetState(player);
    }

    @Override
    public void clearWidgetState() {
        // Widget transient state is host-local and synchronized; clearing it must not trigger a session refresh
        // from teardown paths such as endSession().
        state.clearWidgetState();
    }

    @Override
    public void sendSnapshot(EntityPlayerMP player) {
        refresh();
        if (!acceptsUser(player)) {
            return;
        }
        state.sendSnapshot(player);
    }

    @Override
    public void sendClear(EntityPlayerMP player) {
        refresh();
        state.sendClear(player);
    }

    @Override
    public void addComputer(IComputerAccess computer) {
        if (computer == null || !computers.add(computer)) {
            return;
        }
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
        long eventTerminal = getTerminalId() > 0L ? getTerminalId() : lastTerminalId;
        Object[] args = new Object[] { TerminalId.format(eventTerminal), player.getCommandSenderName(),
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
