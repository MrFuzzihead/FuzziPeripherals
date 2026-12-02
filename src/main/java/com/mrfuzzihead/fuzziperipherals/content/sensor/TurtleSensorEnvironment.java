package com.mrfuzzihead.fuzziperipherals.content.sensor;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.Config;

import dan200.computercraft.api.turtle.ITurtleAccess;
import dan200.computercraft.api.turtle.TurtleSide;

/**
 * A sensor mounted on a turtle. The turtle's position is the sensor origin and its range lives in the upgrade NBT.
 */
public final class TurtleSensorEnvironment implements ISensorEnvironment {

    private static final String NBT_RANGE = "fuzziperipherals:sensor_range";

    private final ITurtleAccess turtle;
    private final TurtleSide side;

    public TurtleSensorEnvironment(ITurtleAccess turtle, TurtleSide side) {
        this.turtle = turtle;
        this.side = side;
    }

    @Override
    public World getWorld() {
        return turtle.getWorld();
    }

    @Override
    public Vec3 getLocation() {
        ChunkCoordinates position = turtle.getPosition();
        return Vec3.createVectorHelper(position.posX, position.posY, position.posZ);
    }

    @Override
    public int getSensorRange() {
        World world = turtle.getWorld();
        if (world != null && world.isRaining() && world.isThundering()) {
            return Math.max(1, Config.sensorStormRange);
        }
        NBTTagCompound data = turtle.getUpgradeNBTData(side);
        int stored = data != null && data.hasKey(NBT_RANGE) ? data.getInteger(NBT_RANGE) : Config.sensorRange;
        return MathHelper.clamp_int(stored, 1, maxRange());
    }

    @Override
    public boolean setSensorRange(int range) {
        int clamped = MathHelper.clamp_int(range, 1, maxRange());
        NBTTagCompound data = turtle.getUpgradeNBTData(side);
        if (data == null) {
            return false;
        }
        int stored = data.hasKey(NBT_RANGE) ? data.getInteger(NBT_RANGE) : Config.sensorRange;
        if (stored == clamped) {
            return false;
        }
        data.setInteger(NBT_RANGE, clamped);
        turtle.updateUpgradeNBTData(side);
        return true;
    }

    @Override
    public boolean isTurtle() {
        return true;
    }

    private static int maxRange() {
        return Math.max(1, Math.max(Config.sensorRange, Config.sensorStormRange));
    }
}
