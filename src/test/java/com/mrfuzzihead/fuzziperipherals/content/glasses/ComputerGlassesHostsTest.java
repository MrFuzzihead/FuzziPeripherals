package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesHostRegistry;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesResolutionReplyMessage;

class ComputerGlassesHostsTest {

    @AfterEach
    void reset() {
        GlassesWearers.reset();
        GlassesHostRegistry.clear();
        ComputerGlassesHosts.clear();
        GlassesResolutionCache.clearAll();
        GlassesServerEvents.reset();
    }

    @Test
    void registerGetAndUnregisterRoundTrip() {
        ComputerGlassesHost host = new ComputerGlassesHost(5);
        ComputerGlassesHosts.register(host);

        assertSame(host, ComputerGlassesHosts.get(5));
        assertTrue(
            ComputerGlassesHosts.all()
                .contains(host));

        ComputerGlassesHosts.unregister(host);
        assertNull(ComputerGlassesHosts.get(5));
        assertTrue(
            ComputerGlassesHosts.all()
                .isEmpty());
    }

    @Test
    void registeringAnotherHostForTheSameComputerTearsDownTheStaleOne() {
        ComputerGlassesHost stale = new ComputerGlassesHost(5);
        ComputerGlassesHosts.register(stale);
        ItemStackWearer wearer = new ItemStackWearer(5, 88L);
        wearer.install();

        stale.refresh();
        assertSame(stale, GlassesHostRegistry.get(88L));

        ComputerGlassesHost fresh = new ComputerGlassesHost(5);
        ComputerGlassesHosts.register(fresh);

        assertSame(fresh, ComputerGlassesHosts.get(5));
        assertFalse(stale.isSessionActive());
        assertNull(GlassesHostRegistry.get(88L));
    }

    @Test
    void invalidOrMissingHostsAreIgnored() {
        ComputerGlassesHosts.register(null);
        ComputerGlassesHosts.register(new ComputerGlassesHost(-1));
        assertTrue(
            ComputerGlassesHosts.all()
                .isEmpty());
        assertNull(ComputerGlassesHosts.get(0));
        ComputerGlassesHosts.unregister(null);
    }

    /** Local helper so the registry test does not duplicate the host test fixture. */
    private static final class ItemStackWearer {

        private final int computerId;
        private final long terminalId;

        private ItemStackWearer(int computerId, long terminalId) {
            this.computerId = computerId;
            this.terminalId = terminalId;
        }

        private void install() {
            net.minecraft.entity.player.EntityPlayerMP player = ComputerGlassesHostTest.wearer(computerId, terminalId);
            GlassesWearers.setSource(() -> java.util.Collections.singletonList(player));
        }
    }

    @Test
    void replacementClearsTheStaleHostsSurfaceMessagesHudResolutionAndComputerHandles() throws Exception {
        ComputerGlassesHost stale = new ComputerGlassesHost(5);
        ComputerGlassesHosts.register(stale);
        net.minecraft.entity.player.EntityPlayerMP wearer = ComputerGlassesHostLifecycleTest.wearer("Alice", 5, 88L);
        GlassesWearers.setSource(() -> java.util.Collections.singletonList(wearer));
        stale.refresh();
        stale.addComputer(mock(dan200.computercraft.api.peripheral.IComputerAccess.class));
        stale.getGlobalSurface()
            .addText(1, 1, "old", null);
        stale.addMessage("notice", 0xFFFFFF, 1.0F);
        stale.setHudBackground(0x112233, 0.5F);
        stale.setHudVisible(true);
        assertEquals(
            GlassesResolutionCache.Result.ACCEPTED,
            GlassesResolutionCache.accept(wearer, new GlassesResolutionReplyMessage(88L, 0, 427, 240)));
        assertEquals(1, stale.computerCount());

        ComputerGlassesHost fresh = new ComputerGlassesHost(5);
        ComputerGlassesHosts.register(fresh);

        assertSame(fresh, ComputerGlassesHosts.get(5));
        assertFalse(stale.isSessionActive());
        assertEquals(0L, stale.getTerminalId());
        assertEquals(0, stale.computerCount());
        assertFalse(stale.hasComputers());
        assertNull(GlassesHostRegistry.get(88L));
        assertNull(GlassesResolutionCache.get(wearer, 88L));
        assertTrue(
            stale.getGlobalSurface()
                .getAllIds()
                .isEmpty());
        assertTrue(
            stale.getMessages()
                .isEmpty());
        assertEquals(0, stale.getHudBackground());
        assertFalse(stale.isHudVisible());
    }

    @Test
    void unregisterWithADifferentHostKeepsTheRegisteredOne() {
        ComputerGlassesHost registered = new ComputerGlassesHost(5);
        ComputerGlassesHost other = new ComputerGlassesHost(5);
        ComputerGlassesHosts.register(registered);

        ComputerGlassesHosts.unregister(other);

        assertSame(registered, ComputerGlassesHosts.get(5));
        assertTrue(
            ComputerGlassesHosts.all()
                .contains(registered));
    }

    @Test
    void allViewIsUnmodifiableAndNonPositiveLookupsAreEmpty() {
        ComputerGlassesHosts.register(new ComputerGlassesHost(5));
        assertEquals(
            1,
            ComputerGlassesHosts.all()
                .size());
        assertThrows(
            UnsupportedOperationException.class,
            () -> ComputerGlassesHosts.all()
                .clear());
        assertNull(ComputerGlassesHosts.get(-3));
    }
}
