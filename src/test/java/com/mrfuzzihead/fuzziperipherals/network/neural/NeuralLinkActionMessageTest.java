package com.mrfuzzihead.fuzziperipherals.network.neural;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import org.junit.jupiter.api.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

class NeuralLinkActionMessageTest {

    private static final UUID LINK_ID = new UUID(0x1122334455667788L, 0x99AABBCCDDEEFF01L);

    @Test
    void roundTripsAllSupportedActions() {
        assertRoundTrip(NeuralLinkActionMessage.open(), NeuralLinkActionMessage.ACTION_OPEN, 0, null);
        assertRoundTrip(NeuralLinkActionMessage.pair(42), NeuralLinkActionMessage.ACTION_PAIR, 42, null);
        assertRoundTrip(NeuralLinkActionMessage.unpair(LINK_ID), NeuralLinkActionMessage.ACTION_UNPAIR, 0, LINK_ID);
        assertRoundTrip(
            NeuralLinkActionMessage.openTerminal(LINK_ID),
            NeuralLinkActionMessage.ACTION_OPEN_TERMINAL,
            0,
            LINK_ID);
        assertRoundTrip(new NeuralLinkActionMessage(NeuralLinkActionMessage.ACTION_OPEN, 0, null), 0, 0, null);
    }

    @Test
    void constructorsRejectInvalidArguments() {
        assertThrows(IllegalArgumentException.class, () -> NeuralLinkActionMessage.pair(0));
        assertThrows(IllegalArgumentException.class, () -> NeuralLinkActionMessage.pair(-3));
        assertThrows(IllegalArgumentException.class, () -> NeuralLinkActionMessage.unpair(null));
        assertThrows(IllegalArgumentException.class, () -> NeuralLinkActionMessage.openTerminal(new UUID(0L, 0L)));
        assertThrows(IllegalArgumentException.class, () -> new NeuralLinkActionMessage(9, 0, null));
        assertThrows(
            IllegalArgumentException.class,
            () -> NeuralLinkActionMessage.pair(5)
                .toBytes(null));
        ByteBuf buffer = Unpooled.buffer();
        try {
            assertThrows(IllegalArgumentException.class, () -> new NeuralLinkActionMessage().toBytes(buffer));
        } finally {
            buffer.release();
        }
    }

    @Test
    void rejectsUnsupportedVersionUnknownActionTruncationAndExtraBytes() {
        assertInvalid(
            Unpooled.buffer()
                .writeByte(2)
                .writeByte(NeuralLinkActionMessage.ACTION_OPEN));
        assertInvalid(
            Unpooled.buffer()
                .writeByte(0));
        assertInvalid(
            Unpooled.buffer()
                .writeByte(1)
                .writeByte(9));
        assertInvalid(
            Unpooled.buffer()
                .writeByte(1)
                .writeByte(NeuralLinkActionMessage.ACTION_OPEN)
                .writeByte(0));
        assertInvalid(
            Unpooled.buffer()
                .writeByte(1)
                .writeByte(NeuralLinkActionMessage.ACTION_PAIR));
        assertInvalid(
            Unpooled.buffer()
                .writeByte(1)
                .writeByte(NeuralLinkActionMessage.ACTION_PAIR)
                .writeInt(0));
        assertInvalid(
            Unpooled.buffer()
                .writeByte(1)
                .writeByte(NeuralLinkActionMessage.ACTION_PAIR)
                .writeInt(-7));
        assertInvalid(
            Unpooled.buffer()
                .writeByte(1)
                .writeByte(NeuralLinkActionMessage.ACTION_PAIR)
                .writeInt(5)
                .writeByte(0));
        assertInvalid(
            Unpooled.buffer()
                .writeByte(1)
                .writeByte(NeuralLinkActionMessage.ACTION_UNPAIR)
                .writeLong(0L)
                .writeLong(0L));
        assertInvalid(
            Unpooled.buffer()
                .writeByte(1)
                .writeByte(NeuralLinkActionMessage.ACTION_UNPAIR)
                .writeLong(1L)
                .writeLong(2L)
                .writeByte(0));
        assertInvalid(
            Unpooled.buffer()
                .writeByte(1)
                .writeByte(NeuralLinkActionMessage.ACTION_OPEN_TERMINAL));
        assertInvalid(null);
    }

    @Test
    void invalidDecodeDoesNotLeavePartialFieldsExposed() {
        NeuralLinkActionMessage message = new NeuralLinkActionMessage();
        message.fromBytes(
            Unpooled.buffer()
                .writeByte(1)
                .writeByte(NeuralLinkActionMessage.ACTION_PAIR)
                .writeInt(9)
                .writeByte(0));
        assertFalse(message.isValid());
        assertEquals(0, message.getEntityId());
        assertNull(message.getLinkId());
    }

    private static void assertRoundTrip(NeuralLinkActionMessage out, int action, int entityId, UUID linkId) {
        ByteBuf buffer = Unpooled.buffer();
        try {
            out.toBytes(buffer);
            int expectedBytes = action == NeuralLinkActionMessage.ACTION_OPEN ? 2
                : action == NeuralLinkActionMessage.ACTION_PAIR ? 6 : 18;
            assertEquals(expectedBytes, buffer.readableBytes());
            NeuralLinkActionMessage in = new NeuralLinkActionMessage();
            assertFalse(in.isValid());
            in.fromBytes(buffer);
            assertTrue(in.isValid());
            assertTrue(in.isSupportedVersion());
            assertEquals(NeuralLinkActionMessage.PROTOCOL_VERSION, in.getVersion());
            assertEquals(action, in.getAction());
            assertEquals(entityId, in.getEntityId());
            assertEquals(linkId, in.getLinkId());
        } finally {
            buffer.release();
        }
    }

    private static void assertInvalid(ByteBuf buffer) {
        try {
            NeuralLinkActionMessage message = new NeuralLinkActionMessage();
            message.fromBytes(buffer);
            assertFalse(message.isValid());
        } finally {
            if (buffer != null) {
                buffer.release();
            }
        }
    }
}
