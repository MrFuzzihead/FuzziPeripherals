package com.mrfuzzihead.fuzziperipherals.content.neural;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyFloat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import net.minecraft.entity.DataWatcher;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityMinecartEmpty;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.entity.monster.EntityGhast;
import net.minecraft.entity.monster.EntityPigZombie;
import net.minecraft.entity.monster.EntitySnowman;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.pathfinding.PathEntity;
import net.minecraft.pathfinding.PathNavigate;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;

import dan200.computercraft.api.lua.LuaException;

/**
 * K5b AI and host-control expansion coverage: read-only queries, movement/steering, combat/vitals,
 * capability dispatch and committed state, extended shoot/propel hosts, opt-out gates, bounds and cleanup.
 */
class NeuralControlK5bTest {

    private static final UUID ALICE = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");

    private final AtomicInteger nextComputerId = new AtomicInteger(5000);
    private final AtomicLong clock = new AtomicLong();

    private boolean oldKineticEnabled;
    private int oldMaxActions;
    private int oldCooldown;
    private int oldLookPitch;
    private float oldTargetRange;
    private boolean oldShootEnabled;
    private float oldShootMax;
    private boolean oldPropelEnabled;
    private float oldPropelMax;
    private boolean oldMovementEnabled;
    private boolean oldCombatEnabled;
    private boolean oldCapabilitiesEnabled;
    private boolean oldVitalsEnabled;
    private float oldVitalsMax;
    private float oldFollowMax;
    private float oldGuardMax;

    @BeforeEach
    void setUp() {
        oldKineticEnabled = Config.neuralControlEnabled;
        oldMaxActions = Config.neuralControlMaxActionsPerSecond;
        oldCooldown = Config.neuralControlActionCooldownTicks;
        oldLookPitch = Config.neuralControlLookMaxPitch;
        oldTargetRange = Config.neuralControlTargetRange;
        oldShootEnabled = Config.neuralControlShootEnabled;
        oldShootMax = Config.neuralControlShootMaxPotency;
        oldPropelEnabled = Config.neuralControlPropelEnabled;
        oldPropelMax = Config.neuralControlPropelMax;
        oldMovementEnabled = Config.neuralControlMovementControlEnabled;
        oldCombatEnabled = Config.neuralControlCombatControlEnabled;
        oldCapabilitiesEnabled = Config.neuralControlCapabilitiesEnabled;
        oldVitalsEnabled = Config.neuralControlVitalsEnabled;
        oldVitalsMax = Config.neuralControlVitalsMaxAmount;
        oldFollowMax = Config.neuralControlFollowMaxDistance;
        oldGuardMax = Config.neuralControlGuardMaxRadius;

        Config.neuralControlEnabled = true;
        Config.neuralControlMaxActionsPerSecond = 100;
        Config.neuralControlActionCooldownTicks = 0;
        Config.neuralControlLookMaxPitch = 90;
        Config.neuralControlTargetRange = 32.0F;
        Config.neuralControlShootEnabled = true;
        Config.neuralControlShootMaxPotency = 1.0F;
        Config.neuralControlPropelEnabled = true;
        Config.neuralControlPropelMax = 2.0F;
        Config.neuralControlMovementControlEnabled = true;
        Config.neuralControlCombatControlEnabled = true;
        Config.neuralControlCapabilitiesEnabled = true;
        Config.neuralControlVitalsEnabled = true;
        Config.neuralControlVitalsMaxAmount = 20.0F;
        Config.neuralControlFollowMaxDistance = 16.0F;
        Config.neuralControlGuardMaxRadius = 32.0F;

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
        Config.neuralControlTargetRange = oldTargetRange;
        Config.neuralControlShootEnabled = oldShootEnabled;
        Config.neuralControlShootMaxPotency = oldShootMax;
        Config.neuralControlPropelEnabled = oldPropelEnabled;
        Config.neuralControlPropelMax = oldPropelMax;
        Config.neuralControlMovementControlEnabled = oldMovementEnabled;
        Config.neuralControlCombatControlEnabled = oldCombatEnabled;
        Config.neuralControlCapabilitiesEnabled = oldCapabilitiesEnabled;
        Config.neuralControlVitalsEnabled = oldVitalsEnabled;
        Config.neuralControlVitalsMaxAmount = oldVitalsMax;
        Config.neuralControlFollowMaxDistance = oldFollowMax;
        Config.neuralControlGuardMaxRadius = oldGuardMax;
    }

    @Test
    void queriesReadHostStateWithoutConsumingBudget() throws Exception {
        World world = world(0);
        EntityPig host = new EntityPig(world);
        host.setPosition(1.5D, 64.0D, -2.5D);
        host.rotationYaw = 30.0F;
        host.rotationPitch = -12.0F;
        host.motionX = 0.1D;
        host.motionY = 0.2D;
        host.motionZ = 0.3D;
        host.onGround = true;
        host.setHealth(6.0F);
        EntityLivingBase attackTarget = mock(EntityLivingBase.class);
        when(attackTarget.getEntityId()).thenReturn(42);
        writeField(host, attackTarget, "attackTarget", "field_70755_b");
        Item probe = new ProbeBasicItem();
        ItemStack stack = new ItemStack(probe, 3);
        stack.setItemDamage(2);
        host.setCurrentItemOrArmor(0, stack);
        Entity vehicle = mock(Entity.class);
        when(vehicle.getEntityId()).thenReturn(55);
        host.ridingEntity = vehicle;
        Config.neuralControlMaxActionsPerSecond = 1;
        Session session = mobSession(host, world);

        assertArrayEquals(new double[] { 6.0D, 10.0D }, session.target.getHealth(), 0.0001D);
        assertArrayEquals(new double[] { host.posX, host.posY, host.posZ }, session.target.getPosition(), 0.0001D);
        assertArrayEquals(new double[] { 30.0F, -12.0F }, session.target.getLook(), 0.0001D);
        assertArrayEquals(new double[] { 0.1D, 0.2D, 0.3D }, session.target.getVelocity(), 0.0001D);
        assertEquals(Integer.valueOf(42), session.target.getAttackTarget());
        assertEquals(Integer.valueOf(55), session.target.getVehicle());
        assertTrue(session.target.isOnGround());
        assertFalse(session.target.isInWater());
        assertFalse(session.target.isBurning());
        assertTrue(session.target.isAlive());
        Map<String, Object> held = session.target.getEquipment("held");
        assertNotNull(held);
        assertEquals(Integer.valueOf(Item.getIdFromItem(probe)), held.get("id"));
        assertEquals(Integer.valueOf(2), held.get("meta"));
        assertEquals(Integer.valueOf(3), held.get("count"));
        assertNull(session.target.getEquipment("feet"));
        ItemStack armor = new ItemStack(probe, 2);
        host.setCurrentItemOrArmor(1, new ItemStack(probe, 1));
        host.setCurrentItemOrArmor(2, new ItemStack(probe, 2));
        host.setCurrentItemOrArmor(3, new ItemStack(probe, 3));
        host.setCurrentItemOrArmor(4, new ItemStack(probe, 4));
        assertEquals(
            Integer.valueOf(1),
            session.target.getEquipment("feet")
                .get("count"));
        assertEquals(
            Integer.valueOf(2),
            session.target.getEquipment("legs")
                .get("count"));
        assertEquals(
            Integer.valueOf(3),
            session.target.getEquipment("chest")
                .get("count"));
        assertEquals(
            Integer.valueOf(4),
            session.target.getEquipment("head")
                .get("count"));
        assertNotNull(armor);
        LuaException slotError = assertThrows(LuaException.class, () -> session.target.getEquipment("invalid"));
        assertTrue(
            slotError.getMessage()
                .contains("held, head, chest, legs, or feet"));
        assertThrows(LuaException.class, () -> session.target.getEquipment(null));

        // Queries did not consume the single available action budget.
        assertTrue(session.target.look(0.0D, 0.0D));
        assertThrows(LuaException.class, () -> session.target.look(0.0D, 0.0D));

        World creeperWorld = world(1);
        EntityCreeper creeper = mock(EntityCreeper.class);
        creeper.worldObj = creeperWorld;
        creeper.isDead = false;
        when(creeper.isAIEnabled()).thenReturn(true);
        Session creeperSession = mobSession(creeper, creeperWorld);
        assertTrue(creeperSession.target.isAIEnabled());

        EntityMinecartEmpty cart = new EntityMinecartEmpty(world);
        cart.worldObj = world;
        cart.isDead = false;
        Session cartSession = mobSession(cart, world);
        assertArrayEquals(new double[] { 0.0D, 0.0D }, cartSession.target.getHealth(), 0.0001D);
        assertNull(cartSession.target.getEquipment("held"));
        assertNull(cartSession.target.getAttackTarget());
        assertNull(cartSession.target.getVehicle());
        assertFalse(cartSession.target.isAIEnabled());
    }

    @Test
    void movementStopJumpLookAtAndGates() throws Exception {
        World world = world(0);
        EntityLiving host = mock(EntityLiving.class);
        host.worldObj = world;
        host.isDead = false;
        host.posX = 0.0D;
        host.posY = 64.0D;
        host.posZ = 0.0D;
        host.motionX = 1.0D;
        host.motionZ = -1.0D;
        PathNavigate navigator = mock(PathNavigate.class);
        when(host.getNavigator()).thenReturn(navigator);
        when(host.getEyeHeight()).thenReturn(1.62F);
        when(host.isInWater()).thenReturn(false);
        Session session = mobSession(host, world);

        Config.neuralControlMovementControlEnabled = false;
        LuaException stopDisabled = assertThrows(LuaException.class, () -> session.target.stop());
        assertTrue(
            stopDisabled.getMessage()
                .contains("disabled"));
        assertThrows(LuaException.class, () -> session.target.jump());
        assertThrows(LuaException.class, () -> session.target.sneak(true));
        Config.neuralControlMovementControlEnabled = true;

        host.velocityChanged = false;
        assertTrue(session.target.stop());
        verify(navigator).clearPathEntity();
        assertEquals(0.0D, host.motionX, 0.0001D);
        assertEquals(0.0D, host.motionZ, 0.0001D);
        assertTrue(host.velocityChanged);

        assertTrue(session.target.lookAt(1.0D, 65.62D, 1.0D));
        assertEquals(-45.0F, host.rotationYaw, 0.01F);
        assertEquals(0.0F, host.rotationPitch, 0.01F);
        assertEquals(-45.0F, host.rotationYawHead, 0.01F);
        assertTrue(session.target.lookAt(0.0D, 200.0D, 0.0D));
        assertEquals(-90.0F, host.rotationPitch, 0.01F);
        assertFalse(session.target.lookAt(0.0D, 65.62D, 0.0D));
        assertThrows(LuaException.class, () -> session.target.lookAt(Double.NaN, 0.0D, 0.0D));

        host.onGround = false;
        assertFalse(session.target.jump());
        host.onGround = true;
        host.motionY = 0.0D;
        host.fallDistance = 4.0F;
        host.velocityChanged = false;
        assertTrue(session.target.jump());
        assertEquals(0.42D, host.motionY, 0.0001D);
        assertEquals(0.0F, host.fallDistance, 0.0001F);
        assertTrue(host.velocityChanged);
        host.onGround = false;
        when(host.isInWater()).thenReturn(true);
        host.motionY = 0.0D;
        assertTrue(session.target.jump());
        assertEquals(0.3D, host.motionY, 0.0001D);
    }

    @Test
    void followAndGuardRuntimeOverrides() throws Exception {
        World world = world(0);
        EntityLiving host = mock(EntityLiving.class);
        host.worldObj = world;
        host.isDead = false;
        host.posX = 0.0D;
        host.posY = 64.0D;
        host.posZ = 0.0D;
        PathNavigate navigator = mock(PathNavigate.class);
        when(host.getNavigator()).thenReturn(navigator);
        EntityLiving target = mock(EntityLiving.class);
        target.worldObj = world;
        target.isDead = false;
        target.posX = 5.0D;
        target.posY = 64.0D;
        target.posZ = 0.0D;
        when(target.getEntityId()).thenReturn(77);
        when(target.getCommandSenderName()).thenReturn("Bob");
        when(world.getEntityByID(77)).thenReturn(target);
        when(world.getEntitiesWithinAABB(eq(EntityLivingBase.class), any(AxisAlignedBB.class)))
            .thenReturn(Collections.singletonList(target));
        PathEntity path = mock(PathEntity.class);
        when(path.isFinished()).thenReturn(false);
        when(navigator.getPathToXYZ(5.0D, 64.0D, 0.0D)).thenReturn(path);
        when(navigator.getPathToXYZ(10.0D, 64.0D, 0.0D)).thenReturn(path);
        Session session = mobSession(host, world);

        assertThrows(LuaException.class, () -> session.target.follow(77, 0.4D));
        assertThrows(LuaException.class, () -> session.target.follow(77, 16.1D));
        assertThrows(LuaException.class, () -> session.target.follow("", 2.0D));
        assertNotSameTarget(session, 999, 2.0D);

        assertTrue(session.target.follow(77, 2.0D));
        clock.set(0);
        session.target.onServerTick(session.context);
        verify(navigator).getPathToXYZ(5.0D, 64.0D, 0.0D);
        verify(navigator).setPath(path, 1.0D);
        assertTrue(session.target.follow("Bob", 3.0D));
        clock.set(1);
        session.target.onServerTick(session.context);
        verify(navigator, org.mockito.Mockito.atLeast(2)).getPathToXYZ(5.0D, 64.0D, 0.0D);

        clearInvocations(navigator);
        assertTrue(session.target.stop());
        verify(navigator).clearPathEntity();
        clock.set(20);
        session.target.onServerTick(session.context);
        verify(navigator, never()).getPathToXYZ(5.0D, 64.0D, 0.0D);

        assertTrue(session.target.guard(10.0D, 0.0D, 0.0D, 5.0D));
        clock.set(20);
        session.target.onServerTick(session.context);
        verify(navigator).getPathToXYZ(10.0D, 64.0D, 0.0D);
        assertThrows(LuaException.class, () -> session.target.guard(0.5D));
        assertThrows(LuaException.class, () -> session.target.guard(33.0D));
        assertThrows(LuaException.class, () -> session.target.guardFlexible(1.0D, 2.0D, null, 4.0D));
        assertThrows(LuaException.class, () -> session.target.guard(999.0D, 0.0D, 0.0D, 5.0D));
        assertTrue(session.target.guard(8.0D));
        clearInvocations(navigator);
        assertTrue(session.target.enableAI());
        verify(navigator, org.mockito.Mockito.atLeastOnce()).clearPathEntity();
        clock.set(40);
        session.target.onServerTick(session.context);
        verify(navigator, never()).getPathToXYZ(any(Double.class), any(Double.class), any(Double.class));

        assertTrue(session.target.guard(8.0D));
        host.isDead = true;
        clock.set(50);
        session.target.onServerTick(session.context);
        clearInvocations(navigator);
        clock.set(60);
        session.target.onServerTick(session.context);
        verify(navigator, never()).getPathToXYZ(any(Double.class), any(Double.class), any(Double.class));
    }

    private void assertNotSameTarget(Session session, int id, double distance) throws Exception {
        when(
            session.context.getWorld()
                .getEntityByID(id)).thenReturn(null);
        assertFalse(session.target.follow(id, distance));
    }

    @Test
    void followAndGuardEdgeBranchesAndGate() throws Exception {
        World world = world(0);
        EntityLiving host = mock(EntityLiving.class);
        host.worldObj = world;
        host.isDead = false;
        host.posX = 0.0D;
        host.posY = 64.0D;
        host.posZ = 0.0D;
        PathNavigate navigator = mock(PathNavigate.class);
        when(host.getNavigator()).thenReturn(navigator);
        EntityLiving target = mock(EntityLiving.class);
        target.worldObj = world;
        target.isDead = false;
        target.posX = 1.0D;
        target.posY = 64.0D;
        target.posZ = 0.0D;
        when(target.getCommandSenderName()).thenReturn("Bob");
        when(target.getEntityId()).thenReturn(77);
        when(world.getEntityByID(77)).thenReturn(target);
        when(world.getEntityByID(70)).thenReturn(host);
        when(world.getEntitiesWithinAABB(eq(EntityLivingBase.class), any(AxisAlignedBB.class)))
            .thenReturn(Collections.singletonList(target));
        Session session = mobSession(host, world);

        Config.neuralControlMovementControlEnabled = false;
        assertThrows(LuaException.class, () -> session.target.follow(77, 2.0D));
        assertThrows(LuaException.class, () -> session.target.guard(8.0D));
        assertThrows(LuaException.class, () -> session.target.lookAt(1.0D, 64.0D, 0.0D));
        assertThrows(LuaException.class, () -> session.target.mount(77));
        assertThrows(LuaException.class, () -> session.target.dismount());
        Config.neuralControlMovementControlEnabled = true;

        assertTrue(session.target.follow(77, 2.0D));
        clearInvocations(navigator);
        clock.set(0);
        session.target.onServerTick(session.context);
        verify(navigator).clearPathEntity();
        verify(navigator, never()).getPathToXYZ(any(Double.class), any(Double.class), any(Double.class));

        target.isDead = true;
        clearInvocations(navigator);
        clock.set(10);
        session.target.onServerTick(session.context);
        verify(navigator, never()).getPathToXYZ(any(Double.class), any(Double.class), any(Double.class));
        target.isDead = false;
        assertFalse(session.target.follow(70, 2.0D));
        target.isDead = true;
        assertFalse(session.target.follow(77, 2.0D));
        target.isDead = false;
        target.posX = 999.0D;
        assertFalse(session.target.follow(77, 2.0D));
        target.posX = 5.0D;
        target.worldObj = world(1);
        assertFalse(session.target.follow(77, 2.0D));
        target.worldObj = world;
        target.posX = 1.0D;
        assertFalse(session.target.follow("Nobody", 2.0D));
        assertThrows(LuaException.class, () -> session.target.follow(new Object(), 2.0D));
        assertThrows(LuaException.class, () -> session.target.follow(null, 2.0D));

        assertTrue(session.target.guard(8.0D));
        clearInvocations(navigator);
        clock.set(20);
        session.target.onServerTick(session.context);
        verify(navigator).clearPathEntity();
        verify(navigator, never()).getPathToXYZ(any(Double.class), any(Double.class), any(Double.class));
        assertThrows(LuaException.class, () -> session.target.guard(Double.NaN));
        assertThrows(LuaException.class, () -> session.target.guard(1.0D, 0.0D, 0.0D, Double.POSITIVE_INFINITY));

        assertTrue(session.target.guard(8.0D));
        Config.neuralControlMovementControlEnabled = false;
        clearInvocations(navigator);
        clock.set(30);
        session.target.onServerTick(session.context);
        verify(navigator).clearPathEntity();
        Config.neuralControlMovementControlEnabled = true;
    }

    @Test
    void sneakingSprintRestoresOnInvalidation() throws Exception {
        World world = world(0);
        EntityLiving host = mock(EntityLiving.class);
        host.worldObj = world;
        host.isDead = false;
        when(host.isSneaking()).thenReturn(true);
        when(host.isSprinting()).thenReturn(true);
        Session session = mobSession(host, world);
        assertTrue(session.target.sneak(false));
        assertTrue(session.target.sprint(false));
        verify(host, never()).setSneaking(true);
        verify(host, never()).setSprinting(true);
        session.target.onInvalidate(session.context, NeuralModuleInvalidationReason.UNWORN);
        verify(host).setSneaking(true);
        verify(host).setSprinting(true);
    }

    @Test
    void capabilityUnsupportedHostsRejectClearly() throws Exception {
        World world = world(0);
        EntityLiving zombie = mock(EntityLiving.class);
        zombie.worldObj = world;
        zombie.isDead = false;
        Session session = mobSession(zombie, world);
        assertThrows(LuaException.class, () -> session.target.love());
        assertThrows(LuaException.class, () -> session.target.endLove());
        assertThrows(LuaException.class, () -> session.target.shear());
        assertThrows(LuaException.class, () -> session.target.sit(true));
        assertThrows(LuaException.class, () -> session.target.setAngry(true));
        assertThrows(LuaException.class, () -> session.target.setPowered(true));
    }

    @Test
    void sneakSprintAndMountDismount() throws Exception {
        World world = world(0);
        EntityLiving host = mock(EntityLiving.class);
        host.worldObj = world;
        host.isDead = false;
        host.posX = 0.0D;
        host.posY = 64.0D;
        host.posZ = 0.0D;
        when(host.isSneaking()).thenReturn(false);
        when(host.isSprinting()).thenReturn(false);
        Entity vehicle = mock(Entity.class);
        vehicle.worldObj = world;
        vehicle.isDead = false;
        vehicle.posY = 64.0D;
        when(vehicle.getEntityId()).thenReturn(88);
        when(world.getEntityByID(88)).thenReturn(vehicle);
        Session session = mobSession(host, world);

        Config.neuralControlMovementControlEnabled = false;
        assertThrows(LuaException.class, () -> session.target.mount(88));
        assertThrows(LuaException.class, () -> session.target.dismount());
        Config.neuralControlMovementControlEnabled = true;

        assertTrue(session.target.sneak(true));
        verify(host).setSneaking(true);
        assertTrue(session.target.sprint(true));
        verify(host).setSprinting(true);
        assertTrue(session.target.enableAI());
        verify(host).setSneaking(false);
        verify(host).setSprinting(false);
        clearInvocations(host);

        assertTrue(session.target.mount(88));
        verify(host).mountEntity(vehicle);
        host.ridingEntity = vehicle;
        assertTrue(session.target.dismount());
        verify(host).mountEntity(null);
        host.ridingEntity = null;
        assertFalse(session.target.dismount());

        assertFalse(session.target.mount(999));
        when(world.getEntityByID(77)).thenReturn(host);
        assertFalse(session.target.mount(77));
        vehicle.riddenByEntity = mock(Entity.class);
        assertFalse(session.target.mount(88));
        vehicle.riddenByEntity = null;
        vehicle.posX = 100.0D;
        assertFalse(session.target.mount(88));

        Entity other = mock(Entity.class);
        other.worldObj = world;
        other.isDead = false;
        when(other.getEntityId()).thenReturn(99);
        when(world.getEntityByID(99)).thenReturn(other);
        assertTrue(session.target.sneak(true));
        session.target.onInvalidate(session.context, NeuralModuleInvalidationReason.UNWORN);
        verify(host).setSneaking(false);
    }

    @Test
    void combatAttackIgniteAndExtinguish() throws Exception {
        World world = world(0);
        EntityLiving host = mock(EntityLiving.class);
        host.worldObj = world;
        host.isDead = false;
        host.posX = 0.0D;
        host.posY = 64.0D;
        host.posZ = 0.0D;
        EntityLiving target = mock(EntityLiving.class);
        target.worldObj = world;
        target.isDead = false;
        target.posX = 2.0D;
        target.posY = 64.0D;
        target.posZ = 0.0D;
        target.hurtResistantTime = 0;
        when(target.getEntityId()).thenReturn(55);
        when(target.getCommandSenderName()).thenReturn("Bob");
        when(world.getEntityByID(55)).thenReturn(target);
        when(target.attackEntityFrom(any(DamageSource.class), anyFloat())).thenReturn(true);
        Session session = mobSession(host, world);

        assertTrue(session.target.attack(55));
        verify(host).swingItem();
        verify(target).attackEntityFrom(any(DamageSource.class), eq(1.0F));
        when(world.getEntitiesWithinAABB(eq(EntityLivingBase.class), any(AxisAlignedBB.class)))
            .thenReturn(Collections.singletonList(target));
        target.posX = 2.0D;
        assertTrue(session.target.attack("Bob"));
        verify(target, org.mockito.Mockito.times(2)).attackEntityFrom(any(DamageSource.class), eq(1.0F));

        clearInvocations(target);
        target.posX = 10.0D;
        assertFalse(session.target.attack(55));
        verify(target, never()).attackEntityFrom(any(DamageSource.class), anyFloat());
        target.posX = 2.0D;
        target.hurtResistantTime = 5;
        assertFalse(session.target.attack(55));
        target.hurtResistantTime = 0;
        assertThrows(LuaException.class, () -> session.target.attack(""));
        assertThrows(LuaException.class, () -> session.target.attack(1.5D));
        assertThrows(LuaException.class, () -> session.target.attack(new Object()));

        assertTrue(session.target.ignite(5));
        verify(host).setFire(100);
        assertThrows(LuaException.class, () -> session.target.ignite(0));
        assertThrows(LuaException.class, () -> session.target.ignite(61));
        assertTrue(session.target.extinguish());
        verify(host).extinguish();

        Config.neuralControlCombatControlEnabled = false;
        assertThrows(LuaException.class, () -> session.target.attack(55));
        assertThrows(LuaException.class, () -> session.target.ignite(5));
        assertThrows(LuaException.class, () -> session.target.extinguish());
        Config.neuralControlCombatControlEnabled = true;

        World playerWorld = world(1);
        EntityPlayerMP player = playerMP(ALICE, playerWorld);
        player.posX = 0.0D;
        player.posY = 64.0D;
        player.posZ = 0.0D;
        EntityLiving playerTarget = mock(EntityLiving.class);
        playerTarget.worldObj = playerWorld;
        playerTarget.isDead = false;
        playerTarget.posX = 2.0D;
        playerTarget.posY = 64.0D;
        playerTarget.posZ = 0.0D;
        playerTarget.hurtResistantTime = 0;
        when(playerTarget.getEntityId()).thenReturn(56);
        when(playerWorld.getEntityByID(56)).thenReturn(playerTarget);
        NeuralControlModuleTarget.setWearerResolverForTest(id -> player);
        Session playerSession = playerSession(playerWorld, player);
        assertTrue(playerSession.target.attack(56));
        verify(player).swingItem();
        verify(player).attackTargetEntityWithCurrentItem(playerTarget);
    }

    @Test
    void vitalsDamageHealGatesAndBounds() throws Exception {
        World world = world(0);
        EntityLiving host = mock(EntityLiving.class);
        host.worldObj = world;
        host.isDead = false;
        when(host.attackEntityFrom(any(DamageSource.class), anyFloat())).thenReturn(true);
        Session session = mobSession(host, world);

        assertTrue(session.target.heal(5.0D));
        verify(host).heal(5.0F);
        assertTrue(session.target.damage(7.0D));
        verify(host).attackEntityFrom(eq(DamageSource.generic), eq(7.0F));
        assertTrue(session.target.damage(20.0D));
        assertThrows(LuaException.class, () -> session.target.damage(0.0D));
        assertThrows(LuaException.class, () -> session.target.damage(20.1D));
        assertThrows(LuaException.class, () -> session.target.heal(-1.0D));
        assertThrows(LuaException.class, () -> session.target.heal(Double.NaN));

        Config.neuralControlVitalsEnabled = false;
        assertThrows(LuaException.class, () -> session.target.damage(2.0D));
        assertThrows(LuaException.class, () -> session.target.heal(2.0D));
        Config.neuralControlVitalsEnabled = true;

        when(host.attackEntityFrom(any(DamageSource.class), anyFloat())).thenReturn(false);
        clock.set(100);
        Config.neuralControlMaxActionsPerSecond = 1;
        assertFalse(session.target.damage(2.0D));
        assertTrue(session.target.heal(2.0D));

        EntityMinecartEmpty cart = new EntityMinecartEmpty(world);
        cart.worldObj = world;
        cart.isDead = false;
        Session cartSession = mobSession(cart, world);
        LuaException hostError = assertThrows(LuaException.class, () -> cartSession.target.damage(2.0D));
        assertTrue(
            hostError.getMessage()
                .contains("EntityLivingBase"));
        assertThrows(LuaException.class, () -> cartSession.target.heal(2.0D));
    }

    @Test
    void capabilityDispatchGatesAndCommittedState() throws Exception {
        World world = world(0);
        EntityLiving host = mock(EntityLiving.class);
        host.worldObj = world;
        host.isDead = false;
        Session session = mobSession(host, world);
        Config.neuralControlCapabilitiesEnabled = false;
        LuaException disabled = assertThrows(LuaException.class, () -> session.target.sit(true));
        assertTrue(
            disabled.getMessage()
                .contains("capabilities are disabled"));
        Config.neuralControlCapabilitiesEnabled = true;

        EntityWolf wolf = mock(EntityWolf.class);
        wolf.worldObj = world;
        wolf.isDead = false;
        when(wolf.isTamed()).thenReturn(true);
        Session wolfSession = mobSession(wolf, world);
        assertTrue(wolfSession.target.sit(true));
        verify(wolf).setSitting(true);
        wolfSession.target.onInvalidate(wolfSession.context, NeuralModuleInvalidationReason.UNWORN);
        verify(wolf, never()).setSitting(false);
        EntityWolf untamed = mock(EntityWolf.class);
        untamed.worldObj = world;
        untamed.isDead = false;
        when(untamed.isTamed()).thenReturn(false);
        Session untamedSession = mobSession(untamed, world);
        LuaException untamedError = assertThrows(LuaException.class, () -> untamedSession.target.sit(true));
        assertTrue(
            untamedError.getMessage()
                .contains("tamed EntityTameable"));

        EntityCow cow = mock(EntityCow.class);
        cow.worldObj = world;
        cow.isDead = false;
        Session cowSession = mobSession(cow, world);
        assertTrue(cowSession.target.love());
        verify(cow).func_146082_f(null);
        assertTrue(cowSession.target.endLove());
        verify(cow).resetInLove();
        assertTrue(cowSession.target.setBaby(true));
        verify(cow).setGrowingAge(-24000);
        assertTrue(cowSession.target.grow());
        verify(cow).setGrowingAge(0);
        EntitySheep sheep = mock(EntitySheep.class);
        sheep.worldObj = world;
        sheep.isDead = false;
        when(sheep.isChild()).thenReturn(false);
        when(sheep.getSheared()).thenReturn(false);
        Session sheepSession = mobSession(sheep, world);
        assertTrue(sheepSession.target.shear());
        verify(sheep).setSheared(true);
        when(sheep.getSheared()).thenReturn(true);
        assertFalse(sheepSession.target.shear());
        when(sheep.isChild()).thenReturn(true);
        assertFalse(sheepSession.target.shear());

        EntityWolf angryWolf = mock(EntityWolf.class);
        angryWolf.worldObj = world;
        angryWolf.isDead = false;
        Session angryWolfSession = mobSession(angryWolf, world);
        assertTrue(angryWolfSession.target.setAngry(true));
        verify(angryWolf).setAngry(true);
        EntityPigZombie pigman = mock(EntityPigZombie.class);
        pigman.worldObj = world;
        pigman.isDead = false;
        Session pigmanSession = mobSession(pigman, world);
        assertTrue(pigmanSession.target.setAngry(true));
        assertEquals(
            Integer.valueOf(400),
            Integer.valueOf(((Number) readField(pigman, "angerLevel", "field_70837_d")).intValue()));
        assertTrue(pigmanSession.target.setAngry(false));
        assertEquals(
            Integer.valueOf(0),
            Integer.valueOf(((Number) readField(pigman, "angerLevel", "field_70837_d")).intValue()));
        LuaException angryError = assertThrows(LuaException.class, () -> cowSession.target.setAngry(true));
        assertTrue(
            angryError.getMessage()
                .contains("EntityWolf or EntityPigZombie"));

        EntityCreeper creeper = mock(EntityCreeper.class);
        creeper.worldObj = world;
        creeper.isDead = false;
        DataWatcher dataWatcher = mock(DataWatcher.class);
        when(creeper.getDataWatcher()).thenReturn(dataWatcher);
        Session creeperSession = mobSession(creeper, world);
        assertTrue(creeperSession.target.setPowered(true));
        verify(dataWatcher).updateObject(17, Byte.valueOf((byte) 1));
        assertTrue(creeperSession.target.setPowered(false));
        verify(dataWatcher).updateObject(17, Byte.valueOf((byte) 0));

        EntityLiving persistent = mock(EntityLiving.class);
        persistent.worldObj = world;
        persistent.isDead = false;
        Session persistentSession = mobSession(persistent, world);
        assertTrue(persistentSession.target.setPersistent(true));
        assertEquals(Boolean.TRUE, readField(persistent, "persistenceRequired", "field_82179_bU"));
        assertTrue(persistentSession.target.setPersistent(false));
        assertEquals(Boolean.FALSE, readField(persistent, "persistenceRequired", "field_82179_bU"));

        EntityPlayerMP player = playerMP(ALICE, world);
        NeuralControlModuleTarget.setWearerResolverForTest(id -> player);
        Session playerSession = playerSession(world, player);
        assertTrue(playerSession.target.setPersistent(true));

        EntityMinecartEmpty cart = new EntityMinecartEmpty(world);
        cart.worldObj = world;
        cart.isDead = false;
        Session cartSession = mobSession(cart, world);
        LuaException livingError = assertThrows(LuaException.class, () -> cartSession.target.setPowered(true));
        assertTrue(
            livingError.getMessage()
                .contains("EntityLivingBase"));
        EntityLiving plainHost = mock(EntityLiving.class);
        plainHost.worldObj = world;
        plainHost.isDead = false;
        LuaException ageError = assertThrows(
            LuaException.class,
            () -> mobSession(plainHost, world).target.setBaby(true));
        assertTrue(
            ageError.getMessage()
                .contains("EntityAgeable"));
    }

    private static void writeField(Object target, Object value, String... names) throws Exception {
        for (Class<?> type = target.getClass(); type != null && type != Object.class; type = type.getSuperclass()) {
            for (String name : names) {
                try {
                    Field field = type.getDeclaredField(name);
                    field.setAccessible(true);
                    field.set(target, value);
                    return;
                } catch (NoSuchFieldException ignored) {
                    // Try the next field name or superclass.
                }
            }
        }
        throw new AssertionError("missing reflected field on " + target.getClass());
    }

    private static Object readField(Object target, String... names) throws Exception {
        for (Class<?> type = target.getClass(); type != null && type != Object.class; type = type.getSuperclass()) {
            for (String name : names) {
                try {
                    Field field = type.getDeclaredField(name);
                    field.setAccessible(true);
                    return field.get(target);
                } catch (NoSuchFieldException ignored) {
                    // Try the next field name or superclass.
                }
            }
        }
        throw new AssertionError("missing reflected field on " + target.getClass());
    }

    @Test
    void shootExtensionsAndBoatPropel() throws Exception {
        World ghastWorld = world(1);
        EntityGhast ghast = mock(EntityGhast.class);
        ghast.worldObj = ghastWorld;
        ghast.isDead = false;
        Session ghastSession = mobSession(ghast, ghastWorld);
        assertTrue(ghastSession.target.shoot(0.5D));
        verify(ghastWorld).spawnEntityInWorld(any(net.minecraft.entity.projectile.EntityLargeFireball.class));
        verify(ghast).playSound("mob.ghast.fireball", 1.0F, 1.0F);
        assertThrows(LuaException.class, () -> ghastSession.target.shoot(0.0D, 0.0D));
        Config.neuralControlShootEnabled = false;
        assertThrows(LuaException.class, () -> ghastSession.target.shoot(0.5D));
        Config.neuralControlShootEnabled = true;

        World snowWorld = world(2);
        EntitySnowman snowman = mock(EntitySnowman.class);
        snowman.worldObj = snowWorld;
        snowman.isDead = false;
        Session snowmanSession = mobSession(snowman, snowWorld);
        assertTrue(snowmanSession.target.shoot(0.5D));
        verify(snowWorld).spawnEntityInWorld(any(net.minecraft.entity.projectile.EntitySnowball.class));
        verify(snowman).playSound("random.bow", 1.0F, 1.0F);
        assertThrows(LuaException.class, () -> snowmanSession.target.shoot(0.05D));
        assertThrows(LuaException.class, () -> snowmanSession.target.shoot(5.0D));

        EntityPig pig = mock(EntityPig.class);
        pig.worldObj = snowWorld;
        pig.isDead = false;
        Session pigSession = mobSession(pig, snowWorld);
        LuaException shootHost = assertThrows(LuaException.class, () -> pigSession.target.shoot(0.5D));
        assertTrue(
            shootHost.getMessage()
                .contains("EntityGhast"));

        World boatWorld = world(3);
        net.minecraft.entity.item.EntityBoat boat = mock(net.minecraft.entity.item.EntityBoat.class);
        boat.worldObj = boatWorld;
        boat.isDead = false;
        boat.rotationYaw = 0.0F;
        boat.velocityChanged = false;
        Session boatSession = mobSession(boat, boatWorld);
        assertTrue(boatSession.target.propel(1.0D));
        assertEquals(0.0D, boat.motionX, 0.0001D);
        assertEquals(0.1D, boat.motionZ, 0.0001D);
        assertTrue(boat.velocityChanged);
        assertThrows(LuaException.class, () -> boatSession.target.propel(3.0D));
    }

    private static final class ProbeBasicItem extends Item {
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
        return new Session(target, context);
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
        return new Session(target, context);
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
        net.minecraft.entity.player.PlayerCapabilities capabilities = new net.minecraft.entity.player.PlayerCapabilities();
        capabilities.allowEdit = true;
        try {
            Field field = net.minecraft.entity.player.EntityPlayer.class.getDeclaredField("capabilities");
            field.setAccessible(true);
            field.set(player, capabilities);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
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

    private static final class Session {

        private final NeuralControlModuleTarget target;
        private final TestContext context;

        private Session(NeuralControlModuleTarget target, TestContext context) {
            this.target = target;
            this.context = context;
        }
    }

    private static final class TestContext implements NeuralModuleContext {

        private final NeuralHost host;
        private final NeuralComputer computer;
        private final World world;
        private final ItemStack moduleStack = TestNeuralModuleItems.neuralControlStack();
        private final String ownerId;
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
