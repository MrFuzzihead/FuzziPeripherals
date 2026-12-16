package com.mrfuzzihead.fuzziperipherals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;

/** W4b config defaults; tests may force the flag through the public static fields. */
class GlassesWorldConfigTest {

    @Test
    void worldConfigDefaultsAreDisabledAndBounded() {
        assertFalse(Config.glassesWorldEnabled);
        assertEquals(64, Config.glassesMaxWorldObjects);
        assertEquals(4, Config.glassesMaxWorldDepth);
        assertEquals(256, Config.glassesMaxWorldExtent);
        assertEquals(512, Config.glassesMaxWorldFrameSize);
        assertEquals(128, Config.glassesWorldMaxRange);
        assertEquals(16, Config.glassesWorldFade);
        assertEquals(2, Config.glassesWorldDefaultInterpolationTicks);
        assertEquals(20, Config.glassesMaxWorldInterpolationTicks);
    }
}
