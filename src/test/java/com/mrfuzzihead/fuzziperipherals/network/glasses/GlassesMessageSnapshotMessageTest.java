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

    @Test
    void roundTripsThreeAndFourByteCodePoints() {
        List<GlassesMessageSnapshotMessage.Entry> entries = Arrays.asList(
            new GlassesMessageSnapshotMessage.Entry(1, 0, 0xFFFFFF, 1.0F, "\u65E5\u672C\u8A9E"),
            new GlassesMessageSnapshotMessage.Entry(2, 0, 0xFFFFFF, 1.0F, "\uD83D\uDE00"));

        GlassesMessageSnapshotMessage decoded = roundTrip(new GlassesMessageSnapshotMessage(1L, 1, entries));

        assertEquals(
            "\u65E5\u672C\u8A9E",
            decoded.getMessages()
                .get(0)
                .getText());
        assertEquals(
            "\uD83D\uDE00",
            decoded.getMessages()
                .get(1)
                .getText());
    }

    @Test
    void encodeTruncatesAtACodePointBoundaryWhenTheByteBudgetSplitsACharacter() {
        Config.glassesMaxMessageLength = 8;
        Config.glassesMaxMessageBytes = 20;
        List<GlassesMessageSnapshotMessage.Entry> entries = new ArrayList<>();
        entries.add(new GlassesMessageSnapshotMessage.Entry(1, 0, 0xFFFFFF, 1.0F, "a\u00E9b"));

        List<String> texts = encodedTexts(new GlassesMessageSnapshotMessage(1L, 1, entries));

        assertEquals(1, texts.size());
        assertEquals("a", texts.get(0), "a split two-byte sequence must be dropped entirely");
    }

    @Test
    void encodeDropsAnIncompleteTrailingSequence() {
        Config.glassesMaxMessageLength = 8;
        Config.glassesMaxMessageBytes = 19;
        List<GlassesMessageSnapshotMessage.Entry> entries = new ArrayList<>();
        entries.add(new GlassesMessageSnapshotMessage.Entry(1, 0, 0xFFFFFF, 1.0F, "\u00E9b"));

        List<String> texts = encodedTexts(new GlassesMessageSnapshotMessage(1L, 1, entries));

        assertEquals(1, texts.size());
        assertEquals("", texts.get(0));
    }

    @Test
    void encodeKeepsACompleteAsciiPrefixWhenTheBudgetAllowsIt() {
        Config.glassesMaxMessageLength = 8;
        Config.glassesMaxMessageBytes = 20;
        List<GlassesMessageSnapshotMessage.Entry> entries = new ArrayList<>();
        entries.add(new GlassesMessageSnapshotMessage.Entry(1, 0, 0xFFFFFF, 1.0F, "ab"));

        List<String> texts = encodedTexts(new GlassesMessageSnapshotMessage(1L, 1, entries));

        assertEquals("ab", texts.get(0));
    }

    @Test
    void encodeDropsEveryEntryWhenTheByteCapCannotFitOneEntry() {
        Config.glassesMaxMessageBytes = 17;
        List<GlassesMessageSnapshotMessage.Entry> entries = new ArrayList<>();
        entries.add(new GlassesMessageSnapshotMessage.Entry(1, 0, 0xFFFFFF, 1.0F, "abc"));

        GlassesMessageSnapshotMessage decoded = roundTrip(new GlassesMessageSnapshotMessage(1L, 1, entries));

        assertEquals(
            0,
            decoded.getMessages()
                .size());
    }

    @Test
    void encodeBreaksAtANullEntry() {
        List<GlassesMessageSnapshotMessage.Entry> entries = new ArrayList<>();
        entries.add(new GlassesMessageSnapshotMessage.Entry(1, 0, 0xFFFFFF, 1.0F, "first"));
        entries.add(null);
        entries.add(new GlassesMessageSnapshotMessage.Entry(2, 0, 0xFFFFFF, 1.0F, "second"));

        List<String> texts = encodedTexts(new GlassesMessageSnapshotMessage(1L, 1, entries));

        assertEquals(1, texts.size());
        assertEquals("first", texts.get(0));
    }

    @Test
    void zeroLengthCapEncodesEmptyText() {
        Config.glassesMaxMessageLength = 0;
        List<GlassesMessageSnapshotMessage.Entry> entries = Arrays
            .asList(new GlassesMessageSnapshotMessage.Entry(1, 0, 0xFFFFFF, 1.0F, "abc"));

        GlassesMessageSnapshotMessage decoded = roundTrip(new GlassesMessageSnapshotMessage(1L, 1, entries));

        assertEquals(
            "",
            decoded.getMessages()
                .get(0)
                .getText());
    }

    @Test
    void entryNormalizesColorAlphaAndNullText() {
        GlassesMessageSnapshotMessage.Entry entry = new GlassesMessageSnapshotMessage.Entry(
            1,
            0,
            0xFF112233,
            2.0F,
            null);

        assertEquals(0x112233, entry.getColor());
        assertEquals(1.0F, entry.getAlpha());
        assertEquals("", entry.getText());
    }

    @Test
    void decodeIgnoresTrailingBytesBeyondTheDeclaredCount() {
        ByteBuf buffer = Unpooled.buffer();
        buffer.writeLong(1L);
        buffer.writeInt(1);
        buffer.writeInt(0);
        buffer.writeInt(999);

        GlassesMessageSnapshotMessage decoded = new GlassesMessageSnapshotMessage();
        decoded.fromBytes(buffer);

        assertEquals(1L, decoded.getTerminalId());
        assertEquals(
            0,
            decoded.getMessages()
                .size());
    }

    @Test
    void decodeRejectsANegativeCount() {
        ByteBuf buffer = Unpooled.buffer();
        buffer.writeLong(1L);
        buffer.writeInt(1);
        buffer.writeInt(-1);

        assertThrows(IllegalArgumentException.class, () -> new GlassesMessageSnapshotMessage().fromBytes(buffer));
    }

    @Test
    void decodeRejectsTextOverTheCodePointCapEvenWithinTheByteBudget() {
        Config.glassesMaxMessageLength = 1;
        byte[] text = "abcd".getBytes(StandardCharsets.UTF_8);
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
    void decodeAcceptsAPayloadExactlyAtTheByteCap() {
        Config.glassesMaxMessageBytes = 16 + 18 + 1;
        byte[] text = "a".getBytes(StandardCharsets.UTF_8);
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

        GlassesMessageSnapshotMessage decoded = new GlassesMessageSnapshotMessage();
        decoded.fromBytes(buffer);

        assertEquals(
            "a",
            decoded.getMessages()
                .get(0)
                .getText());
    }

    private static List<String> encodedTexts(GlassesMessageSnapshotMessage message) {
        ByteBuf buffer = Unpooled.buffer();
        message.toBytes(buffer);
        buffer.readLong();
        buffer.readInt();
        int count = buffer.readInt();
        List<String> texts = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            buffer.readInt();
            buffer.readInt();
            buffer.readInt();
            buffer.readFloat();
            int length = buffer.readUnsignedShort();
            byte[] bytes = new byte[length];
            buffer.readBytes(bytes);
            texts.add(new String(bytes, StandardCharsets.UTF_8));
        }
        assertEquals(0, buffer.readableBytes(), "the encoder must not emit bytes past the declared entries");
        return texts;
    }

    private static GlassesMessageSnapshotMessage roundTrip(GlassesMessageSnapshotMessage message) {
        ByteBuf buffer = Unpooled.buffer();
        message.toBytes(buffer);
        GlassesMessageSnapshotMessage decoded = new GlassesMessageSnapshotMessage();
        decoded.fromBytes(buffer);
        return decoded;
    }
}
