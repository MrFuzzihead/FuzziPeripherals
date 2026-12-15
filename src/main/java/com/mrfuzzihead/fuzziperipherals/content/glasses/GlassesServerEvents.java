package com.mrfuzzihead.fuzziperipherals.content.glasses;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;

import com.mrfuzzihead.fuzziperipherals.api.glasses.ComputerBinding;
import com.mrfuzzihead.fuzziperipherals.api.glasses.DisplayHost;
import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesHostRegistry;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesNetwork;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** One global scan per server tick; hosts never scan the player list themselves. */
public final class GlassesServerEvents {

    private static final int HEARTBEAT_TICKS = 40;
    private static final Map<UUID, Tracked> TRACKED = new HashMap<>();
    private static final Queue<Runnable> TASKS = new ConcurrentLinkedQueue<>();
    private static boolean initialized;
    private static int ticks;

    private GlassesServerEvents() {}

    public static void init() {
        if (initialized) {
            return;
        }
        initialized = true;
        FMLCommonHandler.instance()
            .bus()
            .register(new Listener());
    }

    public static void reset() {
        TRACKED.clear();
        TASKS.clear();
        GlassesResolutionCache.clearAll();
        ticks = 0;
    }

    /** Whether the caller is on the server thread (or in a server-less unit test). */
    static boolean isServerThread() {
        MinecraftServer server = MinecraftServer.getServer();
        if (server == null) {
            return true;
        }
        return "Server thread".equals(
            Thread.currentThread()
                .getName());
    }

    /** Queue work that must run on the server tick, such as host activation/refresh/teardown or a packet send. */
    public static void enqueueTask(Runnable task) {
        if (task != null) {
            TASKS.add(task);
        }
    }

    public static void drainTasksForTest() {
        drainTasks();
    }

    private static void drainTasks() {
        Runnable task;
        while ((task = TASKS.poll()) != null) {
            try {
                task.run();
            } catch (RuntimeException ignored) {
                // One bad queued host task must not kill the global tick.
            }
        }
    }

    static void tick() {
        MinecraftServer server = MinecraftServer.getServer();
        if (server == null || server.getConfigurationManager() == null) {
            TRACKED.clear();
            drainTasks();
            return;
        }
        Set<UUID> online = new HashSet<>();
        for (Object object : server.getConfigurationManager().playerEntityList) {
            try {
                if (!(object instanceof EntityPlayerMP)) {
                    continue;
                }
                EntityPlayerMP player = (EntityPlayerMP) object;
                UUID uuid = player.getUniqueID();
                online.add(uuid);
                long terminalId = GlassesSlots.terminalId(player);
                ItemStack worn = GlassesSlots.worn(player);
                int binding = worn == null ? 0 : ComputerBinding.getComputerId(worn);
                int dimension = player.worldObj == null || player.worldObj.provider == null ? Integer.MIN_VALUE
                    : player.worldObj.provider.dimensionId;
                Tracked previous = TRACKED.get(uuid);
                DisplayHost host = GlassesHostRegistry.get(terminalId);
                if ((host == null || !host.acceptsUser(player)) && terminalId > 0L) {
                    // A host whose wearer detached is unregistered so it cannot serve the terminal, but it remains
                    // attached to its computer id. Re-resolve it when the same bound glasses are worn again.
                    ComputerGlassesHost candidate = findComputerHost(binding, terminalId);
                    if (candidate != null) {
                        candidate.refresh();
                        host = GlassesHostRegistry.get(terminalId);
                        if (host == null) {
                            host = candidate;
                        }
                    }
                }
                if (host != null && !host.acceptsUser(player)) {
                    host = null;
                }

                if (previous != null
                    && (previous.terminalId != terminalId || previous.host != host || previous.binding != binding)) {
                    detach(previous, player, true);
                    TRACKED.remove(uuid);
                    previous = null;
                }

                if (host == null || terminalId <= 0L) {
                    if (previous != null) {
                        detach(previous, player, true);
                        TRACKED.remove(uuid);
                    }
                    continue;
                }

                if (previous == null) {
                    host.onUserAttached(player);
                    host.sendSnapshot(player);
                    TRACKED.put(uuid, new Tracked(player, host, terminalId, binding, dimension, ticks));
                } else if (previous.dimension != dimension) {
                    host.onUserDimensionChanged(player);
                    sendClear(player, terminalId);
                    GlassesResolutionCache.clear(player, terminalId);
                    host.sendSnapshot(player);
                    TRACKED.put(uuid, new Tracked(player, host, terminalId, binding, dimension, ticks));
                } else if (ticks - previous.lastSent >= HEARTBEAT_TICKS) {
                    try {
                        host.sendSnapshot(player);
                        TRACKED.put(uuid, new Tracked(player, host, terminalId, binding, dimension, ticks));
                    } catch (RuntimeException e) {
                        sendClear(player, terminalId);
                    }
                }
            } catch (RuntimeException ignored) {
                // One bad host/player must not kill the global session tick.
            }
        }
        TRACKED.entrySet()
            .removeIf(entry -> {
                if (!online.contains(entry.getKey())) {
                    Tracked tracked = entry.getValue();
                    detach(tracked, tracked.player, false);
                    return true;
                }
                return false;
            });
        drainTasks();
        ticks++;
    }

    private static void detach(Tracked previous, EntityPlayerMP player, boolean sendClear) {
        if (previous.host != null) {
            try {
                previous.host.onUserDetached(player);
            } catch (RuntimeException ignored) {
                // A bad host must not strand the remaining detach work.
            }
        }
        GlassesWidgetEvents.clearPlayerState(previous.host, player, previous.terminalId);
        if (previous.terminalId > 0L) {
            if (sendClear) {
                sendClear(player, previous.terminalId);
            }
            GlassesResolutionCache.clear(player, previous.terminalId);
        }
    }

    private static ComputerGlassesHost findComputerHost(int binding, long terminalId) {
        ComputerGlassesHost candidate = binding > 0 ? ComputerGlassesHosts.get(binding) : null;
        if (candidate != null
            && (terminalId <= 0L || candidate.getTerminalId() == terminalId || candidate.isSessionActive())) {
            return candidate;
        }
        for (ComputerGlassesHost host : ComputerGlassesHosts.all()) {
            if (host != null && host.getTerminalId() == terminalId) {
                return host;
            }
        }
        return candidate;
    }

    private static void sendClear(EntityPlayerMP player, long terminalId) {
        if (player != null && player.playerNetServerHandler != null) {
            GlassesNetwork.sendClear(player, terminalId);
        }
    }

    private static final class Tracked {

        private final EntityPlayerMP player;
        private final DisplayHost host;
        private final long terminalId;
        private final int binding;
        private final int dimension;
        private final int lastSent;

        private Tracked(EntityPlayerMP player, DisplayHost host, long terminalId, int binding, int dimension,
            int lastSent) {
            this.player = player;
            this.host = host;
            this.terminalId = terminalId;
            this.binding = binding;
            this.dimension = dimension;
            this.lastSent = lastSent;
        }
    }

    public static final class Listener {

        @SubscribeEvent
        public void onServerTick(TickEvent.ServerTickEvent event) {
            if (event.phase == TickEvent.Phase.END) {
                tick();
            }
        }
    }
}
