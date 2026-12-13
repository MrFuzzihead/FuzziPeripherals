package com.mrfuzzihead.fuzziperipherals.client.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesCaptureConfigMessage;

class ClientGlassesCaptureStateTest {

    @AfterEach
    void reset() {
        ClientGlassesCaptureState.background = 0x2A00FF00;
        ClientGlassesCaptureState.keyRepeat = false;
        ClientGlassesCaptureState.dragThreshold = 4;
        ClientGlassesCaptureState.dragPeriod = 2;
        ClientGlassesCaptureState.stopped = false;
        ClientGlassesCaptureState.hudVisible = true;
    }

    @Test
    void appliesBackgroundKeyRepeatDragHudAndStop() {
        ClientGlassesCaptureState
            .apply(new GlassesCaptureConfigMessage(1L, GlassesCaptureConfigMessage.BACKGROUND, 0x44112233, 0));
        assertEquals(0x44112233, ClientGlassesCaptureState.background);

        ClientGlassesCaptureState
            .apply(new GlassesCaptureConfigMessage(1L, GlassesCaptureConfigMessage.KEY_REPEAT, 1, 0));
        assertTrue(ClientGlassesCaptureState.keyRepeat);

        ClientGlassesCaptureState.apply(new GlassesCaptureConfigMessage(1L, GlassesCaptureConfigMessage.DRAG, 6, 3));
        assertEquals(6, ClientGlassesCaptureState.dragThreshold);
        assertEquals(3, ClientGlassesCaptureState.dragPeriod);

        ClientGlassesCaptureState.apply(new GlassesCaptureConfigMessage(1L, GlassesCaptureConfigMessage.HUD, 0, 0));
        assertFalse(ClientGlassesCaptureState.hudVisible);

        ClientGlassesCaptureState.apply(new GlassesCaptureConfigMessage(1L, GlassesCaptureConfigMessage.STOP, 0, 0));
        assertTrue(ClientGlassesCaptureState.stopped);
    }
}
