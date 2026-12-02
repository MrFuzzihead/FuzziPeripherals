package com.mrfuzzihead.fuzziperipherals.content.sensor;

import net.minecraft.util.Vec3;
import net.minecraft.world.World;

/**
 * What the sensor adapter needs from a block-mounted or turtle-mounted sensor. Keeping this separate lets the turtle
 * upgrade reuse the exact same adapter without a second method surface.
 */
public interface ISensorEnvironment {

    World getWorld();

    /** Sensor location; for a block this is the block's coordinates, for a turtle the turtle's position. */
    Vec3 getLocation();

    /** Effective range after config/storm clamping. */
    int getSensorRange();

    /** Set the stored range. Returns false when the value was clamped to the same range. */
    boolean setSensorRange(int range);

    boolean isTurtle();
}
