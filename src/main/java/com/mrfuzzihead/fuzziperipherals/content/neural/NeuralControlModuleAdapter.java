package com.mrfuzzihead.fuzziperipherals.content.neural;

import java.util.Map;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ArgType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.MultipleReturn;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Optionals;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import dan200.computercraft.api.lua.LuaException;

/**
 * Fixed-method adapter for the neural control neural module's player and mob host actions. All action methods validate
 * arguments strictly and are routed to the server thread through the normal adapter async path.
 */
@Asynchronous
@PeripheralTypeId("neural_control")
@FeatureGroup("fuzziperipherals-neural")
public final class NeuralControlModuleAdapter implements IPeripheralAdapter {

    public static final String SOURCE_ID = "fuzziperipherals_neural_control";

    @Override
    public Class<?> getTargetClass() {
        return NeuralControlModuleTarget.class;
    }

    @Override
    public String getSourceId() {
        return SOURCE_ID;
    }

    @ScriptCallable(
        name = "look",
        description = "Rotate the authorized host's view yaw and pitch, synchronized to a player client when connected.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean look(NeuralControlModuleTarget target,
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
    public boolean launch(NeuralControlModuleTarget target,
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
        description = "Swing the authorized host's arm/item. When controlSwingAttackEnabled is true (default), attacks a valid living entity in the look direction within reach (players and mob hosts; block digging uses dig); when false, animation only.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean swing(NeuralControlModuleTarget target) throws LuaException {
        return target.swing();
    }

    @ScriptCallable(
        name = "use",
        description = "Use the authorized host's held item for a bounded duration. Player hosts use real item/block/entity interaction when controlUseWorldInteractionEnabled is true (default; including bow charge/release and food/potion completion, with durations covering the item maximum finishing immediately) and animation only when false. Mob hosts use explicit item capability handlers (food consumption and bow release) when controlMobUseEnabled is true (default); unsupported mob items reject clearly. Returns false when the hand is empty.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean use(NeuralControlModuleTarget target,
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
    public boolean dig(NeuralControlModuleTarget target,
        @Arg(
            name = "duration",
            description = "Maximum dig duration in integer ticks within controlDigMaxDuration.") int duration)
        throws LuaException {
        return target.dig(duration);
    }

    @ScriptCallable(
        name = "stopDigging",
        description = "Stop and clear any active neural control dig state for the authorized host without mutating the world.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean stopDigging(NeuralControlModuleTarget target) throws LuaException {
        return target.stopDigging();
    }

    @ScriptCallable(
        name = "walk",
        description = "Apply a bounded horizontal velocity nudge to the authorized host; y must be zero.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean walk(NeuralControlModuleTarget target,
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
    public boolean disableAI(NeuralControlModuleTarget target) throws LuaException {
        return target.disableAI();
    }

    @ScriptCallable(
        name = "enableAI",
        description = "Restore the transient AI task and look helper suspension applied by disableAI.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean enableAI(NeuralControlModuleTarget target) throws LuaException {
        return target.enableAI();
    }

    @ScriptCallable(
        name = "isWalking",
        description = "Read-only navigation check: true only for an EntityLiving host with an active path; false for other hosts. Consumes no action budget.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isWalking(NeuralControlModuleTarget target) throws LuaException {
        return target.isWalking();
    }

    @ScriptCallable(
        name = "teleport",
        description = "Config-gated relative teleport by bounded offsets after destination load, world-height and protection checks.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean teleport(NeuralControlModuleTarget target,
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
    public boolean explode(NeuralControlModuleTarget target) throws LuaException {
        return target.explode();
    }

    @ScriptCallable(
        name = "shoot",
        description = "Config-gated host-specific projectile shot. Skeleton and witch hosts take shoot(potency); blaze hosts take shoot(yaw, pitch) and not potency.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean shoot(NeuralControlModuleTarget target,
        @Optionals @Arg(
            name = "potencyOrYaw",
            description = "Potency for skeleton/witch (0.1 to controlShootMaxPotency), or yaw in degrees for blaze.",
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
    public boolean propel(NeuralControlModuleTarget target,
        @Arg(
            name = "velocity",
            description = "Propulsion value bounded by the configured propel maximum.") double velocity)
        throws LuaException {
        return target.propel(velocity);
    }

    @ScriptCallable(
        name = "setTarget",
        description = "Config-gated EntityLiving target selection. Fixed signature setTarget(playerName) or setTarget(x, y, z): coordinates are relative offsets from the host bounded by controlTargetRange, selecting the nearest valid EntityLivingBase in the same world within range with line of sight.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean setTarget(NeuralControlModuleTarget target, @Arg(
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
        description = "Config-gated EntityLivingBase attack/revenge target selection. Fixed signature setAttackTarget(playerName) or setAttackTarget(x, y, z): coordinates are relative offsets from the host bounded by controlTargetRange, selecting the nearest valid EntityLivingBase in the same world within range with line of sight.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean setAttackTarget(NeuralControlModuleTarget target, @Arg(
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
        description = "Config-gated EntityLiving navigation target by relative offsets bounded by controlTargetRange; computes a navigator path, rejects null or empty paths, and checks destination protection.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean setMovementTarget(NeuralControlModuleTarget target,
        @Arg(name = "x", description = "Relative X offset bounded by controlTargetRange.") double x,
        @Arg(name = "y", description = "Relative Y offset bounded by controlTargetRange.") double y,
        @Arg(name = "z", description = "Relative Z offset bounded by controlTargetRange.") double z)
        throws LuaException {
        return target.setMovementTarget(x, y, z);
    }

    @ScriptCallable(
        name = "setTurnAngle",
        description = "Config-gated normalized body and head turn angle for an EntityLivingBase host, synced to a player client when connected.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean setTurnAngle(NeuralControlModuleTarget target,
        @Arg(name = "yaw", description = "Turn yaw in degrees; normalized to [-180, 180).") double yaw)
        throws LuaException {
        return target.setTurnAngle(yaw);
    }

    @ScriptCallable(
        name = "toggleJumping",
        description = "Config-gated transient jump-state toggle for an EntityLivingBase host; restored on enableAI and invalidation.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean toggleJumping(NeuralControlModuleTarget target) throws LuaException {
        return target.toggleJumping();
    }

    // K5b read-only host queries (ungated, budget-free).
    @MultipleReturn
    @ScriptCallable(
        name = "getHealth",
        description = "Read-only host health: returns current health and maximum health; returns 0, 0 for a non-EntityLivingBase host. Consumes no action budget.",
        returnTypes = { ReturnType.NUMBER, ReturnType.NUMBER })
    public double[] getHealth(NeuralControlModuleTarget target) throws LuaException {
        return target.getHealth();
    }

    @MultipleReturn
    @ScriptCallable(
        name = "getPosition",
        description = "Read-only host world position (x, y, z). Consumes no action budget.",
        returnTypes = { ReturnType.NUMBER, ReturnType.NUMBER, ReturnType.NUMBER })
    public double[] getPosition(NeuralControlModuleTarget target) throws LuaException {
        return target.getPosition();
    }

    @MultipleReturn
    @ScriptCallable(
        name = "getLook",
        description = "Read-only host view rotation (yaw, pitch) in degrees. Consumes no action budget.",
        returnTypes = { ReturnType.NUMBER, ReturnType.NUMBER })
    public double[] getLook(NeuralControlModuleTarget target) throws LuaException {
        return target.getLook();
    }

    @MultipleReturn
    @ScriptCallable(
        name = "getVelocity",
        description = "Read-only host motion velocity (motionX, motionY, motionZ). Consumes no action budget.",
        returnTypes = { ReturnType.NUMBER, ReturnType.NUMBER, ReturnType.NUMBER })
    public double[] getVelocity(NeuralControlModuleTarget target) throws LuaException {
        return target.getVelocity();
    }

    @ScriptCallable(
        name = "getAttackTarget",
        description = "Read-only current attack target entity id, or nil when none is targeted. Consumes no action budget.",
        returnTypes = { ReturnType.NUMBER })
    public Integer getAttackTarget(NeuralControlModuleTarget target) throws LuaException {
        return target.getAttackTarget();
    }

    @ScriptCallable(
        name = "getEquipment",
        description = "Read-only equipment query. slot is held, head, chest, legs, or feet; returns a table with id, meta, count and optional name, or nil when empty/unsupported. Consumes no action budget.",
        returnTypes = { ReturnType.TABLE })
    public Map<String, Object> getEquipment(NeuralControlModuleTarget target,
        @Arg(name = "slot", description = "Equipment slot: held, head, chest, legs, or feet.") String slot)
        throws LuaException {
        return target.getEquipment(slot);
    }

    @ScriptCallable(
        name = "getVehicle",
        description = "Read-only ridden entity id, or nil when not riding. Consumes no action budget.",
        returnTypes = { ReturnType.NUMBER })
    public Integer getVehicle(NeuralControlModuleTarget target) throws LuaException {
        return target.getVehicle();
    }

    @ScriptCallable(
        name = "isOnGround",
        description = "Read-only on-ground state. Consumes no action budget.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isOnGround(NeuralControlModuleTarget target) throws LuaException {
        return target.isOnGround();
    }

    @ScriptCallable(
        name = "isInWater",
        description = "Read-only in-water state. Consumes no action budget.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isInWater(NeuralControlModuleTarget target) throws LuaException {
        return target.isInWater();
    }

    @ScriptCallable(
        name = "isBurning",
        description = "Read-only burning state. Consumes no action budget.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isBurning(NeuralControlModuleTarget target) throws LuaException {
        return target.isBurning();
    }

    @ScriptCallable(
        name = "isAlive",
        description = "Read-only alive state (true when the host is not dead). Consumes no action budget.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isAlive(NeuralControlModuleTarget target) throws LuaException {
        return target.isAlive();
    }

    @ScriptCallable(
        name = "isAIEnabled",
        description = "Read-only host AI enabled state; false for non-EntityLiving hosts and while module disableAI is active. Consumes no action budget.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isAIEnabled(NeuralControlModuleTarget target) throws LuaException {
        return target.isAIEnabled();
    }

    // K5b movement and steering actions.
    @ScriptCallable(
        name = "stop",
        description = "Opt-out config-gated movement stop: clears navigator path, movement target, follow/guard state and zeroes horizontal motion.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean stop(NeuralControlModuleTarget target) throws LuaException {
        return target.stop();
    }

    @ScriptCallable(
        name = "jump",
        description = "Opt-out config-gated one-shot jump impulse when the EntityLivingBase host is on ground or in water.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean jump(NeuralControlModuleTarget target) throws LuaException {
        return target.jump();
    }

    @ScriptCallable(
        name = "lookAt",
        description = "Opt-out config-gated look toward an absolute world point (x, y, z), bounded by controlLookMaxPitch and synced to a player client when connected.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean lookAt(NeuralControlModuleTarget target,
        @Arg(name = "x", description = "Absolute target X coordinate.") double x,
        @Arg(name = "y", description = "Absolute target Y coordinate.") double y,
        @Arg(name = "z", description = "Absolute target Z coordinate.") double z) throws LuaException {
        return target.lookAt(x, y, z);
    }

    @ScriptCallable(
        name = "follow",
        description = "Opt-out config-gated follow for an EntityLiving host: target is a player name string or numeric entity id; optional distance defaults to 2.0 within [0.5, controlFollowMaxDistance]. Runtime override cleared by stop/enableAI/invalidation.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean follow(NeuralControlModuleTarget target,
        @Arg(
            name = "target",
            type = ArgType.OBJECT,
            description = "Player name string or numeric entity id to follow.") Object targetSpec,
        @Optionals @Arg(
            name = "distance",
            description = "Optional follow distance in blocks, default 2.0.",
            isNullable = true) Double distance)
        throws LuaException {
        return target.followFlexible(targetSpec, distance);
    }

    @ScriptCallable(
        name = "guard",
        description = "Opt-out config-gated guard for an EntityLiving host: guard(radius) anchors at the current position; guard(x, y, z, radius) uses host-relative offsets bounded by controlTargetRange. Radius is in [1, controlGuardMaxRadius]. Runtime override cleared by stop/enableAI/invalidation.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean guard(NeuralControlModuleTarget target, @Arg(
        name = "xOrRadius",
        description = "Radius for guard(radius), or relative X offset for guard(x, y, z, radius).") double xOrRadius,
        @Optionals @Arg(
            name = "y",
            description = "Relative Y offset when using the four-argument form.",
            isNullable = true) Double y,
        @Optionals @Arg(
            name = "z",
            description = "Relative Z offset when using the four-argument form.",
            isNullable = true) Double z,
        @Optionals @Arg(
            name = "radius",
            description = "Guard radius when using the four-argument form.",
            isNullable = true) Double radius)
        throws LuaException {
        return target.guardFlexible(Double.valueOf(xOrRadius), y, z, radius);
    }

    @ScriptCallable(
        name = "sneak",
        description = "Opt-out config-gated transient sneaking override for an EntityLivingBase host; restored on enableAI/invalidation.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean sneak(NeuralControlModuleTarget target,
        @Arg(name = "sneaking", description = "True to sneak, false to stand.") boolean sneaking) throws LuaException {
        return target.sneak(sneaking);
    }

    @ScriptCallable(
        name = "sprint",
        description = "Opt-out config-gated transient sprinting override for an EntityLivingBase host; restored on enableAI/invalidation.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean sprint(NeuralControlModuleTarget target,
        @Arg(name = "sprinting", description = "True to sprint, false to stop sprinting.") boolean sprinting)
        throws LuaException {
        return target.sprint(sprinting);
    }

    @ScriptCallable(
        name = "mount",
        description = "Opt-out config-gated mount of a loaded entity by id within controlTargetRange; rejects self, dead/other-world, occupied, or out-of-range targets.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean mount(NeuralControlModuleTarget target,
        @Arg(name = "entityId", description = "Numeric entity id of the vehicle/entity to ride.") int entityId)
        throws LuaException {
        return target.mount(entityId);
    }

    @ScriptCallable(
        name = "dismount",
        description = "Opt-out config-gated dismount from the current vehicle; returns false when not riding.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean dismount(NeuralControlModuleTarget target) throws LuaException {
        return target.dismount();
    }

    // K5b combat, entity and vitals actions.
    @ScriptCallable(
        name = "attack",
        description = "Opt-out config-gated direct melee attack on a player name string or numeric entity id within swing reach, using the same owner/tamed/PvP protections as swing.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean attack(NeuralControlModuleTarget target,
        @Arg(
            name = "target",
            type = ArgType.OBJECT,
            description = "Player name string or numeric entity id to attack.") Object targetSpec)
        throws LuaException {
        return target.attack(targetSpec);
    }

    @ScriptCallable(
        name = "ignite",
        description = "Opt-out config-gated self-ignition for 1-60 seconds.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean ignite(NeuralControlModuleTarget target,
        @Arg(name = "seconds", description = "Ignition duration in seconds from 1 to 60.") int seconds)
        throws LuaException {
        return target.ignite(seconds);
    }

    @ScriptCallable(
        name = "extinguish",
        description = "Opt-out config-gated fire extinguish on the host.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean extinguish(NeuralControlModuleTarget target) throws LuaException {
        return target.extinguish();
    }

    @ScriptCallable(
        name = "damage",
        description = "Opt-out config-gated self-only damage in (0, controlVitalsMaxAmount]; lethal damage follows normal host death/drop lifecycle.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean damage(NeuralControlModuleTarget target,
        @Arg(name = "amount", description = "Damage amount from above 0 up to controlVitalsMaxAmount.") double amount)
        throws LuaException {
        return target.damage(amount);
    }

    @ScriptCallable(
        name = "heal",
        description = "Opt-out config-gated self-only heal in (0, controlVitalsMaxAmount], clamped to maximum health.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean heal(NeuralControlModuleTarget target,
        @Arg(name = "amount", description = "Heal amount from above 0 up to controlVitalsMaxAmount.") double amount)
        throws LuaException {
        return target.heal(amount);
    }

    // K5b capability actions (committed vanilla state changes).
    @ScriptCallable(
        name = "sit",
        description = "Opt-out config-gated sitting state for a tamed EntityTameable host (wolf/ocelot); persisted vanilla state.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean sit(NeuralControlModuleTarget target,
        @Arg(name = "sitting", description = "True to sit, false to stand.") boolean sitting) throws LuaException {
        return target.sit(sitting);
    }

    @ScriptCallable(
        name = "love",
        description = "Opt-out config-gated breeding love mode for an EntityAnimal host; persisted vanilla state.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean love(NeuralControlModuleTarget target) throws LuaException {
        return target.love();
    }

    @ScriptCallable(
        name = "endLove",
        description = "Opt-out config-gated clear breeding love mode for an EntityAnimal host.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean endLove(NeuralControlModuleTarget target) throws LuaException {
        return target.endLove();
    }

    @ScriptCallable(
        name = "setBaby",
        description = "Opt-out config-gated child/adult state for an EntityAgeable host; persisted vanilla state.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean setBaby(NeuralControlModuleTarget target,
        @Arg(name = "baby", description = "True to make a child, false to make an adult.") boolean baby)
        throws LuaException {
        return target.setBaby(baby);
    }

    @ScriptCallable(
        name = "grow",
        description = "Opt-out config-gated grow an EntityAgeable host to adult.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean grow(NeuralControlModuleTarget target) throws LuaException {
        return target.grow();
    }

    @ScriptCallable(
        name = "shear",
        description = "Opt-out config-gated shear an unsheared adult EntitySheep host, setting sheared state and dropping wool; returns false if already sheared or a child.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean shear(NeuralControlModuleTarget target) throws LuaException {
        return target.shear();
    }

    @ScriptCallable(
        name = "setAngry",
        description = "Opt-out config-gated angry state for an EntityWolf or EntityPigZombie host; persisted vanilla state.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean setAngry(NeuralControlModuleTarget target,
        @Arg(name = "angry", description = "True to become angry, false to calm down.") boolean angry)
        throws LuaException {
        return target.setAngry(angry);
    }

    @ScriptCallable(
        name = "setPowered",
        description = "Opt-out config-gated powered state for an EntityCreeper host; persisted vanilla state.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean setPowered(NeuralControlModuleTarget target,
        @Arg(name = "powered", description = "True to power the creeper, false to unpower it.") boolean powered)
        throws LuaException {
        return target.setPowered(powered);
    }

    @ScriptCallable(
        name = "setPersistent",
        description = "Opt-out config-gated despawn persistence state for an EntityLiving host (player hosts are a no-op true); persisted vanilla state.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean setPersistent(NeuralControlModuleTarget target,
        @Arg(
            name = "persistent",
            description = "True to prevent natural despawning, false to allow it.") boolean persistent)
        throws LuaException {
        return target.setPersistent(persistent);
    }
}
