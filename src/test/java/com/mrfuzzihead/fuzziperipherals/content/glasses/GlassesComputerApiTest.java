package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Collections;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.api.glasses.ComputerBinding;
import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesHostRegistry;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurface;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;

import dan200.computercraft.api.lua.ILuaAPI;
import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.ILuaTask;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.MethodResult;
import dan200.computercraft.api.peripheral.IComputerAccess;

class GlassesComputerApiTest {

    private static final int COMPUTER_ID = 11;
    private static final long TERMINAL_ID = 77L;

    @BeforeEach
    void registerAdapter() {
        AdapterRegistry.clear();
        AdapterRegistry.register(new GlassesHostAdapter());
        GlassesWearers.reset();
        GlassesSlots.setActive(null);
        GlassesHostRegistry.clear();
        ComputerGlassesHosts.clear();
        GlassesResolutionCache.clearAll();
    }

    @AfterEach
    void clearState() {
        AdapterRegistry.clear();
        GlassesWearers.reset();
        GlassesSlots.setActive(null);
        GlassesHostRegistry.clear();
        ComputerGlassesHosts.clear();
        GlassesResolutionCache.clearAll();
        GlassesServerEvents.reset();
    }

    @Test
    void factoryPublishesTheGlassesGlobalAndCreatesOneApiPerComputer() {
        GlassesComputerApiFactory factory = new GlassesComputerApiFactory();
        assertArrayEquals(new String[] { "glasses" }, factory.getNames());

        ILuaAPI first = factory.create(computer(COMPUTER_ID));
        ILuaAPI second = factory.create(computer(COMPUTER_ID + 1));

        assertTrue(first instanceof GlassesComputerApi);
        assertTrue(second instanceof GlassesComputerApi);
        assertNotSame(first, second);
        assertEquals(COMPUTER_ID, ((GlassesComputerApi) first).getComputerId());
        assertEquals(COMPUTER_ID + 1, ((GlassesComputerApi) second).getComputerId());
    }

    @Test
    void apiExposesEveryAdapterBackedHostMethod() {
        GlassesComputerApi api = new GlassesComputerApi(computer(COMPUTER_ID));
        api.startup();

        for (String method : new String[] { "sync", "getGuid", "getUsers", "getSurface", "getGlobalSurface",
            "getPrivateSurface", "getSurfaceByName", "addText", "clear", "getCaptureControl", "getResolution",
            "waitForResolution", "addMessage", "getMessages", "clearMessages", "setHudBackground", "setHudVisible" }) {
            assertTrue(
                Arrays.asList(api.getMethodNames())
                    .contains(method),
                "glasses API must expose " + method);
        }

        api.shutdown();
    }

    @Test
    void advanceResolvesTheBoundWearerWithoutAReboot() throws Exception {
        EntityPlayerMP wearer = ComputerGlassesHostTest.wearer(COMPUTER_ID, TERMINAL_ID);
        GlassesWearers.setSource(() -> Collections.singletonList(wearer));
        GlassesComputerApi api = new GlassesComputerApi(computer(COMPUTER_ID));
        api.startup();
        assertNull(GlassesHostRegistry.get(TERMINAL_ID));

        api.advance(0.05D);
        GlassesServerEvents.drainTasksForTest();

        assertEquals(
            TERMINAL_ID,
            api.getHost()
                .getTerminalId());
        assertNotNull(GlassesHostRegistry.get(TERMINAL_ID));
        Object guid = invoke(api, "getGuid");
        assertEquals(TerminalId.format(TERMINAL_ID), guid);
    }

    @Test
    void surfaceMessageAndHudCallsReachTheComputerHost() throws Exception {
        GlassesWearers
            .setSource(() -> Collections.singletonList(ComputerGlassesHostTest.wearer(COMPUTER_ID, TERMINAL_ID)));
        GlassesComputerApi api = new GlassesComputerApi(computer(COMPUTER_ID));
        api.startup();
        api.advance(0.05D);
        GlassesServerEvents.drainTasksForTest();

        Object surface = invoke(api, "getGlobalSurface");
        assertNotNull(surface, "the adapter must return a Lua surface object");
        assertEquals(
            TERMINAL_ID,
            api.getHost()
                .getGlobalSurface()
                .getTerminalId());
        assertEquals(
            TERMINAL_ID,
            ((GlassesSurface) api.getHost()
                .getSurface()).getTerminalId());

        Object messageId = invoke(api, "addMessage", "hello", 0xFFFFFF, 1.0D);
        assertTrue(((Number) messageId).intValue() > 0);
        assertEquals(
            1,
            api.getHost()
                .getMessages()
                .size());

        invoke(api, "setHudBackground", 0x112233, 0.5D);
        invoke(api, "setHudVisible", true);
        assertEquals(
            0x112233,
            api.getHost()
                .getHudBackground());
        assertTrue(
            api.getHost()
                .isHudVisible());

        invoke(api, "clearMessages");
        assertTrue(
            api.getHost()
                .getMessages()
                .isEmpty());

        api.shutdown();
    }

    @Test
    void shutdownClearsTheSessionAndThePerComputerRegistry() {
        GlassesWearers
            .setSource(() -> Collections.singletonList(ComputerGlassesHostTest.wearer(COMPUTER_ID, TERMINAL_ID)));
        GlassesComputerApi api = new GlassesComputerApi(computer(COMPUTER_ID));
        api.startup();
        GlassesServerEvents.drainTasksForTest();
        api.advance(0.05D);
        GlassesServerEvents.drainTasksForTest();
        assertNotNull(ComputerGlassesHosts.get(COMPUTER_ID));

        api.shutdown();
        GlassesServerEvents.drainTasksForTest();

        assertNull(ComputerGlassesHosts.get(COMPUTER_ID));
        assertNull(GlassesHostRegistry.get(TERMINAL_ID));
        assertFalse(
            api.getHost()
                .isSessionActive());
        assertEquals(
            0,
            api.getHost()
                .computerCount());
        assertTrue(api.getMethodNames().length > 0, "the Lua method table stays stable across shutdown");
    }

    @Test
    void lifecycleWorkIsQueuedFromAWorkerThreadAndAppliedOnServerDrain() throws Exception {
        EntityPlayerMP first = ComputerGlassesHostTest.wearer(COMPUTER_ID, TERMINAL_ID);
        GlassesWearers.setSource(() -> Collections.singletonList(first));
        GlassesComputerApi api = new GlassesComputerApi(computer(COMPUTER_ID));

        runOnWorker(api::startup);
        assertNull(ComputerGlassesHosts.get(COMPUTER_ID), "startup must not register from a worker thread");
        GlassesServerEvents.drainTasksForTest();
        assertNotNull(ComputerGlassesHosts.get(COMPUTER_ID));
        assertEquals(
            TERMINAL_ID,
            api.getHost()
                .getTerminalId());

        EntityPlayerMP moved = ComputerGlassesHostTest.wearer(COMPUTER_ID, TERMINAL_ID + 1);
        GlassesWearers.setSource(() -> Collections.singletonList(moved));
        runOnWorker(() -> api.advance(0.05D));
        assertEquals(
            TERMINAL_ID,
            api.getHost()
                .getTerminalId(),
            "advance must not refresh on the worker thread");
        GlassesServerEvents.drainTasksForTest();
        assertEquals(
            TERMINAL_ID + 1,
            api.getHost()
                .getTerminalId());

        runOnWorker(api::shutdown);
        assertNotNull(ComputerGlassesHosts.get(COMPUTER_ID), "shutdown must not unregister from a worker thread");
        assertNotNull(GlassesHostRegistry.get(TERMINAL_ID + 1));
        GlassesServerEvents.drainTasksForTest();
        assertNull(ComputerGlassesHosts.get(COMPUTER_ID));
        assertNull(GlassesHostRegistry.get(TERMINAL_ID + 1));
    }

    @Test
    void fixedComputerApiDoesNotExposePocketBindingCalls() {
        GlassesWearers.setSource(Collections::emptyList);
        GlassesComputerApi api = new GlassesComputerApi(computer(COMPUTER_ID));
        api.startup();

        assertTrue(api.getHost() instanceof ComputerGlassesHost);
        assertFalse(api.getHost() instanceof PocketComputerGlassesHost);
        for (String method : new String[] { "bind", "unbind", "isBound" }) {
            assertFalse(
                Arrays.asList(api.getMethodNames())
                    .contains(method),
                "a fixed Computer must not expose " + method);
        }

        api.shutdown();
    }

    @Test
    void pocketComputerApiExposesAndRunsBindUnbindAndIsBound() throws Exception {
        AdapterRegistry.register(new GlassesPocketHostAdapter());
        EntityPlayerMP holder = PocketComputerGlassesHostTest.holder("PocketHolder");
        ItemStack glasses = new ItemStack(
            ContentRegistry.glasses == null ? new ItemGlasses() : ContentRegistry.glasses);
        TerminalId.set(glasses, 4242L);
        holder.inventory.armorInventory[3] = glasses;
        PocketComputerGlassesHostTest.putPocket(holder, COMPUTER_ID, 0);
        GlassesWearers.setSource(() -> Collections.singletonList(holder));

        GlassesComputerApi api = new GlassesComputerApi(computer(COMPUTER_ID));
        api.startup();
        assertTrue(api.getHost() instanceof PocketComputerGlassesHost);
        assertEquals(false, invoke(api, "isBound"), "nothing is bound before the explicit call");

        assertEquals(TerminalId.format(4242L), invoke(api, "bind"));
        assertEquals(true, invoke(api, "isBound"));
        assertEquals(COMPUTER_ID, ComputerBinding.getComputerId(glasses));
        assertEquals(4242L, TerminalId.get(glasses));
        assertSame(api.getHost(), GlassesHostRegistry.get(4242L));

        assertEquals(true, invoke(api, "unbind"));
        assertEquals(false, invoke(api, "isBound"));
        assertEquals(0, ComputerBinding.getComputerId(glasses));
        assertEquals(4242L, TerminalId.get(glasses));
        assertFalse(
            api.getHost()
                .isSessionActive());

        api.shutdown();
    }

    private static void runOnWorker(Runnable runnable) throws InterruptedException {
        final Throwable[] failure = new Throwable[1];
        Thread worker = new Thread(new Runnable() {

            @Override
            public void run() {
                try {
                    runnable.run();
                } catch (Throwable t) {
                    failure[0] = t;
                }
            }
        }, "ComputerCraft worker");
        worker.start();
        worker.join(5000L);
        if (failure[0] != null) {
            throw new AssertionError(failure[0]);
        }
    }

    @Test
    void apiWithoutAnAdapterFailsSafely() {
        AdapterRegistry.clear();
        GlassesComputerApi api = new GlassesComputerApi(computer(COMPUTER_ID));
        api.startup();

        assertEquals(0, api.getMethodNames().length);
        assertThrows(LuaException.class, () -> api.callMethod(context(), 0, new Object[0]));

        api.shutdown();
    }

    private static Object invoke(GlassesComputerApi api, String method, Object... args) throws Exception {
        int index = Arrays.asList(api.getMethodNames())
            .indexOf(method);
        assertTrue(index >= 0, "missing method " + method);
        return unwrap(api.callMethodResult(context(), index, args));
    }

    private static Object unwrap(Object result) {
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

    private static ILuaContext context() {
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

    private static IComputerAccess computer(int computerId) {
        IComputerAccess computer = mock(IComputerAccess.class);
        when(computer.getID()).thenReturn(computerId);
        return computer;
    }
}
