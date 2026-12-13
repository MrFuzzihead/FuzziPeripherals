package com.mrfuzzihead.fuzziperipherals.network.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

/** Codec coverage for the dedicated passive HUD message snapshot. */
class GlassesMessageSnapshotMessageTest {

    private int maxMessages;
    private int maxLength;
    private int maxBytes;

    @BeforeEach
    void captureConfig() {
        maxMessages = Config.glassesMaxMessages;
        maxLength = Config.glassesMaxMessageLength;
        maxBytes = Config.glassesMaxMessageBytes;
    }

    @AfterEach
    void restoreConfig() {
        Config.glassesMaxMessages = maxMessages;
        Config.glassesMaxMessageLength = maxLength;
        Config.glassesMaxMessageBytes = maxBytes;
    }

    @Test
    void roundTripsAllFieldsIncludingUtf8() {
        List<GlassesMessageSnapshotMessage.Entry> entries = Arrays.asList(
            new GlassesMessageSnapshotMessage.Entry(1, 10, 0x112233, 0.25F, "hello"),
            new GlassesMessageSnapshotMessage.Entry(2, 11, 0x445566, 1.0F, "h\u00E9llo \u2713"),
            new GlassesMessageSnapshotMessage.Entry(3, 12, 0x778899, 0.0F, ""));

        GlassesMessageSnapshotMessage decoded = roundTrip(new GlassesMessageSnapshotMessage(42L, 7, entries));

        assertEquals(42L, decoded.getTerminalId());
        assertEquals(7, decoded.getRevision());
        assertEquals(
            3,
            decoded.getMessages()
                .size());
        assertEquals(
            1,
            decoded.getMessages()
                .get(0)
                .getId());
        assertEquals(
            10,
            decoded.getMessages()
                .get(0)
                .getCreatedTick());
        assertEquals(
            0x112233,
            decoded.getMessages()
                .get(0)
                .getColor());
        assertEquals(
            0.25F,
            decoded.getMessages()
                .get(0)
                .getAlpha());
        assertEquals(
            "hello",
            decoded.getMessages()
                .get(0)
                .getText());
        assertEquals(
            "h\u00E9llo \u2713",
            decoded.getMessages()
                .get(1)
                .getText());
        assertEquals(
            "",
            decoded.getMessages()
                .get(2)
                .getText());
    }

    @Test
    void roundTripsAnEmptySnapshot() {
        GlassesMessageSnapshotMessage decoded = roundTrip(new GlassesMessageSnapshotMessage(9L, 0, null));
        assertEquals(9L, decoded.getTerminalId());
        assertEquals(
            0,
            decoded.getMessages()
                .size());
    }

    @Test
    void encodeTruncatesTextToTheConfiguredLength() {
        Config.glassesMaxMessageLength = 4;
        List<GlassesMessageSnapshotMessage.Entry> entries = new ArrayList<>();
        entries.add(new GlassesMessageSnapshotMessage.Entry(1, 0, 0xFFFFFF, 1.0F, "abcdef"));

        GlassesMessageSnapshotMessage decoded = roundTrip(new GlassesMessageSnapshotMessage(1L, 1, entries));

        assertEquals(
            "abcd",
            decoded.getMessages()
                .get(0)
                .getText());
    }

    @Test
    void encodeCapsTheMessageCount() {
        Config.glassesMaxMessages = 2;
        List<GlassesMessageSnapshotMessage.Entry> entries = new ArrayList<>();
        entries.add(new GlassesMessageSnapshotMessage.Entry(1, 0, 0xFFFFFF, 1.0F, "one"));
        entries.add(new GlassesMessageSnapshotMessage.Entry(2, 0, 0xFFFFFF, 1.0F, "two"));
        entries.add(new GlassesMessageSnapshotMessage.Entry(3, 0, 0xFFFFFF, 1.0F, "three"));

        GlassesMessageSnapshotMessage decoded = roundTrip(new GlassesMessageSnapshotMessage(1L, 1, entries));

        assertEquals(
            2,
            decoded.getMessages()
                .size());
        assertEquals(
            "one",
            decoded.getMessages()
                .get(0)
                .getText());
        assertEquals(
            "two",
            decoded.getMessages()
                .get(1)
                .getText());
    }

    @Test
    void encodeDropsEntriesThatWouldExceedTheByteCap() {
        Config.glassesMaxMessageBytes = 16 + 18 + 3;
        List<GlassesMessageSnapshotMessage.Entry> entries = new ArrayList<>();
        entries.add(new GlassesMessageSnapshotMessage.Entry(1, 0, 0xFFFFFF, 1.0F, "abc"));
        entries.add(new GlassesMessageSnapshotMessage.Entry(2, 0, 0xFFFFFF, 1.0F, "def"));

        GlassesMessageSnapshotMessage decoded = roundTrip(new GlassesMessageSnapshotMessage(1L, 1, entries));

        assertEquals(
            1,
            decoded.getMessages()
                .size());
        assertEquals(
            "abc",
            decoded.getMessages()
                .get(0)
                .getText());
    }

    @Test
    void decodeRejectsAnOversizedCount() {
        Config.glassesMaxMessages = 1;
        ByteBuf buffer = Unpooled.buffer();
        buffer.writeLong(1L);
        buffer.writeInt(1);
        buffer.writeInt(2);

        assertThrows(IllegalArgumentException.class, () -> new GlassesMessageSnapshotMessage().fromBytes(buffer));
    }

    @Test
    void decodeRejectsAnInvalidTerminal() {
        ByteBuf buffer = Unpooled.buffer();
        buffer.writeLong(0L);
        buffer.writeInt(1);
        buffer.writeInt(0);

        assertThrows(IllegalArgumentException.class, () -> new GlassesMessageSnapshotMessage().fromBytes(buffer));
    }

    @Test
    void decodeRejectsATruncatedEntryHeader() {
        ByteBuf buffer = Unpooled.buffer();
        buffer.writeLong(1L);
        buffer.writeInt(1);
        buffer.writeInt(1);
        buffer.writeInt(1);

        assertThrows(IllegalArgumentException.class, () -> new GlassesMessageSnapshotMessage().fromBytes(buffer));
    }

    @Test
    void decodeRejectsAnOverlongTextLengthField() {
        Config.glassesMaxMessageLength = 4;
        ByteBuf buffer = Unpooled.buffer();
        buffer.writeLong(1L);
        buffer.writeInt(1);
        buffer.writeInt(1);
        buffer.writeInt(1);
        buffer.writeInt(0);
        buffer.writeInt(0xFFFFFF);
        buffer.writeFloat(1.0F);
        buffer.writeShort(17);

        assertThrows(IllegalArgumentException.class, () -> new GlassesMessageSnapshotMessage().fromBytes(buffer));
    }

    @Test
    void decodeRejectsTruncatedText() {
        ByteBuf buffer = Unpooled.buffer();
        buffer.writeLong(1L);
        buffer.writeInt(1);
        buffer.writeInt(1);
        buffer.writeInt(1);
        buffer.writeInt(0);
        buffer.writeInt(0xFFFFFF);
        buffer.writeFloat(1.0F);
        buffer.writeShort(5);
        buffer.writeByte('a');

        assertThrows(IllegalArgumentException.class, () -> new GlassesMessageSnapshotMessage().fromBytes(buffer));
    }

    @Test
    void decodeRejectsMalformedUtf8() {
        byte[] bad = new byte[] { (byte) 0xFF, (byte) 0xFE };
        ByteBuf buffer = Unpooled.buffer();
        buffer.writeLong(1L);
        buffer.writeInt(1);
        buffer.writeInt(1);
        buffer.writeInt(1);
        buffer.writeInt(0);
        buffer.writeInt(0xFFFFFF);
        buffer.writeFloat(1.0F);
        buffer.writeShort(bad.length);
        buffer.writeBytes(bad);

        assertThrows(IllegalArgumentException.class, () -> new GlassesMessageSnapshotMessage().fromBytes(buffer));
    }

    @Test
    void decodeRejectsASnapshotOverTheByteCap() {
        Config.glassesMaxMessageBytes = 20;
        byte[] text = "ab".getBytes(StandardCharsets.UTF_8);
        ByteBuf buffer = Unpooled.buffer();
        buffer.writeLong(1L);
        buffer.writeInt(1);
        buffer.writeInt(1);
        buffer.writeInt(1);
        buffer.writeInt(0);
        buffer.writeInt(0xFFFFFF);
        buffer.writeFloat(1.0F);
        buffer.writeShort(text.length);
        buffer.writeBytes(text);

        assertThrows(IllegalArgumentException.class, () -> new GlassesMessageSnapshotMessage().fromBytes(buffer));
    }

    @Test
    void decodeRejectsATruncatedHeader() {
        assertThrows(
            IllegalArgumentException.class,
            () -> new GlassesMessageSnapshotMessage().fromBytes(Unpooled.buffer()));
    }

    private static GlassesMessageSnapshotMessage roundTrip(GlassesMessageSnapshotMessage message) {
        ByteBuf buffer = Unpooled.buffer();
        message.toBytes(buffer);
        GlassesMessageSnapshotMessage decoded = new GlassesMessageSnapshotMessage();
        decoded.fromBytes(buffer);
        return decoded;
    }
}
