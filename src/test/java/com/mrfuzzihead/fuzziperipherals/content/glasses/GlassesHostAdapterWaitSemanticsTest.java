package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.World;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.api.glasses.ComputerBinding;
import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesHostRegistry;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurface;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesResolutionReplyMessage;

import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.ILuaTask;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.MethodResult;
import dan200.computercraft.api.peripheral.IComputerAccess;

/** Adapter-backed return/threading semantics for waitForResolution and user-scoped calls through the API. */
class GlassesHostAdapterWaitSemanticsTest {

    private static final int COMPUTER_ID = 31;
    private static final long TERMINAL_ID = 188L;

    @BeforeEach
    void setUp() {
        AdapterRegistry.clear();
        AdapterRegistry.register(new GlassesHostAdapter());
        GlassesWearers.reset();
        GlassesSlots.setActive(null);
        GlassesHostRegistry.clear();
        ComputerGlassesHosts.clear();
        GlassesResolutionCache.clearAll();
        GlassesServerEvents.reset();
    }

    @AfterEach
    void tearDown() {
        AdapterRegistry.clear();
        GlassesWearers.reset();
        GlassesSlots.setActive(null);
        GlassesHostRegistry.clear();
        ComputerGlassesHosts.clear();
        GlassesResolutionCache.clearAll();
        GlassesServerEvents.reset();
    }

    @Test
    void waitForResolutionCallbackIgnoresUnrelatedAndMalformedEvents() throws Exception {
        EntityPlayerMP alice = wearer("Alice", TERMINAL_ID);
        FakeHost host = new FakeHost(TERMINAL_ID, Collections.singletonList(alice));
        MethodResult suspended = new GlassesHostAdapter().waitForResolution(host, "Alice");
        assertFalse(suspended.isImmediate());
        String terminal = TerminalId.format(TERMINAL_ID);
        String uuid = alice.getUniqueID()
            .toString();

        assertNull(suspended.resumeWith(null));
        assertNull(suspended.resumeWith(new Object[] { "timer", 1 }));
        assertNull(suspended.resumeWith(new Object[] { "other", terminal, "Alice", uuid, 427, 240 }));
        assertNull(suspended.resumeWith(new Object[] { "glasses_resolution", terminal }));
        assertNull(suspended.resumeWith(new Object[] { "glasses_resolution", terminal, "Alice", uuid, "427", 240 }));
        assertNull(suspended.resumeWith(new Object[] { "glasses_resolution", terminal, "Alice", uuid, 427, "240" }));
        assertNull(
            suspended.resumeWith(
                new Object[] { "glasses_resolution", TerminalId.format(TERMINAL_ID + 1L), "Alice", uuid, 427, 240 }));
        assertNull(
            suspended.resumeWith(
                new Object[] { "glasses_resolution", terminal, "Alice", UUID.randomUUID()
                    .toString(), 427, 240 }));

        MethodResult resumed = suspended
            .resumeWith(new Object[] { "glasses_resolution", terminal, "Alice", uuid, 427, 240 });
        assertNotNull(resumed);
        assertTrue(resumed.isImmediate());
        Map<?, ?> table = (Map<?, ?>) resumed.getResults()[0];
        assertEquals(427, ((Number) table.get("width")).intValue());
        assertEquals(240, ((Number) table.get("height")).intValue());
    }

    @Test
    void adapterBackedWaitForResolutionReturnsSuspendedResultAndQueuesRequestForTheServerTick() throws Exception {
        EntityPlayerMP alice = wearer("Alice", TERMINAL_ID);
        GlassesWearers.setSource(() -> Collections.singletonList(alice));
        GlassesComputerApi api = new GlassesComputerApi(computer(COMPUTER_ID));
        api.startup();
        GlassesServerEvents.drainTasksForTest();

        Object result = api.callMethodResult(context(), indexOf(api, "waitForResolution"), new Object[] { "Alice" });
        MethodResult suspended = firstMethodResult(result);
        assertFalse(suspended.isImmediate());

        GlassesResolutionCache.accept(alice, new GlassesResolutionReplyMessage(TERMINAL_ID, 1, 427, 240));
        assertEquals(
            GlassesResolutionCache.Result.STALE,
            GlassesResolutionCache.accept(alice, new GlassesResolutionReplyMessage(TERMINAL_ID, 1, 427, 240)),
            "the pending sequence must not exist until the server tick drains the queued request");
        GlassesResolutionCache.clearAll();
        GlassesServerEvents.drainTasksForTest();
        assertEquals(
            GlassesResolutionCache.Result.ACCEPTED,
            GlassesResolutionCache.accept(alice, new GlassesResolutionReplyMessage(TERMINAL_ID, 1, 427, 240)));
    }

    @Test
    void adapterBackedWaitForResolutionReturnsImmediatelyWhenResolutionIsCached() throws Exception {
        EntityPlayerMP alice = wearer("Alice", TERMINAL_ID);
        GlassesWearers.setSource(() -> Collections.singletonList(alice));
        GlassesComputerApi api = new GlassesComputerApi(computer(COMPUTER_ID));
        api.startup();
        GlassesServerEvents.drainTasksForTest();
        GlassesResolutionCache.accept(alice, new GlassesResolutionReplyMessage(TERMINAL_ID, 0, 800, 600));

        Object result = api.callMethodResult(context(), indexOf(api, "waitForResolution"), new Object[] { "Alice" });
        MethodResult immediate = firstMethodResult(result);
        assertTrue(immediate.isImmediate());
        Map<?, ?> table = (Map<?, ?>) immediate.getResults()[0];
        assertEquals(800, ((Number) table.get("width")).intValue());
        assertEquals(600, ((Number) table.get("height")).intValue());

        Object legacy = api.callMethod(context(), indexOf(api, "waitForResolution"), new Object[] { "Alice" });
        MethodResult legacyResult = firstMethodResult(legacy);
        assertTrue(legacyResult.isImmediate());
        assertEquals(800, ((Number) ((Map<?, ?>) legacyResult.getResults()[0]).get("width")).intValue());
    }

    @Test
    void waitForResolutionOnAWorkerThreadDoesNotScanPlayersAndDefersTheRequest() throws Exception {
        EntityPlayerMP alice = wearer("Alice", TERMINAL_ID);
        List<String> scanThreads = Collections.synchronizedList(new ArrayList<String>());
        GlassesWearers.setSource(() -> {
            scanThreads.add(
                Thread.currentThread()
                    .getName());
            return Collections.singletonList(alice);
        });
        GlassesComputerApi api = new GlassesComputerApi(computer(COMPUTER_ID));
        api.startup();
        GlassesServerEvents.drainTasksForTest();
        scanThreads.clear();

        Field serverField = MinecraftServer.class.getDeclaredField("mcServer");
        serverField.setAccessible(true);
        Object original = serverField.get(null);
        serverField.set(null, mock(MinecraftServer.class));
        final Object[] resultHolder = new Object[1];
        final Throwable[] failure = new Throwable[1];
        try {
            Thread worker = new Thread(new Runnable() {

                @Override
                public void run() {
                    try {
                        resultHolder[0] = api
                            .callMethodResult(context(), indexOf(api, "waitForResolution"), new Object[] { "Alice" });
                    } catch (Throwable t) {
                        failure[0] = t;
                    }
                }
            }, "ComputerCraft worker");
            worker.start();
            worker.join(5000L);
        } finally {
            serverField.set(null, original);
        }
        if (failure[0] != null) {
            throw new AssertionError(failure[0]);
        }
        assertFalse(firstMethodResult(resultHolder[0]).isImmediate());
        assertTrue(scanThreads.isEmpty(), "the worker thread must not touch the online-player source");
        assertEquals(
            GlassesResolutionCache.Result.STALE,
            GlassesResolutionCache.accept(alice, new GlassesResolutionReplyMessage(TERMINAL_ID, 1, 427, 240)));
        GlassesResolutionCache.clearAll();
        GlassesServerEvents.drainTasksForTest();
        assertEquals(
            GlassesResolutionCache.Result.ACCEPTED,
            GlassesResolutionCache.accept(alice, new GlassesResolutionReplyMessage(TERMINAL_ID, 1, 427, 240)));
    }

    @Test
    void apiUserScopedCallsReachTheComputerHostAndReturnLuaFacingValues() throws Exception {
        EntityPlayerMP alice = wearer("Alice", TERMINAL_ID);
        GlassesWearers.setSource(() -> Collections.singletonList(alice));
        GlassesComputerApi api = new GlassesComputerApi(computer(COMPUTER_ID));
        api.startup();
        GlassesServerEvents.drainTasksForTest();

        Object privateSurface = unwrap(
            api.callMethodResult(context(), indexOf(api, "getPrivateSurface"), new Object[] { "Alice" }));
        assertNotNull(privateSurface);
        assertNotNull(
            api.getHost()
                .getPrivateSurface(alice));

        Object byName = unwrap(
            api.callMethodResult(context(), indexOf(api, "getSurfaceByName"), new Object[] { "Alice" }));
        assertNotNull(byName);

        Object captureControl = unwrap(
            api.callMethodResult(context(), indexOf(api, "getCaptureControl"), new Object[] { "Alice" }));
        assertNotNull(captureControl);

        assertNull(unwrap(api.callMethodResult(context(), indexOf(api, "getResolution"), new Object[] { "Alice" })));
        GlassesResolutionCache.accept(alice, new GlassesResolutionReplyMessage(TERMINAL_ID, 0, 427, 240));
        Object resolution = unwrap(
            api.callMethodResult(context(), indexOf(api, "getResolution"), new Object[] { "Alice" }));
        assertTrue(resolution instanceof Map);
        assertEquals(427, ((Number) ((Map<?, ?>) resolution).get("width")).intValue());
        assertEquals(240, ((Number) ((Map<?, ?>) resolution).get("height")).intValue());

        Throwable rejected = null;
        try {
            api.callMethodResult(context(), indexOf(api, "getPrivateSurface"), new Object[] { "Ghost" });
        } catch (Throwable t) {
            rejected = t;
        }
        assertNotNull(rejected);
        assertTrue(rejected instanceof LuaException || rejected.getCause() instanceof LuaException);
    }

    private static int indexOf(GlassesComputerApi api, String method) {
        int index = Arrays.asList(api.getMethodNames())
            .indexOf(method);
        assertTrue(index >= 0, "missing method " + method);
        return index;
    }

    private static MethodResult firstMethodResult(Object result) {
        Object current = result;
        while (current instanceof Object[] || current instanceof MethodResult) {
            if (current instanceof Object[]) {
                Object[] values = (Object[]) current;
                assertTrue(values.length > 0, "expected a MethodResult result");
                current = values[0];
            } else {
                return (MethodResult) current;
            }
        }
        throw new AssertionError("expected a MethodResult but got " + result);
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

    private static EntityPlayerMP wearer(String name, long terminalId) {
        EntityPlayerMP player = mock(EntityPlayerMP.class);
        player.inventory = new InventoryPlayer(player);
        player.worldObj = mock(World.class);
        when(player.getUniqueID()).thenReturn(UUID.randomUUID());
        when(player.getCommandSenderName()).thenReturn(name);
        ItemStack stack = new ItemStack(new ItemGlasses());
        ComputerBinding.bind(stack, COMPUTER_ID);
        TerminalId.set(stack, terminalId);
        player.inventory.armorInventory[3] = stack;
        return player;
    }

    private static final class FakeHost implements com.mrfuzzihead.fuzziperipherals.api.glasses.DisplayHost {

        private final long terminalId;
        private final List<EntityPlayerMP> users;
        private final GlassesSurface surface;

        private FakeHost(long terminalId, List<EntityPlayerMP> users) {
            this.terminalId = terminalId;
            this.users = users;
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
            return users;
        }

        @Override
        public void sync() {}

        @Override
        public void sendSnapshot(EntityPlayerMP player) {}

        @Override
        public void sendClear(EntityPlayerMP player) {}
    }
}
