package com.mrfuzzihead.fuzziperipherals.content.neural;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ArgType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Optionals;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import dan200.computercraft.api.lua.LuaException;

/**
 * Fixed-method adapter for the kinetic neural module's player and mob host actions. All action methods validate
 * arguments strictly and are routed to the server thread through the normal adapter async path.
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
        description = "Rotate the authorized host's view yaw and pitch, synchronized to a player client when connected.",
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
        description = "Apply a bounded directional velocity impulse to the authorized host with reduced vertical scale.",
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
        description = "Swing the authorized host's arm/item. When kineticSwingAttackEnabled is true (default), attacks a valid living entity in the look direction within reach (players and mob hosts; block digging uses dig); when false, animation only.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean swing(KineticModuleTarget target) throws LuaException {
        return target.swing();
    }

    @ScriptCallable(
        name = "use",
        description = "Use the authorized host's held item for a bounded duration. Player hosts use real item/block/entity interaction when kineticUseWorldInteractionEnabled is true (default; including bow charge/release and food/potion completion, with durations covering the item maximum finishing immediately) and animation only when false. Mob hosts use explicit item capability handlers (food consumption and bow release) when kineticMobUseEnabled is true (default); unsupported mob items reject clearly. Returns false when the hand is empty.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean use(KineticModuleTarget target,
        @Arg(
            name = "duration",
            description = "Use duration in integer ticks within the configured maximum.") int duration)
        throws LuaException {
        return target.use(duration);
    }

    @ScriptCallable(
        name = "dig",
        description = "Config-gated server-side block digging toward the block under the host's look ray within block reach (EntityLivingBase host). Hardness-zero blocks break immediately; other blocks accumulate vanilla hardness/tool progress over the requested duration in ticks, broadcast host arm/item swing animation and vanilla block-break progress stages to tracking clients, apply tool durability and vanilla drops, and deny protected/adventure/no-edit blocks without world mutation. Active dig state is stopped on stopDigging, target change, host loss or invalidation; the final clear sends a -1 break-progress stage. swing remains entity-only.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean dig(KineticModuleTarget target,
        @Arg(
            name = "duration",
            description = "Maximum dig duration in integer ticks within kineticDigMaxDuration.") int duration)
        throws LuaException {
        return target.dig(duration);
    }

    @ScriptCallable(
        name = "stopDigging",
        description = "Stop and clear any active kinetic dig state for the authorized host without mutating the world.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean stopDigging(KineticModuleTarget target) throws LuaException {
        return target.stopDigging();
    }

    @ScriptCallable(
        name = "walk",
        description = "Apply a bounded horizontal velocity nudge to the authorized host; y must be zero.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean walk(KineticModuleTarget target,
        @Arg(name = "x", description = "Horizontal X component within the configured walk range.") double x,
        @Arg(name = "y", description = "Vertical component; must be 0 (use launch for vertical movement).") double y,
        @Arg(name = "z", description = "Horizontal Z component within the configured walk range.") double z,
        @Arg(name = "speed", description = "Horizontal speed from 0.1 up to the configured walk maximum.") double speed)
        throws LuaException {
        return target.walk(x, y, z, speed);
    }

    @ScriptCallable(
        name = "disableAI",
        description = "Transiently suspend an EntityLiving host's autonomous AI, navigation, targeting and look helper.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean disableAI(KineticModuleTarget target) throws LuaException {
        return target.disableAI();
    }

    @ScriptCallable(
        name = "enableAI",
        description = "Restore the transient AI task and look helper suspension applied by disableAI.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean enableAI(KineticModuleTarget target) throws LuaException {
        return target.enableAI();
    }

    @ScriptCallable(
        name = "isWalking",
        description = "Read-only navigation check: true only for an EntityLiving host with an active path; false for other hosts. Consumes no action budget.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isWalking(KineticModuleTarget target) throws LuaException {
        return target.isWalking();
    }

    @ScriptCallable(
        name = "teleport",
        description = "Config-gated relative teleport by bounded offsets after destination load, world-height and protection checks.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean teleport(KineticModuleTarget target,
        @Arg(name = "x", description = "Relative X offset bounded by the configured teleport range.") double x,
        @Arg(name = "y", description = "Relative Y offset bounded by the configured teleport range.") double y,
        @Arg(name = "z", description = "Relative Z offset bounded by the configured teleport range.") double z)
        throws LuaException {
        return target.teleport(x, y, z);
    }

    @ScriptCallable(
        name = "explode",
        description = "Config-gated creeper-host explosion using the host's powered state and mobGriefing rule after protection checks; drops the attached interface stack.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean explode(KineticModuleTarget target) throws LuaException {
        return target.explode();
    }

    @ScriptCallable(
        name = "shoot",
        description = "Config-gated host-specific projectile shot. Skeleton and witch hosts take shoot(potency); blaze hosts take shoot(yaw, pitch) and not potency.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean shoot(KineticModuleTarget target,
        @Optionals @Arg(
            name = "potencyOrYaw",
            description = "Potency for skeleton/witch (0.1 to kineticShootMaxPotency), or yaw in degrees for blaze.",
            isNullable = true) Double potencyOrYaw,
        @Optionals @Arg(
            name = "pitch",
            description = "Pitch in degrees for blaze only; omit for skeleton and witch potency shots.",
            isNullable = true) Double pitch)
        throws LuaException {
        return target.shootFlexible(potencyOrYaw, pitch);
    }

    @ScriptCallable(
        name = "propel",
        description = "Config-gated EntityMinecart propulsion along current facing; velocity is bounded and scaled by 0.1 internally.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean propel(KineticModuleTarget target,
        @Arg(
            name = "velocity",
            description = "Propulsion value bounded by the configured propel maximum.") double velocity)
        throws LuaException {
        return target.propel(velocity);
    }

    @ScriptCallable(
        name = "setTarget",
        description = "Config-gated EntityLiving target selection. Fixed signature setTarget(playerName) or setTarget(x, y, z): coordinates are relative offsets from the host bounded by kineticTargetRange, selecting the nearest valid EntityLivingBase in the same world within range with line of sight.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean setTarget(KineticModuleTarget target, @Arg(
        name = "playerNameOrX",
        type = ArgType.OBJECT,
        description = "Player name string, or relative X offset number when y and z are supplied.") Object playerNameOrX,
        @Optionals @Arg(
            name = "y",
            description = "Relative Y offset from the host for coordinate targeting.",
            isNullable = true) Double y,
        @Optionals @Arg(
            name = "z",
            description = "Relative Z offset from the host for coordinate targeting.",
            isNullable = true) Double z)
        throws LuaException {
        return target.setTargetFlexible(playerNameOrX, y, z);
    }

    @ScriptCallable(
        name = "setAttackTarget",
        description = "Config-gated EntityLivingBase attack/revenge target selection. Fixed signature setAttackTarget(playerName) or setAttackTarget(x, y, z): coordinates are relative offsets from the host bounded by kineticTargetRange, selecting the nearest valid EntityLivingBase in the same world within range with line of sight.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean setAttackTarget(KineticModuleTarget target, @Arg(
        name = "playerNameOrX",
        type = ArgType.OBJECT,
        description = "Player name string, or relative X offset number when y and z are supplied.") Object playerNameOrX,
        @Optionals @Arg(
            name = "y",
            description = "Relative Y offset from the host for coordinate targeting.",
            isNullable = true) Double y,
        @Optionals @Arg(
            name = "z",
            description = "Relative Z offset from the host for coordinate targeting.",
            isNullable = true) Double z)
        throws LuaException {
        return target.setAttackTargetFlexible(playerNameOrX, y, z);
    }

    @ScriptCallable(
        name = "setMovementTarget",
        description = "Config-gated EntityLiving navigation target by relative offsets bounded by kineticTargetRange; computes a navigator path, rejects null or empty paths, and checks destination protection.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean setMovementTarget(KineticModuleTarget target,
        @Arg(name = "x", description = "Relative X offset bounded by kineticTargetRange.") double x,
        @Arg(name = "y", description = "Relative Y offset bounded by kineticTargetRange.") double y,
        @Arg(name = "z", description = "Relative Z offset bounded by kineticTargetRange.") double z)
        throws LuaException {
        return target.setMovementTarget(x, y, z);
    }

    @ScriptCallable(
        name = "setTurnAngle",
        description = "Config-gated normalized body and head turn angle for an EntityLivingBase host, synced to a player client when connected.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean setTurnAngle(KineticModuleTarget target,
        @Arg(name = "yaw", description = "Turn yaw in degrees; normalized to [-180, 180).") double yaw)
        throws LuaException {
        return target.setTurnAngle(yaw);
    }

    @ScriptCallable(
        name = "toggleJumping",
        description = "Config-gated transient jump-state toggle for an EntityLivingBase host; restored on enableAI and invalidation.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean toggleJumping(KineticModuleTarget target) throws LuaException {
        return target.toggleJumping();
    }
}
