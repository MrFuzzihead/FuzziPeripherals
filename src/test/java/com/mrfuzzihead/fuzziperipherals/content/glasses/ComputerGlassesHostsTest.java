package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesHostRegistry;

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
}
