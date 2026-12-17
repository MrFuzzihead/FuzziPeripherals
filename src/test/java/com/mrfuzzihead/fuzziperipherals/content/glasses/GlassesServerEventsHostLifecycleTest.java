package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.AdditionalMatchers.aryEq;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.management.ServerConfigurationManager;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.api.glasses.ComputerBinding;
import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesHostRegistry;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesCaptureMessage;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesClearMessage;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesHudConfigMessage;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesMessageSnapshotMessage;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesNetwork;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesResolutionReplyMessage;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesTypedSnapshotMessage;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.shared.pocket.items.ItemPocketComputer;

/** W5a server-tick authorization, rebinding, snapshot and detach/reattach coverage for computer hosts. */
class GlassesServerEventsHostLifecycleTest {

    private static final Field SERVER_FIELD = mcServerField();
    private static final Field CHANNEL_FIELD = channelField();

    private Object originalServer;
    private Object originalChannel;

    @BeforeEach
    void captureStatics() throws Exception {
        originalServer = SERVER_FIELD.get(null);
        originalChannel = CHANNEL_FIELD.get(null);
    }

    @AfterEach
    void cleanup() throws Exception {
        SERVER_FIELD.set(null, originalServer);
        CHANNEL_FIELD.set(null, originalChannel);
        GlassesServerEvents.reset();
        GlassesCaptureEvents.resetForTest();
        GlassesResolutionEvents.resetForTest();
        GlassesWearers.reset();
        GlassesSlots.setActive(null);
        GlassesHostRegistry.clear();
        ComputerGlassesHosts.clear();
        GlassesResolutionCache.clearAll();
    }

    @Test
    void pocketComputerReattachResolvesUnregisteredHostFromBindingAndResendsSnapshot() throws Exception {
        EntityPlayerMP alice = player("Alice", 7, 99L, 0);
        ItemStack glasses = alice.inventory.armorInventory[3];
        alice.inventory.mainInventory[0] = pocket(7);
        installServer(alice);
        RecordingChannel channel = installChannel();
        PocketComputerGlassesHost host = new PocketComputerGlassesHost(7);
        GlassesServerEvents.drainTasksForTest();
        host.activate();
        GlassesServerEvents.drainTasksForTest();
        GlassesServerEvents.tick();
        assertSame(host, GlassesHostRegistry.get(99L));
        clearInvocations();
        channel.clear();

        // Remove the glasses into inventory (still carried) and let computer API ticks refresh the host.
        alice.inventory.armorInventory[3] = null;
        alice.inventory.mainInventory[1] = glasses;
        host.refresh();
        GlassesServerEvents.drainTasksForTest();
        GlassesServerEvents.tick();
        assertNull(GlassesHostRegistry.get(99L));
        assertTrue(host.isSessionActive());
        channel.clear();

        // Re-equip. Only the global server tick resolves the host; no Lua/API call is made.
        alice.inventory.mainInventory[1] = null;
        alice.inventory.armorInventory[3] = glasses;
        GlassesServerEvents.tick();
        assertSame(host, GlassesHostRegistry.get(99L));
        assertFalse(
            channel.sentTo(alice, GlassesTypedSnapshotMessage.class)
                .isEmpty());
        assertTrue(
            channel.sentTo(alice, GlassesClearMessage.class)
                .isEmpty());
        host.deactivate();
        GlassesServerEvents.drainTasksForTest();
    }

    private static ItemStack pocket(int computerId) {
        ItemStack stack = new ItemStack(new ItemPocketComputer());
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("computerID", computerId);
        stack.setTagCompound(tag);
        return stack;
    }

    @Test
    void wearerReattachPreservesSurfaceWhileDetachResetsPassiveHudAndClientOverlay() throws Exception {
        EntityPlayerMP alice = player("Alice", 7, 99L, 0);
        ItemStack glasses = GlassesSlots.worn(alice);
        GlassesWearers.setSource(() -> Collections.singletonList(alice));
        ComputerGlassesHost host = new ComputerGlassesHost(7);
        host.refresh();
        IComputerAccess computer = mock(IComputerAccess.class);
        host.addComputer(computer);
        clearInvocations(computer);
        int surfaceId = host.getGlobalSurface()
            .addText(1, 1, "persistent", null)
            .getId();
        host.addMessage("notice", 0x112233, 0.5F);
        host.setHudBackground(0x445566, 0.5F);
        host.setHudVisible(true);
        installServer(alice);
        RecordingChannel channel = installChannel();

        GlassesServerEvents.tick();

        String terminal = TerminalId.format(99L);
        String uuid = alice.getUniqueID()
            .toString();
        verify(computer).queueEvent(eq("glasses_attach"), aryEq(new Object[] { terminal, "Alice", uuid }));
        List<GlassesTypedSnapshotMessage> snapshots = channel.sentTo(alice, GlassesTypedSnapshotMessage.class);
        assertFalse(snapshots.isEmpty());
        assertEquals(
            99L,
            snapshots.get(0)
                .getTerminalId());
        List<GlassesMessageSnapshotMessage> messageSnapshots = channel
            .sentTo(alice, GlassesMessageSnapshotMessage.class);
        assertEquals(
            1,
            messageSnapshots.get(messageSnapshots.size() - 1)
                .getMessages()
                .size());
        assertTrue(
            values(channel, alice, GlassesHudConfigMessage.class, GlassesHudConfigMessage.VISIBLE).stream()
                .anyMatch(message -> message.getValue() == 1));

        clearInvocations(computer);
        channel.clear();
        alice.inventory.armorInventory[3] = null;
        GlassesWearers.setSource(Collections::emptyList);
        host.refresh();
        GlassesServerEvents.drainTasksForTest();

        assertTrue(host.isSessionActive(), "wearer absence keeps the server-side session alive");
        assertNull(GlassesHostRegistry.get(99L));
        assertEquals(
            surfaceId,
            host.getGlobalSurface()
                .getAllIds()
                .get(0));
        assertEquals(
            1,
            host.getMessages()
                .size());

        GlassesServerEvents.tick();

        verify(computer).queueEvent(eq("glasses_detach"), aryEq(new Object[] { terminal, "Alice", uuid }));
        verify(computer, never()).queueEvent(eq("glasses_attach"), any(Object[].class));
        List<GlassesClearMessage> clears = channel.sentTo(alice, GlassesClearMessage.class);
        assertEquals(1, clears.size());
        assertEquals(
            99L,
            clears.get(0)
                .getTerminalId());
        assertTrue(
            host.getMessages()
                .isEmpty());
        assertFalse(host.isHudVisible());
        assertEquals(0, host.getHudBackground());
        assertEquals(
            surfaceId,
            host.getGlobalSurface()
                .getAllIds()
                .get(0),
            "surface content survives the detach for the next attach");

        clearInvocations(computer);
        channel.clear();
        alice.inventory.armorInventory[3] = glasses;
        GlassesWearers.setSource(() -> Collections.singletonList(alice));
        // The JUnit thread is not the server thread, so the binding lookup queues the host refresh; the second
        // server tick observes the reattached user and sends the attach/snapshot.
        GlassesServerEvents.tick();
        GlassesServerEvents.tick();
        assertSame(host, GlassesHostRegistry.get(99L));

        verify(computer).queueEvent(eq("glasses_attach"), aryEq(new Object[] { terminal, "Alice", uuid }));
        assertTrue(
            channel.sentTo(alice, GlassesClearMessage.class)
                .isEmpty());
        List<GlassesMessageSnapshotMessage> reattachMessages = channel
            .sentTo(alice, GlassesMessageSnapshotMessage.class);
        assertFalse(reattachMessages.isEmpty());
        assertTrue(
            reattachMessages.get(reattachMessages.size() - 1)
                .getMessages()
                .isEmpty(),
            "detach cleared the passive message queue before reattach");
        List<GlassesHudConfigMessage> visibleConfigs = values(
            channel,
            alice,
            GlassesHudConfigMessage.class,
            GlassesHudConfigMessage.VISIBLE);
        assertFalse(visibleConfigs.isEmpty());
        assertEquals(
            0,
            visibleConfigs.get(visibleConfigs.size() - 1)
                .getValue(),
            "reattach resends the reset hidden HUD");
        assertEquals(
            surfaceId,
            host.getGlobalSurface()
                .getAllIds()
                .get(0));
    }

    @Test
    void rebindSameTerminalFromComputerAToBDetachesOldHostThenSnapshotsNewHost() throws Exception {
        EntityPlayerMP alice = player("Alice", 7, 99L, 0);
        GlassesWearers.setSource(() -> Collections.singletonList(alice));
        ComputerGlassesHost hostA = new ComputerGlassesHost(7);
        ComputerGlassesHost hostB = new ComputerGlassesHost(8);
        IComputerAccess computerA = mock(IComputerAccess.class);
        IComputerAccess computerB = mock(IComputerAccess.class);
        hostA.refresh();
        hostA.addComputer(computerA);
        hostA.getGlobalSurface()
            .addText(1, 1, "old", null);
        hostB.addComputer(computerB);
        clearInvocations(computerA, computerB);
        installServer(alice);
        RecordingChannel channel = installChannel();

        GlassesServerEvents.tick();
        verify(computerA).queueEvent(eq("glasses_attach"), any(Object[].class));
        clearInvocations(computerA, computerB);
        channel.clear();
        assertEquals(
            GlassesResolutionCache.Result.ACCEPTED,
            GlassesResolutionCache.accept(alice, new GlassesResolutionReplyMessage(99L, 0, 427, 240)));
        assertNotNull(GlassesResolutionCache.get(alice, 99L));

        ItemStack worn = GlassesSlots.worn(alice);
        ComputerBinding.bind(worn, 8);
        assertEquals(99L, TerminalId.get(worn), "rebinding keeps the terminal id");
        hostA.requestRefresh();
        hostB.activate();

        GlassesServerEvents.tick();

        String terminal = TerminalId.format(99L);
        String uuid = alice.getUniqueID()
            .toString();
        verify(computerA).queueEvent(eq("glasses_detach"), aryEq(new Object[] { terminal, "Alice", uuid }));
        verify(computerA, never()).queueEvent(eq("glasses_attach"), any(Object[].class));
        verify(computerB, never()).queueEvent(eq("glasses_attach"), any(Object[].class));
        List<GlassesClearMessage> clears = channel.sentTo(alice, GlassesClearMessage.class);
        assertEquals(1, clears.size());
        assertEquals(
            99L,
            clears.get(0)
                .getTerminalId());
        assertNull(GlassesResolutionCache.get(alice, 99L));
        assertSame(hostB, GlassesHostRegistry.get(99L));
        assertTrue(hostB.isSessionActive());
        assertEquals(99L, hostB.getTerminalId());
        assertTrue(
            hostB.getGlobalSurface()
                .getAllIds()
                .isEmpty(),
            "the new host starts a fresh session instead of inheriting old content");

        clearInvocations(computerA, computerB);
        channel.clear();
        GlassesServerEvents.tick();

        verify(computerB).queueEvent(eq("glasses_attach"), aryEq(new Object[] { terminal, "Alice", uuid }));
        verify(computerA, never()).queueEvent(eq("glasses_attach"), any(Object[].class));
        List<GlassesTypedSnapshotMessage> snapshots = channel.sentTo(alice, GlassesTypedSnapshotMessage.class);
        assertFalse(snapshots.isEmpty());
        assertEquals(
            99L,
            snapshots.get(0)
                .getTerminalId());
        assertSame(hostB, GlassesHostRegistry.get(99L));
    }

    @Test
    void copiedGlassesAreDeniedSnapshotsInputAndResolutionFromTheOriginalHost() {
        EntityPlayerMP alice = player("Alice", 7, 99L, 0);
        EntityPlayerMP bob = player("Bob", 8, 99L, 0);
        GlassesWearers.setSource(() -> Arrays.asList(alice, bob));
        ComputerGlassesHost hostA = new ComputerGlassesHost(7);
        ComputerGlassesHost hostB = new ComputerGlassesHost(8);
        IComputerAccess computerA = mock(IComputerAccess.class);
        IComputerAccess computerB = mock(IComputerAccess.class);
        hostA.refresh();
        hostB.refresh();
        hostA.addComputer(computerA);
        hostB.addComputer(computerB);
        clearInvocations(computerA, computerB);
        installServer(alice, bob);
        RecordingChannel channel = installChannel();

        GlassesServerEvents.tick();

        String terminal = TerminalId.format(99L);
        String aliceUuid = alice.getUniqueID()
            .toString();
        String bobUuid = bob.getUniqueID()
            .toString();
        verify(computerA).queueEvent(eq("glasses_attach"), aryEq(new Object[] { terminal, "Alice", aliceUuid }));
        verify(computerA, never()).queueEvent(eq("glasses_attach"), aryEq(new Object[] { terminal, "Bob", bobUuid }));
        verify(computerB, never()).queueEvent(eq("glasses_attach"), any(Object[].class));
        assertFalse(
            channel.sentTo(alice)
                .isEmpty());
        assertTrue(
            channel.sentTo(bob)
                .isEmpty(),
            "a copied terminal owner must not receive the original host's snapshots");
        assertEquals(
            1,
            hostA.getUsers()
                .size());
        assertSame(
            alice,
            hostA.getUsers()
                .get(0));

        GlassesCaptureEvents.resetForTest();
        clearInvocations(computerA, computerB);
        GlassesCaptureEvents
            .enqueue(bob, new GlassesCaptureMessage(99L, GlassesCaptureMessage.KEY_DOWN, 30, 97, 0, 0, 0, 0));
        GlassesCaptureEvents.drainForTest();
        verify(computerA, never()).queueEvent(eq("glasses_key_down"), any(Object[].class));
        verify(computerB, never()).queueEvent(eq("glasses_key_down"), any(Object[].class));

        GlassesCaptureEvents
            .enqueue(alice, new GlassesCaptureMessage(99L, GlassesCaptureMessage.KEY_DOWN, 30, 97, 0, 0, 0, 0));
        GlassesCaptureEvents.drainForTest();
        verify(computerA).queueEvent(eq("glasses_key_down"), any(Object[].class));
        verify(computerB, never()).queueEvent(eq("glasses_key_down"), any(Object[].class));

        GlassesResolutionEvents.resetForTest();
        clearInvocations(computerA, computerB);
        GlassesResolutionEvents.enqueue(bob, new GlassesResolutionReplyMessage(99L, 0, 427, 240));
        assertEquals(0, GlassesResolutionEvents.drainForTest());
        assertNull(GlassesResolutionCache.get(bob, 99L));
        verify(computerA, never()).queueEvent(eq("glasses_resolution"), any(Object[].class));
        verify(computerB, never()).queueEvent(eq("glasses_resolution"), any(Object[].class));

        GlassesResolutionEvents.enqueue(alice, new GlassesResolutionReplyMessage(99L, 0, 800, 600));
        assertEquals(1, GlassesResolutionEvents.drainForTest());
        assertNotNull(GlassesResolutionCache.get(alice, 99L));
        verify(computerA).queueEvent(eq("glasses_resolution"), any(Object[].class));
        verify(computerB, never()).queueEvent(eq("glasses_resolution"), any(Object[].class));
    }

    @Test
    void dimensionChangeResetsPassiveHudClearsResolutionAndResnapshotsTheSameSurface() throws Exception {
        EntityPlayerMP alice = player("Alice", 7, 99L, 0);
        GlassesWearers.setSource(() -> Collections.singletonList(alice));
        ComputerGlassesHost host = new ComputerGlassesHost(7);
        host.refresh();
        IComputerAccess computer = mock(IComputerAccess.class);
        host.addComputer(computer);
        clearInvocations(computer);
        int surfaceId = host.getGlobalSurface()
            .addText(1, 1, "kept", null)
            .getId();
        host.addMessage("notice", 0xFFFFFF, 1.0F);
        host.setHudBackground(0x112233, 0.5F);
        host.setHudVisible(true);
        assertEquals(
            GlassesResolutionCache.Result.ACCEPTED,
            GlassesResolutionCache.accept(alice, new GlassesResolutionReplyMessage(99L, 0, 427, 240)));
        installServer(alice);
        RecordingChannel channel = installChannel();
        GlassesServerEvents.tick();
        clearInvocations(computer);
        channel.clear();

        alice.worldObj = world(-1);
        GlassesServerEvents.tick();

        verify(computer, never()).queueEvent(eq("glasses_detach"), any(Object[].class));
        verify(computer, never()).queueEvent(eq("glasses_attach"), any(Object[].class));
        List<GlassesClearMessage> clears = channel.sentTo(alice, GlassesClearMessage.class);
        assertEquals(1, clears.size());
        assertEquals(
            99L,
            clears.get(0)
                .getTerminalId());
        assertNull(GlassesResolutionCache.get(alice, 99L));
        assertTrue(
            host.getMessages()
                .isEmpty());
        assertFalse(host.isHudVisible());
        assertEquals(0, host.getHudBackground());
        assertEquals(
            surfaceId,
            host.getGlobalSurface()
                .getAllIds()
                .get(0));
        List<GlassesMessageSnapshotMessage> messageSnapshots = channel
            .sentTo(alice, GlassesMessageSnapshotMessage.class);
        assertFalse(messageSnapshots.isEmpty());
        assertTrue(
            messageSnapshots.get(messageSnapshots.size() - 1)
                .getMessages()
                .isEmpty());
        assertFalse(
            channel.sentTo(alice, GlassesTypedSnapshotMessage.class)
                .isEmpty());
    }

    @Test
    void offlinePlayerDetachClearsResolutionWithoutAClearPacketAndRemovesTracking() throws Exception {
        EntityPlayerMP alice = player("Alice", 7, 99L, 0);
        GlassesWearers.setSource(() -> Collections.singletonList(alice));
        ComputerGlassesHost host = new ComputerGlassesHost(7);
        host.refresh();
        IComputerAccess computer = mock(IComputerAccess.class);
        host.addComputer(computer);
        int surfaceId = host.getGlobalSurface()
            .addText(1, 1, "kept", null)
            .getId();
        host.addMessage("notice", 0xFFFFFF, 1.0F);
        host.setHudVisible(true);
        assertEquals(
            GlassesResolutionCache.Result.ACCEPTED,
            GlassesResolutionCache.accept(alice, new GlassesResolutionReplyMessage(99L, 0, 427, 240)));
        installServer(alice);
        RecordingChannel channel = installChannel();
        GlassesServerEvents.tick();
        clearInvocations(computer);
        channel.clear();

        installServer();
        GlassesServerEvents.tick();
        GlassesServerEvents.tick();

        verify(computer, times(1)).queueEvent(eq("glasses_detach"), any(Object[].class));
        assertTrue(
            channel.sentTo(alice)
                .isEmpty(),
            "a disconnected player cannot receive a clear packet");
        assertNull(GlassesResolutionCache.get(alice, 99L));
        assertTrue(
            host.getMessages()
                .isEmpty());
        assertFalse(host.isHudVisible());
        assertEquals(
            surfaceId,
            host.getGlobalSurface()
                .getAllIds()
                .get(0));

        GlassesWearers.setSource(Collections::emptyList);
        host.refresh();
        GlassesServerEvents.drainTasksForTest();
        assertNull(GlassesHostRegistry.get(99L));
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
            throw new AssertionError("could not set the test world provider", e);
        }
        return world;
    }

    private static EntityPlayerMP player(String name, int computerId, long terminalId, int dimension) {
        EntityPlayerMP player = mock(EntityPlayerMP.class);
        player.inventory = new InventoryPlayer(player);
        player.worldObj = world(dimension);
        player.playerNetServerHandler = mock(NetHandlerPlayServer.class);
        when(player.getUniqueID()).thenReturn(UUID.randomUUID());
        when(player.getCommandSenderName()).thenReturn(name);
        ItemStack stack = new ItemStack(new ItemGlasses());
        ComputerBinding.bind(stack, computerId);
        TerminalId.set(stack, terminalId);
        player.inventory.armorInventory[3] = stack;
        return player;
    }

    private static void installServer(EntityPlayerMP... players) {
        try {
            MinecraftServer server = mock(MinecraftServer.class);
            ServerConfigurationManager manager = mock(ServerConfigurationManager.class);
            when(server.getConfigurationManager()).thenReturn(manager);
            List<Object> playerEntities = new ArrayList<>();
            Collections.addAll(playerEntities, players);
            Field field = ServerConfigurationManager.class.getDeclaredField("playerEntityList");
            field.setAccessible(true);
            field.set(manager, playerEntities);
            SERVER_FIELD.set(null, server);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("could not install the mocked player list", e);
        }
    }

    private static RecordingChannel installChannel() {
        try {
            RecordingChannel recording = new RecordingChannel();
            SimpleNetworkWrapper channel = mock(SimpleNetworkWrapper.class);
            doAnswer(invocation -> {
                recording.sent.add(new Sent(invocation.getArgument(0), invocation.getArgument(1)));
                return null;
            }).when(channel)
                .sendTo(any(IMessage.class), any(EntityPlayerMP.class));
            doAnswer(invocation -> {
                recording.toServer.add(invocation.getArgument(0));
                return null;
            }).when(channel)
                .sendToServer(any(IMessage.class));
            CHANNEL_FIELD.set(null, channel);
            return recording;
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("could not install the recording network channel", e);
        }
    }

    private static <T extends IMessage> List<T> values(RecordingChannel channel, EntityPlayerMP player, Class<T> type,
        int hudType) {
        List<T> result = new ArrayList<>();
        for (T message : channel.sentTo(player, type)) {
            if (message instanceof GlassesHudConfigMessage
                && ((GlassesHudConfigMessage) message).getType() != hudType) {
                continue;
            }
            result.add(message);
        }
        return result;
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

    private static Field channelField() {
        try {
            Field field = GlassesNetwork.class.getDeclaredField("channel");
            field.setAccessible(true);
            return field;
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("could not resolve GlassesNetwork.channel", e);
        }
    }

    private static final class RecordingChannel {

        private final List<Sent> sent = new ArrayList<>();
        private final List<IMessage> toServer = new ArrayList<>();

        private void clear() {
            sent.clear();
            toServer.clear();
        }

        private List<IMessage> sentTo(EntityPlayerMP player) {
            List<IMessage> result = new ArrayList<>();
            for (Sent entry : sent) {
                if (entry.player == player) {
                    result.add(entry.message);
                }
            }
            return result;
        }

        private <T extends IMessage> List<T> sentTo(EntityPlayerMP player, Class<T> type) {
            List<T> result = new ArrayList<>();
            for (Sent entry : sent) {
                if (entry.player == player && type.isInstance(entry.message)) {
                    result.add(type.cast(entry.message));
                }
            }
            return result;
        }
    }

    private static final class Sent {

        private final IMessage message;
        private final EntityPlayerMP player;

        private Sent(IMessage message, EntityPlayerMP player) {
            this.message = message;
            this.player = player;
        }
    }
}
