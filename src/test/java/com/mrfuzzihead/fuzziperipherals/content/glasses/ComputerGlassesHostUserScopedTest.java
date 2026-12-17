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
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.World;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.api.glasses.ComputerBinding;
import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesHostRegistry;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurface;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesNetwork;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesResolutionReplyMessage;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IComputerAccess;

/** Host-level authorization, user-scoped adapter calls, event dispatch and teardown for ComputerGlassesHost. */
class ComputerGlassesHostUserScopedTest {

    private final GlassesHostAdapter adapter = new GlassesHostAdapter();

    @AfterEach
    void reset() {
        GlassesWearers.reset();
        GlassesSlots.setActive(null);
        GlassesHostRegistry.clear();
        ComputerGlassesHosts.clear();
        GlassesResolutionCache.clearAll();
        GlassesServerEvents.reset();
    }

    @Test
    void acceptsUserRequiresAnActiveSessionAndAMatchingLiveBinding() {
        EntityPlayerMP wearer = wearer("Alice", 7, 99L);
        GlassesWearers.setSource(() -> Collections.singletonList(wearer));
        ComputerGlassesHost host = new ComputerGlassesHost(7);

        assertFalse(host.acceptsUser(wearer), "no session is active before refresh");
        host.refresh();
        assertTrue(host.acceptsUser(wearer));

        TerminalId.set(GlassesSlots.worn(wearer), 100L);
        assertFalse(host.acceptsUser(wearer), "stale binding must not be accepted before refresh");
        host.refresh();
        assertTrue(host.acceptsUser(wearer), "refresh adopts the new terminal");

        ComputerBinding.clear(GlassesSlots.worn(wearer));
        assertFalse(host.acceptsUser(wearer));
        assertFalse(host.acceptsUser(null));
    }

    @Test
    void acceptsUserMatchesTheSameUuidOnAnotherPlayerInstance() {
        EntityPlayerMP listed = wearer("Alice", 7, 99L);
        EntityPlayerMP sameIdentity = wearer("Alice", 7, 99L);
        UUID listedId = listed.getUniqueID();
        when(sameIdentity.getUniqueID()).thenReturn(listedId);
        GlassesWearers.setSource(() -> Collections.singletonList(listed));
        ComputerGlassesHost host = new ComputerGlassesHost(7);
        host.refresh();

        assertTrue(host.acceptsUser(listed));
        assertTrue(host.acceptsUser(sameIdentity));

        EntityPlayerMP unlisted = wearer("Bob", 7, 99L);
        assertFalse(host.acceptsUser(unlisted));
    }

    @Test
    void userScopedAdapterCallsResolveTheLiveHostAndScopePrivateSurfaces() throws Exception {
        EntityPlayerMP alice = wearer("Alice", 7, 99L);
        EntityPlayerMP bob = wearer("Bob", 7, 99L);
        GlassesWearers.setSource(() -> Arrays.asList(alice, bob));
        ComputerGlassesHost host = new ComputerGlassesHost(7);
        host.refresh();

        GlassesSurface alicePrivate = adapter.getPrivateSurface(host, "Alice");
        GlassesSurface bobPrivate = adapter.getSurfaceByName(host, "Bob");
        assertNotNull(alicePrivate);
        assertNotNull(bobPrivate);
        assertNotSame(alicePrivate, bobPrivate);
        assertSame(host.getPrivateSurface(alice), alicePrivate);
        assertSame(host.getPrivateSurface(bob), bobPrivate);
        assertEquals(99L, alicePrivate.getTerminalId());
        assertEquals(alice.getUniqueID(), alicePrivate.getOwner());
        assertEquals(bob.getUniqueID(), bobPrivate.getOwner());

        List<GlassesSurface> aliceSurfaces = host.getSurfaces(alice);
        assertEquals(2, aliceSurfaces.size());
        assertSame(host.getGlobalSurface(), aliceSurfaces.get(0));
        assertSame(alicePrivate, aliceSurfaces.get(1));
        assertEquals(
            2,
            host.getUsers()
                .size());
    }

    @Test
    void adapterRejectsUnknownUnlinkedOrNullUserNames() {
        EntityPlayerMP alice = wearer("Alice", 7, 99L);
        EntityPlayerMP onlineStranger = wearer("Bob", 8, 99L);
        GlassesWearers.setSource(() -> Arrays.asList(alice, onlineStranger));
        ComputerGlassesHost host = new ComputerGlassesHost(7);
        host.refresh();

        assertThrows(LuaException.class, () -> adapter.getPrivateSurface(host, "Bob"));
        assertThrows(LuaException.class, () -> adapter.getPrivateSurface(host, "Ghost"));
        assertThrows(LuaException.class, () -> adapter.getPrivateSurface(host, null));
        assertThrows(LuaException.class, () -> adapter.getCaptureControl(host, "Bob"));
        assertThrows(LuaException.class, () -> adapter.getResolution(host, "Bob"));
        assertThrows(LuaException.class, () -> adapter.waitForResolution(host, "Bob"));
    }

    @Test
    void getCaptureControlAndGetResolutionUseTheResolvedHostTerminal() throws Exception {
        EntityPlayerMP alice = wearer("Alice", 7, 99L);
        GlassesWearers.setSource(() -> Collections.singletonList(alice));
        ComputerGlassesHost host = new ComputerGlassesHost(7);
        host.refresh();

        GlassesCaptureControl control = adapter.getCaptureControl(host, "Alice");
        assertNotNull(control);
        assertNull(adapter.getResolution(host, "Alice"), "an uncached resolution is requested, not returned");
        assertEquals(
            GlassesResolutionCache.Result.ACCEPTED,
            GlassesResolutionCache.accept(alice, new GlassesResolutionReplyMessage(99L, 0, 427, 240)));

        Map<Object, Object> resolution = adapter.getResolution(host, "Alice");
        assertNotNull(resolution);
        assertEquals(427, ((Number) resolution.get("width")).intValue());
        assertEquals(240, ((Number) resolution.get("height")).intValue());
    }

    @Test
    void adapterGetUsersExposesGameProfilesAndSyncRefreshesBeforeDispatch() throws Exception {
        EntityPlayerMP alice = wearer("Alice", 7, 99L);
        alice.playerNetServerHandler = mock(net.minecraft.network.NetHandlerPlayServer.class);
        UUID aliceId = alice.getUniqueID();
        when(alice.getGameProfile()).thenReturn(new com.mojang.authlib.GameProfile(aliceId, "Alice"));
        GlassesWearers.setSource(() -> Collections.singletonList(alice));
        ComputerGlassesHost host = new ComputerGlassesHost(7);

        List<com.mojang.authlib.GameProfile> users = adapter.getUsers(host);
        assertEquals(1, users.size());
        assertEquals(
            "Alice",
            users.get(0)
                .getName());
        assertEquals(99L, host.getTerminalId());

        Field channelField = networkChannelField();
        Object original = channelField.get(null);
        SimpleNetworkWrapper channel = mock(SimpleNetworkWrapper.class);
        List<IMessage> sent = new ArrayList<>();
        doAnswer(invocation -> {
            sent.add(invocation.getArgument(0));
            return null;
        }).when(channel)
            .sendTo(any(IMessage.class), any(EntityPlayerMP.class));
        channelField.set(null, channel);
        try {
            adapter.sync(host);
        } finally {
            channelField.set(null, original);
        }
        assertEquals(5, sent.size(), "sync sends global/private snapshots, messages and both HUD configs");
    }

    @Test
    void computerAttachEventsInputDispatchAndFailureIsolation() throws Exception {
        EntityPlayerMP alice = wearer("Alice", 7, 99L);
        GlassesWearers.setSource(() -> Collections.singletonList(alice));
        ComputerGlassesHost host = new ComputerGlassesHost(7);
        host.refresh();
        IComputerAccess good = mock(IComputerAccess.class);
        IComputerAccess broken = mock(IComputerAccess.class);
        org.mockito.Mockito.doThrow(new RuntimeException("detached"))
            .when(broken)
            .queueEvent(any(String.class), any(Object[].class));
        List<String> goodEventNames = new ArrayList<>();
        List<Object[]> goodEventArgs = new ArrayList<>();
        doAnswer(invocation -> {
            goodEventNames.add(invocation.getArgument(0));
            goodEventArgs.add(invocation.getArgument(1));
            return null;
        }).when(good)
            .queueEvent(any(String.class), any(Object[].class));

        host.addComputer(good);
        assertEquals(1, goodEventNames.size(), "addComputer emits a glasses_attach for existing wearers");
        assertEquals("glasses_attach", goodEventNames.get(0));
        Object[] attachArgs = goodEventArgs.get(0);
        assertEquals(TerminalId.format(99L), attachArgs[0]);
        assertEquals("Alice", attachArgs[1]);
        assertEquals(
            alice.getUniqueID()
                .toString(),
            attachArgs[2]);
        host.addComputer(broken);
        host.addComputer(null);
        assertTrue(host.hasComputers());
        assertEquals(2, host.computerCount());

        goodEventNames.clear();
        goodEventArgs.clear();
        host.queueInput("glasses_key_down", new Object[] { "arg" });
        assertEquals(1, goodEventNames.size());
        assertEquals("glasses_key_down", goodEventNames.get(0));
        assertEquals("arg", goodEventArgs.get(0)[0]);

        host.removeComputer(broken);
        host.removeComputer(null);
        assertEquals(1, host.computerCount());
        goodEventNames.clear();
        host.queueInput("glasses_key_up", new Object[] { "arg2" });
        assertEquals(1, goodEventNames.size());
        assertEquals("glasses_key_up", goodEventNames.get(0));
    }

    @Test
    void wearerReattachReRegistersAndPreservesPrivateSurfaceMessagesHudAndRevision() throws Exception {
        EntityPlayerMP alice = wearer("Alice", 7, 99L);
        GlassesWearers.setSource(() -> Collections.singletonList(alice));
        ComputerGlassesHost host = new ComputerGlassesHost(7);
        host.refresh();
        host.getGlobalSurface()
            .addText(1, 1, "global", null);
        GlassesSurface privateSurface = host.getPrivateSurface(alice);
        privateSurface.addText(2, 2, "private", null);
        host.addMessage("msg", 0x112233, 0.5F);
        host.setHudBackground(0x445566, 0.5F);
        host.setHudVisible(true);
        assertSame(host, GlassesHostRegistry.get(99L));

        GlassesWearers.setSource(Collections::emptyList);
        host.refresh();

        assertTrue(host.isSessionActive());
        assertEquals(99L, host.getTerminalId());
        assertNull(GlassesHostRegistry.get(99L), "an absent wearer must not keep the terminal claimed");
        assertTrue(
            host.getUsers()
                .isEmpty());
        assertFalse(host.acceptsUser(alice));
        assertEquals(
            1,
            host.getMessages()
                .size());
        assertEquals(0x445566, host.getHudBackground());
        assertTrue(host.isHudVisible());
        assertEquals(
            1,
            host.getGlobalSurface()
                .getAllIds()
                .size());
        assertEquals(
            1,
            privateSurface.getAllIds()
                .size());
        assertSame(privateSurface, host.getPrivateSurface(alice));

        GlassesWearers.setSource(() -> Collections.singletonList(alice));
        host.refresh();

        assertSame(host, GlassesHostRegistry.get(99L));
        assertTrue(host.acceptsUser(alice));
        assertEquals(
            1,
            host.getMessages()
                .size());
        assertEquals(0x445566, host.getHudBackground());
        assertTrue(host.isHudVisible());
        assertSame(privateSurface, host.getPrivateSurface(alice));
        assertEquals(
            1,
            privateSurface.getAllIds()
                .size());
    }

    @Test
    void userEventsResetPassiveHudButPreserveSurfaces() throws Exception {
        EntityPlayerMP alice = wearer("Alice", 7, 99L);
        GlassesWearers.setSource(() -> Collections.singletonList(alice));
        ComputerGlassesHost host = new ComputerGlassesHost(7);
        host.refresh();
        host.getGlobalSurface()
            .addText(1, 1, "keep", null);
        GlassesSurface privateSurface = host.getPrivateSurface(alice);
        privateSurface.addText(2, 2, "keep-private", null);
        host.addMessage("msg", 0x112233, 0.5F);
        host.setHudBackground(0x445566, 0.5F);
        host.setHudVisible(true);
        IComputerAccess computer = mock(IComputerAccess.class);
        host.addComputer(computer);
        List<Object[]> events = new ArrayList<>();
        doAnswer(invocation -> {
            events.add(invocation.getArguments());
            return null;
        }).when(computer)
            .queueEvent(any(String.class), any(Object[].class));

        host.onUserAttached(alice);
        assertEquals(1, events.size());
        assertEquals("glasses_attach", events.get(0)[0]);

        host.onUserDetached(alice);
        assertEquals(2, events.size());
        assertEquals("glasses_detach", events.get(1)[0]);
        assertTrue(
            host.getMessages()
                .isEmpty());
        assertEquals(0, host.getHudBackground());
        assertFalse(host.isHudVisible());
        assertEquals(
            1,
            host.getGlobalSurface()
                .getAllIds()
                .size());
        assertEquals(
            1,
            host.getPrivateSurface(alice)
                .getAllIds()
                .size());

        host.addMessage("again", 0x112233, 0.5F);
        host.setHudVisible(true);
        host.onUserDimensionChanged(alice);
        assertTrue(
            host.getMessages()
                .isEmpty());
        assertFalse(host.isHudVisible());
        assertEquals(
            1,
            host.getGlobalSurface()
                .getAllIds()
                .size());
        assertEquals(
            1,
            host.getPrivateSurface(alice)
                .getAllIds()
                .size());
    }

    @Test
    void addMessageUsesTheServerTickCounterAndZeroWhenNoServerExists() throws Exception {
        GlassesWearers.setSource(() -> Collections.singletonList(wearer("Alice", 7, 99L)));
        ComputerGlassesHost host = new ComputerGlassesHost(7);
        host.refresh();

        host.addMessage("no-server", 0xFFFFFF, 1.0F);
        assertEquals(
            0,
            host.getMessages()
                .get(0).createdTick);

        Field serverField = MinecraftServer.class.getDeclaredField("mcServer");
        serverField.setAccessible(true);
        Object original = serverField.get(null);
        MinecraftServer server = mock(MinecraftServer.class);
        when(server.getTickCounter()).thenReturn(0x80000005);
        serverField.set(null, server);
        try {
            host.addMessage("with-server", 0xFFFFFF, 1.0F);
        } finally {
            serverField.set(null, original);
        }
        assertEquals(
            5,
            host.getMessages()
                .get(1).createdTick);
    }

    @Test
    void deactivateClearsSessionStateResolutionCacheAndComputerHandles() throws Exception {
        EntityPlayerMP alice = wearer("Alice", 7, 99L);
        GlassesWearers.setSource(() -> Collections.singletonList(alice));
        ComputerGlassesHost host = new ComputerGlassesHost(7);
        host.activate();
        GlassesServerEvents.drainTasksForTest();
        IComputerAccess computer = mock(IComputerAccess.class);
        host.addComputer(computer);
        host.getGlobalSurface()
            .addText(1, 1, "global", null);
        host.getPrivateSurface(alice)
            .addText(2, 2, "private", null);
        host.addMessage("msg", 0x112233, 0.5F);
        host.setHudBackground(0x445566, 0.5F);
        host.setHudVisible(true);
        assertEquals(
            GlassesResolutionCache.Result.ACCEPTED,
            GlassesResolutionCache.accept(alice, new GlassesResolutionReplyMessage(99L, 0, 427, 240)));

        host.deactivate();
        GlassesServerEvents.drainTasksForTest();

        assertFalse(host.isSessionActive());
        assertEquals(0L, host.getTerminalId());
        assertNull(ComputerGlassesHosts.get(7));
        assertNull(GlassesHostRegistry.get(99L));
        assertNull(GlassesResolutionCache.get(alice, 99L));
        assertFalse(host.hasComputers());
        assertEquals(0, host.computerCount());
        assertTrue(
            host.getMessages()
                .isEmpty());
        assertEquals(0, host.getHudBackground());
        assertEquals(0.0F, host.getHudBackgroundAlpha());
        assertFalse(host.isHudVisible());
        assertTrue(
            host.getGlobalSurface()
                .getAllIds()
                .isEmpty());
        assertTrue(
            host.getPrivateSurface(alice)
                .getAllIds()
                .isEmpty());

        host.deactivate();
        GlassesServerEvents.drainTasksForTest();
        assertNull(ComputerGlassesHosts.get(7));
    }

    @Test
    void replacingAHostForTheSameComputerIdClearsTheOldHostStateAndHandle() throws Exception {
        EntityPlayerMP alice = wearer("Alice", 7, 99L);
        GlassesWearers.setSource(() -> Collections.singletonList(alice));
        ComputerGlassesHost stale = new ComputerGlassesHost(7);
        stale.activate();
        GlassesServerEvents.drainTasksForTest();
        stale.addComputer(mock(IComputerAccess.class));
        stale.getGlobalSurface()
            .addText(1, 1, "stale", null);
        stale.addMessage("stale", 0xFFFFFF, 1.0F);
        stale.setHudVisible(true);
        assertEquals(
            GlassesResolutionCache.Result.ACCEPTED,
            GlassesResolutionCache.accept(alice, new GlassesResolutionReplyMessage(99L, 0, 427, 240)));

        ComputerGlassesHost fresh = new ComputerGlassesHost(7);
        ComputerGlassesHosts.register(fresh);
        fresh.refresh();

        assertSame(fresh, ComputerGlassesHosts.get(7));
        assertSame(fresh, GlassesHostRegistry.get(99L));
        assertFalse(stale.isSessionActive());
        assertFalse(stale.hasComputers());
        assertEquals(0, stale.computerCount());
        assertTrue(
            stale.getMessages()
                .isEmpty());
        assertFalse(stale.isHudVisible());
        assertTrue(
            stale.getGlobalSurface()
                .getAllIds()
                .isEmpty());
        assertNull(GlassesResolutionCache.get(alice, 99L));
        assertTrue(fresh.isSessionActive());
    }

    private static EntityPlayerMP wearer(String name, int computerId, long terminalId) {
        EntityPlayerMP player = mock(EntityPlayerMP.class);
        player.inventory = new InventoryPlayer(player);
        player.worldObj = mock(World.class);
        when(player.getUniqueID()).thenReturn(UUID.randomUUID());
        when(player.getCommandSenderName()).thenReturn(name);
        ItemStack stack = new ItemStack(new ItemGlasses());
        ComputerBinding.bind(stack, computerId);
        TerminalId.set(stack, terminalId);
        player.inventory.armorInventory[3] = stack;
        return player;
    }

    private static Field networkChannelField() {
        try {
            Field field = GlassesNetwork.class.getDeclaredField("channel");
            field.setAccessible(true);
            return field;
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("could not resolve GlassesNetwork.channel", e);
        }
    }
}
