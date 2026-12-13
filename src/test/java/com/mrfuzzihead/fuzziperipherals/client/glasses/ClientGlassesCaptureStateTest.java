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

    @Test
    void defaultsMatchTheCaptureControlContract() {
        ClientGlassesCaptureState.resetForTest();
        assertEquals(0x2A00FF00, ClientGlassesCaptureState.background);
        assertFalse(ClientGlassesCaptureState.keyRepeat);
        assertEquals(4, ClientGlassesCaptureState.dragThreshold);
        assertEquals(2, ClientGlassesCaptureState.dragPeriod);
        assertFalse(ClientGlassesCaptureState.stopped);
        assertTrue(ClientGlassesCaptureState.hudVisible);
    }

    @Test
    void negativeDragParametersClampToZero() {
        ClientGlassesCaptureState.apply(new GlassesCaptureConfigMessage(1L, GlassesCaptureConfigMessage.DRAG, -3, -1));
        assertEquals(0, ClientGlassesCaptureState.dragThreshold);
        assertEquals(0, ClientGlassesCaptureState.dragPeriod);
    }

    @Test
    void unknownConfigTypeIsIgnored() {
        int background = ClientGlassesCaptureState.background;
        boolean repeat = ClientGlassesCaptureState.keyRepeat;
        int threshold = ClientGlassesCaptureState.dragThreshold;
        int period = ClientGlassesCaptureState.dragPeriod;
        boolean stopped = ClientGlassesCaptureState.stopped;
        boolean hud = ClientGlassesCaptureState.hudVisible;

        ClientGlassesCaptureState.apply(new GlassesCaptureConfigMessage(1L, 99, 1, 1));

        assertEquals(background, ClientGlassesCaptureState.background);
        assertEquals(repeat, ClientGlassesCaptureState.keyRepeat);
        assertEquals(threshold, ClientGlassesCaptureState.dragThreshold);
        assertEquals(period, ClientGlassesCaptureState.dragPeriod);
        assertEquals(stopped, ClientGlassesCaptureState.stopped);
        assertEquals(hud, ClientGlassesCaptureState.hudVisible);
    }

}
