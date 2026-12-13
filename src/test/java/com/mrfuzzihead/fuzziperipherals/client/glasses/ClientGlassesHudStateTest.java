package com.mrfuzzihead.fuzziperipherals.client.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesHudConfigMessage;

/** Passive HUD state is terminal-filtered and fully reset by lifecycle clears. */
class ClientGlassesHudStateTest {

    @BeforeEach
    @AfterEach
    void reset() {
        ClientGlassesHudState.clearAll();
    }

    @Test
    void defaultsToHiddenWithNoTerminal() {
        assertEquals(0L, ClientGlassesHudState.getTerminalId());
        assertEquals(0, ClientGlassesHudState.getBackground());
        assertEquals(0.0F, ClientGlassesHudState.getBackgroundAlpha());
        assertFalse(ClientGlassesHudState.isVisible());
    }

    @Test
    void appliesBackgroundAndVisibilityIndependently() {
        ClientGlassesHudState.apply(background(7L, 0x112233, 128));
        assertEquals(7L, ClientGlassesHudState.getTerminalId());
        assertEquals(0x112233, ClientGlassesHudState.getBackground());
        assertEquals(128 / 255.0F, ClientGlassesHudState.getBackgroundAlpha());
        assertFalse(ClientGlassesHudState.isVisible());

        ClientGlassesHudState.apply(visible(7L, true));
        assertTrue(ClientGlassesHudState.isVisible());
        assertEquals(0x112233, ClientGlassesHudState.getBackground());

        ClientGlassesHudState.apply(visible(7L, false));
        assertFalse(ClientGlassesHudState.isVisible());
        assertEquals(0x112233, ClientGlassesHudState.getBackground());
    }

    @Test
    void ignoresPacketsFromAnotherTerminalAfterTheFirstOne() {
        ClientGlassesHudState.apply(background(7L, 0x112233, 255));
        ClientGlassesHudState.apply(background(8L, 0x445566, 255));
        ClientGlassesHudState.apply(visible(8L, true));

        assertEquals(7L, ClientGlassesHudState.getTerminalId());
        assertEquals(0x112233, ClientGlassesHudState.getBackground());
        assertFalse(ClientGlassesHudState.isVisible());
    }

    @Test
    void clearOnlyResetsTheMatchingTerminal() {
        ClientGlassesHudState.apply(background(7L, 0x112233, 255));
        ClientGlassesHudState.apply(visible(7L, true));

        ClientGlassesHudState.clear(8L);
        assertEquals(7L, ClientGlassesHudState.getTerminalId());
        assertTrue(ClientGlassesHudState.isVisible());

        ClientGlassesHudState.clear(7L);
        assertEquals(0L, ClientGlassesHudState.getTerminalId());
        assertFalse(ClientGlassesHudState.isVisible());
    }

    @Test
    void clearAllResetsEverything() {
        ClientGlassesHudState.apply(background(7L, 0x112233, 255));
        ClientGlassesHudState.apply(visible(7L, true));

        ClientGlassesHudState.clearAll();

        assertEquals(0L, ClientGlassesHudState.getTerminalId());
        assertEquals(0, ClientGlassesHudState.getBackground());
        assertEquals(0.0F, ClientGlassesHudState.getBackgroundAlpha());
        assertFalse(ClientGlassesHudState.isVisible());
    }

    @Test
    void ignoresInvalidPackets() {
        ClientGlassesHudState.apply(null);
        ClientGlassesHudState.apply(new GlassesHudConfigMessage(0L, GlassesHudConfigMessage.VISIBLE, 0, 0, 1));

        assertEquals(0L, ClientGlassesHudState.getTerminalId());
        assertFalse(ClientGlassesHudState.isVisible());
    }

    private static GlassesHudConfigMessage background(long terminalId, int color, int alpha) {
        return new GlassesHudConfigMessage(terminalId, GlassesHudConfigMessage.BACKGROUND, color, alpha, 0);
    }

    private static GlassesHudConfigMessage visible(long terminalId, boolean visible) {
        return new GlassesHudConfigMessage(terminalId, GlassesHudConfigMessage.VISIBLE, 0, 0, visible ? 1 : 0);
    }
}
