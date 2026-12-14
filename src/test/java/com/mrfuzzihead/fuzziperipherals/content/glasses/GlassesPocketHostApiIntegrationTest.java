package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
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
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.world.World;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mojang.authlib.GameProfile;
import com.mrfuzzihead.fuzziperipherals.api.glasses.ComputerBinding;
import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesHostRegistry;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurface;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesCaptureMessage;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesNetwork;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import dan200.computercraft.api.lua.ILuaAPI;
import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.ILuaTask;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.MethodResult;
import dan200.computercraft.api.peripheral.IComputerAccess;

/** W5b Pocket host selection, factory/duplicate API behavior and W5a surface/message/HUD/capture preservation. */
class GlassesPocketHostApiIntegrationTest {

    private static final int COMPUTER_ID = 31;
    private static final long TERMINAL_ID = 4242L;
    private static final Field CHANNEL_FIELD = channelField();

    private Object originalChannel;

    @BeforeEach
    void setUp() throws Exception {
        originalChannel = CHANNEL_FIELD.get(null);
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
        CHANNEL_FIELD.set(null, originalChannel);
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
    void factoryAndConstructorsSelectPocketOrFixedHostByHolderFamily() {
        GlassesWearers.setSource(Collections::emptyList);
        GlassesComputerApiFactory factory = new GlassesComputerApiFactory();
        GlassesComputerApi fixed = (GlassesComputerApi) factory.create(computer(41));
        assertEquals(
            ComputerGlassesHost.class,
            fixed.getHost()
                .getClass());
        assertFalse(
            Arrays.asList(fixed.getMethodNames())
                .contains("bind"));

        EntityPlayerMP pocketHolder = holder("Alice", 42, 0L, false);
        GlassesWearers.setSource(() -> Collections.singletonList(pocketHolder));
        GlassesComputerApi pocket = (GlassesComputerApi) factory.create(computer(42));
        assertTrue(pocket.getHost() instanceof PocketComputerGlassesHost);
        assertTrue(
            Arrays.asList(pocket.getMethodNames())
                .contains("bind"));
        assertTrue(
            Arrays.asList(pocket.getMethodNames())
                .contains("unbind"));
        assertTrue(
            Arrays.asList(pocket.getMethodNames())
                .contains("isBound"));
        assertEquals(42, pocket.getComputerId());

        GlassesComputerApi explicitFixed = new GlassesComputerApi(computer(42), false);
        assertEquals(
            ComputerGlassesHost.class,
            explicitFixed.getHost()
                .getClass());
        assertFalse(
            Arrays.asList(explicitFixed.getMethodNames())
                .contains("bind"));

        GlassesWearers.setSource(Collections::emptyList);
        GlassesComputerApi explicitPocket = new GlassesComputerApi(computer(43), true);
        assertTrue(explicitPocket.getHost() instanceof PocketComputerGlassesHost);
        assertTrue(
            Arrays.asList(explicitPocket.getMethodNames())
                .contains("bind"));

        GlassesComputerApi nullDefault = new GlassesComputerApi(null);
        assertEquals(-1, nullDefault.getComputerId());
        assertEquals(
            ComputerGlassesHost.class,
            nullDefault.getHost()
                .getClass());
        GlassesComputerApi nullPocket = new GlassesComputerApi(null, true);
        assertEquals(-1, nullPocket.getComputerId());
        assertTrue(nullPocket.getHost() instanceof PocketComputerGlassesHost);
        GlassesComputerApi nullFixed = new GlassesComputerApi(null, false);
        assertEquals(-1, nullFixed.getComputerId());
        assertEquals(
            ComputerGlassesHost.class,
            nullFixed.getHost()
                .getClass());

        ILuaAPI named = factory.create(computer(44));
        assertTrue(named instanceof GlassesComputerApi);
        assertEquals(44, ((GlassesComputerApi) named).getComputerId());
    }

    @Test
    void pocketApiPreservesW5aSurfaceMessagesHudUsersSyncAndCapture() throws Exception {
        EntityPlayerMP holder = holder("Alice", COMPUTER_ID, TERMINAL_ID, true);
        UUID holderId = holder.getUniqueID();
        GlassesWearers.setSource(() -> Collections.singletonList(holder));
        IComputerAccess computer = computer(COMPUTER_ID);
        List<String> events = new ArrayList<>();
        List<Object[]> eventArgs = new ArrayList<>();
        doAnswer(invocation -> {
            events.add(invocation.getArgument(0));
            eventArgs.add(invocation.getArgument(1));
            return null;
        }).when(computer)
            .queueEvent(anyString(), any(Object[].class));

        GlassesComputerApi api = new GlassesComputerApi(computer);
        api.startup();
        GlassesServerEvents.drainTasksForTest();
        assertTrue(api.getHost() instanceof PocketComputerGlassesHost);

        assertEquals("39U", invoke(api, "bind"));
        assertTrue(invokeBoolean(api, "isBound"));
        assertSame(api.getHost(), GlassesHostRegistry.get(TERMINAL_ID));
        assertEquals("39U", invoke(api, "getGuid"));

        Map<?, ?> users = (Map<?, ?>) invoke(api, "getUsers");
        assertEquals(1, users.size());
        Map<?, ?> profile = (Map<?, ?>) users.get(1);
        assertEquals("Alice", profile.get("name"));
        assertEquals(holderId.toString(), profile.get("id"));

        assertNotNull(invoke(api, "getGlobalSurface"));
        Object addedText = invoke(api, "addText", 1.0D, 2.0D, "hello", 0x112233);
        assertNotNull(addedText);
        assertEquals(
            1,
            api.getHost()
                .getGlobalSurface()
                .getAllIds()
                .size());
        assertEquals(
            "hello",
            api.getHost()
                .getGlobalSurface()
                .getById(1)
                .toEntry().text);
        invoke(api, "clear");
        assertTrue(
            api.getHost()
                .getGlobalSurface()
                .getAllIds()
                .isEmpty());

        Object privateSurface = invoke(api, "getPrivateSurface", "Alice");
        assertNotNull(privateSurface);
        GlassesSurface firstPrivateSurface = api.getHost()
            .getPrivateSurface(holder);
        assertNotNull(invoke(api, "getSurfaceByName", "Alice"));
        assertSame(
            firstPrivateSurface,
            api.getHost()
                .getPrivateSurface(holder));
        assertEquals(TERMINAL_ID, firstPrivateSurface.getTerminalId());
        assertEquals(holderId, firstPrivateSurface.getOwner());
        assertNotNull(invoke(api, "getCaptureControl", "Alice"));

        List<IMessage> sent = new ArrayList<>();
        SimpleNetworkWrapper channel = mock(SimpleNetworkWrapper.class);
        doAnswer(invocation -> {
            sent.add(invocation.getArgument(0));
            return null;
        }).when(channel)
            .sendTo(any(IMessage.class), any(EntityPlayerMP.class));
        CHANNEL_FIELD.set(null, channel);
        assertNull(invoke(api, "getResolution", "Alice"));
        assertEquals(1, sent.size(), "an uncached resolution request must be sent through the network");
        sent.clear();
        assertThrows(LuaException.class, () -> invoke(api, "getPrivateSurface", "Ghost"));

        Object messageId = invoke(api, "addMessage", "notice", 0x112233, 0.5D);
        assertTrue(((Number) messageId).intValue() > 0);
        assertEquals(
            1,
            api.getHost()
                .getMessages()
                .size());
        Map<?, ?> messages = (Map<?, ?>) invoke(api, "getMessages");
        assertEquals(1, messages.size());
        Map<?, ?> message = (Map<?, ?>) messages.get(1);
        assertEquals("notice", message.get("text"));
        assertEquals(0x112233, ((Number) message.get("color")).intValue());
        assertEquals(0.5F, ((Number) message.get("alpha")).floatValue());
        invoke(api, "clearMessages");
        assertTrue(
            api.getHost()
                .getMessages()
                .isEmpty());

        invoke(api, "setHudBackground", 0x445566, 0.25D);
        invoke(api, "setHudVisible", true);
        assertEquals(
            0x445566,
            api.getHost()
                .getHudBackground());
        assertEquals(
            0.25F,
            api.getHost()
                .getHudBackgroundAlpha());
        assertTrue(
            api.getHost()
                .isHudVisible());

        invoke(api, "sync");
        assertEquals(5, sent.size(), "sync must send global/private snapshots, messages and both HUD configs");

        events.clear();
        eventArgs.clear();
        GlassesCaptureEvents.resetForTest();
        GlassesCaptureEvents.enqueue(
            holder,
            new GlassesCaptureMessage(TERMINAL_ID, GlassesCaptureMessage.CAPTURE_START, 0, 0, 0, 0, 0, 0));
        GlassesCaptureEvents.drainForTest();
        assertTrue(events.contains("glasses_capture"));
        Object[] captureArgs = eventArgs.get(events.indexOf("glasses_capture"));
        assertEquals("39U", captureArgs[0]);
        assertEquals("Alice", captureArgs[1]);
        assertEquals(holderId.toString(), captureArgs[2]);

        api.shutdown();
        GlassesServerEvents.drainTasksForTest();
        assertNull(ComputerGlassesHosts.get(COMPUTER_ID));
        assertNull(GlassesHostRegistry.get(TERMINAL_ID));
    }

    @Test
    void duplicatePocketApiReplacesTheOldHostAndTheStaleApiCannotReclaimTheBinding() throws Exception {
        EntityPlayerMP holder = holder("Alice", COMPUTER_ID, TERMINAL_ID, true);
        GlassesWearers.setSource(() -> Collections.singletonList(holder));
        IComputerAccess firstComputer = computer(COMPUTER_ID);
        GlassesComputerApi first = new GlassesComputerApi(firstComputer);
        first.startup();
        GlassesServerEvents.drainTasksForTest();
        assertTrue(first.getHost() instanceof PocketComputerGlassesHost);
        assertEquals("39U", invoke(first, "bind"));
        invoke(first, "addMessage", "old", 0xFFFFFF, 1.0D);
        invoke(first, "setHudVisible", true);
        assertEquals(
            1,
            first.getHost()
                .getMessages()
                .size());
        assertTrue(
            first.getHost()
                .hasComputers());

        GlassesComputerApi second = new GlassesComputerApi(computer(COMPUTER_ID));
        second.startup();
        GlassesServerEvents.drainTasksForTest();

        assertTrue(second.getHost() instanceof PocketComputerGlassesHost);
        assertNotSame(first.getHost(), second.getHost());
        assertSame(second.getHost(), ComputerGlassesHosts.get(COMPUTER_ID));
        assertSame(second.getHost(), GlassesHostRegistry.get(TERMINAL_ID));
        assertFalse(
            first.getHost()
                .isSessionActive());
        assertEquals(
            0L,
            first.getHost()
                .getTerminalId());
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

        assertTrue(
            second.getHost()
                .isSessionActive());
        assertEquals(
            1,
            second.getHost()
                .getUsers()
                .size());
        assertEquals(Boolean.TRUE, invoke(second, "isBound"));
        assertEquals(COMPUTER_ID, ComputerBinding.getComputerId(holder.inventory.armorInventory[3]));
        invoke(second, "addMessage", "new", 0x222222, 0.75D);
        assertEquals(
            1,
            second.getHost()
                .getMessages()
                .size());

        first.advance(0.05D);
        first.shutdown();
        GlassesServerEvents.drainTasksForTest();
        assertSame(second.getHost(), ComputerGlassesHosts.get(COMPUTER_ID));
        assertSame(second.getHost(), GlassesHostRegistry.get(TERMINAL_ID));
        assertTrue(
            second.getHost()
                .isSessionActive());
        assertEquals(Boolean.TRUE, invoke(second, "isBound"));

        assertEquals(Boolean.TRUE, invoke(second, "unbind"));
        assertEquals(Boolean.FALSE, invoke(second, "isBound"));
        assertFalse(
            second.getHost()
                .isSessionActive());
        assertNull(GlassesHostRegistry.get(TERMINAL_ID));

        second.shutdown();
        GlassesServerEvents.drainTasksForTest();
        assertNull(ComputerGlassesHosts.get(COMPUTER_ID));
        assertNull(GlassesHostRegistry.get(TERMINAL_ID));
    }

    @Test
    void pocketHostWithoutPocketAdapterOnlyExposesTheW5aSurface() {
        AdapterRegistry.clear();
        AdapterRegistry.register(new GlassesHostAdapter());
        EntityPlayerMP holder = holder("Alice", COMPUTER_ID, TERMINAL_ID, false);
        GlassesWearers.setSource(() -> Collections.singletonList(holder));
        GlassesComputerApi api = new GlassesComputerApi(computer(COMPUTER_ID));
        assertTrue(api.getHost() instanceof PocketComputerGlassesHost);
        for (String method : new String[] { "bind", "unbind", "isBound" }) {
            assertFalse(
                Arrays.asList(api.getMethodNames())
                    .contains(method),
                "the pocket adapter must be registered before " + method + " is exposed");
        }
        for (String method : new String[] { "sync", "getGuid", "getSurface", "addMessage", "setHudVisible" }) {
            assertTrue(
                Arrays.asList(api.getMethodNames())
                    .contains(method),
                "the shared W5a surface must remain available");
        }
    }

    private static Object invoke(GlassesComputerApi api, String method, Object... args) throws Exception {
        int index = Arrays.asList(api.getMethodNames())
            .indexOf(method);
        assertTrue(index >= 0, "missing method " + method);
        return unwrap(api.callMethodResult(context(), index, args));
    }

    private static boolean invokeBoolean(GlassesComputerApi api, String method) throws Exception {
        return Boolean.TRUE.equals(invoke(api, method));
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

    private static EntityPlayerMP holder(String name, int computerId, long terminalId, boolean worn) {
        EntityPlayerMP player = mock(EntityPlayerMP.class);
        player.inventory = new InventoryPlayer(player);
        player.worldObj = mock(World.class);
        player.playerNetServerHandler = mock(NetHandlerPlayServer.class);
        UUID uuid = UUID.randomUUID();
        when(player.getUniqueID()).thenReturn(uuid);
        when(player.getCommandSenderName()).thenReturn(name);
        when(player.getGameProfile()).thenReturn(new GameProfile(uuid, name));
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

    private static Field channelField() {
        try {
            Field field = GlassesNetwork.class.getDeclaredField("channel");
            field.setAccessible(true);
            return field;
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("could not resolve GlassesNetwork.channel", e);
        }
    }
}
