package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.api.glasses.ComputerBinding;
import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesHostRegistry;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;

class ComputerGlassesHostTest {

    @AfterEach
    void resetState() {
        GlassesWearers.reset();
        GlassesSlots.setActive(null);
        GlassesHostRegistry.clear();
        ComputerGlassesHosts.clear();
        GlassesResolutionCache.clearAll();
        GlassesServerEvents.reset();
    }

    @Test
    void resolvesWearerTerminalAndRegistersTheHost() {
        EntityPlayerMP wearer = wearer(7, 99L);
        GlassesWearers.setSource(() -> Collections.singletonList(wearer));
        ComputerGlassesHost host = new ComputerGlassesHost(7);

        host.refresh();

        assertTrue(host.isSessionActive());
        assertEquals(99L, host.getTerminalId());
        assertSame(host, GlassesHostRegistry.get(99L));
        assertEquals(
            1,
            host.getUsers()
                .size());
        assertSame(
            wearer,
            host.getUsers()
                .get(0));
        assertEquals(
            99L,
            host.getGlobalSurface()
                .getTerminalId());
    }

    @Test
    void resolveTerminalIdRefreshesBeforeScriptsReadTheGuid() {
        GlassesWearers.setSource(() -> Collections.singletonList(wearer(7, 99L)));
        ComputerGlassesHost host = new ComputerGlassesHost(7);
        assertEquals(0L, host.getTerminalId());

        assertEquals(99L, host.resolveTerminalId());
        assertEquals(99L, host.getTerminalId());
        assertSame(host, GlassesHostRegistry.get(99L));
    }

    @Test
    void unboundComputerResolvesToNoSession() {
        GlassesWearers.setSource(Collections::emptyList);
        ComputerGlassesHost host = new ComputerGlassesHost(7);

        host.refresh();

        assertFalse(host.isSessionActive());
        assertEquals(0L, host.getTerminalId());
        assertTrue(
            host.getUsers()
                .isEmpty());
        assertNull(GlassesHostRegistry.get(0L));
    }

    @Test
    void wearerBoundToAnotherComputerIsIgnored() {
        GlassesWearers.setSource(() -> Collections.singletonList(wearer(8, 55L)));
        ComputerGlassesHost host = new ComputerGlassesHost(7);

        host.refresh();

        assertFalse(host.isSessionActive());
        assertEquals(0L, host.getTerminalId());
        assertTrue(
            host.getUsers()
                .isEmpty());
    }

    @Test
    void wearerWithoutTerminalIsIgnored() {
        EntityPlayerMP wearer = wearer(7, 99L);
        TerminalId.clear(GlassesSlots.worn(wearer));
        GlassesWearers.setSource(() -> Collections.singletonList(wearer));
        ComputerGlassesHost host = new ComputerGlassesHost(7);

        host.refresh();

        assertFalse(host.isSessionActive());
        assertEquals(0L, host.getTerminalId());
    }

    @Test
    void rebindingTheWornItemMovesTheTerminalAndClearsState() throws Exception {
        EntityPlayerMP wearer = wearer(7, 99L);
        GlassesWearers.setSource(() -> Collections.singletonList(wearer));
        ComputerGlassesHost host = new ComputerGlassesHost(7);
        host.refresh();
        host.addMessage("before", 0xFFFFFF, 1.0F);
        host.setHudVisible(true);
        host.getGlobalSurface()
            .addText(1, 1, "before", null);

        TerminalId.set(GlassesSlots.worn(wearer), 100L);
        host.refresh();

        assertEquals(100L, host.getTerminalId());
        assertSame(host, GlassesHostRegistry.get(100L));
        assertNull(GlassesHostRegistry.get(99L));
        assertTrue(
            host.getMessages()
                .isEmpty());
        assertFalse(host.isHudVisible());
        assertTrue(
            host.getGlobalSurface()
                .getAllIds()
                .isEmpty());
    }

    @Test
    void readsRefreshAndDropStaleTerminalState() {
        EntityPlayerMP wearer = wearer(7, 99L);
        GlassesWearers.setSource(() -> Collections.singletonList(wearer));
        ComputerGlassesHost host = new ComputerGlassesHost(7);
        host.refresh();
        host.addMessage("old", 0xFFFFFF, 1.0F);
        host.setHudBackground(0x112233, 0.5F);
        host.setHudVisible(true);

        TerminalId.set(GlassesSlots.worn(wearer), 100L);

        host.getMessageRevision();
        assertEquals(100L, host.getTerminalId(), "getMessageRevision must refresh away from the stale terminal");
        host.clearMessages();
        assertTrue(
            host.getMessages()
                .isEmpty());
        assertEquals(0, host.getHudBackground());
        assertEquals(0.0F, host.getHudBackgroundAlpha());
        assertFalse(host.isHudVisible());
        host.sendClear(wearer);
    }

    @Test
    void detachClearsMessagesHudAndTerminalSession() {
        GlassesWearers.setSource(() -> Collections.singletonList(wearer(7, 99L)));
        ComputerGlassesHost host = new ComputerGlassesHost(7);
        host.refresh();
        host.addMessage("hi", 0xFFFFFF, 1.0F);
        host.setHudBackground(0x112233, 0.5F);
        host.setHudVisible(true);

        host.onUserDetached(
            host.getUsers()
                .get(0));

        assertTrue(
            host.getMessages()
                .isEmpty());
        assertEquals(0, host.getHudBackground());
        assertFalse(host.isHudVisible());
    }

    @Test
    void duplicateTerminalOnAnotherComputerTakesOverAndStaleHostClears() {
        EntityPlayerMP first = wearer(7, 99L);
        EntityPlayerMP second = wearer(8, 99L);
        ComputerGlassesHost hostA = new ComputerGlassesHost(7);
        ComputerGlassesHost hostB = new ComputerGlassesHost(8);
        GlassesWearers.setSource(() -> Collections.singletonList(first));
        hostA.refresh();
        GlassesWearers.setSource(() -> Collections.singletonList(second));
        hostB.refresh();

        // The first computer keeps the terminal while its wearer is online; the copy must not steal it.
        assertSame(hostA, GlassesHostRegistry.get(99L));
        assertFalse(hostB.isSessionActive());

        // Once the first host releases the terminal, the second computer can take it over.
        GlassesWearers.setSource(Collections::emptyList);
        hostA.refresh();
        assertNull(GlassesHostRegistry.get(99L));
        GlassesWearers.setSource(() -> Collections.singletonList(second));
        hostB.refresh();
        assertSame(hostB, GlassesHostRegistry.get(99L));
        assertEquals(99L, hostB.getTerminalId());
    }

    @Test
    void deactivateUnregistersHostAndDropsComputerHandles() {
        GlassesWearers.setSource(() -> Collections.singletonList(wearer(7, 99L)));
        ComputerGlassesHost host = new ComputerGlassesHost(7);
        host.activate();
        GlassesServerEvents.drainTasksForTest();
        assertSame(host, ComputerGlassesHosts.get(7));
        host.addComputer(mock(dan200.computercraft.api.peripheral.IComputerAccess.class));
        host.refresh();
        assertSame(host, GlassesHostRegistry.get(99L));
        assertTrue(host.hasComputers());

        host.deactivate();
        GlassesServerEvents.drainTasksForTest();

        assertNull(ComputerGlassesHosts.get(7));
        assertNull(GlassesHostRegistry.get(99L));
        assertFalse(host.hasComputers());
        assertEquals(0, host.computerCount());
    }

    @Test
    void multipleWearersOfOneTerminalAreAllUsers() {
        EntityPlayerMP first = wearer(7, 99L);
        EntityPlayerMP second = wearer(7, 99L);
        GlassesWearers.setSource(() -> java.util.Arrays.asList(first, second));
        ComputerGlassesHost host = new ComputerGlassesHost(7);

        host.refresh();

        List<EntityPlayerMP> users = host.getUsers();
        assertEquals(2, users.size());
        assertEquals(99L, host.getTerminalId());
    }

    @Test
    void acceptsUserRequiresMembershipAndMatchingComputerBinding() {
        EntityPlayerMP first = wearer(7, 99L);
        EntityPlayerMP copied = wearer(8, 99L);
        GlassesWearers.setSource(() -> Collections.singletonList(first));
        ComputerGlassesHost host = new ComputerGlassesHost(7);
        host.refresh();

        assertTrue(host.acceptsUser(first));
        assertFalse(host.acceptsUser(copied));
        assertFalse(host.acceptsUser(wearer(7, 99L)));
        assertFalse(host.acceptsUser(null));
    }

    @Test
    void copiedWearerOnAnotherComputerIsNotAcceptedByTheRegisteredHost() {
        EntityPlayerMP first = wearer(7, 99L);
        EntityPlayerMP copied = wearer(8, 99L);
        GlassesWearers.setSource(() -> java.util.Arrays.asList(first, copied));
        ComputerGlassesHost hostA = new ComputerGlassesHost(7);
        ComputerGlassesHost hostB = new ComputerGlassesHost(8);
        hostA.refresh();
        hostB.refresh();

        assertSame(hostA, GlassesHostRegistry.get(99L));
        assertTrue(hostA.acceptsUser(first));
        assertFalse(hostA.acceptsUser(copied));
        assertFalse(hostB.isSessionActive());
        assertFalse(hostB.acceptsUser(copied));
    }

    @Test
    void refreshOnWorkerThreadDefersPlayerAccessUntilServerTick() throws Exception {
        EntityPlayerMP first = wearer(7, 99L);
        GlassesWearers.setSource(() -> Collections.singletonList(first));
        ComputerGlassesHost host = new ComputerGlassesHost(7);
        host.refresh();
        assertEquals(99L, host.getTerminalId());

        EntityPlayerMP moved = wearer(7, 100L);
        GlassesWearers.setSource(() -> Collections.singletonList(moved));
        java.lang.reflect.Field serverField = net.minecraft.server.MinecraftServer.class.getDeclaredField("mcServer");
        serverField.setAccessible(true);
        Object originalServer = serverField.get(null);
        serverField.set(null, mock(net.minecraft.server.MinecraftServer.class));
        try {
            Thread worker = new Thread(new Runnable() {

                @Override
                public void run() {
                    host.refresh();
                }
            }, "ComputerCraft worker");
            worker.start();
            worker.join(5000L);

            assertEquals(99L, host.getTerminalId(), "a worker refresh must not mutate the session directly");
            assertSame(host, GlassesHostRegistry.get(99L));
            assertNull(GlassesHostRegistry.get(100L));

            GlassesServerEvents.drainTasksForTest();
            assertEquals(100L, host.getTerminalId());
            assertSame(host, GlassesHostRegistry.get(100L));
        } finally {
            serverField.set(null, originalServer);
        }
    }

    static EntityPlayerMP wearer(int computerId, long terminalId) {
        return wearerWithTerminal(computerId, terminalId);
    }

    private static EntityPlayerMP wearerWithTerminal(int computerId, long terminalId) {
        EntityPlayerMP player = mock(EntityPlayerMP.class);
        player.inventory = new net.minecraft.entity.player.InventoryPlayer(player);
        when(player.getUniqueID()).thenReturn(UUID.randomUUID());
        when(player.getCommandSenderName()).thenReturn("Wearer");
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

    @Test
    void preservesSurfaceAcrossWearerDetachAndReattach() throws Exception {
        EntityPlayerMP wearer = wearer(7, 99L);
        GlassesWearers.setSource(() -> Collections.singletonList(wearer));
        ComputerGlassesHost host = new ComputerGlassesHost(7);
        host.refresh();
        host.getGlobalSurface()
            .addText(1, 1, "persistent", null);
        int id = host.getGlobalSurface()
            .getAllIds()
            .get(0);

        GlassesWearers.setSource(Collections::emptyList);
        host.refresh();
        assertTrue(host.isSessionActive());
        assertEquals(99L, host.getTerminalId());
        assertNull(GlassesHostRegistry.get(99L));

        GlassesWearers.setSource(() -> Collections.singletonList(wearer));
        host.refresh();
        assertSame(host, GlassesHostRegistry.get(99L));
        assertEquals(
            id,
            host.getGlobalSurface()
                .getAllIds()
                .get(0));
        assertEquals(
            "persistent",
            host.getGlobalSurface()
                .getById(id)
                .toEntry().text);
    }

}
