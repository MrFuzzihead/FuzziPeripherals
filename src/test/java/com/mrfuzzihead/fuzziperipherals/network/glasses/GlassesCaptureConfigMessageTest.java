package com.mrfuzzihead.fuzziperipherals.network.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

class GlassesCaptureConfigMessageTest {

    @Test
    void roundTripsConfig() {
        GlassesCaptureConfigMessage message = new GlassesCaptureConfigMessage(
            7L,
            GlassesCaptureConfigMessage.DRAG,
            4,
            2);
        ByteBuf buffer = Unpooled.buffer();
        message.toBytes(buffer);
        GlassesCaptureConfigMessage decoded = new GlassesCaptureConfigMessage();
        decoded.fromBytes(buffer);
        assertEquals(7L, decoded.getTerminalId());
        assertEquals(GlassesCaptureConfigMessage.DRAG, decoded.getType());
        assertEquals(4, decoded.getValue());
        assertEquals(2, decoded.getValue2());
    }

    @Test
    void rejectsTruncatedConfig() {
        assertThrows(
            IllegalArgumentException.class,
            () -> new GlassesCaptureConfigMessage().fromBytes(Unpooled.buffer()));
    }
}
