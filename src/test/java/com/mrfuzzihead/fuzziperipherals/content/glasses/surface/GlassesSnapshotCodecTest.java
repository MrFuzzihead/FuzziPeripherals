package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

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
}
