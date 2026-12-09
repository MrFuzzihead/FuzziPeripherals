package com.mrfuzzihead.fuzziperipherals.core.adapter;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.api.peripheral.Ignore;

class AdapterBlacklistTest {

    @AfterEach
    void reset() {
        AdapterBlacklist.clear();
    }

    @Test
    void matchesConfiguredClassNamesCaseInsensitively() {
        AdapterBlacklist.reload(new String[] { HiddenTile.class.getName() });
        assertTrue(AdapterBlacklist.isBlacklisted(HiddenTile.class));
        assertFalse(AdapterBlacklist.isBlacklisted(VisibleTile.class));
    }

    @Test
    void honoursIgnoreAnnotationAndMarkerField() {
        assertTrue(AdapterBlacklist.isBlacklisted(IgnoredTile.class));
        assertTrue(AdapterBlacklist.isBlacklisted(MarkedTile.class));
        assertFalse(AdapterBlacklist.isBlacklisted(VisibleTile.class));
    }

    @Test
    void acceptsImcAdditions() {
        AdapterBlacklist.add(HiddenTile.class.getName());
        assertTrue(AdapterBlacklist.isBlacklisted(HiddenTile.class));
    }

    @Ignore
    static final class IgnoredTile {
    }

    static final class MarkedTile {

        public static final boolean OPENPERIPHERAL_IGNORE = true;
    }

    static final class HiddenTile {
    }

    static final class VisibleTile {
    }
}
