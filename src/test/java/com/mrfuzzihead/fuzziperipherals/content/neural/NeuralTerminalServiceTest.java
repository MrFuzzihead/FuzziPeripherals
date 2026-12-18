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
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.Collections;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.network.INetHandler;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.FuzziPeripherals;
import com.mrfuzzihead.fuzziperipherals.core.gui.FuzziGuiHandler;
import com.mrfuzzihead.fuzziperipherals.network.neural.NeuralNetwork;
import com.mrfuzzihead.fuzziperipherals.network.neural.NeuralOpenRequestMessage;

import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import cpw.mods.fml.relauncher.Side;
import dan200.computercraft.ComputerCraft;
import dan200.computercraft.shared.computer.core.ServerComputerRegistry;

class NeuralTerminalServiceTest {

    private static final UUID ALICE = UUID.fromString("aaaaaaaa-1111-2222-3333-444444444444");
    private static final UUID BOB = UUID.fromString("bbbbbbbb-1111-2222-3333-444444444444");

    private final AtomicLong clock = new AtomicLong(100000L);
    private final TestSlot slot = new TestSlot();
    private ServerComputerRegistry previousRegistry;
    private boolean oldCore;
    private boolean oldAdapters;
    private boolean oldNeural;
    private boolean oldHotkey;
    private int oldRate;
    private boolean oldAudit;

    @BeforeEach
    void setUp() {
        oldCore = Config.coreEnabled;
        oldAdapters = Config.adaptersEnabled;
        oldNeural = Config.neuralEnabled;
        oldHotkey = Config.neuralDebugHotkeyEnabled;
        oldRate = Config.neuralOpenRequestsPerSecond;
        oldAudit = Config.neuralAuditLog;
        Config.coreEnabled = true;
        Config.adaptersEnabled = true;
        Config.neuralEnabled = true;
        Config.neuralDebugHotkeyEnabled = true;
        Config.neuralOpenRequestsPerSecond = 2;
        Config.neuralAuditLog = false;

        previousRegistry = ComputerCraft.serverComputerRegistry;
        ComputerCraft.serverComputerRegistry = new ServerComputerRegistry();
        NeuralHostManager.resetForTest();
        NeuralTerminalService.resetForTest();
        NeuralTerminalService.setClockForTest(clock::get);
        NeuralSlots.setActive(slot);
        NeuralHostManager.setComputerIdAllocatorForTest(world -> 1000);
    }

    @AfterEach
    void tearDown() {
        NeuralHostManager.resetForTest();
        NeuralTerminalService.resetForTest();
        ComputerCraft.serverComputerRegistry = previousRegistry;
        NeuralSlots.resetForTest();
        Config.coreEnabled = oldCore;
        Config.adaptersEnabled = oldAdapters;
        Config.neuralEnabled = oldNeural;
        Config.neuralDebugHotkeyEnabled = oldHotkey;
        Config.neuralOpenRequestsPerSecond = oldRate;
        Config.neuralAuditLog = oldAudit;
    }

    @Test
    void openRequestOpensTheCallersLiveInstanceAndIsRateLimited() {
        World world = world(0);
        EntityPlayerMP alice = player(ALICE, "Alice", world);
        ItemStack stack = new ItemStack(new ItemNeuralInterface());
        slot.setStack(stack);
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(alice));
        NeuralHostManager.scan(Collections.singletonList(alice));
        NeuralComputer computer = NeuralHostManager.getActiveComputer(ALICE);
        assertNotNull(computer);

        assertTrue(NeuralTerminalService.handleOpenRequest(alice));
        verify(alice, times(1)).openGui(
            eq(FuzziPeripherals.instance),
            eq(NeuralTerminalService.GUI_ID),
            eq(world),
            eq(computer.getInstanceID()),
            eq(computer.getID()),
            eq(0));

        assertTrue(NeuralTerminalService.handleOpenRequest(alice));
        Config.neuralOpenRequestsPerSecond = 2;
        assertFalse(NeuralTerminalService.handleOpenRequest(alice));
        verify(alice, times(2)).openGui(any(), anyInt(), any(), anyInt(), anyInt(), anyInt());

        clock.addAndGet(1000L);
        assertTrue(NeuralTerminalService.handleOpenRequest(alice));
        verify(alice, times(3)).openGui(any(), anyInt(), any(), anyInt(), anyInt(), anyInt());
    }

    @Test
    void openRequestTurnsAnOffTerminalBackOn() throws Exception {
        World world = world(0);
        EntityPlayerMP alice = player(ALICE, "Alice", world);
        slot.setStack(new ItemStack(new ItemNeuralInterface()));
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(alice));
        NeuralHostManager.scan(Collections.singletonList(alice));
        NeuralComputer computer = NeuralHostManager.getActiveComputer(ALICE);
        assertNotNull(computer);

        Class<?> stateClass = Class.forName("dan200.computercraft.core.computer.Computer$State");
        Object off = Enum.valueOf(stateClass.asSubclass(Enum.class), "Off");
        Field stateField = dan200.computercraft.core.computer.Computer.class.getDeclaredField("m_state");
        stateField.setAccessible(true);
        stateField.set(computer.getComputer(), off);

        assertTrue(NeuralTerminalService.handleOpenRequest(alice));
        Field startField = dan200.computercraft.core.computer.Computer.class.getDeclaredField("m_startRequested");
        startField.setAccessible(true);
        assertTrue(startField.getBoolean(computer.getComputer()));
    }

    @Test
    void openRequestRequiresEnabledConfigWornOwnedLiveHost() {
        World world = world(0);
        EntityPlayerMP alice = player(ALICE, "Alice", world);
        slot.setStack(new ItemStack(new ItemNeuralInterface()));
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(alice));
        NeuralHostManager.scan(Collections.singletonList(alice));

        Config.neuralDebugHotkeyEnabled = false;
        assertFalse(NeuralTerminalService.handleOpenRequest(alice));
        Config.neuralDebugHotkeyEnabled = true;
        Config.neuralEnabled = false;
        assertFalse(NeuralTerminalService.handleOpenRequest(alice));
        Config.neuralEnabled = true;

        slot.setStack(null);
        assertFalse(NeuralTerminalService.handleOpenRequest(alice));
        verify(alice, never()).openGui(any(), anyInt(), any(), anyInt(), anyInt(), anyInt());
    }

    @Test
    void containerValidatesOwnerWornDimensionAliveAndConfigOnEveryCheck() {
        World world0 = world(0);
        World world1 = world(1);
        EntityPlayerMP alice = player(ALICE, "Alice", world0);
        EntityPlayerMP bob = player(BOB, "Bob", world0);
        ItemStack stack = new ItemStack(new ItemNeuralInterface());
        slot.setStack(stack);
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(alice));
        NeuralHostManager.scan(Collections.singletonList(alice));
        NeuralComputer computer = NeuralHostManager.getActiveComputer(ALICE);

        ContainerNeuralComputer container = NeuralTerminalService
            .createServerContainer(alice, computer.getInstanceID());
        assertNotNull(container);
        assertEquals(computer.getInstanceID(), container.getInstanceID());
        assertTrue(container.canInteractWith(alice));
        assertFalse(container.canInteractWith(bob));

        slot.setStack(null);
        assertFalse(container.canInteractWith(alice));
        slot.setStack(stack);
        assertTrue(container.canInteractWith(alice));

        alice.isDead = true;
        assertFalse(container.canInteractWith(alice));
        alice.isDead = false;
        alice.worldObj = world1;
        assertFalse(container.canInteractWith(alice));
        alice.worldObj = world0;

        Config.neuralDebugHotkeyEnabled = false;
        assertFalse(container.canInteractWith(alice));
        assertNull(NeuralTerminalService.createServerContainer(alice, computer.getInstanceID()));
        Config.neuralDebugHotkeyEnabled = true;

        assertNull(NeuralTerminalService.createServerContainer(alice, -1));
        assertNull(NeuralTerminalService.createServerContainer(alice, 99999));
    }

    @Test
    void guiHandlerServerBranchValidatesTheLiveInstanceBeforeCreatingContainer() {
        World world = world(0);
        EntityPlayerMP alice = player(ALICE, "Alice", world);
        slot.setStack(new ItemStack(new ItemNeuralInterface()));
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(alice));
        NeuralHostManager.scan(Collections.singletonList(alice));
        NeuralComputer computer = NeuralHostManager.getActiveComputer(ALICE);

        FuzziGuiHandler handler = new FuzziGuiHandler();
        Object result = handler.getServerGuiElement(
            NeuralTerminalService.GUI_ID,
            alice,
            world,
            computer.getInstanceID(),
            computer.getID(),
            0);
        assertTrue(result instanceof ContainerNeuralComputer);
        assertTrue(((ContainerNeuralComputer) result).canInteractWith(alice));
        assertNull(handler.getServerGuiElement(NeuralTerminalService.GUI_ID, alice, world, 99999, computer.getID(), 0));

        Config.neuralEnabled = false;
        assertNull(
            handler.getClientGuiElement(
                NeuralTerminalService.GUI_ID,
                alice,
                world,
                computer.getInstanceID(),
                computer.getID(),
                0));
    }

    @Test
    void networkOpenRequestHandlerRejectsMalformedUnsupportedAndIncompleteRequests() throws Exception {
        NeuralNetwork.OpenRequestHandler handler = new NeuralNetwork.OpenRequestHandler();
        NeuralOpenRequestMessage message = new NeuralOpenRequestMessage();

        assertNull(handler.onMessage(null, context(null, Side.SERVER)));
        assertNull(handler.onMessage(message, null));
        assertNull(handler.onMessage(message, context(null, Side.CLIENT)));
        assertNull(handler.onMessage(message, context(null, Side.SERVER)));

        NetHandlerPlayServer net = mock(NetHandlerPlayServer.class);
        assertNull(handler.onMessage(message, context(net, Side.SERVER)));

        Field versionField = NeuralOpenRequestMessage.class.getDeclaredField("version");
        versionField.setAccessible(true);
        versionField.setInt(message, NeuralOpenRequestMessage.PROTOCOL_VERSION + 1);
        assertNull(handler.onMessage(message, context(net, Side.SERVER)));
    }

    @Test
    void networkOpenRequestHandlerUsesServerHandlerPlayerIdentity() {
        World world = world(0);
        EntityPlayerMP alice = player(ALICE, "Alice", world);
        slot.setStack(new ItemStack(new ItemNeuralInterface()));
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(alice));
        NeuralHostManager.scan(Collections.singletonList(alice));
        NeuralComputer computer = NeuralHostManager.getActiveComputer(ALICE);
        NetHandlerPlayServer net = mock(NetHandlerPlayServer.class);
        net.playerEntity = alice;
        MessageContext context = context(net, Side.SERVER);

        assertNull(new NeuralNetwork.OpenRequestHandler().onMessage(new NeuralOpenRequestMessage(), context));
        verify(alice).openGui(
            eq(FuzziPeripherals.instance),
            eq(NeuralTerminalService.GUI_ID),
            eq(world),
            eq(computer.getInstanceID()),
            eq(computer.getID()),
            eq(0));

        assertNull(
            new NeuralNetwork.OpenRequestHandler()
                .onMessage(new NeuralOpenRequestMessage(), context(null, Side.CLIENT)));
    }

    private static MessageContext context(INetHandler handler, Side side) {
        try {
            Constructor<MessageContext> constructor = MessageContext.class
                .getDeclaredConstructor(INetHandler.class, Side.class);
            constructor.setAccessible(true);
            return constructor.newInstance(handler, side);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("could not create MessageContext", e);
        }
    }

    private static EntityPlayerMP player(UUID uuid, String name, World world) {
        EntityPlayerMP player = mock(EntityPlayerMP.class);
        when(player.getUniqueID()).thenReturn(uuid);
        when(player.getCommandSenderName()).thenReturn(name);
        when(player.isEntityAlive()).thenReturn(true);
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
        return world;
    }

    private static final class TestSlot implements NeuralSlot {

        private ItemStack stack;

        void setStack(ItemStack stack) {
            this.stack = stack;
        }

        @Override
        public ItemStack get(EntityPlayer player) {
            return stack;
        }

        @Override
        public void set(EntityPlayer player, ItemStack stack) {
            this.stack = stack;
        }

        @Override
        public String getName() {
            return "brain";
        }
    }
}
