package com.mrfuzzihead.fuzziperipherals.network.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

class GlassesResolutionMessageTest {

    @Test
    void requestRoundTrips() {
        ByteBuf buffer = Unpooled.buffer();
        new GlassesResolutionRequestMessage(42L, 3).toBytes(buffer);
        GlassesResolutionRequestMessage decoded = new GlassesResolutionRequestMessage();
        decoded.fromBytes(buffer);
        assertEquals(42L, decoded.getTerminalId());
        assertEquals(3, decoded.getSequence());
    }

    @Test
    void replyRoundTrips() {
        ByteBuf buffer = Unpooled.buffer();
        new GlassesResolutionReplyMessage(42L, 3, 427, 240).toBytes(buffer);
        GlassesResolutionReplyMessage decoded = new GlassesResolutionReplyMessage();
        decoded.fromBytes(buffer);
        assertEquals(42L, decoded.getTerminalId());
        assertEquals(3, decoded.getSequence());
        assertEquals(427, decoded.getWidth());
        assertEquals(240, decoded.getHeight());
    }

    @Test
    void malformedMessagesAreRejected() {
        assertThrows(
            IllegalArgumentException.class,
            () -> new GlassesResolutionRequestMessage().fromBytes(Unpooled.buffer(4)));
        assertThrows(
            IllegalArgumentException.class,
            () -> new GlassesResolutionReplyMessage().fromBytes(Unpooled.buffer(8)));

        ByteBuf negativeSequence = Unpooled.buffer();
        new GlassesResolutionRequestMessage(1L, 0).toBytes(negativeSequence);
        negativeSequence.setInt(8, -1);
        assertThrows(
            IllegalArgumentException.class,
            () -> new GlassesResolutionRequestMessage().fromBytes(negativeSequence));

        ByteBuf zeroSize = Unpooled.buffer();
        new GlassesResolutionReplyMessage(1L, 0, 1, 1).toBytes(zeroSize);
        zeroSize.setInt(12, 0);
        assertThrows(IllegalArgumentException.class, () -> new GlassesResolutionReplyMessage().fromBytes(zeroSize));
    }
}
