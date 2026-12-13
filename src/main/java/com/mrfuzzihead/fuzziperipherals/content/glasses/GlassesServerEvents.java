package com.mrfuzzihead.fuzziperipherals.content.glasses;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;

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
        GlassesResolutionCache.clearAll();
        ticks = 0;
    }

    private static void tick() {
        MinecraftServer server = MinecraftServer.getServer();
        if (server == null || server.getConfigurationManager() == null) {
            TRACKED.clear();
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
                int dimension = player.worldObj == null ? Integer.MIN_VALUE : player.worldObj.provider.dimensionId;
                Tracked previous = TRACKED.get(uuid);
                DisplayHost host = GlassesHostRegistry.get(terminalId);

                if (previous != null && previous.terminalId != terminalId) {
                    DisplayHost oldHost = GlassesHostRegistry.get(previous.terminalId);
                    if (oldHost != null) {
                        oldHost.onUserDetached(player);
                    }
                    if (previous.terminalId > 0L) {
                        GlassesNetwork.sendClear(player, previous.terminalId);
                        GlassesResolutionCache.clear(player, previous.terminalId);
                    }
                    TRACKED.remove(uuid);
                    previous = null;
                }

                if (host == null || terminalId <= 0L) {
                    if (previous != null) {
                        DisplayHost oldHost = GlassesHostRegistry.get(previous.terminalId);
                        if (oldHost != null) {
                            oldHost.onUserDetached(player);
                        }
                        GlassesNetwork.sendClear(player, previous.terminalId);
                        GlassesResolutionCache.clear(player, previous.terminalId);
                        TRACKED.remove(uuid);
                    }
                    continue;
                }

                if (previous == null) {
                    host.onUserAttached(player);
                    host.sendSnapshot(player);
                    TRACKED.put(uuid, new Tracked(player, terminalId, dimension, ticks));
                } else if (previous.dimension != dimension) {
                    host.onUserDimensionChanged(player);
                    GlassesNetwork.sendClear(player, terminalId);
                    GlassesResolutionCache.clear(player, terminalId);
                    host.sendSnapshot(player);
                    TRACKED.put(uuid, new Tracked(player, terminalId, dimension, ticks));
                } else if (ticks - previous.lastSent >= HEARTBEAT_TICKS) {
                    try {
                        host.sendSnapshot(player);
                        TRACKED.put(uuid, new Tracked(player, terminalId, dimension, ticks));
                    } catch (RuntimeException e) {
                        GlassesNetwork.sendClear(player, terminalId);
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
                    DisplayHost host = GlassesHostRegistry.get(tracked.terminalId);
                    if (host != null) {
                        host.onUserDetached(tracked.player);
                    }
                    GlassesResolutionCache.clear(tracked.player, tracked.terminalId);
                    return true;
                }
                return false;
            });
        ticks++;
    }

    private static final class Tracked {

        private final EntityPlayerMP player;
        private final long terminalId;
        private final int dimension;
        private final int lastSent;

        private Tracked(EntityPlayerMP player, long terminalId, int dimension, int lastSent) {
            this.player = player;
            this.terminalId = terminalId;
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
