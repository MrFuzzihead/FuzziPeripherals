package com.mrfuzzihead.fuzziperipherals.content.environment;

import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import dan200.computercraft.api.turtle.ITurtleAccess;

/**
 * The environment sensor mounted on a turtle.
 */
public final class EnvironmentTurtleEnvironment implements IEnvironmentEnvironment {

    private final ITurtleAccess turtle;

    public EnvironmentTurtleEnvironment(ITurtleAccess turtle) {
        this.turtle = turtle;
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
    public boolean isTurtle() {
        return true;
    }
}
