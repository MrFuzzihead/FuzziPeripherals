package com.mrfuzzihead.fuzziperipherals.content.sensor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.Vec3;

import com.mrfuzzihead.fuzziperipherals.Config;

import dan200.computercraft.api.peripheral.AttachedComputerSet;
import dan200.computercraft.api.peripheral.IComputerAccess;

/**
 * Per-sensor enter/leave tracking.
 *
 * <p>
 * The API methods are pure scans; events need state between ticks. This tracker is keyed by the sensor environment
 * (the block tile or the stable turtle environment) and only scans while a computer is attached. The first scan after
 * an attach establishes a baseline, so attaching a computer does not emit a burst of "enter" events.
 * </p>
 */
final class SensorEvents {

    private static final Map<ISensorEnvironment, Tracker> TRACKERS = java.util.Collections
        .synchronizedMap(new WeakHashMap<>());

    private SensorEvents() {}

    static void attach(ISensorEnvironment environment, IComputerAccess computer) {
        if (environment == null || computer == null) {
            return;
        }
        Tracker tracker;
        synchronized (TRACKERS) {
            tracker = TRACKERS.computeIfAbsent(environment, key -> new Tracker());
        }
        tracker.computers.add(computer);
    }

    static void detach(ISensorEnvironment environment, IComputerAccess computer) {
        if (environment == null || computer == null) {
            return;
        }
        Tracker tracker;
        synchronized (TRACKERS) {
            tracker = TRACKERS.get(environment);
        }
        if (tracker != null) {
            tracker.computers.remove(computer);
            if (!tracker.computers.hasComputers()) {
                synchronized (TRACKERS) {
                    TRACKERS.remove(environment);
                }
            }
        }
    }

    /** Called once per server tick by the block or turtle upgrade. */
    static void tick(ISensorEnvironment environment) {
        if (environment == null || environment.getWorld() == null || environment.getWorld().isRemote) {
            return;
        }
        if (!Config.sensorEntityEvents && !Config.sensorPlayerEvents) {
            return;
        }
        Tracker tracker;
        synchronized (TRACKERS) {
            tracker = TRACKERS.get(environment);
        }
        if (tracker == null || !tracker.computers.hasComputers()) {
            return;
        }

        List<EntityLivingBase> living = livingEntities(environment);
        Set<Integer> entities = new HashSet<>();
        Map<Integer, String> entityTypes = new HashMap<>();
        Map<Integer, String> entityNames = new HashMap<>();
        Map<UUID, String> players = new HashMap<>();

        for (EntityLivingBase entity : living) {
            if (entity instanceof EntityPlayer) {
                EntityPlayer player = (EntityPlayer) entity;
                players.put(player.getUniqueID(), player.getCommandSenderName());
            } else {
                int id = entity.getEntityId();
                entities.add(id);
                entityTypes.put(id, typeName(entity));
                entityNames.put(id, entity.getCommandSenderName());
            }
        }

        if (!tracker.initialized) {
            tracker.entities.addAll(entities);
            tracker.entityTypes.putAll(entityTypes);
            tracker.entityNames.putAll(entityNames);
            tracker.players.putAll(players);
            tracker.initialized = true;
            return;
        }

        if (Config.sensorEntityEvents) {
            for (Integer id : entities) {
                if (!tracker.entities.contains(id)) {
                    queue(
                        tracker,
                        "entity_enter",
                        id,
                        entityTypes.get(id),
                        entityNames.get(id),
                        distance(environment, entityById(environment, id)));
                }
            }
            for (Integer id : new ArrayList<>(tracker.entities)) {
                if (!entities.contains(id)) {
                    queue(tracker, "entity_leave", id, tracker.entityTypes.get(id));
                }
            }
            tracker.entities.clear();
            tracker.entities.addAll(entities);
            tracker.entityTypes.clear();
            tracker.entityTypes.putAll(entityTypes);
            tracker.entityNames.clear();
            tracker.entityNames.putAll(entityNames);
        }

        if (Config.sensorPlayerEvents) {
            for (Map.Entry<UUID, String> player : players.entrySet()) {
                if (!tracker.players.containsKey(player.getKey())) {
                    queue(
                        tracker,
                        "player_enter",
                        player.getValue(),
                        player.getKey()
                            .toString());
                }
            }
            for (Map.Entry<UUID, String> player : tracker.players.entrySet()) {
                if (!players.containsKey(player.getKey())) {
                    queue(
                        tracker,
                        "player_leave",
                        player.getValue(),
                        player.getKey()
                            .toString());
                }
            }
            tracker.players.clear();
            tracker.players.putAll(players);
        }
    }

    static boolean hasLivingEntity(ISensorEnvironment environment, boolean playersOnly) {
        for (EntityLivingBase entity : livingEntities(environment)) {
            if (!playersOnly || entity instanceof EntityPlayer) {
                return true;
            }
        }
        return false;
    }

    private static List<EntityLivingBase> livingEntities(ISensorEnvironment environment) {
        if (environment == null || environment.getWorld() == null) {
            return java.util.Collections.emptyList();
        }
        Vec3 location = environment.getLocation();
        double range = environment.getSensorRange();
        AxisAlignedBB box = AxisAlignedBB
            .getBoundingBox(
                location.xCoord,
                location.yCoord,
                location.zCoord,
                location.xCoord + 1,
                location.yCoord + 1,
                location.zCoord + 1)
            .expand(range, range, range);
        List<EntityLivingBase> found = environment.getWorld()
            .getEntitiesWithinAABB(EntityLivingBase.class, box);
        List<EntityLivingBase> result = new ArrayList<>();
        double rangeSq = range * range;
        for (EntityLivingBase entity : found) {
            if (entity.isEntityAlive() && distanceSq(environment, entity) <= rangeSq) {
                result.add(entity);
            }
        }
        return result;
    }

    private static Entity entityById(ISensorEnvironment environment, int id) {
        return environment.getWorld() == null ? null
            : environment.getWorld()
                .getEntityByID(id);
    }

    private static String typeName(Entity entity) {
        if (entity instanceof net.minecraft.entity.item.EntityMinecart) {
            return "minecart";
        }
        if (entity instanceof net.minecraft.entity.item.EntityItem) {
            return "item";
        }
        if (entity instanceof net.minecraft.entity.item.EntityItemFrame) {
            return "item_frame";
        }
        if (entity instanceof net.minecraft.entity.item.EntityPainting) {
            return "painting";
        }
        return "mob";
    }

    private static double distance(ISensorEnvironment environment, Entity entity) {
        return entity == null ? 0.0D : Math.sqrt(distanceSq(environment, entity));
    }

    private static double distanceSq(ISensorEnvironment environment, Entity entity) {
        Vec3 location = environment.getLocation();
        double dx = entity.posX - (location.xCoord + 0.5);
        double dy = entity.posY - (location.yCoord + 0.5);
        double dz = entity.posZ - (location.zCoord + 0.5);
        return dx * dx + dy * dy + dz * dz;
    }

    private static void queue(Tracker tracker, String event, Object... arguments) {
        tracker.computers.queueEvent(event, arguments);
    }

    private static final class Tracker {

        private final AttachedComputerSet computers = new AttachedComputerSet();
        private final Set<Integer> entities = new HashSet<>();
        private final Map<Integer, String> entityTypes = new HashMap<>();
        private final Map<Integer, String> entityNames = new HashMap<>();
        private final Map<UUID, String> players = new HashMap<>();
        private boolean initialized;
    }
}
