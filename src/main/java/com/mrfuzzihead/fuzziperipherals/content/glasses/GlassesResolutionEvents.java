package com.mrfuzzihead.fuzziperipherals.content.glasses;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

import net.minecraft.entity.player.EntityPlayerMP;

import com.mrfuzzihead.fuzziperipherals.api.glasses.DisplayHost;
import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesHostRegistry;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesResolutionReplyMessage;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Bounded netty-to-server queue for resolution replies. */
public final class GlassesResolutionEvents {

    private static final int MAX_PENDING = 64;
    private static final Queue<Pending> PENDING = new ConcurrentLinkedQueue<>();
    private static boolean initialized;

    private GlassesResolutionEvents() {}

    public static void init() {
        if (initialized) {
            return;
        }
        initialized = true;
        FMLCommonHandler.instance()
            .bus()
            .register(new Listener());
    }

    public static void enqueue(EntityPlayerMP player, GlassesResolutionReplyMessage message) {
        if (player != null && message != null && PENDING.size() < MAX_PENDING) {
            PENDING.add(new Pending(player, message));
        }
    }

    /** Clear queued resolution replies and the resolution cache; used on server stop/restart and by tests. */
    public static void reset() {
        PENDING.clear();
        GlassesResolutionCache.clearAll();
    }

    static void resetForTest() {
        reset();
    }

    static int drainForTest() {
        return drain();
    }

    private static int drain() {
        int accepted = 0;
        Pending pending;
        while ((pending = PENDING.poll()) != null) {
            DisplayHost host = GlassesHostRegistry.get(pending.message.getTerminalId());
            if (host == null || !host.acceptsUser(pending.player)) {
                continue;
            }
            if (GlassesResolutionCache.accept(pending.player, pending.message)
                != GlassesResolutionCache.Result.ACCEPTED) {
                continue;
            }
            host.queueInput(
                "glasses_resolution",
                new Object[] { TerminalId.format(pending.message.getTerminalId()),
                    pending.player.getCommandSenderName(), pending.player.getUniqueID()
                        .toString(),
                    pending.message.getWidth(), pending.message.getHeight(), pending.message.getSequence() });
            accepted++;
        }
        return accepted;
    }

    public static final class Listener {

        @SubscribeEvent
        public void onServerTick(TickEvent.ServerTickEvent event) {
            if (event.phase == TickEvent.Phase.END) {
                drain();
            }
        }
    }

    private static final class Pending {

        private final EntityPlayerMP player;
        private final GlassesResolutionReplyMessage message;

        private Pending(EntityPlayerMP player, GlassesResolutionReplyMessage message) {
            this.player = player;
            this.message = message;
        }
    }
}
