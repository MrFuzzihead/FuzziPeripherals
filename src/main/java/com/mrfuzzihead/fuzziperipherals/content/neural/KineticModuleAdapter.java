package com.mrfuzzihead.fuzziperipherals.content.neural;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import dan200.computercraft.api.lua.LuaException;

/**
 * Fixed-method adapter for the kinetic neural module's player-host safe actions. All action methods validate arguments
 * strictly and are routed to the server thread through the normal adapter async path.
 */
@Asynchronous
@PeripheralTypeId("kinetic")
@FeatureGroup("fuzziperipherals-neural")
public final class KineticModuleAdapter implements IPeripheralAdapter {

    public static final String SOURCE_ID = "fuzziperipherals_neural_kinetic";

    @Override
    public Class<?> getTargetClass() {
        return KineticModuleTarget.class;
    }

    @Override
    public String getSourceId() {
        return SOURCE_ID;
    }

    @ScriptCallable(
        name = "look",
        description = "Rotate the authorized wearer's view yaw and pitch, synchronized to the client when connected.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean look(KineticModuleTarget target,
        @Arg(name = "yaw", description = "View yaw in degrees; normalized to [-180, 180).") double yaw,
        @Arg(
            name = "pitch",
            description = "View pitch in degrees within the configured look pitch limit.") double pitch)
        throws LuaException {
        return target.look(yaw, pitch);
    }

    @ScriptCallable(
        name = "launch",
        description = "Apply a bounded directional velocity impulse to the authorized wearer with reduced vertical scale.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean launch(KineticModuleTarget target,
        @Arg(name = "yaw", description = "Launch yaw in degrees; normalized to [-180, 180).") double yaw,
        @Arg(
            name = "pitch",
            description = "Launch pitch in degrees within the configured look pitch limit.") double pitch,
        @Arg(
            name = "power",
            description = "Launch power from 0 up to the configured maximum launch power.") double power)
        throws LuaException {
        return target.launch(yaw, pitch, power);
    }

    @ScriptCallable(
        name = "swing",
        description = "Play the authorized wearer's arm/item swing animation without attacking or digging.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean swing(KineticModuleTarget target) throws LuaException {
        return target.swing();
    }

    @ScriptCallable(
        name = "use",
        description = "Start bounded item use for the authorized wearer's held item; returns false when the hand is empty.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean use(KineticModuleTarget target,
        @Arg(
            name = "duration",
            description = "Use duration in integer ticks within the configured maximum.") int duration)
        throws LuaException {
        return target.use(duration);
    }

    @ScriptCallable(
        name = "walk",
        description = "Apply a bounded horizontal velocity nudge to the authorized wearer; y must be zero.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean walk(KineticModuleTarget target,
        @Arg(name = "x", description = "Horizontal X component within the configured walk range.") double x,
        @Arg(
            name = "y",
            description = "Vertical component; must be 0 in K1 (use launch for vertical movement).") double y,
        @Arg(name = "z", description = "Horizontal Z component within the configured walk range.") double z,
        @Arg(name = "speed", description = "Horizontal speed from 0.1 up to the configured walk maximum.") double speed)
        throws LuaException {
        return target.walk(x, y, z, speed);
    }
}
