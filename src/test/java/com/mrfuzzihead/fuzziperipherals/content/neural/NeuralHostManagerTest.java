package com.mrfuzzihead.fuzziperipherals.content.neural;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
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
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.ILuaObject;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IComputerAccess;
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
    private int oldMaxModules;
    private int oldMaxDataBytes;
    private String[] oldAllowlist;
    private String[] oldDenylist;

    @BeforeEach
    void setUp() {
        oldCore = Config.coreEnabled;
        oldAdapters = Config.adaptersEnabled;
        oldNeural = Config.neuralEnabled;
        oldAudit = Config.neuralAuditLog;
        oldMaxModules = Config.neuralMaxModules;
        oldMaxDataBytes = Config.neuralMaxModuleDataBytes;
        oldAllowlist = Config.neuralModuleAllowlist;
        oldDenylist = Config.neuralModuleDenylist;
        Config.coreEnabled = true;
        Config.adaptersEnabled = true;
        Config.neuralEnabled = true;
        Config.neuralAuditLog = false;
        Config.neuralMaxModules = 5;
        Config.neuralMaxModuleDataBytes = 4096;
        Config.neuralModuleAllowlist = new String[0];
        Config.neuralModuleDenylist = new String[0];
        AdapterRegistry.clear();
        NeuralModuleRegistry.reset();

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
        Config.neuralMaxModules = oldMaxModules;
        Config.neuralMaxModuleDataBytes = oldMaxDataBytes;
        Config.neuralModuleAllowlist = oldAllowlist;
        Config.neuralModuleDenylist = oldDenylist;
        AdapterRegistry.clear();
        NeuralModuleRegistry.reset();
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
            Boolean.TRUE,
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

    @Test
    void modulesActivateReconcileInvalidateAndKeepDataAcrossUnwear() throws Exception {
        World world = world(0);
        EntityPlayer alice = player(ALICE, world);
        ItemStack stack = neuralStack();
        slot.setStack(stack);
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(alice));
        AdapterRegistry.register(new ManagerModuleAdapter());
        ManagerModuleDefinition alpha = new ManagerModuleDefinition("test:alpha");
        ManagerModuleDefinition beta = new ManagerModuleDefinition("test:beta");
        NeuralModuleRegistry.register(alpha);
        NeuralModuleRegistry.register(beta);
        assertTrue(NeuralModuleStorage.install(stack, "test:alpha", null, managerData("initial")));
        assertTrue(NeuralModuleStorage.install(stack, "test:beta", null, null));

        NeuralHostManager.scan(Collections.singletonList(alice));

        PlayerNeuralHost host = NeuralHostManager.getActiveHost(ALICE);
        assertEquals(Arrays.asList("test:alpha", "test:beta"), host.listModules());
        ILuaObject alphaHandle = host.getModule("test:alpha", computer(1000));
        ILuaObject betaHandle = host.getModule("test:beta", computer(1000));
        assertNotNull(alphaHandle);
        assertNotNull(betaHandle);
        assertEquals(1, alpha.createCount);
        assertEquals(1, beta.createCount);
        assertEquals(1, alpha.targets.get(0).activationCount);
        String nbtBefore = stack.getTagCompound()
            .toString();
        clearInvocations(alice.inventory);

        NeuralHostManager.scan(Collections.singletonList(alice));

        assertSame(alphaHandle, host.getModule("test:alpha", computer(1000)));
        assertEquals(1, alpha.createCount);
        assertEquals(
            nbtBefore,
            stack.getTagCompound()
                .toString());
        verify(alice.inventory, never()).markDirty();
        assertEquals("initial", callModule(alphaHandle, "readData"));

        assertTrue(NeuralModuleStorage.remove(stack, "test:alpha"));
        NeuralHostManager.scan(Collections.singletonList(alice));

        assertEquals(Collections.singletonList("test:beta"), host.listModules());
        assertEquals(1, alpha.targets.get(0).invalidationCount);
        assertEquals(NeuralModuleInvalidationReason.REMOVED, alpha.targets.get(0).lastReason);
        assertThrows(LuaException.class, () -> callModule(alphaHandle, "ping"));
        assertSame(betaHandle, host.getModule("test:beta", computer(1000)));
        assertEquals(0, beta.targets.get(0).invalidationCount);

        slot.setStack(null);
        alice.inventory.mainInventory[0] = stack;
        NeuralHostManager.scan(Collections.singletonList(alice));
        assertEquals(NeuralModuleInvalidationReason.UNWORN, beta.targets.get(0).lastReason);
        assertThrows(LuaException.class, () -> callModule(betaHandle, "ping"));

        slot.setStack(stack);
        alice.inventory.mainInventory[0] = null;
        NeuralHostManager.scan(Collections.singletonList(alice));
        PlayerNeuralHost freshHost = NeuralHostManager.getActiveHost(ALICE);
        assertNotEquals(host, freshHost);
        ILuaObject freshBeta = freshHost.getModule("test:beta", computer(1000));
        assertNotNull(freshBeta);
        assertNotEquals(betaHandle, freshBeta);
        assertEquals(2, beta.createCount);
    }

    @Test
    void moduleDataWritesPersistMarkDirtyAndRespectBounds() throws Exception {
        World world = world(0);
        EntityPlayer alice = player(ALICE, world);
        ItemStack stack = neuralStack();
        slot.setStack(stack);
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(alice));
        AdapterRegistry.register(new ManagerModuleAdapter());
        NeuralModuleDefinition definition = new ManagerModuleDefinition("test:data");
        NeuralModuleRegistry.register(definition);
        assertTrue(NeuralModuleStorage.install(stack, "test:data", null, managerData("initial")));
        NeuralHostManager.scan(Collections.singletonList(alice));
        ILuaObject handle = NeuralHostManager.getActiveHost(ALICE)
            .getModule("test:data", computer(1000));
        assertNotNull(handle);
        clearInvocations(alice.inventory);

        assertEquals(Boolean.TRUE, callModule(handle, "writeData", "updated"));
        assertEquals(
            "updated",
            NeuralModuleStorage.getData(stack, "test:data")
                .getString("value"));
        verify(alice.inventory).markDirty();
        clearInvocations(alice.inventory);

        Config.neuralMaxModuleDataBytes = 256;
        NBTTagCompound oversized = new NBTTagCompound();
        oversized.setString("blob", repeatChar('x', 600));
        assertEquals(Boolean.FALSE, callModule(handle, "writeDataCompound", oversized));
        assertEquals(
            "updated",
            NeuralModuleStorage.getData(stack, "test:data")
                .getString("value"));
        verify(alice.inventory, never()).markDirty();

        clearInvocations(alice.inventory);
        String nbtBefore = stack.getTagCompound()
            .toString();
        NeuralHostManager.scan(Collections.singletonList(alice));
        assertEquals(
            nbtBefore,
            stack.getTagCompound()
                .toString());
        verify(alice.inventory, never()).markDirty();
    }

    @Test
    void moduleInvalidationReasonsCoverDuplicateOwnerDisableAndServerStop() throws Exception {
        World world = world(0);
        EntityPlayer alice = player(ALICE, world);
        ItemStack stack = neuralStack();
        slot.setStack(stack);
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(alice));
        AdapterRegistry.register(new ManagerModuleAdapter());
        ManagerModuleDefinition definition = new ManagerModuleDefinition("test:lifecycle");
        NeuralModuleRegistry.register(definition);
        assertTrue(NeuralModuleStorage.install(stack, "test:lifecycle", null, null));

        NeuralHostManager.scan(Collections.singletonList(alice));
        ILuaObject first = NeuralHostManager.getActiveHost(ALICE)
            .getModule("test:lifecycle", computer(1000));
        assertNotNull(first);
        alice.inventory.mainInventory[0] = stack.copy();
        NeuralHostManager.scan(Collections.singletonList(alice));
        assertEquals(NeuralModuleInvalidationReason.DUPLICATE, definition.targets.get(0).lastReason);
        assertThrows(LuaException.class, () -> callModule(first, "ping"));
        alice.inventory.mainInventory[0] = null;
        NeuralHostManager.scan(Collections.singletonList(alice));

        ILuaObject second = NeuralHostManager.getActiveHost(ALICE)
            .getModule("test:lifecycle", computer(1000));
        NeuralNbt.setOwner(stack, BOB);
        NeuralHostManager.scan(Collections.singletonList(alice));
        assertEquals(NeuralModuleInvalidationReason.OWNER_CHANGE, definition.targets.get(1).lastReason);
        assertThrows(LuaException.class, () -> callModule(second, "ping"));
        NeuralNbt.setOwner(stack, ALICE);
        NeuralHostManager.scan(Collections.singletonList(alice));

        ILuaObject third = NeuralHostManager.getActiveHost(ALICE)
            .getModule("test:lifecycle", computer(1000));
        Config.neuralEnabled = false;
        NeuralHostManager.scan(Collections.singletonList(alice));
        assertEquals(NeuralModuleInvalidationReason.DISABLED, definition.targets.get(2).lastReason);
        assertThrows(LuaException.class, () -> callModule(third, "ping"));
        Config.neuralEnabled = true;
        NeuralHostManager.scan(Collections.singletonList(alice));

        ILuaObject fourth = NeuralHostManager.getActiveHost(ALICE)
            .getModule("test:lifecycle", computer(1000));
        NeuralHostManager.resetForTest();
        assertEquals(NeuralModuleInvalidationReason.SERVER_STOP, definition.targets.get(3).lastReason);
        assertThrows(LuaException.class, () -> callModule(fourth, "ping"));
    }

    private static NBTTagCompound managerData(String value) {
        NBTTagCompound data = new NBTTagCompound();
        data.setString("value", value);
        return data;
    }

    private static IComputerAccess computer(int id) {
        IComputerAccess computer = mock(IComputerAccess.class);
        when(computer.getID()).thenReturn(id);
        return computer;
    }

    private static Object callModule(ILuaObject object, String method, Object... args) throws Exception {
        List<String> names = Arrays.asList(object.getMethodNames());
        int index = names.indexOf(method);
        assertTrue(index >= 0, "missing method " + method);
        Object result = object.callMethodResult(mock(ILuaContext.class), index, args);
        if (result instanceof Object[]) {
            Object[] values = (Object[]) result;
            return values.length == 0 ? null : values[0];
        }
        return result;
    }

    private static String repeatChar(char c, int count) {
        StringBuilder builder = new StringBuilder(count);
        for (int i = 0; i < count; i++) {
            builder.append(c);
        }
        return builder.toString();
    }

    private static final class ManagerModuleDefinition implements NeuralModuleDefinition {

        private final String id;
        private final List<ManagerModuleTarget> targets = new ArrayList<>();
        private int createCount;

        private ManagerModuleDefinition(String id) {
            this.id = id;
        }

        @Override
        public String getId() {
            return id;
        }

        @Override
        public Object createTarget(NeuralModuleContext context) {
            createCount++;
            ManagerModuleTarget target = new ManagerModuleTarget(context);
            targets.add(target);
            return target;
        }
    }

    private static final class ManagerModuleTarget implements NeuralModuleLifecycle {

        private final NeuralModuleContext context;
        private int activationCount;
        private int invalidationCount;
        private NeuralModuleInvalidationReason lastReason;

        private ManagerModuleTarget(NeuralModuleContext context) {
            this.context = context;
        }

        @Override
        public void onActivate(NeuralModuleContext context) {
            activationCount++;
        }

        @Override
        public void onInvalidate(NeuralModuleContext context, NeuralModuleInvalidationReason reason) {
            invalidationCount++;
            lastReason = reason;
        }
    }

    public static final class ManagerModuleAdapter implements IPeripheralAdapter {

        @Override
        public String getSourceId() {
            return "fuzziperipherals_manager_test_module";
        }

        @Override
        public Class<?> getTargetClass() {
            return ManagerModuleTarget.class;
        }

        @ScriptCallable(name = "ping", description = "Ping module.", returnTypes = { ReturnType.STRING })
        public String ping(ManagerModuleTarget target) {
            return "pong:" + target.context.getModuleId();
        }

        @ScriptCallable(name = "readData", description = "Read data.", returnTypes = { ReturnType.STRING })
        public String readData(ManagerModuleTarget target) {
            NBTTagCompound data = target.context.getData();
            return data == null ? null : data.getString("value");
        }

        @ScriptCallable(name = "writeData", description = "Write data.", returnTypes = { ReturnType.BOOLEAN })
        public boolean writeData(ManagerModuleTarget target,
            @Arg(name = "value", description = "Value.") String value) {
            return target.context.setData(managerData(value));
        }

        @ScriptCallable(
            name = "writeDataCompound",
            description = "Write raw data.",
            returnTypes = { ReturnType.BOOLEAN })
        public boolean writeDataCompound(ManagerModuleTarget target,
            @Arg(name = "data", description = "Data.") NBTTagCompound data) {
            return target.context.setData(data);
        }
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
