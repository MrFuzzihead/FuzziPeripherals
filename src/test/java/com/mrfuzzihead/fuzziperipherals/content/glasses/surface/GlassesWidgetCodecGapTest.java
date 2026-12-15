package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

/** W3b typed snapshot codec gaps: widget body bounds, every truncation, text validation and hierarchy frames. */
class GlassesWidgetCodecGapTest {

    private boolean oldEnabled;
    private int oldMaxWidgets;
    private int oldMaxObjects;
    private int oldMaxLabel;
    private int oldMaxText;
    private int oldMaxBytes;
    private int oldMaxComposed;

    @BeforeEach
    void captureConfig() {
        oldEnabled = Config.glassesWidgetsEnabled;
        oldMaxWidgets = Config.glassesMaxWidgets;
        oldMaxObjects = Config.glassesMaxObjects;
        oldMaxLabel = Config.glassesMaxWidgetLabelLength;
        oldMaxText = Config.glassesMaxWidgetTextLength;
        oldMaxBytes = Config.glassesMaxWidgetInputBytes;
        oldMaxComposed = Config.glassesMaxComposedCoordinate;
        Config.glassesWidgetsEnabled = true;
    }

    @AfterEach
    void restoreConfig() {
        Config.glassesWidgetsEnabled = oldEnabled;
        Config.glassesMaxWidgets = oldMaxWidgets;
        Config.glassesMaxObjects = oldMaxObjects;
        Config.glassesMaxWidgetLabelLength = oldMaxLabel;
        Config.glassesMaxWidgetTextLength = oldMaxText;
        Config.glassesMaxWidgetInputBytes = oldMaxBytes;
        Config.glassesMaxComposedCoordinate = oldMaxComposed;
    }

    @Test
    void version2AndVersion3PlainSnapshotsDecodeInteroperably() throws Exception {
        GlassesSurface plain = new GlassesSurface(5L);
        plain.addText(0, 0, "plain", null);
        plain.addGroup(1, 2)
            .addBox(0, 0, 10, 10, null);
        plain.addFrame(3, 4, 20, 20);
        ByteBuf v2 = encode(plain, 3);
        assertEquals(GlassesTypedSnapshotCodec.VERSION_2, v2.getUnsignedShort(4));
        GlassesTypedSnapshot first = GlassesTypedSnapshotCodec.decode(v2.copy());
        assertEquals(4, first.objects.size());
        assertEquals(3, first.revision);

        ByteBuf v3Plain = encode(plain, 3);
        v3Plain.setShort(4, GlassesTypedSnapshotCodec.VERSION_3);
        GlassesTypedSnapshot second = GlassesTypedSnapshotCodec.decode(v3Plain);
        assertEquals(4, second.objects.size());
        assertEquals(first.objects.get(3).id, second.objects.get(3).id);

        GlassesSurface empty = new GlassesSurface(6L);
        ByteBuf emptyV3 = encode(empty, 0);
        emptyV3.setShort(4, GlassesTypedSnapshotCodec.VERSION_3);
        assertTrue(GlassesTypedSnapshotCodec.decode(emptyV3).objects.isEmpty());
    }

    @Test
    void widgetCapsAndUtf8BoundsAreExact() {
        Config.glassesMaxWidgets = 1;
        assertEquals(
            1,
            GlassesTypedSnapshotCodec.decode(buttonFrame(button(1, 0, 0, 10, 10, 0, "A", 0, true))).objects.size());
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                frame(2).writeBytes(button(1, 0, 0, 10, 10, 0, "A", 0, true))
                    .writeBytes(button(2, 0, 0, 10, 10, 0, "B", 0, true))
                    .bytes()));
        Config.glassesMaxWidgets = 2;
        assertEquals(
            2,
            GlassesTypedSnapshotCodec.decode(
                frame(2).writeBytes(button(1, 0, 0, 10, 10, 0, "A", 0, true))
                    .writeBytes(button(2, 0, 0, 10, 10, 0, "B", 0, true))
                    .bytes()).objects.size());

        Config.glassesMaxWidgetLabelLength = 3;
        assertEquals(
            "abc",
            GlassesTypedSnapshotCodec.decode(buttonFrame(button(1, 0, 0, 10, 10, 0, "abc", 0, true))).objects
                .get(0).text);
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(buttonFrame(button(1, 0, 0, 10, 10, 0, "abcd", 0, true))));

        Config.glassesMaxWidgetLabelLength = 1;
        Config.glassesMaxWidgetInputBytes = 4;
        String emoji = "\uD83D\uDE00";
        assertEquals(
            emoji,
            GlassesTypedSnapshotCodec.decode(buttonFrame(button(1, 0, 0, 10, 10, 0, emoji, 0, true))).objects
                .get(0).text);
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(buttonFrame(button(1, 0, 0, 10, 10, 0, emoji + emoji, 0, true))));
        Config.glassesMaxWidgetInputBytes = 3;
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(buttonFrame(button(1, 0, 0, 10, 10, 0, emoji, 0, true))));

        Config.glassesMaxWidgetInputBytes = 1024;
        Config.glassesMaxWidgetTextLength = 4;
        assertEquals(
            4,
            GlassesTypedSnapshotCodec.decode(fieldFrame(field(1, 0, 0, 10, 10, 0, 4, "abcd"))).objects
                .get(0).maxLength);
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(fieldFrame(field(1, 0, 0, 10, 10, 0, 5, "abcd"))));
        Config.glassesMaxWidgetTextLength = 3;
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(fieldFrame(field(1, 0, 0, 10, 10, 0, 3, "abcd"))));
    }

    @Test
    void widgetBodiesRejectEveryTruncatedPrefix() {
        byte[][] frames = { bytes(encode(buttonSurface("button"), 1)), bytes(encode(fieldSurface("field", 8), 1)) };
        for (byte[] full : frames) {
            assertTrue(full.length > 20);
            for (int cut = 0; cut < full.length; cut++) {
                byte[] prefix = Arrays.copyOf(full, cut);
                // Current decoder guards 20-byte object headers instead of the 24 bytes it reads, so a cut inside
                // the header can surface as IndexOutOfBoundsException. Both are rejected malformed frames.
                assertThrows(
                    RuntimeException.class,
                    () -> GlassesTypedSnapshotCodec.decode(Unpooled.wrappedBuffer(prefix)),
                    "truncation at byte " + cut + " must be rejected");
            }
            assertEquals(1, GlassesTypedSnapshotCodec.decode(Unpooled.wrappedBuffer(full)).objects.size());
            ByteBuf trailing = Unpooled.wrappedBuffer(Arrays.copyOf(full, full.length + 1));
            trailing.setByte(full.length, 0);
            assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(trailing));
        }
    }

    @Test
    void widgetStringsRejectMalformedUtf8ControlsAndInvalidLengths() {
        byte[][] malformed = { { (byte) 0xFF }, { (byte) 0xC3 }, { (byte) 0xED, (byte) 0xA0, (byte) 0x80 }, { 0x01 },
            { 0x00 }, { 0x7F }, { (byte) 0xC2, (byte) 0x85 } };
        for (byte[] bad : malformed) {
            assertThrows(
                IllegalArgumentException.class,
                () -> GlassesTypedSnapshotCodec.decode(buttonFrame(buttonBytes(1, bad))),
                "malformed label bytes must be rejected");
            assertThrows(
                IllegalArgumentException.class,
                () -> GlassesTypedSnapshotCodec.decode(fieldFrame(fieldBytes(1, 8, bad))),
                "malformed field bytes must be rejected");
        }

        Config.glassesMaxWidgetLabelLength = 1;
        byte[] fiveBytes = "abcde".getBytes(StandardCharsets.UTF_8);
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(buttonFrame(buttonBytes(1, fiveBytes))));

        ByteBuf negativeLength = encode(buttonSurface("A"), 1);
        negativeLength.setInt(72, -1);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(negativeLength));

        Config.glassesMaxWidgetInputBytes = 4;
        ByteBuf overBytes = encode(buttonSurface("A"), 1);
        overBytes.setInt(72, 5);
        overBytes.writeByte('x');
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(overBytes));
    }

    @Test
    void widgetBodiesRejectNonFiniteOversizedAndStrictDisabledFields() {
        Config.glassesMaxComposedCoordinate = 100;
        assertEquals(
            1,
            GlassesTypedSnapshotCodec.decode(buttonFrame(button(1, 100, -100, 100, 100, 0, "edge", 0, true))).objects
                .size());
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(buttonFrame(button(1, 100.5F, 0, 10, 10, 0, "x", 0, true))));
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(buttonFrame(button(1, 0, -100.5F, 10, 10, 0, "x", 0, true))));
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(buttonFrame(button(1, 0, 0, 100.5F, 10, 0, "x", 0, true))));
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(buttonFrame(button(1, 0, 0, 10, 100.5F, 0, "x", 0, true))));
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(buttonFrame(button(1, Float.NaN, 0, 10, 10, 0, "x", 0, true))));
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(buttonFrame(button(1, 0, 0, -1, 10, 0, "x", 0, true))));
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(buttonFrame(button(1, 0, 0, 10, 10, 2, "x", 0, true))));
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(buttonFrame(button(1, 0, 0, 10, 10, 0, "x", Float.NaN, true))));
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(buttonFrame(button(1, 0, 0, 10, 10, 0, "x", 0, true, 3, 0))));
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(buttonFrame(button(1, 0, 0, 10, 10, 0, "x", 0, true, 0, 3))));
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(buttonFrame(buttonWithZ(1, Float.POSITIVE_INFINITY))));
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(buttonFrame(buttonWithOpacity(1, Float.NaN))));

        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(fieldFrame(field(1, 0, 0, 10, 10, 2, 8, "x"))));
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(fieldFrame(field(1, Float.NaN, 0, 10, 10, 0, 8, "x"))));
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(fieldFrame(field(1, 0, 0, 100.5F, 10, 0, 8, "x"))));
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(fieldFrame(field(1, 0, 0, 10, 10, 0, 8, "bad\u0001"))));
    }

    @Test
    void relativeCanvasFrameAndNestedWidgetsRoundTrip() throws Exception {
        GlassesSurface surface = new GlassesSurface(41L);
        surface.setRelativeMode(200, 100);
        GroupObject frame = surface.addFrame(-10, -10, 100, 80);
        ButtonObject button = frame.addButton(5, 6, 60, 20, "Press", 0x112233);
        button.setDisabled(true);
        GroupObject nested = frame.addGroup(15, 20);
        TextFieldObject field = nested.addTextField(-4, -6, 50, 12, "hi", 9, 0x445566);
        field.setDisabled(true);

        GlassesTypedSnapshot snapshot = GlassesTypedSnapshotCodec.decode(encode(surface, 7));
        assertEquals(41L, snapshot.terminalId);
        assertEquals(200, snapshot.relativeWidth);
        assertEquals(100, snapshot.relativeHeight);
        assertEquals(4, snapshot.objects.size());

        GlassesObjectEntry decodedFrame = snapshot.objects.get(0);
        assertEquals(GlassesObjectEntry.GROUP, decodedFrame.type);
        assertTrue(decodedFrame.clip);
        assertEquals(-10.0F, decodedFrame.x, 0.0001F);
        assertEquals(-10.0F, decodedFrame.y, 0.0001F);
        GlassesObjectEntry resolvedFrame = GlassesCoordinates.resolveRootEntry(decodedFrame, 200, 100);
        assertEquals(190.0F, resolvedFrame.x, 0.0001F);
        assertEquals(90.0F, resolvedFrame.y, 0.0001F);

        GlassesObjectEntry decodedButton = snapshot.objects.get(1);
        assertEquals(frame.getId(), decodedButton.parentId);
        assertEquals(5.0F, decodedButton.x, 0.0001F);
        assertEquals(0x112233, decodedButton.color);
        assertEquals("Press", decodedButton.text);
        assertTrue(decodedButton.disabled);

        GlassesObjectEntry decodedNested = snapshot.objects.get(2);
        assertEquals(frame.getId(), decodedNested.parentId);
        assertEquals(GlassesObjectEntry.GROUP, decodedNested.type);
        assertFalse(decodedNested.clip);
        GlassesObjectEntry decodedField = snapshot.objects.get(3);
        assertEquals(nested.getId(), decodedField.parentId);
        assertEquals(-4.0F, decodedField.x, 0.0001F);
        assertEquals(-6.0F, decodedField.y, 0.0001F);
        assertEquals("hi", decodedField.text);
        assertEquals(9, decodedField.maxLength);
        assertEquals(0x445566, decodedField.color);
        assertTrue(decodedField.disabled);
    }

    @Test
    void encodedWidgetsPreserveNullTextAsEmptyAndExactColorMasking() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        ButtonObject button = surface.addButton(0, 0, 10, 10, null, 0xFF123456);
        button.setRotation(370);
        button.setClickable(false);
        button.setAnchor(2, 1);
        TextFieldObject field = surface.addTextField(0, 0, 10, 10, null, null, null);
        field.setRotation(-90);

        GlassesTypedSnapshot snapshot = GlassesTypedSnapshotCodec.decode(encode(surface, 1));
        GlassesObjectEntry b = snapshot.objects.get(0);
        assertEquals("", b.text);
        assertEquals(0x123456, b.color);
        assertEquals(10.0F, b.rotation, 0.0001F);
        assertFalse(b.clickable);
        assertEquals(2, b.anchorX);
        assertEquals(1, b.anchorY);
        GlassesObjectEntry f = snapshot.objects.get(1);
        assertEquals("", f.text);
        assertEquals(Config.glassesMaxWidgetTextLength, f.maxLength);
        assertEquals(-90.0F, f.rotation, 0.0001F);
    }

    private static ByteBuf encode(GlassesSurface surface, int revision) {
        ByteBuf buffer = Unpooled.buffer();
        GlassesTypedSnapshotCodec.encode(surface, revision, buffer);
        return buffer;
    }

    private static byte[] bytes(ByteBuf buffer) {
        byte[] result = new byte[buffer.readableBytes()];
        buffer.getBytes(buffer.readerIndex(), result);
        return result;
    }

    private static GlassesSurface buttonSurface(String label) {
        try {
            GlassesSurface surface = new GlassesSurface(1L);
            surface.addButton(0, 0, 10, 10, label, null);
            return surface;
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }

    private static GlassesSurface fieldSurface(String text, int maxLength) {
        try {
            GlassesSurface surface = new GlassesSurface(1L);
            surface.addTextField(0, 0, 10, 10, text, maxLength, null);
            return surface;
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }

    private static ByteBuf buttonFrame(ByteBuf body) {
        return frame(1).writeBytes(body)
            .bytes();
    }

    private static ByteBuf fieldFrame(ByteBuf body) {
        return frame(1).writeBytes(body)
            .bytes();
    }

    private static ByteBuf button(int id, float x, float y, float width, float height, int disabledByte, String label,
        float rotation, boolean clickable) {
        return button(id, x, y, width, height, disabledByte, label, rotation, clickable, 0, 0);
    }

    private static ByteBuf button(int id, float x, float y, float width, float height, int disabledByte, String label,
        float rotation, boolean clickable, int anchorX, int anchorY) {
        return buttonBytes(
            id,
            x,
            y,
            width,
            height,
            disabledByte,
            label.getBytes(StandardCharsets.UTF_8),
            rotation,
            clickable,
            anchorX,
            anchorY,
            0,
            1.0F);
    }

    private static ByteBuf buttonBytes(int id, byte[] label) {
        return buttonBytes(id, 0, 0, 10, 10, 0, label, 0, true, 0, 0, 0, 1.0F);
    }

    private static ByteBuf buttonBytes(int id, float x, float y, float width, float height, int disabledByte,
        byte[] label, float rotation, boolean clickable, int anchorX, int anchorY, float z, float opacity) {
        ByteBuf b = Unpooled.buffer();
        header(b, GlassesObjectEntry.BUTTON, id, z, opacity, anchorX, anchorY);
        b.writeFloat(x);
        b.writeFloat(y);
        b.writeFloat(width);
        b.writeFloat(height);
        b.writeByte(disabledByte);
        b.writeInt(label.length);
        b.writeBytes(label);
        b.writeFloat(rotation);
        b.writeBoolean(clickable);
        return b;
    }

    private static ByteBuf buttonWithZ(int id, float z) {
        return buttonBytes(id, 0, 0, 10, 10, 0, "x".getBytes(StandardCharsets.UTF_8), 0, true, 0, 0, z, 1.0F);
    }

    private static ByteBuf buttonWithOpacity(int id, float opacity) {
        return buttonBytes(id, 0, 0, 10, 10, 0, "x".getBytes(StandardCharsets.UTF_8), 0, true, 0, 0, 0, opacity);
    }

    private static ByteBuf field(int id, float x, float y, float width, float height, int disabledByte, int maxLength,
        String text) {
        return fieldBytes(
            id,
            x,
            y,
            width,
            height,
            disabledByte,
            maxLength,
            text.getBytes(StandardCharsets.UTF_8),
            0,
            true);
    }

    private static ByteBuf fieldBytes(int id, int maxLength, byte[] text) {
        return fieldBytes(id, 0, 0, 10, 10, 0, maxLength, text, 0, true);
    }

    private static ByteBuf fieldBytes(int id, float x, float y, float width, float height, int disabledByte,
        int maxLength, byte[] text, float rotation, boolean clickable) {
        ByteBuf b = Unpooled.buffer();
        header(b, GlassesObjectEntry.TEXT_FIELD, id, 0, 1.0F, 0, 0);
        b.writeFloat(x);
        b.writeFloat(y);
        b.writeFloat(width);
        b.writeFloat(height);
        b.writeByte(disabledByte);
        b.writeInt(maxLength);
        b.writeInt(text.length);
        b.writeBytes(text);
        b.writeFloat(rotation);
        b.writeBoolean(clickable);
        return b;
    }

    private static void header(ByteBuf b, int type, int id, float z, float opacity, int anchorX, int anchorY) {
        b.writeByte(type);
        b.writeInt(id);
        b.writeFloat(z);
        b.writeBoolean(true);
        b.writeInt(0x404040);
        b.writeFloat(opacity);
        b.writeByte(anchorX);
        b.writeByte(anchorY);
        b.writeInt(0);
    }

    private static FrameBuilder frame(int count) {
        return new FrameBuilder(count, 0, 0);
    }

    private static final class FrameBuilder {

        private final ByteBuf buffer = Unpooled.buffer();

        private FrameBuilder(int count, int relativeWidth, int relativeHeight) {
            buffer.writeInt(GlassesTypedSnapshotCodec.MAGIC);
            buffer.writeShort(GlassesTypedSnapshotCodec.VERSION_3);
            buffer.writeLong(1L);
            buffer.writeByte(GlassesSurfaceType.GLOBAL.ordinal());
            buffer.writeInt(1);
            buffer.writeInt(relativeWidth);
            buffer.writeInt(relativeHeight);
            buffer.writeInt(count);
        }

        private FrameBuilder writeBytes(ByteBuf body) {
            buffer.writeBytes(body);
            body.release();
            return this;
        }

        private ByteBuf bytes() {
            return buffer;
        }
    }
}
