package com.mrfuzzihead.fuzziperipherals;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Baubles glasses integration config defaults. */
class GlassesBaublesConfigTest {

    @Test
    void baublesConfigDefaultsEnableDedicatedSlotWithHelmetFallback() {
        assertTrue(Config.glassesBaublesEnabled);
        assertFalse(Config.glassesBaublesOnly);
    }
}
