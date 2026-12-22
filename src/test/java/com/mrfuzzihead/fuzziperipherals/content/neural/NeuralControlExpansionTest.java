package com.mrfuzzihead.fuzziperipherals.content.neural;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityLookHelper;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.monster.EntityBlaze;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.monster.EntityWitch;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntityPotion;
import net.minecraft.entity.projectile.EntitySmallFireball;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.pathfinding.PathEntity;
import net.minecraft.pathfinding.PathNavigate;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.mrfuzzihead.fuzziperipherals.Config;

import dan200.computercraft.api.lua.LuaException;

class NeuralControlExpansionTest {

    private static final UUID ALICE = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
    private static final UUID BOB = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");

    private final AtomicInteger nextComputerId = new AtomicInteger(2000);
    private final AtomicLong clock = new AtomicLong();

    private boolean oldKineticEnabled;
    private int oldMaxActions;
    private int oldCooldown;
    private int oldLookPitch;
    private float oldLaunchPower;
    private float oldWalkRange;
    private float oldWalkSpeed;
    private int oldUseDuration;
    private boolean oldTeleportEnabled;
    private float oldTeleportRange;
    private boolean oldExplodeEnabled;
    private boolean oldShootEnabled;
    private float oldShootMax;
    private boolean oldPropelEnabled;
    private float oldPropelMax;
    private boolean oldTargetingEnabled;
    private float oldTargetRange;
    private boolean oldSwingAttackEnabled;
    private boolean oldUseWorldInteractionEnabled;

    @BeforeEach
    void setUp() {
        oldKineticEnabled = Config.neuralControlEnabled;
        oldMaxActions = Config.neuralControlMaxActionsPerSecond;
        oldCooldown = Config.neuralControlActionCooldownTicks;
        oldLookPitch = Config.neuralControlLookMaxPitch;
        oldLaunchPower = Config.neuralControlLaunchMaxPower;
        oldWalkRange = Config.neuralControlWalkRange;
        oldWalkSpeed = Config.neuralControlWalkMaxSpeed;
        oldUseDuration = Config.neuralControlUseMaxDuration;
        oldTeleportEnabled = Config.neuralControlTeleportEnabled;
        oldTeleportRange = Config.neuralControlTeleportRange;
        oldExplodeEnabled = Config.neuralControlExplodeEnabled;
        oldShootEnabled = Config.neuralControlShootEnabled;
        oldShootMax = Config.neuralControlShootMaxPotency;
        oldPropelEnabled = Config.neuralControlPropelEnabled;
        oldPropelMax = Config.neuralControlPropelMax;
        oldTargetingEnabled = Config.neuralControlTargetingEnabled;
        oldTargetRange = Config.neuralControlTargetRange;
        oldSwingAttackEnabled = Config.neuralControlSwingAttackEnabled;
        oldUseWorldInteractionEnabled = Config.neuralControlUseWorldInteractionEnabled;

        Config.neuralControlEnabled = true;
        Config.neuralControlMaxActionsPerSecond = 20;
        Config.neuralControlActionCooldownTicks = 0;
        Config.neuralControlLookMaxPitch = 90;
        Config.neuralControlLaunchMaxPower = 1.0F;
        Config.neuralControlWalkRange = 8.0F;
        Config.neuralControlWalkMaxSpeed = 1.0F;
        Config.neuralControlUseMaxDuration = 200;
        Config.neuralControlTeleportEnabled = false;
        Config.neuralControlTeleportRange = 8.0F;
        Config.neuralControlExplodeEnabled = false;
        Config.neuralControlShootEnabled = false;
        Config.neuralControlShootMaxPotency = 1.0F;
        Config.neuralControlPropelEnabled = false;
        Config.neuralControlPropelMax = 2.0F;
        Config.neuralControlTargetingEnabled = false;
        Config.neuralControlTargetRange = 32.0F;
        Config.neuralControlSwingAttackEnabled = false;
        Config.neuralControlUseWorldInteractionEnabled = false;

        NeuralControlModuleTarget.resetTestSeams();
        NeuralControlModuleTarget.setTickSourceForTest(world -> clock.get());
    }

    @AfterEach
    void tearDown() {
        NeuralControlModuleTarget.resetTestSeams();
        Config.neuralControlEnabled = oldKineticEnabled;
        Config.neuralControlMaxActionsPerSecond = oldMaxActions;
        Config.neuralControlActionCooldownTicks = oldCooldown;
        Config.neuralControlLookMaxPitch = oldLookPitch;
        Config.neuralControlLaunchMaxPower = oldLaunchPower;
        Config.neuralControlWalkRange = oldWalkRange;
        Config.neuralControlWalkMaxSpeed = oldWalkSpeed;
        Config.neuralControlUseMaxDuration = oldUseDuration;
        Config.neuralControlTeleportEnabled = oldTeleportEnabled;
        Config.neuralControlTeleportRange = oldTeleportRange;
        Config.neuralControlExplodeEnabled = oldExplodeEnabled;
        Config.neuralControlShootEnabled = oldShootEnabled;
        Config.neuralControlShootMaxPotency = oldShootMax;
        Config.neuralControlPropelEnabled = oldPropelEnabled;
        Config.neuralControlPropelMax = oldPropelMax;
        Config.neuralControlTargetingEnabled = oldTargetingEnabled;
        Config.neuralControlTargetRange = oldTargetRange;
        Config.neuralControlSwingAttackEnabled = oldSwingAttackEnabled;
        Config.neuralControlUseWorldInteractionEnabled = oldUseWorldInteractionEnabled;
    }

    @Test
    void definitionSupportsActiveMobHostAndRejectsInvalidHosts() {
        World world = world(0);
        EntityLiving entity = mock(EntityLiving.class);
        entity.worldObj = world;
        entity.isDead = false;
        Session session = mobSession(entity, world);
        NeuralControlModuleDefinition definition = new NeuralControlModuleDefinition();

        assertTrue(definition.isSupported(session.context));
        session.context.active = false;
        assertFalse(definition.isSupported(session.context));
        session.context.active = true;

        Config.neuralControlEnabled = false;
        assertFalse(definition.isSupported(session.context));
        Config.neuralControlEnabled = true;

        session.context.ownerId = BOB.toString();
        assertFalse(definition.isSupported(session.context));
        session.context.ownerId = ALICE.toString();

        entity.isDead = true;
        assertFalse(definition.isSupported(session.context));
        entity.isDead = false;

        entity.worldObj = world(1);
        assertFalse(definition.isSupported(session.context));
        entity.worldObj = world;
        assertTrue(definition.isSupported(session.context));
    }

    @Test
    void mobHostAuthRejectsDeadWrongWorldOwnerAndInactiveHost() throws Exception {
        World world = world(0);
        EntityLiving entity = mock(EntityLiving.class);
        entity.worldObj = world;
        entity.isDead = false;
        Session session = mobSession(entity, world);

        entity.isDead = true;
        assertThrows(LuaException.class, () -> session.target.look(0.0D, 0.0D));
        entity.isDead = false;

        entity.worldObj = world(1);
        assertThrows(LuaException.class, () -> session.target.look(0.0D, 0.0D));
        entity.worldObj = world;

        session.context.ownerId = BOB.toString();
        assertThrows(LuaException.class, () -> session.target.look(0.0D, 0.0D));
        session.context.ownerId = ALICE.toString();

        ((MobNeuralHost) session.context.host).markInactive();
        assertThrows(LuaException.class, () -> session.target.look(0.0D, 0.0D));
    }

    @Test
    void playerHostTeleportUsesPositionAndUpdateAndMobHostUsesSetPosition() throws Exception {
        Config.neuralControlTeleportEnabled = true;
        World world = world(0);
        when(world.blockExists(anyInt(), anyInt(), anyInt())).thenReturn(true);
        EntityPlayerMP player = playerMP(ALICE, world);
        player.posX = 1.0D;
        player.posY = 64.0D;
        player.posZ = 1.0D;
        NeuralControlModuleTarget.setWearerResolverForTest(id -> player);
        Session playerSession = playerSession(world, player);
        assertTrue(playerSession.target.teleport(2.0D, 3.0D, 4.0D));
        verify(player).setPositionAndUpdate(3.0D, 67.0D, 5.0D);

        EntityLiving mob = mock(EntityLiving.class);
        mob.worldObj = world;
        mob.isDead = false;
        mob.posX = 10.0D;
        mob.posY = 70.0D;
        mob.posZ = 10.0D;
        Session mobSession = mobSession(mob, world);
        assertTrue(mobSession.target.teleport(-1.0D, 0.0D, 2.0D));
        verify(mob).setPosition(9.0D, 70.0D, 12.0D);

        assertThrows(LuaException.class, () -> mobSession.target.teleport(8.1D, 0.0D, 0.0D));
        assertThrows(LuaException.class, () -> mobSession.target.teleport(Double.NaN, 0.0D, 0.0D));
        assertThrows(LuaException.class, () -> mobSession.target.teleport(0.0D, -71.0D, 0.0D));
        when(world.blockExists(anyInt(), anyInt(), anyInt())).thenReturn(false);
        assertThrows(LuaException.class, () -> mobSession.target.teleport(1.0D, 0.0D, 1.0D));
    }

    @Test
    void explodeRequiresCreeperAndConfigGateThenExplodesSafely() throws Exception {
        World world = world(0);
        EntityCreeper creeper = mock(EntityCreeper.class);
        creeper.worldObj = world;
        creeper.isDead = false;
        creeper.posX = 1.0D;
        creeper.posY = 64.0D;
        creeper.posZ = 2.0D;
        when(creeper.getPowered()).thenReturn(false);
        Session session = mobSession(creeper, world);

        LuaException disabled = assertThrows(LuaException.class, () -> session.target.explode());
        assertTrue(
            disabled.getMessage()
                .contains("disabled"));

        Config.neuralControlExplodeEnabled = true;
        assertTrue(session.target.explode());
        verify(world).createExplosion(eq(creeper), eq(1.0D), eq(64.0D), eq(2.0D), eq(3.0F), eq(true));
        verify(creeper).setDead();
    }

    @Test
    void shootDispatchesSkeletonBlazeAndWitchProjectilesWithBounds() throws Exception {
        World world = world(0);
        EntitySkeleton skeleton = mock(EntitySkeleton.class);
        skeleton.worldObj = world;
        skeleton.isDead = false;
        skeleton.posY = 64.0D;
        Session skeletonSession = mobSession(skeleton, world);
        Config.neuralControlShootEnabled = true;
        assertTrue(skeletonSession.target.shoot(0.5D));
        ArgumentCaptor<Entity> arrowCaptor = ArgumentCaptor.forClass(Entity.class);
        verify(world).spawnEntityInWorld(arrowCaptor.capture());
        assertTrue(arrowCaptor.getValue() instanceof EntityArrow);
        assertThrows(LuaException.class, () -> skeletonSession.target.shoot(0.09D));
        assertThrows(LuaException.class, () -> skeletonSession.target.shoot(1.01D));
        assertThrows(LuaException.class, () -> skeletonSession.target.shoot(30.0D, 10.0D));

        World blazeWorld = world(0);
        EntityBlaze blaze = mock(EntityBlaze.class);
        blaze.worldObj = blazeWorld;
        blaze.isDead = false;
        blaze.posY = 64.0D;
        Session blazeSession = mobSession(blaze, blazeWorld);
        assertTrue(blazeSession.target.shoot(370.0D, 15.0D));
        ArgumentCaptor<Entity> fireballCaptor = ArgumentCaptor.forClass(Entity.class);
        verify(blazeWorld).spawnEntityInWorld(fireballCaptor.capture());
        assertTrue(fireballCaptor.getValue() instanceof EntitySmallFireball);
        assertThrows(LuaException.class, () -> blazeSession.target.shoot(0.5D));
        assertThrows(LuaException.class, () -> blazeSession.target.shoot(0.0D, 91.0D));

        World witchWorld = world(0);
        EntityWitch witch = mock(EntityWitch.class);
        witch.worldObj = witchWorld;
        witch.isDead = false;
        witch.posY = 64.0D;
        Session witchSession = mobSession(witch, witchWorld);
        assertTrue(witchSession.target.shoot(0.25D));
        ArgumentCaptor<Entity> potionCaptor = ArgumentCaptor.forClass(Entity.class);
        verify(witchWorld).spawnEntityInWorld(potionCaptor.capture());
        assertTrue(potionCaptor.getValue() instanceof EntityPotion);
        assertThrows(LuaException.class, () -> witchSession.target.shoot(Double.NaN));
    }

    @Test
    void propelRequiresMinecartBoundsAndAppliesScaledMotion() throws Exception {
        World world = world(0);
        EntityMinecart cart = mock(EntityMinecart.class);
        cart.worldObj = world;
        cart.isDead = false;
        cart.rotationYaw = 0.0F;
        Session session = mobSession(cart, world);
        LuaException disabled = assertThrows(LuaException.class, () -> session.target.propel(1.0D));
        assertTrue(
            disabled.getMessage()
                .contains("disabled"));

        Config.neuralControlPropelEnabled = true;
        assertTrue(session.target.propel(2.0D));
        assertEquals(0.0D, cart.motionX, 0.0001D);
        assertEquals(0.2D, cart.motionZ, 0.0001D);
        assertTrue(cart.velocityChanged);
        assertThrows(LuaException.class, () -> session.target.propel(2.01D));
        assertThrows(LuaException.class, () -> session.target.propel(Double.POSITIVE_INFINITY));
    }

    @Test
    void targetingNameAndCoordinateFormsApplyAttackAndRevengeTargets() throws Exception {
        World world = world(0);
        EntityZombie host = mock(EntityZombie.class);
        host.worldObj = world;
        host.isDead = false;
        host.posY = 64.0D;
        EntityZombie target = mock(EntityZombie.class);
        target.worldObj = world;
        target.isDead = false;
        target.posX = 2.0D;
        target.posY = 64.0D;
        target.posZ = 0.0D;
        when(target.getCommandSenderName()).thenReturn("Bob");
        world.loadedEntityList.add(target);
        Session session = mobSession(host, world);

        LuaException disabled = assertThrows(LuaException.class, () -> session.target.setTarget("Bob"));
        assertTrue(
            disabled.getMessage()
                .contains("disabled"));

        Config.neuralControlTargetingEnabled = true;
        Config.neuralControlMaxActionsPerSecond = 1;
        assertFalse(session.target.setTarget("Missing"));
        assertTrue(session.target.setTarget("Bob"));
        verify(host).setAttackTarget(target);
        verify(host).setRevengeTarget(target);
        assertThrows(LuaException.class, () -> session.target.setTarget("Bob"));

        World coordWorld = world(0);
        EntityZombie coordHost = mock(EntityZombie.class);
        coordHost.worldObj = coordWorld;
        coordHost.isDead = false;
        coordHost.posY = 64.0D;
        EntityZombie coordTarget = mock(EntityZombie.class);
        coordTarget.worldObj = coordWorld;
        coordTarget.isDead = false;
        coordTarget.posX = 3.0D;
        coordTarget.posY = 64.0D;
        coordTarget.posZ = 0.0D;
        coordWorld.loadedEntityList.add(coordTarget);
        Session coordSession = mobSession(coordHost, coordWorld);
        Config.neuralControlMaxActionsPerSecond = 20;
        assertTrue(coordSession.target.setTarget(2.5D, 0.0D, 0.0D));
        verify(coordHost).setAttackTarget(coordTarget);
        assertTrue(coordSession.target.setAttackTarget(3.0D, 0.0D, 0.0D));
        assertThrows(LuaException.class, () -> coordSession.target.setTarget(33.0D, 0.0D, 0.0D));
    }

    @Test
    void setMovementTargetPathsOrRejectsAndRestoresNavigationOnInvalidation() throws Exception {
        World world = world(0);
        EntityZombie host = mock(EntityZombie.class);
        host.worldObj = world;
        host.isDead = false;
        host.posY = 64.0D;
        PathNavigate navigator = mock(PathNavigate.class);
        PathEntity path = mock(PathEntity.class);
        when(host.getNavigator()).thenReturn(navigator);
        when(navigator.getPathToXYZ(1.0D, 64.0D, 2.0D)).thenReturn(path);
        when(path.isFinished()).thenReturn(false);
        Session session = mobSession(host, world);

        assertThrows(LuaException.class, () -> session.target.setMovementTarget(1.0D, 0.0D, 2.0D));
        Config.neuralControlTargetingEnabled = true;
        when(navigator.getPathToXYZ(1.0D, 64.0D, 2.0D)).thenReturn(null);
        assertThrows(LuaException.class, () -> session.target.setMovementTarget(1.0D, 0.0D, 2.0D));
        when(navigator.getPathToXYZ(1.0D, 64.0D, 2.0D)).thenReturn(path);
        when(path.isFinished()).thenReturn(true);
        assertThrows(LuaException.class, () -> session.target.setMovementTarget(1.0D, 0.0D, 2.0D));
        when(path.isFinished()).thenReturn(false);

        assertTrue(session.target.setMovementTarget(1.0D, 0.0D, 2.0D));
        verify(navigator).setPath(path, 1.0D);
        session.target.onInvalidate(session.context, NeuralModuleInvalidationReason.DISABLED);
        verify(navigator).clearPathEntity();
    }

    @Test
    void setTurnAngleUpdatesBodyAndHeadYawAndIsConfigGated() throws Exception {
        World world = world(0);
        EntityZombie host = mock(EntityZombie.class);
        host.worldObj = world;
        host.isDead = false;
        Session session = mobSession(host, world);
        assertThrows(LuaException.class, () -> session.target.setTurnAngle(90.0D));
        Config.neuralControlTargetingEnabled = true;
        assertTrue(session.target.setTurnAngle(370.0D));
        assertEquals(10.0F, host.rotationYaw, 0.001F);
        assertEquals(10.0F, host.rotationYawHead, 0.001F);
        assertEquals(10.0F, host.renderYawOffset, 0.001F);
        assertThrows(LuaException.class, () -> session.target.setTurnAngle(Double.NaN));
    }

    @Test
    void toggleJumpingTogglesAndRestoresOnInvalidation() throws Exception {
        World world = world(0);
        EntityZombie host = mock(EntityZombie.class);
        host.worldObj = world;
        host.isDead = false;
        Session session = mobSession(host, world);
        assertThrows(LuaException.class, () -> session.target.toggleJumping());
        Config.neuralControlTargetingEnabled = true;
        assertTrue(session.target.toggleJumping());
        verify(host).setJumping(true);
        assertTrue(session.target.toggleJumping());
        verify(host).setJumping(false);
        assertTrue(session.target.toggleJumping());
        verify(host, org.mockito.Mockito.times(2)).setJumping(true);
        session.target.onInvalidate(session.context, NeuralModuleInvalidationReason.DISABLED);
        verify(host, org.mockito.Mockito.times(2)).setJumping(false);
    }

    @Test
    void isWalkingIsReadOnlyAndBudgetFree() throws Exception {
        World world = world(0);
        EntityLiving living = mock(EntityLiving.class);
        living.worldObj = world;
        living.isDead = false;
        PathNavigate navigator = mock(PathNavigate.class);
        when(living.getNavigator()).thenReturn(navigator);
        when(navigator.noPath()).thenReturn(true);
        Session session = mobSession(living, world);
        Config.neuralControlMaxActionsPerSecond = 1;
        assertFalse(session.target.isWalking());
        when(navigator.noPath()).thenReturn(false);
        assertTrue(session.target.isWalking());
        assertTrue(session.target.isWalking());
        assertTrue(session.target.look(0.0D, 0.0D));

        Entity nonLiving = mock(Entity.class);
        nonLiving.worldObj = world;
        nonLiving.isDead = false;
        Session nonLivingSession = mobSession(nonLiving, world);
        assertFalse(nonLivingSession.target.isWalking());
    }

    @Test
    void disableAiTransientlySuspendsAndRestoresTasksAndLookHelper() throws Exception {
        World world = world(0);
        TestZombie host = new TestZombie(world);
        EntityZombie attack = new TestZombie(world);
        host.setAttackTarget(attack);
        EntityLookHelper originalLook = host.getLookHelper();
        EntityAIBase originalTask = new EntityAIBase() {

            @Override
            public boolean shouldExecute() {
                return false;
            }
        };
        originalTask.setMutexBits(1);
        host.tasks.addTask(5, originalTask);
        int originalTaskCount = host.tasks.taskEntries.size();
        Session session = mobSession(host, world);

        assertTrue(session.target.disableAI());
        assertEquals(originalTaskCount + 1, host.tasks.taskEntries.size());
        assertNotSame(originalLook, host.getLookHelper());
        assertNull(host.getAttackTarget());
        assertTrue(
            host.tasks.taskEntries.stream()
                .anyMatch(entry -> entry.action == originalTask));

        int disabledTaskCount = host.tasks.taskEntries.size();
        assertTrue(session.target.disableAI());
        assertEquals(disabledTaskCount, host.tasks.taskEntries.size());
        assertTrue(session.target.enableAI());
        assertEquals(originalTaskCount, host.tasks.taskEntries.size());
        assertSame(originalLook, host.getLookHelper());
        assertTrue(
            host.tasks.taskEntries.stream()
                .anyMatch(entry -> entry.action == originalTask));

        assertTrue(session.target.disableAI());
        assertEquals(originalTaskCount + 1, host.tasks.taskEntries.size());
        session.target.onInvalidate(session.context, NeuralModuleInvalidationReason.REMOVED);
        assertEquals(originalTaskCount, host.tasks.taskEntries.size());
        assertSame(originalLook, host.getLookHelper());
    }

    @Test
    void advancedActionsShareBudgetAndRejectedCallsDoNotConsume() throws Exception {
        World world = world(0);
        EntityZombie host = mock(EntityZombie.class);
        host.worldObj = world;
        host.isDead = false;
        Session session = mobSession(host, world);
        Config.neuralControlTargetingEnabled = true;
        Config.neuralControlMaxActionsPerSecond = 1;
        Config.neuralControlActionCooldownTicks = 0;
        assertThrows(LuaException.class, () -> session.target.setTurnAngle(Double.NaN));
        assertThrows(LuaException.class, () -> session.target.setMovementTarget(99.0D, 0.0D, 0.0D));
        assertTrue(session.target.setTurnAngle(15.0D));
        assertThrows(LuaException.class, () -> session.target.toggleJumping());
    }

    @Test
    void configGatesDefaultOffAndHostCapabilityErrorsAreClear() throws Exception {
        World world = world(0);
        EntityZombie zombie = mock(EntityZombie.class);
        zombie.worldObj = world;
        zombie.isDead = false;
        Session zombieSession = mobSession(zombie, world);
        Config.neuralControlEnabled = false;
        assertThrows(LuaException.class, () -> zombieSession.target.disableAI());
        Config.neuralControlEnabled = true;
        assertTrue(zombieSession.target.disableAI());
        assertThrows(LuaException.class, () -> zombieSession.target.explode());
        assertThrows(LuaException.class, () -> zombieSession.target.shoot(0.5D));
        assertThrows(LuaException.class, () -> zombieSession.target.propel(1.0D));

        Config.neuralControlExplodeEnabled = true;
        Config.neuralControlShootEnabled = true;
        Config.neuralControlPropelEnabled = true;
        LuaException explode = assertThrows(LuaException.class, () -> zombieSession.target.explode());
        assertTrue(
            explode.getMessage()
                .contains("EntityCreeper"));
        LuaException shoot = assertThrows(LuaException.class, () -> zombieSession.target.shoot(0.5D));
        assertTrue(
            shoot.getMessage()
                .contains("EntitySkeleton"));
        LuaException propel = assertThrows(LuaException.class, () -> zombieSession.target.propel(1.0D));
        assertTrue(
            propel.getMessage()
                .contains("EntityMinecart"));

        EntityLivingBase nonLiving = mock(EntityLivingBase.class);
        nonLiving.worldObj = world;
        nonLiving.isDead = false;
        Session nonLivingSession = mobSession(nonLiving, world);
        Config.neuralControlTargetingEnabled = true;
        LuaException targetError = assertThrows(LuaException.class, () -> nonLivingSession.target.setTarget("Bob"));
        assertTrue(
            targetError.getMessage()
                .contains("EntityLiving"));
        assertThrows(LuaException.class, () -> nonLivingSession.target.setMovementTarget(0.0D, 0.0D, 0.0D));

        Entity plain = mock(Entity.class);
        plain.worldObj = world;
        plain.isDead = false;
        Session plainSession = mobSession(plain, world);
        assertThrows(LuaException.class, () -> plainSession.target.setTurnAngle(10.0D));
        assertThrows(LuaException.class, () -> plainSession.target.toggleJumping());
        assertThrows(LuaException.class, () -> plainSession.target.setAttackTarget("Bob"));
        assertThrows(LuaException.class, () -> plainSession.target.swing());
        assertThrows(LuaException.class, () -> plainSession.target.look(0.0D, 0.0D));
    }

    @Test
    void mobHostSafeActionsWorkAndMobUseReturnsFalseWithEmptyHand() throws Exception {
        World world = world(0);
        EntityLiving living = mock(EntityLiving.class);
        living.worldObj = world;
        living.isDead = false;
        Session session = mobSession(living, world);
        assertTrue(session.target.look(370.0D, 15.0D));
        assertEquals(10.0F, living.rotationYaw, 0.001F);
        assertEquals(15.0F, living.rotationPitch, 0.001F);
        assertEquals(10.0F, living.rotationYawHead, 0.001F);
        assertTrue(session.target.launch(0.0D, 0.0D, 1.0D));
        assertEquals(1.0D, living.motionZ, 0.0001D);
        assertTrue(session.target.walk(1.0D, 0.0D, 0.0D, 0.5D));
        assertEquals(0.5D, living.motionX, 0.0001D);
        assertTrue(session.target.swing());
        verify(living).swingItem();
        when(living.getHeldItem()).thenReturn(null);
        assertFalse(session.target.use(10));
    }

    @Test
    void enableAiRestoresAllRuntimeOverrides() throws Exception {
        Config.neuralControlTargetingEnabled = true;
        Config.neuralControlMaxActionsPerSecond = 20;
        Config.neuralControlActionCooldownTicks = 0;
        World world = world(0);
        EntityZombie host = mock(EntityZombie.class);
        host.worldObj = world;
        host.isDead = false;
        host.posY = 64.0D;
        PathNavigate navigator = mock(PathNavigate.class);
        PathEntity path = mock(PathEntity.class);
        when(host.getNavigator()).thenReturn(navigator);
        when(navigator.getPathToXYZ(1.0D, 64.0D, 2.0D)).thenReturn(path);
        when(path.isFinished()).thenReturn(false);
        EntityZombie targetEntity = mock(EntityZombie.class);
        targetEntity.worldObj = world;
        targetEntity.isDead = false;
        targetEntity.posX = 1.0D;
        targetEntity.posY = 64.0D;
        when(targetEntity.getCommandSenderName()).thenReturn("Bob");
        world.loadedEntityList.add(targetEntity);
        Session session = mobSession(host, world);

        assertTrue(session.target.disableAI());
        assertTrue(session.target.setMovementTarget(1.0D, 0.0D, 2.0D));
        assertTrue(session.target.setTarget("Bob"));
        assertTrue(session.target.toggleJumping());
        verify(host).setJumping(true);
        verify(host).setAttackTarget(targetEntity);

        assertTrue(session.target.enableAI());
        verify(host, org.mockito.Mockito.atLeastOnce()).setAttackTarget(null);
        verify(host, org.mockito.Mockito.atLeastOnce()).setRevengeTarget(null);
        verify(navigator, org.mockito.Mockito.atLeastOnce()).clearPathEntity();
        verify(host).setJumping(false);
    }

    @Test
    void controlActionsDoNotWriteEntityOrModuleNbt() throws Exception {
        Config.neuralControlTargetingEnabled = true;
        Config.neuralControlMaxActionsPerSecond = 20;
        Config.neuralControlActionCooldownTicks = 0;
        World world = world(0);
        EntityLiving living = mock(EntityLiving.class);
        living.worldObj = world;
        living.isDead = false;
        NBTTagCompound entityData = new NBTTagCompound();
        when(living.getEntityData()).thenReturn(entityData);
        when(living.getUniqueID()).thenReturn(UUID.randomUUID());
        when(living.getCommandSenderName()).thenReturn("Pig");
        when(living.isEntityAlive()).thenReturn(true);
        Session session = mobSession(living, world);
        NBTTagCompound marker = new NBTTagCompound();
        marker.setString("marker", "runtime-only");
        session.context.moduleStack.setTagCompound(marker);
        String moduleBefore = session.context.moduleStack.getTagCompound()
            .toString();
        String entityBefore = entityData.toString();

        assertTrue(session.target.look(15.0D, 5.0D));
        assertTrue(session.target.launch(0.0D, 0.0D, 0.5D));
        assertTrue(session.target.walk(1.0D, 0.0D, 0.0D, 0.5D));
        assertTrue(session.target.swing());
        assertTrue(session.target.disableAI());
        assertTrue(session.target.setTurnAngle(45.0D));
        assertTrue(session.target.toggleJumping());
        assertTrue(session.target.enableAI());
        session.target.onInvalidate(session.context, NeuralModuleInvalidationReason.REMOVED);

        assertTrue(entityData.hasNoTags(), "kinetic runtime overrides must not write entity NBT");
        assertEquals(entityBefore, entityData.toString());
        assertEquals(
            moduleBefore,
            session.context.moduleStack.getTagCompound()
                .toString());
    }

    @Test
    void explodeOnAttachedMobDetachesDropsExactInterfaceAndClearsSlot() throws Exception {
        Config.neuralControlExplodeEnabled = true;
        World world = world(0);
        EntityCreeper creeper = mock(EntityCreeper.class);
        creeper.worldObj = world;
        creeper.isDead = false;
        creeper.posX = 1.0D;
        creeper.posY = 64.0D;
        creeper.posZ = 2.0D;
        when(creeper.getPowered()).thenReturn(false);
        when(creeper.getEntityData()).thenReturn(new NBTTagCompound());
        when(creeper.getUniqueID()).thenReturn(UUID.randomUUID());
        ItemStack stack = TestNeuralInterfaceItems.stack();
        NeuralNbt.setOwner(stack, ALICE);
        NeuralNbt.setHostId(stack, UUID.randomUUID());
        NeuralNbt.setComputerId(stack, 4242);
        NeuralNbt.setInstanceId(stack, 7);
        NeuralNbt.setSessionId(stack, 8);
        assertTrue(MobNeuralSlot.save(creeper, stack));
        Session session = mobSession(creeper, world);

        assertTrue(session.target.explode());

        assertFalse(MobNeuralSlot.has(creeper));
        ArgumentCaptor<Entity> spawned = ArgumentCaptor.forClass(Entity.class);
        verify(world).spawnEntityInWorld(spawned.capture());
        assertTrue(spawned.getValue() instanceof net.minecraft.entity.item.EntityItem);
        ItemStack dropped = ((net.minecraft.entity.item.EntityItem) spawned.getValue()).getEntityItem();
        assertNotNull(dropped);
        assertEquals(ALICE, NeuralNbt.getOwner(dropped));
        assertEquals(4242, NeuralNbt.getComputerId(dropped));
        assertFalse(NeuralNbt.hasInstanceId(dropped));
        assertFalse(NeuralNbt.hasSessionId(dropped));
        verify(creeper).setDead();
    }

    private Session mobSession(Entity entity, World world) {
        UUID hostId = UUID.randomUUID();
        int computerId = nextComputerId.getAndIncrement();
        NeuralComputer computer = new NeuralComputer(world, computerId, "neural_control", 1, hostId, ALICE);
        MobNeuralHost host = new MobNeuralHost(
            ALICE,
            "Alice",
            hostId,
            computerId,
            entity,
            TestNeuralModuleItems.neuralControlStack());
        host.attachComputer(computer);
        TestContext context = new TestContext(host, computer, world, ALICE.toString());
        NeuralControlModuleTarget target = (NeuralControlModuleTarget) new NeuralControlModuleDefinition()
            .createTarget(context);
        target.onActivate(context);
        return new Session(target, context, host, world);
    }

    private Session playerSession(World world, EntityPlayerMP player) {
        UUID hostId = UUID.randomUUID();
        int computerId = nextComputerId.getAndIncrement();
        NeuralComputer computer = new NeuralComputer(world, computerId, "neural_control", 1, hostId, ALICE);
        PlayerNeuralHost host = new PlayerNeuralHost(ALICE, hostId, computerId, "Alice");
        host.attachComputer(computer);
        TestContext context = new TestContext(host, computer, world, ALICE.toString());
        NeuralControlModuleTarget target = (NeuralControlModuleTarget) new NeuralControlModuleDefinition()
            .createTarget(context);
        target.onActivate(context);
        return new Session(target, context, host, world);
    }

    private static EntityPlayerMP playerMP(UUID uuid, World world) {
        EntityPlayerMP player = mock(EntityPlayerMP.class);
        when(player.getUniqueID()).thenReturn(uuid);
        when(player.getCommandSenderName()).thenReturn("Alice");
        when(player.getHeldItem()).thenReturn(null);
        player.worldObj = world;
        player.inventory = mock(InventoryPlayer.class);
        player.inventory.mainInventory = new ItemStack[36];
        player.inventory.armorInventory = new ItemStack[4];
        player.isDead = false;
        return player;
    }

    private static World world(int dimension) {
        World world = mock(World.class);
        WorldProvider provider = mock(WorldProvider.class);
        provider.dimensionId = dimension;
        try {
            Field field = World.class.getDeclaredField("provider");
            field.setAccessible(true);
            field.set(world, provider);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("could not set test world provider", e);
        }
        world.loadedEntityList = new ArrayList<>();
        when(world.getTotalWorldTime()).thenReturn(0L);
        return world;
    }

    private static final class TestZombie extends EntityZombie {

        private EntityLivingBase trackedAttackTarget;

        private TestZombie(World world) {
            super(world);
        }

        @Override
        public EntityLivingBase getAttackTarget() {
            return trackedAttackTarget;
        }

        @Override
        public void setAttackTarget(EntityLivingBase target) {
            this.trackedAttackTarget = target;
        }

        @Override
        public void setRevengeTarget(EntityLivingBase target) {}

        @Override
        public void setTarget(Entity entity) {
            this.trackedAttackTarget = entity instanceof EntityLivingBase ? (EntityLivingBase) entity : null;
        }
    }

    private static final class Session {

        private final NeuralControlModuleTarget target;
        private final TestContext context;
        private final NeuralHost host;
        private final World world;

        private Session(NeuralControlModuleTarget target, TestContext context, NeuralHost host, World world) {
            this.target = target;
            this.context = context;
            this.host = host;
            this.world = world;
        }
    }

    private static final class TestContext implements NeuralModuleContext {

        private final NeuralHost host;
        private final NeuralComputer computer;
        private final World world;
        private final ItemStack moduleStack = TestNeuralModuleItems.neuralControlStack();
        private String ownerId;
        private boolean active = true;

        private TestContext(NeuralHost host, NeuralComputer computer, World world, String ownerId) {
            this.host = host;
            this.computer = computer;
            this.world = world;
            this.ownerId = ownerId;
        }

        @Override
        public ItemStack getModuleStack() {
            return active ? moduleStack.copy() : null;
        }

        @Override
        public boolean updateModuleStack(ItemStack stack) {
            return false;
        }

        @Override
        public NeuralHost getHost() {
            return active ? host : null;
        }

        @Override
        public String getModuleId() {
            return NeuralControlModuleDefinition.ID;
        }

        @Override
        public String getOwnerId() {
            return active ? ownerId : null;
        }

        @Override
        public String getOwner() {
            return active ? "Alice" : null;
        }

        @Override
        public World getWorld() {
            return active ? world : null;
        }

        @Override
        public NeuralComputer getComputer() {
            return active ? computer : null;
        }

        @Override
        public boolean isActive() {
            return active;
        }

        @Override
        public int getMaxDataBytes() {
            return Config.neuralMaxModuleDataBytes;
        }

        @Override
        public NBTTagCompound getData() {
            return null;
        }

        @Override
        public boolean setData(NBTTagCompound data) {
            return false;
        }
    }
}
