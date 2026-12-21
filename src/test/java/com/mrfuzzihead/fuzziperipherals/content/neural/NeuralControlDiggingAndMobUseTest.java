package com.mrfuzzihead.fuzziperipherals.content.neural;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyFloat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBow;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldServer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.network.neural.NeuralControlFeedbackMessage;

import dan200.computercraft.api.lua.LuaException;

/**
 * K5a deferred interaction coverage: dedicated block digging (dig/stopDigging), hardness-only instant breaks, tool
 * speed/durability, drops, protection/no-edit/reach denial, opt-out gates, tick progress/cleanup, and capability-based
 * mob use (food/bow) with unsupported/missing-host and opt-out errors.
 */
class NeuralControlDiggingAndMobUseTest {

    private static final UUID ALICE = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");

    private final AtomicInteger nextComputerId = new AtomicInteger(4000);
    private final AtomicLong clock = new AtomicLong();

    private boolean oldKineticEnabled;
    private int oldMaxActions;
    private int oldCooldown;
    private int oldUseDuration;
    private boolean oldUseWorldInteractionEnabled;
    private boolean oldDiggingEnabled;
    private int oldDigMaxDuration;
    private boolean oldMobUseEnabled;

    @BeforeEach
    void setUp() {
        oldKineticEnabled = Config.neuralControlEnabled;
        oldMaxActions = Config.neuralControlMaxActionsPerSecond;
        oldCooldown = Config.neuralControlActionCooldownTicks;
        oldUseDuration = Config.neuralControlUseMaxDuration;
        oldUseWorldInteractionEnabled = Config.neuralControlUseWorldInteractionEnabled;
        oldDiggingEnabled = Config.neuralControlDiggingEnabled;
        oldDigMaxDuration = Config.neuralControlDigMaxDuration;
        oldMobUseEnabled = Config.neuralControlMobUseEnabled;

        Config.neuralControlEnabled = true;
        Config.neuralControlMaxActionsPerSecond = 20;
        Config.neuralControlActionCooldownTicks = 0;
        Config.neuralControlUseMaxDuration = 200;
        Config.neuralControlUseWorldInteractionEnabled = true;
        Config.neuralControlDiggingEnabled = true;
        Config.neuralControlDigMaxDuration = 200;
        Config.neuralControlMobUseEnabled = true;

        NeuralControlModuleTarget.resetTestSeams();
        NeuralControlModuleTarget.setTickSourceForTest(world -> clock.get());
    }

    @AfterEach
    void tearDown() {
        NeuralControlModuleTarget.resetTestSeams();
        Config.neuralControlEnabled = oldKineticEnabled;
        Config.neuralControlMaxActionsPerSecond = oldMaxActions;
        Config.neuralControlActionCooldownTicks = oldCooldown;
        Config.neuralControlUseMaxDuration = oldUseDuration;
        Config.neuralControlUseWorldInteractionEnabled = oldUseWorldInteractionEnabled;
        Config.neuralControlDiggingEnabled = oldDiggingEnabled;
        Config.neuralControlDigMaxDuration = oldDigMaxDuration;
        Config.neuralControlMobUseEnabled = oldMobUseEnabled;
    }

    @Test
    void digValidatesDurationGateAndBlockTargetWithoutConsumingActions() throws Exception {
        World world = world(0);
        EntityLiving host = mob(world, 0.0D, 64.0D, 0.0D);
        Session session = mobSession(host, world);
        assertThrows(LuaException.class, () -> session.target.dig(0));
        assertThrows(LuaException.class, () -> session.target.dig(201));

        Config.neuralControlDiggingEnabled = false;
        LuaException disabled = assertThrows(LuaException.class, () -> session.target.dig(10));
        assertTrue(
            disabled.getMessage()
                .contains("disabled"));
        Config.neuralControlDiggingEnabled = true;

        LuaException noTarget = assertThrows(LuaException.class, () -> session.target.dig(10));
        assertTrue(
            noTarget.getMessage()
                .contains("within reach"));

        Block air = block(true, 0.0F);
        when(world.getBlock(1, 64, 0)).thenReturn(air);
        when(world.getBlockMetadata(1, 64, 0)).thenReturn(0);
        when(world.rayTraceBlocks(any(Vec3.class), any(Vec3.class), eq(false))).thenReturn(hit(1, 64, 0));
        LuaException airError = assertThrows(LuaException.class, () -> session.target.dig(10));
        assertTrue(
            airError.getMessage()
                .contains("within reach"));

        Block unbreakable = block(false, -1.0F);
        when(world.getBlock(1, 64, 0)).thenReturn(unbreakable);
        LuaException unbreakableError = assertThrows(LuaException.class, () -> session.target.dig(10));
        assertTrue(
            unbreakableError.getMessage()
                .contains("unbreakable"));

        world.isRemote = true;
        LuaException remoteError = assertThrows(LuaException.class, () -> session.target.dig(10));
        assertTrue(
            remoteError.getMessage()
                .contains("server world"));
        world.isRemote = false;

        net.minecraft.entity.item.EntityMinecartEmpty cart = new net.minecraft.entity.item.EntityMinecartEmpty(world);
        cart.worldObj = world;
        cart.isDead = false;
        Session cartSession = mobSession(cart, world);
        LuaException hostError = assertThrows(LuaException.class, () -> cartSession.target.dig(10));
        assertTrue(
            hostError.getMessage()
                .contains("EntityLivingBase"));

        Config.neuralControlMaxActionsPerSecond = 1;
        assertThrows(LuaException.class, () -> session.target.dig(10));
        Block breakable = block(false, 0.0F);
        when(world.getBlock(1, 64, 0)).thenReturn(breakable);
        when(world.setBlockToAir(1, 64, 0)).thenReturn(true);
        assertTrue(session.target.dig(10));
        assertThrows(LuaException.class, () -> session.target.stopDigging());
    }

    @Test
    void digInstantBreaksHardnessZeroBlockWithDropsAndReachRay() throws Exception {
        World world = world(0);
        EntityLiving host = mob(world, 0.0D, 64.0D, 0.0D);
        Block block = block(false, 0.0F);
        ItemStack drop = new ItemStack(new ProbeBasicItem(), 1);
        when(block.getDrops(world, 1, 64, 0, 0, 0)).thenReturn(new ArrayList<>(Collections.singletonList(drop)));
        when(world.getBlock(1, 64, 0)).thenReturn(block);
        when(world.getBlockMetadata(1, 64, 0)).thenReturn(0);
        when(world.rayTraceBlocks(any(Vec3.class), any(Vec3.class), eq(false))).thenReturn(hit(1, 64, 0));
        when(world.setBlockToAir(1, 64, 0)).thenReturn(true);
        Session session = mobSession(host, world);

        assertTrue(session.target.dig(10));
        verify(host).swingItem();
        verify(world).setBlockToAir(1, 64, 0);
        verify(block).onBlockDestroyedByPlayer(world, 1, 64, 0, 0);
        verify(world).spawnEntityInWorld(any(Entity.class));
        verify(world).rayTraceBlocks(any(Vec3.class), any(Vec3.class), eq(false));
    }

    @Test
    void digProgressUsesHardnessAndExpiresWithoutBreaking() throws Exception {
        World world = world(0);
        EntityLiving host = mob(world, 0.0D, 64.0D, 0.0D);
        Block block = block(false, 1.0F);
        when(world.getBlock(1, 64, 0)).thenReturn(block);
        when(world.getBlockMetadata(1, 64, 0)).thenReturn(0);
        when(world.setBlockToAir(1, 64, 0)).thenReturn(true);
        when(world.rayTraceBlocks(any(Vec3.class), any(Vec3.class), eq(false))).thenReturn(hit(1, 64, 0));
        Session session = mobSession(host, world);

        assertTrue(session.target.dig(10));
        clock.set(5);
        session.target.onServerTick(session.context);
        verify(world, never()).setBlockToAir(1, 64, 0);
        clock.set(10);
        session.target.onServerTick(session.context);
        verify(world, never()).setBlockToAir(1, 64, 0);

        clock.set(10);
        assertTrue(session.target.dig(100));
        clock.set(110);
        session.target.onServerTick(session.context);
        verify(world).setBlockToAir(1, 64, 0);
    }

    @Test
    void digToolSpeedAndDurabilityApplyToMobProgress() throws Exception {
        World world = world(0);
        EntityLiving host = mob(world, 0.0D, 64.0D, 0.0D);
        ProbeDigItem item = new ProbeDigItem(10.0F, true);
        ItemStack tool = new ItemStack(item);
        when(host.getHeldItem()).thenReturn(tool);
        Block block = block(false, 1.0F);
        when(world.getBlock(1, 64, 0)).thenReturn(block);
        when(world.getBlockMetadata(1, 64, 0)).thenReturn(0);
        when(world.setBlockToAir(1, 64, 0)).thenReturn(true);
        when(world.rayTraceBlocks(any(Vec3.class), any(Vec3.class), eq(false))).thenReturn(hit(1, 64, 0));
        Session session = mobSession(host, world);

        assertTrue(session.target.dig(3));
        clock.set(3);
        session.target.onServerTick(session.context);
        verify(world).setBlockToAir(1, 64, 0);
        assertTrue(item.damageCalls == 1 && tool.getItemDamage() == 1);
    }

    @Test
    void digPlayerHostUsesVanillaHarvestAndDrops() throws Exception {
        World world = world(0);
        EntityPlayerMP player = playerMP(ALICE, world);
        SkillCapabilities.setAllowEdit(player, true);
        player.posX = 0.0D;
        player.posY = 64.0D;
        player.posZ = 0.0D;
        when(player.getLook(1.0F)).thenReturn(Vec3.createVectorHelper(0.0D, 0.0D, 1.0D));
        when(player.getEyeHeight()).thenReturn(0.0F);
        Block block = block(false, 0.0F);
        when(world.getBlock(1, 64, 0)).thenReturn(block);
        when(world.getBlockMetadata(1, 64, 0)).thenReturn(0);
        when(world.rayTraceBlocks(any(Vec3.class), any(Vec3.class), eq(false))).thenReturn(hit(1, 64, 0));
        when(block.removedByPlayer(world, player, 1, 64, 0, true)).thenReturn(true);
        NeuralControlModuleTarget.setWearerResolverForTest(id -> player);
        Session session = playerSession(world, player);

        assertTrue(session.target.dig(10));
        verify(block).harvestBlock(world, player, 1, 64, 0, 0);
        verify(block).onBlockDestroyedByPlayer(world, 1, 64, 0, 0);
    }

    @Test
    void digProtectionAndNoEditDeniedWithoutWorldMutation() throws Exception {
        WorldServer protectedWorld = mock(WorldServer.class);
        protectedWorld.loadedEntityList = new ArrayList<>();
        EntityPlayerMP player = playerMP(ALICE, protectedWorld);
        SkillCapabilities.setAllowEdit(player, true);
        player.posX = 0.0D;
        player.posY = 64.0D;
        player.posZ = 0.0D;
        when(player.getLook(1.0F)).thenReturn(Vec3.createVectorHelper(0.0D, 0.0D, 1.0D));
        when(player.getEyeHeight()).thenReturn(0.0F);
        Block block = block(false, 0.0F);
        when(protectedWorld.getBlock(1, 64, 0)).thenReturn(block);
        when(protectedWorld.getBlockMetadata(1, 64, 0)).thenReturn(0);
        when(protectedWorld.rayTraceBlocks(any(Vec3.class), any(Vec3.class), eq(false))).thenReturn(hit(1, 64, 0));
        when(protectedWorld.canMineBlock(player, 1, 64, 0)).thenReturn(false);
        NeuralControlModuleTarget.setWearerResolverForTest(id -> player);
        Session protectedSession = playerSession(protectedWorld, player);

        LuaException protectedError = assertThrows(LuaException.class, () -> protectedSession.target.dig(10));
        assertTrue(
            protectedError.getMessage()
                .contains("protected"));
        verify(protectedWorld, never()).setBlockToAir(1, 64, 0);
        verify(block, never()).removedByPlayer(any(), any(), anyInt(), anyInt(), anyInt(), eq(true));

        World world = world(0);
        EntityPlayerMP noEditPlayer = playerMP(ALICE, world);
        SkillCapabilities.setAllowEdit(noEditPlayer, false);
        noEditPlayer.posX = 0.0D;
        noEditPlayer.posY = 64.0D;
        noEditPlayer.posZ = 0.0D;
        when(noEditPlayer.getLook(1.0F)).thenReturn(Vec3.createVectorHelper(0.0D, 0.0D, 1.0D));
        when(noEditPlayer.getEyeHeight()).thenReturn(0.0F);
        Block noEditBlock = block(false, 0.0F);
        when(world.getBlock(1, 64, 0)).thenReturn(noEditBlock);
        when(world.getBlockMetadata(1, 64, 0)).thenReturn(0);
        when(world.rayTraceBlocks(any(Vec3.class), any(Vec3.class), eq(false))).thenReturn(hit(1, 64, 0));
        NeuralControlModuleTarget.setWearerResolverForTest(id -> noEditPlayer);
        Session noEditSession = playerSession(world, noEditPlayer);
        LuaException noEditError = assertThrows(LuaException.class, () -> noEditSession.target.dig(10));
        assertTrue(
            noEditError.getMessage()
                .contains("adventure or no-edit"));
        verify(world, never()).setBlockToAir(1, 64, 0);
    }

    @Test
    void digBroadcastsSwingAndBreakProgressAnimation() throws Exception {
        World world = world(0);
        EntityLiving host = mob(world, 0.0D, 64.0D, 0.0D);
        Block block = block(false, 1.0F);
        when(world.getBlock(1, 64, 0)).thenReturn(block);
        when(world.getBlockMetadata(1, 64, 0)).thenReturn(0);
        when(world.setBlockToAir(1, 64, 0)).thenReturn(true);
        when(world.rayTraceBlocks(any(Vec3.class), any(Vec3.class), eq(false))).thenReturn(hit(1, 64, 0));
        Session session = mobSession(host, world);

        assertTrue(session.target.dig(10));
        verify(host).swingItem();
        clock.set(5);
        session.target.onServerTick(session.context);
        verify(host, atLeastOnce()).swingItem();
        verify(world, atLeastOnce())
            .destroyBlockInWorldPartially(eq(host.getEntityId()), eq(1), eq(64), eq(0), anyInt());
        clearInvocations(world);
        assertTrue(session.target.stopDigging());
        verify(world).destroyBlockInWorldPartially(eq(host.getEntityId()), eq(1), eq(64), eq(0), eq(-1));
    }

    @Test
    void playerDigSendsClientSwingFeedbackWhileActive() throws Exception {
        World world = world(0);
        EntityPlayerMP player = playerMP(ALICE, world);
        SkillCapabilities.setAllowEdit(player, true);
        player.posX = 0.0D;
        player.posY = 64.0D;
        player.posZ = 0.0D;
        when(player.getLook(1.0F)).thenReturn(Vec3.createVectorHelper(0.0D, 0.0D, 1.0D));
        when(player.getEyeHeight()).thenReturn(0.0F);
        Block block = block(false, 1.0F);
        when(world.getBlock(1, 64, 0)).thenReturn(block);
        when(world.getBlockMetadata(1, 64, 0)).thenReturn(0);
        when(world.rayTraceBlocks(any(Vec3.class), any(Vec3.class), eq(false))).thenReturn(hit(1, 64, 0));
        when(block.getPlayerRelativeBlockHardness(player, world, 1, 64, 0)).thenReturn(0.1F);
        List<Integer> feedbackActions = new ArrayList<>();
        NeuralControlModuleTarget.setFeedbackSenderForTest((sender, action, duration) -> feedbackActions.add(action));
        NeuralControlModuleTarget.setWearerResolverForTest(id -> player);
        Session session = playerSession(world, player);

        assertTrue(session.target.dig(10));
        verify(player).swingItem();
        assertEquals(1, feedbackActions.size());
        assertEquals(
            NeuralControlFeedbackMessage.ACTION_SWING,
            feedbackActions.get(0)
                .intValue());
        clock.set(4);
        session.target.onServerTick(session.context);
        verify(player, atLeastOnce()).swingItem();
        assertTrue(feedbackActions.size() >= 2);
        assertTrue(
            feedbackActions.stream()
                .allMatch(action -> action == NeuralControlFeedbackMessage.ACTION_SWING));
        assertTrue(session.target.stopDigging());
    }

    @Test
    void digContinuesSameTargetProgressAndResetsOnTargetChange() throws Exception {
        World world = world(0);
        EntityLiving host = mob(world, 0.0D, 64.0D, 0.0D);
        Block block = block(false, 1.0F);
        when(world.getBlock(1, 64, 0)).thenReturn(block);
        when(world.getBlockMetadata(1, 64, 0)).thenReturn(0);
        when(world.rayTraceBlocks(any(Vec3.class), any(Vec3.class), eq(false))).thenReturn(hit(1, 64, 0));
        Session session = mobSession(host, world);

        assertTrue(session.target.dig(10));
        clock.set(5);
        assertTrue(session.target.dig(100));
        clock.set(25);
        session.target.onServerTick(session.context);
        verify(world).destroyBlockInWorldPartially(eq(host.getEntityId()), eq(1), eq(64), eq(0), eq(2));

        Block other = block(false, 1.0F);
        when(world.getBlock(2, 64, 0)).thenReturn(other);
        when(world.getBlockMetadata(2, 64, 0)).thenReturn(0);
        when(world.rayTraceBlocks(any(Vec3.class), any(Vec3.class), eq(false))).thenReturn(hit(2, 64, 0));
        clock.set(27);
        assertTrue(session.target.dig(30));
        verify(world).destroyBlockInWorldPartially(eq(host.getEntityId()), eq(1), eq(64), eq(0), eq(-1));
        clock.set(52);
        session.target.onServerTick(session.context);
        verify(world).destroyBlockInWorldPartially(eq(host.getEntityId()), eq(2), eq(64), eq(0), eq(2));
    }

    @Test
    void digProtectionRevokedDuringTickStopsAndClearsStage() throws Exception {
        WorldServer protectedWorld = mock(WorldServer.class);
        protectedWorld.loadedEntityList = new ArrayList<>();
        EntityPlayerMP player = playerMP(ALICE, protectedWorld);
        SkillCapabilities.setAllowEdit(player, true);
        player.posX = 0.0D;
        player.posY = 64.0D;
        player.posZ = 0.0D;
        when(player.getLook(1.0F)).thenReturn(Vec3.createVectorHelper(0.0D, 0.5D, 1.0D));
        when(player.getEyeHeight()).thenReturn(0.0F);
        Block block = block(false, 1.0F);
        when(protectedWorld.getBlock(1, 64, 0)).thenReturn(block);
        when(protectedWorld.getBlockMetadata(1, 64, 0)).thenReturn(0);
        when(protectedWorld.rayTraceBlocks(any(Vec3.class), any(Vec3.class), eq(false))).thenReturn(hit(1, 64, 0));
        when(block.getPlayerRelativeBlockHardness(player, protectedWorld, 1, 64, 0)).thenReturn(0.1F);
        when(block.removedByPlayer(protectedWorld, player, 1, 64, 0, true)).thenReturn(true);
        when(protectedWorld.canMineBlock(player, 1, 64, 0)).thenReturn(true);
        boolean oldTurtleProtection = dan200.computercraft.ComputerCraft.turtlesObeyBlockProtection;
        dan200.computercraft.ComputerCraft.turtlesObeyBlockProtection = false;
        try {
            NeuralControlModuleTarget.setWearerResolverForTest(id -> player);
            Session session = playerSession(protectedWorld, player);
            assertTrue(session.target.dig(10));
            clock.set(5);
            session.target.onServerTick(session.context);
            verify(protectedWorld).destroyBlockInWorldPartially(eq(player.getEntityId()), eq(1), eq(64), eq(0), eq(5));

            when(protectedWorld.canMineBlock(player, 1, 64, 0)).thenReturn(false);
            clock.set(6);
            session.target.onServerTick(session.context);
            verify(protectedWorld).destroyBlockInWorldPartially(eq(player.getEntityId()), eq(1), eq(64), eq(0), eq(-1));
            verify(block, never()).removedByPlayer(protectedWorld, player, 1, 64, 0, true);
            verify(block, never()).harvestBlock(protectedWorld, player, 1, 64, 0, 0);
            LuaException denied = assertThrows(LuaException.class, () -> session.target.dig(10));
            assertTrue(
                denied.getMessage()
                    .contains("protected"));
        } finally {
            dan200.computercraft.ComputerCraft.turtlesObeyBlockProtection = oldTurtleProtection;
        }
    }

    @Test
    void digConfigDisableDuringActiveDigStopsAndClearsStage() throws Exception {
        World world = world(0);
        EntityLiving host = mob(world, 0.0D, 64.0D, 0.0D);
        Block block = block(false, 1.0F);
        when(world.getBlock(1, 64, 0)).thenReturn(block);
        when(world.getBlockMetadata(1, 64, 0)).thenReturn(0);
        when(world.setBlockToAir(1, 64, 0)).thenReturn(true);
        when(world.rayTraceBlocks(any(Vec3.class), any(Vec3.class), eq(false))).thenReturn(hit(1, 64, 0));
        Session session = mobSession(host, world);
        assertTrue(session.target.dig(100));
        clock.set(5);
        session.target.onServerTick(session.context);
        verify(world).destroyBlockInWorldPartially(eq(host.getEntityId()), eq(1), eq(64), eq(0), eq(0));
        Config.neuralControlDiggingEnabled = false;
        clock.set(6);
        session.target.onServerTick(session.context);
        verify(world).destroyBlockInWorldPartially(eq(host.getEntityId()), eq(1), eq(64), eq(0), eq(-1));
        verify(world, never()).setBlockToAir(1, 64, 0);
        assertTrue(session.target.stopDigging());
    }

    @Test
    void mobUseBowBelowMinimumChargeDoesNotFire() throws Exception {
        World world = world(2);
        EntityLiving host = mob(world, 0.0D, 64.0D, 0.0D);
        ItemStack bow = new ItemStack(new ItemBow());
        when(host.getHeldItem()).thenReturn(bow);
        Session session = mobSession(host, world);
        assertTrue(session.target.use(1));
        clock.set(1);
        session.target.onServerTick(session.context);
        verify(world, never()).spawnEntityInWorld(any(EntityArrow.class));
    }

    @Test
    void stopDiggingAndInvalidationClearActiveDigState() throws Exception {
        World world = world(0);
        EntityLiving host = mob(world, 0.0D, 64.0D, 0.0D);
        Block block = block(false, 1.0F);
        when(world.getBlock(1, 64, 0)).thenReturn(block);
        when(world.getBlockMetadata(1, 64, 0)).thenReturn(0);
        when(world.setBlockToAir(1, 64, 0)).thenReturn(true);
        when(world.rayTraceBlocks(any(Vec3.class), any(Vec3.class), eq(false))).thenReturn(hit(1, 64, 0));
        Session session = mobSession(host, world);

        assertTrue(session.target.dig(100));
        clock.set(10);
        session.target.onServerTick(session.context);
        assertTrue(session.target.stopDigging());
        clock.set(50);
        session.target.onServerTick(session.context);
        verify(world, never()).setBlockToAir(1, 64, 0);

        clock.set(50);
        assertTrue(session.target.dig(100));
        session.target.onInvalidate(session.context, NeuralModuleInvalidationReason.UNWORN);
        clock.set(200);
        session.target.onServerTick(session.context);
        verify(world, never()).setBlockToAir(1, 64, 0);
    }

    @Test
    void mobUseEmptyUnsupportedHostItemAndOptOut() throws Exception {
        World world = world(0);
        EntityLiving host = mob(world, 0.0D, 64.0D, 0.0D);
        Session session = mobSession(host, world);
        when(host.getHeldItem()).thenReturn(null);
        assertFalse(session.target.use(10));

        when(host.getHeldItem()).thenReturn(new ItemStack(new ProbeBasicItem()));
        LuaException unsupported = assertThrows(LuaException.class, () -> session.target.use(10));
        assertTrue(
            unsupported.getMessage()
                .contains("not supported"));

        Config.neuralControlMobUseEnabled = false;
        when(host.getHeldItem()).thenReturn(new ItemStack(new ItemFood(8, 0.6F, true)));
        LuaException disabled = assertThrows(LuaException.class, () -> session.target.use(10));
        assertTrue(
            disabled.getMessage()
                .contains("disabled"));

        Config.neuralControlMobUseEnabled = true;
        net.minecraft.entity.item.EntityMinecartEmpty cart = new net.minecraft.entity.item.EntityMinecartEmpty(world);
        cart.worldObj = world;
        cart.isDead = false;
        Session cartSession = mobSession(cart, world);
        LuaException hostError = assertThrows(LuaException.class, () -> cartSession.target.use(10));
        assertTrue(
            hostError.getMessage()
                .contains("player or EntityLiving"));
    }

    @Test
    void mobUseFoodConsumesOneAndHeals() throws Exception {
        World world = world(0);
        EntityLiving host = mob(world, 0.0D, 64.0D, 0.0D);
        ItemStack beef = new ItemStack(new ItemFood(8, 0.6F, true), 2);
        when(host.getHeldItem()).thenReturn(beef);
        Session session = mobSession(host, world);

        assertTrue(session.target.use(40));
        assertEquals(1, beef.stackSize);
        verify(host).heal(8.0F);
        verify(host).setCurrentItemOrArmor(0, beef);

        ItemStack single = new ItemStack(new ItemFood(8, 0.6F, true), 1);
        EntityLiving secondHost = mob(world, 1.0D, 64.0D, 0.0D);
        when(secondHost.getHeldItem()).thenReturn(single);
        Session secondSession = mobSession(secondHost, world);
        assertTrue(secondSession.target.use(32));
        verify(secondHost).setCurrentItemOrArmor(0, null);
    }

    @Test
    void mobUseSchedulesShortFoodUseWithoutConsumption() throws Exception {
        World world = world(0);
        EntityLiving host = mob(world, 0.0D, 64.0D, 0.0D);
        ItemStack apple = new ItemStack(new ItemFood(4, 0.3F, false), 1);
        when(host.getHeldItem()).thenReturn(apple);
        Session session = mobSession(host, world);

        assertTrue(session.target.use(10));
        assertEquals(1, apple.stackSize);
        clock.set(10);
        session.target.onServerTick(session.context);
        assertEquals(1, apple.stackSize);
        verify(host, never()).heal(anyFloat());
        verify(host, never()).setCurrentItemOrArmor(eq(0), any());
    }

    @Test
    void mobUseBowFiresArrowOnCompletionAndPartialRelease() throws Exception {
        World world = world(0);
        EntityLiving host = mob(world, 0.0D, 64.0D, 0.0D);
        ItemStack bow = new ItemStack(new ItemBow());
        when(host.getHeldItem()).thenReturn(bow);
        Session session = mobSession(host, world);

        assertTrue(session.target.use(20));
        verify(world).spawnEntityInWorld(any(EntityArrow.class));
        assertTrue(bow.getItemDamage() == 1);
        verify(host).playSound("random.bow", 1.0F, 1.0F);

        World scheduledWorld = world(1);
        EntityLiving scheduledHost = mob(scheduledWorld, 0.0D, 64.0D, 0.0D);
        ItemStack scheduledBow = new ItemStack(new ItemBow());
        when(scheduledHost.getHeldItem()).thenReturn(scheduledBow);
        Session scheduled = mobSession(scheduledHost, scheduledWorld);
        clearInvocationsForScheduled(host, world);
        assertTrue(scheduled.target.use(10));
        verify(scheduledWorld, never()).spawnEntityInWorld(any(EntityArrow.class));
        clock.set(10);
        scheduled.target.onServerTick(scheduled.context);
        verify(scheduledWorld).spawnEntityInWorld(any(EntityArrow.class));
    }

    @Test
    void mobUseInvalidationCancelsPendingUse() throws Exception {
        World world = world(0);
        EntityLiving host = mob(world, 0.0D, 64.0D, 0.0D);
        ItemStack apple = new ItemStack(new ItemFood(4, 0.3F, false), 1);
        when(host.getHeldItem()).thenReturn(apple);
        Session session = mobSession(host, world);
        assertTrue(session.target.use(10));
        session.target.onInvalidate(session.context, NeuralModuleInvalidationReason.UNWORN);
        clock.set(20);
        session.target.onServerTick(session.context);
        assertEquals(1, apple.stackSize);
        verify(host, never()).heal(anyFloat());
    }

    private void clearInvocationsForScheduled(EntityLiving host, World world) {
        org.mockito.Mockito.clearInvocations(world);
    }

    private static EntityLiving mob(World world, double x, double y, double z) {
        EntityLiving host = mock(EntityLiving.class);
        host.worldObj = world;
        host.isDead = false;
        host.posX = x;
        host.posY = y;
        host.posZ = z;
        when(host.getLook(1.0F)).thenReturn(Vec3.createVectorHelper(0.0D, 0.0D, 1.0D));
        when(host.getEyeHeight()).thenReturn(0.0F);
        return host;
    }

    private static Block block(boolean air, float hardness) {
        Block block = mock(Block.class);
        when(block.isAir(any(), anyInt(), anyInt(), anyInt())).thenReturn(air);
        when(block.getBlockHardness(any(World.class), anyInt(), anyInt(), anyInt())).thenReturn(hardness);
        when(block.getMaterial()).thenReturn(Material.rock);
        when(block.getHarvestTool(anyInt())).thenReturn(null);
        when(block.getHarvestLevel(anyInt())).thenReturn(0);
        return block;
    }

    private static MovingObjectPosition hit(int x, int y, int z) {
        return new MovingObjectPosition(x, y, z, 1, Vec3.createVectorHelper(x + 0.5D, y + 0.5D, z + 0.5D));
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
        SkillCapabilities.attach(player);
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

    private static final class ProbeBasicItem extends Item {
    }

    private static final class ProbeDigItem extends Item {

        private final float speed;
        private final boolean harvest;
        private int damageCalls;

        private ProbeDigItem(float speed, boolean harvest) {
            this.speed = speed;
            this.harvest = harvest;
            setMaxDamage(16);
        }

        @Override
        public float getDigSpeed(ItemStack stack, Block block, int metadata) {
            return speed;
        }

        @Override
        public boolean canHarvestBlock(Block block, ItemStack stack) {
            return harvest;
        }

        @Override
        public boolean onBlockDestroyed(ItemStack stack, World world, Block block, int x, int y, int z,
            net.minecraft.entity.EntityLivingBase entity) {
            damageCalls++;
            stack.damageItem(1, entity);
            return true;
        }
    }

    private static final class SkillCapabilities {

        private static void attach(EntityPlayerMP player) {
            net.minecraft.entity.player.PlayerCapabilities capabilities = new net.minecraft.entity.player.PlayerCapabilities();
            capabilities.allowEdit = true;
            try {
                Field field = net.minecraft.entity.player.EntityPlayer.class.getDeclaredField("capabilities");
                field.setAccessible(true);
                field.set(player, capabilities);
            } catch (ReflectiveOperationException e) {
                throw new AssertionError("could not attach player capabilities", e);
            }
        }

        private static void setAllowEdit(EntityPlayerMP player, boolean allowEdit) {
            net.minecraft.entity.player.PlayerCapabilities capabilities = new net.minecraft.entity.player.PlayerCapabilities();
            capabilities.allowEdit = allowEdit;
            try {
                Field field = net.minecraft.entity.player.EntityPlayer.class.getDeclaredField("capabilities");
                field.setAccessible(true);
                field.set(player, capabilities);
            } catch (ReflectiveOperationException e) {
                throw new AssertionError("could not set player capabilities", e);
            }
        }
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
