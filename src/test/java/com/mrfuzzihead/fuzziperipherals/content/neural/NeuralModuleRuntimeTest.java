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
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Env;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.ILuaObject;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.shared.computer.core.ServerComputerRegistry;

class NeuralModuleRuntimeTest {

    private static final UUID ALICE = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
    private static final UUID BOB = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");
    private static final String ALPHA = "fuzziperipherals:test_alpha";
    private static final String BETA = "test:beta";

    private final AtomicInteger nextComputerId = new AtomicInteger(1000);
    private final TestSlot slot = new TestSlot();

    private ServerComputerRegistry previousRegistry;
    private boolean oldCore;
    private boolean oldAdapters;
    private boolean oldNeural;
    private boolean oldDocs;
    private int oldMaxModules;
    private int oldMaxDataBytes;
    private String[] oldAllowlist;
    private String[] oldDenylist;
    private TestModuleDefinition alpha;
    private TestModuleDefinition beta;

    @BeforeEach
    void setUp() {
        oldCore = Config.coreEnabled;
        oldAdapters = Config.adaptersEnabled;
        oldNeural = Config.neuralEnabled;
        oldDocs = Config.docsEnabled;
        oldMaxModules = Config.neuralMaxModules;
        oldMaxDataBytes = Config.neuralMaxModuleDataBytes;
        oldAllowlist = Config.neuralModuleAllowlist;
        oldDenylist = Config.neuralModuleDenylist;
        Config.coreEnabled = true;
        Config.adaptersEnabled = true;
        Config.neuralEnabled = true;
        Config.docsEnabled = false;
        Config.neuralMaxModules = 5;
        Config.neuralMaxModuleDataBytes = 4096;
        Config.neuralModuleAllowlist = new String[0];
        Config.neuralModuleDenylist = new String[0];

        previousRegistry = ComputerCraft.serverComputerRegistry;
        ComputerCraft.serverComputerRegistry = new ServerComputerRegistry();
        AdapterRegistry.clear();
        AdapterRegistry.register(new TestModuleAdapter());
        NeuralModuleRegistry.reset();
        alpha = new TestModuleDefinition(ALPHA);
        beta = new TestModuleDefinition(BETA);
        NeuralModuleRegistry.register(alpha);
        NeuralModuleRegistry.register(beta);

        NeuralHostManager.resetForTest();
        NeuralSlots.setActive(slot);
        NeuralHostManager.setComputerIdAllocatorForTest(world -> nextComputerId.getAndIncrement());
    }

    @AfterEach
    void tearDown() {
        NeuralHostManager.resetForTest();
        NeuralModuleRegistry.reset();
        AdapterRegistry.clear();
        ComputerCraft.serverComputerRegistry = previousRegistry;
        NeuralSlots.resetForTest();
        BaublesNeuralCompat.resetForTest();
        slot.setStack(null);
        Config.coreEnabled = oldCore;
        Config.adaptersEnabled = oldAdapters;
        Config.neuralEnabled = oldNeural;
        Config.docsEnabled = oldDocs;
        Config.neuralMaxModules = oldMaxModules;
        Config.neuralMaxModuleDataBytes = oldMaxDataBytes;
        Config.neuralModuleAllowlist = oldAllowlist;
        Config.neuralModuleDenylist = oldDenylist;
    }

    @Test
    void activatesListsAndInvokesTypedModuleObject() throws Exception {
        World world = world(0);
        EntityPlayer alice = player(ALICE, world);
        ItemStack stack = neuralStack();
        slot.setStack(stack);
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(alice));
        NBTTagCompound initial = new NBTTagCompound();
        initial.setString("value", "initial");
        assertTrue(NeuralModuleStorage.install(stack, ALPHA, null, initial));

        NeuralHostManager.scan(Collections.singletonList(alice));

        PlayerNeuralHost host = NeuralHostManager.getActiveHost(ALICE);
        assertEquals(Collections.singletonList(ALPHA), host.listModules());
        assertTrue(host.hasModule(ALPHA));
        assertFalse(host.hasModule(BETA));
        assertFalse(host.hasModule("FUZZIPERIPHERALS:TEST_ALPHA"));
        assertFalse(host.hasModule(null));

        IComputerAccess computer = computer(1000);
        ILuaObject module = host.getModule(ALPHA, computer);
        assertNotNull(module);
        List<String> methods = Arrays.asList(module.getMethodNames());
        assertTrue(methods.contains("ping"));
        assertTrue(methods.contains("writeData"));
        assertTrue(methods.contains("readData"));
        assertTrue(methods.contains("getComputerId"));
        assertSame(module, host.getModule(ALPHA, computer), "same activation returns the same handle");
        assertNull(host.getModule(BETA, computer));
        assertNull(host.getModule("test:missing", computer));
        assertNull(host.getModule("invalid id", computer));

        assertEquals(1, alpha.createCount);
        assertEquals(1, alpha.targets.size());
        TestModuleTarget target = alpha.targets.get(0);
        assertEquals(1, target.activationCount);
        NeuralModuleContext context = target.context;
        assertTrue(context.isActive());
        assertSame(host, context.getHost());
        assertEquals(ALPHA, context.getModuleId());
        assertEquals(ALICE.toString(), context.getOwnerId());
        assertEquals("Alice", context.getOwner());
        assertSame(world, context.getWorld());
        assertSame(NeuralHostManager.getActiveComputer(ALICE), context.getComputer());
        assertEquals(Config.neuralMaxModuleDataBytes, context.getMaxDataBytes());

        assertEquals("pong:" + ALPHA, call(module, "ping"));
        assertEquals(1000, ((Number) call(module, "getComputerId")).intValue());
        assertEquals("initial", call(module, "readData"));

        NBTTagCompound copy = context.getData();
        copy.setString("value", "mutated-copy");
        assertEquals(
            "initial",
            context.getData()
                .getString("value"));

        clearInvocations(alice.inventory);
        assertEquals(Boolean.TRUE, call(module, "writeData", "updated"));
        assertEquals(
            "updated",
            NeuralModuleStorage.getData(stack, ALPHA)
                .getString("value"));
        assertEquals("updated", call(module, "readData"));
        verify(alice.inventory).markDirty();

        assertEquals(1, target.pingCalls);
        assertEquals(1, target.writeCalls);
    }

    @Test
    void deterministicSlotOrderAndFixedMethodListWithoutRecreateOrRewrite() throws Exception {
        World world = world(0);
        EntityPlayer alice = player(ALICE, world);
        ItemStack stack = neuralStack();
        slot.setStack(stack);
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(alice));
        assertTrue(NeuralModuleStorage.install(stack, ALPHA, null, null));
        assertTrue(NeuralModuleStorage.install(stack, BETA, null, null));
        NeuralHostManager.scan(Collections.singletonList(alice));

        PlayerNeuralHost host = NeuralHostManager.getActiveHost(ALICE);
        assertEquals(Arrays.asList(ALPHA, BETA), host.listModules());
        IComputerAccess computer = computer(1000);
        ILuaObject alphaHandle = host.getModule(ALPHA, computer);
        ILuaObject betaHandle = host.getModule(BETA, computer);
        String[] methodsBefore = alphaHandle.getMethodNames();
        String nbtBefore = stack.getTagCompound()
            .toString();
        TestModuleTarget alphaTarget = alpha.targets.get(0);
        TestModuleTarget betaTarget = beta.targets.get(0);
        clearInvocations(alice.inventory);

        NeuralHostManager.scan(Collections.singletonList(alice));

        assertSame(host, NeuralHostManager.getActiveHost(ALICE));
        assertSame(alphaHandle, host.getModule(ALPHA, computer));
        assertSame(betaHandle, host.getModule(BETA, computer));
        assertEquals(1, alpha.createCount);
        assertEquals(1, beta.createCount);
        assertEquals(1, alphaTarget.activationCount);
        assertEquals(1, betaTarget.activationCount);
        assertArrayEquals(methodsBefore, alphaHandle.getMethodNames());
        assertEquals(
            nbtBefore,
            stack.getTagCompound()
                .toString());
        verify(alice.inventory, never()).markDirty();
    }

    @Test
    void configGatingAllowlistDenylistAndUnsupportedDefinition() {
        World world = world(0);
        EntityPlayer alice = player(ALICE, world);
        ItemStack stack = neuralStack();
        slot.setStack(stack);
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(alice));
        assertTrue(NeuralModuleStorage.install(stack, ALPHA, null, null));
        assertTrue(NeuralModuleStorage.install(stack, BETA, null, null));

        Config.neuralModuleAllowlist = new String[] { BETA };
        NeuralHostManager.scan(Collections.singletonList(alice));
        PlayerNeuralHost host = NeuralHostManager.getActiveHost(ALICE);
        assertEquals(Collections.singletonList(BETA), host.listModules());
        assertFalse(host.hasModule(ALPHA));
        assertNull(host.getModule(ALPHA, computer(1000)));
        assertEquals(0, alpha.createCount);
        assertEquals(1, beta.createCount);
        ILuaObject betaHandle = host.getModule(BETA, computer(1000));
        assertNotNull(betaHandle);
        beta.targets.get(0).handleSeen = betaHandle;

        Config.neuralModuleAllowlist = new String[0];
        Config.neuralModuleDenylist = new String[] { BETA };
        NeuralHostManager.scan(Collections.singletonList(alice));
        assertEquals(Collections.singletonList(ALPHA), host.listModules());
        TestModuleTarget betaTarget = beta.targets.get(0);
        assertEquals(1, betaTarget.invalidationCount);
        assertEquals(NeuralModuleInvalidationReason.DISABLED, betaTarget.lastReason);
        ILuaObject staleBeta = betaTarget.handleSeen;
        assertNotNull(staleBeta);
        assertThrowsLua(staleBeta, "ping");
        assertEquals(0, betaTarget.pingCalls);

        alpha.supported = false;
        Config.neuralModuleDenylist = new String[0];
        NeuralHostManager.scan(Collections.singletonList(alice));
        TestModuleTarget alphaTarget = alpha.targets.get(0);
        assertEquals(1, alphaTarget.invalidationCount);
        assertEquals(NeuralModuleInvalidationReason.UNSUPPORTED, alphaTarget.lastReason);
        assertEquals(Collections.singletonList(BETA), host.listModules());
        assertFalse(host.hasModule(ALPHA));
        assertEquals(2, beta.createCount);
    }

    @Test
    void dataWriteBoundsPersistenceAcrossUnwearAndReinstallFreshHandles() throws Exception {
        World world = world(0);
        EntityPlayer alice = player(ALICE, world);
        ItemStack stack = neuralStack();
        slot.setStack(stack);
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(alice));
        assertTrue(NeuralModuleStorage.install(stack, ALPHA, null, null));
        assertTrue(NeuralModuleStorage.install(stack, BETA, null, null));
        NeuralHostManager.scan(Collections.singletonList(alice));

        PlayerNeuralHost host = NeuralHostManager.getActiveHost(ALICE);
        IComputerAccess computer = computer(1000);
        ILuaObject oldAlphaHandle = host.getModule(ALPHA, computer);
        ILuaObject betaHandle = host.getModule(BETA, computer);
        TestModuleTarget oldAlphaTarget = alpha.targets.get(0);
        TestModuleTarget betaTarget = beta.targets.get(0);
        oldAlphaTarget.handleSeen = oldAlphaHandle;
        betaTarget.handleSeen = betaHandle;

        assertTrue(NeuralModuleStorage.setData(stack, ALPHA, new NBTTagCompound()));
        Config.neuralMaxModuleDataBytes = 256;
        NBTTagCompound oversized = new NBTTagCompound();
        oversized.setString("blob", repeat('x', 500));
        assertFalse(oldAlphaTarget.context.setData(oversized));
        clearInvocations(alice.inventory);
        assertEquals(Boolean.TRUE, call(oldAlphaHandle, "writeData", "persisted"));
        verify(alice.inventory).markDirty();

        Config.neuralMaxModuleDataBytes = 4096;
        slot.setStack(null);
        alice.inventory.mainInventory[0] = stack;
        NeuralHostManager.scan(Collections.singletonList(alice));
        assertFalse(NeuralHostManager.hasActiveHost(ALICE));
        assertEquals(1, oldAlphaTarget.invalidationCount);
        assertEquals(NeuralModuleInvalidationReason.UNWORN, oldAlphaTarget.lastReason);
        assertContextCleared(oldAlphaTarget.context);
        assertThrowsLua(oldAlphaHandle, "ping");
        assertEquals(0, oldAlphaTarget.pingCalls);
        assertEquals(
            "persisted",
            NeuralModuleStorage.getData(stack, ALPHA)
                .getString("value"));
        assertEquals(Arrays.asList(ALPHA, BETA), NeuralModuleStorage.listModules(stack));

        slot.setStack(stack);
        alice.inventory.mainInventory[0] = null;
        NeuralHostManager.scan(Collections.singletonList(alice));
        assertTrue(NeuralHostManager.hasActiveHost(ALICE));
        PlayerNeuralHost newHost = NeuralHostManager.getActiveHost(ALICE);
        ILuaObject freshAlphaHandle = newHost.getModule(ALPHA, computer);
        assertNotNull(freshAlphaHandle);
        assertNotEquals(oldAlphaHandle, freshAlphaHandle);
        assertEquals(2, alpha.targets.size());
        assertEquals("persisted", call(freshAlphaHandle, "readData"));
        assertThrowsLua(oldAlphaHandle, "ping");

        assertTrue(NeuralModuleStorage.remove(stack, ALPHA));
        NeuralHostManager.scan(Collections.singletonList(alice));
        TestModuleTarget freshAlphaTarget = alpha.targets.get(1);
        assertEquals(1, freshAlphaTarget.invalidationCount);
        assertEquals(NeuralModuleInvalidationReason.REMOVED, freshAlphaTarget.lastReason);
        assertThrowsLua(freshAlphaHandle, "ping");
        assertEquals(Collections.singletonList(BETA), newHost.listModules());
        assertNull(NeuralModuleStorage.getData(stack, ALPHA));
        ILuaObject freshBetaHandle = newHost.getModule(BETA, computer);
        assertNotNull(freshBetaHandle);
        assertNotEquals(betaHandle, freshBetaHandle);
        assertEquals(1, betaTarget.invalidationCount);
        assertEquals(NeuralModuleInvalidationReason.UNWORN, betaTarget.lastReason);
        assertThrowsLua(betaHandle, "ping");
        assertEquals("pong:" + BETA, call(freshBetaHandle, "ping"));

        assertTrue(NeuralModuleStorage.install(stack, ALPHA, null, null));
        NeuralHostManager.scan(Collections.singletonList(alice));
        ILuaObject reinstalled = newHost.getModule(ALPHA, computer);
        assertNotNull(reinstalled);
        assertNotEquals(freshAlphaHandle, reinstalled);
        assertEquals("pong:" + ALPHA, call(reinstalled, "ping"));
    }

    @Test
    void staleHandlesInvalidateForDuplicateOwnerDisableDimensionStopDeathLogoutAndWorldUnload() throws Exception {
        World world0 = world(0);
        EntityPlayer alice = player(ALICE, world0);
        ItemStack stack = neuralStack();
        slot.setStack(stack);
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(alice));
        assertTrue(NeuralModuleStorage.install(stack, ALPHA, null, new NBTTagCompound()));

        // Duplicate identity.
        NeuralHostManager.scan(Collections.singletonList(alice));
        ILuaObject firstHandle = NeuralHostManager.getActiveHost(ALICE)
            .getModule(ALPHA, computer(1000));
        TestModuleTarget firstTarget = alpha.targets.get(0);
        firstTarget.handleSeen = firstHandle;
        alice.inventory.mainInventory[0] = stack.copy();
        NeuralHostManager.scan(Collections.singletonList(alice));
        assertEquals(NeuralModuleInvalidationReason.DUPLICATE, firstTarget.lastReason);
        assertThrowsLua(firstHandle, "ping");
        assertContextCleared(firstTarget.context);
        alice.inventory.mainInventory[0] = null;
        NeuralHostManager.scan(Collections.singletonList(alice));
        ILuaObject secondHandle = NeuralHostManager.getActiveHost(ALICE)
            .getModule(ALPHA, computer(1000));
        assertNotEquals(firstHandle, secondHandle);

        // Owner change.
        TestModuleTarget secondTarget = alpha.targets.get(1);
        secondTarget.handleSeen = secondHandle;
        NeuralNbt.setOwner(stack, BOB);
        NeuralHostManager.scan(Collections.singletonList(alice));
        assertFalse(NeuralHostManager.hasActiveHost(ALICE));
        assertEquals(NeuralModuleInvalidationReason.OWNER_CHANGE, secondTarget.lastReason);
        assertThrowsLua(secondHandle, "ping");

        // Restore owner and reactivate, then config disable.
        NeuralNbt.setOwner(stack, ALICE);
        NeuralHostManager.scan(Collections.singletonList(alice));
        ILuaObject thirdHandle = NeuralHostManager.getActiveHost(ALICE)
            .getModule(ALPHA, computer(1000));
        TestModuleTarget thirdTarget = alpha.targets.get(2);
        thirdTarget.handleSeen = thirdHandle;
        Config.neuralEnabled = false;
        NeuralHostManager.scan(Collections.singletonList(alice));
        assertEquals(NeuralModuleInvalidationReason.DISABLED, thirdTarget.lastReason);
        assertThrowsLua(thirdHandle, "ping");
        Config.neuralEnabled = true;
        NeuralHostManager.scan(Collections.singletonList(alice));
        ILuaObject fourthHandle = NeuralHostManager.getActiveHost(ALICE)
            .getModule(ALPHA, computer(1000));
        TestModuleTarget fourthTarget = alpha.targets.get(3);
        fourthTarget.handleSeen = fourthHandle;

        // Dimension change replaces host and activates a fresh handle.
        World world1 = world(1);
        alice.worldObj = world1;
        NeuralHostManager.scan(Collections.singletonList(alice));
        assertEquals(NeuralModuleInvalidationReason.DIMENSION_CHANGE, fourthTarget.lastReason);
        assertThrowsLua(fourthHandle, "ping");
        ILuaObject fifthHandle = NeuralHostManager.getActiveHost(ALICE)
            .getModule(ALPHA, computer(1000));
        assertNotEquals(fourthHandle, fifthHandle);
        TestModuleTarget fifthTarget = alpha.targets.get(4);
        fifthTarget.handleSeen = fifthHandle;

        // Death.
        alice.isDead = true;
        NeuralHostManager.scan(Collections.singletonList(alice));
        assertEquals(NeuralModuleInvalidationReason.DEATH, fifthTarget.lastReason);
        assertThrowsLua(fifthHandle, "ping");
        alice.isDead = false;
        NeuralHostManager.scan(Collections.singletonList(alice));
        ILuaObject sixthHandle = NeuralHostManager.getActiveHost(ALICE)
            .getModule(ALPHA, computer(1000));
        TestModuleTarget sixthTarget = alpha.targets.get(5);
        sixthTarget.handleSeen = sixthHandle;

        // Logout.
        NeuralHostManager.setPlayerSourceForTest(Collections::emptyList);
        NeuralHostManager.scan(Collections.emptyList());
        assertEquals(NeuralModuleInvalidationReason.LOGOUT, sixthTarget.lastReason);
        assertThrowsLua(sixthHandle, "ping");

        // World unload.
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(alice));
        NeuralHostManager.scan(Collections.singletonList(alice));
        ILuaObject seventhHandle = NeuralHostManager.getActiveHost(ALICE)
            .getModule(ALPHA, computer(1000));
        TestModuleTarget seventhTarget = alpha.targets.get(6);
        seventhTarget.handleSeen = seventhHandle;
        NeuralHostManager.onWorldUnload(world1);
        assertEquals(NeuralModuleInvalidationReason.WORLD_UNLOAD, seventhTarget.lastReason);
        assertThrowsLua(seventhHandle, "ping");

        // Server stop/reset.
        NeuralHostManager.scan(Collections.singletonList(alice));
        ILuaObject eighthHandle = NeuralHostManager.getActiveHost(ALICE)
            .getModule(ALPHA, computer(1000));
        TestModuleTarget eighthTarget = alpha.targets.get(7);
        eighthTarget.handleSeen = eighthHandle;
        NeuralHostManager.resetForTest();
        assertEquals(NeuralModuleInvalidationReason.SERVER_STOP, eighthTarget.lastReason);
        assertThrowsLua(eighthHandle, "ping");
    }

    @Test
    void activationTargetAndSupportErrorsAreContainedAndDoNotCorruptNbt() {
        World world = world(0);
        EntityPlayer alice = player(ALICE, world);
        ItemStack stack = neuralStack();
        slot.setStack(stack);
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(alice));

        TestModuleDefinition supportThrows = new TestModuleDefinition("test:support_throws") {

            @Override
            public boolean isSupported(NeuralModuleContext context) {
                throw new IllegalStateException("support failed");
            }
        };
        TestModuleDefinition createThrows = new TestModuleDefinition("test:create_throws") {

            @Override
            public Object createTarget(NeuralModuleContext context) {
                createCount++;
                throw new IllegalStateException("create failed");
            }
        };
        TestModuleDefinition activateThrows = new TestModuleDefinition("test:activate_throws") {

            @Override
            public Object createTarget(NeuralModuleContext context) {
                createCount++;
                return new TestModuleTarget(this, context) {

                    @Override
                    public void onActivate(NeuralModuleContext activationContext) {
                        super.onActivate(activationContext);
                        throw new IllegalStateException("activate failed");
                    }
                };
            }
        };
        TestModuleDefinition noAdapter = new TestModuleDefinition("test:no_adapter") {

            @Override
            public Object createTarget(NeuralModuleContext context) {
                createCount++;
                return new Object();
            }
        };
        for (NeuralModuleDefinition definition : Arrays
            .asList(supportThrows, createThrows, activateThrows, noAdapter)) {
            NeuralModuleRegistry.register(definition);
            assertTrue(NeuralModuleStorage.install(stack, definition.getId(), null, null));
        }
        assertTrue(NeuralModuleStorage.install(stack, ALPHA, null, new NBTTagCompound()));

        NeuralHostManager.scan(Collections.singletonList(alice));

        assertTrue(NeuralHostManager.hasActiveHost(ALICE));
        PlayerNeuralHost host = NeuralHostManager.getActiveHost(ALICE);
        assertEquals(Collections.singletonList(ALPHA), host.listModules());
        assertEquals(
            5,
            NeuralModuleStorage.listModules(stack)
                .size());
        assertNotNull(host.getModule(ALPHA, computer(1000)));
        assertEquals(1, alpha.targets.get(0).activationCount);
        assertEquals(1, createThrows.createCount);
        assertEquals(1, activateThrows.createCount);
        assertEquals(1, noAdapter.createCount);
        assertTrue(supportThrows.targets.isEmpty());
        assertTrue(createThrows.targets.isEmpty());
        assertEquals(1, activateThrows.targets.size());
        assertEquals(1, activateThrows.targets.get(0).invalidationCount);
        assertEquals(NeuralModuleInvalidationReason.ERROR, activateThrows.targets.get(0).lastReason);
        assertContextCleared(activateThrows.targets.get(0).context);
    }

    @Test
    void reuseComputerPathAlsoActivatesModules() {
        World world = world(0);
        EntityPlayer alice = player(ALICE, world);
        UUID hostId = UUID.randomUUID();
        ItemStack stack = neuralStack();
        NeuralNbt.setOwner(stack, ALICE);
        NeuralNbt.setHostId(stack, hostId);
        NeuralNbt.setComputerId(stack, 77);
        assertTrue(NeuralModuleStorage.install(stack, ALPHA, null, new NBTTagCompound()));
        NeuralComputer manual = new NeuralComputer(world, 77, "reused", 5, hostId, ALICE);
        ComputerCraft.serverComputerRegistry.add(5, manual);
        NeuralNbt.setSessionId(stack, ComputerCraft.serverComputerRegistry.getSessionID());
        NeuralNbt.setInstanceId(stack, 5);
        slot.setStack(stack);
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(alice));

        NeuralHostManager.scan(Collections.singletonList(alice));

        assertSame(manual, NeuralHostManager.getActiveComputer(ALICE));
        PlayerNeuralHost host = NeuralHostManager.getActiveHost(ALICE);
        assertEquals(Collections.singletonList(ALPHA), host.listModules());
        assertNotNull(host.getModule(ALPHA, computer(77)));
        assertEquals(1, alpha.createCount);
        assertEquals(1, alpha.targets.get(0).activationCount);
    }

    private static Object call(ILuaObject object, String method, Object... args) throws Exception {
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

    private static void assertThrowsLua(ILuaObject object, String method) {
        String[] namesBefore = object.getMethodNames();
        List<String> names = Arrays.asList(namesBefore);
        int index = names.indexOf(method);
        assertThrows(LuaException.class, () -> object.callMethod(mock(ILuaContext.class), index, new Object[0]));
        assertEquals(
            Arrays.asList(namesBefore),
            Arrays.asList(object.getMethodNames()),
            "stale handle keeps fixed method snapshot");
    }

    private static void assertContextCleared(NeuralModuleContext context) {
        assertNotNull(context);
        assertFalse(context.isActive());
        assertNull(context.getHost());
        assertNull(context.getWorld());
        assertNull(context.getComputer());
        assertNull(context.getOwnerId());
        assertNull(context.getOwner());
        assertNull(context.getData());
        assertFalse(context.setData(new NBTTagCompound()));
    }

    private static void assertArrayEquals(String[] expected, String[] actual) {
        assertEquals(Arrays.asList(expected), Arrays.asList(actual));
    }

    private static IComputerAccess computer(int id) {
        IComputerAccess computer = mock(IComputerAccess.class);
        when(computer.getID()).thenReturn(id);
        return computer;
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

    private static String repeat(char c, int count) {
        StringBuilder builder = new StringBuilder(count);
        for (int i = 0; i < count; i++) {
            builder.append(c);
        }
        return builder.toString();
    }

    private static class TestModuleTarget implements NeuralModuleLifecycle {

        final TestModuleDefinition definition;
        final NeuralModuleContext context;
        int activationCount;
        int invalidationCount;
        NeuralModuleInvalidationReason lastReason;
        int pingCalls;
        int writeCalls;
        ILuaObject handleSeen;

        TestModuleTarget(TestModuleDefinition definition, NeuralModuleContext context) {
            this.definition = definition;
            this.context = context;
            definition.targets.add(this);
        }

        @Override
        public void onActivate(NeuralModuleContext activationContext) {
            activationCount++;
        }

        @Override
        public void onInvalidate(NeuralModuleContext invalidationContext, NeuralModuleInvalidationReason reason) {
            invalidationCount++;
            lastReason = reason;
        }
    }

    private static class TestModuleDefinition implements NeuralModuleDefinition {

        final String id;
        boolean supported = true;
        int createCount;
        final List<TestModuleTarget> targets = new ArrayList<>();

        TestModuleDefinition(String id) {
            this.id = id;
        }

        @Override
        public String getId() {
            return id;
        }

        @Override
        public boolean isSupported(NeuralModuleContext context) {
            return supported && context != null && context.isActive();
        }

        @Override
        public Object createTarget(NeuralModuleContext context) {
            createCount++;
            return new TestModuleTarget(this, context);
        }
    }

    public static final class TestModuleAdapter implements IPeripheralAdapter {

        @Override
        public String getSourceId() {
            return "fuzziperipherals_test_neural_module";
        }

        @Override
        public Class<?> getTargetClass() {
            return TestModuleTarget.class;
        }

        @ScriptCallable(name = "ping", description = "Ping the test module.", returnTypes = { ReturnType.STRING })
        public String ping(TestModuleTarget target) {
            target.pingCalls++;
            return "pong:" + target.context.getModuleId();
        }

        @ScriptCallable(
            name = "getComputerId",
            description = "Get the calling computer id.",
            returnTypes = { ReturnType.NUMBER })
        public int getComputerId(TestModuleTarget target, @Env("computer") IComputerAccess computer) {
            return computer == null ? -1 : computer.getID();
        }

        @ScriptCallable(name = "readData", description = "Read module data.", returnTypes = { ReturnType.STRING })
        public String readData(TestModuleTarget target) {
            NBTTagCompound data = target.context.getData();
            return data == null ? null : data.getString("value");
        }

        @ScriptCallable(name = "writeData", description = "Write module data.", returnTypes = { ReturnType.BOOLEAN })
        public boolean writeData(TestModuleTarget target,
            @Arg(name = "value", description = "Data value.") String value) {
            target.writeCalls++;
            NBTTagCompound data = new NBTTagCompound();
            data.setString("value", value);
            return target.context.setData(data);
        }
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
