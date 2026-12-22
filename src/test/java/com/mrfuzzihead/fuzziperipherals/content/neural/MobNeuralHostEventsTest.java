package com.mrfuzzihead.fuzziperipherals.content.neural;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.entity.player.PlayerCapabilities;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingDropsEvent;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.content.binding.HeldHand;
import com.mrfuzzihead.fuzziperipherals.content.binding.HeldHands;

class MobNeuralHostEventsTest {

    private static final UUID ALICE = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
    private static final UUID BOB = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");

    private boolean oldCore;
    private boolean oldAdapters;
    private boolean oldNeural;
    private boolean oldAudit;
    private boolean oldDebugConnector;

    @BeforeEach
    void setUp() {
        oldCore = Config.coreEnabled;
        oldAdapters = Config.adaptersEnabled;
        oldNeural = Config.neuralEnabled;
        oldAudit = Config.neuralAuditLog;
        oldDebugConnector = Config.neuralDebugConnectorEnabled;
        Config.neuralDebugConnectorEnabled = true;
        Config.coreEnabled = true;
        Config.adaptersEnabled = true;
        Config.neuralEnabled = true;
        Config.neuralAuditLog = false;
        HeldHands.resetForTest();
        NeuralHostManager.resetForTest();
        NeuralHostManager.setPlayerSourceForTest(Collections::emptyList);
        NeuralHostManager.setComputerIdAllocatorForTest(world -> -1);
        NeuralSlots.resetForTest();
    }

    @AfterEach
    void tearDown() {
        HeldHands.resetForTest();
        NeuralHostManager.resetForTest();
        NeuralSlots.resetForTest();
        Config.coreEnabled = oldCore;
        Config.adaptersEnabled = oldAdapters;
        Config.neuralEnabled = oldNeural;
        Config.neuralAuditLog = oldAudit;
        Config.neuralDebugConnectorEnabled = oldDebugConnector;
    }

    @Test
    void attachClaimsUnownedConsumesSurvivalStackAndPreservesModuleNbt() {
        World world = mock(World.class);
        Entity target = target(world, true);

        EntityPlayer alice = player(ALICE, world, false);
        ItemStack stack = TestNeuralInterfaceItems.stack();
        NBTTagCompound moduleData = new NBTTagCompound();
        moduleData.setString("value", "attached");
        assertTrue(NeuralModuleStorage.install(stack, "test:event", null, moduleData));
        alice.inventory.mainInventory[0] = stack;
        when(alice.getCurrentEquippedItem()).thenReturn(stack);
        when(alice.inventory.getCurrentItem()).thenReturn(stack);

        assertTrue(MobNeuralHostEvents.tryAttach(alice, target, stack));
        assertEquals(ALICE, NeuralNbt.getOwner(stack));
        assertEquals("Alice", NeuralNbt.getOwnerName(stack));
        assertEquals(0, stack.stackSize);
        verify(alice.inventory).setInventorySlotContents(0, null);
        verify(alice.inventory).markDirty();
        verify(alice).addChatMessage(any());

        ItemStack attached = MobNeuralSlot.get(target);
        assertNotNull(attached);
        assertEquals(ALICE, NeuralNbt.getOwner(attached));
        assertEquals(
            "attached",
            NeuralModuleStorage.getData(attached, "test:event")
                .getString("value"));
        assertEquals("Alice", NeuralNbt.getOwnerName(attached));
    }

    @Test
    void attachInCreativeKeepsStackAndDoesNotConsume() {
        World world = mock(World.class);
        Entity target = target(world, true);
        EntityPlayer alice = player(ALICE, world, true);
        ItemStack stack = TestNeuralInterfaceItems.stack();
        alice.inventory.mainInventory[0] = stack;
        when(alice.getCurrentEquippedItem()).thenReturn(stack);
        when(alice.inventory.getCurrentItem()).thenReturn(stack);

        assertTrue(MobNeuralHostEvents.tryAttach(alice, target, stack));
        assertEquals(1, stack.stackSize);
        verify(alice.inventory, never()).setInventorySlotContents(anyInt(), any());
        assertNotNull(MobNeuralSlot.get(target));
    }

    @Test
    void attachRejectsDuplicateForeignDeadIneligibleWrongWorldAndDisabled() {
        World world = mock(World.class);
        Entity target = target(world, true);
        EntityPlayer alice = player(ALICE, world, false);
        ItemStack unowned = TestNeuralInterfaceItems.stack();
        alice.inventory.mainInventory[0] = unowned;
        when(alice.getCurrentEquippedItem()).thenReturn(unowned);
        when(alice.inventory.getCurrentItem()).thenReturn(unowned);

        ItemStack foreign = TestNeuralInterfaceItems.stack();
        NeuralNbt.setOwner(foreign, BOB);
        assertFalse(MobNeuralHostEvents.tryAttach(alice, target, foreign));
        assertEquals(1, foreign.stackSize);
        assertFalse(MobNeuralSlot.has(target));

        assertTrue(MobNeuralHostEvents.tryAttach(alice, target, unowned));
        ItemStack second = TestNeuralInterfaceItems.stack();
        assertFalse(MobNeuralHostEvents.tryAttach(alice, target, second));
        assertEquals(1, second.stackSize);

        Entity dead = target(world, true);
        dead.isDead = true;
        assertFalse(MobNeuralHostEvents.tryAttach(alice, dead, TestNeuralInterfaceItems.stack()));

        EntityPlayer playerTarget = mock(EntityPlayer.class);
        playerTarget.worldObj = world;
        assertFalse(MobNeuralHostEvents.tryAttach(alice, playerTarget, TestNeuralInterfaceItems.stack()));

        Entity otherWorld = target(mock(World.class), true);
        assertFalse(MobNeuralHostEvents.tryAttach(alice, otherWorld, TestNeuralInterfaceItems.stack()));

        Entity oversizedTarget = target(world, true);
        ItemStack oversized = TestNeuralInterfaceItems.stack();
        oversized.stackSize = 2;
        assertFalse(MobNeuralHostEvents.tryAttach(alice, oversizedTarget, oversized));

        Config.neuralEnabled = false;
        assertFalse(MobNeuralHostEvents.tryAttach(alice, target(world, true), TestNeuralInterfaceItems.stack()));
        Config.neuralEnabled = true;
    }

    @Test
    void tamedWolfOwnerRestrictionAllowsOnlyMatchingOwner() {
        World world = mock(World.class);
        EntityWolf wolf = mock(EntityWolf.class);
        wolf.worldObj = world;
        wolf.isDead = false;
        NBTTagCompound data = new NBTTagCompound();
        when(wolf.getEntityData()).thenReturn(data);
        when(wolf.func_152113_b()).thenReturn(BOB.toString());
        when(wolf.isEntityAlive()).thenReturn(true);

        EntityPlayer alice = player(ALICE, world, true);
        ItemStack aliceStack = TestNeuralInterfaceItems.stack();
        assertFalse(MobNeuralHostEvents.tryAttach(alice, wolf, aliceStack));
        assertFalse(MobNeuralSlot.has(wolf));
        assertEquals(1, aliceStack.stackSize);

        EntityPlayer bob = player(BOB, world, true);
        ItemStack bobStack = TestNeuralInterfaceItems.stack();
        assertTrue(MobNeuralHostEvents.tryAttach(bob, wolf, bobStack));
        assertEquals(BOB, NeuralNbt.getOwner(MobNeuralSlot.get(wolf)));
    }

    @Test
    void ejectReturnsExactStackWithModuleNbtClearsSlotAndRejectsForeign() {
        World world = mock(World.class);
        Entity target = target(world, true);
        target.getEntityId();
        when(target.getEntityId()).thenReturn(77);
        ItemStack stored = TestNeuralInterfaceItems.stack();
        NeuralNbt.setOwner(stored, ALICE);
        NeuralNbt.setComputerId(stored, 9);
        NBTTagCompound moduleData = new NBTTagCompound();
        moduleData.setString("value", "eject");
        assertTrue(NeuralModuleStorage.install(stored, "test:eject", null, moduleData));
        assertTrue(MobNeuralSlot.save(target, stored));
        String storedNbt = stored.getTagCompound()
            .toString();

        EntityPlayer bob = player(BOB, world, false);
        assertFalse(MobNeuralHostEvents.tryEject(bob, target));
        assertTrue(MobNeuralSlot.has(target));
        verify(bob).addChatMessage(any());

        EntityPlayer alice = player(ALICE, world, false);
        when(alice.inventory.addItemStackToInventory(any(ItemStack.class))).thenReturn(true);
        assertTrue(MobNeuralHostEvents.tryEject(alice, target));
        assertFalse(MobNeuralSlot.has(target));
        verify(alice.inventory).markDirty();
        verify(alice).addChatMessage(any());
        org.mockito.ArgumentCaptor<ItemStack> captor = org.mockito.ArgumentCaptor.forClass(ItemStack.class);
        verify(alice.inventory).addItemStackToInventory(captor.capture());
        ItemStack returned = captor.getValue();
        assertNotNull(returned);
        assertSame(TestNeuralInterfaceItems.ITEM, returned.getItem());
        assertEquals(1, returned.stackSize);
        assertEquals(
            storedNbt,
            returned.getTagCompound()
                .toString());
        assertEquals(
            "eject",
            NeuralModuleStorage.getData(returned, "test:eject")
                .getString("value"));
    }

    @Test
    void livingDropsDropsExactInterfaceStackAndClearsSlot() {
        World world = worldWithProvider();
        EntityLivingBase entity = mock(EntityLivingBase.class);
        entity.worldObj = world;
        entity.posX = 1.0D;
        entity.posY = 64.0D;
        entity.posZ = 2.0D;
        when(entity.getEntityData()).thenReturn(new NBTTagCompound());
        when(entity.getUniqueID()).thenReturn(UUID.randomUUID());
        ItemStack stored = TestNeuralInterfaceItems.stack();
        NeuralNbt.setOwner(stored, ALICE);
        NeuralNbt.setHostId(stored, UUID.randomUUID());
        NeuralNbt.setComputerId(stored, 11);
        NeuralNbt.setInstanceId(stored, 3);
        NeuralNbt.setSessionId(stored, 4);
        assertTrue(MobNeuralSlot.save(entity, stored));

        ArrayList<EntityItem> drops = new ArrayList<>();
        LivingDropsEvent event = new LivingDropsEvent(entity, DamageSource.generic, drops, 0, false, 0);
        new MobNeuralHostEvents().onLivingDrops(event);

        assertFalse(MobNeuralSlot.has(entity));
        assertEquals(1, drops.size());
        ItemStack dropped = drops.get(0)
            .getEntityItem();
        assertNotNull(dropped);
        assertSame(TestNeuralInterfaceItems.ITEM, dropped.getItem());
        assertEquals(1, dropped.stackSize);
        assertEquals(ALICE, NeuralNbt.getOwner(dropped));
        assertEquals(11, NeuralNbt.getComputerId(dropped));
        assertFalse(NeuralNbt.hasInstanceId(dropped));
        assertFalse(NeuralNbt.hasSessionId(dropped));
    }

    @Test
    void interactEventUsesHeldHandsOffhandAndCancelsOnlyWhenNotAlreadyCanceled() {
        World world = mock(World.class);
        Entity target = target(world, true);
        EntityPlayer alice = player(ALICE, world, false);
        ItemStack offhand = TestNeuralInterfaceItems.stack();
        when(alice.getCurrentEquippedItem()).thenReturn(null);
        when(alice.getCommandSenderName()).thenReturn("Alice");
        HeldHands.setAccessForTest(new HeldHands.Access() {

            @Override
            public HeldHand activeHand(EntityPlayer player) {
                return HeldHand.OFF_HAND;
            }

            @Override
            public ItemStack mainStack(EntityPlayer player) {
                return null;
            }

            @Override
            public ItemStack offStack(EntityPlayer player) {
                return offhand;
            }

            @Override
            public void registerOffhandPriority(Class<? extends net.minecraft.item.Item> itemClass) {}
        });

        net.minecraftforge.event.entity.player.EntityInteractEvent event = spy(
            new net.minecraftforge.event.entity.player.EntityInteractEvent(alice, target));
        doReturn(Boolean.TRUE).when(event)
            .isCancelable();
        new MobNeuralHostEvents().onEntityInteract(event);
        verify(event).setCanceled(true);
        assertTrue(MobNeuralSlot.has(target));
        assertEquals(ALICE, NeuralNbt.getOwner(MobNeuralSlot.get(target)));

        Entity cancelTarget = target(world, true);
        net.minecraftforge.event.entity.player.EntityInteractEvent preCanceled = spy(
            new net.minecraftforge.event.entity.player.EntityInteractEvent(alice, cancelTarget));
        doReturn(Boolean.TRUE).when(preCanceled)
            .isCanceled();
        ItemStack main = TestNeuralInterfaceItems.stack();
        when(alice.getCurrentEquippedItem()).thenReturn(main);
        new MobNeuralHostEvents().onEntityInteract(preCanceled);
        assertFalse(MobNeuralSlot.has(cancelTarget));
        assertEquals(1, main.stackSize);
        verify(preCanceled, never()).setCanceled(true);
    }

    @Test
    void duplicateBackhandPacketAfterSneakEjectDoesNotReattachTheReturnedInterface() {
        World world = worldWithProvider();
        when(world.getTotalWorldTime()).thenReturn(100L);
        Entity target = target(world, true);
        EntityPlayer alice = player(ALICE, world, false);
        InventoryPlayer inventory = alice.inventory;
        when(alice.isSneaking()).thenReturn(true);
        when(inventory.getCurrentItem()).thenAnswer(invocation -> inventory.mainInventory[0]);
        when(alice.getCurrentEquippedItem()).thenAnswer(invocation -> inventory.mainInventory[0]);
        when(inventory.addItemStackToInventory(any(ItemStack.class))).thenAnswer(invocation -> {
            inventory.mainInventory[0] = ((ItemStack) invocation.getArgument(0)).copy();
            return true;
        });

        ItemStack stored = TestNeuralInterfaceItems.stack();
        NeuralNbt.setOwner(stored, ALICE);
        assertTrue(MobNeuralSlot.save(target, stored));

        MobNeuralHostEvents events = new MobNeuralHostEvents();
        net.minecraftforge.event.entity.player.EntityInteractEvent first = spy(
            new net.minecraftforge.event.entity.player.EntityInteractEvent(alice, target));
        doReturn(Boolean.TRUE).when(first)
            .isCancelable();
        events.onEntityInteract(first);
        verify(first).setCanceled(true);
        assertTrue(first.isCanceled());
        assertFalse(MobNeuralSlot.has(target));
        assertNotNull(inventory.mainInventory[0]);
        verify(alice, times(1)).addChatMessage(any());

        // Backhand can send a second C02 interact packet for the same click after the first returns false.
        net.minecraftforge.event.entity.player.EntityInteractEvent duplicate = spy(
            new net.minecraftforge.event.entity.player.EntityInteractEvent(alice, target));
        doReturn(Boolean.TRUE).when(duplicate)
            .isCancelable();
        events.onEntityInteract(duplicate);
        verify(duplicate).setCanceled(true);
        assertTrue(duplicate.isCanceled());
        assertFalse(MobNeuralSlot.has(target));
        assertNotNull(inventory.mainInventory[0]);
        verify(alice, times(1)).addChatMessage(any());
    }

    @Test
    void duplicateBackhandPacketAfterAttachDoesNotEjectOrConsumeAgain() {
        World world = worldWithProvider();
        when(world.getTotalWorldTime()).thenReturn(200L);
        Entity target = target(world, true);
        EntityPlayer alice = player(ALICE, world, false);
        InventoryPlayer inventory = alice.inventory;
        ItemStack held = TestNeuralInterfaceItems.stack();
        NeuralNbt.setOwner(held, ALICE);
        inventory.mainInventory[0] = held;
        when(alice.isSneaking()).thenReturn(true);
        when(inventory.getCurrentItem()).thenAnswer(invocation -> inventory.mainInventory[0]);
        when(alice.getCurrentEquippedItem()).thenAnswer(invocation -> inventory.mainInventory[0]);
        org.mockito.Mockito.doAnswer(invocation -> {
            inventory.mainInventory[invocation.getArgument(0)] = invocation.getArgument(1);
            return null;
        })
            .when(inventory)
            .setInventorySlotContents(anyInt(), any());

        MobNeuralHostEvents events = new MobNeuralHostEvents();
        net.minecraftforge.event.entity.player.EntityInteractEvent first = spy(
            new net.minecraftforge.event.entity.player.EntityInteractEvent(alice, target));
        doReturn(Boolean.TRUE).when(first)
            .isCancelable();
        events.onEntityInteract(first);
        verify(first).setCanceled(true);
        assertTrue(first.isCanceled());
        assertTrue(MobNeuralSlot.has(target));
        assertNull(inventory.mainInventory[0]);
        assertEquals(0, held.stackSize);
        verify(alice, times(1)).addChatMessage(any());

        net.minecraftforge.event.entity.player.EntityInteractEvent duplicate = spy(
            new net.minecraftforge.event.entity.player.EntityInteractEvent(alice, target));
        doReturn(Boolean.TRUE).when(duplicate)
            .isCancelable();
        events.onEntityInteract(duplicate);
        verify(duplicate).setCanceled(true);
        assertTrue(duplicate.isCanceled());
        assertTrue(MobNeuralSlot.has(target));
        assertNull(inventory.mainInventory[0]);
        verify(alice, times(1)).addChatMessage(any());
    }

    @Test
    void clientItemCallbacksReportHandledForEligibleTargetsToSuppressBackhandDuplicatePackets() {
        World clientWorld = mock(World.class);
        clientWorld.isRemote = true;
        EntityPlayer player = player(ALICE, clientWorld, false);
        EntityLivingBase mob = mock(EntityLivingBase.class);
        mob.worldObj = clientWorld;
        when(mob.getUniqueID()).thenReturn(UUID.randomUUID());
        when(mob.isEntityAlive()).thenReturn(true);
        EntityPlayer playerTarget = mock(EntityPlayer.class);
        playerTarget.worldObj = clientWorld;

        ItemNeuralDebugConnector connector = new ItemNeuralDebugConnector();
        Config.neuralDebugConnectorEnabled = true;
        assertTrue(connector.itemInteractionForEntity(new ItemStack(connector), player, mob));
        assertFalse(connector.itemInteractionForEntity(new ItemStack(connector), player, playerTarget));
        Config.neuralDebugConnectorEnabled = false;
        assertFalse(connector.itemInteractionForEntity(new ItemStack(connector), player, mob));
        assertTrue(
            TestNeuralInterfaceItems.ITEM.itemInteractionForEntity(TestNeuralInterfaceItems.stack(), player, mob));
        assertFalse(
            TestNeuralInterfaceItems.ITEM
                .itemInteractionForEntity(TestNeuralInterfaceItems.stack(), player, playerTarget));
    }

    @Test
    void syncHooksAndBroadcastAreSafeWithNullAndNonServerTargets() {
        MobNeuralHostEvents events = new MobNeuralHostEvents();
        events.onStartTracking(null);
        events.onEntityInteract(null);
        events.onLivingDrops(null);
        MobNeuralHostEvents.broadcastAttachment(null, true);
        MobNeuralHostEvents.broadcastAttachment(mock(Entity.class), true);

        Entity target = mock(Entity.class);
        target.worldObj = mock(World.class);
        EntityPlayerMP remotePlayer = mock(EntityPlayerMP.class);
        World remoteWorld = mock(World.class);
        remoteWorld.isRemote = true;
        remotePlayer.worldObj = remoteWorld;
        net.minecraftforge.event.entity.player.PlayerEvent.StartTracking start = new net.minecraftforge.event.entity.player.PlayerEvent.StartTracking(
            remotePlayer,
            target);
        events.onStartTracking(start);
        assertNull(MobNeuralSlot.get(target));
    }

    private static World worldWithProvider() {
        World world = mock(World.class);
        net.minecraft.world.WorldProvider provider = mock(net.minecraft.world.WorldProvider.class);
        try {
            Field field = World.class.getDeclaredField("provider");
            field.setAccessible(true);
            field.set(world, provider);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("could not set test world provider", e);
        }
        return world;
    }

    private static Entity target(World world, boolean alive) {
        Entity target = mock(Entity.class);
        target.worldObj = world;
        target.isDead = !alive;
        when(target.getEntityData()).thenReturn(new NBTTagCompound());
        when(target.getUniqueID()).thenReturn(UUID.randomUUID());
        when(target.getCommandSenderName()).thenReturn("Pig");
        when(target.getEntityId()).thenReturn(12);
        return target;
    }

    private static EntityPlayer player(UUID uuid, World world, boolean creative) {
        EntityPlayer player = mock(EntityPlayer.class);
        when(player.getUniqueID()).thenReturn(uuid);
        when(player.getCommandSenderName()).thenReturn("Alice");
        when(player.getHeldItem()).thenReturn(null);
        when(player.getCurrentEquippedItem()).thenReturn(null);
        player.worldObj = world;
        player.capabilities = new PlayerCapabilities();
        player.capabilities.isCreativeMode = creative;
        final InventoryPlayer inventory = mock(InventoryPlayer.class);
        inventory.mainInventory = new ItemStack[36];
        inventory.armorInventory = new ItemStack[4];
        inventory.currentItem = 0;
        when(inventory.getCurrentItem()).thenReturn(null);
        when(inventory.addItemStackToInventory(any(ItemStack.class))).thenReturn(true);
        player.inventory = inventory;
        player.isDead = false;
        return player;
    }
}
