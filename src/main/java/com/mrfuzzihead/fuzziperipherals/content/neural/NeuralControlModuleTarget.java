package com.mrfuzzihead.fuzziperipherals.content.neural;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityLookHelper;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.monster.EntityBlaze;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.entity.monster.EntityGhast;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.monster.EntitySnowman;
import net.minecraft.entity.monster.EntityWitch;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntityLargeFireball;
import net.minecraft.entity.projectile.EntityPotion;
import net.minecraft.entity.projectile.EntitySmallFireball;
import net.minecraft.entity.projectile.EntitySnowball;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.pathfinding.PathEntity;
import net.minecraft.pathfinding.PathNavigate;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.Facing;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.GameRules;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.ForgeEventFactory;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.FuzziPeripherals;
import com.mrfuzzihead.fuzziperipherals.network.neural.NeuralControlFeedbackMessage;
import com.mrfuzzihead.fuzziperipherals.network.neural.NeuralNetwork;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.api.lua.LuaException;

/**
 * Host-neutral Neural Control module target. Exposes bounded safe actions over a fixed adapter surface for active
 * player hosts and active mob hosts. Player hosts keep the K1/K2 wearer behavior; mob hosts resolve the owning
 * entity and validate it on every action.
 *
 * <p>
 * Neural Control is authorized implicitly while the owner has the matching active neural host with the module enabled
 * and
 * allowed. Every action re-validates the live context, config gates and host identity before consuming budget or
 * cooldown. Advanced actions are config-gated and opt-out (enabled by default in K4). When the swing/use world
 * interaction gates are enabled, swing attacks living entities and use performs real player-host item/world
 * interaction; when opted out both fall back to the K3 animation-only behavior. K5a adds server-side block digging
 * through dedicated dig/stopDigging methods and bounded mob use capability handlers (vanilla item-use callbacks are
 * player-bound in 1.7.10). Transient AI, look helper, target, navigation, jump and active dig/use state are
 * runtime-only and are restored or stopped synchronously on invalidation; no entity or module NBT is written.
 * </p>
 */
public final class NeuralControlModuleTarget implements NeuralModuleLifecycle, NeuralModuleTicker {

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
            NeuralNetwork.sendNeuralControlFeedback(player, action, duration);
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
    private EntityPlayer pendingUsePlayer;
    private ItemStack pendingUseStack;
    private long pendingUseFinishTick;
    private int pendingUseDuration;
    private int pendingUseMaxDuration;

    private boolean digging;
    private EntityLivingBase digHost;
    private int digX;
    private int digY;
    private int digZ;
    private Block digBlock;
    private int digMeta;
    private float digProgress;
    private long digLastTick;
    private long digEndTick;
    private int digBreakStage = -1;
    private long digLastSwingTick;

    private EntityLiving pendingMobUseHost;
    private ItemStack pendingMobUseStack;
    private MobUseCapabilities.Handler pendingMobUseHandler;
    private long pendingMobUseFinishTick;
    private int pendingMobUseDuration;

    private EntityLiving aiDisabledEntity;
    private EntityAIBase aiBlocker;
    private Object originalLookHelper;
    private boolean lookHelperReplaced;

    private EntityLivingBase targetOverrideHost;
    private EntityLivingBase targetOverrideTarget;

    private EntityLiving navigationOverrideHost;
    private boolean jumpingOverrideActive;
    private EntityLivingBase jumpingOverrideHost;
    private boolean jumpingState;

    private EntityLiving followHost;
    private EntityLivingBase followTarget;
    private double followDistance = 2.0D;
    private long followNextRepathTick;

    private EntityLiving guardHost;
    private double guardAnchorX;
    private double guardAnchorY;
    private double guardAnchorZ;
    private double guardRadius = 8.0D;
    private long guardNextRepathTick;

    private EntityLivingBase sneakingOverrideHost;
    private boolean sneakingOverrideActive;
    private boolean sneakingPrevious;
    private EntityLivingBase sprintingOverrideHost;
    private boolean sprintingOverrideActive;
    private boolean sprintingPrevious;

    NeuralControlModuleTarget(NeuralModuleContext context) {
        this.context = context;
    }

    @Override
    public synchronized void onActivate(NeuralModuleContext activationContext) {
        restoreRuntimeOverrides();
        this.context = activationContext;
        clearRuntimeState();
    }

    @Override
    public synchronized void onInvalidate(NeuralModuleContext invalidationContext,
        NeuralModuleInvalidationReason reason) {
        try {
            stopModuleStartedUse(invalidationContext);
        } catch (RuntimeException e) {
            FuzziPeripherals.LOG.warn("Neural Control module item-use cleanup failed", e);
        }
        restoreRuntimeOverrides();
        clearRuntimeState();
        context = null;
    }

    public synchronized boolean look(double yaw, double pitch) throws LuaException {
        requireFinite(yaw, "yaw");
        requireFinite(pitch, "pitch");
        validatePitch(pitch);
        double normalizedYaw = normalizeYaw(yaw);
        Entity actor = resolveAuthorizedActor();
        if (!(actor instanceof EntityLivingBase)) {
            throw new LuaException("Neural Control look requires an EntityLivingBase host");
        }
        long now = currentTick();
        checkActionBudget(now);
        float yawF = (float) normalizedYaw;
        float pitchF = (float) pitch;
        actor.rotationYaw = yawF;
        actor.rotationPitch = pitchF;
        if (!(actor instanceof EntityPlayer) && actor instanceof EntityLivingBase) {
            ((EntityLivingBase) actor).rotationYawHead = yawF;
        }
        if (actor instanceof EntityPlayerMP) {
            EntityPlayerMP playerMP = (EntityPlayerMP) actor;
            if (playerMP.playerNetServerHandler != null) {
                try {
                    playerMP.playerNetServerHandler
                        .setPlayerLocation(playerMP.posX, playerMP.posY, playerMP.posZ, yawF, pitchF);
                } catch (RuntimeException e) {
                    FuzziPeripherals.LOG
                        .warn("Neural Control look client rotation sync failed; fields were updated", e);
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
        if (power < 0.0D || power > Config.neuralControlLaunchMaxPower) {
            throw new LuaException(
                "Neural Control launch power " + format(power)
                    + " is outside [0, "
                    + format(Config.neuralControlLaunchMaxPower)
                    + "]");
        }
        double normalizedYaw = normalizeYaw(yaw);
        Entity actor = resolveAuthorizedActor();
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
        actor.motionX += deltaX;
        actor.motionY += deltaY;
        actor.motionZ += deltaZ;
        actor.velocityChanged = true;
        if (deltaY > 0.0D) {
            actor.fallDistance = 0.0F;
        }
        recordAction(now);
        return true;
    }

    public synchronized boolean swing() throws LuaException {
        Entity actor = resolveAuthorizedActor();
        if (!(actor instanceof EntityLivingBase)) {
            throw new LuaException("Neural Control swing requires an EntityLivingBase host");
        }
        long now = currentTick();
        checkActionBudget(now);
        EntityLivingBase living = (EntityLivingBase) actor;
        living.swingItem();
        if (actor instanceof EntityPlayer) {
            sendFeedback((EntityPlayer) actor, NeuralControlFeedbackMessage.ACTION_SWING, 0);
        }
        if (Config.neuralControlSwingAttackEnabled) {
            attackSwingTarget(living);
        }
        recordAction(now);
        return true;
    }

    @Override
    public synchronized void onServerTick(NeuralModuleContext tickContext) {
        if (tickContext == null || tickContext != context) {
            return;
        }
        long now = currentTick();
        if (followHost != null || guardHost != null) {
            tickFollowGuard(now);
        }
        if (digging) {
            tickDig(now);
        }
        if (pendingMobUseHost != null && now >= pendingMobUseFinishTick) {
            finishPendingMobUse();
        }
        if (pendingUsePlayer != null && now >= pendingUseFinishTick) {
            finishPendingUse();
        }
    }

    public synchronized boolean use(int duration) throws LuaException {
        if (duration < 1 || duration > Config.neuralControlUseMaxDuration) {
            throw new LuaException(
                "Neural Control use duration " + duration
                    + " is outside [1, "
                    + Config.neuralControlUseMaxDuration
                    + "]");
        }
        Entity actor = resolveAuthorizedActor();
        if (actor instanceof EntityPlayer) {
            EntityPlayer wearer = (EntityPlayer) actor;
            ItemStack held = heldItem(wearer);
            if (held == null) {
                return false;
            }
            long now = currentTick();
            checkActionBudget(now);
            if (!Config.neuralControlUseWorldInteractionEnabled) {
                wearer.setItemInUse(held, duration);
                moduleStartedUse = true;
                startedUseStack = held.copy();
                transientWearer = wearer;
                sendFeedback(wearer, NeuralControlFeedbackMessage.ACTION_USE, duration);
                recordAction(now);
                return true;
            }
            boolean result = performRealUse(wearer, held, duration, now);
            recordAction(now);
            return result;
        }
        if (!(actor instanceof EntityLiving)) {
            reject("Neural Control use requires a player or EntityLiving neural host", "use-host");
        }
        return mobUse((EntityLiving) actor, duration);
    }

    private boolean mobUse(EntityLiving host, int duration) throws LuaException {
        requireEnabled(
            Config.neuralControlMobUseEnabled,
            "Neural Control mob use is disabled in server configuration",
            "mob-use-disabled");
        ItemStack held = heldItemFor(host);
        if (held == null) {
            return false;
        }
        MobUseCapabilities.Handler handler = MobUseCapabilities.handlerFor(host, held);
        if (handler == null) {
            String itemName;
            try {
                itemName = String.valueOf(
                    held.getItem()
                        .getUnlocalizedName(held));
            } catch (RuntimeException e) {
                itemName = String.valueOf(Item.getIdFromItem(held.getItem()));
            }
            reject(
                "Neural Control mob use is not supported for held item " + itemName + " on " + describeEntity(host),
                "mob-use-unsupported");
        }
        long now = currentTick();
        checkActionBudget(now);
        cancelPendingMobUse();
        int maxDuration = handler.maxUseDuration(host, held);
        int effective = Math.min(duration, maxDuration);
        int completion = handler.completionDuration(host, held, maxDuration);
        if (effective >= completion) {
            boolean result;
            try {
                result = handler.finish(host, held, effective);
            } catch (RuntimeException e) {
                FuzziPeripherals.LOG.warn("Neural Control mob use finish failed", e);
                result = false;
            }
            recordAction(now);
            if (result) {
                auditAction("use", "mob " + describeEntity(host) + " duration=" + effective);
            }
            return result;
        }
        pendingMobUseHost = host;
        pendingMobUseStack = held.copy();
        pendingMobUseHandler = handler;
        pendingMobUseFinishTick = now + effective;
        pendingMobUseDuration = effective;
        recordAction(now);
        auditAction("use", "mob-start " + describeEntity(host) + " duration=" + effective);
        return true;
    }

    private void finishPendingMobUse() {
        EntityLiving host = pendingMobUseHost;
        ItemStack stack = pendingMobUseStack;
        MobUseCapabilities.Handler handler = pendingMobUseHandler;
        int duration = pendingMobUseDuration;
        cancelPendingMobUse();
        if (host == null || stack == null || handler == null) {
            return;
        }
        if (host.isDead || host.worldObj == null) {
            return;
        }
        ItemStack current = heldItemFor(host);
        if (!sameItem(current, stack)) {
            return;
        }
        try {
            if (handler.finish(host, current, duration)) {
                auditAction("use", "mob " + describeEntity(host) + " stop duration=" + duration);
            }
        } catch (RuntimeException e) {
            FuzziPeripherals.LOG.warn("Neural Control mob use stop failed", e);
        }
    }

    private void cancelPendingMobUse() {
        pendingMobUseHost = null;
        pendingMobUseStack = null;
        pendingMobUseHandler = null;
        pendingMobUseFinishTick = 0L;
        pendingMobUseDuration = 0;
    }

    /**
     * Real player-host item/world interaction. Items with a use action are started with
     * {@code setItemInUse} for the effective duration (capped at the item maximum): a duration that covers the
     * item maximum finishes synchronously through {@code onItemUseFinish} (bow release, food/potion completion),
     * while a shorter duration completes on the next server tick through the item's stop-using path. Items with no
     * use action interact immediately with the entity or block under the look ray, or fall back to
     * {@code onItemRightClick}. Block GUI-opening activation (tile-entity blocks) is excluded.
     */
    private boolean performRealUse(EntityPlayer wearer, ItemStack held, int duration, long now) {
        World world = wearer.worldObj;
        Item item = held.getItem();
        if (world == null || world.isRemote || item == null) {
            wearer.setItemInUse(held, duration);
            moduleStartedUse = true;
            startedUseStack = held.copy();
            transientWearer = wearer;
            sendFeedback(wearer, NeuralControlFeedbackMessage.ACTION_USE, duration);
            return true;
        }
        int maxDuration = held.getMaxItemUseDuration();
        if (maxDuration <= 0) {
            return immediateUse(wearer, held);
        }
        int effective = Math.min(duration, maxDuration);
        cancelPendingUse();
        // Start the use at the item's full maximum so the vanilla countdown reflects the elapsed
        // duration when the pending finish fires; finishing early is driven by the pending timer.
        wearer.setItemInUse(held, maxDuration);
        moduleStartedUse = true;
        startedUseStack = held.copy();
        transientWearer = wearer;
        sendFeedback(wearer, NeuralControlFeedbackMessage.ACTION_USE, effective);
        if (effective >= completionDuration(held, maxDuration)) {
            finishUseNow(wearer, held, effective, maxDuration);
            return true;
        }
        pendingUsePlayer = wearer;
        pendingUseStack = held.copy();
        pendingUseFinishTick = now + effective;
        pendingUseDuration = effective;
        pendingUseMaxDuration = maxDuration;
        return true;
    }

    /**
     * Duration at which a use completes synchronously. Bows report a 72000-tick maximum but their
     * charge saturates after 20 ticks (the {@code ItemBow} charge formula divides by 20), so a
     * 20-tick (or longer) use releases immediately at full charge.
     */
    private static int completionDuration(ItemStack stack, int maxDuration) {
        return stack.getItemUseAction() == EnumAction.bow ? Math.min(maxDuration, 20) : maxDuration;
    }

    private void finishUseNow(EntityPlayer wearer, ItemStack stack, int effectiveDuration, int maxDuration) {
        if (!wearer.isUsingItem() || !sameItem(activeItemInUse(wearer), stack)) {
            return;
        }
        // Items such as bows compute their charge from the remaining use count; advance it by the
        // elapsed duration before finishing so a synchronous finish fires at the right power.
        // Food and drinks complete through the base EntityPlayer.onItemUseFinish (the
        // EntityPlayerMP override sends a network packet and is unsafe for fake players); all
        // other items release through stopUsingItem, which fires onPlayerStoppedUsing.
        setItemInUseCount(wearer, Math.max(0, maxDuration - effectiveDuration));
        try {
            if (isEatOrDrink(stack)) {
                finishEatOrDrink(wearer, stack, Math.max(0, maxDuration - effectiveDuration));
            } else {
                wearer.stopUsingItem();
            }
        } catch (RuntimeException e) {
            FuzziPeripherals.LOG.warn("Neural Control use finish failed", e);
        }
        try {
            wearer.clearItemInUse();
        } catch (RuntimeException e) {
            FuzziPeripherals.LOG.warn("Neural Control use clear failed", e);
        }
        sendFeedback(wearer, NeuralControlFeedbackMessage.ACTION_STOP_USE, 0);
        auditAction("use", "finish duration=" + maxDuration);
    }

    private static void setItemInUseCount(EntityPlayer wearer, int remaining) {
        Class<?> type = wearer.getClass();
        while (type != null) {
            for (String name : new String[] { "itemInUseCount", "field_71075_f" }) {
                try {
                    Field field = type.getDeclaredField(name);
                    field.setAccessible(true);
                    field.setInt(wearer, remaining);
                    return;
                } catch (NoSuchFieldException ignored) {
                    // Try the next development/production field name.
                } catch (ReflectiveOperationException | RuntimeException ignored) {
                    return;
                }
            }
            type = type.getSuperclass();
        }
    }

    private static boolean isEatOrDrink(ItemStack stack) {
        EnumAction action = stack.getItemUseAction();
        return action == EnumAction.eat || action == EnumAction.drink;
    }

    /**
     * Completes an eat/drink item use by replicating the base
     * {@code EntityPlayer#onItemUseFinish()} logic: reflectively invoking that method would
     * virtually dispatch to the {@code EntityPlayerMP} override, which sends a network packet
     * and fails for fake players. The cosmetic {@code updateItemUse} particle/sound step is
     * intentionally skipped.
     */
    private static void finishEatOrDrink(EntityPlayer wearer, ItemStack stack, int remainingCount) {
        int originalSize = stack.stackSize;
        ItemStack result = stack.onFoodEaten(wearer.worldObj, wearer);
        result = ForgeEventFactory.onItemUseFinish(wearer, stack, remainingCount, result);
        if (result != stack || result != null && result.stackSize != originalSize) {
            wearer.inventory.mainInventory[wearer.inventory.currentItem] = result;
            if (result != null && result.stackSize == 0) {
                wearer.inventory.mainInventory[wearer.inventory.currentItem] = null;
            }
        }
        wearer.clearItemInUse();
    }

    private void finishPendingUse() {
        EntityPlayer wearer = pendingUsePlayer;
        ItemStack stack = pendingUseStack;
        int duration = pendingUseDuration;
        int maxDuration = pendingUseMaxDuration;
        cancelPendingUse();
        if (wearer == null || stack == null) {
            return;
        }
        if (!wearer.isUsingItem() || !sameItem(activeItemInUse(wearer), stack)) {
            return;
        }
        if (duration >= maxDuration) {
            finishUseNow(wearer, stack, duration, maxDuration);
            return;
        }
        int remaining = Math.max(0, maxDuration - duration);
        try {
            if (isEatOrDrink(stack)) {
                finishEatOrDrink(wearer, stack, remaining);
            } else if (!ForgeEventFactory.onUseItemStop(wearer, stack, remaining)) {
                stack.onPlayerStoppedUsing(wearer.worldObj, wearer, remaining);
            }
        } catch (RuntimeException e) {
            FuzziPeripherals.LOG.warn("Neural Control use stop failed", e);
        }
        try {
            wearer.clearItemInUse();
        } catch (RuntimeException e) {
            FuzziPeripherals.LOG.warn("Neural Control use clear failed", e);
        }
        sendFeedback(wearer, NeuralControlFeedbackMessage.ACTION_STOP_USE, 0);
        auditAction("use", "stop duration=" + duration);
    }

    private void cancelPendingUse() {
        pendingUsePlayer = null;
        pendingUseStack = null;
        pendingUseFinishTick = 0L;
        pendingUseDuration = 0;
        pendingUseMaxDuration = 0;
    }

    private boolean immediateUse(EntityPlayer wearer, ItemStack held) {
        Item item = held.getItem();
        if (item == null) {
            return false;
        }
        wearer.swingItem();
        World world = wearer.worldObj;
        Entity entityTarget = findUseEntityTarget(wearer);
        if (entityTarget instanceof EntityLivingBase) {
            try {
                if (item.itemInteractionForEntity(held, wearer, (EntityLivingBase) entityTarget)) {
                    auditAction("use", "entity " + describeEntity(entityTarget));
                    return true;
                }
            } catch (RuntimeException e) {
                FuzziPeripherals.LOG.warn("Neural Control use entity interaction failed", e);
            }
        }
        MovingObjectPosition blockHit = findUseBlockTarget(wearer);
        if (blockHit != null && blockHit.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK) {
            int x = blockHit.blockX;
            int y = blockHit.blockY;
            int z = blockHit.blockZ;
            int side = blockHit.sideHit;
            try {
                if (!canModifyBlock(wearer, world, x, y, z)) {
                    return false;
                }
                Block block = world.getBlock(x, y, z);
                if (block != null && !block.isAir(world, x, y, z)) {
                    if (item instanceof ItemBlock) {
                        int placeX = x + Facing.offsetsXForSide[side];
                        int placeY = y + Facing.offsetsYForSide[side];
                        int placeZ = z + Facing.offsetsZForSide[side];
                        if (block.isReplaceable(world, x, y, z)) {
                            placeX = x;
                            placeY = y;
                            placeZ = z;
                        }
                        if (!canModifyBlock(wearer, world, placeX, placeY, placeZ)) {
                            return false;
                        }
                    } else if (block.hasTileEntity(world.getBlockMetadata(x, y, z))) {
                        return false;
                    }
                    if (item.onItemUseFirst(
                        held,
                        wearer,
                        world,
                        x,
                        y,
                        z,
                        side,
                        (float) (blockHit.hitVec.xCoord - x),
                        (float) (blockHit.hitVec.yCoord - y),
                        (float) (blockHit.hitVec.zCoord - z))) {
                        auditAction("use", "block-first " + x + "," + y + "," + z);
                        return true;
                    }
                    boolean used = item.onItemUse(
                        held,
                        wearer,
                        world,
                        x,
                        y,
                        z,
                        side,
                        (float) (blockHit.hitVec.xCoord - x),
                        (float) (blockHit.hitVec.yCoord - y),
                        (float) (blockHit.hitVec.zCoord - z));
                    auditAction("use", "block " + x + "," + y + "," + z);
                    return used;
                }
            } catch (RuntimeException e) {
                FuzziPeripherals.LOG.warn("Neural Control use block interaction failed", e);
                return false;
            }
        }
        try {
            ItemStack result = item.onItemRightClick(held, world, wearer);
            auditAction("use", "right-click");
            return result != null;
        } catch (RuntimeException e) {
            FuzziPeripherals.LOG.warn("Neural Control use right-click failed", e);
            return false;
        }
    }

    private Entity findUseEntityTarget(EntityPlayer wearer) {
        return findRayTarget(wearer, 4.5D);
    }

    private MovingObjectPosition findUseBlockTarget(EntityPlayer wearer) {
        return findBlockTarget(wearer, 4.5D);
    }

    private MovingObjectPosition findBlockTarget(EntityLivingBase actor, double reach) {
        World world = actor == null ? null : actor.worldObj;
        if (world == null) {
            return null;
        }
        try {
            Vec3 look = actor.getLook(1.0F);
            if (look == null) {
                return null;
            }
            Vec3 start = Vec3.createVectorHelper(actor.posX, actor.posY + actor.getEyeHeight(), actor.posZ);
            Vec3 end = start.addVector(look.xCoord * reach, look.yCoord * reach, look.zCoord * reach);
            return world.rayTraceBlocks(start, end, false);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private Entity findRayTarget(EntityLivingBase actor, double reach) {
        World world = actor == null ? null : actor.worldObj;
        if (world == null) {
            return null;
        }
        try {
            Vec3 look = actor.getLook(1.0F);
            if (look == null) {
                return null;
            }
            Vec3 eye = Vec3.createVectorHelper(actor.posX, actor.posY + actor.getEyeHeight(), actor.posZ);
            Vec3 end = eye.addVector(look.xCoord * reach, look.yCoord * reach, look.zCoord * reach);
            AxisAlignedBB box = AxisAlignedBB.getBoundingBox(
                Math.min(eye.xCoord, end.xCoord) - 1.0D,
                Math.min(eye.yCoord, end.yCoord) - 1.0D,
                Math.min(eye.zCoord, end.zCoord) - 1.0D,
                Math.max(eye.xCoord, end.xCoord) + 1.0D,
                Math.max(eye.yCoord, end.yCoord) + 1.0D,
                Math.max(eye.zCoord, end.zCoord) + 1.0D);
            List<?> found = world.getEntitiesWithinAABB(EntityLivingBase.class, box);
            if (found == null) {
                return null;
            }
            EntityLivingBase best = null;
            double bestProjection = Double.MAX_VALUE;
            for (Object object : found) {
                if (!(object instanceof EntityLivingBase)) {
                    continue;
                }
                EntityLivingBase candidate = (EntityLivingBase) object;
                if (candidate == actor || candidate.isDead) {
                    continue;
                }
                double dx = candidate.posX - eye.xCoord;
                double dy = (candidate.posY + candidate.height / 2.0D) - eye.yCoord;
                double dz = candidate.posZ - eye.zCoord;
                double projection = dx * look.xCoord + dy * look.yCoord + dz * look.zCoord;
                if (projection < 0.5D || projection > reach) {
                    continue;
                }
                double perpendicularSq = dx * dx + dy * dy + dz * dz - projection * projection;
                if (perpendicularSq > 1.0D) {
                    continue;
                }
                if (projection < bestProjection) {
                    bestProjection = projection;
                    best = candidate;
                }
            }
            return best;
        } catch (RuntimeException e) {
            return null;
        }
    }

    private void attackSwingTarget(EntityLivingBase actor) {
        Entity target = findRayTarget(actor, actor instanceof EntityPlayer ? 4.5D : 3.0D);
        if (!(target instanceof EntityLivingBase) || !isSwingTargetAllowed(actor, (EntityLivingBase) target)) {
            return;
        }
        EntityLivingBase livingTarget = (EntityLivingBase) target;
        if (actor instanceof EntityPlayer) {
            ((EntityPlayer) actor).attackTargetEntityWithCurrentItem(livingTarget);
        } else {
            float damage = mobSwingDamage(actor, livingTarget);
            if (livingTarget.attackEntityFrom(DamageSource.causeMobDamage(actor), damage)) {
                damageHeldItem(actor);
            }
        }
        auditAction("swing", describeEntity(livingTarget));
    }

    private boolean isSwingTargetAllowed(EntityLivingBase actor, EntityLivingBase target) {
        if (target == null || target == actor || target.isDead || target.hurtResistantTime > 0) {
            return false;
        }
        if (actor instanceof EntityPlayer) {
            return !(target instanceof EntityPlayer) || isPvpEnabled(actor.worldObj);
        }
        EntityPlayer owner = resolveProtectionPlayer(actor);
        if (target instanceof EntityPlayer && owner != null && target == owner) {
            return false;
        }
        if (target instanceof EntityTameable && ((EntityTameable) target).isTamed()) {
            return false;
        }
        return true;
    }

    private static boolean isPvpEnabled(World world) {
        try {
            return world == null || world.getGameRules() == null
                || world.getGameRules()
                    .getGameRuleBooleanValue("pvp");
        } catch (RuntimeException e) {
            return true;
        }
    }

    private static float mobSwingDamage(EntityLivingBase actor, EntityLivingBase target) {
        ItemStack held = actor.getHeldItem();
        if (held != null && held.getItem() instanceof ItemSword) {
            for (String name : new String[] { "damageVsEntity", "damage" }) {
                try {
                    Field field = ItemSword.class.getDeclaredField(name);
                    field.setAccessible(true);
                    Object value = field.get(held.getItem());
                    if (value instanceof Number) {
                        return ((Number) value).floatValue();
                    }
                } catch (ReflectiveOperationException | RuntimeException ignored) {
                    // Try the next candidate field name.
                }
            }
        }
        return 1.0F;
    }

    private static void damageHeldItem(EntityLivingBase actor) {
        try {
            ItemStack held = actor.getHeldItem();
            if (held != null && held.getMaxDamage() > 0) {
                held.damageItem(1, actor);
            }
        } catch (RuntimeException ignored) {
            // Held-item durability is best-effort for mob hosts.
        }
    }

    public synchronized boolean dig(int duration) throws LuaException {
        if (duration < 1 || duration > Config.neuralControlDigMaxDuration) {
            throw new LuaException(
                "Neural Control dig duration " + duration
                    + " is outside [1, "
                    + Config.neuralControlDigMaxDuration
                    + "]");
        }
        Entity actor = resolveAuthorizedActor();
        if (!(actor instanceof EntityLivingBase)) {
            reject("Neural Control dig requires an EntityLivingBase host", "dig-host");
        }
        requireEnabled(
            Config.neuralControlDiggingEnabled,
            "Neural Control digging is disabled in server configuration",
            "dig-disabled");
        EntityLivingBase host = (EntityLivingBase) actor;
        World world = host.worldObj;
        if (world == null || world.isRemote) {
            reject("Neural Control dig requires a server world", "dig-world");
        }
        MovingObjectPosition hit = findBlockTarget(host, 4.5D);
        if (hit == null || hit.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) {
            reject("Neural Control dig requires a block within reach in the look direction", "dig-no-target");
        }
        int x = hit.blockX;
        int y = hit.blockY;
        int z = hit.blockZ;
        Block block = world.getBlock(x, y, z);
        if (block == null || block.isAir(world, x, y, z)) {
            reject("Neural Control dig requires a block within reach in the look direction", "dig-no-target");
        }
        int meta = world.getBlockMetadata(x, y, z);
        float hardness = block.getBlockHardness(world, x, y, z);
        if (hardness < 0.0F) {
            reject("Neural Control dig cannot break unbreakable blocks", "dig-unbreakable");
        }
        EntityPlayer protector = resolveProtectionPlayer(host);
        if (protector != null && protector.capabilities != null && !protector.capabilities.allowEdit) {
            reject("Neural Control dig is not allowed in adventure or no-edit mode", "dig-no-edit");
        }
        if (!canModifyBlock(protector, world, x, y, z)) {
            reject("Neural Control dig target is protected", "dig-protected");
        }
        long now = currentTick();
        checkActionBudget(now);
        if (hardness == 0.0F) {
            clearActiveDig();
            playDigSwing(host, now, true);
            boolean broken = breakDigBlock(host, world, x, y, z, block, meta);
            recordAction(now);
            auditAction("dig", "break " + x + "," + y + "," + z);
            return broken;
        }
        boolean continuing = digging && digHost == host
            && digX == x
            && digY == y
            && digZ == z
            && digBlock == block
            && digMeta == meta;
        if (digging && !continuing) {
            clearActiveDig();
        }
        if (!continuing) {
            digLastTick = now;
            digBreakStage = -1;
        }
        digging = true;
        digHost = host;
        digX = x;
        digY = y;
        digZ = z;
        digBlock = block;
        digMeta = meta;
        digEndTick = now + duration;
        playDigSwing(host, now, true);
        recordAction(now);
        auditAction("dig", "start " + x + "," + y + "," + z + " duration=" + duration);
        return true;
    }

    public synchronized boolean stopDigging() throws LuaException {
        Entity actor = resolveAuthorizedActor();
        if (!(actor instanceof EntityLivingBase)) {
            reject("Neural Control stopDigging requires an EntityLivingBase host", "dig-host");
        }
        long now = currentTick();
        checkActionBudget(now);
        boolean wasActive = digging;
        clearActiveDig();
        recordAction(now);
        auditAction("dig", "stop active=" + wasActive);
        return true;
    }

    private void tickDig(long now) {
        EntityLivingBase host = digHost;
        if (host == null || !digging) {
            clearActiveDig();
            return;
        }
        World world = host.worldObj;
        NeuralModuleContext current = context;
        if (host.isDead || world == null
            || world.isRemote
            || current == null
            || !current.isActive()
            || current.getWorld() != null && current.getWorld() != world) {
            clearActiveDig();
            return;
        }
        if (!Config.neuralControlDiggingEnabled) {
            clearActiveDig();
            return;
        }
        Block currentBlock = world.getBlock(digX, digY, digZ);
        int currentMeta = world.getBlockMetadata(digX, digY, digZ);
        if (currentBlock != digBlock || currentMeta != digMeta
            || currentBlock == null
            || currentBlock.isAir(world, digX, digY, digZ)) {
            clearActiveDig();
            return;
        }
        EntityPlayer protector = resolveProtectionPlayer(host);
        if (protector != null && protector.capabilities != null && !protector.capabilities.allowEdit) {
            clearActiveDig();
            return;
        }
        if (!canModifyBlock(protector, world, digX, digY, digZ)) {
            clearActiveDig();
            return;
        }
        long elapsed = now - digLastTick;
        if (elapsed <= 0) {
            return;
        }
        long remaining = digEndTick - digLastTick;
        if (remaining <= 0) {
            clearActiveDig();
            return;
        }
        long activeTicks = Math.min(elapsed, remaining);
        float perTick = digProgressPerTick(host, world, digX, digY, digZ, digBlock, digMeta);
        digProgress += activeTicks * perTick;
        digLastTick = now;
        playDigSwing(host, now, false);
        updateDigBreakStage(host, world, digX, digY, digZ, digProgress);
        if (digProgress >= 1.0F) {
            Block target = digBlock;
            int x = digX;
            int y = digY;
            int z = digZ;
            int meta = digMeta;
            clearActiveDig();
            if (breakDigBlock(host, world, x, y, z, target, meta)) {
                auditAction("dig", "break " + x + "," + y + "," + z);
            }
            return;
        }
        if (now >= digEndTick) {
            int x = digX;
            int y = digY;
            int z = digZ;
            clearActiveDig();
            auditAction("dig", "expire " + x + "," + y + "," + z);
        }
    }

    private static float digProgressPerTick(EntityLivingBase host, World world, int x, int y, int z, Block block,
        int meta) {
        if (host instanceof EntityPlayer) {
            try {
                return Math.max(0.0F, block.getPlayerRelativeBlockHardness((EntityPlayer) host, world, x, y, z));
            } catch (RuntimeException e) {
                return 0.0F;
            }
        }
        float hardness = block.getBlockHardness(world, x, y, z);
        if (hardness <= 0.0F) {
            return 1.0F;
        }
        ItemStack held = heldItemFor(host);
        float speed = 1.0F;
        if (held != null && held.getItem() != null) {
            try {
                speed = held.getItem()
                    .getDigSpeed(held, block, meta);
            } catch (RuntimeException e) {
                speed = 1.0F;
            }
        }
        if (speed <= 0.0F) {
            speed = 1.0F;
        }
        try {
            int efficiency = EnchantmentHelper.getEfficiencyModifier(host);
            if (efficiency > 0 && speed > 1.0F) {
                speed += efficiency * efficiency + 1;
            }
        } catch (RuntimeException ignored) {
            // Efficiency is best-effort when the host inventory is unavailable.
        }
        boolean canHarvest = canHarvestBlockForMob(held, block, meta);
        return speed / hardness / (canHarvest ? 30.0F : 100.0F);
    }

    private static boolean canHarvestBlockForMob(ItemStack held, Block block, int meta) {
        try {
            if (block.getMaterial() != null && block.getMaterial()
                .isToolNotRequired()) {
                return true;
            }
            if (held == null || held.getItem() == null) {
                return false;
            }
            String tool = block.getHarvestTool(meta);
            if (tool == null) {
                return held.getItem()
                    .canHarvestBlock(block, held);
            }
            int level = held.getItem()
                .getHarvestLevel(held, tool);
            if (level < 0) {
                return held.getItem()
                    .canHarvestBlock(block, held);
            }
            return level >= block.getHarvestLevel(meta);
        } catch (RuntimeException e) {
            return false;
        }
    }

    private boolean breakDigBlock(EntityLivingBase host, World world, int x, int y, int z, Block block, int meta) {
        if (host == null || world == null || block == null) {
            return false;
        }
        EntityPlayer protector = resolveProtectionPlayer(host);
        if (protector != null && protector.capabilities != null && !protector.capabilities.allowEdit) {
            return false;
        }
        if (!canModifyBlock(protector, world, x, y, z)) {
            return false;
        }
        ItemStack held = heldItemFor(host);
        if (held != null && held.getItem() != null) {
            try {
                held.getItem()
                    .onBlockDestroyed(held, world, block, x, y, z, host);
            } catch (RuntimeException e) {
                FuzziPeripherals.LOG.warn("Neural Control dig tool damage failed", e);
            }
        }
        boolean removed;
        if (protector != null) {
            try {
                block.onBlockHarvested(world, x, y, z, meta, protector);
            } catch (RuntimeException ignored) {
                // Harvest hooks are best-effort before removal.
            }
            try {
                removed = block.removedByPlayer(world, protector, x, y, z, true);
            } catch (RuntimeException e) {
                FuzziPeripherals.LOG.warn("Neural Control dig block removal failed", e);
                removed = false;
            }
        } else {
            removed = world.setBlockToAir(x, y, z);
        }
        if (!removed) {
            return false;
        }
        try {
            block.onBlockDestroyedByPlayer(world, x, y, z, meta);
        } catch (RuntimeException ignored) {
            // Post-destroy hooks are best-effort after removal.
        }
        try {
            if (host instanceof EntityPlayer) {
                block.harvestBlock(world, (EntityPlayer) host, x, y, z, meta);
            } else {
                dropMobBlock(world, host, block, x, y, z, meta);
            }
        } catch (RuntimeException e) {
            FuzziPeripherals.LOG.warn("Neural Control dig harvest failed", e);
        }
        if (held != null && held.stackSize <= 0) {
            clearHeldItem(host);
        }
        return true;
    }

    private static void dropMobBlock(World world, EntityLivingBase host, Block block, int x, int y, int z, int meta) {
        if (world == null || world.isRemote || block == null) {
            return;
        }
        try {
            GameRules rules = world.getGameRules();
            if (rules != null && !rules.getGameRuleBooleanValue("doTileDrops")) {
                return;
            }
        } catch (RuntimeException ignored) {
            // Missing game rules are treated as default drops enabled.
        }
        List<ItemStack> drops;
        try {
            boolean silk = EnchantmentHelper.getSilkTouchModifier(host);
            int fortune = EnchantmentHelper.getFortuneModifier(host);
            if (silk && block.canSilkHarvest(world, null, x, y, z, meta)) {
                Item item = block.getItem(world, x, y, z);
                if (item == null) {
                    drops = Collections.emptyList();
                } else {
                    List<ItemStack> silkDrops = new ArrayList<>();
                    silkDrops.add(new ItemStack(item, 1, block.getDamageValue(world, x, y, z)));
                    drops = silkDrops;
                }
            } else {
                drops = block.getDrops(world, x, y, z, meta, fortune);
            }
        } catch (RuntimeException e) {
            FuzziPeripherals.LOG.warn("Neural Control mob dig drops failed", e);
            return;
        }
        if (drops == null) {
            return;
        }
        for (ItemStack drop : drops) {
            if (drop != null && drop.stackSize > 0) {
                spawnMobDrop(world, x, y, z, drop);
            }
        }
    }

    private static void spawnMobDrop(World world, int x, int y, int z, ItemStack stack) {
        float xRand = 0.5F;
        float yRand = 0.5F;
        float zRand = 0.5F;
        try {
            if (world.rand != null) {
                xRand = world.rand.nextFloat();
                yRand = world.rand.nextFloat();
                zRand = world.rand.nextFloat();
            }
        } catch (RuntimeException ignored) {
            xRand = 0.5F;
            yRand = 0.5F;
            zRand = 0.5F;
        }
        double dx = xRand * 0.5F + 0.25F;
        double dy = yRand * 0.5F + 0.25F;
        double dz = zRand * 0.5F + 0.25F;
        try {
            EntityItem entityItem = new EntityItem(world, x + dx, y + dy, z + dz, stack);
            entityItem.delayBeforeCanPickup = 10;
            world.spawnEntityInWorld(entityItem);
        } catch (RuntimeException e) {
            FuzziPeripherals.LOG.warn("Neural Control mob dig drop spawn failed", e);
        }
    }

    private static void clearHeldItem(EntityLivingBase host) {
        if (host instanceof EntityPlayer) {
            try {
                ((EntityPlayer) host).destroyCurrentEquippedItem();
            } catch (RuntimeException ignored) {
                // Player inventory cleanup is best-effort.
            }
            return;
        }
        try {
            host.setCurrentItemOrArmor(0, null);
        } catch (RuntimeException ignored) {
            // Mob equipment cleanup is best-effort.
        }
    }

    private void clearActiveDig() {
        EntityLivingBase host = digHost;
        int stage = digBreakStage;
        int x = digX;
        int y = digY;
        int z = digZ;
        digging = false;
        digHost = null;
        digX = 0;
        digY = 0;
        digZ = 0;
        digBlock = null;
        digMeta = 0;
        digProgress = 0.0F;
        digLastTick = 0L;
        digEndTick = 0L;
        digBreakStage = -1;
        digLastSwingTick = 0L;
        if (stage >= 0 && host != null && host.worldObj != null) {
            try {
                host.worldObj.destroyBlockInWorldPartially(host.getEntityId(), x, y, z, -1);
            } catch (RuntimeException e) {
                FuzziPeripherals.LOG.warn("Neural Control dig progress clear failed", e);
            }
        }
    }

    private void playDigSwing(EntityLivingBase host, long now, boolean force) {
        if (host == null) {
            return;
        }
        try {
            host.swingItem();
        } catch (RuntimeException e) {
            FuzziPeripherals.LOG.warn("Neural Control dig swing animation failed", e);
        }
        if (host instanceof EntityPlayer && (force || now - digLastSwingTick >= 4L)) {
            sendFeedback((EntityPlayer) host, NeuralControlFeedbackMessage.ACTION_SWING, 0);
            digLastSwingTick = now;
        }
    }

    private void updateDigBreakStage(EntityLivingBase host, World world, int x, int y, int z, float progress) {
        if (host == null || world == null) {
            return;
        }
        int stage = Math.max(0, Math.min(9, (int) (progress * 10.0F)));
        if (stage == digBreakStage) {
            return;
        }
        try {
            world.destroyBlockInWorldPartially(host.getEntityId(), x, y, z, stage);
            digBreakStage = stage;
        } catch (RuntimeException e) {
            FuzziPeripherals.LOG.warn("Neural Control dig progress broadcast failed", e);
        }
    }

    public synchronized boolean walk(double x, double y, double z, double speed) throws LuaException {
        requireFinite(x, "x");
        requireFinite(y, "y");
        requireFinite(z, "z");
        requireFinite(speed, "speed");
        if (y != 0.0D) {
            throw new LuaException(
                "Neural Control walk is horizontal only: y must be 0; use launch for vertical movement");
        }
        double range = Config.neuralControlWalkRange;
        if (Math.abs(x) > range || Math.abs(z) > range) {
            throw new LuaException(
                "Neural Control walk coordinates must be within [-" + format(range) + ", " + format(range) + "]");
        }
        double magnitude = Math.sqrt(x * x + z * z);
        if (!(magnitude > 0.0D)) {
            throw new LuaException("Neural Control walk direction must be nonzero");
        }
        if (magnitude > range) {
            throw new LuaException(
                "Neural Control walk vector magnitude " + format(magnitude)
                    + " exceeds the maximum range "
                    + format(range));
        }
        if (speed < 0.1D || speed > Config.neuralControlWalkMaxSpeed) {
            throw new LuaException(
                "Neural Control walk speed " + format(speed)
                    + " is outside [0.1, "
                    + format(Config.neuralControlWalkMaxSpeed)
                    + "]");
        }
        Entity actor = resolveAuthorizedActor();
        long now = currentTick();
        checkActionBudget(now);
        double directionX = x / magnitude;
        double directionZ = z / magnitude;
        actor.motionX += directionX * speed;
        actor.motionZ += directionZ * speed;
        actor.velocityChanged = true;
        recordAction(now);
        return true;
    }

    public synchronized boolean disableAI() throws LuaException {
        Entity actor = resolveAuthorizedActor();
        if (!(actor instanceof EntityLiving)) {
            throw new LuaException("Neural Control disableAI requires an EntityLiving host");
        }
        EntityLiving living = (EntityLiving) actor;
        long now = currentTick();
        checkActionBudget(now);
        if (aiDisabledEntity != null && aiDisabledEntity != living) {
            restoreAiDisable();
        }
        if (aiDisabledEntity != living) {
            applyAiDisable(living);
        }
        recordAction(now);
        auditAction("disableAI", describeEntity(living));
        return true;
    }

    public synchronized boolean enableAI() throws LuaException {
        Entity actor = resolveAuthorizedActor();
        if (!(actor instanceof EntityLiving)) {
            throw new LuaException("Neural Control enableAI requires an EntityLiving host");
        }
        long now = currentTick();
        checkActionBudget(now);
        restoreRuntimeOverrides();
        recordAction(now);
        auditAction("enableAI", describeEntity(actor));
        return true;
    }

    /**
     * Read-only navigation check. Returns true only for an active {@link EntityLiving} host whose
     * {@link PathNavigate#noPath()} is false; all other hosts return false. Consumes no action budget.
     */
    public synchronized boolean isWalking() throws LuaException {
        Entity actor = resolveAuthorizedActor();
        if (!(actor instanceof EntityLiving)) {
            return false;
        }
        PathNavigate navigator = ((EntityLiving) actor).getNavigator();
        return navigator != null && !navigator.noPath();
    }

    public synchronized boolean teleport(double x, double y, double z) throws LuaException {
        requireFinite(x, "x");
        requireFinite(y, "y");
        requireFinite(z, "z");
        double range = Config.neuralControlTeleportRange;
        if (Math.abs(x) > range || Math.abs(y) > range || Math.abs(z) > range) {
            throw new LuaException(
                "Neural Control teleport offsets must be within [-" + format(range) + ", " + format(range) + "]");
        }
        Entity actor = resolveAuthorizedActor();
        requireEnabled(
            Config.neuralControlTeleportEnabled,
            "Neural Control teleport is disabled in server configuration",
            "teleport-disabled");
        double targetX = actor.posX + x;
        double targetY = actor.posY + y;
        double targetZ = actor.posZ + z;
        if (!isFinite(targetX) || !isFinite(targetY) || !isFinite(targetZ)) {
            throw new LuaException("Neural Control teleport destination must be finite");
        }
        if (targetY < 0.0D || targetY > 255.0D) {
            reject("Neural Control teleport destination is outside the world height", "teleport-height");
        }
        World world = actor.worldObj;
        int blockX = (int) Math.floor(targetX);
        int blockY = (int) Math.floor(targetY);
        int blockZ = (int) Math.floor(targetZ);
        if (world == null || !world.blockExists(blockX, blockY, blockZ)) {
            reject("Neural Control teleport destination is not loaded", "teleport-unloaded");
        }
        if (!canModifyBlock(resolveProtectionPlayer(actor), world, blockX, blockY, blockZ)) {
            reject("Neural Control teleport destination is protected", "teleport-protected");
        }
        long now = currentTick();
        checkActionBudget(now);
        if (actor instanceof EntityPlayerMP) {
            ((EntityPlayerMP) actor).setPositionAndUpdate(targetX, targetY, targetZ);
        } else {
            actor.setPosition(targetX, targetY, targetZ);
        }
        actor.fallDistance = 0.0F;
        actor.velocityChanged = true;
        recordAction(now);
        auditAction("teleport", format(targetX) + "," + format(targetY) + "," + format(targetZ));
        return true;
    }

    public synchronized boolean explode() throws LuaException {
        Entity actor = resolveAuthorizedActor();
        if (!(actor instanceof EntityCreeper)) {
            reject("Neural Control explode requires an EntityCreeper host", "explode-host");
        }
        requireEnabled(
            Config.neuralControlExplodeEnabled,
            "Neural Control explode is disabled in server configuration",
            "explode-disabled");
        EntityCreeper creeper = (EntityCreeper) actor;
        World world = creeper.worldObj;
        if (!canModifyBlock(
            resolveProtectionPlayer(creeper),
            world,
            (int) Math.floor(creeper.posX),
            (int) Math.floor(creeper.posY),
            (int) Math.floor(creeper.posZ))) {
            reject("Neural Control explode inside a protected area is not allowed", "explode-protected");
        }
        long now = currentTick();
        checkActionBudget(now);
        float radius = creeper.getPowered() ? 6.0F : 3.0F;
        auditAction("explode", "radius=" + format(radius));
        ItemStack droppedInterface = MobNeuralSlot.has(creeper) ? NeuralHostManager.detachMobHost(creeper) : null;
        double dropX = creeper.posX;
        double dropY = creeper.posY;
        double dropZ = creeper.posZ;
        boolean griefing = true;
        try {
            GameRules rules = world == null ? null : world.getGameRules();
            if (rules != null) {
                griefing = rules.getGameRuleBooleanValue("mobGriefing");
            }
        } catch (RuntimeException ignored) {
            griefing = true;
        }
        world.createExplosion(creeper, dropX, dropY, dropZ, radius, griefing);
        creeper.setDead();
        if (droppedInterface != null) {
            world.spawnEntityInWorld(new EntityItem(world, dropX, dropY + 0.5D, dropZ, droppedInterface));
        }
        recordAction(now);
        return true;
    }

    public synchronized boolean shoot(double potency) throws LuaException {
        return shootInternal(false, potency, 0.0D);
    }

    public synchronized boolean shoot(double yaw, double pitch) throws LuaException {
        return shootInternal(true, yaw, pitch);
    }

    synchronized boolean shootFlexible(Double first, Double second) throws LuaException {
        if (first == null) {
            throw new LuaException("Neural Control shoot requires a numeric potency or yaw argument");
        }
        if (second == null) {
            return shootInternal(false, first.doubleValue(), 0.0D);
        }
        return shootInternal(true, first.doubleValue(), second.doubleValue());
    }

    private boolean shootInternal(boolean angleForm, double first, double second) throws LuaException {
        if (angleForm) {
            requireFinite(first, "yaw");
            requireFinite(second, "pitch");
            validatePitch(second);
        } else {
            requireFinite(first, "potency");
        }
        Entity actor = resolveAuthorizedActor();
        if (!(actor instanceof EntitySkeleton) && !(actor instanceof EntityBlaze)
            && !(actor instanceof EntityWitch)
            && !(actor instanceof EntityGhast)
            && !(actor instanceof EntitySnowman)) {
            reject(
                "Neural Control shoot requires an EntitySkeleton, EntityBlaze, EntityWitch, EntityGhast, or EntitySnowman host",
                "shoot-host");
        }
        requireEnabled(
            Config.neuralControlShootEnabled,
            "Neural Control shoot is disabled in server configuration",
            "shoot-disabled");
        if (actor instanceof EntityBlaze) {
            if (!angleForm) {
                throw new LuaException("Neural Control blaze shoot requires yaw and pitch");
            }
            double normalizedYaw = normalizeYaw(first);
            long now = currentTick();
            checkActionBudget(now);
            spawnBlazeFireball((EntityBlaze) actor, normalizedYaw, second);
            recordAction(now);
            auditAction("shoot", "blaze yaw=" + format(normalizedYaw) + " pitch=" + format(second));
            return true;
        }
        if (angleForm) {
            throw new LuaException(
                "Neural Control shoot for skeleton, witch, ghast, and snowman hosts requires a single potency argument");
        }
        double maxPotency = Config.neuralControlShootMaxPotency;
        if (first < 0.1D || first > maxPotency) {
            throw new LuaException(
                "Neural Control shoot potency " + format(first) + " is outside [0.1, " + format(maxPotency) + "]");
        }
        long now = currentTick();
        checkActionBudget(now);
        if (actor instanceof EntitySkeleton) {
            spawnSkeletonArrow((EntitySkeleton) actor, first);
            auditAction("shoot", "skeleton potency=" + format(first));
        } else if (actor instanceof EntityGhast) {
            spawnGhastFireball((EntityGhast) actor, first);
            auditAction("shoot", "ghast potency=" + format(first));
        } else if (actor instanceof EntitySnowman) {
            spawnSnowmanSnowball((EntitySnowman) actor, first);
            auditAction("shoot", "snowman potency=" + format(first));
        } else {
            spawnWitchPotion((EntityWitch) actor, first);
            auditAction("shoot", "witch potency=" + format(first));
        }
        recordAction(now);
        return true;
    }

    public synchronized boolean propel(double velocity) throws LuaException {
        requireFinite(velocity, "velocity");
        double max = Config.neuralControlPropelMax;
        if (Math.abs(velocity) > max) {
            throw new LuaException(
                "Neural Control propel velocity " + format(
                    velocity) + " is outside [-" + format(max) + ", " + format(max) + "]");
        }
        Entity actor = resolveAuthorizedActor();
        if (!(actor instanceof EntityMinecart) && !(actor instanceof EntityBoat)) {
            reject("Neural Control propel requires an EntityMinecart or EntityBoat host", "propel-host");
        }
        requireEnabled(
            Config.neuralControlPropelEnabled,
            "Neural Control propel is disabled in server configuration",
            "propel-disabled");
        long now = currentTick();
        checkActionBudget(now);
        double speed = velocity * 0.1D;
        double yawRadians = Math.toRadians(actor.rotationYaw);
        actor.motionX += -Math.sin(yawRadians) * speed;
        actor.motionZ += Math.cos(yawRadians) * speed;
        actor.velocityChanged = true;
        recordAction(now);
        auditAction("propel", "velocity=" + format(velocity));
        return true;
    }

    public synchronized boolean setTarget(String playerName) throws LuaException {
        return applyTarget(playerName, null, null, true, "setTarget");
    }

    public synchronized boolean setTarget(double x, double y, double z) throws LuaException {
        return applyTarget(Double.valueOf(x), Double.valueOf(y), Double.valueOf(z), true, "setTarget");
    }

    synchronized boolean setTargetFlexible(Object first, Double y, Double z) throws LuaException {
        return applyTarget(first, y, z, true, "setTarget");
    }

    public synchronized boolean setAttackTarget(String playerName) throws LuaException {
        return applyTarget(playerName, null, null, false, "setAttackTarget");
    }

    public synchronized boolean setAttackTarget(double x, double y, double z) throws LuaException {
        return applyTarget(Double.valueOf(x), Double.valueOf(y), Double.valueOf(z), false, "setAttackTarget");
    }

    synchronized boolean setAttackTargetFlexible(Object first, Double y, Double z) throws LuaException {
        return applyTarget(first, y, z, false, "setAttackTarget");
    }

    public synchronized boolean setMovementTarget(double x, double y, double z) throws LuaException {
        requireFinite(x, "x");
        requireFinite(y, "y");
        requireFinite(z, "z");
        validateTargetOffset(x, y, z, "setMovementTarget");
        Entity actor = resolveAuthorizedActor();
        if (!(actor instanceof EntityLiving)) {
            reject("Neural Control setMovementTarget requires an EntityLiving host", "movement-target-host");
        }
        requireEnabled(
            Config.neuralControlTargetingEnabled,
            "Neural Control targeting is disabled in server configuration",
            "targeting-disabled");
        EntityLiving living = (EntityLiving) actor;
        PathNavigate navigator = living.getNavigator();
        if (navigator == null) {
            reject("Neural Control setMovementTarget requires a host with navigation", "movement-target-navigation");
        }
        PathEntity path = navigator.getPathToXYZ(living.posX + x, living.posY + y, living.posZ + z);
        if (path == null || path.isFinished()) {
            reject("Neural Control setMovementTarget has no reachable path", "movement-target-unreachable");
        }
        if (!canModifyBlock(
            resolveProtectionPlayer(living),
            living.worldObj,
            (int) Math.floor(living.posX + x),
            (int) Math.floor(living.posY + y),
            (int) Math.floor(living.posZ + z))) {
            reject("Neural Control setMovementTarget destination is protected", "movement-target-protected");
        }
        long now = currentTick();
        checkActionBudget(now);
        clearFollowGuard();
        navigator.setPath(path, 1.0D);
        navigationOverrideHost = living;
        recordAction(now);
        auditAction(
            "setMovementTarget",
            format(living.posX + x) + "," + format(living.posY + y) + "," + format(living.posZ + z));
        return true;
    }

    public synchronized boolean setTurnAngle(double yaw) throws LuaException {
        requireFinite(yaw, "yaw");
        double normalizedYaw = normalizeYaw(yaw);
        Entity actor = resolveAuthorizedActor();
        if (!(actor instanceof EntityLivingBase)) {
            reject("Neural Control setTurnAngle requires an EntityLivingBase host", "turn-angle-host");
        }
        requireEnabled(
            Config.neuralControlTargetingEnabled,
            "Neural Control targeting is disabled in server configuration",
            "targeting-disabled");
        EntityLivingBase living = (EntityLivingBase) actor;
        long now = currentTick();
        checkActionBudget(now);
        float yawF = (float) normalizedYaw;
        living.rotationYaw = yawF;
        living.rotationYawHead = yawF;
        living.renderYawOffset = yawF;
        living.prevRenderYawOffset = yawF;
        living.prevRotationYawHead = yawF;
        if (living instanceof EntityPlayerMP) {
            EntityPlayerMP playerMP = (EntityPlayerMP) living;
            if (playerMP.playerNetServerHandler != null) {
                try {
                    playerMP.playerNetServerHandler
                        .setPlayerLocation(playerMP.posX, playerMP.posY, playerMP.posZ, yawF, living.rotationPitch);
                } catch (RuntimeException e) {
                    FuzziPeripherals.LOG
                        .warn("Neural Control turn client rotation sync failed; fields were updated", e);
                }
            }
        }
        recordAction(now);
        auditAction("setTurnAngle", format(normalizedYaw));
        return true;
    }

    public synchronized boolean toggleJumping() throws LuaException {
        Entity actor = resolveAuthorizedActor();
        if (!(actor instanceof EntityLivingBase)) {
            reject("Neural Control toggleJumping requires an EntityLivingBase host", "jump-host");
        }
        requireEnabled(
            Config.neuralControlTargetingEnabled,
            "Neural Control targeting is disabled in server configuration",
            "targeting-disabled");
        EntityLivingBase living = (EntityLivingBase) actor;
        long now = currentTick();
        checkActionBudget(now);
        if (jumpingOverrideHost != living) {
            restoreJumpingOverride();
            jumpingOverrideHost = living;
            jumpingState = true;
        } else {
            jumpingState = !jumpingState;
        }
        jumpingOverrideActive = true;
        living.setJumping(jumpingState);
        recordAction(now);
        auditAction("toggleJumping", String.valueOf(jumpingState));
        return true;
    }

    // K5b read-only host queries (ungated, budget-free).
    public synchronized double[] getHealth() throws LuaException {
        Entity actor = resolveAuthorizedActor();
        if (!(actor instanceof EntityLivingBase)) {
            return new double[] { 0.0D, 0.0D };
        }
        EntityLivingBase living = (EntityLivingBase) actor;
        return new double[] { living.getHealth(), living.getMaxHealth() };
    }

    public synchronized double[] getPosition() throws LuaException {
        Entity actor = resolveAuthorizedActor();
        return new double[] { actor.posX, actor.posY, actor.posZ };
    }

    public synchronized double[] getLook() throws LuaException {
        Entity actor = resolveAuthorizedActor();
        return new double[] { actor.rotationYaw, actor.rotationPitch };
    }

    public synchronized double[] getVelocity() throws LuaException {
        Entity actor = resolveAuthorizedActor();
        return new double[] { actor.motionX, actor.motionY, actor.motionZ };
    }

    public synchronized Integer getAttackTarget() throws LuaException {
        Entity actor = resolveAuthorizedActor();
        EntityLivingBase target = null;
        if (actor instanceof EntityLiving) {
            target = ((EntityLiving) actor).getAttackTarget();
        }
        if (target == null && actor instanceof EntityLivingBase) {
            target = ((EntityLivingBase) actor).getAITarget();
        }
        if (target == null && actor instanceof EntityCreature) {
            Entity entityTarget = ((EntityCreature) actor).getEntityToAttack();
            if (entityTarget instanceof EntityLivingBase) {
                target = (EntityLivingBase) entityTarget;
            }
        }
        return target == null ? null : Integer.valueOf(target.getEntityId());
    }

    public synchronized Map<String, Object> getEquipment(String slot) throws LuaException {
        if (slot == null) {
            throw new LuaException("Neural Control getEquipment requires a slot name");
        }
        String normalized = slot.trim()
            .toLowerCase(Locale.ENGLISH);
        int index = equipmentSlotIndex(normalized);
        if (index < 0) {
            throw new LuaException("Neural Control getEquipment slot must be held, head, chest, legs, or feet");
        }
        Entity actor = resolveAuthorizedActor();
        if (!(actor instanceof EntityLivingBase)) {
            return null;
        }
        ItemStack stack = ((EntityLivingBase) actor).getEquipmentInSlot(index);
        if (stack == null || stack.getItem() == null) {
            return null;
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", Integer.valueOf(Item.getIdFromItem(stack.getItem())));
        result.put("meta", Integer.valueOf(stack.getItemDamage()));
        result.put("count", Integer.valueOf(stack.stackSize));
        try {
            result.put(
                "name",
                String.valueOf(
                    stack.getItem()
                        .getUnlocalizedName(stack)));
        } catch (RuntimeException ignored) {
            // Item name is best-effort metadata.
        }
        return result;
    }

    public synchronized Integer getVehicle() throws LuaException {
        Entity actor = resolveAuthorizedActor();
        Entity vehicle = actor.ridingEntity;
        return vehicle == null ? null : Integer.valueOf(vehicle.getEntityId());
    }

    public synchronized boolean isOnGround() throws LuaException {
        return resolveAuthorizedActor().onGround;
    }

    public synchronized boolean isInWater() throws LuaException {
        return resolveAuthorizedActor().isInWater();
    }

    public synchronized boolean isBurning() throws LuaException {
        return resolveAuthorizedActor().isBurning();
    }

    public synchronized boolean isAlive() throws LuaException {
        return !resolveAuthorizedActor().isDead;
    }

    public synchronized boolean isAIEnabled() throws LuaException {
        return resolveHostAIEnabled(resolveAuthorizedActor());
    }

    // K5b movement and steering actions.
    public synchronized boolean stop() throws LuaException {
        Entity actor = resolveAuthorizedActor();
        if (!(actor instanceof EntityLivingBase)) {
            reject("Neural Control stop requires an EntityLivingBase host", "stop-host");
        }
        requireEnabled(
            Config.neuralControlMovementControlEnabled,
            "Neural Control movement control is disabled in server configuration",
            "movement-disabled");
        long now = currentTick();
        checkActionBudget(now);
        clearFollowGuard();
        navigationOverrideHost = null;
        if (actor instanceof EntityLiving) {
            try {
                PathNavigate navigator = ((EntityLiving) actor).getNavigator();
                if (navigator != null) {
                    navigator.clearPathEntity();
                }
            } catch (RuntimeException e) {
                FuzziPeripherals.LOG.warn("Neural Control stop navigation cleanup failed", e);
            }
        }
        actor.motionX = 0.0D;
        actor.motionZ = 0.0D;
        actor.velocityChanged = true;
        recordAction(now);
        auditAction("stop", describeEntity(actor));
        return true;
    }

    public synchronized boolean jump() throws LuaException {
        Entity actor = resolveAuthorizedActor();
        if (!(actor instanceof EntityLivingBase)) {
            reject("Neural Control jump requires an EntityLivingBase host", "jump-host");
        }
        requireEnabled(
            Config.neuralControlMovementControlEnabled,
            "Neural Control movement control is disabled in server configuration",
            "movement-disabled");
        EntityLivingBase living = (EntityLivingBase) actor;
        if (!living.onGround && !living.isInWater()) {
            return false;
        }
        long now = currentTick();
        checkActionBudget(now);
        double impulse = living.isInWater() ? 0.3D : 0.42D;
        living.motionY = Math.max(living.motionY, impulse);
        living.fallDistance = 0.0F;
        living.velocityChanged = true;
        recordAction(now);
        auditAction("jump", describeEntity(living));
        return true;
    }

    public synchronized boolean lookAt(double x, double y, double z) throws LuaException {
        requireFinite(x, "x");
        requireFinite(y, "y");
        requireFinite(z, "z");
        Entity actor = resolveAuthorizedActor();
        if (!(actor instanceof EntityLivingBase)) {
            reject("Neural Control lookAt requires an EntityLivingBase host", "look-at-host");
        }
        requireEnabled(
            Config.neuralControlMovementControlEnabled,
            "Neural Control movement control is disabled in server configuration",
            "movement-disabled");
        EntityLivingBase living = (EntityLivingBase) actor;
        double dx = x - living.posX;
        double dy = y - (living.posY + living.getEyeHeight());
        double dz = z - living.posZ;
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        if (horizontal < 1.0E-6D && Math.abs(dy) < 1.0E-6D) {
            return false;
        }
        double yaw = normalizeYaw(Math.toDegrees(Math.atan2(-dx, dz)));
        double pitch = Math.toDegrees(Math.atan2(-dy, Math.max(horizontal, 1.0E-6D)));
        double maxPitch = Config.neuralControlLookMaxPitch;
        pitch = Math.max(-maxPitch, Math.min(maxPitch, pitch));
        long now = currentTick();
        checkActionBudget(now);
        applyLookRotation(living, (float) yaw, (float) pitch);
        recordAction(now);
        auditAction("lookAt", format(x) + "," + format(y) + "," + format(z));
        return true;
    }

    public synchronized boolean follow(Object target, double distance) throws LuaException {
        requireFinite(distance, "distance");
        double maxDistance = Config.neuralControlFollowMaxDistance;
        if (distance < 0.5D || distance > maxDistance) {
            throw new LuaException(
                "Neural Control follow distance " + format(distance)
                    + " is outside [0.5, "
                    + format(maxDistance)
                    + "]");
        }
        Entity actor = resolveAuthorizedActor();
        if (!(actor instanceof EntityLiving)) {
            reject("Neural Control follow requires an EntityLiving host", "follow-host");
        }
        requireEnabled(
            Config.neuralControlMovementControlEnabled,
            "Neural Control movement control is disabled in server configuration",
            "movement-disabled");
        EntityLiving host = (EntityLiving) actor;
        EntityLivingBase targetEntity = resolveNamedOrEntityTarget(host, target, "follow");
        if (targetEntity == null) {
            return false;
        }
        long now = currentTick();
        checkActionBudget(now);
        clearFollowGuard();
        restoreNavigationOverride();
        followHost = host;
        followTarget = targetEntity;
        followDistance = distance;
        followNextRepathTick = 0L;
        navigationOverrideHost = host;
        recordAction(now);
        auditAction("follow", describeEntity(targetEntity) + " distance=" + format(distance));
        return true;
    }

    synchronized boolean followFlexible(Object target, Double distance) throws LuaException {
        return follow(target, distance == null ? 2.0D : distance.doubleValue());
    }

    public synchronized boolean guard(double radius) throws LuaException {
        return guard(0.0D, 0.0D, 0.0D, radius);
    }

    public synchronized boolean guard(double x, double y, double z, double radius) throws LuaException {
        requireFinite(x, "x");
        requireFinite(y, "y");
        requireFinite(z, "z");
        requireFinite(radius, "radius");
        validateTargetOffset(x, y, z, "guard");
        double maxRadius = Config.neuralControlGuardMaxRadius;
        if (radius < 1.0D || radius > maxRadius) {
            throw new LuaException(
                "Neural Control guard radius " + format(radius) + " is outside [1, " + format(maxRadius) + "]");
        }
        Entity actor = resolveAuthorizedActor();
        if (!(actor instanceof EntityLiving)) {
            reject("Neural Control guard requires an EntityLiving host", "guard-host");
        }
        requireEnabled(
            Config.neuralControlMovementControlEnabled,
            "Neural Control movement control is disabled in server configuration",
            "movement-disabled");
        EntityLiving host = (EntityLiving) actor;
        double anchorX = host.posX + x;
        double anchorY = host.posY + y;
        double anchorZ = host.posZ + z;
        if (!isFinite(anchorX) || !isFinite(anchorY) || !isFinite(anchorZ)) {
            throw new LuaException("Neural Control guard anchor must be finite");
        }
        if (!canModifyBlock(
            resolveProtectionPlayer(host),
            host.worldObj,
            (int) Math.floor(anchorX),
            (int) Math.floor(anchorY),
            (int) Math.floor(anchorZ))) {
            reject("Neural Control guard anchor is protected", "guard-protected");
        }
        long now = currentTick();
        checkActionBudget(now);
        clearFollowGuard();
        restoreNavigationOverride();
        guardHost = host;
        guardAnchorX = anchorX;
        guardAnchorY = anchorY;
        guardAnchorZ = anchorZ;
        guardRadius = radius;
        guardNextRepathTick = 0L;
        navigationOverrideHost = host;
        recordAction(now);
        auditAction("guard", format(anchorX) + "," + format(anchorY) + "," + format(anchorZ) + " r=" + format(radius));
        return true;
    }

    synchronized boolean guardFlexible(Double first, Double second, Double third, Double fourth) throws LuaException {
        if (first == null) {
            throw new LuaException("Neural Control guard requires a radius or x, y, z, radius arguments");
        }
        if (second == null && third == null && fourth == null) {
            return guard(first.doubleValue());
        }
        if (second != null && third != null && fourth != null) {
            return guard(first.doubleValue(), second.doubleValue(), third.doubleValue(), fourth.doubleValue());
        }
        throw new LuaException("Neural Control guard requires either guard(radius) or guard(x, y, z, radius)");
    }

    public synchronized boolean sneak(boolean sneaking) throws LuaException {
        return setSneakOrSprint(true, sneaking);
    }

    public synchronized boolean sprint(boolean sprinting) throws LuaException {
        return setSneakOrSprint(false, sprinting);
    }

    private boolean setSneakOrSprint(boolean sneaking, boolean value) throws LuaException {
        Entity actor = resolveAuthorizedActor();
        if (!(actor instanceof EntityLivingBase)) {
            reject(
                "Neural Control " + (sneaking ? "sneak" : "sprint") + " requires an EntityLivingBase host",
                (sneaking ? "sneak" : "sprint") + "-host");
        }
        requireEnabled(
            Config.neuralControlMovementControlEnabled,
            "Neural Control movement control is disabled in server configuration",
            "movement-disabled");
        EntityLivingBase host = (EntityLivingBase) actor;
        long now = currentTick();
        checkActionBudget(now);
        if (sneaking) {
            if (!sneakingOverrideActive || sneakingOverrideHost != host) {
                restoreSneakingOverride();
                sneakingOverrideHost = host;
                sneakingOverrideActive = true;
                sneakingPrevious = host.isSneaking();
            }
            host.setSneaking(value);
        } else {
            if (!sprintingOverrideActive || sprintingOverrideHost != host) {
                restoreSprintingOverride();
                sprintingOverrideHost = host;
                sprintingOverrideActive = true;
                sprintingPrevious = host.isSprinting();
            }
            host.setSprinting(value);
        }
        recordAction(now);
        auditAction(sneaking ? "sneak" : "sprint", String.valueOf(value));
        return true;
    }

    public synchronized boolean mount(int entityId) throws LuaException {
        Entity actor = resolveAuthorizedActor();
        requireEnabled(
            Config.neuralControlMovementControlEnabled,
            "Neural Control movement control is disabled in server configuration",
            "movement-disabled");
        World world = actor.worldObj;
        if (world == null) {
            return false;
        }
        Entity target = world.getEntityByID(entityId);
        if (target == null || target == actor || target.isDead || target.worldObj != world) {
            return false;
        }
        double range = Config.neuralControlTargetRange;
        if (distanceSq(actor, target) > range * range + 1.0E-6D) {
            return false;
        }
        if (target.riddenByEntity != null && target.riddenByEntity != actor) {
            return false;
        }
        long now = currentTick();
        checkActionBudget(now);
        actor.mountEntity(target);
        actor.velocityChanged = true;
        recordAction(now);
        auditAction("mount", String.valueOf(entityId));
        return true;
    }

    public synchronized boolean dismount() throws LuaException {
        Entity actor = resolveAuthorizedActor();
        requireEnabled(
            Config.neuralControlMovementControlEnabled,
            "Neural Control movement control is disabled in server configuration",
            "movement-disabled");
        Entity vehicle = actor.ridingEntity;
        if (vehicle == null) {
            return false;
        }
        long now = currentTick();
        checkActionBudget(now);
        actor.mountEntity(null);
        actor.velocityChanged = true;
        recordAction(now);
        auditAction("dismount", String.valueOf(vehicle.getEntityId()));
        return true;
    }

    // K5b combat, entity and vitals actions.
    public synchronized boolean attack(Object target) throws LuaException {
        Entity actor = resolveAuthorizedActor();
        if (!(actor instanceof EntityLivingBase)) {
            reject("Neural Control attack requires an EntityLivingBase host", "attack-host");
        }
        requireEnabled(
            Config.neuralControlCombatControlEnabled,
            "Neural Control combat control is disabled in server configuration",
            "combat-disabled");
        EntityLivingBase host = (EntityLivingBase) actor;
        EntityLivingBase targetEntity = resolveNamedOrEntityTarget(host, target, "attack");
        if (targetEntity == null) {
            return false;
        }
        double reach = host instanceof EntityPlayer ? 4.5D : 3.0D;
        if (distanceSq(host, targetEntity) > reach * reach + 1.0E-6D) {
            return false;
        }
        if (!isSwingTargetAllowed(host, targetEntity)) {
            return false;
        }
        long now = currentTick();
        checkActionBudget(now);
        host.swingItem();
        if (host instanceof EntityPlayer) {
            ((EntityPlayer) host).attackTargetEntityWithCurrentItem(targetEntity);
        } else {
            float damage = mobSwingDamage(host, targetEntity);
            if (targetEntity.attackEntityFrom(DamageSource.causeMobDamage(host), damage)) {
                damageHeldItem(host);
            }
        }
        recordAction(now);
        auditAction("attack", describeEntity(targetEntity));
        return true;
    }

    public synchronized boolean ignite(int seconds) throws LuaException {
        if (seconds < 1 || seconds > 60) {
            throw new LuaException("Neural Control ignite seconds " + seconds + " is outside [1, 60]");
        }
        Entity actor = resolveAuthorizedActor();
        requireEnabled(
            Config.neuralControlCombatControlEnabled,
            "Neural Control combat control is disabled in server configuration",
            "combat-disabled");
        long now = currentTick();
        checkActionBudget(now);
        actor.setFire(seconds * 20);
        recordAction(now);
        auditAction("ignite", "seconds=" + seconds);
        return true;
    }

    public synchronized boolean extinguish() throws LuaException {
        Entity actor = resolveAuthorizedActor();
        requireEnabled(
            Config.neuralControlCombatControlEnabled,
            "Neural Control combat control is disabled in server configuration",
            "combat-disabled");
        long now = currentTick();
        checkActionBudget(now);
        actor.extinguish();
        recordAction(now);
        auditAction("extinguish", describeEntity(actor));
        return true;
    }

    public synchronized boolean damage(double amount) throws LuaException {
        validateVitalsAmount(amount, "damage");
        Entity actor = resolveAuthorizedActor();
        if (!(actor instanceof EntityLivingBase)) {
            reject("Neural Control damage requires an EntityLivingBase host", "damage-host");
        }
        requireEnabled(
            Config.neuralControlVitalsEnabled,
            "Neural Control vitals control is disabled in server configuration",
            "vitals-disabled");
        long now = currentTick();
        checkActionBudget(now);
        boolean applied = ((EntityLivingBase) actor).attackEntityFrom(DamageSource.generic, (float) amount);
        if (!applied) {
            return false;
        }
        recordAction(now);
        auditAction("damage", "amount=" + format(amount));
        return true;
    }

    public synchronized boolean heal(double amount) throws LuaException {
        validateVitalsAmount(amount, "heal");
        Entity actor = resolveAuthorizedActor();
        if (!(actor instanceof EntityLivingBase)) {
            reject("Neural Control heal requires an EntityLivingBase host", "heal-host");
        }
        requireEnabled(
            Config.neuralControlVitalsEnabled,
            "Neural Control vitals control is disabled in server configuration",
            "vitals-disabled");
        long now = currentTick();
        checkActionBudget(now);
        ((EntityLivingBase) actor).heal((float) amount);
        recordAction(now);
        auditAction("heal", "amount=" + format(amount));
        return true;
    }

    // K5b capability actions (committed vanilla state changes via NeuralControlCapabilityHandlers).
    public synchronized boolean sit(boolean sitting) throws LuaException {
        return applyCapabilityAction(
            "sit",
            "sitting=" + sitting,
            host -> NeuralControlCapabilityHandlers.sit(host, sitting));
    }

    public synchronized boolean love() throws LuaException {
        return applyCapabilityAction(
            "love",
            "love",
            host -> NeuralControlCapabilityHandlers.love(host, resolveProtectionPlayer(host)));
    }

    public synchronized boolean endLove() throws LuaException {
        return applyCapabilityAction("endLove", "endLove", NeuralControlCapabilityHandlers::endLove);
    }

    public synchronized boolean setBaby(boolean baby) throws LuaException {
        return applyCapabilityAction(
            "setBaby",
            "baby=" + baby,
            host -> NeuralControlCapabilityHandlers.setBaby(host, baby));
    }

    public synchronized boolean grow() throws LuaException {
        return applyCapabilityAction("grow", "grow", NeuralControlCapabilityHandlers::grow);
    }

    public synchronized boolean shear() throws LuaException {
        return applyCapabilityAction("shear", "shear", NeuralControlCapabilityHandlers::shear);
    }

    public synchronized boolean setAngry(boolean angry) throws LuaException {
        return applyCapabilityAction(
            "setAngry",
            "angry=" + angry,
            host -> NeuralControlCapabilityHandlers.setAngry(host, angry));
    }

    public synchronized boolean setPowered(boolean powered) throws LuaException {
        return applyCapabilityAction(
            "setPowered",
            "powered=" + powered,
            host -> NeuralControlCapabilityHandlers.setPowered(host, powered));
    }

    public synchronized boolean setPersistent(boolean persistent) throws LuaException {
        return applyCapabilityAction(
            "setPersistent",
            "persistent=" + persistent,
            host -> NeuralControlCapabilityHandlers.setPersistent(host, persistent));
    }

    private interface CapabilityAction {

        boolean run(EntityLivingBase host) throws LuaException;
    }

    private boolean applyCapabilityAction(String action, String detail, CapabilityAction call) throws LuaException {
        Entity actor = resolveAuthorizedActor();
        if (!(actor instanceof EntityLivingBase)) {
            reject("Neural Control " + action + " requires a living EntityLivingBase host", action + "-host");
        }
        requireEnabled(
            Config.neuralControlCapabilitiesEnabled,
            "Neural Control capabilities are disabled in server configuration",
            "capabilities-disabled");
        long now = currentTick();
        checkActionBudget(now);
        boolean applied;
        try {
            applied = call.run((EntityLivingBase) actor);
        } catch (LuaException e) {
            auditDenied(action + "-host");
            throw e;
        }
        if (applied) {
            recordAction(now);
            auditAction(action, detail);
        }
        return applied;
    }

    private void validateVitalsAmount(double amount, String action) throws LuaException {
        requireFinite(amount, "amount");
        double max = Config.neuralControlVitalsMaxAmount;
        if (amount <= 0.0D || amount > max) {
            throw new LuaException(
                "Neural Control " + action + " amount " + format(amount) + " is outside (0, " + format(max) + "]");
        }
    }

    private static int equipmentSlotIndex(String slot) {
        if ("held".equals(slot)) {
            return 0;
        }
        if ("feet".equals(slot)) {
            return 1;
        }
        if ("legs".equals(slot)) {
            return 2;
        }
        if ("chest".equals(slot)) {
            return 3;
        }
        if ("head".equals(slot)) {
            return 4;
        }
        return -1;
    }

    private boolean resolveHostAIEnabled(Entity actor) {
        if (!(actor instanceof EntityLiving)) {
            return false;
        }
        if (aiDisabledEntity == actor) {
            return false;
        }
        Class<?> type = actor.getClass();
        while (type != null && type != Object.class) {
            try {
                Method method = type.getDeclaredMethod("isAIEnabled");
                method.setAccessible(true);
                Object value = method.invoke(actor);
                return value instanceof Boolean && ((Boolean) value).booleanValue();
            } catch (NoSuchMethodException ignored) {
                type = type.getSuperclass();
            } catch (ReflectiveOperationException | RuntimeException e) {
                return false;
            }
        }
        return false;
    }

    private EntityLivingBase resolveNamedOrEntityTarget(Entity host, Object spec, String action) throws LuaException {
        if (spec instanceof String) {
            String name = ((String) spec).trim();
            if (name.isEmpty()) {
                throw new LuaException("Neural Control " + action + " player name must not be empty");
            }
            return findNamedTarget(host, name);
        }
        if (spec instanceof Number) {
            double numeric = ((Number) spec).doubleValue();
            if (!isFinite(numeric) || numeric != Math.rint(numeric)
                || numeric < Integer.MIN_VALUE
                || numeric > Integer.MAX_VALUE) {
                throw new LuaException("Neural Control " + action + " entity id must be an integer");
            }
            World world = host == null ? null : host.worldObj;
            if (world == null) {
                return null;
            }
            Entity candidate = world.getEntityByID((int) numeric);
            if (!(candidate instanceof EntityLivingBase)) {
                return null;
            }
            EntityLivingBase living = (EntityLivingBase) candidate;
            return isValidTarget(host, living, Config.neuralControlTargetRange) ? living : null;
        }
        throw new LuaException("Neural Control " + action + " requires a player name string or numeric entity id");
    }

    private void applyLookRotation(EntityLivingBase living, float yawF, float pitchF) {
        living.rotationYaw = yawF;
        living.rotationPitch = pitchF;
        if (!(living instanceof EntityPlayer)) {
            living.rotationYawHead = yawF;
        }
        if (living instanceof EntityPlayerMP) {
            EntityPlayerMP playerMP = (EntityPlayerMP) living;
            if (playerMP.playerNetServerHandler != null) {
                try {
                    playerMP.playerNetServerHandler
                        .setPlayerLocation(playerMP.posX, playerMP.posY, playerMP.posZ, yawF, pitchF);
                } catch (RuntimeException e) {
                    FuzziPeripherals.LOG
                        .warn("Neural Control look client rotation sync failed; fields were updated", e);
                }
            }
        }
    }

    private void tickFollowGuard(long now) {
        if (!Config.neuralControlMovementControlEnabled) {
            clearFollowGuard();
            restoreNavigationOverride();
            return;
        }
        NeuralModuleContext current = context;
        if (current == null || !current.isActive()) {
            clearFollowGuard();
            return;
        }
        if (followHost != null) {
            EntityLiving host = followHost;
            if (host.isDead || host.worldObj == null
                || followTarget == null
                || followTarget.isDead
                || followTarget.worldObj != host.worldObj) {
                clearFollowGuard();
                restoreNavigationOverride();
                return;
            }
            PathNavigate navigator = host.getNavigator();
            if (navigator == null) {
                clearFollowGuard();
                return;
            }
            double distanceSq = distanceSq(host, followTarget);
            if (distanceSq <= followDistance * followDistance) {
                if (now >= followNextRepathTick) {
                    navigator.clearPathEntity();
                    followNextRepathTick = now + 5L;
                }
            } else if (now >= followNextRepathTick) {
                PathEntity path = navigator.getPathToXYZ(followTarget.posX, followTarget.posY, followTarget.posZ);
                if (path != null && !path.isFinished()) {
                    navigator.setPath(path, 1.0D);
                }
                followNextRepathTick = now + 10L;
            }
        }
        if (guardHost != null) {
            EntityLiving host = guardHost;
            if (host.isDead || host.worldObj == null) {
                clearFollowGuard();
                restoreNavigationOverride();
                return;
            }
            PathNavigate navigator = host.getNavigator();
            if (navigator == null) {
                clearFollowGuard();
                return;
            }
            double dx = host.posX - guardAnchorX;
            double dy = host.posY - guardAnchorY;
            double dz = host.posZ - guardAnchorZ;
            double distanceSq = dx * dx + dy * dy + dz * dz;
            if (distanceSq > guardRadius * guardRadius) {
                if (now >= guardNextRepathTick) {
                    PathEntity path = navigator.getPathToXYZ(guardAnchorX, guardAnchorY, guardAnchorZ);
                    if (path != null && !path.isFinished()) {
                        navigator.setPath(path, 1.0D);
                    }
                    guardNextRepathTick = now + 10L;
                }
            } else if (now >= guardNextRepathTick) {
                navigator.clearPathEntity();
                guardNextRepathTick = now + 5L;
            }
        }
    }

    private void clearFollowGuard() {
        followHost = null;
        followTarget = null;
        followDistance = 2.0D;
        followNextRepathTick = 0L;
        guardHost = null;
        guardAnchorX = 0.0D;
        guardAnchorY = 0.0D;
        guardAnchorZ = 0.0D;
        guardRadius = 8.0D;
        guardNextRepathTick = 0L;
    }

    private void restoreSneakingOverride() {
        EntityLivingBase host = sneakingOverrideHost;
        boolean active = sneakingOverrideActive;
        boolean previous = sneakingPrevious;
        sneakingOverrideHost = null;
        sneakingOverrideActive = false;
        sneakingPrevious = false;
        if (host == null || !active) {
            return;
        }
        try {
            host.setSneaking(previous);
        } catch (RuntimeException e) {
            FuzziPeripherals.LOG.warn("Neural Control sneak override cleanup failed", e);
        }
    }

    private void restoreSprintingOverride() {
        EntityLivingBase host = sprintingOverrideHost;
        boolean active = sprintingOverrideActive;
        boolean previous = sprintingPrevious;
        sprintingOverrideHost = null;
        sprintingOverrideActive = false;
        sprintingPrevious = false;
        if (host == null || !active) {
            return;
        }
        try {
            host.setSprinting(previous);
        } catch (RuntimeException e) {
            FuzziPeripherals.LOG.warn("Neural Control sprint override cleanup failed", e);
        }
    }

    private void restoreSneakSprintOverrides() {
        restoreSneakingOverride();
        restoreSprintingOverride();
    }

    private boolean applyTarget(Object first, Double y, Double z, boolean requireEntityLiving, String action)
        throws LuaException {
        final boolean nameForm;
        final String playerName;
        final double x;
        final double offsetY;
        final double offsetZ;
        if (y == null && z == null) {
            if (!(first instanceof String)) {
                throw new LuaException(
                    "Neural Control " + action + " requires a player name or relative x, y, z coordinates");
            }
            playerName = ((String) first).trim();
            if (playerName.isEmpty()) {
                throw new LuaException("Neural Control " + action + " player name must not be empty");
            }
            nameForm = true;
            x = 0.0D;
            offsetY = 0.0D;
            offsetZ = 0.0D;
        } else {
            if (!(first instanceof Number) || y == null || z == null) {
                throw new LuaException(
                    "Neural Control " + action + " coordinates require numeric x, y, and z arguments");
            }
            x = ((Number) first).doubleValue();
            offsetY = y.doubleValue();
            offsetZ = z.doubleValue();
            requireFinite(x, "x");
            requireFinite(offsetY, "y");
            requireFinite(offsetZ, "z");
            validateTargetOffset(x, offsetY, offsetZ, action);
            nameForm = false;
            playerName = null;
        }
        Entity actor = resolveAuthorizedActor();
        if (requireEntityLiving) {
            if (!(actor instanceof EntityLiving)) {
                reject("Neural Control " + action + " requires an EntityLiving host", action + "-host");
            }
        } else if (!(actor instanceof EntityLivingBase)) {
            reject("Neural Control " + action + " requires an EntityLivingBase host", action + "-host");
        }
        requireEnabled(
            Config.neuralControlTargetingEnabled,
            "Neural Control targeting is disabled in server configuration",
            "targeting-disabled");
        EntityLivingBase target = nameForm ? findNamedTarget(actor, playerName)
            : findCoordinateTarget(actor, x, offsetY, offsetZ);
        if (target == null) {
            return false;
        }
        long now = currentTick();
        checkActionBudget(now);
        applyTargetOverride((EntityLivingBase) actor, target);
        recordAction(now);
        auditAction(action, nameForm ? playerName : format(x) + "," + format(offsetY) + "," + format(offsetZ));
        return true;
    }

    private void validateTargetOffset(double x, double y, double z, String action) throws LuaException {
        double range = Config.neuralControlTargetRange;
        if (Math.abs(x) > range || Math.abs(y) > range || Math.abs(z) > range) {
            throw new LuaException(
                "Neural Control " + action + " offsets must be within [-" + format(range) + ", " + format(range) + "]");
        }
        double magnitude = Math.sqrt(x * x + y * y + z * z);
        if (magnitude > range) {
            throw new LuaException(
                "Neural Control " + action
                    + " offset magnitude "
                    + format(magnitude)
                    + " exceeds the maximum range "
                    + format(range));
        }
    }

    private EntityLivingBase findNamedTarget(Entity host, String playerName) {
        List<EntityLivingBase> candidates = nearbyLivingEntities(host);
        double range = Config.neuralControlTargetRange;
        EntityLivingBase best = null;
        double bestDistance = Double.MAX_VALUE;
        for (EntityLivingBase candidate : candidates) {
            if (!isValidTarget(host, candidate, range)) {
                continue;
            }
            String candidateName = entityName(candidate);
            if (candidateName == null || !candidateName.equalsIgnoreCase(playerName)) {
                continue;
            }
            double distance = distanceSq(host, candidate);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = candidate;
            }
        }
        return best;
    }

    private EntityLivingBase findCoordinateTarget(Entity host, double x, double y, double z) {
        double targetX = host.posX + x;
        double targetY = host.posY + y;
        double targetZ = host.posZ + z;
        double range = Config.neuralControlTargetRange;
        List<EntityLivingBase> candidates = nearbyLivingEntities(host);
        EntityLivingBase best = null;
        double bestDistance = Double.MAX_VALUE;
        for (EntityLivingBase candidate : candidates) {
            if (!isValidTarget(host, candidate, range)) {
                continue;
            }
            double dx = candidate.posX - targetX;
            double dy = candidate.posY - targetY;
            double dz = candidate.posZ - targetZ;
            double distance = dx * dx + dy * dy + dz * dz;
            if (distance < bestDistance) {
                bestDistance = distance;
                best = candidate;
            }
        }
        return best;
    }

    private List<EntityLivingBase> nearbyLivingEntities(Entity host) {
        List<EntityLivingBase> result = new ArrayList<>();
        World world = host == null ? null : host.worldObj;
        if (world == null) {
            return result;
        }
        double range = Config.neuralControlTargetRange;
        AxisAlignedBB box = AxisAlignedBB.getBoundingBox(
            host.posX - range,
            host.posY - range,
            host.posZ - range,
            host.posX + range,
            host.posY + range,
            host.posZ + range);
        try {
            List<?> found = world.getEntitiesWithinAABB(EntityLivingBase.class, box);
            addLivingCandidates(found, result);
        } catch (RuntimeException ignored) {
            // Fall through to the direct world lists below.
        }
        try {
            addLivingCandidates(world.playerEntities, result);
        } catch (RuntimeException ignored) {
            // Optional world list is unavailable.
        }
        try {
            addLivingCandidates(world.loadedEntityList, result);
        } catch (RuntimeException ignored) {
            // Optional world list is unavailable.
        }
        return result;
    }

    private static void addLivingCandidates(List<?> entities, List<EntityLivingBase> result) {
        if (entities == null) {
            return;
        }
        for (Object object : entities) {
            if (object instanceof EntityLivingBase && !result.contains(object)) {
                result.add((EntityLivingBase) object);
            }
        }
    }

    private static boolean isValidTarget(Entity host, EntityLivingBase candidate, double range) {
        if (candidate == null || candidate == host || candidate.isDead) {
            return false;
        }
        if (host.worldObj == null || candidate.worldObj != host.worldObj) {
            return false;
        }
        if (!hasLineOfSight(host, candidate)) {
            return false;
        }
        double dx = candidate.posX - host.posX;
        double dy = candidate.posY - host.posY;
        double dz = candidate.posZ - host.posZ;
        return dx * dx + dy * dy + dz * dz <= range * range + 1.0E-6D;
    }

    private static boolean hasLineOfSight(Entity host, Entity target) {
        if (host == null || target == null || host.worldObj == null) {
            return false;
        }
        try {
            Vec3 start = Vec3.createVectorHelper(host.posX, host.posY + host.getEyeHeight(), host.posZ);
            Vec3 end = Vec3.createVectorHelper(target.posX, target.posY + target.getEyeHeight(), target.posZ);
            MovingObjectPosition hit = host.worldObj.rayTraceBlocks(start, end, false);
            return hit == null || hit.typeOfHit == MovingObjectPosition.MovingObjectType.MISS
                || hit.entityHit == target;
        } catch (RuntimeException e) {
            return false;
        }
    }

    private EntityPlayer resolveProtectionPlayer(Entity actor) {
        if (actor instanceof EntityPlayer) {
            return (EntityPlayer) actor;
        }
        NeuralModuleContext current = context;
        if (current == null || current.getOwnerId() == null) {
            return null;
        }
        try {
            return NeuralHostManager.onlineOwner(UUID.fromString(current.getOwnerId()));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static boolean canModifyBlock(EntityPlayer player, World world, int x, int y, int z) {
        if (player == null || !(world instanceof WorldServer)) {
            return true;
        }
        try {
            if (!world.canMineBlock(player, x, y, z)) {
                return false;
            }
            return !ComputerCraft.turtlesObeyBlockProtection || ComputerCraft.isBlockEditable(world, x, y, z, player);
        } catch (RuntimeException e) {
            return false;
        }
    }

    private static double distanceSq(Entity first, Entity second) {
        double dx = second.posX - first.posX;
        double dy = second.posY - first.posY;
        double dz = second.posZ - first.posZ;
        return dx * dx + dy * dy + dz * dz;
    }

    private static String entityName(EntityLivingBase entity) {
        try {
            String name = entity.getCommandSenderName();
            if (name != null && !name.trim()
                .isEmpty()) {
                return name;
            }
        } catch (RuntimeException ignored) {
            // Try the player profile as a fallback below.
        }
        if (entity instanceof EntityPlayer) {
            try {
                EntityPlayer player = (EntityPlayer) entity;
                if (player.getGameProfile() != null) {
                    String name = player.getGameProfile()
                        .getName();
                    if (name != null && !name.trim()
                        .isEmpty()) {
                        return name;
                    }
                }
            } catch (RuntimeException ignored) {
                // No stable player name is available.
            }
        }
        return null;
    }

    private void applyTargetOverride(EntityLivingBase host, EntityLivingBase target) {
        if (host instanceof EntityLiving) {
            ((EntityLiving) host).setAttackTarget(target);
        }
        if (host instanceof EntityCreature) {
            ((EntityCreature) host).setTarget(target);
        }
        host.setRevengeTarget(target);
        targetOverrideHost = host;
        targetOverrideTarget = target;
    }

    private void spawnSkeletonArrow(EntitySkeleton skeleton, double potency) {
        World world = skeleton.worldObj;
        EntityArrow arrow = new EntityArrow(world, skeleton, (float) potency);
        double difficultyDamage = 0.0D;
        if (world.difficultySetting != null) {
            difficultyDamage = world.difficultySetting.getDifficultyId() * 0.11D;
        }
        arrow.setDamage(potency * 2.0D + difficultyDamage);
        if (skeleton.getSkeletonType() == 1) {
            arrow.setFire(100);
        }
        skeleton.playSound("random.bow", 1.0F, 1.0F);
        world.spawnEntityInWorld(arrow);
    }

    private void spawnBlazeFireball(EntityBlaze blaze, double yaw, double pitch) {
        double[] direction = direction(yaw, pitch);
        World world = blaze.worldObj;
        EntitySmallFireball fireball = new EntitySmallFireball(world, blaze, direction[0], direction[1], direction[2]);
        fireball.posY = blaze.posY + blaze.height / 2.0D + 0.5D;
        world.spawnEntityInWorld(fireball);
    }

    private void spawnWitchPotion(EntityWitch witch, double potency) {
        World world = witch.worldObj;
        EntityPotion potion = new EntityPotion(world, witch, 32732);
        double[] direction = direction(witch.rotationYaw, witch.rotationPitch);
        float speed = 0.75F * (float) Math.sqrt(potency);
        potion.setThrowableHeading(direction[0], direction[1], direction[2], speed, 1.0F);
        world.spawnEntityInWorld(potion);
    }

    private void spawnGhastFireball(EntityGhast ghast, double potency) {
        World world = ghast.worldObj;
        if (world == null) {
            return;
        }
        double[] dir = direction(ghast.rotationYaw, ghast.rotationPitch);
        EntityLargeFireball fireball = new EntityLargeFireball(
            world,
            ghast,
            dir[0] * potency,
            dir[1] * potency,
            dir[2] * potency);
        fireball.posY = ghast.posY + ghast.height * 0.5D;
        try {
            ghast.playSound("mob.ghast.fireball", 1.0F, 1.0F);
        } catch (RuntimeException ignored) {
            // Fireball sound is cosmetic.
        }
        world.spawnEntityInWorld(fireball);
    }

    private void spawnSnowmanSnowball(EntitySnowman snowman, double potency) {
        World world = snowman.worldObj;
        if (world == null) {
            return;
        }
        double[] dir = direction(snowman.rotationYaw, snowman.rotationPitch);
        EntitySnowball snowball = new EntitySnowball(world, snowman);
        float speed = 1.6F * (float) Math.sqrt(potency);
        snowball.setThrowableHeading(dir[0], dir[1], dir[2], speed, 1.0F);
        try {
            snowman.playSound("random.bow", 1.0F, 1.0F);
        } catch (RuntimeException ignored) {
            // Snowball sound is cosmetic.
        }
        world.spawnEntityInWorld(snowball);
    }

    private static double[] direction(double yaw, double pitch) {
        double yawRadians = Math.toRadians(normalizeYaw(yaw));
        double pitchRadians = Math.toRadians(pitch);
        double horizontal = Math.cos(pitchRadians);
        return new double[] { -Math.sin(yawRadians) * horizontal, -Math.sin(pitchRadians),
            Math.cos(yawRadians) * horizontal };
    }

    private void applyAiDisable(EntityLiving living) {
        EntityAIBase blocker = new ObedienceAI();
        try {
            if (living.tasks != null) {
                living.tasks.addTask(0, blocker);
            }
            if (living.targetTasks != null) {
                living.targetTasks.addTask(0, blocker);
            }
        } catch (RuntimeException e) {
            FuzziPeripherals.LOG.warn("Neural Control disableAI could not add the obedience task", e);
        }
        Field lookField = lookHelperField();
        if (lookField != null) {
            try {
                originalLookHelper = lookField.get(living);
                lookField.set(living, new NoOpLookHelper(living));
                lookHelperReplaced = true;
            } catch (ReflectiveOperationException | RuntimeException e) {
                originalLookHelper = null;
                lookHelperReplaced = false;
                FuzziPeripherals.LOG.warn("Neural Control disableAI could not replace the look helper", e);
            }
        }
        try {
            PathNavigate navigator = living.getNavigator();
            if (navigator != null) {
                navigator.clearPathEntity();
            }
        } catch (RuntimeException e) {
            FuzziPeripherals.LOG.warn("Neural Control disableAI could not clear navigation", e);
        }
        try {
            living.setAttackTarget(null);
            living.setRevengeTarget(null);
            if (living instanceof EntityCreature) {
                ((EntityCreature) living).setTarget(null);
            }
        } catch (RuntimeException e) {
            FuzziPeripherals.LOG.warn("Neural Control disableAI could not clear the attack target", e);
        }
        aiDisabledEntity = living;
        aiBlocker = blocker;
    }

    private void restoreAiDisable() {
        EntityLiving living = aiDisabledEntity;
        EntityAIBase blocker = aiBlocker;
        Object savedLookHelper = originalLookHelper;
        boolean replaced = lookHelperReplaced;
        aiDisabledEntity = null;
        aiBlocker = null;
        originalLookHelper = null;
        lookHelperReplaced = false;
        if (living == null) {
            return;
        }
        if (blocker != null) {
            try {
                if (living.tasks != null) {
                    living.tasks.removeTask(blocker);
                }
            } catch (RuntimeException e) {
                FuzziPeripherals.LOG.warn("Neural Control enableAI could not remove the obedience task", e);
            }
            try {
                if (living.targetTasks != null) {
                    living.targetTasks.removeTask(blocker);
                }
            } catch (RuntimeException e) {
                FuzziPeripherals.LOG.warn("Neural Control enableAI could not remove the target obedience task", e);
            }
        }
        if (replaced) {
            Field lookField = lookHelperField();
            if (lookField != null) {
                try {
                    lookField.set(living, savedLookHelper);
                } catch (ReflectiveOperationException | RuntimeException e) {
                    FuzziPeripherals.LOG.warn("Neural Control enableAI could not restore the look helper", e);
                }
            }
        }
    }

    private void restoreTargetOverride() {
        EntityLivingBase host = targetOverrideHost;
        targetOverrideHost = null;
        targetOverrideTarget = null;
        if (host == null) {
            return;
        }
        try {
            if (host instanceof EntityLiving) {
                ((EntityLiving) host).setAttackTarget(null);
            }
        } catch (RuntimeException e) {
            FuzziPeripherals.LOG.warn("Neural Control target override cleanup failed for attack target", e);
        }
        try {
            if (host instanceof EntityCreature) {
                ((EntityCreature) host).setTarget(null);
            }
        } catch (RuntimeException e) {
            FuzziPeripherals.LOG.warn("Neural Control target override cleanup failed for creature target", e);
        }
        try {
            host.setRevengeTarget(null);
        } catch (RuntimeException e) {
            FuzziPeripherals.LOG.warn("Neural Control target override cleanup failed for revenge target", e);
        }
    }

    private void restoreNavigationOverride() {
        EntityLiving host = navigationOverrideHost;
        navigationOverrideHost = null;
        if (host == null) {
            return;
        }
        try {
            PathNavigate navigator = host.getNavigator();
            if (navigator != null) {
                navigator.clearPathEntity();
            }
        } catch (RuntimeException e) {
            FuzziPeripherals.LOG.warn("Neural Control navigation override cleanup failed", e);
        }
    }

    private void restoreJumpingOverride() {
        EntityLivingBase host = jumpingOverrideHost;
        boolean active = jumpingOverrideActive;
        jumpingOverrideHost = null;
        jumpingOverrideActive = false;
        jumpingState = false;
        if (host == null || !active) {
            return;
        }
        try {
            host.setJumping(false);
        } catch (RuntimeException e) {
            FuzziPeripherals.LOG.warn("Neural Control jumping override cleanup failed", e);
        }
    }

    private void restoreRuntimeOverrides() {
        restoreAiDisable();
        restoreTargetOverride();
        clearFollowGuard();
        restoreNavigationOverride();
        restoreJumpingOverride();
        restoreSneakSprintOverrides();
    }

    private static Field lookHelperField() {
        try {
            Field field = EntityLiving.class.getDeclaredField("lookHelper");
            field.setAccessible(true);
            return field;
        } catch (NoSuchFieldException ignored) {
            // Fall back to a type scan so obfuscated field names still resolve.
        } catch (RuntimeException e) {
            return null;
        }
        for (Field field : EntityLiving.class.getDeclaredFields()) {
            if (EntityLookHelper.class.isAssignableFrom(field.getType())) {
                try {
                    field.setAccessible(true);
                    return field;
                } catch (RuntimeException e) {
                    return null;
                }
            }
        }
        return null;
    }

    private void validatePitch(double pitch) throws LuaException {
        int maxPitch = Config.neuralControlLookMaxPitch;
        if (Math.abs(pitch) > maxPitch) {
            throw new LuaException(
                "Pitch " + format(pitch) + " exceeds the maximum allowed pitch " + maxPitch + " degrees");
        }
    }

    private Entity resolveAuthorizedActor() throws LuaException {
        NeuralModuleContext current = context;
        if (current == null || !current.isActive()) {
            throw new LuaException("Neural Control module is no longer active");
        }
        if (!Config.neuralControlEnabled) {
            throw new LuaException("Neural Control module is disabled in server configuration");
        }
        if (!NeuralModuleItems.matchesModule(current.getModuleStack(), NeuralControlModuleDefinition.ID)) {
            throw new LuaException("Neural Control Chip module item is missing or invalid");
        }
        NeuralHost host = current.getHost();
        if (host instanceof PlayerNeuralHost) {
            return resolveAuthorizedPlayer(current);
        }
        if (host instanceof MobNeuralHost) {
            return resolveAuthorizedMob(current, (MobNeuralHost) host);
        }
        throw new LuaException("Neural Control module requires a player neural host");
    }

    private EntityPlayer resolveAuthorizedPlayer(NeuralModuleContext current) throws LuaException {
        NeuralComputer computer = current.getComputer();
        if (computer == null || computer.getID() <= 0) {
            throw new LuaException("Neural Control module has no active neural computer");
        }
        String ownerId = current.getOwnerId();
        if (ownerId == null) {
            throw new LuaException("Neural Control module has no active owner identity");
        }
        EntityPlayer wearer = wearerResolver.resolve(computer.getID());
        if (wearer == null) {
            throw new LuaException("Neural Control module has no active authorized wearer");
        }
        if (wearer.isDead || wearer.worldObj == null) {
            throw new LuaException("Neural Control module wearer is not active");
        }
        World contextWorld = current.getWorld();
        if (contextWorld != null && wearer.worldObj != contextWorld) {
            throw new LuaException("Neural Control module wearer is not in the active neural host world");
        }
        if (wearer.getUniqueID() == null || !ownerId.equals(
            wearer.getUniqueID()
                .toString())) {
            throw new LuaException("Neural Control module wearer does not match the neural host owner");
        }
        return wearer;
    }

    private Entity resolveAuthorizedMob(NeuralModuleContext current, MobNeuralHost host) throws LuaException {
        NeuralComputer computer = current.getComputer();
        if (computer == null || computer.getID() <= 0) {
            throw new LuaException("Neural Control module has no active neural computer");
        }
        String ownerId = current.getOwnerId();
        if (ownerId == null) {
            throw new LuaException("Neural Control module has no active owner identity");
        }
        if (!host.isActive()) {
            throw new LuaException("Neural Control module mob host is not active");
        }
        Entity entity = host.getEntity();
        if (entity == null) {
            throw new LuaException("Neural Control module has no active mob host entity");
        }
        if (entity.isDead || entity.worldObj == null) {
            throw new LuaException("Neural Control module mob host entity is not active");
        }
        World contextWorld = current.getWorld();
        if (contextWorld != null && entity.worldObj != contextWorld) {
            throw new LuaException("Neural Control module host entity is not in the active neural host world");
        }
        if (host.getOwnerUuid() == null || !ownerId.equals(
            host.getOwnerUuid()
                .toString())) {
            throw new LuaException("Neural Control module host owner does not match the neural host owner");
        }
        if (!MobNeuralSlot.isOwnerCompatible(entity, host.getOwnerUuid())) {
            throw new LuaException("Neural Control module host entity belongs to another player");
        }
        return entity;
    }

    private void requireEnabled(boolean enabled, String message, String reason) throws LuaException {
        if (!enabled) {
            reject(message, reason);
        }
    }

    private void reject(String message, String reason) throws LuaException {
        auditDenied(reason);
        throw new LuaException(message);
    }

    private void auditDenied(String reason) {
        UUID owner = ownerUuid(context);
        NeuralHostManager.auditDenied(owner, "neural_control", reason);
    }

    private void auditAction(String action, String detail) {
        if (!Config.neuralAuditLog) {
            return;
        }
        NeuralModuleContext current = context;
        String owner = current == null ? "null" : String.valueOf(current.getOwnerId());
        FuzziPeripherals.LOG.info("[neural] neural control action={} owner={} detail={}", action, owner, detail);
    }

    private static UUID ownerUuid(NeuralModuleContext current) {
        if (current == null || current.getOwnerId() == null) {
            return null;
        }
        try {
            return UUID.fromString(current.getOwnerId());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static String describeEntity(Entity entity) {
        return entity == null ? "null"
            : entity.getClass()
                .getSimpleName() + "@"
                + System.identityHashCode(entity);
    }

    private static ItemStack heldItemFor(EntityLivingBase host) {
        if (host instanceof EntityPlayer) {
            return heldItem((EntityPlayer) host);
        }
        if (host == null) {
            return null;
        }
        ItemStack held = host.getHeldItem();
        return held != null && held.stackSize > 0 ? held : null;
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
        int maxActions = Config.neuralControlMaxActionsPerSecond;
        if (maxActions <= 0 || actionTicks.size() >= maxActions) {
            throw new LuaException(
                "Neural Control action budget exceeded: at most " + maxActions + " actions per second");
        }
        int cooldown = Config.neuralControlActionCooldownTicks;
        if (hasLastAction && cooldown > 0 && now - lastActionTick < cooldown) {
            throw new LuaException(
                "Neural Control action cooldown active: wait " + cooldown + " ticks between actions");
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
                sendFeedback(wearer, NeuralControlFeedbackMessage.ACTION_STOP_USE, 0);
            }
        } catch (RuntimeException e) {
            FuzziPeripherals.LOG.warn("Neural Control module could not stop module-started item use safely", e);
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
            FuzziPeripherals.LOG.warn("Neural Control client feedback could not be sent", e);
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
        cancelPendingUse();
        cancelPendingMobUse();
        clearActiveDig();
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
            throw new LuaException("Neural Control " + name + " must be a finite number");
        }
    }

    private static boolean isFinite(double value) {
        return !Double.isNaN(value) && !Double.isInfinite(value);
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

    private static final class ObedienceAI extends EntityAIBase {

        private ObedienceAI() {
            setMutexBits(Integer.MAX_VALUE);
        }

        @Override
        public boolean shouldExecute() {
            return true;
        }

        @Override
        public boolean continueExecuting() {
            return true;
        }

        @Override
        public boolean isInterruptible() {
            return false;
        }
    }

    private static final class NoOpLookHelper extends EntityLookHelper {

        private NoOpLookHelper(EntityLiving entity) {
            super(entity);
        }

        @Override
        public void setLookPositionWithEntity(Entity entity, float yaw, float pitch) {}

        @Override
        public void setLookPosition(double x, double y, double z, float yaw, float pitch) {}

        @Override
        public void onUpdateLook() {}
    }
}
