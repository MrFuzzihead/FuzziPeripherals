package com.mrfuzzihead.fuzziperipherals.content.turtle;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * Handles Ridable movement requests on the server thread. Forge 1.7.10 network
 * handlers run on the Netty thread, so entity/world access is deferred here.
 */
public final class RidableTurtleEvents {

    private static final int MAX_PENDING = 128;
    private static final Queue<PendingAction> PENDING = new ConcurrentLinkedQueue<>();
    private static boolean initialized;

    private RidableTurtleEvents() {}

    public static void init() {
        if (initialized) {
            return;
        }
        initialized = true;
        FMLCommonHandler.instance()
            .bus()
            .register(new Listener());
    }

    static void enqueue(EntityPlayerMP player, int dimension, int entityId, int action) {
        if (PENDING.size() >= MAX_PENDING) {
            return;
        }
        PENDING.add(new PendingAction(player, dimension, entityId, action));
    }

    private static void drain() {
        PendingAction pending;
        while ((pending = PENDING.poll()) != null) {
            EntityPlayerMP player = pending.player;
            if (player == null || player.isDead
                || player.worldObj == null
                || player.worldObj.provider.dimensionId != pending.dimension) {
                continue;
            }
            Entity entity = player.worldObj.getEntityByID(pending.entityId);
            if (entity instanceof RidableTurtleEntity && entity.riddenByEntity == player) {
                ((RidableTurtleEntity) entity).queueAction(pending.action);
            }
        }
    }

    private static final class PendingAction {

        private final EntityPlayerMP player;
        private final int dimension;
        private final int entityId;
        private final int action;

        private PendingAction(EntityPlayerMP player, int dimension, int entityId, int action) {
            this.player = player;
            this.dimension = dimension;
            this.entityId = entityId;
            this.action = action;
        }
    }

    public static final class Listener {

        @SubscribeEvent
        public void onServerTick(TickEvent.ServerTickEvent event) {
            if (event.phase == TickEvent.Phase.END) {
                drain();
            }
        }
    }
}
