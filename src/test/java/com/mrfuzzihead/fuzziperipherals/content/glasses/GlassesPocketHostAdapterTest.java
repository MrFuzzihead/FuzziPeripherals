package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.World;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.glasses.ComputerBinding;
import com.mrfuzzihead.fuzziperipherals.api.glasses.DisplayHost;
import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesHostRegistry;
import com.mrfuzzihead.fuzziperipherals.api.glasses.PocketGlassesHost;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;
import com.mrfuzzihead.fuzziperipherals.core.adapter.ComposedAdapter;
import com.mrfuzzihead.fuzziperipherals.core.adapter.LuaMethod;

import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.ILuaTask;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.MethodResult;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IPeripheral;

/** W5b adapter contract, exposure, dispatch and host-side edge cases for Pocket Computer glasses binding. */
class GlassesPocketHostAdapterTest {

    private static final String POCKET_SOURCE = "fuzziperipherals_glasses_pocket_host";
    private static final String HOST_SOURCE = "fuzziperipherals_glasses_host";
    private static final Field SERVER_FIELD = mcServerField();

    private Object originalServer;

    @BeforeEach
    void setUp() throws Exception {
        originalServer = SERVER_FIELD.get(null);
        AdapterRegistry.clear();
        AdapterRegistry.register(new GlassesHostAdapter());
        AdapterRegistry.register(new GlassesPocketHostAdapter());
        GlassesWearers.reset();
        GlassesSlots.setActive(null);
        GlassesHostRegistry.clear();
        ComputerGlassesHosts.clear();
        GlassesResolutionCache.clearAll();
        GlassesServerEvents.reset();
        GlassesCaptureEvents.resetForTest();
    }

    @AfterEach
    void tearDown() throws Exception {
        SERVER_FIELD.set(null, originalServer);
        AdapterRegistry.clear();
        GlassesWearers.reset();
        GlassesSlots.setActive(null);
        GlassesHostRegistry.clear();
        ComputerGlassesHosts.clear();
        GlassesResolutionCache.clearAll();
        GlassesServerEvents.reset();
        GlassesCaptureEvents.resetForTest();
    }

    @Test
    void adapterMetadataMatchesTheExactPocketBindingContract() throws Exception {
        GlassesPocketHostAdapter adapter = new GlassesPocketHostAdapter();
        assertEquals(PocketGlassesHost.class, adapter.getTargetClass());
        assertEquals(POCKET_SOURCE, adapter.getSourceId());

        Asynchronous asynchronous = GlassesPocketHostAdapter.class.getAnnotation(Asynchronous.class);
        assertNotNull(asynchronous);
        assertTrue(asynchronous.value());
        assertEquals(
            "glasses_pocket",
            GlassesPocketHostAdapter.class.getAnnotation(PeripheralTypeId.class)
                .value());
        assertArrayEquals(
            new String[] { "fuzziperipherals-glasses" },
            GlassesPocketHostAdapter.class.getAnnotation(FeatureGroup.class)
                .value());

        Method bind = GlassesPocketHostAdapter.class.getMethod("bind", PocketGlassesHost.class);
        assertEquals(String.class, bind.getReturnType());
        ScriptCallable bindCallable = bind.getAnnotation(ScriptCallable.class);
        assertNotNull(bindCallable);
        assertEquals("bind", bindCallable.name());
        assertEquals(
            "Bind the holder's worn or carried glasses to this Pocket Computer and return the terminal GUID.",
            bindCallable.description());
        assertArrayEquals(new ReturnType[] { ReturnType.STRING }, bindCallable.returnTypes());

        Method unbind = GlassesPocketHostAdapter.class.getMethod("unbind", PocketGlassesHost.class);
        assertEquals(boolean.class, unbind.getReturnType());
        ScriptCallable unbindCallable = unbind.getAnnotation(ScriptCallable.class);
        assertNotNull(unbindCallable);
        assertEquals("unbind", unbindCallable.name());
        assertEquals(
            "Clear this Pocket Computer binding from the holder's glasses while preserving the terminal.",
            unbindCallable.description());
        assertArrayEquals(new ReturnType[] { ReturnType.BOOLEAN }, unbindCallable.returnTypes());

        Method isBound = GlassesPocketHostAdapter.class.getMethod("isBound", PocketGlassesHost.class);
        assertEquals(boolean.class, isBound.getReturnType());
        ScriptCallable isBoundCallable = isBound.getAnnotation(ScriptCallable.class);
        assertNotNull(isBoundCallable);
        assertEquals("isBound", isBoundCallable.name());
        assertEquals(
            "Whether the Pocket Computer holder has glasses bound to this computer.",
            isBoundCallable.description());
        assertArrayEquals(new ReturnType[] { ReturnType.BOOLEAN }, isBoundCallable.returnTypes());
    }

    @Test
    void composedPocketAdapterExposesExactLuaMetadataAndAsyncFlags() {
        ComposedAdapter composed = adapterFor(PocketComputerGlassesHost.class, POCKET_SOURCE);
        assertNotNull(composed);
        assertEquals("glasses_pocket", composed.getType());
        assertArrayEquals(
            new String[] { "bind", "isBound", "unbind" },
            composed.getMethods()
                .getNames());
        assertEquals(
            3,
            composed.getDocs()
                .size());
        assertEquals(
            "bind",
            composed.getDocs()
                .get(0)
                .getName());
        assertEquals(
            "isBound",
            composed.getDocs()
                .get(1)
                .getName());
        assertEquals(
            "unbind",
            composed.getDocs()
                .get(2)
                .getName());

        LuaMethod bind = method(composed, "bind");
        LuaMethod isBound = method(composed, "isBound");
        LuaMethod unbind = method(composed, "unbind");

        assertTrue(bind.isAsynchronous());
        assertTrue(isBound.isAsynchronous());
        assertTrue(unbind.isAsynchronous());
        assertEquals(Collections.singletonList("string"), bind.getReturnTypes());
        assertEquals(Collections.singletonList("boolean"), isBound.getReturnTypes());
        assertEquals(Collections.singletonList("boolean"), unbind.getReturnTypes());
        assertEquals(
            POCKET_SOURCE,
            bind.getDoc()
                .getSource());
        assertEquals(
            "fuzziperipherals-glasses",
            bind.getDoc()
                .getFeatureGroup());
        assertTrue(
            bind.getArgs()
                .isEmpty());
        assertTrue(
            isBound.getArgs()
                .isEmpty());
        assertTrue(
            unbind.getArgs()
                .isEmpty());
    }

    @Test
    void fixedComputerAndDebugHostsNeverExposePocketBindingMethods() {
        ComputerGlassesHost fixed = new ComputerGlassesHost(41);
        TileGlassesDebugHost debug = new TileGlassesDebugHost();
        try {
            assertTrue(DisplayHost.class.isAssignableFrom(ComputerGlassesHost.class));
            assertFalse(PocketGlassesHost.class.isAssignableFrom(ComputerGlassesHost.class));
            assertFalse(PocketGlassesHost.class.isAssignableFrom(TileGlassesDebugHost.class));

            IPeripheral fixedPeripheral = AdapterRegistry.peripheralFor(fixed, 2);
            IPeripheral debugPeripheral = AdapterRegistry.peripheralFor(debug, 3);
            assertNotNull(fixedPeripheral);
            assertNotNull(debugPeripheral);

            for (IPeripheral peripheral : Arrays.asList(fixedPeripheral, debugPeripheral)) {
                List<String> methods = Arrays.asList(peripheral.getMethodNames());
                assertTrue(methods.contains("getGuid"));
                assertTrue(methods.contains("addMessage"));
                assertFalse(methods.contains("bind"));
                assertFalse(methods.contains("unbind"));
                assertFalse(methods.contains("isBound"));
            }
            assertFalse(
                AdapterRegistry.getAdapterSource(fixed)
                    .contains(POCKET_SOURCE));
            assertFalse(
                AdapterRegistry.getAdapterSource(debug)
                    .contains(POCKET_SOURCE));
            assertEquals(HOST_SOURCE, AdapterRegistry.getAdapterSource(fixed));
        } finally {
            debug.invalidate();
        }
    }

    @Test
    void pocketHostCombinesW5aAndPocketMethodsInStableSortedOrder() {
        boolean originalDocs = Config.docsEnabled;
        PocketComputerGlassesHost pocket = new PocketComputerGlassesHost(41);
        try {
            assertTrue(DisplayHost.class.isAssignableFrom(PocketComputerGlassesHost.class));
            assertTrue(PocketGlassesHost.class.isAssignableFrom(PocketComputerGlassesHost.class));

            Config.docsEnabled = true;
            IPeripheral withDocs = AdapterRegistry.peripheralFor(pocket, 2);
            assertNotNull(withDocs);
            assertTrue(
                Arrays.asList(withDocs.getMethodNames())
                    .contains("bind"));
            assertTrue(
                Arrays.asList(withDocs.getMethodNames())
                    .contains("unbind"));
            assertTrue(
                Arrays.asList(withDocs.getMethodNames())
                    .contains("isBound"));

            List<String> expected = new ArrayList<>(
                Arrays.asList(
                    "sync",
                    "getGuid",
                    "getUsers",
                    "getSurface",
                    "getGlobalSurface",
                    "getPrivateSurface",
                    "getSurfaceByName",
                    "getResolution",
                    "waitForResolution",
                    "addText",
                    "clear",
                    "getCaptureControl",
                    "addMessage",
                    "getMessages",
                    "clearMessages",
                    "setHudBackground",
                    "setHudVisible",
                    "addButton",
                    "addTextField",
                    "getWidgetFocus",
                    "setWidgetFocus",
                    "clearWidgetFocus",
                    "bind",
                    "unbind",
                    "isBound"));
            Collections.sort(expected);
            expected.add("getAdvancedMethodsData");

            assertEquals(expected, Arrays.asList(withDocs.getMethodNames()));
            assertArrayEquals(
                expected.toArray(new String[0]),
                withDocs.getMethodNames(),
                "the method table must be sorted before the documentation method");
            assertTrue(
                withDocs.getAdditionalTypes()
                    .contains("glasses_pocket"));

            Config.docsEnabled = false;
            expected.remove("getAdvancedMethodsData");
            IPeripheral withoutDocs = AdapterRegistry.peripheralFor(pocket, 2);
            assertEquals(expected, Arrays.asList(withoutDocs.getMethodNames()));
            String source = AdapterRegistry.getAdapterSource(pocket);
            assertNotNull(source);
            assertTrue(source.contains(HOST_SOURCE));
            assertTrue(source.contains(POCKET_SOURCE));
        } finally {
            Config.docsEnabled = originalDocs;
        }
    }

    @Test
    void adapterPeripheralDispatchesBindingCallsAndConvertsLuaResultShapes() throws Exception {
        EntityPlayerMP holder = holder("Alice", 7, 4242L, true);
        GlassesWearers.setSource(() -> Collections.singletonList(holder));
        PocketComputerGlassesHost host = new PocketComputerGlassesHost(7);
        IPeripheral peripheral = AdapterRegistry.peripheralFor(host, 2);
        IComputerAccess computer = computer(7);
        ILuaContext context = immediateContext();

        assertFalse(host.isBound());
        assertEquals(Boolean.FALSE, unwrap(call(peripheral, computer, context, "isBound")));
        assertEquals("39U", unwrap(call(peripheral, computer, context, "bind")));
        // 4242 in base 36 is 39u, formatted in uppercase by TerminalId.format.
        assertEquals("39U", TerminalId.format(4242L));
        assertEquals(Boolean.TRUE, unwrap(call(peripheral, computer, context, "isBound")));
        assertEquals(7, ComputerBinding.getComputerId(glassesOf(holder)));

        assertEquals(Boolean.TRUE, unwrap(call(peripheral, computer, context, "unbind")));
        assertEquals(Boolean.FALSE, unwrap(call(peripheral, computer, context, "isBound")));
        assertEquals(0, ComputerBinding.getComputerId(glassesOf(holder)));
        assertEquals(4242L, TerminalId.get(glassesOf(holder)));

        GlassesPocketHostAdapter adapter = new GlassesPocketHostAdapter();
        assertEquals("39U", adapter.bind(host));
        assertEquals(true, adapter.isBound(host));
        assertEquals(true, adapter.unbind(host));
        assertEquals(false, adapter.isBound(host));
    }

    @Test
    void adapterQueuesBindUnbindAndIsBoundOnTheMainThread() throws Exception {
        EntityPlayerMP holder = holder("Alice", 7, 4242L, true);
        GlassesWearers.setSource(() -> Collections.singletonList(holder));
        PocketComputerGlassesHost host = new PocketComputerGlassesHost(7);
        IPeripheral peripheral = AdapterRegistry.peripheralFor(host, 2);
        IComputerAccess computer = computer(7);

        List<ILuaTask> tasks = new ArrayList<>();
        ILuaContext context = capturingContext(tasks);

        Object bound = call(peripheral, computer, context, "bind");
        assertInstanceOf(MethodResult.class, bound);
        assertFalse(((MethodResult) bound).isImmediate(), "bind must suspend on the queued main-thread task");
        assertEquals(1, tasks.size());
        assertFalse(host.isBound(), "the task must not have run before the main thread drains it");
        assertEquals(0, ComputerBinding.getComputerId(glassesOf(holder)));

        Object[] bindResult = tasks.get(0)
            .execute();
        assertEquals(1, bindResult.length);
        assertEquals("39U", bindResult[0]);
        assertTrue(host.isBound());

        tasks.clear();
        Object isBound = call(peripheral, computer, context, "isBound");
        assertInstanceOf(MethodResult.class, isBound);
        assertFalse(((MethodResult) isBound).isImmediate());
        assertEquals(1, tasks.size());
        Object[] isBoundResult = tasks.get(0)
            .execute();
        assertEquals(1, isBoundResult.length);
        assertEquals(Boolean.TRUE, isBoundResult[0]);

        tasks.clear();
        Object unbound = call(peripheral, computer, context, "unbind");
        assertInstanceOf(MethodResult.class, unbound);
        assertFalse(((MethodResult) unbound).isImmediate());
        assertEquals(1, tasks.size());
        Object[] unbindResult = tasks.get(0)
            .execute();
        assertEquals(1, unbindResult.length);
        assertEquals(Boolean.TRUE, unbindResult[0]);
        assertFalse(host.isBound());
    }

    @Test
    void nonServerThreadRejectsBindAndUnbindUntilRunOnTheServerThread() throws Exception {
        EntityPlayerMP holder = holder("Alice", 7, 4242L, true);
        GlassesWearers.setSource(() -> Collections.singletonList(holder));
        PocketComputerGlassesHost host = new PocketComputerGlassesHost(7);
        SERVER_FIELD.set(null, mock(MinecraftServer.class));

        Throwable bindFailure = runOnThread("ComputerCraft worker", () -> host.bind());
        assertNotNull(bindFailure);
        assertInstanceOf(LuaException.class, bindFailure);
        assertEquals("glasses.bind() must run on the server thread", bindFailure.getMessage());
        assertFalse(host.isBound());

        Throwable unbindFailure = runOnThread("ComputerCraft worker", () -> host.unbind());
        assertNotNull(unbindFailure);
        assertInstanceOf(LuaException.class, unbindFailure);
        assertEquals("glasses.unbind() must run on the server thread", unbindFailure.getMessage());
        assertEquals(0, ComputerBinding.getComputerId(glassesOf(holder)));

        final long[] boundTerminal = new long[1];
        Throwable serverFailure = runOnThread("Server thread", () -> { boundTerminal[0] = host.bind(); });
        assertNull(serverFailure);
        assertEquals(4242L, boundTerminal[0]);
        assertTrue(host.isBound());

        Throwable adapterWorkerFailure = runOnThread("ComputerCraft worker", () -> {
            IPeripheral peripheral = AdapterRegistry.peripheralFor(host, 2);
            call(peripheral, computer(7), immediateContext(), "unbind");
        });
        assertNotNull(adapterWorkerFailure);
        assertInstanceOf(LuaException.class, adapterWorkerFailure);
        assertEquals("glasses.unbind() must run on the server thread", adapterWorkerFailure.getMessage());
    }

    @Test
    void deactivatedHostRejectsBindingCallsWithUnavailableError() throws Exception {
        EntityPlayerMP holder = holder("Alice", 7, 4242L, true);
        GlassesWearers.setSource(() -> Collections.singletonList(holder));
        PocketComputerGlassesHost host = new PocketComputerGlassesHost(7);
        host.deactivateNow();

        LuaException bind = assertThrows(LuaException.class, host::bind);
        assertEquals("The glasses API is not available on this computer", bind.getMessage());
        LuaException unbind = assertThrows(LuaException.class, host::unbind);
        assertEquals("The glasses API is not available on this computer", unbind.getMessage());

        IPeripheral peripheral = AdapterRegistry.peripheralFor(host, 2);
        LuaException adapterBind = assertThrows(
            LuaException.class,
            () -> unwrap(call(peripheral, computer(7), immediateContext(), "bind")));
        assertEquals("The glasses API is not available on this computer", adapterBind.getMessage());
        LuaException adapterUnbind = assertThrows(
            LuaException.class,
            () -> unwrap(call(peripheral, computer(7), immediateContext(), "unbind")));
        assertEquals("The glasses API is not available on this computer", adapterUnbind.getMessage());
    }

    @Test
    void noHolderAmbiguousHolderAndGlasseslessHolderReportSpecificErrors() throws Exception {
        GlassesWearers.setSource(Collections::emptyList);
        PocketComputerGlassesHost missing = new PocketComputerGlassesHost(7);
        LuaException missingBind = assertThrows(LuaException.class, missing::bind);
        assertEquals("Pocket Computer 7 is not held by an online player", missingBind.getMessage());
        LuaException missingUnbind = assertThrows(LuaException.class, missing::unbind);
        assertEquals("Pocket Computer 7 is not held by an online player", missingUnbind.getMessage());
        assertFalse(missing.isBound());

        EntityPlayerMP glasseslessHolder = holder("Bob", 8, 0L, false);
        GlassesWearers.setSource(() -> Collections.singletonList(glasseslessHolder));
        PocketComputerGlassesHost glassesless = new PocketComputerGlassesHost(8);
        LuaException noGlasses = assertThrows(LuaException.class, glassesless::bind);
        assertEquals("The Pocket Computer holder has no glasses to bind", noGlasses.getMessage());
        assertFalse(glassesless.unbind());
        assertFalse(glassesless.isBound());

        EntityPlayerMP alice = holder("Alice", 9, 501L, true);
        EntityPlayerMP copy = holder("Copy", 9, 502L, true);
        GlassesWearers.setSource(() -> Arrays.asList(alice, copy));
        PocketComputerGlassesHost ambiguous = new PocketComputerGlassesHost(9);
        LuaException ambiguousBind = assertThrows(LuaException.class, ambiguous::bind);
        assertEquals(
            "Pocket Computer 9 is held in more than one place; remove the copies before binding",
            ambiguousBind.getMessage());
        LuaException ambiguousUnbind = assertThrows(LuaException.class, ambiguous::unbind);
        assertEquals(
            "Pocket Computer 9 is held in more than one place; remove the copies before unbinding",
            ambiguousUnbind.getMessage());
        assertFalse(ambiguous.isBound());

        PocketComputerGlassesHost invalidId = new PocketComputerGlassesHost(0);
        LuaException invalidBind = assertThrows(LuaException.class, invalidId::bind);
        assertEquals("Pocket Computer 0 is not held by an online player", invalidBind.getMessage());
    }

    @Test
    void registryPeripheralLookupHandlesMissingTargetsAndKeepsHostPeripheralsIndependent() {
        assertNull(AdapterRegistry.peripheralFor(null, 2));
        assertNull(AdapterRegistry.peripheralFor(new Object(), 2));

        EntityPlayerMP holder = holder("Alice", 7, 4242L, true);
        GlassesWearers.setSource(() -> Collections.singletonList(holder));
        PocketComputerGlassesHost pocket = new PocketComputerGlassesHost(7);
        ComputerGlassesHost fixed = new ComputerGlassesHost(8);
        IPeripheral pocketPeripheral = AdapterRegistry.peripheralFor(pocket, 2);
        IPeripheral fixedPeripheral = AdapterRegistry.peripheralFor(fixed, 2);
        assertNotNull(pocketPeripheral);
        assertNotNull(fixedPeripheral);
        assertTrue(
            Arrays.asList(pocketPeripheral.getMethodNames())
                .contains("bind"));
        assertFalse(
            Arrays.asList(fixedPeripheral.getMethodNames())
                .contains("bind"));
        assertTrue(pocketPeripheral.equals(AdapterRegistry.peripheralFor(pocket, 2)));
        assertFalse(pocketPeripheral.equals(fixedPeripheral));
    }

    private static ComposedAdapter adapterFor(Class<?> targetClass, String sourceId) {
        for (ComposedAdapter adapter : AdapterRegistry.adaptersFor(targetClass)) {
            if (sourceId.equals(adapter.getSourceId())) {
                return adapter;
            }
        }
        return null;
    }

    private static LuaMethod method(ComposedAdapter adapter, String name) {
        int index = adapter.getMethods()
            .indexOf(name);
        assertTrue(index >= 0, "missing composed method " + name);
        return adapter.getMethods()
            .get(index);
    }

    private static Object call(IPeripheral peripheral, IComputerAccess computer, ILuaContext context, String method,
        Object... args) throws LuaException, InterruptedException {
        int index = Arrays.asList(peripheral.getMethodNames())
            .indexOf(method);
        assertTrue(index >= 0, "missing peripheral method " + method);
        return peripheral.callMethodResult(computer, context, index, args);
    }

    private static Object unwrap(Object result) throws LuaException {
        Object current = result;
        while (current instanceof MethodResult || current instanceof Object[]) {
            if (current instanceof MethodResult) {
                MethodResult methodResult = (MethodResult) current;
                assertTrue(methodResult.isImmediate(), "the test context must complete the task immediately");
                Object[] values = methodResult.getResults();
                if (values == null || values.length == 0) {
                    return null;
                }
                current = values[0];
            } else {
                Object[] values = (Object[]) current;
                if (values.length == 0) {
                    return null;
                }
                current = values[0];
            }
        }
        return current;
    }

    private static ILuaContext immediateContext() {
        ILuaContext context = mock(ILuaContext.class);
        try {
            when(context.executeMainThreadTask(any(ILuaTask.class))).thenAnswer(invocation -> {
                ILuaTask task = invocation.getArgument(0);
                return MethodResult.of(task.execute());
            });
        } catch (LuaException e) {
            throw new AssertionError(e);
        }
        return context;
    }

    private static ILuaContext capturingContext(final List<ILuaTask> tasks) {
        ILuaContext context = mock(ILuaContext.class);
        try {
            when(context.executeMainThreadTask(any(ILuaTask.class))).thenAnswer(invocation -> {
                ILuaTask task = invocation.getArgument(0);
                tasks.add(task);
                return MethodResult.task("task_complete", tasks.size());
            });
        } catch (LuaException e) {
            throw new AssertionError(e);
        }
        return context;
    }

    private static IComputerAccess computer(int computerId) {
        IComputerAccess computer = mock(IComputerAccess.class);
        when(computer.getID()).thenReturn(computerId);
        return computer;
    }

    private static EntityPlayerMP holder(String name, int computerId, long terminalId, boolean worn) {
        EntityPlayerMP player = mock(EntityPlayerMP.class);
        player.inventory = new InventoryPlayer(player);
        player.worldObj = mock(World.class);
        when(player.getUniqueID()).thenReturn(java.util.UUID.randomUUID());
        when(player.getCommandSenderName()).thenReturn(name);
        PocketComputerGlassesHostTest.putPocket(player, computerId, 0);
        if (terminalId > 0L) {
            ItemStack glasses = new ItemStack(new ItemGlasses());
            TerminalId.set(glasses, terminalId);
            if (worn) {
                player.inventory.armorInventory[3] = glasses;
            } else {
                player.inventory.mainInventory[5] = glasses;
            }
        }
        return player;
    }

    private static ItemStack glassesOf(EntityPlayerMP player) {
        ItemStack worn = player.inventory.armorInventory[3];
        if (worn != null) {
            return worn;
        }
        return player.inventory.mainInventory[5];
    }

    private static Throwable runOnThread(String name, ThrowingRunnable action) throws InterruptedException {
        final Throwable[] failure = new Throwable[1];
        Thread thread = new Thread(() -> {
            try {
                action.run();
            } catch (Throwable t) {
                failure[0] = t;
            }
        }, name);
        thread.start();
        thread.join(5000L);
        if (thread.isAlive()) {
            return new AssertionError("thread " + name + " did not finish");
        }
        return failure[0];
    }

    private static Field mcServerField() {
        try {
            Field field = MinecraftServer.class.getDeclaredField("mcServer");
            field.setAccessible(true);
            return field;
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("could not resolve MinecraftServer.mcServer", e);
        }
    }

    private interface ThrowingRunnable {

        void run() throws Exception;
    }
}
