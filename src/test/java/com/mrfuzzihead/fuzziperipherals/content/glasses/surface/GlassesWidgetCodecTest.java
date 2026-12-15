package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

/** W3b typed snapshot codec v2/v3 behavior and widget validation. */
class GlassesWidgetCodecTest {

    private static final int VERSION_OFFSET = 4;
    private static final int OBJECT_START = 31;
    private static final int OBJECT_HEADER = 24;
    private static final int BUTTON_DISABLED_OFFSET = OBJECT_START + OBJECT_HEADER + 16;
    private static final int TEXT_FIELD_MAX_LENGTH_OFFSET = OBJECT_START + OBJECT_HEADER + 16 + 1;

    private boolean oldEnabled;
    private int oldMaxWidgets;
    private int oldMaxObjects;
    private int oldMaxLabel;
    private int oldMaxText;
    private int oldMaxBytes;
    private int oldMaxLines;
    private int oldMaxPolygonPoints;
    private int oldMaxComposed;

    @BeforeEach
    void captureConfig() {
        oldEnabled = Config.glassesWidgetsEnabled;
        oldMaxWidgets = Config.glassesMaxWidgets;
        oldMaxObjects = Config.glassesMaxObjects;
        oldMaxLabel = Config.glassesMaxWidgetLabelLength;
        oldMaxText = Config.glassesMaxWidgetTextLength;
        oldMaxBytes = Config.glassesMaxWidgetInputBytes;
        oldMaxLines = Config.glassesMaxLines;
        oldMaxPolygonPoints = Config.glassesMaxPolygonPoints;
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
        Config.glassesMaxLines = oldMaxLines;
        Config.glassesMaxPolygonPoints = oldMaxPolygonPoints;
        Config.glassesMaxComposedCoordinate = oldMaxComposed;
    }

    @Test
    void encoderUsesVersion2WithoutWidgetsAndVersion3WithWidgets() throws Exception {
        GlassesSurface plain = new GlassesSurface(1L);
        plain.addText(0, 0, "plain", null);
        plain.addGroup(0, 0)
            .addBox(0, 0, 5, 5, null);
        ByteBuf v2 = encode(plain, 4);
        assertEquals(GlassesTypedSnapshotCodec.VERSION_2, v2.getUnsignedShort(VERSION_OFFSET));
        assertEquals(3, GlassesTypedSnapshotCodec.decode(v2).objects.size());

        GlassesSurface widgets = new GlassesSurface(2L);
        widgets.addButton(0, 0, 10, 10, "OK", null);
        ByteBuf v3 = encode(widgets, 1);
        assertEquals(GlassesTypedSnapshotCodec.VERSION_3, v3.getUnsignedShort(VERSION_OFFSET));
        assertEquals(GlassesObjectEntry.BUTTON, GlassesTypedSnapshotCodec.decode(v3).objects.get(0).type);
    }

    @Test
    void version3RoundTripsWidgetsInsideGroupsAndRelativeCanvas() throws Exception {
        GlassesSurface surface = new GlassesSurface(77L);
        surface.setRelativeMode(320, 180);
        ButtonObject button = surface.addButton(-10, 5, 60, 20, "Press", 0x112233);
        button.setDisabled(true);
        TextFieldObject field = surface.addTextField(4, 30, 120, 16, "hello", 24, 0x445566);
        field.setDisabled(true);
        GroupObject group = surface.addGroup(1, 2);
        TextFieldObject child = group.addTextField(3, 4, 50, 12, "", 10, 0x778899);

        GlassesTypedSnapshot snapshot = GlassesTypedSnapshotCodec.decode(encode(surface, 9));
        assertEquals(4, snapshot.objects.size());
        assertEquals(320, snapshot.relativeWidth);
        assertEquals(180, snapshot.relativeHeight);

        GlassesObjectEntry decodedButton = snapshot.objects.get(0);
        assertEquals(GlassesObjectEntry.BUTTON, decodedButton.type);
        assertEquals(button.getId(), decodedButton.id);
        assertEquals(-10.0F, decodedButton.x, 0.0001F);
        assertEquals(5.0F, decodedButton.y, 0.0001F);
        assertEquals(60.0F, decodedButton.width, 0.0001F);
        assertEquals(20.0F, decodedButton.height, 0.0001F);
        assertEquals(0x112233, decodedButton.color);
        assertEquals("Press", decodedButton.text);
        assertTrue(decodedButton.disabled);
        assertEquals(0, decodedButton.maxLength);

        GlassesObjectEntry decodedField = snapshot.objects.get(1);
        assertEquals(GlassesObjectEntry.TEXT_FIELD, decodedField.type);
        assertEquals("hello", decodedField.text);
        assertEquals(24, decodedField.maxLength);
        assertEquals(0x445566, decodedField.color);
        assertTrue(decodedField.disabled);

        GlassesObjectEntry decodedChild = snapshot.objects.get(3);
        assertEquals(group.getId(), decodedChild.parentId);
        assertEquals(child.getId(), decodedChild.id);
        assertEquals("", decodedChild.text);
        assertEquals(10, decodedChild.maxLength);
    }

    @Test
    void version2RejectsWidgetObjects() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        surface.addButton(0, 0, 10, 10, "OK", null);
        ByteBuf buffer = encode(surface, 1);
        buffer.setShort(VERSION_OFFSET, GlassesTypedSnapshotCodec.VERSION_2);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(buffer));

        GlassesSurface fieldSurface = new GlassesSurface(1L);
        fieldSurface.addTextField(0, 0, 10, 10, "x", null, null);
        ByteBuf fieldBuffer = encode(fieldSurface, 1);
        fieldBuffer.setShort(VERSION_OFFSET, GlassesTypedSnapshotCodec.VERSION_2);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(fieldBuffer));
    }

    @Test
    void widgetCapLabelCapAndTextCapAreStrict() throws Exception {
        GlassesSurface twoWidgets = new GlassesSurface(1L);
        twoWidgets.addButton(0, 0, 10, 10, "OK", null);
        twoWidgets.addTextField(0, 20, 10, 10, "", null, null);
        ByteBuf twoWidgetBuffer = encode(twoWidgets, 1);
        Config.glassesMaxWidgets = 1;
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(twoWidgetBuffer));

        Config.glassesMaxWidgets = 10;
        ByteBuf label = encode(surfaceWithButtonLabel("abcd"), 1);
        Config.glassesMaxWidgetLabelLength = 3;
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(label));

        Config.glassesMaxWidgetLabelLength = 128;
        ByteBuf text = encode(surfaceWithTextField("hello", 8), 1);
        Config.glassesMaxWidgetTextLength = 4;
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(text));
    }

    @Test
    void malformedWidgetFieldsAreRejected() throws Exception {
        ByteBuf button = encode(surfaceWithButtonLabel("A"), 1);
        button.setByte(BUTTON_DISABLED_OFFSET, 2);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(button));

        ByteBuf field = encode(surfaceWithTextField("abc", 8), 1);
        field.setInt(TEXT_FIELD_MAX_LENGTH_OFFSET, 0);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(field));

        ByteBuf tooSmall = encode(surfaceWithTextField("abc", 8), 1);
        tooSmall.setInt(TEXT_FIELD_MAX_LENGTH_OFFSET, 2);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(tooSmall));

        ByteBuf overConfigured = encode(surfaceWithTextField("ab", 8), 1);
        Config.glassesMaxWidgetTextLength = 4;
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(overConfigured));
        Config.glassesMaxWidgetTextLength = 128;
    }

    @Test
    void malformedUtf8ControlCharactersTrailingAndTruncationAreRejected() throws Exception {
        ByteBuf malformed = encode(surfaceWithButtonLabel("A"), 1);
        malformed.setByte(malformed.writerIndex() - 6, 0xFF);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(malformed));

        ByteBuf control = encode(surfaceWithButtonLabel("A"), 1);
        control.setByte(control.writerIndex() - 6, 0x01);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(control));

        ByteBuf trailing = encode(surfaceWithButtonLabel("A"), 1);
        trailing.writeByte(0);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(trailing));

        ByteBuf truncatedButton = encode(surfaceWithButtonLabel("A"), 1);
        truncatedButton.writerIndex(truncatedButton.writerIndex() - 1);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(truncatedButton));

        ByteBuf truncatedField = encode(surfaceWithTextField("abc", 8), 1);
        truncatedField.writerIndex(truncatedField.writerIndex() - 1);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(truncatedField));

        ByteBuf unknown = encode(surfaceWithButtonLabel("A"), 1);
        unknown.setByte(OBJECT_START, 99);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(unknown));
    }

    @Test
    void negativeWidgetSizesAndOversizedStringsAreRejected() throws Exception {
        ByteBuf negativeWidth = encode(surfaceWithButtonLabel("A"), 1);
        negativeWidth.setFloat(OBJECT_START + OBJECT_HEADER + 8, -1.0F);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(negativeWidth));

        ByteBuf negativeHeight = encode(surfaceWithTextField("a", 8), 1);
        negativeHeight.setFloat(OBJECT_START + OBJECT_HEADER + 12, -1.0F);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(negativeHeight));

        ByteBuf oversizedLength = encode(surfaceWithButtonLabel("A"), 1);
        oversizedLength.setInt(oversizedLength.writerIndex() - 10, Integer.MAX_VALUE);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(oversizedLength));
    }

    @Test
    void codecStillPreservesRelativeWrappedRootWidgetFields() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        surface.setRelativeMode(100, 50);
        ButtonObject button = surface.addButton(-5, -4, 20, 10, "edge", null);
        GlassesTypedSnapshot snapshot = GlassesTypedSnapshotCodec.decode(encode(surface, 1));
        GlassesObjectEntry entry = snapshot.objects.get(0);
        assertEquals(100, snapshot.relativeWidth);
        assertEquals(50, snapshot.relativeHeight);
        assertEquals(button.getId(), entry.id);
        assertFalse(entry.disabled);
        GlassesObjectEntry resolved = GlassesCoordinates.resolveRootEntry(entry, 100, 50);
        assertEquals(95.0F, resolved.x, 0.0001F);
        assertEquals(46.0F, resolved.y, 0.0001F);
    }

    private static GlassesSurface surfaceWithButtonLabel(String label) throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        surface.addButton(0, 0, 10, 10, label, null);
        return surface;
    }

    private static GlassesSurface surfaceWithTextField(String text, int maxLength) throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        surface.addTextField(0, 0, 10, 10, text, maxLength, null);
        return surface;
    }

    private static ByteBuf encode(GlassesSurface surface, int revision) {
        ByteBuf buffer = Unpooled.buffer();
        GlassesTypedSnapshotCodec.encode(surface, revision, buffer);
        return buffer;
    }
}
