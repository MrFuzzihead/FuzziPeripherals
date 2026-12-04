package com.mrfuzzihead.fuzziperipherals.content.sensor;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.Config;

/**
 * The placed sensor's environment. The adapter does the scanning; this tile only holds identity, position and range.
 */
public class TileSensor extends TileEntity implements ISensorEnvironment {

    private static final String NBT_RANGE = "fuzziperipherals:sensor_range";

    private int range = Config.sensorRange;
    private boolean triggered;

    @Override
    public void updateEntity() {
        super.updateEntity();
        if (worldObj == null || worldObj.isRemote) {
            return;
        }
        SensorEvents.tick(this);
        if (Config.sensorRedstone) {
            boolean next = SensorEvents.hasLivingEntity(this, false);
            if (next != triggered) {
                triggered = next;
                worldObj.notifyBlocksOfNeighborChange(xCoord, yCoord, zCoord, getBlockType());
            }
        }
    }

    public boolean isTriggered() {
        return triggered;
    }

    @Override
    public World getWorld() {
        return worldObj;
    }

    @Override
    public Vec3 getLocation() {
        return Vec3.createVectorHelper(xCoord, yCoord, zCoord);
    }

    @Override
    public int getSensorRange() {
        if (worldObj != null && worldObj.isRaining() && worldObj.isThundering()) {
            return Math.max(1, Config.sensorStormRange);
        }
        return Math.max(1, range);
    }

    @Override
    public boolean setSensorRange(int range) {
        int clamped = MathHelper.clamp_int(range, 1, maxRange());
        if (clamped == this.range) {
            return false;
        }
        this.range = clamped;
        markDirty();
        return true;
    }

    private static int maxRange() {
        return Math.max(1, Math.max(Config.sensorRange, Config.sensorStormRange));
    }

    @Override
    public boolean isTurtle() {
        return false;
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        super.readFromNBT(compound);
        if (compound.hasKey(NBT_RANGE)) {
            range = MathHelper.clamp_int(compound.getInteger(NBT_RANGE), 1, maxRange());
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound compound) {
        super.writeToNBT(compound);
        compound.setInteger(NBT_RANGE, range);
    }
}
