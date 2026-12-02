package com.mrfuzzihead.fuzziperipherals.content.tool;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.world.BlockEvent;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * Captures drops produced by the fake tool-host player while a dig or attack is in progress.
 *
 * <p>
 * The fake player is not in the world's player list, so vanilla would drop harvested items at the
 * turtle's feet. These short-lived consumers move block and entity drops into the fake player's
 * inventory; {@link ToolHostPlayer#unload} then writes that inventory back to the turtle.
 * </p>
 */
public final class ToolHostEvents {

    public interface IDropConsumer {

        void consumeDrop(ItemStack stack);
    }

    public static final ToolHostEvents INSTANCE = new ToolHostEvents();

    private static final Map<BlockKey, IDropConsumer> BLOCK_CONSUMERS = new HashMap<>();
    private static final Map<Entity, IDropConsumer> ENTITY_CONSUMERS = new HashMap<>();

    private ToolHostEvents() {}

    public static void addBlockConsumer(World world, int x, int y, int z, IDropConsumer consumer) {
        BLOCK_CONSUMERS.put(new BlockKey(world, x, y, z), consumer);
    }

    public static void removeBlockConsumer(World world, int x, int y, int z) {
        BLOCK_CONSUMERS.remove(new BlockKey(world, x, y, z));
    }

    public static void addEntityConsumer(Entity entity, IDropConsumer consumer) {
        if (!entity.captureDrops && (entity.capturedDrops == null || entity.capturedDrops.isEmpty())) {
            entity.captureDrops = true;
            ENTITY_CONSUMERS.put(entity, consumer);
        }
    }

    public static void removeEntityConsumer(Entity entity) {
        IDropConsumer consumer = ENTITY_CONSUMERS.remove(entity);
        if (consumer != null && entity.captureDrops) {
            entity.captureDrops = false;
            if (entity.capturedDrops != null && !entity.capturedDrops.isEmpty()) {
                for (EntityItem item : entity.capturedDrops) {
                    consumer.consumeDrop(item.getEntityItem());
                }
                entity.capturedDrops.clear();
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onHarvestDrops(BlockEvent.HarvestDropsEvent event) {
        if (BLOCK_CONSUMERS.isEmpty()) {
            return;
        }
        IDropConsumer consumer = BLOCK_CONSUMERS.get(new BlockKey(event.world, event.x, event.y, event.z));
        if (consumer == null) {
            return;
        }
        for (ItemStack drop : event.drops) {
            if (event.world.rand.nextFloat() <= event.dropChance) {
                consumer.consumeDrop(drop);
            }
        }
        event.drops.clear();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onEntityDrops(LivingDropsEvent event) {
        if (event.isCanceled()) {
            return;
        }
        IDropConsumer consumer = ENTITY_CONSUMERS.get(event.entity);
        if (consumer == null) {
            return;
        }
        for (EntityItem item : event.drops) {
            consumer.consumeDrop(item.getEntityItem());
        }
        event.drops.clear();
    }

    /** Drop any stale consumers when a server stops. */
    public static void reset() {
        BLOCK_CONSUMERS.clear();
        for (Entity entity : ENTITY_CONSUMERS.keySet()) {
            entity.captureDrops = false;
        }
        ENTITY_CONSUMERS.clear();
    }

    private static final class BlockKey {

        private final World world;
        private final int x;
        private final int y;
        private final int z;

        private BlockKey(World world, int x, int y, int z) {
            this.world = world;
            this.x = x;
            this.y = y;
            this.z = z;
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof BlockKey)) {
                return false;
            }
            BlockKey key = (BlockKey) other;
            return x == key.x && y == key.y && z == key.z && world == key.world;
        }

        @Override
        public int hashCode() {
            int result = System.identityHashCode(world);
            result = 31 * result + x;
            result = 31 * result + y;
            result = 31 * result + z;
            return result;
        }
    }
}
