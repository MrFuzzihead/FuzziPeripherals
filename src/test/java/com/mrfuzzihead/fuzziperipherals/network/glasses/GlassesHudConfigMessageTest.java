package com.mrfuzzihead.fuzziperipherals.network.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

class GlassesHudConfigMessageTest {

    @Test
    void roundTripsBackground() {
        GlassesHudConfigMessage decoded = roundTrip(
            new GlassesHudConfigMessage(7L, GlassesHudConfigMessage.BACKGROUND, 0x112233, 128, 0));
        assertEquals(7L, decoded.getTerminalId());
        assertEquals(GlassesHudConfigMessage.BACKGROUND, decoded.getType());
        assertEquals(0x112233, decoded.getColor());
        assertEquals(128, decoded.getAlpha());
        assertEquals(0, decoded.getValue());
    }

    @Test
    void roundTripsVisibility() {
        GlassesHudConfigMessage decoded = roundTrip(
            new GlassesHudConfigMessage(8L, GlassesHudConfigMessage.VISIBLE, 0, 0, 1));
        assertEquals(GlassesHudConfigMessage.VISIBLE, decoded.getType());
        assertEquals(1, decoded.getValue());
    }

    @Test
    void masksColorAndClampsAlpha() {
        GlassesHudConfigMessage message = new GlassesHudConfigMessage(
            1L,
            GlassesHudConfigMessage.BACKGROUND,
            0xFF112233,
            300,
            0);
        assertEquals(0x112233, message.getColor());
        assertEquals(255, message.getAlpha());
    }

    @Test
    void rejectsTruncatedPayload() {
        ByteBuf buffer = Unpooled.buffer();
        buffer.writeLong(1L);
        buffer.writeByte(GlassesHudConfigMessage.VISIBLE);
        assertThrows(IllegalArgumentException.class, () -> new GlassesHudConfigMessage().fromBytes(buffer));
    }

    @Test
    void rejectsInvalidTerminalAndType() {
        ByteBuf invalidTerminal = Unpooled.buffer();
        new GlassesHudConfigMessage(0L, GlassesHudConfigMessage.VISIBLE, 0, 0, 1).toBytes(invalidTerminal);
        assertThrows(IllegalArgumentException.class, () -> new GlassesHudConfigMessage().fromBytes(invalidTerminal));

        ByteBuf invalidType = Unpooled.buffer();
        new GlassesHudConfigMessage(1L, 99, 0, 0, 1).toBytes(invalidType);
        assertThrows(IllegalArgumentException.class, () -> new GlassesHudConfigMessage().fromBytes(invalidType));
    }

    @Test
    void clampsNegativeAlphaToZero() {
        GlassesHudConfigMessage message = new GlassesHudConfigMessage(1L, GlassesHudConfigMessage.BACKGROUND, 0, -5, 0);
        assertEquals(0, message.getAlpha());
    }

    @Test
    void keepsAlphaBoundaries() {
        assertEquals(0, new GlassesHudConfigMessage(1L, GlassesHudConfigMessage.BACKGROUND, 0, 0, 0).getAlpha());
        assertEquals(255, new GlassesHudConfigMessage(1L, GlassesHudConfigMessage.BACKGROUND, 0, 255, 0).getAlpha());
    }

    @Test
    void preservesNonBooleanVisibilityValues() {
        GlassesHudConfigMessage decoded = roundTrip(
            new GlassesHudConfigMessage(1L, GlassesHudConfigMessage.VISIBLE, 0, 0, 7));

        assertEquals(7, decoded.getValue());
    }

    @Test
    void writesExactlyTheWireSize() {
        ByteBuf buffer = Unpooled.buffer();
        new GlassesHudConfigMessage(1L, GlassesHudConfigMessage.VISIBLE, 0, 0, 1).toBytes(buffer);

        assertEquals(18, buffer.readableBytes());
    }

    @Test
    void ignoresTrailingBytes() {
        ByteBuf buffer = Unpooled.buffer();
        new GlassesHudConfigMessage(1L, GlassesHudConfigMessage.BACKGROUND, 0x112233, 128, 0).toBytes(buffer);
        buffer.writeInt(999);

        GlassesHudConfigMessage decoded = new GlassesHudConfigMessage();
        decoded.fromBytes(buffer);

        assertEquals(0x112233, decoded.getColor());
        assertEquals(128, decoded.getAlpha());
    }

    private static GlassesHudConfigMessage roundTrip(GlassesHudConfigMessage message) {
        ByteBuf buffer = Unpooled.buffer();
        message.toBytes(buffer);
        GlassesHudConfigMessage decoded = new GlassesHudConfigMessage();
        decoded.fromBytes(buffer);
        return decoded;
    }
}
