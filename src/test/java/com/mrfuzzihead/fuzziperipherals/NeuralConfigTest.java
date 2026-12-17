package com.mrfuzzihead.fuzziperipherals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** N1 config defaults for the neural interface computer module. */
class NeuralConfigTest {

    @Test
    void neuralDefaultsAreSafeAndDocumented() {
        assertFalse(Config.neuralEnabled, "experimental neural module defaults off");
        assertTrue(Config.neuralCrafting);
        assertTrue(Config.neuralDebugHotkeyEnabled);
        assertEquals(2, Config.neuralOpenRequestsPerSecond);
        assertTrue(Config.neuralOpenRequestsPerSecond >= 1 && Config.neuralOpenRequestsPerSecond <= 10);
        assertTrue(Config.neuralAuditLog);
        assertEquals("neural", Config.CATEGORY_NEURAL);
    }
}
