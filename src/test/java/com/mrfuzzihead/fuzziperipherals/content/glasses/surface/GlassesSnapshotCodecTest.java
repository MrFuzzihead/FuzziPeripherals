package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

class GlassesSnapshotCodecTest {

    @Test
    void roundTripsVersionedSnapshot() throws Exception {
        GlassesSurface surface = new GlassesSurface(987654321L);
        surface.addText(1, 2, "one", 0xABCDEF);
        surface.addText(3, 4, "two", 0x123456);
        ByteBuf buffer = Unpooled.buffer();
        GlassesSnapshotCodec.encode(surface, 7, buffer);
        GlassesSnapshot snapshot = GlassesSnapshotCodec.decode(buffer);
        assertEquals(987654321L, snapshot.terminalId);
        assertEquals(7, snapshot.revision);
        assertEquals(2, snapshot.texts.size());
        assertEquals("one", snapshot.texts.get(0).text);
        assertEquals(0xABCDEF, snapshot.texts.get(0).color);
        assertEquals(3, snapshot.texts.get(1).x);
    }

    @Test
    void rejectsBadMagicAndTrailingData() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        ByteBuf buffer = Unpooled.buffer();
        GlassesSnapshotCodec.encode(surface, 1, buffer);
        buffer.setInt(0, 0);
        assertThrows(IllegalArgumentException.class, () -> GlassesSnapshotCodec.decode(buffer));

        ByteBuf trailing = Unpooled.buffer();
        GlassesSnapshotCodec.encode(surface, 1, trailing);
        trailing.writeByte(1);
        assertThrows(IllegalArgumentException.class, () -> GlassesSnapshotCodec.decode(trailing));
    }

    @Test
    void roundTripsEmptySurfaceAndEmptyText() throws Exception {
        GlassesSurface empty = new GlassesSurface(1L);
        ByteBuf buffer = Unpooled.buffer();
        GlassesSnapshotCodec.encode(empty, 1, buffer);
        assertEquals(0, GlassesSnapshotCodec.decode(buffer).texts.size());

        GlassesSurface withEmptyText = new GlassesSurface(1L);
        withEmptyText.addText(0, 0, "", null);
        ByteBuf textBuffer = Unpooled.buffer();
        GlassesSnapshotCodec.encode(withEmptyText, 1, textBuffer);
        assertEquals("", GlassesSnapshotCodec.decode(textBuffer).texts.get(0).text);
    }

    @Test
    void decodeRejectsTextLongerThanCap() throws Exception {
        int oldText = Config.glassesMaxTextLength;
        try {
            GlassesSurface surface = new GlassesSurface(1L);
            surface.addText(0, 0, "abcdef", null);
            ByteBuf buffer = Unpooled.buffer();
            GlassesSnapshotCodec.encode(surface, 1, buffer);

            Config.glassesMaxTextLength = 3;
            assertThrows(IllegalArgumentException.class, () -> GlassesSnapshotCodec.decode(buffer));
        } finally {
            Config.glassesMaxTextLength = oldText;
        }
    }

    @Test
    void decodeRejectsObjectCountAboveCap() throws Exception {
        int oldObjects = Config.glassesMaxObjects;
        try {
            GlassesSurface surface = new GlassesSurface(1L);
            surface.addText(0, 0, "one", null);
            surface.addText(1, 1, "two", null);
            surface.addText(2, 2, "three", null);
            ByteBuf buffer = Unpooled.buffer();
            GlassesSnapshotCodec.encode(surface, 1, buffer);

            Config.glassesMaxObjects = 2;
            assertThrows(IllegalArgumentException.class, () -> GlassesSnapshotCodec.decode(buffer));
        } finally {
            Config.glassesMaxObjects = oldObjects;
        }
    }

    @Test
    void decodeRejectsTruncatedHeader() {
        assertThrows(IllegalArgumentException.class, () -> GlassesSnapshotCodec.decode(Unpooled.buffer()));

        ByteBuf magicOnly = Unpooled.buffer();
        magicOnly.writeInt(GlassesSnapshotCodec.MAGIC);
        assertThrows(IllegalArgumentException.class, () -> GlassesSnapshotCodec.decode(magicOnly));

        ByteBuf noCount = Unpooled.buffer();
        noCount.writeInt(GlassesSnapshotCodec.MAGIC);
        noCount.writeShort(GlassesSnapshotCodec.VERSION);
        noCount.writeLong(1L);
        noCount.writeInt(1);
        assertThrows(RuntimeException.class, () -> GlassesSnapshotCodec.decode(noCount));
    }

    @Test
    void decodeRejectsUnsupportedVersion() {
        ByteBuf buffer = Unpooled.buffer();
        buffer.writeInt(GlassesSnapshotCodec.MAGIC);
        buffer.writeShort(GlassesSnapshotCodec.VERSION + 1);
        buffer.writeLong(1L);
        buffer.writeInt(1);
        buffer.writeInt(0);
        assertThrows(IllegalArgumentException.class, () -> GlassesSnapshotCodec.decode(buffer));
    }

    @Test
    void decodeRejectsBadObjectCounts() {
        assertThrows(IllegalArgumentException.class, () -> GlassesSnapshotCodec.decode(header(-1)));
        assertThrows(RuntimeException.class, () -> GlassesSnapshotCodec.decode(header(1)));
    }

    @Test
    void decodeRejectsBadStringLengths() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        surface.addText(0, 0, "x", null);
        ByteBuf buffer = Unpooled.buffer();
        GlassesSnapshotCodec.encode(surface, 1, buffer);
        // magic(4) + version(2) + terminal(8) + revision(4) + count(4) + id(4) + x(4) + y(4) + color(4) + visible(1)
        buffer.setInt(4 + 2 + 8 + 4 + 4 + 4 + 4 + 4 + 4 + 1, -1);
        assertThrows(IllegalArgumentException.class, () -> GlassesSnapshotCodec.decode(buffer));

        ByteBuf huge = Unpooled.buffer();
        GlassesSnapshotCodec.encode(surface, 1, huge);
        huge.setInt(4 + 2 + 8 + 4 + 4 + 4 + 4 + 4 + 4 + 1, Integer.MAX_VALUE);
        assertThrows(IllegalArgumentException.class, () -> GlassesSnapshotCodec.decode(huge));
    }

    @Test
    void decodeRejectsTruncatedEntryPayload() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        surface.addText(0, 0, "abcd", null);
        ByteBuf buffer = Unpooled.buffer();
        GlassesSnapshotCodec.encode(surface, 1, buffer);
        buffer.writerIndex(buffer.writerIndex() - 2);
        assertThrows(RuntimeException.class, () -> GlassesSnapshotCodec.decode(buffer));
    }

    private static ByteBuf header(int count) {
        ByteBuf buffer = Unpooled.buffer();
        buffer.writeInt(GlassesSnapshotCodec.MAGIC);
        buffer.writeShort(GlassesSnapshotCodec.VERSION);
        buffer.writeLong(1L);
        buffer.writeInt(1);
        buffer.writeInt(count);
        return buffer;
    }
}
