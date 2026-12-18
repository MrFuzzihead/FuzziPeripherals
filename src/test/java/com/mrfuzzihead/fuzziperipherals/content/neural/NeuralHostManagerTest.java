package com.mrfuzzihead.fuzziperipherals.content.neural;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Collections;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.shared.computer.core.ComputerFamily;
import dan200.computercraft.shared.computer.core.ServerComputer;
import dan200.computercraft.shared.computer.core.ServerComputerRegistry;
import dan200.computercraft.shared.network.ComputerCraftPacket;

class NeuralHostManagerTest {

    private static final UUID ALICE = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
    private static final UUID BOB = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");
    private static final UUID OTHER = UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc");

    private final AtomicInteger nextComputerId = new AtomicInteger(1000);
    private final AtomicInteger allocationCalls = new AtomicInteger();
    private final TestSlot slot = new TestSlot();

    private ServerComputerRegistry previousRegistry;
    private boolean oldCore;
    private boolean oldAdapters;
    private boolean oldNeural;
    private boolean oldAudit;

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
        NeuralHostManager.resetForTest();
        NeuralSlots.setActive(slot);
        NeuralHostManager.setComputerIdAllocatorForTest(world -> {
            allocationCalls.incrementAndGet();
            return nextComputerId.getAndIncrement();
        });
    }

    @AfterEach
    void tearDown() {
        NeuralHostManager.resetForTest();
        ComputerCraft.serverComputerRegistry = previousRegistry;
        NeuralSlots.resetForTest();
        BaublesNeuralCompat.resetForTest();
        slot.setStack(null);
        Config.coreEnabled = oldCore;
        Config.adaptersEnabled = oldAdapters;
        Config.neuralEnabled = oldNeural;
        Config.neuralAuditLog = oldAudit;
    }

    @Test
    void activationClaimsIdentityAllocatesFreshComputerAndWiresLiveApi() {
        World world = world(0);
        EntityPlayer alice = player(ALICE, world);
        ItemStack stack = neuralStack();
        slot.setStack(stack);
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(alice));

        NeuralHostManager.scan(Collections.singletonList(alice));

        assertTrue(NeuralHostManager.hasActiveHost(ALICE));
        PlayerNeuralHost host = NeuralHostManager.getActiveHost(ALICE);
        NeuralComputer computer = NeuralHostManager.getActiveComputer(ALICE);
        assertNotNull(host);
        assertNotNull(computer);
        assertTrue(host.isActive());
        assertSame(host, NeuralHosts.get(1000));
        assertSame(computer, ComputerCraft.serverComputerRegistry.get(computer.getInstanceID()));
        assertEquals(1000, computer.getID());
        assertEquals(39, NeuralComputer.TERMINAL_WIDTH);
        assertEquals(13, NeuralComputer.TERMINAL_HEIGHT);
        assertEquals(1, allocationCalls.get());

        assertEquals(ALICE, NeuralNbt.getOwner(stack));
        assertEquals("Alice", NeuralNbt.getOwnerName(stack));
        assertNotNull(NeuralNbt.getHostId(stack));
        assertEquals(1000, NeuralNbt.getComputerId(stack));
        assertTrue(NeuralNbt.hasSessionId(stack));
        assertTrue(NeuralNbt.hasInstanceId(stack));
        assertEquals(ComputerCraft.serverComputerRegistry.getSessionID(), NeuralNbt.getSessionId(stack));
        assertEquals(computer.getInstanceID(), NeuralNbt.getInstanceId(stack));
        assertEquals(host.getHostUuid(), NeuralNbt.getHostId(stack));

        NeuralHostAdapter adapter = new NeuralHostAdapter();
        assertEquals(1000, adapter.getComputerId(host));
        assertEquals(host.getHostId(), adapter.getHostId(host));
        assertEquals("Alice", adapter.getOwner(host));
        assertEquals(ALICE.toString(), adapter.getOwnerId(host));
        assertTrue(adapter.isWorn(host));
        assertFalse(adapter.isBoundToGlasses(host));
        assertNull(adapter.getBoundGlassesTerminal(host));
        assertEquals(
            "player",
            adapter.getCapabilities(host)
                .get("host"));
        assertEquals(
            Boolean.TRUE,
            adapter.getCapabilities(host)
                .get("computer"));
        assertTrue(NeuralComputers.isExpected(1000));
        assertEquals(
            Boolean.TRUE,
            adapter.getCapabilities(host)
                .get("glasses"));
        assertEquals(
            Boolean.FALSE,
            adapter.getCapabilities(host)
                .get("modules"));
    }

    @Test
    void repeatScanReusesSameHostInstanceAndComputer() {
        World world = world(0);
        EntityPlayer alice = player(ALICE, world);
        slot.setStack(neuralStack());
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(alice));

        NeuralHostManager.scan(Collections.singletonList(alice));
        PlayerNeuralHost firstHost = NeuralHostManager.getActiveHost(ALICE);
        NeuralComputer firstComputer = NeuralHostManager.getActiveComputer(ALICE);
        int firstInstance = firstComputer.getInstanceID();
        clearInvocations(alice.inventory);

        NeuralHostManager.scan(Collections.singletonList(alice));

        assertEquals(1, allocationCalls.get());
        assertSame(firstHost, NeuralHostManager.getActiveHost(ALICE));
        assertSame(firstComputer, NeuralHostManager.getActiveComputer(ALICE));
        assertEquals(firstInstance, firstComputer.getInstanceID());
        verify(alice.inventory, never()).markDirty();
    }

    @Test
    void labelChangeSyncsComputerItemAndMarksInventoryDirty() {
        World world = world(0);
        EntityPlayer alice = player(ALICE, world);
        ItemStack stack = neuralStack();
        slot.setStack(stack);
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(alice));
        NeuralHostManager.scan(Collections.singletonList(alice));

        PlayerNeuralHost host = NeuralHostManager.getActiveHost(ALICE);
        NeuralComputer computer = NeuralHostManager.getActiveComputer(ALICE);
        clearInvocations(alice.inventory);

        assertEquals("Lab Brain", host.setLabel("  Lab Brain  "));
        assertEquals("Lab Brain", computer.getLabel());
        assertEquals("Lab Brain", NeuralNbt.getLabel(stack));
        verify(alice.inventory).markDirty();

        clearInvocations(alice.inventory);
        NeuralHostManager.scan(Collections.singletonList(alice));
        verify(alice.inventory, never()).markDirty();

        ComputerCraftPacket packet = new ComputerCraftPacket();
        packet.m_packetType = ComputerCraftPacket.SetLabel;
        packet.m_dataString = new String[] { "Remote" };
        computer.handlePacket(packet, alice);
        assertEquals("Remote", computer.getLabel());
        NeuralHostManager.scan(Collections.singletonList(alice));
        assertEquals("Remote", NeuralNbt.getLabel(stack));
        verify(alice.inventory).markDirty();
    }

    @Test
    void unwearDeactivatesAndPreservesPersistentIdentity() {
        World world = world(0);
        EntityPlayer alice = player(ALICE, world);
        ItemStack stack = neuralStack();
        slot.setStack(stack);
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(alice));
        NeuralHostManager.scan(Collections.singletonList(alice));
        PlayerNeuralHost host = NeuralHostManager.getActiveHost(ALICE);
        NeuralComputer computer = NeuralHostManager.getActiveComputer(ALICE);
        UUID hostId = NeuralNbt.getHostId(stack);

        alice.inventory.mainInventory[0] = stack;
        slot.setStack(null);
        NeuralHostManager.scan(Collections.singletonList(alice));

        assertFalse(NeuralHostManager.hasActiveHost(ALICE));
        assertEquals(0, NeuralHostManager.getActiveHostCount());
        assertFalse(host.isActive());
        assertFalse(host.isWorn());
        assertNull(NeuralHosts.get(1000));
        assertNull(ComputerCraft.serverComputerRegistry.get(computer.getInstanceID()));
        assertEquals(ALICE, NeuralNbt.getOwner(stack));
        assertEquals(hostId, NeuralNbt.getHostId(stack));
        assertEquals(1000, NeuralNbt.getComputerId(stack));
        assertFalse(NeuralNbt.hasInstanceId(stack));
        assertFalse(NeuralNbt.hasSessionId(stack));
        assertFalse(NeuralComputers.isExpected(1000));
        assertNull(NeuralHostManager.activeWornOwnerForComputer(1000));
    }

    @Test
    void ownerMismatchDeniesWithoutAllocating() {
        World world = world(0);
        EntityPlayer alice = player(ALICE, world);
        ItemStack stack = neuralStack();
        NeuralNbt.setOwner(stack, OTHER);
        slot.setStack(stack);
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(alice));

        NeuralHostManager.scan(Collections.singletonList(alice));

        assertFalse(NeuralHostManager.hasActiveHost(ALICE));
        assertEquals(0, NeuralHostManager.getActiveHostCount());
        assertEquals(0, allocationCalls.get());
        assertEquals(OTHER, NeuralNbt.getOwner(stack));
        assertNull(NeuralNbt.getHostId(stack));
        assertEquals(0, NeuralHosts.size());
        assertTrue(
            ComputerCraft.serverComputerRegistry.getComputers()
                .isEmpty());
    }

    @Test
    void duplicateStackDeactivatesAllAndRejectsUntilCopyRemoved() {
        World world = world(0);
        EntityPlayer alice = player(ALICE, world);
        ItemStack stack = neuralStack();
        slot.setStack(stack);
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(alice));
        NeuralHostManager.scan(Collections.singletonList(alice));
        assertTrue(NeuralHostManager.hasActiveHost(ALICE));

        ItemStack copy = stack.copy();
        alice.inventory.mainInventory[0] = copy;
        NeuralHostManager.scan(Collections.singletonList(alice));

        assertFalse(NeuralHostManager.hasActiveHost(ALICE));
        assertEquals(0, NeuralHostManager.getActiveHostCount());
        assertEquals(0, NeuralHosts.size());
        assertTrue(
            ComputerCraft.serverComputerRegistry.getComputers()
                .isEmpty());
        assertFalse(NeuralNbt.hasInstanceId(stack));
        assertFalse(NeuralNbt.hasSessionId(stack));
        assertFalse(NeuralNbt.hasInstanceId(copy));
        assertFalse(NeuralNbt.hasSessionId(copy));

        alice.inventory.mainInventory[0] = null;
        NeuralHostManager.scan(Collections.singletonList(alice));
        assertTrue(NeuralHostManager.hasActiveHost(ALICE));
        assertEquals(1000, NeuralHostManager.getActiveComputerId(ALICE));
        assertEquals(1, allocationCalls.get());
    }

    @Test
    void allocationFailureRetriesOnNextScan() {
        World world = world(0);
        EntityPlayer alice = player(ALICE, world);
        ItemStack stack = neuralStack();
        slot.setStack(stack);
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(alice));
        NeuralHostManager.setComputerIdAllocatorForTest(ignored -> -1);

        NeuralHostManager.scan(Collections.singletonList(alice));

        assertFalse(NeuralHostManager.hasActiveHost(ALICE));
        assertEquals(0, NeuralHosts.size());
        assertEquals(ALICE, NeuralNbt.getOwner(stack));
        assertEquals("Alice", NeuralNbt.getOwnerName(stack));
        assertNotNull(NeuralNbt.getHostId(stack));
        assertEquals(-1, NeuralNbt.getComputerId(stack));
        assertTrue(
            ComputerCraft.serverComputerRegistry.getComputers()
                .isEmpty());

        NeuralHostManager.setComputerIdAllocatorForTest(ignored -> 777);
        NeuralHostManager.scan(Collections.singletonList(alice));
        assertTrue(NeuralHostManager.hasActiveHost(ALICE));
        assertEquals(777, NeuralHostManager.getActiveComputerId(ALICE));
    }

    @Test
    void zeroIdAllocationRetriesWithinActivation() {
        World world = world(0);
        EntityPlayer alice = player(ALICE, world);
        ItemStack stack = neuralStack();
        slot.setStack(stack);
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(alice));
        AtomicInteger calls = new AtomicInteger();
        NeuralHostManager.setComputerIdAllocatorForTest(ignored -> calls.getAndIncrement() == 0 ? 0 : 1000);

        NeuralHostManager.scan(Collections.singletonList(alice));

        assertTrue(NeuralHostManager.hasActiveHost(ALICE));
        assertEquals(1000, NeuralHostManager.getActiveComputerId(ALICE));
        assertEquals(2, calls.get(), "fresh-world zero allocation retries to a positive id");
    }

    @Test
    void corruptNbtIsSanitizedAndReassigned() {
        World world = world(0);
        EntityPlayer alice = player(ALICE, world);
        ItemStack stack = neuralStack();
        NBTTagCompound outer = new NBTTagCompound();
        NBTTagCompound root = new NBTTagCompound();
        root.setString(NeuralNbt.HOST_ID_TAG, "not-a-uuid");
        root.setString(NeuralNbt.OWNER_TAG, "also-not-a-uuid");
        root.setInteger(NeuralNbt.COMPUTER_ID_TAG, -5);
        outer.setTag(NeuralNbt.ROOT_TAG, root);
        stack.setTagCompound(outer);
        slot.setStack(stack);
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(alice));

        NeuralHostManager.scan(Collections.singletonList(alice));

        assertTrue(NeuralHostManager.hasActiveHost(ALICE));
        assertEquals(ALICE, NeuralNbt.getOwner(stack));
        assertEquals("Alice", NeuralNbt.getOwnerName(stack));
        assertNotNull(NeuralNbt.getHostId(stack));
        assertEquals(1000, NeuralNbt.getComputerId(stack));
    }

    @Test
    void dimensionChangeReplacesComputerKeepingPersistentId() {
        World world0 = world(0);
        EntityPlayer alice = player(ALICE, world0);
        slot.setStack(neuralStack());
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(alice));
        NeuralHostManager.scan(Collections.singletonList(alice));
        PlayerNeuralHost oldHost = NeuralHostManager.getActiveHost(ALICE);
        NeuralComputer oldComputer = NeuralHostManager.getActiveComputer(ALICE);
        int oldInstance = oldComputer.getInstanceID();
        int computerId = oldComputer.getID();

        World world1 = world(1);
        alice.worldObj = world1;
        NeuralHostManager.scan(Collections.singletonList(alice));

        assertTrue(NeuralHostManager.hasActiveHost(ALICE));
        assertFalse(oldHost.isActive());
        assertNotEquals(oldComputer, NeuralHostManager.getActiveComputer(ALICE));
        NeuralComputer fresh = NeuralHostManager.getActiveComputer(ALICE);
        assertSame(world1, fresh.getWorld());
        assertEquals(computerId, fresh.getID());
        assertNotEquals(oldInstance, fresh.getInstanceID());
        assertNull(ComputerCraft.serverComputerRegistry.get(oldInstance));
        assertSame(fresh, ComputerCraft.serverComputerRegistry.get(fresh.getInstanceID()));
        assertEquals(1, allocationCalls.get());
    }

    @Test
    void deathAndRespawnLifecycleIsDeterministic() {
        World world = world(0);
        EntityPlayer alice = player(ALICE, world);
        ItemStack stack = neuralStack();
        slot.setStack(stack);
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(alice));
        NeuralHostManager.scan(Collections.singletonList(alice));
        PlayerNeuralHost firstHost = NeuralHostManager.getActiveHost(ALICE);
        assertTrue(firstHost.isActive());

        alice.isDead = true;
        NeuralHostManager.scan(Collections.singletonList(alice));
        assertFalse(firstHost.isActive());
        assertFalse(NeuralHostManager.hasActiveHost(ALICE));
        assertEquals(0, NeuralHosts.size());

        alice.isDead = false;
        NeuralHostManager.scan(Collections.singletonList(alice));
        assertTrue(NeuralHostManager.hasActiveHost(ALICE));
        assertNotEquals(firstHost, NeuralHostManager.getActiveHost(ALICE));
        assertEquals(1000, NeuralHostManager.getActiveComputerId(ALICE));
    }

    @Test
    void logoutCleanupRemovesLiveHostAndRegistry() {
        World world = world(0);
        EntityPlayer alice = player(ALICE, world);
        ItemStack stack = neuralStack();
        slot.setStack(stack);
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(alice));
        NeuralHostManager.scan(Collections.singletonList(alice));
        NeuralComputer computer = NeuralHostManager.getActiveComputer(ALICE);

        NeuralHostManager.setPlayerSourceForTest(Collections::emptyList);
        NeuralHostManager.scan(Collections.emptyList());

        assertFalse(NeuralHostManager.hasActiveHost(ALICE));
        assertNull(ComputerCraft.serverComputerRegistry.get(computer.getInstanceID()));
        assertEquals(ALICE, NeuralNbt.getOwner(stack));
        assertEquals(1000, NeuralNbt.getComputerId(stack));
    }

    @Test
    void configDisableDeactivatesAndReenableReactivates() {
        World world = world(0);
        EntityPlayer alice = player(ALICE, world);
        ItemStack stack = neuralStack();
        slot.setStack(stack);
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(alice));
        NeuralHostManager.scan(Collections.singletonList(alice));
        NeuralComputer oldComputer = NeuralHostManager.getActiveComputer(ALICE);

        Config.neuralEnabled = false;
        NeuralHostManager.scan(Collections.singletonList(alice));
        assertFalse(NeuralHostManager.hasActiveHost(ALICE));
        assertNull(ComputerCraft.serverComputerRegistry.get(oldComputer.getInstanceID()));
        assertEquals(0, NeuralHosts.size());

        Config.neuralEnabled = true;
        NeuralHostManager.scan(Collections.singletonList(alice));
        assertTrue(NeuralHostManager.hasActiveHost(ALICE));
        assertEquals(1000, NeuralHostManager.getActiveComputerId(ALICE));
        assertEquals(1, allocationCalls.get());
    }

    @Test
    void worldUnloadOnlyDeactivatesHostsInThatWorld() {
        World world0 = world(0);
        World world1 = world(1);
        EntityPlayer alice = player(ALICE, world0);
        EntityPlayer bob = player(BOB, world1);
        ItemStack aliceStack = neuralStack();
        ItemStack bobStack = neuralStack();
        NeuralSlots.setActive(new NeuralSlot() {

            @Override
            public ItemStack get(EntityPlayer player) {
                return ALICE.equals(player.getUniqueID()) ? aliceStack : bobStack;
            }

            @Override
            public void set(EntityPlayer player, ItemStack stack) {}

            @Override
            public String getName() {
                return "brain";
            }
        });
        NeuralHostManager.setPlayerSourceForTest(() -> Arrays.asList(alice, bob));
        NeuralHostManager.scan(Arrays.asList(alice, bob));
        assertTrue(NeuralHostManager.hasActiveHost(ALICE));
        assertTrue(NeuralHostManager.hasActiveHost(BOB));

        NeuralHostManager.onWorldUnload(world0);

        assertFalse(NeuralHostManager.hasActiveHost(ALICE));
        assertTrue(NeuralHostManager.hasActiveHost(BOB));
    }

    @Test
    void resetClearsHostsRegistryAndApi() {
        World world = world(0);
        EntityPlayer alice = player(ALICE, world);
        slot.setStack(neuralStack());
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(alice));
        NeuralHostManager.scan(Collections.singletonList(alice));
        NeuralComputer computer = NeuralHostManager.getActiveComputer(ALICE);

        NeuralHostManager.reset();

        assertFalse(NeuralHostManager.hasActiveHost(ALICE));
        assertEquals(0, NeuralHostManager.getActiveHostCount());
        assertEquals(0, NeuralHosts.size());
        assertNull(ComputerCraft.serverComputerRegistry.get(computer.getInstanceID()));
    }

    @Test
    void packetHandlingIsOwnerOnlyAndLabelSyncOnlyFromOwner() {
        World world = world(0);
        EntityPlayer alice = player(ALICE, world);
        EntityPlayer bob = player(BOB, world);
        ItemStack stack = neuralStack();
        slot.setStack(stack);
        NeuralHostManager.setPlayerSourceForTest(() -> Arrays.asList(alice, bob));
        NeuralHostManager.scan(Collections.singletonList(alice));
        NeuralComputer computer = NeuralHostManager.getActiveComputer(ALICE);
        NeuralHostAdapter adapter = new NeuralHostAdapter();
        PlayerNeuralHost host = NeuralHostManager.getActiveHost(ALICE);
        assertTrue(NeuralHostManager.isAuthorizedOwner(computer, alice));
        assertFalse(NeuralHostManager.isAuthorizedOwner(computer, bob));
        assertSame(host, NeuralHosts.get(computer.getID()));

        ComputerCraftPacket forged = new ComputerCraftPacket();
        forged.m_packetType = ComputerCraftPacket.SetLabel;
        forged.m_dataString = new String[] { "Forged" };
        computer.handlePacket(forged, bob);
        assertNull(computer.getLabel());

        computer.handlePacket(forged, alice);
        assertEquals("Forged", computer.getLabel());
        NeuralHostManager.scan(Collections.singletonList(alice));
        assertEquals("Forged", NeuralNbt.getLabel(stack));
    }

    @Test
    void reusableSessionInstanceIsAdoptedAndForeignInstanceIsNotReused() {
        World world = world(0);
        EntityPlayer alice = player(ALICE, world);
        UUID hostId = UUID.randomUUID();
        ItemStack stack = neuralStack();
        NeuralNbt.setOwner(stack, ALICE);
        NeuralNbt.setHostId(stack, hostId);
        NeuralNbt.setComputerId(stack, 77);
        NeuralComputer manual = new NeuralComputer(world, 77, "reused", 5, hostId, ALICE);
        serverRegistry().add(5, manual);
        NeuralNbt.setSessionId(stack, serverRegistry().getSessionID());
        NeuralNbt.setInstanceId(stack, 5);
        slot.setStack(stack);
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(alice));

        NeuralHostManager.scan(Collections.singletonList(alice));
        assertSame(manual, NeuralHostManager.getActiveComputer(ALICE));
        assertEquals(0, allocationCalls.get());
        assertEquals("reused", NeuralNbt.getLabel(stack));

        NeuralHostManager.resetForTest();
        ComputerCraft.serverComputerRegistry = new ServerComputerRegistry();
        NeuralSlots.setActive(slot);
        NeuralHostManager.setComputerIdAllocatorForTest(ignored -> 88);

        ItemStack foreignBacked = neuralStack();
        NeuralNbt.setOwner(foreignBacked, ALICE);
        NeuralNbt.setHostId(foreignBacked, UUID.randomUUID());
        NeuralNbt.setComputerId(foreignBacked, 88);
        ServerComputer foreign = new ServerComputer(world, 999, "foreign", 9, ComputerFamily.Normal, 51, 19);
        try {
            computerRegistry().add(9, foreign);
        } catch (RuntimeException ignored) {
            // Unit JVM has no CC network channel; the registry insertion completed before state broadcast.
        }
        assertSame(foreign, computerRegistry().get(9));
        NeuralNbt.setSessionId(foreignBacked, computerRegistry().getSessionID());
        NeuralNbt.setInstanceId(foreignBacked, 9);
        slot.setStack(foreignBacked);
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(alice));

        NeuralHostManager.scan(Collections.singletonList(alice));
        NeuralComputer active = NeuralHostManager.getActiveComputer(ALICE);
        assertNotNull(active);
        assertNotEquals(foreign, active);
        assertNotEquals(9, active.getInstanceID());
        assertEquals(88, active.getID());
        assertSame(foreign, computerRegistry().get(9));
    }

    private static ServerComputerRegistry serverRegistry() {
        return ComputerCraft.serverComputerRegistry;
    }

    private static ServerComputerRegistry computerRegistry() {
        return ComputerCraft.serverComputerRegistry;
    }

    private static ItemStack neuralStack() {
        return new ItemStack(new ItemNeuralInterface());
    }

    private static EntityPlayer player(UUID uuid, World world) {
        EntityPlayer player = mock(EntityPlayer.class);
        when(player.getUniqueID()).thenReturn(uuid);
        when(player.getCommandSenderName()).thenReturn("Alice");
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

        @Override
        public boolean isAvailable() {
            return true;
        }
    }
}
