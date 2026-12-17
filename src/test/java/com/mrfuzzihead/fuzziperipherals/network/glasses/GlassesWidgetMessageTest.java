package com.mrfuzzihead.fuzziperipherals.network.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurfaceType;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

/** Byte-level bounds and round-trip coverage for W3b widget input and state messages. */
class GlassesWidgetMessageTest {

    private int oldTextLength;
    private int oldInputBytes;
    private int oldMaxId;

    @BeforeEach
    void captureConfig() {
        oldTextLength = Config.glassesMaxWidgetTextLength;
        oldInputBytes = Config.glassesMaxWidgetInputBytes;
        oldMaxId = Config.glassesMaxId;
    }

    @AfterEach
    void restoreConfig() {
        Config.glassesMaxWidgetTextLength = oldTextLength;
        Config.glassesMaxWidgetInputBytes = oldInputBytes;
        Config.glassesMaxId = oldMaxId;
    }

    @Test
    void widgetInputRoundTripsAndUsesBoundedUtf8() {
        GlassesWidgetInputMessage message = new GlassesWidgetInputMessage(
            42L,
            GlassesWidgetInputMessage.TEXT,
            GlassesSurfaceType.PRIVATE,
            7,
            10,
            20,
            1,
            "hi \uD83D\uDE00");
        ByteBuf buffer = Unpooled.buffer();
        message.toBytes(buffer);
        GlassesWidgetInputMessage decoded = new GlassesWidgetInputMessage();
        decoded.fromBytes(buffer);

        assertEquals(42L, decoded.getTerminalId());
        assertEquals(GlassesWidgetInputMessage.TEXT, decoded.getAction());
        assertEquals(GlassesSurfaceType.PRIVATE, decoded.getSurfaceType());
        assertEquals(7, decoded.getWidgetId());
        assertEquals(10, decoded.getMouseX());
        assertEquals(20, decoded.getMouseY());
        assertEquals(1, decoded.getButton());
        assertEquals("hi \uD83D\uDE00", decoded.getText());
    }

    @Test
    void widgetInputRejectsTruncatedAndOutOfBoundsFrames() {
        assertThrows(
            IllegalArgumentException.class,
            () -> new GlassesWidgetInputMessage().fromBytes(
                Unpooled.buffer(29)
                    .writeZero(29)));

        assertThrows(IllegalArgumentException.class, () -> decodeInput(0L, 1, 0, 1, 0, 0, 0, ""));
        assertThrows(IllegalArgumentException.class, () -> decodeInput(1L, 99, 0, 1, 0, 0, 0, ""));
        assertThrows(IllegalArgumentException.class, () -> decodeInput(1L, 1, 2, 1, 0, 0, 0, ""));
        assertThrows(IllegalArgumentException.class, () -> decodeInput(1L, 1, 0, -1, 0, 0, 0, ""));
        assertThrows(IllegalArgumentException.class, () -> decodeInput(1L, 1, 0, 1, 40000, 0, 0, ""));
        assertThrows(IllegalArgumentException.class, () -> decodeInput(1L, 1, 0, 1, 0, 0, 8, ""));

        ByteBuf shortText = Unpooled.buffer();
        shortText.writeLong(1L);
        shortText.writeByte(1);
        shortText.writeByte(0);
        shortText.writeInt(1);
        shortText.writeInt(0);
        shortText.writeInt(0);
        shortText.writeInt(0);
        shortText.writeInt(4);
        shortText.writeByte('a');
        assertThrows(IllegalArgumentException.class, () -> new GlassesWidgetInputMessage().fromBytes(shortText));

        ByteBuf malformed = Unpooled.buffer();
        malformed.writeLong(1L);
        malformed.writeByte(1);
        malformed.writeByte(0);
        malformed.writeInt(1);
        malformed.writeInt(0);
        malformed.writeInt(0);
        malformed.writeInt(0);
        malformed.writeInt(1);
        malformed.writeByte(0xFF);
        assertThrows(IllegalArgumentException.class, () -> new GlassesWidgetInputMessage().fromBytes(malformed));
    }

    @Test
    void widgetInputRejectsTextOverCodePointOrByteCaps() {
        Config.glassesMaxWidgetTextLength = 2;
        ByteBuf tooMany = Unpooled.buffer();
        new GlassesWidgetInputMessage(1L, GlassesWidgetInputMessage.TEXT, GlassesSurfaceType.GLOBAL, 1, 0, 0, 0, "abc")
            .toBytes(tooMany);
        assertThrows(IllegalArgumentException.class, () -> new GlassesWidgetInputMessage().fromBytes(tooMany));

        Config.glassesMaxWidgetTextLength = 10;
        Config.glassesMaxWidgetInputBytes = 4;
        ByteBuf tooBig = Unpooled.buffer();
        new GlassesWidgetInputMessage(
            1L,
            GlassesWidgetInputMessage.TEXT,
            GlassesSurfaceType.GLOBAL,
            1,
            0,
            0,
            0,
            "\uD83D\uDE00\uD83D\uDE00").toBytes(tooBig);
        assertThrows(IllegalArgumentException.class, () -> new GlassesWidgetInputMessage().fromBytes(tooBig));

        ByteBuf declaredHuge = Unpooled.buffer();
        declaredHuge.writeLong(1L);
        declaredHuge.writeByte(1);
        declaredHuge.writeByte(0);
        declaredHuge.writeInt(1);
        declaredHuge.writeInt(0);
        declaredHuge.writeInt(0);
        declaredHuge.writeInt(0);
        declaredHuge.writeInt(5);
        declaredHuge.writeBytes(new byte[] { 97, 98, 99, 100, 101 });
        assertThrows(IllegalArgumentException.class, () -> new GlassesWidgetInputMessage().fromBytes(declaredHuge));
    }

    @Test
    void widgetStateRoundTripsAllActions() {
        for (int action = GlassesWidgetStateMessage.FOCUS; action <= GlassesWidgetStateMessage.ACTIVE; action++) {
            GlassesWidgetStateMessage message = new GlassesWidgetStateMessage(
                9L,
                action,
                GlassesSurfaceType.PRIVATE,
                11,
                action == GlassesWidgetStateMessage.ACTIVE,
                action == GlassesWidgetStateMessage.TEXT ? "field" : "");
            ByteBuf buffer = Unpooled.buffer();
            message.toBytes(buffer);
            assertEquals(action == GlassesWidgetStateMessage.TEXT ? 19 + 5 : 19, buffer.readableBytes());
            GlassesWidgetStateMessage decoded = new GlassesWidgetStateMessage();
            decoded.fromBytes(buffer);
            assertEquals(9L, decoded.getTerminalId());
            assertEquals(action, decoded.getAction());
            assertEquals(GlassesSurfaceType.PRIVATE, decoded.getSurfaceType());
            assertEquals(11, decoded.getWidgetId());
            assertEquals(action == GlassesWidgetStateMessage.ACTIVE, decoded.isActive());
            assertEquals(action == GlassesWidgetStateMessage.TEXT ? "field" : "", decoded.getText());
        }
    }

    @Test
    void widgetStateRejectsTruncatedInvalidAndOversizedFrames() {
        assertThrows(
            IllegalArgumentException.class,
            () -> new GlassesWidgetStateMessage().fromBytes(
                Unpooled.buffer(18)
                    .writeZero(18)));

        assertThrows(IllegalArgumentException.class, () -> decodeState(0L, 1, 0, 1, false, ""));
        assertThrows(IllegalArgumentException.class, () -> decodeState(1L, 99, 0, 1, false, ""));
        assertThrows(IllegalArgumentException.class, () -> decodeState(1L, 1, 5, 1, false, ""));
        assertThrows(IllegalArgumentException.class, () -> decodeState(1L, 1, 0, 0, false, ""));
        assertThrows(IllegalArgumentException.class, () -> decodeState(1L, 1, 0, 1, false, "bad\ncontrol"));

        ByteBuf badActive = Unpooled.buffer();
        badActive.writeLong(1L);
        badActive.writeByte(4);
        badActive.writeByte(0);
        badActive.writeInt(1);
        badActive.writeByte(2);
        badActive.writeInt(0);
        assertThrows(IllegalArgumentException.class, () -> new GlassesWidgetStateMessage().fromBytes(badActive));

        ByteBuf badUtf8 = Unpooled.buffer();
        badUtf8.writeLong(1L);
        badUtf8.writeByte(3);
        badUtf8.writeByte(0);
        badUtf8.writeInt(1);
        badUtf8.writeByte(0);
        badUtf8.writeInt(1);
        badUtf8.writeByte(0xFF);
        assertThrows(IllegalArgumentException.class, () -> new GlassesWidgetStateMessage().fromBytes(badUtf8));

        Config.glassesMaxWidgetTextLength = 2;
        ByteBuf tooMany = Unpooled.buffer();
        new GlassesWidgetStateMessage(1L, GlassesWidgetStateMessage.TEXT, GlassesSurfaceType.GLOBAL, 1, false, "abc")
            .toBytes(tooMany);
        assertThrows(IllegalArgumentException.class, () -> new GlassesWidgetStateMessage().fromBytes(tooMany));

        Config.glassesMaxWidgetTextLength = 10;
        Config.glassesMaxWidgetInputBytes = 4;
        ByteBuf tooBig = Unpooled.buffer();
        new GlassesWidgetStateMessage(
            1L,
            GlassesWidgetStateMessage.TEXT,
            GlassesSurfaceType.GLOBAL,
            1,
            false,
            "\uD83D\uDE00\uD83D\uDE00").toBytes(tooBig);
        assertThrows(IllegalArgumentException.class, () -> new GlassesWidgetStateMessage().fromBytes(tooBig));
    }

    @Test
    void widgetInputRejectsWidgetIdAboveCapAndStateRoundTripsEmptyText() {
        Config.glassesMaxId = 4;
        assertThrows(IllegalArgumentException.class, () -> decodeInput(1L, 1, 0, 5, 0, 0, 0, ""));
        assertThrows(IllegalArgumentException.class, () -> decodeState(1L, 1, 0, 5, false, ""));

        GlassesWidgetStateMessage message = new GlassesWidgetStateMessage(
            1L,
            GlassesWidgetStateMessage.BLUR,
            null,
            1,
            false,
            null);
        ByteBuf buffer = Unpooled.buffer();
        message.toBytes(buffer);
        GlassesWidgetStateMessage decoded = new GlassesWidgetStateMessage();
        decoded.fromBytes(buffer);
        assertEquals(GlassesSurfaceType.GLOBAL, decoded.getSurfaceType());
        assertEquals("", decoded.getText());
        assertFalse(decoded.isActive());
        assertTrue(buffer.readableBytes() == 0);
    }

    private static void decodeInput(long terminalId, int action, int surface, int widgetId, int mouseX, int mouseY,
        int button, String text) {
        byte[] textBytes = text.getBytes(StandardCharsets.UTF_8);
        ByteBuf buffer = Unpooled.buffer();
        buffer.writeLong(terminalId);
        buffer.writeByte(action);
        buffer.writeByte(surface);
        buffer.writeInt(widgetId);
        buffer.writeInt(mouseX);
        buffer.writeInt(mouseY);
        buffer.writeInt(button);
        buffer.writeInt(textBytes.length);
        buffer.writeBytes(textBytes);
        GlassesWidgetInputMessage decoded = new GlassesWidgetInputMessage();
        decoded.fromBytes(buffer);
    }

    private static void decodeState(long terminalId, int action, int surface, int widgetId, boolean active,
        String text) {
        byte[] textBytes = text.getBytes(StandardCharsets.UTF_8);
        ByteBuf buffer = Unpooled.buffer();
        buffer.writeLong(terminalId);
        buffer.writeByte(action);
        buffer.writeByte(surface);
        buffer.writeInt(widgetId);
        buffer.writeBoolean(active);
        buffer.writeInt(textBytes.length);
        buffer.writeBytes(textBytes);
        GlassesWidgetStateMessage decoded = new GlassesWidgetStateMessage();
        decoded.fromBytes(buffer);
    }
}
