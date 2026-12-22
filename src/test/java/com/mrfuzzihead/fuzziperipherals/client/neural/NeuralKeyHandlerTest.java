package com.mrfuzzihead.fuzziperipherals.client.neural;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.lwjgl.input.Keyboard;

class NeuralKeyHandlerTest {

    @Test
    void opensOnlyWhenEnabledHotkeyEnabledAndWearing() {
        assertTrue(NeuralKeyHandler.canRequest(true, true, true));
        assertFalse(NeuralKeyHandler.canRequest(false, true, true));
        assertFalse(NeuralKeyHandler.canRequest(true, false, true));
        assertFalse(NeuralKeyHandler.canRequest(true, true, false));
    }

    @Test
    void linksRequestRequiresEnabledLinkGateAndWornInterface() {
        assertTrue(NeuralKeyHandler.canRequestLinks(true, true, true));
        assertFalse(NeuralKeyHandler.canRequestLinks(false, true, true));
        assertFalse(NeuralKeyHandler.canRequestLinks(true, false, true));
        assertFalse(NeuralKeyHandler.canRequestLinks(true, true, false));
    }

    @Test
    void defaultKeyAndLocalizationConstantsAreStable() {
        assertEquals(Keyboard.KEY_N, NeuralKeyHandler.DEFAULT_KEY);
        assertEquals("key.fuzziperipherals.neural_open", NeuralKeyHandler.KEY_DESCRIPTION);
        assertEquals("key.categories.fuzziperipherals", NeuralKeyHandler.KEY_CATEGORY);
        assertEquals(Keyboard.KEY_L, NeuralKeyHandler.DEFAULT_KEY_LINKS);
        assertEquals("key.fuzziperipherals.neural_links", NeuralKeyHandler.KEY_DESCRIPTION_LINKS);
    }
}
