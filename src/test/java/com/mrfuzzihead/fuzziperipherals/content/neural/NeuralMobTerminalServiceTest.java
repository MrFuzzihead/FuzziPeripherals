package com.mrfuzzihead.fuzziperipherals.content.neural;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.content.binding.HeldHand;
import com.mrfuzzihead.fuzziperipherals.content.binding.HeldHands;
import com.mrfuzzihead.fuzziperipherals.core.gui.FuzziGuiHandler;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.shared.computer.core.ServerComputerRegistry;

class NeuralMobTerminalServiceTest {

    private static final UUID ALICE = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
    private static final UUID BOB = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");

    private final AtomicInteger nextComputerId = new AtomicInteger(1000);

    private ServerComputerRegistry previousRegistry;
    private boolean oldCore;
    private boolean oldAdapters;
    private boolean oldNeural;
    private boolean oldDebugConnector;

    @BeforeEach
    void setUp() {
        oldCore = Config.coreEnabled;
        oldAdapters = Config.adaptersEnabled;
        oldNeural = Config.neuralEnabled;
        oldDebugConnector = Config.neuralDebugConnectorEnabled;
        Config.neuralDebugConnectorEnabled = true;
        Config.coreEnabled = true;
        Config.adaptersEnabled = true;
        Config.neuralEnabled = true;
        previousRegistry = ComputerCraft.serverComputerRegistry;
        ComputerCraft.serverComputerRegistry = new ServerComputerRegistry();
        HeldHands.resetForTest();
        NeuralHostManager.resetForTest();
        NeuralMobTerminalService.reset();
        NeuralSlots.resetForTest();
        BaublesNeuralCompat.resetForTest();
    }

    @AfterEach
    void tearDown() {
        NeuralHostManager.resetForTest();
        NeuralMobTerminalService.reset();
        HeldHands.resetForTest();
        NeuralSlots.resetForTest();
        BaublesNeuralCompat.resetForTest();
        ComputerCraft.serverComputerRegistry = previousRegistry;
        Config.coreEnabled = oldCore;
        Config.adaptersEnabled = oldAdapters;
        Config.neuralEnabled = oldNeural;
        Config.neuralDebugConnectorEnabled = oldDebugConnector;
    }

    @Test
    void openOwnerConnectorTerminalRoutesGui53ContainerAndPacketAuth() {
        Fixture fixture = fixture();
        when(fixture.player.getCurrentEquippedItem()).thenReturn(null);
        assertFalse(NeuralMobTerminalService.openTerminal(fixture.player, fixture.target));
        verify(fixture.player, never()).openGui(any(), anyInt(), any(), anyInt(), anyInt(), anyInt());

        when(fixture.player.getCurrentEquippedItem()).thenReturn(fixture.connector);
        assertTrue(NeuralMobTerminalService.openTerminal(fixture.player, fixture.target));
        int expectedInstance = fixture.computer.getInstanceID();
        int expectedComputerId = fixture.computer.getID();
        int expectedEntityId = fixture.target.getEntityId();
        verify(fixture.player).openGui(
            any(),
            eq(NeuralMobTerminalService.GUI_ID),
            eq(fixture.world),
            eq(expectedInstance),
            eq(expectedComputerId),
            eq(expectedEntityId));
        assertEquals(53, NeuralMobTerminalService.GUI_ID);

        FuzziGuiHandler handler = new FuzziGuiHandler();
        Object serverGui = handler.getServerGuiElement(
            NeuralMobTerminalService.GUI_ID,
            fixture.player,
            fixture.world,
            fixture.computer.getInstanceID(),
            fixture.computer.getID(),
            fixture.target.getEntityId());
        assertTrue(serverGui instanceof ContainerMobNeuralComputer);
        ContainerMobNeuralComputer container = (ContainerMobNeuralComputer) serverGui;
        assertEquals(fixture.computer.getInstanceID(), container.getInstanceID());
        assertEquals(fixture.computer.getID(), container.getComputerId());
        assertEquals(fixture.target.getEntityId(), container.getEntityId());
        assertTrue(container.canInteractWith(fixture.player));
        assertTrue(
            NeuralMobTerminalService.canUseContainer(
                fixture.player,
                fixture.computer.getInstanceID(),
                fixture.computer.getID(),
                fixture.target.getEntityId()));
        assertTrue(NeuralMobTerminalService.isViewing(fixture.player, fixture.computer));
        assertTrue(NeuralMobTerminalService.isAuthorizedPacketSender(fixture.player, fixture.computer));
        assertTrue(NeuralHostManager.isAuthorizedPacketSender(fixture.computer, fixture.player));

        EntityPlayerMP foreign = player(BOB, fixture.world, new AtomicReference<>(4.0D));
        when(foreign.getCurrentEquippedItem()).thenReturn(fixture.connector);
        assertFalse(NeuralMobTerminalService.isViewing(foreign, fixture.computer));
        assertFalse(NeuralMobTerminalService.isAuthorizedPacketSender(foreign, fixture.computer));
        assertFalse(NeuralHostManager.isAuthorizedPacketSender(fixture.computer, foreign));
        assertNull(
            handler.getServerGuiElement(
                NeuralMobTerminalService.GUI_ID,
                foreign,
                fixture.world,
                fixture.computer.getInstanceID(),
                fixture.computer.getID(),
                fixture.target.getEntityId()));
        assertFalse(NeuralMobTerminalService.openTerminal(foreign, fixture.target));
        verify(foreign, never()).openGui(any(), anyInt(), any(), anyInt(), anyInt(), anyInt());

        container.onContainerClosed(fixture.player);
        assertFalse(container.canInteractWith(fixture.player));
        assertFalse(NeuralMobTerminalService.isAuthorizedPacketSender(fixture.player, fixture.computer));
    }

    @Test
    void sessionAndContainerCloseOnConnectorRangeDimensionHostSlotDeathAndConfigChanges() {
        // Connector removed.
        Fixture connectorFixture = fixture();
        open(connectorFixture);
        when(connectorFixture.player.getCurrentEquippedItem()).thenReturn(null);
        assertFalse(connectorFixture.container.canInteractWith(connectorFixture.player));

        // Out of range.
        Fixture rangeFixture = fixture();
        open(rangeFixture);
        rangeFixture.distance.set(65.0D);
        assertFalse(rangeFixture.container.canInteractWith(rangeFixture.player));

        // Dimension change.
        Fixture dimensionFixture = fixture();
        open(dimensionFixture);
        dimensionFixture.player.worldObj = world(1);
        assertFalse(dimensionFixture.container.canInteractWith(dimensionFixture.player));

        // Active host removed by manager reset.
        Fixture hostRemovedFixture = fixture();
        open(hostRemovedFixture);
        NeuralHostManager.resetForTest();
        assertFalse(hostRemovedFixture.container.canInteractWith(hostRemovedFixture.player));

        // Interface slot removed.
        Fixture slotRemovedFixture = fixture();
        open(slotRemovedFixture);
        MobNeuralSlot.clear(slotRemovedFixture.target);
        assertFalse(slotRemovedFixture.container.canInteractWith(slotRemovedFixture.player));

        // Target death.
        Fixture targetDeathFixture = fixture();
        open(targetDeathFixture);
        targetDeathFixture.target.isDead = true;
        assertFalse(targetDeathFixture.container.canInteractWith(targetDeathFixture.player));

        // Owner death.
        Fixture ownerDeathFixture = fixture();
        open(ownerDeathFixture);
        when(ownerDeathFixture.player.isEntityAlive()).thenReturn(false);
        assertFalse(ownerDeathFixture.container.canInteractWith(ownerDeathFixture.player));

        // Config disable.
        Fixture disabledFixture = fixture();
        open(disabledFixture);
        Config.neuralEnabled = false;
        assertFalse(disabledFixture.container.canInteractWith(disabledFixture.player));
        Config.neuralEnabled = true;
    }

    @Test
    void connectorIsRecognizedInEitherHeldHandAndOnlyServerSideWorlds() {
        Fixture fixture = fixture();
        EntityPlayerMP player = fixture.player;
        when(player.getCurrentEquippedItem()).thenReturn(fixture.connector);
        assertTrue(NeuralMobTerminalService.isConnectorHeld(player));

        ItemStack offhandConnector = fixture.connector;
        when(player.getCurrentEquippedItem()).thenReturn(null);
        HeldHands.setAccessForTest(new HeldHands.Access() {

            @Override
            public HeldHand activeHand(net.minecraft.entity.player.EntityPlayer ignored) {
                return HeldHand.OFF_HAND;
            }

            @Override
            public ItemStack mainStack(net.minecraft.entity.player.EntityPlayer ignored) {
                return null;
            }

            @Override
            public ItemStack offStack(net.minecraft.entity.player.EntityPlayer ignored) {
                return offhandConnector;
            }

            @Override
            public void registerOffhandPriority(Class<? extends net.minecraft.item.Item> itemClass) {}
        });
        assertTrue(NeuralMobTerminalService.isConnectorHeld(player));
        assertTrue(NeuralMobTerminalService.openTerminal(player, fixture.target));

        fixture.world.isRemote = true;
        assertFalse(NeuralMobTerminalService.openTerminal(player, fixture.target));
    }

    @Test
    void duplicateBackhandInteractPacketOpensConnectorTerminalOnlyOnce() {
        Fixture fixture = fixture();
        when(fixture.player.getCurrentEquippedItem()).thenReturn(fixture.connector);
        MobNeuralHostEvents events = new MobNeuralHostEvents();
        net.minecraftforge.event.entity.player.EntityInteractEvent first = org.mockito.Mockito
            .spy(new net.minecraftforge.event.entity.player.EntityInteractEvent(fixture.player, fixture.target));
        org.mockito.Mockito.doReturn(Boolean.TRUE)
            .when(first)
            .isCancelable();
        events.onEntityInteract(first);
        org.mockito.Mockito.verify(first)
            .setCanceled(true);
        assertTrue(first.isCanceled());
        int expectedInstance = fixture.computer.getInstanceID();
        int expectedComputerId = fixture.computer.getID();
        int expectedEntityId = fixture.target.getEntityId();
        verify(fixture.player, org.mockito.Mockito.times(1)).openGui(
            any(),
            eq(NeuralMobTerminalService.GUI_ID),
            eq(fixture.world),
            eq(expectedInstance),
            eq(expectedComputerId),
            eq(expectedEntityId));

        net.minecraftforge.event.entity.player.EntityInteractEvent duplicate = org.mockito.Mockito
            .spy(new net.minecraftforge.event.entity.player.EntityInteractEvent(fixture.player, fixture.target));
        org.mockito.Mockito.doReturn(Boolean.TRUE)
            .when(duplicate)
            .isCancelable();
        events.onEntityInteract(duplicate);
        org.mockito.Mockito.verify(duplicate)
            .setCanceled(true);
        assertTrue(duplicate.isCanceled());
        verify(fixture.player, org.mockito.Mockito.times(1)).openGui(
            any(),
            eq(NeuralMobTerminalService.GUI_ID),
            eq(fixture.world),
            eq(expectedInstance),
            eq(expectedComputerId),
            eq(expectedEntityId));
    }

    @Test
    void debugConnectorOptInGateDeniesOpenAndClosesLiveConnectorSessions() {
        Fixture fixture = fixture();
        when(fixture.player.getCurrentEquippedItem()).thenReturn(fixture.connector);
        assertTrue(NeuralMobTerminalService.isConnectorEnabled());
        assertTrue(NeuralMobTerminalService.openTerminal(fixture.player, fixture.target));
        ContainerMobNeuralComputer container = NeuralMobTerminalService.createServerContainer(
            fixture.player,
            fixture.computer.getInstanceID(),
            fixture.computer.getID(),
            fixture.target.getEntityId());
        assertNotNull(container);
        assertTrue(container.canInteractWith(fixture.player));

        Config.neuralDebugConnectorEnabled = false;
        assertFalse(NeuralMobTerminalService.isConnectorEnabled());
        assertFalse(NeuralMobTerminalService.isConnectorHeld(fixture.player));
        assertFalse(NeuralMobTerminalService.isViewing(fixture.player, fixture.computer));
        assertFalse(container.canInteractWith(fixture.player));
        assertFalse(NeuralMobTerminalService.isAuthorizedPacketSender(fixture.player, fixture.computer));
        assertFalse(NeuralMobTerminalService.openTerminal(fixture.player, fixture.target));
        verify(fixture.player, org.mockito.Mockito.times(1))
            .openGui(any(), eq(NeuralMobTerminalService.GUI_ID), eq(fixture.world), anyInt(), anyInt(), anyInt());

        Config.neuralDebugConnectorEnabled = true;
        assertTrue(NeuralMobTerminalService.isConnectorEnabled());
        assertTrue(NeuralMobTerminalService.isConnectorHeld(fixture.player));
        assertTrue(NeuralMobTerminalService.openTerminal(fixture.player, fixture.target));
    }

    private void open(Fixture fixture) {
        when(fixture.player.getCurrentEquippedItem()).thenReturn(fixture.connector);
        assertTrue(NeuralMobTerminalService.openTerminal(fixture.player, fixture.target));
        ContainerMobNeuralComputer container = NeuralMobTerminalService.createServerContainer(
            fixture.player,
            fixture.computer.getInstanceID(),
            fixture.computer.getID(),
            fixture.target.getEntityId());
        assertNotNull(container);
        assertTrue(container.canInteractWith(fixture.player));
        fixture.container = container;
    }

    private Fixture fixture() {
        NeuralHostManager.resetForTest();
        NeuralMobTerminalService.reset();
        HeldHands.resetForTest();
        ComputerCraft.serverComputerRegistry = new ServerComputerRegistry();
        NeuralHostManager.setComputerIdAllocatorForTest(world -> nextComputerId.getAndIncrement());

        World world = world(0);
        AtomicReference<Double> distance = new AtomicReference<>(4.0D);
        EntityPlayerMP player = player(ALICE, world, distance);
        Entity target = mock(Entity.class);
        target.worldObj = world;
        target.isDead = false;
        when(target.getEntityData()).thenReturn(new NBTTagCompound());
        when(target.getUniqueID()).thenReturn(UUID.randomUUID());
        when(target.getEntityId()).thenReturn(42);
        when(target.getCommandSenderName()).thenReturn("Pig");
        when(world.getEntityByID(42)).thenReturn(target);

        ItemStack stack = TestNeuralInterfaceItems.stack();
        NeuralNbt.setOwner(stack, ALICE);
        NeuralNbt.setOwnerName(stack, "Alice");
        assertTrue(MobNeuralSlot.save(target, stack));

        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(player));
        NeuralHostManager.setMobSourceForTest(() -> Collections.singletonList(target));
        NeuralHostManager.scanMobs(Collections.singletonList(target), Collections.singletonList(player));
        NeuralComputer computer = NeuralHostManager.getActiveMobComputer(target);
        assertNotNull(computer);

        Fixture fixture = new Fixture();
        fixture.world = world;
        fixture.player = player;
        fixture.target = target;
        fixture.computer = computer;
        fixture.distance = distance;
        fixture.connector = new ItemStack(new ItemNeuralDebugConnector());
        return fixture;
    }

    private static EntityPlayerMP player(UUID uuid, World world, AtomicReference<Double> distance) {
        EntityPlayerMP player = mock(EntityPlayerMP.class);
        when(player.getUniqueID()).thenReturn(uuid);
        when(player.getCommandSenderName()).thenReturn("Alice");
        when(player.isEntityAlive()).thenReturn(true);
        when(player.getDistanceSqToEntity(any(Entity.class))).thenAnswer(invocation -> distance.get());
        player.worldObj = world;
        player.inventory = mock(InventoryPlayer.class);
        player.inventory.mainInventory = new ItemStack[36];
        player.inventory.armorInventory = new ItemStack[4];
        player.inventory.currentItem = 0;
        when(player.getHeldItem()).thenReturn(null);
        when(player.getCurrentEquippedItem()).thenReturn(null);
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
        world.playerEntities = new ArrayList<>();
        return world;
    }

    private static final class Fixture {

        private World world;
        private EntityPlayerMP player;
        private Entity target;
        private NeuralComputer computer;
        private ContainerMobNeuralComputer container;
        private AtomicReference<Double> distance;
        private ItemStack connector;
    }
}
