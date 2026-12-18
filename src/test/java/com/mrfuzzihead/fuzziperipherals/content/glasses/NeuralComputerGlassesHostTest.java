package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.AdditionalMatchers.aryEq;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.glasses.ComputerBinding;
import com.mrfuzzihead.fuzziperipherals.api.glasses.DisplayHost;
import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesHostRegistry;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurface;
import com.mrfuzzihead.fuzziperipherals.content.neural.ItemNeuralInterface;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralComputer;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralComputers;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralHostManager;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralHosts;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralSlot;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralSlots;
import com.mrfuzzihead.fuzziperipherals.content.neural.PlayerNeuralHost;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.shared.computer.core.ServerComputerRegistry;
import dan200.computercraft.shared.pocket.items.ItemPocketComputer;

/** N4 neural host selection, owner/worn lifecycle, link event and glasses API coverage. */
class NeuralComputerGlassesHostTest {

    private static final UUID ALICE = UUID.fromString("aaaaaaaa-1111-2222-3333-444444444444");
    private static final UUID BOB = UUID.fromString("bbbbbbbb-1111-2222-3333-444444444444");
    private static final int COMPUTER_ID = 34;

    private ServerComputerRegistry previousRegistry;
    private boolean oldCore;
    private boolean oldAdapters;
    private boolean oldNeural;
    private boolean oldAudit;

    private World world;
    private EntityPlayerMP alice;
    private EntityPlayerMP bob;
    private ItemStack neuralStack;
    private ItemStack glassesStack;
    private TestNeuralSlot neuralSlot;
    private TestGlassesSlot glassesSlot;

    @BeforeEach
    void setUp() {
        oldCore = Config.coreEnabled;
        oldAdapters = Config.adaptersEnabled;
        oldNeural = Config.neuralEnabled;
        oldAudit = Config.neuralAuditLog;
        Config.coreEnabled = true;
        Config.adaptersEnabled = true;
        Config.neuralEnabled = true;
        Config.neuralAuditLog = false;

        previousRegistry = ComputerCraft.serverComputerRegistry;
        ComputerCraft.serverComputerRegistry = new ServerComputerRegistry();
        GlassesHostRegistry.clear();
        ComputerGlassesHosts.clear();
        GlassesResolutionCache.clearAll();
        GlassesServerEvents.reset();
        GlassesWearers.reset();
        NeuralHostManager.resetForTest();
        NeuralComputers.reset();
        ComputerHostResolver.resetForTest();
        NeuralSlots.resetForTest();

        world = world(0);
        alice = player(ALICE, "Alice", world);
        bob = player(BOB, "Bob", world);
        neuralStack = new ItemStack(new ItemNeuralInterface());
        glassesStack = new ItemStack(new ItemGlasses());
        neuralSlot = new TestNeuralSlot();
        glassesSlot = new TestGlassesSlot();
        NeuralSlots.setActive(neuralSlot);
        GlassesSlots.setActive(glassesSlot);
        NeuralHostManager.setComputerIdAllocatorForTest(ignored -> COMPUTER_ID);
    }

    @AfterEach
    void tearDown() {
        NeuralHostManager.resetForTest();
        ComputerCraft.serverComputerRegistry = previousRegistry;
        NeuralSlots.resetForTest();
        GlassesSlots.setActive(null);
        GlassesWearers.reset();
        GlassesHostRegistry.clear();
        ComputerGlassesHosts.clear();
        GlassesResolutionCache.clearAll();
        GlassesServerEvents.reset();
        NeuralComputers.reset();
        ComputerHostResolver.resetForTest();
        AdapterRegistry.clear();
        Config.coreEnabled = oldCore;
        Config.adaptersEnabled = oldAdapters;
        Config.neuralEnabled = oldNeural;
        Config.neuralAuditLog = oldAudit;
    }

    @Test
    void resolverSelectsNeuralHostOnlyForExpectedNeuralIds() {
        ComputerHostResolver.registerNeuralResolver(NeuralComputers::isExpected);
        NeuralComputers.expect(COMPUTER_ID);

        GlassesComputerApi neural = new GlassesComputerApi(computer(COMPUTER_ID));
        assertTrue(neural.getHost() instanceof NeuralComputerGlassesHost);
        assertEquals(COMPUTER_ID, neural.getComputerId());

        GlassesComputerApi fixed = new GlassesComputerApi(computer(COMPUTER_ID + 1));
        assertSame(
            ComputerGlassesHost.class,
            fixed.getHost()
                .getClass());

        ItemStack pocket = new ItemStack(new ItemPocketComputer());
        net.minecraft.nbt.NBTTagCompound tag = new net.minecraft.nbt.NBTTagCompound();
        tag.setInteger("computerID", COMPUTER_ID + 2);
        pocket.setTagCompound(tag);
        bob.inventory.mainInventory[0] = pocket;
        GlassesWearers.setSource(this::online);
        GlassesComputerApi pocketApi = new GlassesComputerApi(computer(COMPUTER_ID + 2));
        assertTrue(pocketApi.getHost() instanceof PocketComputerGlassesHost);

        NeuralComputers.clear(COMPUTER_ID);
        GlassesComputerApi noLongerNeural = new GlassesComputerApi(computer(COMPUTER_ID));
        assertSame(
            ComputerGlassesHost.class,
            noLongerNeural.getHost()
                .getClass());
    }

    @Test
    void ownerWornNeuralIsRequiredAndCopiedGlassesCannotClaimTerminal() {
        activateNeural();
        bindGlasses(99L);
        glassesSlot.put(ALICE, glassesStack);
        ItemStack copy = glassesStack.copy();
        glassesSlot.put(BOB, copy);
        GlassesWearers.setSource(this::online);

        NeuralComputerGlassesHost host = new NeuralComputerGlassesHost(COMPUTER_ID);
        host.refresh();

        assertTrue(host.isSessionActive());
        assertEquals(99L, host.getTerminalId());
        assertSame(host, GlassesHostRegistry.get(99L));
        assertEquals(Collections.singletonList(alice), host.getUsers());
        assertTrue(host.acceptsUser(alice));
        assertFalse(host.acceptsUser(bob), "a copied glasses wearer is not the neural owner");

        neuralSlot.set(null);
        host.refresh();
        assertFalse(host.isSessionActive());
        assertEquals(0L, host.getTerminalId());
        assertNull(GlassesHostRegistry.get(99L));
        assertTrue(
            host.getUsers()
                .isEmpty());
        assertFalse(host.acceptsUser(alice));
    }

    @Test
    void copiedGlassesAloneNeverServeWithoutWornOwnerGlasses() {
        activateNeural();
        bindGlasses(99L);
        glassesSlot.put(BOB, glassesStack.copy());
        GlassesWearers.setSource(this::online);

        NeuralComputerGlassesHost host = new NeuralComputerGlassesHost(COMPUTER_ID);
        host.refresh();

        assertFalse(host.isSessionActive());
        assertNull(GlassesHostRegistry.get(99L));
        assertTrue(
            host.getUsers()
                .isEmpty());
        assertFalse(host.acceptsUser(bob));
    }

    @Test
    void terminalTakeoverRefusalLeavesCompetitorOwnerAndEndsSession() {
        activateNeural();
        bindGlasses(99L);
        glassesSlot.put(ALICE, glassesStack);
        GlassesWearers.setSource(this::online);
        NeuralComputerGlassesHost host = new NeuralComputerGlassesHost(COMPUTER_ID);
        host.refresh();
        assertSame(host, GlassesHostRegistry.get(99L));

        NamedHost competitor = new NamedHost(99L);
        GlassesHostRegistry.register(competitor);
        host.refresh();

        assertFalse(host.isSessionActive());
        assertEquals(0L, host.getTerminalId());
        assertSame(competitor, GlassesHostRegistry.get(99L));
        assertTrue(
            host.getUsers()
                .isEmpty());
        assertFalse(host.acceptsUser(alice));
    }

    @Test
    void activationFromQueuedTaskIsRefusedAfterNeuralHostLoss() {
        ComputerHostResolver.registerNeuralResolver(NeuralComputers::isExpected);
        NeuralComputers.expect(COMPUTER_ID);
        NeuralComputerGlassesHost host = new NeuralComputerGlassesHost(COMPUTER_ID);
        host.activate();
        host.onNeuralHostLost();
        GlassesServerEvents.drainTasksForTest();

        assertTrue(host.hasLostNeuralHost());
        assertNull(ComputerGlassesHosts.get(COMPUTER_ID));
        assertFalse(host.isSessionActive());
    }

    @Test
    void neuralUnwearCleansSessionSurfaceCacheAndClientState() throws Exception {
        ComputerHostResolver.registerNeuralResolver(NeuralComputers::isExpected);
        NeuralComputerGlassesHost host = liveHost();

        IComputerAccess access = mock(IComputerAccess.class);
        host.addComputer(access);
        host.getGlobalSurface()
            .addText(1, 1, "N4", null);
        host.addMessage("notice", 0x112233, 0.5F);
        host.setHudBackground(0x445566, 0.75F);
        host.setHudVisible(true);
        assertTrue(host.isSessionActive());
        assertSame(host, GlassesHostRegistry.get(99L));

        neuralSlot.set(null);
        NeuralHostManager.scan(online());

        assertTrue(host.hasLostNeuralHost());
        assertFalse(host.isSessionActive());
        assertEquals(0L, host.getTerminalId());
        assertNull(GlassesHostRegistry.get(99L));
        assertNull(ComputerGlassesHosts.get(COMPUTER_ID));
        assertFalse(host.hasComputers());
        assertTrue(
            host.getUsers()
                .isEmpty());
        assertEquals(
            0,
            host.getGlobalSurface()
                .getAllIds()
                .size());
        assertTrue(
            host.getMessages()
                .isEmpty());
        assertEquals(0, host.getHudBackground());
        assertFalse(host.isHudVisible());
        assertFalse(NeuralHostManager.hasActiveHost(ALICE));
        assertEquals(0, NeuralHosts.size());
    }

    @Test
    void deathAndDimensionChangeCleanTheHostBeforeScan() {
        ComputerHostResolver.registerNeuralResolver(NeuralComputers::isExpected);
        NeuralComputerGlassesHost host = liveHost();
        alice.isDead = true;
        host.refresh();
        assertFalse(host.isSessionActive());
        assertNull(GlassesHostRegistry.get(99L));

        alice.isDead = false;
        host.refresh();
        assertTrue(host.isSessionActive());
        alice.worldObj = world(1);
        host.refresh();
        assertFalse(host.isSessionActive());
        assertNull(GlassesHostRegistry.get(99L));
    }

    @Test
    void unwearingBoundGlassesPreservesServerSurfaceAndReattaches() throws Exception {
        ComputerHostResolver.registerNeuralResolver(NeuralComputers::isExpected);
        NeuralComputerGlassesHost host = liveHost();
        int surfaceId = host.getGlobalSurface()
            .addText(4, 5, "keep", null)
            .getId();
        assertTrue(host.acceptsUser(alice));
        assertFalse(host.acceptsUser(null));

        glassesSlot.put(ALICE, null);
        alice.inventory.mainInventory[0] = glassesStack;
        host.refresh();
        assertTrue(host.isSessionActive());
        assertNull(GlassesHostRegistry.get(99L));
        assertTrue(
            host.getUsers()
                .isEmpty());
        assertFalse(host.acceptsUser(alice));
        assertEquals(
            surfaceId,
            host.getGlobalSurface()
                .getAllIds()
                .get(0));

        alice.inventory.mainInventory[0] = null;
        glassesSlot.put(ALICE, glassesStack);
        host.refresh();
        assertSame(host, GlassesHostRegistry.get(99L));
        assertEquals(Collections.singletonList(alice), host.getUsers());
        assertTrue(host.acceptsUser(alice));
        assertEquals(
            surfaceId,
            host.getGlobalSurface()
                .getAllIds()
                .get(0));

        host.onNeuralHostLost();
        host.refresh();
        assertTrue(host.hasLostNeuralHost());
        assertFalse(host.acceptsUser(alice));
    }

    @Test
    void linkChangedEventReportsBindRebindAndClearWhileRunning() {
        ComputerHostResolver.registerNeuralResolver(NeuralComputers::isExpected);
        activateNeural();
        GlassesWearers.setSource(this::online);
        NeuralComputerGlassesHost host = new NeuralComputerGlassesHost(COMPUTER_ID);
        IComputerAccess access = mock(IComputerAccess.class);
        host.addComputer(access);
        host.refresh();
        verify(access, never()).queueEvent(eq(NeuralComputerGlassesHost.LINK_CHANGED_EVENT), any(Object[].class));

        bindGlasses(99L);
        glassesSlot.put(ALICE, glassesStack);
        host.refresh();
        verify(access).queueEvent(
            eq(NeuralComputerGlassesHost.LINK_CHANGED_EVENT),
            aryEq(new Object[] { Boolean.TRUE, TerminalId.format(99L), Integer.valueOf(COMPUTER_ID) }));

        clearInvocations(access);
        TerminalId.set(glassesStack, 100L);
        host.refresh();
        verify(access).queueEvent(
            eq(NeuralComputerGlassesHost.LINK_CHANGED_EVENT),
            aryEq(new Object[] { Boolean.TRUE, TerminalId.format(100L), Integer.valueOf(COMPUTER_ID) }));
        assertEquals(100L, host.getTerminalId());

        clearInvocations(access);
        ComputerBinding.clear(glassesStack);
        host.refresh();
        verify(access).queueEvent(
            eq(NeuralComputerGlassesHost.LINK_CHANGED_EVENT),
            aryEq(new Object[] { Boolean.FALSE, null, Integer.valueOf(COMPUTER_ID) }));
        assertFalse(host.isSessionActive());
        assertNull(GlassesHostRegistry.get(100L));
    }

    @Test
    void playerNeuralHostReportsBoundGlassesAndCapabilities() {
        activateNeural();
        PlayerNeuralHost host = NeuralHostManager.getActiveHost(ALICE);
        assertFalse(host.isBoundToGlasses());
        assertNull(host.getBoundGlassesTerminal());
        assertEquals(
            Boolean.TRUE,
            host.getCapabilities()
                .get("glasses"));

        bindGlasses(555L);
        alice.inventory.mainInventory[0] = glassesStack;
        assertTrue(host.isBoundToGlasses());
        assertEquals(TerminalId.format(555L), host.getBoundGlassesTerminal());

        alice.inventory.mainInventory[0] = null;
        glassesSlot.put(ALICE, glassesStack);
        assertTrue(host.isBoundToGlasses());
        assertEquals(TerminalId.format(555L), host.getBoundGlassesTerminal());

        ComputerBinding.clear(glassesStack);
        assertFalse(host.isBoundToGlasses());
        assertNull(host.getBoundGlassesTerminal());
    }

    @Test
    void glassesLuaApiUsesNeuralHostOnlyForNeuralComputerId() {
        AdapterRegistry.register(new GlassesHostAdapter());
        ComputerHostResolver.registerNeuralResolver(NeuralComputers::isExpected);
        NeuralComputers.expect(COMPUTER_ID);
        activateNeural();
        bindGlasses(99L);
        glassesSlot.put(ALICE, glassesStack);
        GlassesWearers.setSource(this::online);

        GlassesComputerApi api = new GlassesComputerApi(computer(COMPUTER_ID));
        assertTrue(api.getHost() instanceof NeuralComputerGlassesHost);
        assertTrue(
            Arrays.asList(api.getMethodNames())
                .contains("sync"));
        api.startup();
        GlassesServerEvents.drainTasksForTest();

        assertTrue(
            api.getHost()
                .isSessionActive());
        assertEquals(
            99L,
            api.getHost()
                .getTerminalId());
        assertSame(api.getHost(), ComputerGlassesHosts.get(COMPUTER_ID));
        assertSame(api.getHost(), GlassesHostRegistry.get(99L));

        api.shutdown();
        GlassesServerEvents.drainTasksForTest();
        assertNull(ComputerGlassesHosts.get(COMPUTER_ID));
        assertNull(GlassesHostRegistry.get(99L));
    }

    private NeuralComputerGlassesHost liveHost() {
        activateNeural();
        bindGlasses(99L);
        glassesSlot.put(ALICE, glassesStack);
        GlassesWearers.setSource(this::online);
        NeuralComputerGlassesHost host = new NeuralComputerGlassesHost(COMPUTER_ID);
        host.activate();
        GlassesServerEvents.drainTasksForTest();
        assertTrue(host.isSessionActive());
        return host;
    }

    private NeuralComputer activateNeural() {
        neuralSlot.set(neuralStack);
        NeuralHostManager.setPlayerSourceForTest(this::online);
        GlassesWearers.setSource(this::online);
        NeuralHostManager.scan(online());
        NeuralComputer computer = NeuralHostManager.getActiveComputer(ALICE);
        assertNotNull(computer);
        return computer;
    }

    private void bindGlasses(long terminalId) {
        ComputerBinding.bind(glassesStack, COMPUTER_ID);
        TerminalId.set(glassesStack, terminalId);
    }

    private List<EntityPlayerMP> online() {
        return Arrays.asList(alice, bob);
    }

    private static IComputerAccess computer(int id) {
        IComputerAccess computer = mock(IComputerAccess.class);
        when(computer.getID()).thenReturn(id);
        return computer;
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

    private static final class TestNeuralSlot implements NeuralSlot {

        private ItemStack stack;

        void set(ItemStack stack) {
            this.stack = stack;
        }

        @Override
        public ItemStack get(net.minecraft.entity.player.EntityPlayer player) {
            return player != null && ALICE.equals(player.getUniqueID()) ? stack : null;
        }

        @Override
        public void set(net.minecraft.entity.player.EntityPlayer player, ItemStack stack) {
            this.stack = stack;
        }

        @Override
        public String getName() {
            return "brain";
        }

        @Override
        public boolean isAvailable() {
            return true;
        }
    }

    private static final class TestGlassesSlot implements GlassesSlot {

        private final Map<UUID, ItemStack> stacks = new HashMap<>();

        void put(UUID uuid, ItemStack stack) {
            if (stack == null) {
                stacks.remove(uuid);
            } else {
                stacks.put(uuid, stack);
            }
        }

        @Override
        public ItemStack get(net.minecraft.entity.player.EntityPlayer player) {
            return player == null ? null : stacks.get(player.getUniqueID());
        }

        @Override
        public void set(net.minecraft.entity.player.EntityPlayer player, ItemStack stack) {
            if (player != null) {
                put(player.getUniqueID(), stack);
            }
        }

        @Override
        public String getName() {
            return "neural-test-glasses";
        }
    }

    private static final class NamedHost implements DisplayHost {

        private final long terminalId;
        private final GlassesSurface surface;

        private NamedHost(long terminalId) {
            this.terminalId = terminalId;
            this.surface = new GlassesSurface(terminalId);
        }

        @Override
        public long getTerminalId() {
            return terminalId;
        }

        @Override
        public GlassesSurface getSurface() {
            return surface;
        }

        @Override
        public List<EntityPlayerMP> getUsers() {
            return Collections.emptyList();
        }

        @Override
        public void sync() {}

        @Override
        public void sendSnapshot(EntityPlayerMP player) {}

        @Override
        public void sendClear(EntityPlayerMP player) {}
    }
}
