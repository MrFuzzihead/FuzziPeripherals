package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.AdditionalMatchers.aryEq;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.World;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.api.glasses.ComputerBinding;
import com.mrfuzzihead.fuzziperipherals.api.glasses.DisplayHost;
import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesHostRegistry;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurface;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesResolutionReplyMessage;

import dan200.computercraft.api.peripheral.IComputerAccess;

/** W5a lifecycle, detach/reattach, takeover and teardown coverage for {@link ComputerGlassesHost}. */
class ComputerGlassesHostLifecycleTest {

    private static final Field SERVER_FIELD = mcServerField();

    private Object originalServer;

    @BeforeEach
    void captureServer() throws Exception {
        originalServer = SERVER_FIELD.get(null);
    }

    @AfterEach
    void cleanup() throws Exception {
        SERVER_FIELD.set(null, originalServer);
        GlassesWearers.reset();
        GlassesSlots.setActive(null);
        GlassesHostRegistry.clear();
        ComputerGlassesHosts.clear();
        GlassesResolutionCache.clearAll();
        GlassesServerEvents.reset();
    }

    @Test
    void directDetachReattachPreservesSurfacePrivateSurfacesMessagesAndHud() throws Exception {
        EntityPlayerMP wearer = wearer("Alice", 7, 99L);
        GlassesWearers.setSource(() -> Collections.singletonList(wearer));
        ComputerGlassesHost host = new ComputerGlassesHost(7);
        host.refresh();
        int globalId = host.getGlobalSurface()
            .addText(1, 1, "persistent", null)
            .getId();
        int privateId = host.getPrivateSurface(wearer)
            .addText(2, 2, "private", null)
            .getId();
        host.addMessage("notice", 0x112233, 0.5F);
        host.setHudBackground(0x445566, 0.75F);
        host.setHudVisible(true);

        GlassesWearers.setSource(Collections::emptyList);
        host.refresh();

        assertTrue(host.isSessionActive());
        assertEquals(99L, host.getTerminalId());
        assertNull(GlassesHostRegistry.get(99L));
        assertTrue(
            host.getUsers()
                .isEmpty());
        assertFalse(host.acceptsUser(wearer));
        assertEquals(
            1,
            host.getGlobalSurface()
                .getAllIds()
                .size());
        assertEquals(
            globalId,
            host.getGlobalSurface()
                .getAllIds()
                .get(0));
        assertEquals(
            privateId,
            host.getPrivateSurface(wearer)
                .getAllIds()
                .get(0));
        assertEquals(
            1,
            host.getMessages()
                .size());
        assertEquals(0x445566, host.getHudBackground());
        assertEquals(0.75F, host.getHudBackgroundAlpha());
        assertTrue(host.isHudVisible());

        GlassesWearers.setSource(() -> Collections.singletonList(wearer));
        host.refresh();

        assertSame(host, GlassesHostRegistry.get(99L));
        assertEquals(
            1,
            host.getUsers()
                .size());
        assertTrue(host.acceptsUser(wearer));
        assertEquals(
            globalId,
            host.getGlobalSurface()
                .getAllIds()
                .get(0));
        assertEquals(
            privateId,
            host.getPrivateSurface(wearer)
                .getAllIds()
                .get(0));
        assertEquals(
            1,
            host.getMessages()
                .size());
        assertTrue(host.isHudVisible());
    }

    @Test
    void userDetachClearsPassiveHudAndReattachRequeuesEventsWithoutLosingSurface() throws Exception {
        EntityPlayerMP wearer = wearer("Alice", 7, 99L);
        GlassesWearers.setSource(() -> Collections.singletonList(wearer));
        ComputerGlassesHost host = new ComputerGlassesHost(7);
        IComputerAccess computer = mock(IComputerAccess.class);
        host.refresh();
        host.addComputer(computer);
        clearInvocations(computer);
        int surfaceId = host.getGlobalSurface()
            .addText(1, 1, "keep", null)
            .getId();
        host.addMessage("notice", 0xFFFFFF, 1.0F);
        host.setHudBackground(0x112233, 0.5F);
        host.setHudVisible(true);

        host.onUserDetached(wearer);

        String terminal = TerminalId.format(99L);
        String uuid = wearer.getUniqueID()
            .toString();
        verify(computer).queueEvent(eq("glasses_detach"), aryEq(new Object[] { terminal, "Alice", uuid }));
        assertTrue(
            host.getMessages()
                .isEmpty());
        assertEquals(0, host.getHudBackground());
        assertEquals(0.0F, host.getHudBackgroundAlpha());
        assertFalse(host.isHudVisible());
        assertEquals(
            surfaceId,
            host.getGlobalSurface()
                .getAllIds()
                .get(0));

        clearInvocations(computer);
        host.onUserAttached(wearer);

        verify(computer).queueEvent(eq("glasses_attach"), aryEq(new Object[] { terminal, "Alice", uuid }));
        assertEquals(
            surfaceId,
            host.getGlobalSurface()
                .getAllIds()
                .get(0));
        assertTrue(
            host.getMessages()
                .isEmpty());
    }

    @Test
    void activationIsQueuedAndDeactivateClearsStateResolutionAndComputerHandles() throws Exception {
        EntityPlayerMP wearer = wearer("Alice", 7, 99L);
        GlassesWearers.setSource(() -> Collections.singletonList(wearer));
        ComputerGlassesHost host = new ComputerGlassesHost(7);
        IComputerAccess first = mock(IComputerAccess.class);
        IComputerAccess second = mock(IComputerAccess.class);

        host.activate();
        assertNull(ComputerGlassesHosts.get(7), "activation must wait for the server tick queue");
        assertNull(GlassesHostRegistry.get(99L));
        GlassesServerEvents.drainTasksForTest();

        assertSame(host, ComputerGlassesHosts.get(7));
        assertSame(host, GlassesHostRegistry.get(99L));
        host.addComputer(first);
        host.addComputer(second);
        int surfaceId = host.getGlobalSurface()
            .addText(1, 1, "teardown", null)
            .getId();
        assertNotNull(host.getPrivateSurface(wearer));
        host.addMessage("notice", 0xFFFFFF, 1.0F);
        host.setHudBackground(0x112233, 0.5F);
        host.setHudVisible(true);
        assertEquals(
            GlassesResolutionCache.Result.ACCEPTED,
            GlassesResolutionCache.accept(wearer, new GlassesResolutionReplyMessage(99L, 0, 427, 240)));
        assertNotNull(GlassesResolutionCache.get(wearer, 99L));

        host.deactivate();
        assertSame(host, ComputerGlassesHosts.get(7), "deactivation must wait for the server tick queue");
        assertSame(host, GlassesHostRegistry.get(99L));
        assertEquals(2, host.computerCount());
        GlassesServerEvents.drainTasksForTest();

        assertNull(ComputerGlassesHosts.get(7));
        assertNull(GlassesHostRegistry.get(99L));
        assertFalse(host.isSessionActive());
        assertEquals(0L, host.getTerminalId());
        assertEquals(0, host.computerCount());
        assertFalse(host.hasComputers());
        GlassesWearers.setSource(Collections::emptyList);
        assertTrue(
            host.getGlobalSurface()
                .getAllIds()
                .isEmpty(),
            "teardown must replace the surface with a fresh empty one");
        assertEquals(
            0L,
            host.getGlobalSurface()
                .getTerminalId());
        assertTrue(
            host.getPrivateSurface(wearer)
                .getAllIds()
                .isEmpty());
        assertTrue(
            host.getMessages()
                .isEmpty());
        assertEquals(0, host.getHudBackground());
        assertEquals(0.0F, host.getHudBackgroundAlpha());
        assertFalse(host.isHudVisible());
        assertNull(GlassesResolutionCache.get(wearer, 99L));
        assertTrue(surfaceId > 0);
    }

    @Test
    void losingTheWornTerminalWhileStillBoundEndsTheSessionAndDropsState() throws Exception {
        EntityPlayerMP wearer = wearer("Alice", 7, 99L);
        GlassesWearers.setSource(() -> Collections.singletonList(wearer));
        ComputerGlassesHost host = new ComputerGlassesHost(7);
        host.refresh();
        host.getGlobalSurface()
            .addText(1, 1, "stale", null);
        host.addMessage("notice", 0xFFFFFF, 1.0F);
        host.setHudBackground(0x112233, 0.5F);
        host.setHudVisible(true);
        assertEquals(
            GlassesResolutionCache.Result.ACCEPTED,
            GlassesResolutionCache.accept(wearer, new GlassesResolutionReplyMessage(99L, 0, 427, 240)));

        TerminalId.clear(GlassesSlots.worn(wearer));
        host.refresh();

        assertFalse(host.isSessionActive());
        assertEquals(0L, host.getTerminalId());
        assertNull(GlassesHostRegistry.get(99L));
        assertTrue(
            host.getGlobalSurface()
                .getAllIds()
                .isEmpty());
        assertTrue(
            host.getMessages()
                .isEmpty());
        assertEquals(0, host.getHudBackground());
        assertFalse(host.isHudVisible());
        assertNull(GlassesResolutionCache.get(wearer, 99L));
    }

    @Test
    void terminalChangeClearsOnlyTheOldTerminalsResolutionEntries() throws Exception {
        EntityPlayerMP wearer = wearer("Alice", 7, 99L);
        EntityPlayerMP other = wearer("Bob", 8, 200L);
        GlassesWearers.setSource(() -> Collections.singletonList(wearer));
        ComputerGlassesHost host = new ComputerGlassesHost(7);
        host.refresh();
        assertEquals(
            GlassesResolutionCache.Result.ACCEPTED,
            GlassesResolutionCache.accept(wearer, new GlassesResolutionReplyMessage(99L, 0, 427, 240)));
        assertEquals(
            GlassesResolutionCache.Result.ACCEPTED,
            GlassesResolutionCache.accept(other, new GlassesResolutionReplyMessage(200L, 0, 800, 600)));

        TerminalId.set(GlassesSlots.worn(wearer), 100L);
        host.refresh();

        assertEquals(100L, host.getTerminalId());
        assertSame(host, GlassesHostRegistry.get(100L));
        assertNull(GlassesHostRegistry.get(99L));
        assertNull(GlassesResolutionCache.get(wearer, 99L));
        assertNull(GlassesResolutionCache.get(wearer, 100L));
        assertNotNull(GlassesResolutionCache.get(other, 200L));
        assertEquals(2, GlassesResolutionCache.get(other, 200L).length);
        assertEquals(800, GlassesResolutionCache.get(other, 200L)[0]);
        assertEquals(600, GlassesResolutionCache.get(other, 200L)[1]);
    }

    @Test
    void anotherHostTakingOverTheTerminalEndsTheSessionAndClearsItsState() throws Exception {
        EntityPlayerMP wearer = wearer("Alice", 7, 99L);
        GlassesWearers.setSource(() -> Collections.singletonList(wearer));
        ComputerGlassesHost host = new ComputerGlassesHost(7);
        host.refresh();
        host.getGlobalSurface()
            .addText(1, 1, "old", null);
        host.addMessage("notice", 0xFFFFFF, 1.0F);
        host.setHudBackground(0x112233, 0.5F);
        host.setHudVisible(true);
        CompetitorHost competitor = new CompetitorHost(99L);
        GlassesHostRegistry.register(competitor);

        host.refresh();

        assertSame(competitor, GlassesHostRegistry.get(99L));
        assertFalse(host.isSessionActive());
        assertEquals(0L, host.getTerminalId());
        assertTrue(
            host.getGlobalSurface()
                .getAllIds()
                .isEmpty());
        assertTrue(
            host.getMessages()
                .isEmpty());
        assertEquals(0, host.getHudBackground());
        assertFalse(host.isHudVisible());

        GlassesHostRegistry.unregister(competitor);
        host.refresh();

        assertSame(host, GlassesHostRegistry.get(99L));
        assertTrue(host.isSessionActive());
        assertTrue(
            host.getGlobalSurface()
                .getAllIds()
                .isEmpty(),
            "a later takeover must not resurrect the cleared surface");
    }

    @Test
    void workerThreadReadsDoNotTouchTheWearerSourceUntilTheServerDrain() throws Exception {
        EntityPlayerMP first = wearer("Alice", 7, 99L);
        GlassesWearers.setSource(() -> Collections.singletonList(first));
        ComputerGlassesHost host = new ComputerGlassesHost(7);
        host.refresh();
        assertEquals(99L, host.getTerminalId());

        EntityPlayerMP moved = wearer("Alice", 7, 100L);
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
        final Throwable[] failure = new Throwable[1];
        Thread worker = new Thread(new Runnable() {

            @Override
            public void run() {
                try {
                    host.resolveTerminalId();
                    host.getGlobalSurface();
                    host.getPrivateSurface(moved);
                    host.getSurfaces(moved);
                    host.getUsers();
                    host.getMessages();
                    host.getMessageRevision();
                    host.getHudBackground();
                    host.isHudVisible();
                } catch (Throwable t) {
                    failure[0] = t;
                }
            }
        }, "ComputerCraft worker");
        worker.start();
        worker.join(5000L);

        assertNull(failure[0]);
        assertFalse(workerTouchedSource.get(), "worker reads must not scan players or the wearer source");
        assertEquals(99L, host.getTerminalId(), "worker reads must not mutate the session before the drain");
        assertSame(host, GlassesHostRegistry.get(99L));
        assertNull(GlassesHostRegistry.get(100L));

        GlassesServerEvents.drainTasksForTest();

        assertEquals(100L, host.getTerminalId());
        assertSame(host, GlassesHostRegistry.get(100L));
        assertNull(GlassesHostRegistry.get(99L));
    }

    @Test
    void computersAreDeduplicatedIsolateDispatchFailuresAndStopEventsAfterRemoval() throws Exception {
        EntityPlayerMP wearer = wearer("Alice", 7, 99L);
        GlassesWearers.setSource(() -> Collections.singletonList(wearer));
        ComputerGlassesHost host = new ComputerGlassesHost(7);
        host.refresh();
        IComputerAccess first = mock(IComputerAccess.class);
        IComputerAccess second = mock(IComputerAccess.class);
        doThrow(new RuntimeException("gone")).when(first)
            .queueEvent(anyString(), any(Object[].class));

        host.addComputer(null);
        host.addComputer(first);
        host.addComputer(first);
        host.addComputer(second);
        assertEquals(2, host.computerCount());
        assertEquals(
            1,
            host.getUsers()
                .size());
        String terminal = TerminalId.format(99L);
        String uuid = wearer.getUniqueID()
            .toString();
        verify(second).queueEvent(eq("glasses_attach"), aryEq(new Object[] { terminal, "Alice", uuid }));

        clearInvocations(first, second);
        Object[] args = new Object[] { terminal, "Alice", uuid, 30, 97 };
        host.queueInput("glasses_key_down", args);

        verify(first).queueEvent(eq("glasses_key_down"), aryEq(args));
        verify(second).queueEvent(eq("glasses_key_down"), aryEq(args));

        clearInvocations(first, second);
        host.removeComputer(second);
        host.removeComputer(null);
        host.queueInput("glasses_key_up", args);

        verify(first).queueEvent(eq("glasses_key_up"), aryEq(args));
        verify(second, never()).queueEvent(eq("glasses_key_up"), aryEq(args));
        host.onUserAttached(wearer);
        verify(first).queueEvent(eq("glasses_attach"), any(Object[].class));
        verify(second, never()).queueEvent(eq("glasses_attach"), any(Object[].class));
    }

    @Test
    void usersViewIsReadOnly() throws Exception {
        EntityPlayerMP wearer = wearer("Alice", 7, 99L);
        GlassesWearers.setSource(() -> Collections.singletonList(wearer));
        ComputerGlassesHost host = new ComputerGlassesHost(7);
        host.refresh();

        List<EntityPlayerMP> users = host.getUsers();
        assertEquals(1, users.size());
        assertSame(wearer, users.get(0));
        assertThrows(UnsupportedOperationException.class, () -> users.add(wearer));
        assertThrows(UnsupportedOperationException.class, users::clear);
    }

    static EntityPlayerMP wearer(String name, int computerId, long terminalId) {
        EntityPlayerMP player = mock(EntityPlayerMP.class);
        player.inventory = new InventoryPlayer(player);
        player.worldObj = mock(World.class);
        when(player.getUniqueID()).thenReturn(UUID.randomUUID());
        when(player.getCommandSenderName()).thenReturn(name);
        ItemStack stack = new ItemStack(new ItemGlasses());
        if (computerId > 0) {
            ComputerBinding.bind(stack, computerId);
        }
        if (terminalId > 0L) {
            TerminalId.set(stack, terminalId);
        }
        player.inventory.armorInventory[3] = stack;
        return player;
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

    private static final class CompetitorHost implements DisplayHost {

        private final long terminalId;
        private final GlassesSurface surface;

        private CompetitorHost(long terminalId) {
            this.terminalId = terminalId;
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
            return Collections.emptyList();
        }

        @Override
        public void sync() {}

        @Override
        public void sendSnapshot(EntityPlayerMP player) {}

        @Override
        public void sendClear(EntityPlayerMP player) {}
    }
}
