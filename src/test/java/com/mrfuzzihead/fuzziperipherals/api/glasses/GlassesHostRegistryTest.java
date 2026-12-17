package com.mrfuzzihead.fuzziperipherals.api.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collections;
import java.util.List;

import net.minecraft.entity.player.EntityPlayerMP;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurface;

class GlassesHostRegistryTest {

    @AfterEach
    void clearRegistry() {
        GlassesHostRegistry.clear();
    }

    @Test
    void registerAndGetRoundTrip() {
        TestHost host = new TestHost(42L);
        GlassesHostRegistry.register(host);
        assertSame(host, GlassesHostRegistry.get(42L));
        assertTrue(
            GlassesHostRegistry.all()
                .contains(host));
    }

    @Test
    void unregisterRemovesTheHost() {
        TestHost host = new TestHost(42L);
        GlassesHostRegistry.register(host);
        GlassesHostRegistry.unregister(host);
        assertNull(GlassesHostRegistry.get(42L));
    }

    @Test
    void unregisterWithTheWrongInstanceKeepsTheHost() {
        TestHost registered = new TestHost(42L);
        TestHost other = new TestHost(42L);
        GlassesHostRegistry.register(registered);
        GlassesHostRegistry.unregister(other);
        assertSame(registered, GlassesHostRegistry.get(42L));
    }

    @Test
    void ignoresNullAndNonPositiveTerminalIds() {
        GlassesHostRegistry.register(null);
        GlassesHostRegistry.register(new TestHost(0L));
        GlassesHostRegistry.register(new TestHost(-7L));
        assertNull(GlassesHostRegistry.get(0L));
        assertNull(GlassesHostRegistry.get(-7L));
        assertTrue(
            GlassesHostRegistry.all()
                .isEmpty());
        GlassesHostRegistry.unregister(null);
    }

    @Test
    void getRejectsNonPositiveTerminalIds() {
        GlassesHostRegistry.register(new TestHost(1L));
        assertNull(GlassesHostRegistry.get(0L));
        assertNull(GlassesHostRegistry.get(-1L));
    }

    @Test
    void reRegisteringSameTerminalIdReplacesTheHost() {
        TestHost first = new TestHost(42L);
        TestHost second = new TestHost(42L);
        GlassesHostRegistry.register(first);
        GlassesHostRegistry.register(second);
        assertSame(second, GlassesHostRegistry.get(42L));
        assertEquals(
            1,
            GlassesHostRegistry.all()
                .size());
    }

    @Test
    void clearDropsEverything() {
        GlassesHostRegistry.register(new TestHost(1L));
        GlassesHostRegistry.register(new TestHost(2L));
        GlassesHostRegistry.clear();
        assertNull(GlassesHostRegistry.get(1L));
        assertNull(GlassesHostRegistry.get(2L));
        assertTrue(
            GlassesHostRegistry.all()
                .isEmpty());
    }

    @Test
    void allViewIsUnmodifiable() {
        GlassesHostRegistry.register(new TestHost(1L));
        assertThrows(
            UnsupportedOperationException.class,
            () -> GlassesHostRegistry.all()
                .clear());
    }

    private static final class TestHost implements DisplayHost {

        private final long terminalId;
        private final GlassesSurface surface;

        private TestHost(long terminalId) {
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
