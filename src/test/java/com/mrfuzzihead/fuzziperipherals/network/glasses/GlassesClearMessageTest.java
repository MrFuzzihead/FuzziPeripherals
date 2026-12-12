package com.mrfuzzihead.fuzziperipherals.network.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

class GlassesClearMessageTest {

    @Test
    void roundTripsTerminalId() {
        GlassesClearMessage message = new GlassesClearMessage(12345L);
        ByteBuf buffer = Unpooled.buffer();
        message.toBytes(buffer);
        GlassesClearMessage decoded = new GlassesClearMessage();
        decoded.fromBytes(buffer);
        assertEquals(12345L, decoded.getTerminalId());
    }

    @Test
    void rejectsTruncatedHeader() {
        ByteBuf empty = Unpooled.buffer();
        assertThrows(IllegalArgumentException.class, () -> new GlassesClearMessage().fromBytes(empty));

        ByteBuf sevenBytes = Unpooled.buffer();
        sevenBytes.writeLong(1L);
        sevenBytes.writerIndex(7);
        assertThrows(IllegalArgumentException.class, () -> new GlassesClearMessage().fromBytes(sevenBytes));
    }
}
