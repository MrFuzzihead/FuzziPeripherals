package com.mrfuzzihead.fuzziperipherals.network.neural;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

class NeuralOpenRequestMessageTest {

    @Test
    void roundTripsAFixedSingleByteVersion() {
        NeuralOpenRequestMessage message = new NeuralOpenRequestMessage();
        assertEquals(NeuralOpenRequestMessage.PROTOCOL_VERSION, message.getVersion());
        assertTrue(message.isSupportedVersion());
        ByteBuf buffer = Unpooled.buffer();
        message.toBytes(buffer);
        assertEquals(1, buffer.readableBytes());

        NeuralOpenRequestMessage decoded = new NeuralOpenRequestMessage();
        decoded.fromBytes(buffer);
        assertEquals(NeuralOpenRequestMessage.PROTOCOL_VERSION, decoded.getVersion());
        assertTrue(decoded.isSupportedVersion());
    }

    @Test
    void rejectsEmptyExtraAndUnsupportedVersionPayloads() {
        assertThrows(IllegalArgumentException.class, () -> new NeuralOpenRequestMessage().fromBytes(Unpooled.buffer()));
        assertThrows(
            IllegalArgumentException.class,
            () -> new NeuralOpenRequestMessage().fromBytes(
                Unpooled.buffer()
                    .writeByte(1)
                    .writeByte(0)));
        assertThrows(
            IllegalArgumentException.class,
            () -> new NeuralOpenRequestMessage().fromBytes(
                Unpooled.buffer()
                    .writeByte(99)));
        assertThrows(IllegalArgumentException.class, () -> new NeuralOpenRequestMessage().fromBytes(null));
        assertThrows(IllegalArgumentException.class, () -> new NeuralOpenRequestMessage().toBytes(null));
    }
}
