package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesHostRegistry;

class GlassesServerEventsResetTest {

    @AfterEach
    void clearRegistry() {
        GlassesHostRegistry.clear();
        GlassesServerEvents.reset();
    }

    @Test
    void resetDoesNotDropAlreadyValidatedHosts() {
        TileGlassesDebugHost host = new TileGlassesDebugHost();
        long terminalId = host.getOrCreateTerminalId();
        GlassesHostRegistry.register(host);

        GlassesServerEvents.reset();

        assertSame(host, GlassesHostRegistry.get(terminalId));
    }
}
