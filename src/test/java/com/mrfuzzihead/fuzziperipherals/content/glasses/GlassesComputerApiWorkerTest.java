package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.server.MinecraftServer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesHostRegistry;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesNetwork;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesResolutionReplyMessage;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesResolutionRequestMessage;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import dan200.computercraft.api.lua.MethodResult;
import dan200.computercraft.api.peripheral.IComputerAccess;

/** Worker-thread lifecycle, teardown and deferred-resolution coverage for {@link GlassesComputerApi}. */
class GlassesComputerApiWorkerTest {

    private static final Field SERVER_FIELD = serverField();
    private static final Field CHANNEL_FIELD = channelField();
    private static final int COMPUTER_ID = 11;
    private static final long TERMINAL_ID = 77L;

    private Object originalServer;
    private Object originalChannel;

    @BeforeEach
    void setUp() throws Exception {
        originalServer = SERVER_FIELD.get(null);
        originalChannel = CHANNEL_FIELD.get(null);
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
    void cleanup() throws Exception {
        SERVER_FIELD.set(null, originalServer);
        CHANNEL_FIELD.set(null, originalChannel);
        AdapterRegistry.clear();
        GlassesWearers.reset();
        GlassesSlots.setActive(null);
        GlassesHostRegistry.clear();
        ComputerGlassesHosts.clear();
        GlassesResolutionCache.clearAll();
        GlassesServerEvents.reset();
    }

    @Test
    void repeatedStartupAndShutdownAreQueuedAndCleanEveryLifecycleMap() throws Exception {
        EntityPlayerMP wearer = ComputerGlassesHostLifecycleTest.wearer("Alice", COMPUTER_ID, TERMINAL_ID);
        GlassesWearers.setSource(() -> Collections.singletonList(wearer));
        GlassesComputerApi api = new GlassesComputerApi(computer(COMPUTER_ID));

        api.startup();
        api.startup();
        assertNull(ComputerGlassesHosts.get(COMPUTER_ID));
        assertNull(GlassesHostRegistry.get(TERMINAL_ID));
        GlassesServerEvents.drainTasksForTest();

        assertNotNull(ComputerGlassesHosts.get(COMPUTER_ID));
        assertSame(api.getHost(), ComputerGlassesHosts.get(COMPUTER_ID));
        assertSame(api.getHost(), GlassesHostRegistry.get(TERMINAL_ID));
        assertEquals(
            1,
            api.getHost()
                .computerCount());
        api.getHost()
            .getGlobalSurface()
            .addText(1, 1, "teardown", null);
        api.getHost()
            .addMessage("notice", 0xFFFFFF, 1.0F);
        api.getHost()
            .setHudVisible(true);
        assertEquals(
            GlassesResolutionCache.Result.ACCEPTED,
            GlassesResolutionCache.accept(wearer, new GlassesResolutionReplyMessage(TERMINAL_ID, 0, 427, 240)));

        api.shutdown();
        api.shutdown();
        assertNotNull(ComputerGlassesHosts.get(COMPUTER_ID), "shutdown must wait for the server drain");
        assertNotNull(GlassesHostRegistry.get(TERMINAL_ID));
        assertNotNull(GlassesResolutionCache.get(wearer, TERMINAL_ID));
        GlassesServerEvents.drainTasksForTest();

        assertNull(ComputerGlassesHosts.get(COMPUTER_ID));
        assertNull(GlassesHostRegistry.get(TERMINAL_ID));
        assertNull(GlassesResolutionCache.get(wearer, TERMINAL_ID));
        assertFalse(
            api.getHost()
                .isSessionActive());
        assertEquals(
            0L,
            api.getHost()
                .getTerminalId());
        assertEquals(
            0,
            api.getHost()
                .computerCount());
        assertTrue(
            api.getHost()
                .getGlobalSurface()
                .getAllIds()
                .isEmpty());
        assertTrue(
            api.getHost()
                .getMessages()
                .isEmpty());
        assertFalse(
            api.getHost()
                .isHudVisible());
    }

    @Test
    void startupThenShutdownBeforeTheDrainLeavesNoHostOrTerminalState() throws Exception {
        EntityPlayerMP wearer = ComputerGlassesHostLifecycleTest.wearer("Alice", COMPUTER_ID, TERMINAL_ID);
        GlassesWearers.setSource(() -> Collections.singletonList(wearer));
        GlassesComputerApi api = new GlassesComputerApi(computer(COMPUTER_ID));

        api.startup();
        api.shutdown();
        GlassesServerEvents.drainTasksForTest();

        assertNull(ComputerGlassesHosts.get(COMPUTER_ID));
        assertNull(GlassesHostRegistry.get(TERMINAL_ID));
        assertTrue(
            ComputerGlassesHosts.all()
                .isEmpty());
        assertTrue(
            GlassesHostRegistry.all()
                .isEmpty());
        assertFalse(
            api.getHost()
                .isSessionActive());
        assertEquals(
            0,
            api.getHost()
                .computerCount());
    }

    @Test
    void workerAdvanceAndReadsResolveOnTheServerDrainAndWorkerShutdownStaysQueued() throws Exception {
        EntityPlayerMP first = ComputerGlassesHostLifecycleTest.wearer("Alice", COMPUTER_ID, TERMINAL_ID);
        GlassesWearers.setSource(() -> Collections.singletonList(first));
        GlassesComputerApi api = new GlassesComputerApi(computer(COMPUTER_ID));
        api.startup();
        GlassesServerEvents.drainTasksForTest();
        assertEquals(
            TERMINAL_ID,
            api.getHost()
                .getTerminalId());

        EntityPlayerMP moved = ComputerGlassesHostLifecycleTest.wearer("Alice", COMPUTER_ID, TERMINAL_ID + 1);
        AtomicBoolean workerTouchedSource = new AtomicBoolean();
        GlassesWearers.setSource(() -> {
            if ("ComputerCraft worker".equals(
                Thread.currentThread()
                    .getName())) {
                workerTouchedSource.set(true);
            }
            return Collections.singletonList(moved);
        });
        SERVER_FIELD.set(null, mock(MinecraftServer.class));

        onWorker(() -> {
            api.advance(0.05D);
            api.getHost()
                .resolveTerminalId();
            api.getHost()
                .getGlobalSurface();
            api.getHost()
                .getMessages();
            api.getHost()
                .getUsers();
        });

        assertFalse(workerTouchedSource.get(), "worker reads must never scan the wearer source");
        assertEquals(
            TERMINAL_ID,
            api.getHost()
                .getTerminalId());
        assertSame(api.getHost(), GlassesHostRegistry.get(TERMINAL_ID));
        GlassesServerEvents.drainTasksForTest();
        assertEquals(
            TERMINAL_ID + 1,
            api.getHost()
                .getTerminalId());
        assertSame(api.getHost(), GlassesHostRegistry.get(TERMINAL_ID + 1));
        assertNull(GlassesHostRegistry.get(TERMINAL_ID));

        onWorker(api::shutdown);
        assertNotNull(ComputerGlassesHosts.get(COMPUTER_ID));
        assertNotNull(GlassesHostRegistry.get(TERMINAL_ID + 1));
        assertEquals(
            0,
            api.getHost()
                .computerCount(),
            "detaching the computer handle is safe from the worker");
        GlassesServerEvents.drainTasksForTest();

        assertNull(ComputerGlassesHosts.get(COMPUTER_ID));
        assertNull(GlassesHostRegistry.get(TERMINAL_ID + 1));
        assertFalse(
            api.getHost()
                .isSessionActive());
    }

    @Test
    void workerWaitForResolutionDefersTheNetworkRequestUntilTheServerDrain() throws Exception {
        EntityPlayerMP alice = ComputerGlassesHostLifecycleTest.wearer("Alice", 7, 99L);
        alice.playerNetServerHandler = mock(NetHandlerPlayServer.class);
        GlassesWearers.setSource(() -> Collections.singletonList(alice));
        ComputerGlassesHost host = new ComputerGlassesHost(7);
        host.refresh();
        assertEquals(
            1,
            host.getUsers()
                .size());

        List<IMessage> sent = new ArrayList<>();
        List<EntityPlayerMP> recipients = new ArrayList<>();
        SimpleNetworkWrapper channel = mock(SimpleNetworkWrapper.class);
        doAnswer(invocation -> {
            sent.add((IMessage) invocation.getArgument(0));
            recipients.add((EntityPlayerMP) invocation.getArgument(1));
            return null;
        }).when(channel)
            .sendTo(any(IMessage.class), any(EntityPlayerMP.class));
        CHANNEL_FIELD.set(null, channel);

        AtomicBoolean workerTouchedSource = new AtomicBoolean();
        GlassesWearers.setSource(() -> {
            if ("ComputerCraft worker".equals(
                Thread.currentThread()
                    .getName())) {
                workerTouchedSource.set(true);
            }
            return Collections.singletonList(alice);
        });
        SERVER_FIELD.set(null, mock(MinecraftServer.class));
        final MethodResult[] result = new MethodResult[1];
        onWorker(() -> result[0] = new GlassesHostAdapter().waitForResolution(host, "Alice"));

        assertNotNull(result[0]);
        assertFalse(result[0].isImmediate(), "uncached resolution must suspend on the response event");
        assertFalse(workerTouchedSource.get(), "waitForResolution must not scan players on the worker thread");
        assertTrue(sent.isEmpty(), "no resolution request may be sent from the worker thread");

        GlassesServerEvents.drainTasksForTest();

        assertEquals(1, sent.size(), "the deferred request is sent once the server tick drains tasks");
        assertTrue(sent.get(0) instanceof GlassesResolutionRequestMessage);
        GlassesResolutionRequestMessage request = (GlassesResolutionRequestMessage) sent.get(0);
        assertEquals(99L, request.getTerminalId());
        assertEquals(1, request.getSequence());
        assertSame(alice, recipients.get(0));
    }

    @Test
    void apiWithoutAComputerKeepsAnInvalidIdAndShutsDownSafely() throws Exception {
        GlassesComputerApi api = new GlassesComputerApi(null);
        assertEquals(-1, api.getComputerId());

        api.startup();
        GlassesServerEvents.drainTasksForTest();
        assertTrue(
            ComputerGlassesHosts.all()
                .isEmpty());
        assertNull(GlassesHostRegistry.get(0L));
        assertTrue(api.getMethodNames().length > 0);

        api.shutdown();
        GlassesServerEvents.drainTasksForTest();
        assertTrue(
            ComputerGlassesHosts.all()
                .isEmpty());
        assertFalse(
            api.getHost()
                .isSessionActive());
    }

    private static void onWorker(ThrowingRunnable action) throws Exception {
        final Throwable[] failure = new Throwable[1];
        Thread worker = new Thread(new Runnable() {

            @Override
            public void run() {
                try {
                    action.run();
                } catch (Throwable t) {
                    failure[0] = t;
                }
            }
        }, "ComputerCraft worker");
        worker.start();
        worker.join(5000L);
        if (failure[0] != null) {
            if (failure[0] instanceof Exception) {
                throw (Exception) failure[0];
            }
            throw new AssertionError(failure[0]);
        }
    }

    private static IComputerAccess computer(int computerId) {
        IComputerAccess computer = mock(IComputerAccess.class);
        when(computer.getID()).thenReturn(computerId);
        return computer;
    }

    private static Field serverField() {
        try {
            Field field = MinecraftServer.class.getDeclaredField("mcServer");
            field.setAccessible(true);
            return field;
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("could not resolve MinecraftServer.mcServer", e);
        }
    }

    private static Field channelField() {
        try {
            Field field = GlassesNetwork.class.getDeclaredField("channel");
            field.setAccessible(true);
            return field;
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("could not resolve GlassesNetwork.channel", e);
        }
    }

    private interface ThrowingRunnable {

        void run() throws Exception;
    }
}
