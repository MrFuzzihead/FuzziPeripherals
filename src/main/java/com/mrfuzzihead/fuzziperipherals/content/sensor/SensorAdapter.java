package com.mrfuzzihead.fuzziperipherals.content.sensor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityItemFrame;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Optionals;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import dan200.computercraft.api.lua.LuaException;

/**
 * The sensor adapter. It scans only loaded chunks, clamps every result to the sensor's effective range, and returns
 * curated data rather than arbitrary NBT.
 */
@Asynchronous
@PeripheralTypeId("sensor")
@FeatureGroup("fuzziperipherals-sensor")
public final class SensorAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return ISensorEnvironment.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_sensor";
    }

    @ScriptCallable(
        name = "getEntityIds",
        description = "Get entity ids of one type within the sensor range, nearest first.",
        returnTypes = { ReturnType.TABLE })
    public List<Integer> getEntityIds(ISensorEnvironment sensor,
        @Arg(
            name = "type",
            description = "Entity type: mob, minecart, item, item_frame or painting.") SensorEntityType type) {
        List<Integer> ids = new ArrayList<>();
        for (Entity entity : entities(sensor, type.entityClass, sensor.getSensorRange())) {
            ids.add(entity.getEntityId());
        }
        return ids;
    }

    @ScriptCallable(
        name = "getEntityData",
        description = "Get curated data for an entity id returned by getEntityIds().",
        returnTypes = { ReturnType.TABLE })
    public Map<Object, Object> getEntityData(ISensorEnvironment sensor,
        @Arg(name = "id", description = "Entity id from getEntityIds().") int id,
        @Arg(name = "type", description = "Entity type the id belongs to.") SensorEntityType type) throws LuaException {
        Entity entity = sensor.getWorld()
            .getEntityByID(id);
        if (entity == null || !type.entityClass.isInstance(entity)) {
            throw new LuaException(
                "Entity " + id
                    + " is not a "
                    + type.name()
                        .toLowerCase());
        }
        if (distanceSq(sensor, entity) > sensor.getSensorRange() * sensor.getSensorRange()) {
            throw new LuaException("Entity " + id + " is outside the sensor range");
        }
        return entityData(sensor, entity, type);
    }

    @ScriptCallable(
        name = "getMobIds",
        description = "Deprecated alias for getEntityIds(\"mob\").",
        returnTypes = { ReturnType.TABLE })
    public List<Integer> getMobIds(ISensorEnvironment sensor) {
        return getEntityIds(sensor, SensorEntityType.MOB);
    }

    @ScriptCallable(
        name = "getMobData",
        description = "Deprecated alias for getEntityData(id, \"mob\").",
        returnTypes = { ReturnType.TABLE })
    public Map<Object, Object> getMobData(ISensorEnvironment sensor,
        @Arg(name = "id", description = "Entity id from getMobIds().") int id) throws LuaException {
        return getEntityData(sensor, id, SensorEntityType.MOB);
    }

    @ScriptCallable(
        name = "getMinecartIds",
        description = "Deprecated alias for getEntityIds(\"minecart\").",
        returnTypes = { ReturnType.TABLE })
    public List<Integer> getMinecartIds(ISensorEnvironment sensor) {
        return getEntityIds(sensor, SensorEntityType.MINECART);
    }

    @ScriptCallable(
        name = "getMinecartData",
        description = "Deprecated alias for getEntityData(id, \"minecart\").",
        returnTypes = { ReturnType.TABLE })
    public Map<Object, Object> getMinecartData(ISensorEnvironment sensor,
        @Arg(name = "id", description = "Entity id from getMinecartIds().") int id) throws LuaException {
        return getEntityData(sensor, id, SensorEntityType.MINECART);
    }

    @ScriptCallable(
        name = "getPlayers",
        description = "Get players within range, nearest first.",
        returnTypes = { ReturnType.TABLE })
    public List<Map<Object, Object>> getPlayers(ISensorEnvironment sensor) throws LuaException {
        return playerData(sensor, playerList(sensor, sensor.getSensorRange()));
    }

    @ScriptCallable(
        name = "getNearbyPlayers",
        description = "Get players within an optional range, nearest first.",
        returnTypes = { ReturnType.TABLE })
    public List<Map<Object, Object>> getNearbyPlayers(ISensorEnvironment sensor,
        @Optionals @Arg(
            name = "range",
            description = "Optional range in blocks, clamped to the sensor range.",
            isNullable = true) Integer range)
        throws LuaException {
        int effective = range == null ? sensor.getSensorRange() : range;
        if (effective <= 0) {
            throw new LuaException("range must be positive");
        }
        return playerData(sensor, playerList(sensor, Math.min(effective, sensor.getSensorRange())));
    }

    @ScriptCallable(
        name = "getPlayerByName",
        description = "Get one player's data by username if they are in range.",
        returnTypes = { ReturnType.TABLE })
    public Map<Object, Object> getPlayerByName(ISensorEnvironment sensor,
        @Arg(name = "name", description = "Player username.") String name) throws LuaException {
        EntityPlayer player = sensor.getWorld()
            .getPlayerEntityByName(name);
        return playerData(sensor, player);
    }

    @ScriptCallable(
        name = "getPlayerByUUID",
        description = "Get one player's data by UUID if they are in range.",
        returnTypes = { ReturnType.TABLE })
    public Map<Object, Object> getPlayerByUUID(ISensorEnvironment sensor,
        @Arg(name = "uuid", description = "Player UUID.") UUID uuid) throws LuaException {
        EntityPlayer player = sensor.getWorld()
            .func_152378_a(uuid);
        return playerData(sensor, player);
    }

    @ScriptCallable(
        name = "sonicScan",
        description = "Scan nearby blocks and return their offset, type and ComputerCraft colour bitmask.",
        returnTypes = { ReturnType.TABLE })
    public List<Map<Object, Object>> sonicScan(ISensorEnvironment sensor) {
        int radius = scanRadius(sensor.getSensorRange());
        int sx = MathHelper.floor_double(sensor.getLocation().xCoord);
        int sy = MathHelper.floor_double(sensor.getLocation().yCoord);
        int sz = MathHelper.floor_double(sensor.getLocation().zCoord);
        List<Map<Object, Object>> result = new ArrayList<>();
        int rangeSq = radius * radius;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (!inScanRange(dx, dy, dz, rangeSq)) {
                        continue;
                    }
                    Map<Object, Object> block = describeBlock(sensor.getWorld(), sx, sy, sz, dx, dy, dz);
                    if (block != null) {
                        result.add(block);
                    }
                }
            }
        }
        return result;
    }

    @ScriptCallable(
        name = "sonicScanTarget",
        description = "Describe one block by offset from the sensor.",
        returnTypes = { ReturnType.TABLE })
    public Map<Object, Object> sonicScanTarget(ISensorEnvironment sensor,
        @Arg(name = "dx", description = "X offset.") int dx, @Arg(name = "dy", description = "Y offset.") int dy,
        @Arg(name = "dz", description = "Z offset.") int dz) {
        int radius = scanRadius(sensor.getSensorRange());
        if (!inScanRange(dx, dy, dz, radius * radius)) {
            return null;
        }
        int sx = MathHelper.floor_double(sensor.getLocation().xCoord);
        int sy = MathHelper.floor_double(sensor.getLocation().yCoord);
        int sz = MathHelper.floor_double(sensor.getLocation().zCoord);
        return describeBlock(sensor.getWorld(), sx, sy, sz, dx, dy, dz);
    }

    @ScriptCallable(
        name = "getRange",
        description = "Get the sensor's effective range in blocks.",
        returnTypes = { ReturnType.NUMBER })
    public int getRange(ISensorEnvironment sensor) {
        return sensor.getSensorRange();
    }

    @ScriptCallable(
        name = "setRange",
        description = "Set the sensor's stored range.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean setRange(ISensorEnvironment sensor,
        @Arg(name = "range", description = "Range in blocks, clamped to the configured maximum.") int range) {
        return sensor.setSensorRange(range);
    }

    @ScriptCallable(
        name = "getEntityTypes",
        description = "List the entity type names accepted by getEntityIds().",
        returnTypes = { ReturnType.TABLE })
    public List<String> getEntityTypes(ISensorEnvironment sensor) {
        List<String> types = new ArrayList<>();
        for (SensorEntityType type : SensorEntityType.values()) {
            types.add(
                type.name()
                    .toLowerCase());
        }
        return types;
    }

    private static <T extends Entity> List<T> entities(ISensorEnvironment sensor, Class<T> type, double range) {
        AxisAlignedBB box = box(sensor, range);
        List<T> found = sensor.getWorld()
            .getEntitiesWithinAABB(type, box);
        List<T> result = new ArrayList<>();
        double rangeSq = range * range;
        for (T entity : found) {
            if (distanceSq(sensor, entity) <= rangeSq) {
                result.add(entity);
            }
        }
        result.sort(Comparator.comparingDouble(entity -> distanceSq(sensor, entity)));
        return result;
    }

    private static List<EntityPlayer> playerList(ISensorEnvironment sensor, double range) {
        return entities(sensor, EntityPlayer.class, range);
    }

    private static List<Map<Object, Object>> playerData(ISensorEnvironment sensor, List<EntityPlayer> players)
        throws LuaException {
        List<Map<Object, Object>> result = new ArrayList<>(players.size());
        for (EntityPlayer player : players) {
            result.add(playerData(sensor, player));
        }
        return result;
    }

    private static Map<Object, Object> playerData(ISensorEnvironment sensor, EntityPlayer player) throws LuaException {
        if (player == null) {
            throw new LuaException("Player not found");
        }
        if (distanceSq(sensor, player) > sensor.getSensorRange() * sensor.getSensorRange()) {
            throw new LuaException("Player is outside the sensor range");
        }
        Map<Object, Object> data = new LinkedHashMap<>();
        data.put("name", player.getCommandSenderName());
        data.put(
            "uuid",
            player.getUniqueID()
                .toString());
        data.put("distance", Math.sqrt(distanceSq(sensor, player)));
        data.put("x", player.posX);
        data.put("y", player.posY);
        data.put("z", player.posZ);
        data.put("dimension", player.dimension);
        data.put("creative", player.capabilities.isCreativeMode);
        data.put("sneaking", player.isSneaking());
        data.put("sprinting", player.isSprinting());
        return data;
    }

    private static Map<Object, Object> entityData(ISensorEnvironment sensor, Entity entity, SensorEntityType type) {
        Map<Object, Object> data = new LinkedHashMap<>();
        data.put("id", entity.getEntityId());
        data.put(
            "type",
            type.name()
                .toLowerCase());
        data.put("name", entity.getCommandSenderName());
        data.put(
            "uuid",
            entity.getUniqueID()
                .toString());
        data.put("x", entity.posX);
        data.put("y", entity.posY);
        data.put("z", entity.posZ);
        data.put("distance", Math.sqrt(distanceSq(sensor, entity)));
        if (entity instanceof EntityLivingBase) {
            EntityLivingBase living = (EntityLivingBase) entity;
            data.put("health", living.getHealth());
            data.put("maxHealth", living.getMaxHealth());
            data.put("heldItem", living.getHeldItem());
        }
        if (entity instanceof EntityItem) {
            data.put("item", ((EntityItem) entity).getEntityItem());
        }
        if (entity instanceof EntityItemFrame) {
            data.put("item", ((EntityItemFrame) entity).getDisplayedItem());
        }
        return data;
    }

    private static Map<Object, Object> describeBlock(World world, int sx, int sy, int sz, int dx, int dy, int dz) {
        int x = sx + dx;
        int y = sy + dy;
        int z = sz + dz;
        if (!world.blockExists(x, y, z)) {
            return null;
        }
        Block block = world.getBlock(x, y, z);
        Map<Object, Object> data = new LinkedHashMap<>();
        data.put("x", dx);
        data.put("y", dy);
        data.put("z", dz);
        data.put("type", blockType(world, block, x, y, z));
        data.put("color", SensorColors.bitmask(block, world, x, y, z));
        String name = Block.blockRegistry.getNameForObject(block);
        data.put("name", name == null ? "" : name);
        data.put("meta", world.getBlockMetadata(x, y, z));
        return data;
    }

    private static String blockType(World world, Block block, int x, int y, int z) {
        if (block == null || world.isAirBlock(x, y, z)) {
            return "AIR";
        }
        if (block.getMaterial()
            .isLiquid()) {
            return "LIQUID";
        }
        if (block.getMaterial()
            .isSolid()) {
            return "SOLID";
        }
        return "UNKNOWN";
    }

    private static AxisAlignedBB box(ISensorEnvironment sensor, double range) {
        Vec3 location = sensor.getLocation();
        return AxisAlignedBB
            .getBoundingBox(
                location.xCoord,
                location.yCoord,
                location.zCoord,
                location.xCoord + 1,
                location.yCoord + 1,
                location.zCoord + 1)
            .expand(range, range, range);
    }

    private static double distanceSq(ISensorEnvironment sensor, Entity entity) {
        Vec3 location = sensor.getLocation();
        double dx = entity.posX - (location.xCoord + 0.5);
        double dy = entity.posY - (location.yCoord + 0.5);
        double dz = entity.posZ - (location.zCoord + 0.5);
        return dx * dx + dy * dy + dz * dz;
    }

    private static int scanRadius(int sensorRange) {
        int radius = Math.max(0, 1 + sensorRange / 2);
        int budget = Math.max(1, Config.sensorMaxScanBlocks);
        while (radius > 0 && volume(radius) > budget) {
            radius--;
        }
        return radius;
    }

    private static long volume(int radius) {
        long side = 2L * radius + 1L;
        return side * side * side;
    }

    private static boolean inScanRange(int dx, int dy, int dz, int rangeSq) {
        int distanceSq = dx * dx + dy * dy + dz * dz;
        return distanceSq != 0 && distanceSq <= rangeSq;
    }
}
