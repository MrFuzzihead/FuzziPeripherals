package com.mrfuzzihead.fuzziperipherals.content.sensor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityItemFrame;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.item.EntityPainting;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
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
import com.mrfuzzihead.fuzziperipherals.core.meta.EntityMetadata;
import com.mrfuzzihead.fuzziperipherals.core.util.EntityNames;

import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IComputerAccess;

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

    @Override
    public Set<String> getAdditionalTypes() {
        Set<String> types = new LinkedHashSet<>();
        types.add("playerSensor");
        types.add("player_sensor");
        return types;
    }

    @Override
    public void attach(Object target, IComputerAccess computer) {
        if (target instanceof ISensorEnvironment) {
            SensorEvents.attach((ISensorEnvironment) target, computer);
        }
    }

    @Override
    public void detach(Object target, IComputerAccess computer) {
        if (target instanceof ISensorEnvironment) {
            SensorEvents.detach((ISensorEnvironment) target, computer);
        }
    }

    @ScriptCallable(
        name = "getEntityIds",
        description = "Get entity ids of one type within the sensor range, nearest first.",
        returnTypes = { ReturnType.TABLE })
    public List<Integer> getEntityIds(ISensorEnvironment sensor,
        @Arg(
            name = "type",
            description = "Entity type: mob, minecart, item, item_frame or painting.") SensorEntityType type,
        @Optionals @Arg(
            name = "name",
            description = "Optional case-insensitive name substring.",
            isNullable = true) String name) {
        List<Integer> ids = new ArrayList<>();
        for (Entity entity : entities(sensor, type.entityClass, sensor.getSensorRange())) {
            if (name == null || entity.getCommandSenderName()
                .toLowerCase()
                .contains(name.toLowerCase())) {
                ids.add(entity.getEntityId());
            }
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
        name = "sense",
        description = "Get every living entity within range, nearest first, with curated data.",
        returnTypes = { ReturnType.TABLE })
    public List<Map<Object, Object>> sense(ISensorEnvironment sensor) {
        List<Map<Object, Object>> result = new ArrayList<>();
        for (Entity entity : entities(sensor, EntityLiving.class, sensor.getSensorRange())) {
            result.add(entityData(sensor, entity, SensorEntityType.MOB));
        }
        return result;
    }

    @ScriptCallable(
        name = "getEntityByUUID",
        description = "Find one living entity by UUID within range.",
        returnTypes = { ReturnType.TABLE })
    public Map<Object, Object> getEntityByUUID(ISensorEnvironment sensor,
        @Arg(name = "uuid", description = "Entity UUID.") UUID uuid) {
        Entity entity = findEntity(sensor, uuid, null, sensor.getSensorRange());
        return entity == null ? null : entityData(sensor, entity, typeOf(entity));
    }

    @ScriptCallable(
        name = "getEntityByName",
        description = "Find one living entity by display name within range.",
        returnTypes = { ReturnType.TABLE })
    public Map<Object, Object> getEntityByName(ISensorEnvironment sensor,
        @Arg(name = "name", description = "Entity name.") String name) {
        Entity entity = findEntity(sensor, null, name, sensor.getSensorRange());
        return entity == null ? null : entityData(sensor, entity, typeOf(entity));
    }

    @ScriptCallable(
        name = "getClosestEntity",
        description = "Get the nearest entity of a type, or nil.",
        returnTypes = { ReturnType.TABLE })
    public Map<Object, Object> getClosestEntity(ISensorEnvironment sensor,
        @Arg(name = "type", description = "Entity type.") SensorEntityType type) {
        List<? extends Entity> entities = entities(sensor, type.entityClass, sensor.getSensorRange());
        return entities.isEmpty() ? null : entityData(sensor, entities.get(0), type);
    }

    @ScriptCallable(
        name = "getClosestPlayer",
        description = "Get the nearest player, or nil.",
        returnTypes = { ReturnType.TABLE })
    public Map<Object, Object> getClosestPlayer(ISensorEnvironment sensor) throws LuaException {
        List<EntityPlayer> players = playerList(sensor, sensor.getSensorRange());
        return players.isEmpty() ? null : playerData(sensor, players.get(0));
    }

    @ScriptCallable(
        name = "canSeeEntity",
        description = "Whether a block line of sight exists to an entity id.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean canSeeEntity(ISensorEnvironment sensor, @Arg(name = "id", description = "Entity id.") int id,
        @Arg(name = "type", description = "Entity type.") SensorEntityType type) {
        Entity entity = sensor.getWorld()
            .getEntityByID(id);
        return entity != null && type.entityClass.isInstance(entity)
            && entity.isEntityAlive()
            && distanceSq(sensor, entity) <= sensor.getSensorRange() * sensor.getSensorRange()
            && hasLineOfSight(sensor, entity);
    }

    @ScriptCallable(
        name = "canSeePlayer",
        description = "Whether a block line of sight exists to a named player in range.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean canSeePlayer(ISensorEnvironment sensor,
        @Arg(name = "name", description = "Player username.") String name) {
        EntityPlayer player = sensor.getWorld()
            .getPlayerEntityByName(name);
        return player != null && player.isEntityAlive()
            && distanceSq(sensor, player) <= sensor.getSensorRange() * sensor.getSensorRange()
            && hasLineOfSight(sensor, player);
    }

    @ScriptCallable(
        name = "getMobIds",
        description = "Deprecated alias for getEntityIds(\"mob\").",
        returnTypes = { ReturnType.TABLE })
    public List<Integer> getMobIds(ISensorEnvironment sensor) {
        return getEntityIds(sensor, SensorEntityType.MOB, null);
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
        return getEntityIds(sensor, SensorEntityType.MINECART, null);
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
        name = "getPlayersInRange",
        description = "Get players within a radius, clamped to the sensor range.",
        returnTypes = { ReturnType.TABLE })
    public List<Map<Object, Object>> getPlayersInRange(ISensorEnvironment sensor,
        @Arg(name = "range", description = "Radius in blocks.") int range) throws LuaException {
        if (range <= 0) {
            throw new LuaException("range must be positive");
        }
        return playerData(sensor, playerList(sensor, Math.min(range, sensor.getSensorRange())));
    }

    @ScriptCallable(
        name = "isPlayersInRange",
        description = "Whether any player is within a radius.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isPlayersInRange(ISensorEnvironment sensor,
        @Arg(name = "range", description = "Radius in blocks.") int range) throws LuaException {
        if (range <= 0) {
            throw new LuaException("range must be positive");
        }
        return !playerList(sensor, Math.min(range, sensor.getSensorRange())).isEmpty();
    }

    @ScriptCallable(
        name = "isPlayerInRange",
        description = "Whether a named player is within a radius.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isPlayerInRange(ISensorEnvironment sensor,
        @Arg(name = "range", description = "Radius in blocks.") int range,
        @Arg(name = "name", description = "Player username.") String name) throws LuaException {
        if (range <= 0) {
            throw new LuaException("range must be positive");
        }
        EntityPlayer player = sensor.getWorld()
            .getPlayerEntityByName(name);
        int effective = Math.min(range, sensor.getSensorRange());
        return player != null && player.isEntityAlive() && distanceSq(sensor, player) <= effective * effective;
    }

    @ScriptCallable(
        name = "getPlayersInCubic",
        description = "Get players inside a box with the given half-extents around the sensor.",
        returnTypes = { ReturnType.TABLE })
    public List<Map<Object, Object>> getPlayersInCubic(ISensorEnvironment sensor,
        @Arg(name = "x", description = "X half-extent in blocks.") int x,
        @Arg(name = "y", description = "Y half-extent in blocks.") int y,
        @Arg(name = "z", description = "Z half-extent in blocks.") int z) throws LuaException {
        return playerData(sensor, playersInCubic(sensor, x, y, z));
    }

    @ScriptCallable(
        name = "isPlayersInCubic",
        description = "Whether any player is inside a box with the given half-extents.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isPlayersInCubic(ISensorEnvironment sensor,
        @Arg(name = "x", description = "X half-extent in blocks.") int x,
        @Arg(name = "y", description = "Y half-extent in blocks.") int y,
        @Arg(name = "z", description = "Z half-extent in blocks.") int z) throws LuaException {
        return !playersInCubic(sensor, x, y, z).isEmpty();
    }

    @ScriptCallable(
        name = "getPlayerPos",
        description = "Get a player's position by name, rounded to an optional number of decimals.",
        returnTypes = { ReturnType.TABLE })
    public Map<Object, Object> getPlayerPos(ISensorEnvironment sensor,
        @Arg(name = "name", description = "Player username.") String name,
        @Optionals @Arg(
            name = "decimals",
            description = "Decimal places, 0-4; defaults to 0.",
            isNullable = true) Integer decimals)
        throws LuaException {
        EntityPlayer player = sensor.getWorld()
            .getPlayerEntityByName(name);
        if (player == null || !player.isEntityAlive()) {
            throw new LuaException("Player not found");
        }
        if (distanceSq(sensor, player) > sensor.getSensorRange() * sensor.getSensorRange()) {
            throw new LuaException("Player is outside the sensor range");
        }
        int places = decimals == null ? 0 : Math.max(0, Math.min(4, decimals));
        double unit = Math.pow(10, places);
        Map<Object, Object> data = new LinkedHashMap<>();
        data.put("name", player.getCommandSenderName());
        data.put(
            "uuid",
            player.getUniqueID()
                .toString());
        data.put("x", Math.floor(player.posX * unit) / unit);
        data.put("y", Math.floor(player.posY * unit) / unit);
        data.put("z", Math.floor(player.posZ * unit) / unit);
        data.put("dimension", player.dimension);
        return data;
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
            if (!entity.isEntityAlive()) {
                continue;
            }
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

    private static List<EntityPlayer> playersInCubic(ISensorEnvironment sensor, int x, int y, int z)
        throws LuaException {
        if (x <= 0 || y <= 0 || z <= 0) {
            throw new LuaException("half-extents must be positive");
        }
        int max = sensor.getSensorRange();
        int dx = Math.min(x, max);
        int dy = Math.min(y, max);
        int dz = Math.min(z, max);
        Vec3 location = sensor.getLocation();
        double cx = location.xCoord + 0.5;
        double cy = location.yCoord + 0.5;
        double cz = location.zCoord + 0.5;
        AxisAlignedBB box = AxisAlignedBB.getBoundingBox(cx - dx, cy - dy, cz - dz, cx + dx, cy + dy, cz + dz);
        List<EntityPlayer> found = sensor.getWorld()
            .getEntitiesWithinAABB(EntityPlayer.class, box);
        List<EntityPlayer> result = new ArrayList<>();
        for (EntityPlayer player : found) {
            if (player.isEntityAlive()) {
                result.add(player);
            }
        }
        result.sort(Comparator.comparingDouble(player -> distanceSq(sensor, player)));
        return result;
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
        if (player == null || !player.isEntityAlive()) {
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
        data.put("position", position(player.posX, player.posY, player.posZ));
        return data;
    }

    static Map<Object, Object> position(double x, double y, double z) {
        Map<Object, Object> position = new LinkedHashMap<>();
        position.put("x", x);
        position.put("y", y);
        position.put("z", z);
        return position;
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
        data.put("player", entity instanceof EntityPlayer);
        data.put("position", position(entity.posX, entity.posY, entity.posZ));
        if (entity.riddenByEntity != null) {
            data.put("riddenBy", entity.riddenByEntity.getEntityId());
        }
        if (entity.ridingEntity != null) {
            data.put("ridingEntity", entity.ridingEntity.getEntityId());
        }
        EntityNames.putEntity(data, entity);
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
        if (Config.sensorMetadata) {
            EntityMetadata.append(entity, data);
        }
        return data;
    }

    private static boolean hasLineOfSight(ISensorEnvironment sensor, Entity entity) {
        Vec3 location = sensor.getLocation();
        Vec3 start = Vec3.createVectorHelper(location.xCoord + 0.5, location.yCoord + 0.5, location.zCoord + 0.5);
        Vec3 end = Vec3.createVectorHelper(entity.posX, entity.posY + entity.getEyeHeight(), entity.posZ);
        Vec3 direction = Vec3
            .createVectorHelper(end.xCoord - start.xCoord, end.yCoord - start.yCoord, end.zCoord - start.zCoord);
        double length = direction.lengthVector();
        if (length <= 1.1D) {
            return true;
        }
        // Start just outside the sensor block; otherwise the ray hits the sensor itself.
        Vec3 rayStart = start.addVector(
            direction.xCoord / length * 1.1D,
            direction.yCoord / length * 1.1D,
            direction.zCoord / length * 1.1D);
        MovingObjectPosition hit = sensor.getWorld()
            .rayTraceBlocks(rayStart, end);
        return hit == null || hit.hitVec.distanceTo(rayStart) >= end.distanceTo(rayStart) - 0.1D;
    }

    private static Entity findEntity(ISensorEnvironment sensor, UUID uuid, String name, double range) {
        for (Entity entity : entities(sensor, Entity.class, range)) {
            if (uuid != null && !uuid.equals(entity.getUniqueID())) {
                continue;
            }
            if (name != null && !name.equalsIgnoreCase(entity.getCommandSenderName())) {
                continue;
            }
            return entity;
        }
        return null;
    }

    private static SensorEntityType typeOf(Entity entity) {
        if (entity instanceof EntityMinecart) {
            return SensorEntityType.MINECART;
        }
        if (entity instanceof EntityItem) {
            return SensorEntityType.ITEM;
        }
        if (entity instanceof EntityItemFrame) {
            return SensorEntityType.ITEM_FRAME;
        }
        if (entity instanceof EntityPainting) {
            return SensorEntityType.PAINTING;
        }
        return SensorEntityType.MOB;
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
        EntityNames.putBlock(data, block);
        data.put("meta", world.getBlockMetadata(x, y, z));
        TileEntity tile = world.getTileEntity(x, y, z);
        data.put(
            "tile",
            tile == null ? null
                : tile.getClass()
                    .getName());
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
