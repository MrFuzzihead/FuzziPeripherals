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
        ClientGlassesCaptureState.resetForTest();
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

    @Test
    void setActiveTerminalResetsStateAndGatesPackets() {
        ClientGlassesHudState.apply(background(7L, 0x112233, 255));
        ClientGlassesHudState.apply(visible(7L, true));

        ClientGlassesHudState.setActiveTerminal(8L);

        assertEquals(0L, ClientGlassesHudState.getTerminalId());
        assertEquals(0, ClientGlassesHudState.getBackground());
        assertFalse(ClientGlassesHudState.isVisible());

        ClientGlassesHudState.apply(background(7L, 0x445566, 255));
        assertEquals(0L, ClientGlassesHudState.getTerminalId());

        ClientGlassesHudState.apply(background(8L, 0x778899, 255));
        assertEquals(8L, ClientGlassesHudState.getTerminalId());
        assertEquals(0x778899, ClientGlassesHudState.getBackground());
    }

    @Test
    void setActiveTerminalToTheSameIdKeepsState() {
        ClientGlassesHudState.setActiveTerminal(7L);
        ClientGlassesHudState.apply(background(7L, 0x112233, 255));
        ClientGlassesHudState.apply(visible(7L, true));

        ClientGlassesHudState.setActiveTerminal(7L);

        assertEquals(7L, ClientGlassesHudState.getTerminalId());
        assertEquals(0x112233, ClientGlassesHudState.getBackground());
        assertTrue(ClientGlassesHudState.isVisible());
    }

    @Test
    void setActiveTerminalZeroReopensFiltering() {
        ClientGlassesHudState.setActiveTerminal(7L);
        ClientGlassesHudState.apply(background(7L, 0x112233, 255));

        ClientGlassesHudState.setActiveTerminal(0L);
        ClientGlassesHudState.apply(background(9L, 0x445566, 255));

        assertEquals(9L, ClientGlassesHudState.getTerminalId());
        assertEquals(0x445566, ClientGlassesHudState.getBackground());
    }

    @Test
    void clearOfTheActiveTerminalAllowsANewOne() {
        ClientGlassesHudState.apply(background(7L, 0x112233, 255));

        ClientGlassesHudState.clear(7L);
        ClientGlassesHudState.apply(background(9L, 0x445566, 255));

        assertEquals(9L, ClientGlassesHudState.getTerminalId());
        assertEquals(0x445566, ClientGlassesHudState.getBackground());
    }

    @Test
    void clearWithANonPositiveIdResetsEverything() {
        ClientGlassesHudState.apply(background(7L, 0x112233, 255));
        ClientGlassesHudState.apply(visible(7L, true));

        ClientGlassesHudState.clear(0L);

        assertEquals(0L, ClientGlassesHudState.getTerminalId());
        assertEquals(0, ClientGlassesHudState.getBackground());
        assertFalse(ClientGlassesHudState.isVisible());
    }

    @Test
    void alphaIsQuantizedAtWireBoundaries() {
        ClientGlassesHudState.apply(background(7L, 0, 0));
        assertEquals(0.0F, ClientGlassesHudState.getBackgroundAlpha());

        ClientGlassesHudState.apply(background(7L, 0, 1));
        assertEquals(1 / 255.0F, ClientGlassesHudState.getBackgroundAlpha());

        ClientGlassesHudState.apply(background(7L, 0, 254));
        assertEquals(254 / 255.0F, ClientGlassesHudState.getBackgroundAlpha());

        ClientGlassesHudState.apply(background(7L, 0, 255));
        assertEquals(1.0F, ClientGlassesHudState.getBackgroundAlpha());
    }

    @Test
    void backgroundColorIsMaskedToRgb() {
        ClientGlassesHudState.apply(background(7L, 0xFF112233, 255));

        assertEquals(0x112233, ClientGlassesHudState.getBackground());
    }

    @Test
    void visibilityAcceptsAnyNonZeroValue() {
        ClientGlassesHudState.apply(visibleValue(7L, 2));
        assertTrue(ClientGlassesHudState.isVisible());

        ClientGlassesHudState.apply(visibleValue(7L, -1));
        assertTrue(ClientGlassesHudState.isVisible());

        ClientGlassesHudState.apply(visibleValue(7L, 0));
        assertFalse(ClientGlassesHudState.isVisible());
    }

    @Test
    void passiveVisibilityIsIndependentOfTheCaptureHudToggle() {
        ClientGlassesCaptureState.hudVisible = false;
        ClientGlassesHudState.apply(visible(7L, true));
        assertTrue(ClientGlassesHudState.isVisible());

        ClientGlassesCaptureState.hudVisible = true;
        ClientGlassesHudState.apply(visible(7L, false));
        assertFalse(ClientGlassesHudState.isVisible());
        assertTrue(ClientGlassesCaptureState.hudVisible);
    }

    private static GlassesHudConfigMessage background(long terminalId, int color, int alpha) {
        return new GlassesHudConfigMessage(terminalId, GlassesHudConfigMessage.BACKGROUND, color, alpha, 0);
    }

    private static GlassesHudConfigMessage visible(long terminalId, boolean visible) {
        return visibleValue(terminalId, visible ? 1 : 0);
    }

    private static GlassesHudConfigMessage visibleValue(long terminalId, int value) {
        return new GlassesHudConfigMessage(terminalId, GlassesHudConfigMessage.VISIBLE, 0, 0, value);
    }
}
