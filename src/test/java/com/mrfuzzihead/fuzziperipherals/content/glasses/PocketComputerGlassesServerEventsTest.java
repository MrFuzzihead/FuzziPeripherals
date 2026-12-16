package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.management.ServerConfigurationManager;
import net.minecraft.world.World;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.api.glasses.ComputerBinding;
import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesHostRegistry;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesClearMessage;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesNetwork;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesResolutionReplyMessage;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesTypedSnapshotMessage;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import dan200.computercraft.api.peripheral.IComputerAccess;

/** Server-tick client clear, detach and reattach coverage for Pocket Computer glasses hosts. */
class PocketComputerGlassesServerEventsTest {

    private static final long TERMINAL_ID = 99L;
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
        GlassesWearers.reset();
        GlassesSlots.setActive(null);
        GlassesHostRegistry.clear();
        ComputerGlassesHosts.clear();
        GlassesResolutionCache.clearAll();
    }

    @Test
    void droppingPocketClearsClientDetachesAndReattachResyncsFreshSurface() throws Exception {
        EntityPlayerMP alice = player("Alice");
        GlassesWearers.setSource(() -> Collections.singletonList(alice));
        PocketComputerGlassesHost host = new PocketComputerGlassesHost(7);
        host.activate();
        assertNull(ComputerGlassesHosts.get(7));
        GlassesServerEvents.drainTasksForTest();
        assertSame(host, GlassesHostRegistry.get(TERMINAL_ID));
        IComputerAccess computer = mock(IComputerAccess.class);
        host.addComputer(computer);
        host.getGlobalSurface()
            .addText(1, 1, "old", null);
        host.addMessage("notice", 0xFFFFFF, 1.0F);
        host.setHudVisible(true);
        assertEquals(
            GlassesResolutionCache.Result.ACCEPTED,
            GlassesResolutionCache.accept(alice, new GlassesResolutionReplyMessage(TERMINAL_ID, 0, 427, 240)));
        installServer(alice);
        RecordingChannel channel = installChannel();
        clearInvocations(computer);

        GlassesServerEvents.tick();

        String terminal = TerminalId.format(TERMINAL_ID);
        String uuid = alice.getUniqueID()
            .toString();
        verify(computer).queueEvent(eq("glasses_attach"), aryEq(new Object[] { terminal, "Alice", uuid }));
        assertFalse(
            channel.sentTo(alice, GlassesTypedSnapshotMessage.class)
                .isEmpty());

        clearInvocations(computer);
        channel.clear();
        alice.inventory.mainInventory[0] = null;
        host.refresh();
        GlassesServerEvents.drainTasksForTest();

        assertFalse(host.isSessionActive());
        assertTrue(
            host.getGlobalSurface()
                .getAllIds()
                .isEmpty());
        assertTrue(
            host.getMessages()
                .isEmpty());
        assertFalse(host.isHudVisible());
        assertNull(GlassesResolutionCache.get(alice, TERMINAL_ID));

        GlassesServerEvents.tick();

        verify(computer).queueEvent(eq("glasses_detach"), any(Object[].class));
        List<GlassesClearMessage> clears = channel.sentTo(alice, GlassesClearMessage.class);
        assertFalse(clears.isEmpty());
        assertEquals(
            TERMINAL_ID,
            clears.get(0)
                .getTerminalId());
        assertTrue(
            channel.sentTo(alice, GlassesTypedSnapshotMessage.class)
                .isEmpty());

        PocketComputerGlassesHostTest.putPocket(alice, 7, 0);
        clearInvocations(computer);
        channel.clear();
        host.refresh();
        GlassesServerEvents.drainTasksForTest();

        assertTrue(host.isSessionActive());
        assertSame(host, GlassesHostRegistry.get(TERMINAL_ID));
        assertTrue(
            host.getGlobalSurface()
                .getAllIds()
                .isEmpty(),
            "a returning pocket starts a fresh surface rather than resurrecting dropped content");

        GlassesServerEvents.tick();

        verify(computer).queueEvent(eq("glasses_attach"), aryEq(new Object[] { terminal, "Alice", uuid }));
        assertTrue(
            channel.sentTo(alice, GlassesClearMessage.class)
                .isEmpty());
        List<GlassesTypedSnapshotMessage> snapshots = channel.sentTo(alice, GlassesTypedSnapshotMessage.class);
        assertFalse(snapshots.isEmpty());
        assertEquals(
            TERMINAL_ID,
            snapshots.get(0)
                .getTerminalId());
    }

    @Test
    void ambiguousPocketCopyEndsTrackedSessionAndClearsTheWearer() throws Exception {
        EntityPlayerMP alice = player("Alice");
        EntityPlayerMP bob = pocketOnlyPlayer("Bob");
        GlassesWearers.setSource(() -> Collections.singletonList(alice));
        PocketComputerGlassesHost host = new PocketComputerGlassesHost(7);
        host.activate();
        GlassesServerEvents.drainTasksForTest();
        IComputerAccess computer = mock(IComputerAccess.class);
        host.addComputer(computer);
        host.getGlobalSurface()
            .addText(1, 1, "old", null);
        installServer(alice);
        RecordingChannel channel = installChannel();
        clearInvocations(computer);

        GlassesServerEvents.tick();

        String terminal = TerminalId.format(TERMINAL_ID);
        String uuid = alice.getUniqueID()
            .toString();
        verify(computer).queueEvent(eq("glasses_attach"), aryEq(new Object[] { terminal, "Alice", uuid }));

        clearInvocations(computer);
        channel.clear();
        GlassesWearers.setSource(() -> Arrays.asList(alice, bob));
        host.refresh();
        GlassesServerEvents.drainTasksForTest();

        assertFalse(host.isSessionActive());
        assertNull(GlassesHostRegistry.get(TERMINAL_ID));
        assertTrue(
            host.getGlobalSurface()
                .getAllIds()
                .isEmpty());

        GlassesServerEvents.tick();

        verify(computer).queueEvent(eq("glasses_detach"), any(Object[].class));
        verify(computer, never()).queueEvent(eq("glasses_attach"), any(Object[].class));
        assertFalse(
            channel.sentTo(alice, GlassesClearMessage.class)
                .isEmpty());

        clearInvocations(computer);
        channel.clear();
        GlassesWearers.setSource(() -> Collections.singletonList(alice));
        host.refresh();
        GlassesServerEvents.drainTasksForTest();
        assertTrue(host.isSessionActive());
        assertSame(host, GlassesHostRegistry.get(TERMINAL_ID));
        assertTrue(
            host.getGlobalSurface()
                .getAllIds()
                .isEmpty());

        GlassesServerEvents.tick();

        verify(computer).queueEvent(eq("glasses_attach"), aryEq(new Object[] { terminal, "Alice", uuid }));
        assertFalse(
            channel.sentTo(alice, GlassesTypedSnapshotMessage.class)
                .isEmpty());
    }

    @Test
    void cursorAbsencePreservesSurfaceAndServerTickReattachesWithoutApiRefresh() throws Exception {
        EntityPlayerMP alice = player("Alice");
        GlassesWearers.setSource(() -> Collections.singletonList(alice));
        PocketComputerGlassesHost host = new PocketComputerGlassesHost(7);
        host.activate();
        GlassesServerEvents.drainTasksForTest();
        IComputerAccess computer = mock(IComputerAccess.class);
        host.addComputer(computer);
        int textId = host.getGlobalSurface()
            .addText(1, 1, "keep", null)
            .getId();
        host.addMessage("notice", 0xFFFFFF, 1.0F);
        host.setHudVisible(true);
        assertEquals(
            GlassesResolutionCache.Result.ACCEPTED,
            GlassesResolutionCache.accept(alice, new GlassesResolutionReplyMessage(TERMINAL_ID, 0, 427, 240)));
        installServer(alice);
        RecordingChannel channel = installChannel();
        clearInvocations(computer);

        GlassesServerEvents.tick();
        verify(computer).queueEvent(eq("glasses_attach"), any(Object[].class));
        assertFalse(
            channel.sentTo(alice, GlassesTypedSnapshotMessage.class)
                .isEmpty());
        clearInvocations(computer);
        channel.clear();

        ItemStack worn = alice.inventory.armorInventory[3];
        alice.inventory.armorInventory[3] = null;
        alice.inventory.setItemStack(worn);
        host.refresh();
        GlassesServerEvents.drainTasksForTest();

        assertTrue(host.isSessionActive());
        assertEquals(TERMINAL_ID, host.getTerminalId());
        assertNull(GlassesHostRegistry.get(TERMINAL_ID));
        assertTrue(
            host.getUsers()
                .isEmpty());
        assertTrue(
            host.getGlobalSurface()
                .getAllIds()
                .contains(textId));
        assertTrue(
            host.getMessages()
                .size() == 1);

        GlassesServerEvents.tick();

        String terminal = TerminalId.format(TERMINAL_ID);
        String uuid = alice.getUniqueID()
            .toString();
        verify(computer).queueEvent(eq("glasses_detach"), aryEq(new Object[] { terminal, "Alice", uuid }));
        assertEquals(
            1,
            channel.sentTo(alice, GlassesClearMessage.class)
                .size());
        assertTrue(host.isSessionActive(), "cursor absence must keep the server-side session alive");
        assertNull(GlassesHostRegistry.get(TERMINAL_ID));
        assertEquals(
            textId,
            host.getGlobalSurface()
                .getAllIds()
                .get(0));
        assertTrue(
            host.getMessages()
                .isEmpty());
        assertFalse(host.isHudVisible());

        clearInvocations(computer);
        channel.clear();
        alice.inventory.setItemStack(null);
        alice.inventory.armorInventory[3] = worn;
        GlassesServerEvents.tick();

        assertSame(host, GlassesHostRegistry.get(TERMINAL_ID));
        verify(computer).queueEvent(eq("glasses_attach"), aryEq(new Object[] { terminal, "Alice", uuid }));
        assertTrue(
            channel.sentTo(alice, GlassesClearMessage.class)
                .isEmpty());
        assertFalse(
            channel.sentTo(alice, GlassesTypedSnapshotMessage.class)
                .isEmpty());
        assertEquals(
            textId,
            host.getGlobalSurface()
                .getAllIds()
                .get(0));
    }

    private static EntityPlayerMP player(String name) {
        EntityPlayerMP player = pocketOnlyPlayer(name);
        ItemStack glasses = new ItemStack(new ItemGlasses());
        ComputerBinding.bind(glasses, 7);
        TerminalId.set(glasses, TERMINAL_ID);
        player.inventory.armorInventory[3] = glasses;
        return player;
    }

    private static EntityPlayerMP pocketOnlyPlayer(String name) {
        EntityPlayerMP player = mock(EntityPlayerMP.class);
        player.inventory = new InventoryPlayer(player);
        player.worldObj = mock(World.class);
        player.playerNetServerHandler = mock(NetHandlerPlayServer.class);
        when(player.getUniqueID()).thenReturn(UUID.randomUUID());
        when(player.getCommandSenderName()).thenReturn(name);
        player.inventory.mainInventory[0] = PocketComputersTest.pocket(7);
        return player;
    }

    private static void installServer(EntityPlayerMP... players) throws Exception {
        MinecraftServer server = mock(MinecraftServer.class);
        ServerConfigurationManager manager = mock(ServerConfigurationManager.class);
        when(server.getConfigurationManager()).thenReturn(manager);
        List<Object> playerEntities = new ArrayList<>();
        Collections.addAll(playerEntities, players);
        Field field = ServerConfigurationManager.class.getDeclaredField("playerEntityList");
        field.setAccessible(true);
        field.set(manager, playerEntities);
        SERVER_FIELD.set(null, server);
    }

    private static RecordingChannel installChannel() throws Exception {
        RecordingChannel recording = new RecordingChannel();
        SimpleNetworkWrapper channel = mock(SimpleNetworkWrapper.class);
        doAnswer(invocation -> {
            recording.sent.add(new Sent(invocation.getArgument(0), invocation.getArgument(1)));
            return null;
        }).when(channel)
            .sendTo(any(IMessage.class), any(EntityPlayerMP.class));
        CHANNEL_FIELD.set(null, channel);
        return recording;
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

        private void clear() {
            sent.clear();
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
