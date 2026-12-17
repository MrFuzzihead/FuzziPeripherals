package com.mrfuzzihead.fuzziperipherals.network.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

class GlassesCaptureMessageTest {

    @Test
    void roundTripsCaptureEvent() {
        GlassesCaptureMessage message = new GlassesCaptureMessage(
            42L,
            GlassesCaptureMessage.MOUSE_DOWN,
            3,
            4,
            10,
            20,
            -1,
            2);
        ByteBuf buffer = Unpooled.buffer();
        message.toBytes(buffer);
        GlassesCaptureMessage decoded = new GlassesCaptureMessage();
        decoded.fromBytes(buffer);
        assertEquals(42L, decoded.getTerminalId());
        assertEquals(GlassesCaptureMessage.MOUSE_DOWN, decoded.getType());
        assertEquals(3, decoded.getKey());
        assertEquals(10, decoded.getMouseX());
        assertEquals(-1, decoded.getWheel());
        assertEquals(2, decoded.getButton());
    }

    @Test
    void rejectsTruncatedCaptureEvent() {
        assertThrows(IllegalArgumentException.class, () -> new GlassesCaptureMessage().fromBytes(Unpooled.buffer()));
    }
}
