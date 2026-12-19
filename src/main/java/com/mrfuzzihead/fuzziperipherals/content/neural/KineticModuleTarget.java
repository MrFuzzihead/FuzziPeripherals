package com.mrfuzzihead.fuzziperipherals.content.neural;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.FuzziPeripherals;
import com.mrfuzzihead.fuzziperipherals.network.neural.NeuralKineticFeedbackMessage;
import com.mrfuzzihead.fuzziperipherals.network.neural.NeuralNetwork;

import dan200.computercraft.api.lua.LuaException;

/**
 * Player-host kinetic neural module target. Exposes bounded safe actions over a fixed adapter surface.
 *
 * <p>
 * Kinetic is authorized implicitly while the owner is actively wearing the matching neural interface with the module
 * enabled and allowed. Every action re-validates the live context, config gate and wearer identity before consuming
 * budget/cooldown, and all mutable state is cleared synchronously on invalidation. Host/wearer references are resolved
 * per action; only a transient wearer reference is retained for module-started item-use cleanup and is dropped on
 * invalidation.
 * </p>
 */
public final class KineticModuleTarget implements NeuralModuleLifecycle {

    interface WearerResolver {

        EntityPlayer resolve(int computerId);
    }

    interface TickSource {

        long currentTick(World world);
    }

    interface FeedbackSender {

        void send(EntityPlayerMP player, int action, int duration);
    }

    private static final long ACTION_WINDOW_TICKS = 20L;

    private static final WearerResolver DEFAULT_WEARER_RESOLVER = new WearerResolver() {

        @Override
        public EntityPlayer resolve(int computerId) {
            return NeuralHostManager.activeWornOwnerForComputer(computerId);
        }
    };

    private static final TickSource DEFAULT_TICK_SOURCE = new TickSource() {

        @Override
        public long currentTick(World world) {
            return world == null ? 0L : world.getTotalWorldTime();
        }
    };

    private static final FeedbackSender DEFAULT_FEEDBACK_SENDER = new FeedbackSender() {

        @Override
        public void send(EntityPlayerMP player, int action, int duration) {
            NeuralNetwork.sendKineticFeedback(player, action, duration);
        }
    };

    private static volatile WearerResolver wearerResolver = DEFAULT_WEARER_RESOLVER;
    private static volatile TickSource tickSource = DEFAULT_TICK_SOURCE;
    private static volatile FeedbackSender feedbackSender = DEFAULT_FEEDBACK_SENDER;

    static void setWearerResolverForTest(WearerResolver resolver) {
        wearerResolver = resolver == null ? DEFAULT_WEARER_RESOLVER : resolver;
    }

    static void setTickSourceForTest(TickSource source) {
        tickSource = source == null ? DEFAULT_TICK_SOURCE : source;
    }

    static void setFeedbackSenderForTest(FeedbackSender sender) {
        feedbackSender = sender == null ? DEFAULT_FEEDBACK_SENDER : sender;
    }

    static void resetTestSeams() {
        wearerResolver = DEFAULT_WEARER_RESOLVER;
        tickSource = DEFAULT_TICK_SOURCE;
        feedbackSender = DEFAULT_FEEDBACK_SENDER;
    }

    private final Deque<Long> actionTicks = new ArrayDeque<>();
    private NeuralModuleContext context;
    private long lastActionTick;
    private long lastObservedTick;
    private boolean hasLastAction;
    private boolean hasObservedTick;
    private boolean moduleStartedUse;
    private ItemStack startedUseStack;
    private EntityPlayer transientWearer;

    KineticModuleTarget(NeuralModuleContext context) {
        this.context = context;
    }

    @Override
    public synchronized void onActivate(NeuralModuleContext activationContext) {
        this.context = activationContext;
        clearRuntimeState();
    }

    @Override
    public synchronized void onInvalidate(NeuralModuleContext invalidationContext,
        NeuralModuleInvalidationReason reason) {
        try {
            stopModuleStartedUse(invalidationContext);
        } catch (RuntimeException e) {
            FuzziPeripherals.LOG.warn("Kinetic module item-use cleanup failed", e);
        }
        clearRuntimeState();
        context = null;
    }

    public synchronized boolean look(double yaw, double pitch) throws LuaException {
        requireFinite(yaw, "yaw");
        requireFinite(pitch, "pitch");
        validatePitch(pitch);
        double normalizedYaw = normalizeYaw(yaw);
        EntityPlayer wearer = resolveAuthorizedWearer();
        long now = currentTick();
        checkActionBudget(now);
        float yawF = (float) normalizedYaw;
        float pitchF = (float) pitch;
        wearer.rotationYaw = yawF;
        wearer.rotationPitch = pitchF;
        if (wearer instanceof EntityPlayerMP) {
            EntityPlayerMP playerMP = (EntityPlayerMP) wearer;
            if (playerMP.playerNetServerHandler != null) {
                try {
                    playerMP.playerNetServerHandler
                        .setPlayerLocation(playerMP.posX, playerMP.posY, playerMP.posZ, yawF, pitchF);
                } catch (RuntimeException e) {
                    FuzziPeripherals.LOG.warn("Kinetic look client rotation sync failed; fields were updated", e);
                }
            }
        }
        recordAction(now);
        return true;
    }

    public synchronized boolean launch(double yaw, double pitch, double power) throws LuaException {
        requireFinite(yaw, "yaw");
        requireFinite(pitch, "pitch");
        requireFinite(power, "power");
        validatePitch(pitch);
        if (power < 0.0D || power > Config.neuralKineticLaunchMaxPower) {
            throw new LuaException(
                "Kinetic launch power " + format(power)
                    + " is outside [0, "
                    + format(Config.neuralKineticLaunchMaxPower)
                    + "]");
        }
        double normalizedYaw = normalizeYaw(yaw);
        EntityPlayer wearer = resolveAuthorizedWearer();
        long now = currentTick();
        checkActionBudget(now);
        double yawRadians = Math.toRadians(normalizedYaw);
        double pitchRadians = Math.toRadians(pitch);
        double horizontal = Math.cos(pitchRadians);
        double directionX = -Math.sin(yawRadians) * horizontal;
        double directionY = -Math.sin(pitchRadians);
        double directionZ = Math.cos(yawRadians) * horizontal;
        double deltaX = directionX * power;
        double deltaY = directionY * power * 0.5D;
        double deltaZ = directionZ * power;
        wearer.motionX += deltaX;
        wearer.motionY += deltaY;
        wearer.motionZ += deltaZ;
        wearer.velocityChanged = true;
        if (deltaY > 0.0D) {
            wearer.fallDistance = 0.0F;
        }
        recordAction(now);
        return true;
    }

    public synchronized boolean swing() throws LuaException {
        EntityPlayer wearer = resolveAuthorizedWearer();
        long now = currentTick();
        checkActionBudget(now);
        wearer.swingItem();
        sendFeedback(wearer, NeuralKineticFeedbackMessage.ACTION_SWING, 0);
        recordAction(now);
        return true;
    }

    public synchronized boolean use(int duration) throws LuaException {
        if (duration < 1 || duration > Config.neuralKineticUseMaxDuration) {
            throw new LuaException(
                "Kinetic use duration " + duration + " is outside [1, " + Config.neuralKineticUseMaxDuration + "]");
        }
        EntityPlayer wearer = resolveAuthorizedWearer();
        ItemStack held = heldItem(wearer);
        if (held == null) {
            return false;
        }
        long now = currentTick();
        checkActionBudget(now);
        wearer.setItemInUse(held, duration);
        moduleStartedUse = true;
        startedUseStack = held.copy();
        transientWearer = wearer;
        sendFeedback(wearer, NeuralKineticFeedbackMessage.ACTION_USE, duration);
        recordAction(now);
        return true;
    }

    public synchronized boolean walk(double x, double y, double z, double speed) throws LuaException {
        requireFinite(x, "x");
        requireFinite(y, "y");
        requireFinite(z, "z");
        requireFinite(speed, "speed");
        if (y != 0.0D) {
            throw new LuaException("Kinetic walk is horizontal only: y must be 0; use launch for vertical movement");
        }
        double range = Config.neuralKineticWalkRange;
        if (Math.abs(x) > range || Math.abs(z) > range) {
            throw new LuaException(
                "Kinetic walk coordinates must be within [-" + format(range) + ", " + format(range) + "]");
        }
        double magnitude = Math.sqrt(x * x + z * z);
        if (!(magnitude > 0.0D)) {
            throw new LuaException("Kinetic walk direction must be nonzero");
        }
        if (magnitude > range) {
            throw new LuaException(
                "Kinetic walk vector magnitude " + format(magnitude) + " exceeds the maximum range " + format(range));
        }
        if (speed < 0.1D || speed > Config.neuralKineticWalkMaxSpeed) {
            throw new LuaException(
                "Kinetic walk speed " + format(speed)
                    + " is outside [0.1, "
                    + format(Config.neuralKineticWalkMaxSpeed)
                    + "]");
        }
        EntityPlayer wearer = resolveAuthorizedWearer();
        long now = currentTick();
        checkActionBudget(now);
        double directionX = x / magnitude;
        double directionZ = z / magnitude;
        wearer.motionX += directionX * speed;
        wearer.motionZ += directionZ * speed;
        wearer.velocityChanged = true;
        recordAction(now);
        return true;
    }

    private void validatePitch(double pitch) throws LuaException {
        int maxPitch = Config.neuralKineticLookMaxPitch;
        if (Math.abs(pitch) > maxPitch) {
            throw new LuaException(
                "Pitch " + format(pitch) + " exceeds the maximum allowed pitch " + maxPitch + " degrees");
        }
    }

    private EntityPlayer resolveAuthorizedWearer() throws LuaException {
        NeuralModuleContext current = context;
        if (current == null || !current.isActive()) {
            throw new LuaException("Kinetic module is no longer active");
        }
        if (!Config.neuralKineticEnabled) {
            throw new LuaException("Kinetic module is disabled in server configuration");
        }
        if (!NeuralModuleItems.matchesModule(current.getModuleStack(), KineticModuleDefinition.ID)) {
            throw new LuaException("Kinetic Augment module item is missing or invalid");
        }
        if (!(current.getHost() instanceof PlayerNeuralHost)) {
            throw new LuaException("Kinetic module requires a player neural host");
        }
        NeuralComputer computer = current.getComputer();
        if (computer == null || computer.getID() <= 0) {
            throw new LuaException("Kinetic module has no active neural computer");
        }
        String ownerId = current.getOwnerId();
        if (ownerId == null) {
            throw new LuaException("Kinetic module has no active owner identity");
        }
        EntityPlayer wearer = wearerResolver.resolve(computer.getID());
        if (wearer == null) {
            throw new LuaException("Kinetic module has no active authorized wearer");
        }
        if (wearer.isDead || wearer.worldObj == null) {
            throw new LuaException("Kinetic module wearer is not active");
        }
        World contextWorld = current.getWorld();
        if (contextWorld != null && wearer.worldObj != contextWorld) {
            throw new LuaException("Kinetic module wearer is not in the active neural host world");
        }
        if (wearer.getUniqueID() == null || !ownerId.equals(
            wearer.getUniqueID()
                .toString())) {
            throw new LuaException("Kinetic module wearer does not match the neural host owner");
        }
        return wearer;
    }

    private static ItemStack heldItem(EntityPlayer wearer) {
        ItemStack held = wearer.getHeldItem();
        if (held != null && held.stackSize > 0) {
            return held;
        }
        if (wearer.inventory != null) {
            ItemStack current = wearer.inventory.getCurrentItem();
            if (current != null && current.stackSize > 0) {
                return current;
            }
        }
        return null;
    }

    private long currentTick() {
        NeuralModuleContext current = context;
        World world = current == null ? null : current.getWorld();
        TickSource source = tickSource;
        return source == null ? DEFAULT_TICK_SOURCE.currentTick(world) : source.currentTick(world);
    }

    private void checkActionBudget(long now) throws LuaException {
        if (hasObservedTick && now < lastObservedTick) {
            actionTicks.clear();
            hasLastAction = false;
        }
        lastObservedTick = now;
        hasObservedTick = true;
        while (!actionTicks.isEmpty() && actionTicks.peekFirst()
            .longValue() <= now - ACTION_WINDOW_TICKS) {
            actionTicks.removeFirst();
        }
        int maxActions = Config.neuralKineticMaxActionsPerSecond;
        if (maxActions <= 0 || actionTicks.size() >= maxActions) {
            throw new LuaException("Kinetic action budget exceeded: at most " + maxActions + " actions per second");
        }
        int cooldown = Config.neuralKineticActionCooldownTicks;
        if (hasLastAction && cooldown > 0 && now - lastActionTick < cooldown) {
            throw new LuaException("Kinetic action cooldown active: wait " + cooldown + " ticks between actions");
        }
    }

    private void recordAction(long now) {
        actionTicks.addLast(Long.valueOf(now));
        lastActionTick = now;
        hasLastAction = true;
    }

    private void stopModuleStartedUse(NeuralModuleContext invalidationContext) {
        if (!moduleStartedUse) {
            return;
        }
        EntityPlayer wearer = null;
        if (invalidationContext != null && invalidationContext.getComputer() != null) {
            try {
                wearer = wearerResolver.resolve(
                    invalidationContext.getComputer()
                        .getID());
            } catch (RuntimeException ignored) {
                wearer = null;
            }
        }
        if (wearer == null) {
            wearer = transientWearer;
        }
        if (wearer == null) {
            return;
        }
        try {
            if (wearer.isUsingItem() && sameItem(activeItemInUse(wearer), startedUseStack)) {
                wearer.clearItemInUse();
                sendFeedback(wearer, NeuralKineticFeedbackMessage.ACTION_STOP_USE, 0);
            }
        } catch (RuntimeException e) {
            FuzziPeripherals.LOG.warn("Kinetic module could not stop module-started item use safely", e);
        }
    }

    private static void sendFeedback(EntityPlayer wearer, int action, int duration) {
        if (!(wearer instanceof EntityPlayerMP)) {
            return;
        }
        FeedbackSender sender = feedbackSender;
        if (sender == null) {
            return;
        }
        try {
            sender.send((EntityPlayerMP) wearer, action, duration);
        } catch (RuntimeException e) {
            FuzziPeripherals.LOG.warn("Kinetic client feedback could not be sent", e);
        }
    }

    private void clearRuntimeState() {
        actionTicks.clear();
        lastActionTick = 0L;
        lastObservedTick = 0L;
        hasLastAction = false;
        hasObservedTick = false;
        moduleStartedUse = false;
        startedUseStack = null;
        transientWearer = null;
    }

    /**
     * Reads the active item-use stack without relying on the client-only {@code EntityPlayer#getItemInUse()} accessor
     * that is stripped from dedicated-server classes. The method is still invoked reflectively when present so
     * existing unit-test seams remain intact; production servers fall back to the private backing field.
     */
    private static ItemStack activeItemInUse(EntityPlayer wearer) {
        try {
            Method method = EntityPlayer.class.getMethod("getItemInUse");
            Object result = method.invoke(wearer);
            return result instanceof ItemStack ? (ItemStack) result : null;
        } catch (NoSuchMethodException e) {
            return privateItemInUse(wearer);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    private static ItemStack privateItemInUse(EntityPlayer wearer) {
        for (String name : new String[] { "itemInUse", "field_71074_e" }) {
            try {
                Field field = EntityPlayer.class.getDeclaredField(name);
                field.setAccessible(true);
                Object result = field.get(wearer);
                return result instanceof ItemStack ? (ItemStack) result : null;
            } catch (NoSuchFieldException ignored) {
                // Try the next development/production field name.
            } catch (ReflectiveOperationException | RuntimeException e) {
                return null;
            }
        }
        return null;
    }

    private static boolean sameItem(ItemStack first, ItemStack second) {
        if (first == null || second == null) {
            return false;
        }
        if (first.getItem() == null || second.getItem() == null) {
            return first.getItem() == second.getItem();
        }
        if (first.getItem() != second.getItem() || first.getItemDamage() != second.getItemDamage()) {
            return false;
        }
        return ItemStack.areItemStackTagsEqual(first, second);
    }

    private static void requireFinite(double value, String name) throws LuaException {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            throw new LuaException("Kinetic " + name + " must be a finite number");
        }
    }

    static double normalizeYaw(double yaw) {
        double normalized = yaw % 360.0D;
        if (normalized >= 180.0D) {
            normalized -= 360.0D;
        } else if (normalized < -180.0D) {
            normalized += 360.0D;
        }
        return normalized;
    }

    private static String format(double value) {
        return String.format(Locale.ENGLISH, "%s", Double.toString(value));
    }
}
