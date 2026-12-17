package com.mrfuzzihead.fuzziperipherals.network.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

/** Byte-level boundaries for the W3a resolution request and reply frames. */
class GlassesResolutionMessageBoundsTest {

    private static final int REQUEST_BYTES = 12;
    private static final int REPLY_BYTES = 20;

    @Test
    void requestFrameIsExactlyTwelveBytes() {
        ByteBuf buffer = Unpooled.buffer();
        new GlassesResolutionRequestMessage(42L, 3).toBytes(buffer);
        assertEquals(REQUEST_BYTES, buffer.readableBytes());
    }

    @Test
    void replyFrameIsExactlyTwentyBytes() {
        ByteBuf buffer = Unpooled.buffer();
        new GlassesResolutionReplyMessage(42L, 3, 427, 240).toBytes(buffer);
        assertEquals(REPLY_BYTES, buffer.readableBytes());
    }

    @Test
    void requestShorterThanTwelveBytesIsTruncated() {
        assertThrows(
            IllegalArgumentException.class,
            () -> new GlassesResolutionRequestMessage().fromBytes(filled(REQUEST_BYTES - 1)));
    }

    @Test
    void replyShorterThanTwentyBytesIsTruncated() {
        assertThrows(
            IllegalArgumentException.class,
            () -> new GlassesResolutionReplyMessage().fromBytes(filled(REPLY_BYTES - 1)));
    }

    @Test
    void trailingBytesAreIgnoredByBothFrames() {
        ByteBuf request = Unpooled.buffer();
        new GlassesResolutionRequestMessage(42L, 3).toBytes(request);
        request.writeInt(0xDEADBEEF);
        GlassesResolutionRequestMessage decodedRequest = new GlassesResolutionRequestMessage();
        decodedRequest.fromBytes(request);
        assertEquals(42L, decodedRequest.getTerminalId());
        assertEquals(3, decodedRequest.getSequence());

        ByteBuf reply = Unpooled.buffer();
        new GlassesResolutionReplyMessage(42L, 3, 427, 240).toBytes(reply);
        reply.writeLong(0xDEADBEEFL);
        GlassesResolutionReplyMessage decodedReply = new GlassesResolutionReplyMessage();
        decodedReply.fromBytes(reply);
        assertEquals(427, decodedReply.getWidth());
        assertEquals(240, decodedReply.getHeight());
    }

    @Test
    void replyAcceptsTheLargestAllowedDimensionInEitherAxis() {
        ByteBuf buffer = Unpooled.buffer();
        new GlassesResolutionReplyMessage(
            42L,
            0,
            GlassesResolutionReplyMessage.MAX_DIMENSION,
            GlassesResolutionReplyMessage.MAX_DIMENSION).toBytes(buffer);
        GlassesResolutionReplyMessage decoded = new GlassesResolutionReplyMessage();
        decoded.fromBytes(buffer);
        assertEquals(GlassesResolutionReplyMessage.MAX_DIMENSION, decoded.getWidth());
        assertEquals(GlassesResolutionReplyMessage.MAX_DIMENSION, decoded.getHeight());
    }

    @Test
    void replyRejectsOnePixelPastTheDimensionCap() {
        assertThrows(
            IllegalArgumentException.class,
            () -> decodeReply(42L, 0, GlassesResolutionReplyMessage.MAX_DIMENSION + 1, 240));
        assertThrows(
            IllegalArgumentException.class,
            () -> decodeReply(42L, 0, 427, GlassesResolutionReplyMessage.MAX_DIMENSION + 1));
    }

    @Test
    void replyRejectsNonPositiveDimensions() {
        assertThrows(IllegalArgumentException.class, () -> decodeReply(42L, 0, 0, 240));
        assertThrows(IllegalArgumentException.class, () -> decodeReply(42L, 0, 427, 0));
        assertThrows(IllegalArgumentException.class, () -> decodeReply(42L, 0, -1, 240));
        assertThrows(IllegalArgumentException.class, () -> decodeReply(42L, 0, 427, -1));
    }

    @Test
    void replyRejectsANegativeSequence() {
        assertThrows(IllegalArgumentException.class, () -> decodeReply(42L, -1, 427, 240));
    }

    private static GlassesResolutionReplyMessage decodeReply(long terminalId, int sequence, int width, int height) {
        ByteBuf buffer = Unpooled.buffer();
        new GlassesResolutionReplyMessage(terminalId, sequence, width, height).toBytes(buffer);
        GlassesResolutionReplyMessage decoded = new GlassesResolutionReplyMessage();
        decoded.fromBytes(buffer);
        return decoded;
    }

    private static ByteBuf filled(int bytes) {
        ByteBuf buffer = Unpooled.buffer(bytes);
        buffer.writeZero(bytes);
        return buffer;
    }
}
