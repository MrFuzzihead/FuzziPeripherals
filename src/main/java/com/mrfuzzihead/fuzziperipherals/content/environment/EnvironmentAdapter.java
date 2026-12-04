package com.mrfuzzihead.fuzziperipherals.content.environment;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

/**
 * The environment sensor adapter: biome, weather, light, dimension, moon and sleep information.
 *
 * <p>
 * World time and calendar methods are deliberately absent: ComputerCraft already exposes
 * {@code os.time}, {@code os.day}, {@code os.date} and {@code os.epoch}. Entity scans belong to the sensor.
 * </p>
 */
@Asynchronous
@PeripheralTypeId("environment_sensor")
@FeatureGroup("fuzziperipherals-environment")
public final class EnvironmentAdapter implements IPeripheralAdapter {

    private static final String[] MOON_NAMES = new String[] { "Full moon", "Waning gibbous", "Third quarter",
        "Waning crescent", "New moon", "Waxing crescent", "First quarter", "Waxing gibbous" };

    @Override
    public Class<?> getTargetClass() {
        return IEnvironmentEnvironment.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_environment";
    }

    @Override
    public Set<String> getAdditionalTypes() {
        Set<String> types = new LinkedHashSet<>();
        types.add("environmentScanner");
        return types;
    }

    @ScriptCallable(
        name = "getBiome",
        description = "Get the biome name at the sensor position.",
        returnTypes = { ReturnType.STRING })
    public String getBiome(IEnvironmentEnvironment sensor) {
        BiomeGenBase biome = biome(sensor);
        return biome == null ? "" : biome.biomeName;
    }

    @ScriptCallable(name = "getBiomeId", description = "Get the numeric biome id.", returnTypes = { ReturnType.NUMBER })
    public int getBiomeId(IEnvironmentEnvironment sensor) {
        BiomeGenBase biome = biome(sensor);
        return biome == null ? -1 : biome.biomeID;
    }

    @ScriptCallable(
        name = "getTemp",
        description = "Get the biome temperature category: COLD, MEDIUM or WARM.",
        returnTypes = { ReturnType.STRING })
    public String getTemp(IEnvironmentEnvironment sensor) {
        BiomeGenBase biome = biome(sensor);
        return biome == null ? ""
            : biome.getTempCategory()
                .name();
    }

    @ScriptCallable(name = "getTemperature", description = "Alias for getTemp().", returnTypes = { ReturnType.STRING })
    public String getTemperature(IEnvironmentEnvironment sensor) {
        return getTemp(sensor);
    }

    @ScriptCallable(
        name = "isSnow",
        description = "Whether the biome can have snow.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isSnow(IEnvironmentEnvironment sensor) {
        BiomeGenBase biome = biome(sensor);
        return biome != null && biome.getEnableSnow();
    }

    @ScriptCallable(
        name = "isRaining",
        description = "Whether it is raining at the sensor.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isRaining(IEnvironmentEnvironment sensor) {
        World world = sensor.getWorld();
        return world != null && world.isRaining();
    }

    @ScriptCallable(
        name = "isThunder",
        description = "Whether it is thundering at the sensor.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isThunder(IEnvironmentEnvironment sensor) {
        World world = sensor.getWorld();
        return world != null && world.isThundering();
    }

    @ScriptCallable(
        name = "isSunny",
        description = "Whether it is neither raining nor thundering.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isSunny(IEnvironmentEnvironment sensor) {
        return !isRaining(sensor) && !isThunder(sensor);
    }

    @ScriptCallable(
        name = "getWeather",
        description = "Get clear, rain or thunder.",
        returnTypes = { ReturnType.STRING })
    public String getWeather(IEnvironmentEnvironment sensor) {
        if (isThunder(sensor)) {
            return "thunder";
        }
        return isRaining(sensor) ? "rain" : "clear";
    }

    @ScriptCallable(
        name = "hasSky",
        description = "Whether this dimension has a sky.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean hasSky(IEnvironmentEnvironment sensor) {
        World world = sensor.getWorld();
        return world != null && !world.provider.isHellWorld;
    }

    @ScriptCallable(
        name = "getSkyLight",
        description = "Get the sky light level at the sensor.",
        returnTypes = { ReturnType.NUMBER })
    public int getSkyLight(IEnvironmentEnvironment sensor) {
        World world = sensor.getWorld();
        Vec3 location = sensor.getLocation();
        if (world == null) {
            return 0;
        }
        int x = MathHelper.floor_double(location.xCoord);
        int y = MathHelper.floor_double(location.yCoord) + 1;
        int z = MathHelper.floor_double(location.zCoord);
        return MathHelper
            .clamp_int(world.getSavedLightValue(EnumSkyBlock.Sky, x, y, z) - world.skylightSubtracted, 0, 15);
    }

    @ScriptCallable(
        name = "getSkyLightLevel",
        description = "Alias for getSkyLight().",
        returnTypes = { ReturnType.NUMBER })
    public int getSkyLightLevel(IEnvironmentEnvironment sensor) {
        return getSkyLight(sensor);
    }

    @ScriptCallable(
        name = "getBlockLight",
        description = "Get the block light level at the sensor.",
        returnTypes = { ReturnType.NUMBER })
    public int getBlockLight(IEnvironmentEnvironment sensor) {
        World world = sensor.getWorld();
        Vec3 location = sensor.getLocation();
        if (world == null) {
            return 0;
        }
        int x = MathHelper.floor_double(location.xCoord);
        int y = MathHelper.floor_double(location.yCoord) + 1;
        int z = MathHelper.floor_double(location.zCoord);
        return MathHelper.clamp_int(world.getSavedLightValue(EnumSkyBlock.Block, x, y, z), 0, 15);
    }

    @ScriptCallable(
        name = "getBlockLightLevel",
        description = "Alias for getBlockLight().",
        returnTypes = { ReturnType.NUMBER })
    public int getBlockLightLevel(IEnvironmentEnvironment sensor) {
        return getBlockLight(sensor);
    }

    @ScriptCallable(
        name = "getDayLightLevel",
        description = "Get the daylight level after the sun angle is applied.",
        returnTypes = { ReturnType.NUMBER })
    public int getDayLightLevel(IEnvironmentEnvironment sensor) {
        World world = sensor.getWorld();
        Vec3 location = sensor.getLocation();
        if (world == null) {
            return 0;
        }
        int x = MathHelper.floor_double(location.xCoord);
        int y = MathHelper.floor_double(location.yCoord) + 1;
        int z = MathHelper.floor_double(location.zCoord);
        int light = world.getSavedLightValue(EnumSkyBlock.Sky, x, y, z) - world.skylightSubtracted;
        if (light > 0) {
            float angle = world.getCelestialAngle(1.0F);
            if (angle < (float) Math.PI) {
                angle += (0.0F - angle) * 0.2F;
            } else {
                angle += ((float) Math.PI * 2.0F - angle) * 0.2F;
            }
            light = Math.round(light * MathHelper.cos(angle));
        }
        return MathHelper.clamp_int(light, 0, 15);
    }

    @ScriptCallable(name = "getDimension", description = "Get the dimension id.", returnTypes = { ReturnType.NUMBER })
    public int getDimension(IEnvironmentEnvironment sensor) {
        World world = sensor.getWorld();
        return world == null ? 0 : world.provider.dimensionId;
    }

    @ScriptCallable(
        name = "getDimensionName",
        description = "Get the dimension name.",
        returnTypes = { ReturnType.STRING })
    public String getDimensionName(IEnvironmentEnvironment sensor) {
        World world = sensor.getWorld();
        return world == null ? "" : world.provider.getDimensionName();
    }

    @ScriptCallable(
        name = "isDimension",
        description = "Whether the dimension id or name matches.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isDimension(IEnvironmentEnvironment sensor,
        @Arg(name = "dimension", description = "Dimension id or name.") String dimension) {
        if (dimension == null) {
            return false;
        }
        return dimension.equals(Integer.toString(getDimension(sensor)))
            || dimension.equalsIgnoreCase(getDimensionName(sensor));
    }

    @ScriptCallable(
        name = "getMoonId",
        description = "Get the moon phase id, 0-7.",
        returnTypes = { ReturnType.NUMBER })
    public int getMoonId(IEnvironmentEnvironment sensor) {
        World world = sensor.getWorld();
        return world == null ? 0 : world.provider.getMoonPhase(world.getWorldTime());
    }

    @ScriptCallable(name = "getMoonName", description = "Get the moon phase name.", returnTypes = { ReturnType.STRING })
    public String getMoonName(IEnvironmentEnvironment sensor) {
        return MOON_NAMES[MathHelper.clamp_int(getMoonId(sensor), 0, MOON_NAMES.length - 1)];
    }

    @ScriptCallable(
        name = "isMoon",
        description = "Whether the current moon phase matches the id.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isMoon(IEnvironmentEnvironment sensor,
        @Arg(name = "phase", description = "Moon phase id, 0-7.") int phase) {
        return getMoonId(sensor) == phase;
    }

    @ScriptCallable(
        name = "isSlimeChunk",
        description = "Whether the sensor is in a slime chunk.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isSlimeChunk(IEnvironmentEnvironment sensor) {
        World world = sensor.getWorld();
        Vec3 location = sensor.getLocation();
        if (world == null) {
            return false;
        }
        int x = MathHelper.floor_double(location.xCoord) >> 4;
        int z = MathHelper.floor_double(location.zCoord) >> 4;
        long seed = world.getSeed() + (long) (x * x * 0x4c1906)
            + (long) (x * 0x5ac0db)
            + (long) (z * z * 0x4307a7L)
            + (long) (z * 0x5f24f) ^ 0x3ad8025fL;
        return new Random(seed).nextInt(10) == 0;
    }

    @ScriptCallable(
        name = "canSleepHere",
        description = "Whether it is currently night at the sensor.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean canSleepHere(IEnvironmentEnvironment sensor) {
        World world = sensor.getWorld();
        return world != null && !world.isDaytime();
    }

    @ScriptCallable(
        name = "canSleepPlayer",
        description = "Whether the named player is in this dimension and it is night.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean canSleepPlayer(IEnvironmentEnvironment sensor,
        @Arg(name = "name", description = "Player username.") String name) {
        World world = sensor.getWorld();
        if (world == null) {
            return false;
        }
        EntityPlayer player = world.getPlayerEntityByName(name);
        return player != null && player.dimension == world.provider.dimensionId && !world.isDaytime();
    }

    @ScriptCallable(
        name = "getMoonPhases",
        description = "List all moon phase names.",
        returnTypes = { ReturnType.TABLE })
    public List<String> getMoonPhases(IEnvironmentEnvironment sensor) {
        List<String> phases = new ArrayList<>();
        for (String name : MOON_NAMES) {
            phases.add(name);
        }
        return phases;
    }

    private static BiomeGenBase biome(IEnvironmentEnvironment sensor) {
        World world = sensor.getWorld();
        Vec3 location = sensor.getLocation();
        if (world == null) {
            return null;
        }
        return world
            .getBiomeGenForCoords(MathHelper.floor_double(location.xCoord), MathHelper.floor_double(location.zCoord));
    }
}
