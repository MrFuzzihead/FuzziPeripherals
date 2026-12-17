package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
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
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.World;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.api.glasses.ComputerBinding;
import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesHostRegistry;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesCaptureMessage;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesClearMessage;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesNetwork;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesResolutionReplyMessage;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import dan200.computercraft.api.peripheral.IComputerAccess;

/** W5c coverage for Turtle computer ids reusing the fixed-Computer host lifecycle and authorization rules. */
class TurtleGlassesHostTest {

    private static final int TURTLE_ID = 32;
    private static final long TERMINAL_ID = 0x5C000032L;

    private static final Field CHANNEL_FIELD = channelField();
    private static final Field SERVER_FIELD = mcServerField();

    private Object originalChannel;
    private Object originalServer;

    @BeforeEach
    void captureChannel() throws Exception {
        originalChannel = CHANNEL_FIELD.get(null);
        originalServer = SERVER_FIELD.get(null);
    }

    @AfterEach
    void cleanup() throws Exception {
        CHANNEL_FIELD.set(null, originalChannel);
        SERVER_FIELD.set(null, originalServer);
        GlassesServerEvents.reset();
        GlassesCaptureEvents.resetForTest();
        GlassesWearers.reset();
        GlassesSlots.setActive(null);
        GlassesHostRegistry.clear();
        ComputerGlassesHosts.clear();
        GlassesResolutionCache.clearAll();
    }

    @Test
    void duplicateTurtleHostsUseLastRegisteredTakeoverAndClearOldTerminalClientAndState() throws Exception {
        EntityPlayerMP wearer = wearer("TurtleWearer", TURTLE_ID, TERMINAL_ID);
        wearer.playerNetServerHandler = mock(NetHandlerPlayServer.class);
        GlassesWearers.setSource(() -> Collections.singletonList(wearer));
        RecordingChannel channel = installChannel();

        ComputerGlassesHost oldHost = new ComputerGlassesHost(TURTLE_ID);
        oldHost.activate();
        GlassesServerEvents.drainTasksForTest();
        IComputerAccess oldAccess = mock(IComputerAccess.class);
        oldHost.addComputer(oldAccess);
        oldHost.getGlobalSurface()
            .addText(1, 1, "old-turtle", null);
        oldHost.addMessage("old-message", 0xFFFFFF, 1.0F);
        oldHost.setHudBackground(0x112233, 0.5F);
        oldHost.setHudVisible(true);
        assertEquals(
            GlassesResolutionCache.Result.ACCEPTED,
            GlassesResolutionCache.accept(wearer, new GlassesResolutionReplyMessage(TERMINAL_ID, 0, 427, 240)));
        assertTrue(oldHost.isSessionActive());
        assertSame(oldHost, GlassesHostRegistry.get(TERMINAL_ID));

        ComputerGlassesHost fresh = new ComputerGlassesHost(TURTLE_ID);
        ComputerGlassesHosts.register(fresh);
        fresh.activate();
        GlassesServerEvents.drainTasksForTest();

        assertSame(fresh, ComputerGlassesHosts.get(TURTLE_ID));
        assertSame(fresh, GlassesHostRegistry.get(TERMINAL_ID));
        assertTrue(fresh.isSessionActive());
        assertEquals(TERMINAL_ID, fresh.getTerminalId());
        assertFalse(oldHost.isSessionActive());
        assertEquals(0L, oldHost.getTerminalId());
        assertFalse(oldHost.hasComputers());
        assertEquals(0, oldHost.computerCount());
        assertNotSame(oldHost, GlassesHostRegistry.get(TERMINAL_ID));
        assertNull(GlassesResolutionCache.get(wearer, TERMINAL_ID));
        assertTrue(
            oldHost.getGlobalSurface()
                .getAllIds()
                .isEmpty());
        assertTrue(
            oldHost.getMessages()
                .isEmpty());
        assertEquals(0, oldHost.getHudBackground());
        assertFalse(oldHost.isHudVisible());

        List<GlassesClearMessage> clears = channel.clearsTo(wearer);
        assertEquals(1, clears.size());
        assertEquals(
            TERMINAL_ID,
            clears.get(0)
                .getTerminalId());
    }

    @Test
    void copiedTurtleGlassesDoNotDuplicateTerminalAuthorizationOrCapture() {
        int otherTurtleId = TURTLE_ID + 1;
        EntityPlayerMP owner = wearer("TurtleOwner", TURTLE_ID, TERMINAL_ID);
        EntityPlayerMP copier = wearer("TurtleCopier", otherTurtleId, TERMINAL_ID);
        GlassesWearers.setSource(() -> Arrays.asList(owner, copier));

        ComputerGlassesHost ownerHost = new ComputerGlassesHost(TURTLE_ID);
        ComputerGlassesHost copyHost = new ComputerGlassesHost(otherTurtleId);
        ownerHost.activate();
        copyHost.activate();
        GlassesServerEvents.drainTasksForTest();
        RecordingAccess ownerAccess = new RecordingAccess(TURTLE_ID);
        ownerHost.addComputer(ownerAccess);
        RecordingAccess copyAccess = new RecordingAccess(otherTurtleId);
        copyHost.addComputer(copyAccess);

        assertSame(ownerHost, GlassesHostRegistry.get(TERMINAL_ID));
        assertTrue(ownerHost.isSessionActive());
        assertFalse(copyHost.isSessionActive());
        assertTrue(ownerHost.acceptsUser(owner));
        assertFalse(ownerHost.acceptsUser(copier));
        assertFalse(copyHost.acceptsUser(copier));
        assertTrue(
            copyHost.getUsers()
                .isEmpty());
        assertTrue(GlassesCaptureEvents.isAuthorized(copier, TERMINAL_ID));

        GlassesCaptureEvents.enqueue(
            copier,
            new GlassesCaptureMessage(TERMINAL_ID, GlassesCaptureMessage.CAPTURE_START, 0, 0, 0, 0, 0, 0));
        GlassesCaptureEvents.drainForTest();
        assertFalse(ownerAccess.hasEvent("glasses_capture"));
        assertFalse(copyAccess.hasEvent("glasses_capture"));

        GlassesCaptureEvents.enqueue(
            owner,
            new GlassesCaptureMessage(TERMINAL_ID, GlassesCaptureMessage.CAPTURE_START, 0, 0, 0, 0, 0, 0));
        GlassesCaptureEvents.drainForTest();
        assertTrue(ownerAccess.hasEvent("glasses_capture"));

        GlassesWearers.setSource(() -> Collections.singletonList(copier));
        ownerHost.refresh();
        copyHost.refresh();
        assertSame(copyHost, GlassesHostRegistry.get(TERMINAL_ID));
        assertTrue(copyHost.isSessionActive());
        assertFalse(ownerHost.isSessionActive());
        assertFalse(ownerHost.acceptsUser(owner));
    }

    @Test
    void staleTurtleHostCannotReclaimAfterReplacement() {
        EntityPlayerMP wearer = wearer("TurtleStale", TURTLE_ID, TERMINAL_ID);
        GlassesWearers.setSource(() -> Collections.singletonList(wearer));

        ComputerGlassesHost fresh = new ComputerGlassesHost(TURTLE_ID);
        fresh.activate();
        GlassesServerEvents.drainTasksForTest();
        assertSame(fresh, ComputerGlassesHosts.get(TURTLE_ID));
        assertSame(fresh, GlassesHostRegistry.get(TERMINAL_ID));
        assertTrue(fresh.isSessionActive());

        ComputerGlassesHost stale = new ComputerGlassesHost(TURTLE_ID);
        stale.refresh();

        assertSame(fresh, ComputerGlassesHosts.get(TURTLE_ID));
        assertSame(fresh, GlassesHostRegistry.get(TERMINAL_ID));
        assertFalse(stale.isSessionActive());
        assertEquals(0L, stale.getTerminalId());
        assertTrue(
            stale.getUsers()
                .isEmpty());
        assertFalse(stale.acceptsUser(wearer));
        assertTrue(
            stale.getGlobalSurface()
                .getAllIds()
                .isEmpty());
    }

    @Test
    void chunkUnloadDeactivateThenFreshHostReattachAndStaleDeactivateCannotUnregisterFresh() {
        EntityPlayerMP wearer = wearer("TurtleReload", TURTLE_ID, TERMINAL_ID);
        GlassesWearers.setSource(() -> Collections.singletonList(wearer));
        ComputerGlassesHost unloaded = new ComputerGlassesHost(TURTLE_ID);
        unloaded.activate();
        GlassesServerEvents.drainTasksForTest();
        assertSame(unloaded, ComputerGlassesHosts.get(TURTLE_ID));
        assertSame(unloaded, GlassesHostRegistry.get(TERMINAL_ID));

        unloaded.deactivate();
        GlassesServerEvents.drainTasksForTest();
        assertNull(ComputerGlassesHosts.get(TURTLE_ID));
        assertNull(GlassesHostRegistry.get(TERMINAL_ID));
        assertFalse(unloaded.isSessionActive());

        ComputerGlassesHost reloaded = new ComputerGlassesHost(TURTLE_ID);
        reloaded.activate();
        GlassesServerEvents.drainTasksForTest();
        assertSame(reloaded, ComputerGlassesHosts.get(TURTLE_ID));
        assertSame(reloaded, GlassesHostRegistry.get(TERMINAL_ID));
        assertTrue(reloaded.isSessionActive());
        assertEquals(TERMINAL_ID, reloaded.getTerminalId());
        assertTrue(reloaded.acceptsUser(wearer));

        unloaded.deactivate();
        GlassesServerEvents.drainTasksForTest();
        assertSame(reloaded, ComputerGlassesHosts.get(TURTLE_ID));
        assertSame(reloaded, GlassesHostRegistry.get(TERMINAL_ID));
        assertTrue(reloaded.isSessionActive());
        assertFalse(unloaded.isSessionActive());
        assertEquals(
            1,
            ComputerGlassesHosts.all()
                .size());
    }

    @Test
    void deactivatedTurtleHostIgnoresRefreshUntilItIsActivatedAgain() {
        EntityPlayerMP wearer = wearer("TurtleDisabled", TURTLE_ID, TERMINAL_ID);
        GlassesWearers.setSource(() -> Collections.singletonList(wearer));
        ComputerGlassesHost host = new ComputerGlassesHost(TURTLE_ID);
        host.activate();
        GlassesServerEvents.drainTasksForTest();
        assertTrue(host.isSessionActive());
        host.deactivate();
        GlassesServerEvents.drainTasksForTest();

        host.refresh();
        host.requestRefresh();
        GlassesServerEvents.drainTasksForTest();

        assertFalse(host.isSessionActive());
        assertNull(ComputerGlassesHosts.get(TURTLE_ID));
        assertNull(GlassesHostRegistry.get(TERMINAL_ID));
        assertFalse(host.acceptsUser(wearer));

        host.activate();
        GlassesServerEvents.drainTasksForTest();

        assertSame(host, ComputerGlassesHosts.get(TURTLE_ID));
        assertSame(host, GlassesHostRegistry.get(TERMINAL_ID));
        assertTrue(host.isSessionActive());
        assertEquals(TERMINAL_ID, host.getTerminalId());
        assertTrue(host.acceptsUser(wearer));
    }

    @Test
    void queuedRefreshTasksCannotResurrectADeactivatedTurtleHost() throws Exception {
        EntityPlayerMP wearer = wearer("TurtleQueued", TURTLE_ID, TERMINAL_ID);
        GlassesWearers.setSource(() -> Collections.singletonList(wearer));
        ComputerGlassesHost host = new ComputerGlassesHost(TURTLE_ID);
        host.activate();
        GlassesServerEvents.drainTasksForTest();

        host.requestRefresh();
        host.deactivate();
        GlassesServerEvents.drainTasksForTest();

        assertFalse(host.isSessionActive());
        assertNull(ComputerGlassesHosts.get(TURTLE_ID));
        assertNull(GlassesHostRegistry.get(TERMINAL_ID));

        SERVER_FIELD.set(null, mock(MinecraftServer.class));
        host.refresh();
        GlassesServerEvents.drainTasksForTest();

        assertFalse(host.isSessionActive());
        assertEquals(0L, host.getTerminalId());
        assertNull(ComputerGlassesHosts.get(TURTLE_ID));
        assertNull(GlassesHostRegistry.get(TERMINAL_ID));
        assertTrue(
            host.getMessages()
                .isEmpty());
        assertTrue(
            host.getGlobalSurface()
                .getAllIds()
                .isEmpty());
    }

    @Test
    void activatingADuplicateTurtleHostTakesOverTheTerminalAndClearsTheOldClient() throws Exception {
        EntityPlayerMP wearer = wearer("TurtleDuplicateActivate", TURTLE_ID, TERMINAL_ID);
        wearer.playerNetServerHandler = mock(NetHandlerPlayServer.class);
        GlassesWearers.setSource(() -> Collections.singletonList(wearer));
        RecordingChannel channel = installChannel();

        ComputerGlassesHost oldHost = new ComputerGlassesHost(TURTLE_ID);
        oldHost.activate();
        GlassesServerEvents.drainTasksForTest();
        oldHost.addComputer(mock(IComputerAccess.class));
        oldHost.getGlobalSurface()
            .addText(1, 1, "old", null);
        oldHost.addMessage("old", 0xFFFFFF, 1.0F);

        ComputerGlassesHost duplicate = new ComputerGlassesHost(TURTLE_ID);
        duplicate.activate();
        GlassesServerEvents.drainTasksForTest();

        assertSame(duplicate, ComputerGlassesHosts.get(TURTLE_ID));
        assertSame(duplicate, GlassesHostRegistry.get(TERMINAL_ID));
        assertTrue(duplicate.isSessionActive());
        assertFalse(oldHost.isSessionActive());
        assertFalse(oldHost.hasComputers());
        assertEquals(
            1,
            ComputerGlassesHosts.all()
                .size());
        assertTrue(
            oldHost.getMessages()
                .isEmpty());
        assertTrue(
            oldHost.getGlobalSurface()
                .getAllIds()
                .isEmpty());
        List<GlassesClearMessage> clears = channel.clearsTo(wearer);
        assertEquals(1, clears.size());
        assertEquals(
            TERMINAL_ID,
            clears.get(0)
                .getTerminalId());
    }

    @Test
    void teardownClearsComputerHandlesInputDispatchAndSendsTheClientClear() throws Exception {
        EntityPlayerMP wearer = wearer("TurtleTeardown", TURTLE_ID, TERMINAL_ID);
        wearer.playerNetServerHandler = mock(NetHandlerPlayServer.class);
        GlassesWearers.setSource(() -> Collections.singletonList(wearer));
        RecordingChannel channel = installChannel();

        ComputerGlassesHost host = new ComputerGlassesHost(TURTLE_ID);
        host.activate();
        GlassesServerEvents.drainTasksForTest();
        RecordingAccess access = new RecordingAccess(TURTLE_ID);
        host.addComputer(access);
        assertEquals(1, host.computerCount());
        host.queueInput("glasses_key_down", new Object[] { TerminalId.format(TERMINAL_ID) });
        assertTrue(access.hasEvent("glasses_key_down"));
        access.events.clear();

        host.deactivate();
        assertTrue(host.hasComputers(), "detach happens on the server tick queue");
        GlassesServerEvents.drainTasksForTest();

        assertEquals(0, host.computerCount());
        assertFalse(host.hasComputers());
        assertFalse(host.isSessionActive());
        assertNull(ComputerGlassesHosts.get(TURTLE_ID));
        assertNull(GlassesHostRegistry.get(TERMINAL_ID));
        host.queueInput("glasses_key_up", new Object[] { TerminalId.format(TERMINAL_ID) });
        assertFalse(access.hasEvent("glasses_key_up"));
        List<GlassesClearMessage> clears = channel.clearsTo(wearer);
        assertEquals(1, clears.size());
        assertEquals(
            TERMINAL_ID,
            clears.get(0)
                .getTerminalId());
    }

    @Test
    void reactivatingAnActiveTurtleHostKeepsItsSurfaceTerminalAndMessages() throws Exception {
        EntityPlayerMP wearer = wearer("TurtleReactivate", TURTLE_ID, TERMINAL_ID);
        GlassesWearers.setSource(() -> Collections.singletonList(wearer));
        ComputerGlassesHost host = new ComputerGlassesHost(TURTLE_ID);
        host.activate();
        GlassesServerEvents.drainTasksForTest();
        int surfaceId = host.getGlobalSurface()
            .addText(1, 1, "keep", null)
            .getId();
        host.addMessage("notice", 0xFFFFFF, 1.0F);

        host.activate();
        GlassesServerEvents.drainTasksForTest();

        assertSame(host, ComputerGlassesHosts.get(TURTLE_ID));
        assertSame(host, GlassesHostRegistry.get(TERMINAL_ID));
        assertTrue(host.isSessionActive());
        assertEquals(TERMINAL_ID, host.getTerminalId());
        assertEquals(
            surfaceId,
            host.getGlobalSurface()
                .getAllIds()
                .get(0));
        assertEquals(
            1,
            host.getMessages()
                .size());
    }

    @Test
    void movingTheTurtleAndWearerKeepsOneHostIdentityPerComputerId() {
        EntityPlayerMP wearer = wearer("TurtleMoved", TURTLE_ID, TERMINAL_ID);
        GlassesWearers.setSource(() -> Collections.singletonList(wearer));
        ComputerGlassesHost host = new ComputerGlassesHost(TURTLE_ID);
        host.activate();
        GlassesServerEvents.drainTasksForTest();
        RecordingAccess access = new RecordingAccess(TURTLE_ID);
        host.addComputer(access);

        wearer.worldObj = mock(World.class);
        host.refresh();

        assertSame(host, ComputerGlassesHosts.get(TURTLE_ID));
        assertSame(host, GlassesHostRegistry.get(TERMINAL_ID));
        assertTrue(host.isSessionActive());
        assertEquals(TURTLE_ID, host.getComputerId());
        assertEquals(
            1,
            ComputerGlassesHosts.all()
                .size());
        assertTrue(host.acceptsUser(wearer));
        access.events.clear();
        host.queueInput("glasses_key_down", new Object[] { TerminalId.format(TERMINAL_ID) });
        assertTrue(access.hasEvent("glasses_key_down"));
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

    private static RecordingChannel installChannel() {
        try {
            SimpleNetworkWrapper channel = mock(SimpleNetworkWrapper.class);
            RecordingChannel recording = new RecordingChannel();
            doAnswer(invocation -> {
                recording.messages.add(invocation.getArgument(0));
                recording.recipients.add(invocation.getArgument(1));
                return null;
            }).when(channel)
                .sendTo(any(IMessage.class), any(EntityPlayerMP.class));
            CHANNEL_FIELD.set(null, channel);
            return recording;
        } catch (IllegalAccessException e) {
            throw new AssertionError("could not install the recording network channel", e);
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

        private final List<IMessage> messages = new ArrayList<>();
        private final List<EntityPlayerMP> recipients = new ArrayList<>();

        private List<GlassesClearMessage> clearsTo(EntityPlayerMP player) {
            List<GlassesClearMessage> result = new ArrayList<>();
            for (int i = 0; i < messages.size(); i++) {
                if (messages.get(i) instanceof GlassesClearMessage && recipients.get(i) == player) {
                    result.add((GlassesClearMessage) messages.get(i));
                }
            }
            return result;
        }
    }

    private static final class RecordingAccess implements IComputerAccess {

        private final int id;
        private final List<String> events = new ArrayList<>();

        private RecordingAccess(int id) {
            this.id = id;
        }

        private boolean hasEvent(String name) {
            return events.contains(name);
        }

        @Override
        public String mount(String name, dan200.computercraft.api.filesystem.IMount mount) {
            return name;
        }

        @Override
        public String mount(String name, dan200.computercraft.api.filesystem.IMount mount, String location) {
            return location;
        }

        @Override
        public String mountWritable(String name, dan200.computercraft.api.filesystem.IWritableMount mount) {
            return name;
        }

        @Override
        public String mountWritable(String name, dan200.computercraft.api.filesystem.IWritableMount mount,
            String location) {
            return location;
        }

        @Override
        public void unmount(String location) {}

        @Override
        public int getID() {
            return id;
        }

        @Override
        public void queueEvent(String event, Object[] args) {
            events.add(event);
        }

        @Override
        public String getAttachmentName() {
            return "w5c-turtle";
        }
    }
}
