package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Collections;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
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

import dan200.computercraft.api.lua.ILuaAPI;
import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.ILuaTask;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.MethodResult;
import dan200.computercraft.api.peripheral.IComputerAccess;

/** Lifecycle, binding and isolation coverage for the per-computer glasses API. */
class GlassesComputerApiLifecycleTest {

    private static final int COMPUTER_ID = 21;
    private static final long TERMINAL_ID = 144L;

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
    void factoryPublishesTheExactGlobalNameAndAdapterMethodTable() {
        GlassesComputerApiFactory factory = new GlassesComputerApiFactory();
        assertArrayEquals(new String[] { "glasses" }, factory.getNames());

        ILuaAPI created = factory.create(computer(COMPUTER_ID));
        GlassesComputerApi api = (GlassesComputerApi) created;
        String[] apiMethods = api.getMethodNames();
        String[] adapterMethods = AdapterRegistry.peripheralFor(api.getHost(), 2)
            .getMethodNames();
        Arrays.sort(apiMethods);
        Arrays.sort(adapterMethods);

        assertArrayEquals(adapterMethods, apiMethods);
        for (String forbidden : new String[] { "getHost", "getComputerId", "isSessionActive", "hasComputers",
            "computerCount", "activateNow", "deactivateNow", "reset", "clearState" }) {
            assertFalse(
                Arrays.asList(apiMethods)
                    .contains(forbidden),
                "internal host/test seam leaked to Lua: " + forbidden);
        }
        assertTrue(api.getComputerId() == COMPUTER_ID);
        assertTrue(
            api.getHost()
                .getClass() == ComputerGlassesHost.class);
    }

    @Test
    void startupAndShutdownAreIdempotent() {
        EntityPlayerMP wearer = wearer(COMPUTER_ID, TERMINAL_ID);
        GlassesWearers.setSource(() -> Collections.singletonList(wearer));
        GlassesComputerApi api = new GlassesComputerApi(computer(COMPUTER_ID));

        api.startup();
        api.startup();
        GlassesServerEvents.drainTasksForTest();
        assertSame(api.getHost(), ComputerGlassesHosts.get(COMPUTER_ID));
        assertSame(api.getHost(), GlassesHostRegistry.get(TERMINAL_ID));
        assertTrue(
            api.getHost()
                .hasComputers());
        assertEquals(
            1,
            api.getHost()
                .computerCount());
        assertEquals(
            TERMINAL_ID,
            api.getHost()
                .getTerminalId());

        api.shutdown();
        api.shutdown();
        GlassesServerEvents.drainTasksForTest();
        assertNull(ComputerGlassesHosts.get(COMPUTER_ID));
        assertNull(GlassesHostRegistry.get(TERMINAL_ID));
        assertFalse(
            api.getHost()
                .isSessionActive());
        assertFalse(
            api.getHost()
                .hasComputers());
        assertEquals(
            0,
            api.getHost()
                .computerCount());
        assertTrue(api.getMethodNames().length > 0);
    }

    @Test
    void advanceBeforeStartupAndAfterShutdownDoesNotScheduleRefresh() {
        EntityPlayerMP wearer = wearer(COMPUTER_ID, TERMINAL_ID);
        GlassesWearers.setSource(() -> Collections.singletonList(wearer));
        GlassesComputerApi api = new GlassesComputerApi(computer(COMPUTER_ID));

        api.advance(0.05D);
        GlassesServerEvents.drainTasksForTest();
        assertNull(ComputerGlassesHosts.get(COMPUTER_ID));
        assertNull(GlassesHostRegistry.get(TERMINAL_ID));
        assertEquals(
            0L,
            api.getHost()
                .getTerminalId());

        api.startup();
        GlassesServerEvents.drainTasksForTest();
        assertEquals(
            TERMINAL_ID,
            api.getHost()
                .getTerminalId());

        api.shutdown();
        GlassesServerEvents.drainTasksForTest();
        EntityPlayerMP rebound = wearer(COMPUTER_ID, TERMINAL_ID + 1L);
        GlassesWearers.setSource(() -> Collections.singletonList(rebound));
        api.advance(0.05D);
        GlassesServerEvents.drainTasksForTest();
        assertEquals(
            0L,
            api.getHost()
                .getTerminalId());
        assertNull(GlassesHostRegistry.get(TERMINAL_ID + 1L));
    }

    @Test
    void shutdownBeforeStartupIsSafeAndLeavesNoHostOrBinding() {
        GlassesWearers.setSource(() -> Collections.singletonList(wearer(COMPUTER_ID, TERMINAL_ID)));
        GlassesComputerApi api = new GlassesComputerApi(computer(COMPUTER_ID));

        api.shutdown();
        GlassesServerEvents.drainTasksForTest();

        assertNull(ComputerGlassesHosts.get(COMPUTER_ID));
        assertNull(GlassesHostRegistry.get(TERMINAL_ID));
        assertFalse(
            api.getHost()
                .isSessionActive());
        assertTrue(api.getMethodNames().length > 0);
    }

    @Test
    void bindAfterBootResolvesThroughAdvanceAndSubsequentReads() throws Exception {
        GlassesWearers.setSource(Collections::emptyList);
        GlassesComputerApi api = new GlassesComputerApi(computer(COMPUTER_ID));
        api.startup();
        GlassesServerEvents.drainTasksForTest();

        assertSame(api.getHost(), ComputerGlassesHosts.get(COMPUTER_ID));
        assertFalse(
            api.getHost()
                .isSessionActive());
        assertEquals("0", invoke(api, "getGuid"));

        GlassesWearers.setSource(() -> Collections.singletonList(wearer(COMPUTER_ID, TERMINAL_ID)));
        api.advance(0.05D);
        GlassesServerEvents.drainTasksForTest();

        assertTrue(
            api.getHost()
                .isSessionActive());
        assertSame(api.getHost(), GlassesHostRegistry.get(TERMINAL_ID));
        assertEquals(TerminalId.format(TERMINAL_ID), invoke(api, "getGuid"));
        assertEquals(1, ((java.util.Map<?, ?>) invoke(api, "getUsers")).size());
    }

    @Test
    void methodReadOnTheServerThreadPicksUpABindingWithoutAdvance() throws Exception {
        GlassesWearers.setSource(Collections::emptyList);
        GlassesComputerApi api = new GlassesComputerApi(computer(COMPUTER_ID));
        api.startup();
        GlassesServerEvents.drainTasksForTest();
        assertEquals("0", invoke(api, "getGuid"));

        GlassesWearers.setSource(() -> Collections.singletonList(wearer(COMPUTER_ID, TERMINAL_ID)));
        assertEquals(TerminalId.format(TERMINAL_ID), invoke(api, "getGuid"));
        assertSame(api.getHost(), GlassesHostRegistry.get(TERMINAL_ID));
    }

    @Test
    void unboundApiServesGlobalStateAndRejectsPlayerScopedCalls() throws Exception {
        GlassesWearers.setSource(Collections::emptyList);
        GlassesComputerApi api = new GlassesComputerApi(computer(COMPUTER_ID));
        api.startup();
        GlassesServerEvents.drainTasksForTest();

        assertEquals("0", invoke(api, "getGuid"));
        assertTrue(((java.util.Map<?, ?>) invoke(api, "getUsers")).isEmpty());
        Object surface = invoke(api, "getGlobalSurface");
        assertNotNull(surface);
        assertEquals(
            0L,
            api.getHost()
                .getGlobalSurface()
                .getTerminalId());
        assertTrue(((Number) invoke(api, "addMessage", "offline", null, null)).intValue() > 0);
        invoke(api, "setHudBackground", 0x123456, 0.5D);
        invoke(api, "setHudVisible", true);
        invoke(api, "sync");
        invoke(api, "clear");

        assertThrows(LuaException.class, () -> invoke(api, "getPrivateSurface", "Alice"));
        assertThrows(LuaException.class, () -> invoke(api, "getCaptureControl", "Alice"));
        assertThrows(LuaException.class, () -> invoke(api, "getResolution", "Alice"));
        assertThrows(LuaException.class, () -> invoke(api, "waitForResolution", "Alice"));
        assertNull(GlassesHostRegistry.get(0L));
    }

    @Test
    void nullComputerYieldsAnUnboundApiWithoutRegistrationOrAttach() throws Exception {
        GlassesWearers.setSource(() -> Collections.singletonList(wearer(COMPUTER_ID, TERMINAL_ID)));
        GlassesComputerApi api = new GlassesComputerApi(null);

        assertEquals(-1, api.getComputerId());
        assertTrue(api.getMethodNames().length > 0);
        api.startup();
        GlassesServerEvents.drainTasksForTest();

        assertNull(ComputerGlassesHosts.get(-1));
        assertNull(GlassesHostRegistry.get(TERMINAL_ID));
        assertFalse(
            api.getHost()
                .hasComputers());
        assertEquals("0", invoke(api, "getGuid"));
        api.shutdown();
        GlassesServerEvents.drainTasksForTest();
    }

    @Test
    void apiWithoutAnAdapterFailsSafelyOnBothCallPaths() {
        AdapterRegistry.clear();
        GlassesComputerApi api = new GlassesComputerApi(computer(COMPUTER_ID));
        api.startup();

        assertEquals(0, api.getMethodNames().length);
        assertThrows(LuaException.class, () -> api.callMethod(context(), 0, new Object[0]));
        assertThrows(LuaException.class, () -> api.callMethodResult(context(), 0, new Object[0]));

        api.shutdown();
    }

    @Test
    void duplicateApisForOneComputerIdReplaceTheHostAndDropTheOldHandle() throws Exception {
        GlassesWearers.setSource(() -> Collections.singletonList(wearer(COMPUTER_ID, TERMINAL_ID)));
        GlassesComputerApi first = new GlassesComputerApi(computer(COMPUTER_ID));
        first.startup();
        GlassesServerEvents.drainTasksForTest();
        first.getHost()
            .getGlobalSurface()
            .addText(1, 1, "old", null);
        first.getHost()
            .addMessage("old", 0xFFFFFF, 1.0F);
        assertTrue(
            first.getHost()
                .hasComputers());

        GlassesComputerApi second = new GlassesComputerApi(computer(COMPUTER_ID));
        second.startup();
        GlassesServerEvents.drainTasksForTest();

        assertSame(second.getHost(), ComputerGlassesHosts.get(COMPUTER_ID));
        assertSame(second.getHost(), GlassesHostRegistry.get(TERMINAL_ID));
        assertTrue(
            second.getHost()
                .isSessionActive());
        assertTrue(
            second.getHost()
                .hasComputers());
        assertFalse(
            first.getHost()
                .isSessionActive());
        assertFalse(
            first.getHost()
                .hasComputers());
        assertEquals(
            0,
            first.getHost()
                .computerCount());
        assertTrue(
            first.getHost()
                .getMessages()
                .isEmpty());
        assertTrue(
            first.getHost()
                .getGlobalSurface()
                .getAllIds()
                .isEmpty());
        assertEquals("0", invoke(first, "getGuid"));

        first.advance(0.05D);
        first.shutdown();
        GlassesServerEvents.drainTasksForTest();
        assertSame(second.getHost(), ComputerGlassesHosts.get(COMPUTER_ID));
        assertSame(second.getHost(), GlassesHostRegistry.get(TERMINAL_ID));
        assertTrue(
            second.getHost()
                .isSessionActive());

        second.shutdown();
        GlassesServerEvents.drainTasksForTest();
        assertNull(ComputerGlassesHosts.get(COMPUTER_ID));
        assertNull(GlassesHostRegistry.get(TERMINAL_ID));
    }

    @Test
    void twoComputerIdsKeepHostsAndStateIsolated() throws Exception {
        EntityPlayerMP firstWearer = wearer(COMPUTER_ID, TERMINAL_ID);
        EntityPlayerMP secondWearer = wearer(COMPUTER_ID + 1, TERMINAL_ID + 1L);
        GlassesWearers.setSource(() -> Arrays.asList(firstWearer, secondWearer));
        GlassesComputerApi first = new GlassesComputerApi(computer(COMPUTER_ID));
        GlassesComputerApi second = new GlassesComputerApi(computer(COMPUTER_ID + 1));
        first.startup();
        second.startup();
        GlassesServerEvents.drainTasksForTest();

        assertSame(first.getHost(), ComputerGlassesHosts.get(COMPUTER_ID));
        assertSame(second.getHost(), ComputerGlassesHosts.get(COMPUTER_ID + 1));
        assertSame(first.getHost(), GlassesHostRegistry.get(TERMINAL_ID));
        assertSame(second.getHost(), GlassesHostRegistry.get(TERMINAL_ID + 1L));
        assertEquals(TerminalId.format(TERMINAL_ID), invoke(first, "getGuid"));
        assertEquals(TerminalId.format(TERMINAL_ID + 1L), invoke(second, "getGuid"));

        first.getHost()
            .getGlobalSurface()
            .addText(1, 1, "first", null);
        assertTrue(
            second.getHost()
                .getGlobalSurface()
                .getAllIds()
                .isEmpty());
        first.getHost()
            .addMessage("first", 0xFFFFFF, 1.0F);
        assertTrue(
            second.getHost()
                .getMessages()
                .isEmpty());
        first.getHost()
            .setHudBackground(0x112233, 0.5F);
        assertEquals(
            0,
            second.getHost()
                .getHudBackground());
        assertEquals(
            1,
            first.getHost()
                .getUsers()
                .size());
        assertEquals(
            1,
            second.getHost()
                .getUsers()
                .size());
        assertSame(
            firstWearer,
            first.getHost()
                .getUsers()
                .get(0));
        assertSame(
            secondWearer,
            second.getHost()
                .getUsers()
                .get(0));

        first.shutdown();
        second.shutdown();
        GlassesServerEvents.drainTasksForTest();
    }

    @Test
    void shutdownClearsSessionStateResolutionCacheAndAttachedHandle() throws Exception {
        EntityPlayerMP wearer = wearer(COMPUTER_ID, TERMINAL_ID);
        GlassesWearers.setSource(() -> Collections.singletonList(wearer));
        GlassesComputerApi api = new GlassesComputerApi(computer(COMPUTER_ID));
        api.startup();
        GlassesServerEvents.drainTasksForTest();

        GlassesSurface global = api.getHost()
            .getGlobalSurface();
        global.addText(1, 1, "before", null);
        GlassesSurface privateSurface = api.getHost()
            .getPrivateSurface(wearer);
        privateSurface.addText(2, 2, "private", null);
        api.getHost()
            .addMessage("before", 0xFFFFFF, 1.0F);
        api.getHost()
            .setHudBackground(0x112233, 0.5F);
        api.getHost()
            .setHudVisible(true);
        assertEquals(
            GlassesResolutionCache.Result.ACCEPTED,
            GlassesResolutionCache.accept(wearer, new GlassesResolutionReplyMessage(TERMINAL_ID, 0, 427, 240)));

        api.shutdown();
        assertFalse(
            api.getHost()
                .hasComputers(),
            "detach must remove the computer handle before the server tick");
        GlassesServerEvents.drainTasksForTest();

        assertFalse(
            api.getHost()
                .isSessionActive());
        assertEquals(
            0L,
            api.getHost()
                .getTerminalId());
        assertNull(ComputerGlassesHosts.get(COMPUTER_ID));
        assertNull(GlassesHostRegistry.get(TERMINAL_ID));
        assertNull(GlassesResolutionCache.get(wearer, TERMINAL_ID));
        assertTrue(
            api.getHost()
                .getMessages()
                .isEmpty());
        assertEquals(
            0,
            api.getHost()
                .getHudBackground());
        assertEquals(
            0.0F,
            api.getHost()
                .getHudBackgroundAlpha());
        assertFalse(
            api.getHost()
                .isHudVisible());
        assertTrue(
            api.getHost()
                .getGlobalSurface()
                .getAllIds()
                .isEmpty());
        assertTrue(
            api.getHost()
                .getPrivateSurface(wearer)
                .getAllIds()
                .isEmpty());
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

    private static EntityPlayerMP wearer(int computerId, long terminalId) {
        EntityPlayerMP player = mock(EntityPlayerMP.class);
        player.inventory = new InventoryPlayer(player);
        player.worldObj = mock(World.class);
        when(player.getUniqueID()).thenReturn(UUID.randomUUID());
        when(player.getCommandSenderName()).thenReturn("Wearer");
        ItemStack stack = new ItemStack(new ItemGlasses());
        ComputerBinding.bind(stack, computerId);
        TerminalId.set(stack, terminalId);
        player.inventory.armorInventory[3] = stack;
        return player;
    }
}
