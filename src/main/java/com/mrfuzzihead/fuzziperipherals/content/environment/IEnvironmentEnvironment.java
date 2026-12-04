package com.mrfuzzihead.fuzziperipherals.content.environment;

import net.minecraft.util.Vec3;
import net.minecraft.world.World;

/**
 * What the environment adapter needs from a placed or turtle-mounted sensor.
 */
public interface IEnvironmentEnvironment {

    World getWorld();

    Vec3 getLocation();

    boolean isTurtle();
}
