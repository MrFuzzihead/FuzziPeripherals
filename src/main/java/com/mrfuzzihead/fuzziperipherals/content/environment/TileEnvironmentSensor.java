package com.mrfuzzihead.fuzziperipherals.content.environment;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

/**
 * A placed environment sensor. All data is read from the world on demand.
 */
public class TileEnvironmentSensor extends TileEntity implements IEnvironmentEnvironment {

    @Override
    public World getWorld() {
        return worldObj;
    }

    @Override
    public Vec3 getLocation() {
        return Vec3.createVectorHelper(xCoord, yCoord, zCoord);
    }

    @Override
    public boolean isTurtle() {
        return false;
    }
}
