package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class GlassesInputLimiterTest {

    @Test
    void consumesOnlyConfiguredBudgetPerTick() {
        GlassesInputLimiter limiter = new GlassesInputLimiter();
        limiter.beginTick(2);
        assertTrue(limiter.consume());
        assertTrue(limiter.consume());
        assertFalse(limiter.consume());
        limiter.beginTick(1);
        assertTrue(limiter.consume());
        assertFalse(limiter.consume());
    }
}
