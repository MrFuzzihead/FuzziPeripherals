package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

class GlassesTypedSnapshotCodecTest {

    private static final int OBJECT_START = 31;
    private static final int OBJECT_HEADER = 24;
    private static final int TEXT_STRING_LENGTH_OFFSET = OBJECT_START + OBJECT_HEADER + 8;

    private int maxObjects;
    private int maxTextLength;
    private int maxLines;
    private int maxItemIcons;
    private int maxFluidIcons;
    private int maxPolygonPoints;

    @BeforeEach
    void captureConfig() {
        maxObjects = Config.glassesMaxObjects;
        maxTextLength = Config.glassesMaxTextLength;
        maxLines = Config.glassesMaxLines;
        maxItemIcons = Config.glassesMaxItemIcons;
        maxFluidIcons = Config.glassesMaxFluidIcons;
        maxPolygonPoints = Config.glassesMaxPolygonPoints;
    }

    @AfterEach
    void restoreConfig() {
        Config.glassesMaxObjects = maxObjects;
        Config.glassesMaxTextLength = maxTextLength;
        Config.glassesMaxLines = maxLines;
        Config.glassesMaxItemIcons = maxItemIcons;
        Config.glassesMaxFluidIcons = maxFluidIcons;
        Config.glassesMaxPolygonPoints = maxPolygonPoints;
    }

    @Test
    void roundTripsAllFourTypesOnAPrivateSurface() throws Exception {
        UUID owner = UUID.randomUUID();
        GlassesSurface surface = new GlassesSurface(987654321L, GlassesSurfaceType.PRIVATE, owner);
        TextObject text = surface.addText(1, 2, "hello", 0x112233);
        text.setZ(-4.5D);
        text.setVisible(false);
        text.setOpacity(0.5D);
        text.setAnchor(1, 2);

        BoxObject box = surface.addBox(3, 4, 5, 6, 0x445566);
        box.setZ(7.5D);

        LineObject line = surface.addLine(7, 8, 9, 10, 0x778899);
        line.setAnchor(2, 0);

        ItemIconObject icon = surface.addItemIcon(11, 12, "minecraft:stone", 3, 0xAABBCC);

        ByteBuf buffer = Unpooled.buffer();
        GlassesTypedSnapshotCodec.encode(surface, 42, buffer);
        GlassesTypedSnapshot snapshot = GlassesTypedSnapshotCodec.decode(buffer);

        assertEquals(987654321L, snapshot.terminalId);
        assertEquals(GlassesSurfaceType.PRIVATE, snapshot.surfaceType);
        assertEquals(42, snapshot.revision);
        assertEquals(4, snapshot.objects.size());

        GlassesObjectEntry textEntry = snapshot.objects.get(0);
        assertEquals(GlassesObjectEntry.TEXT, textEntry.type);
        assertEquals(text.getId(), textEntry.id);
        assertEquals(-4.5F, textEntry.z, 0.0001F);
        assertFalse(textEntry.visible);
        assertEquals(0x112233, textEntry.color);
        assertEquals(0.5F, textEntry.opacity, 0.0001F);
        assertEquals(1, textEntry.anchorX);
        assertEquals(2, textEntry.anchorY);
        assertEquals(1.0F, textEntry.x, 0.0001F);
        assertEquals(2.0F, textEntry.y, 0.0001F);
        assertEquals("hello", textEntry.text);
        assertNull(textEntry.itemId);

        GlassesObjectEntry boxEntry = snapshot.objects.get(1);
        assertEquals(GlassesObjectEntry.BOX, boxEntry.type);
        assertEquals(7.5F, boxEntry.z, 0.0001F);
        assertEquals(3.0F, boxEntry.x, 0.0001F);
        assertEquals(4.0F, boxEntry.y, 0.0001F);
        assertEquals(5.0F, boxEntry.width, 0.0001F);
        assertEquals(6.0F, boxEntry.height, 0.0001F);
        assertNull(boxEntry.text);

        GlassesObjectEntry lineEntry = snapshot.objects.get(2);
        assertEquals(GlassesObjectEntry.LINE, lineEntry.type);
        assertEquals(7.0F, lineEntry.x, 0.0001F);
        assertEquals(8.0F, lineEntry.y, 0.0001F);
        assertEquals(9.0F, lineEntry.x2, 0.0001F);
        assertEquals(10.0F, lineEntry.y2, 0.0001F);

        GlassesObjectEntry iconEntry = snapshot.objects.get(3);
        assertEquals(GlassesObjectEntry.ITEM_ICON, iconEntry.type);
        assertEquals(11.0F, iconEntry.x, 0.0001F);
        assertEquals(12.0F, iconEntry.y, 0.0001F);
        assertEquals("minecraft:stone", iconEntry.itemId);
        assertEquals(3, iconEntry.damage);
    }

    @Test
    void roundTripsEmptySurfaceAndEmptyText() throws Exception {
        GlassesSurface empty = new GlassesSurface(1L);
        ByteBuf emptyBuffer = Unpooled.buffer();
        GlassesTypedSnapshotCodec.encode(empty, 1, emptyBuffer);
        GlassesTypedSnapshot decodedEmpty = GlassesTypedSnapshotCodec.decode(emptyBuffer);
        assertEquals(1L, decodedEmpty.terminalId);
        assertEquals(GlassesSurfaceType.GLOBAL, decodedEmpty.surfaceType);
        assertTrue(decodedEmpty.objects.isEmpty());

        GlassesSurface withEmptyText = new GlassesSurface(2L);
        withEmptyText.addText(0, 0, "", null);
        ByteBuf textBuffer = Unpooled.buffer();
        GlassesTypedSnapshotCodec.encode(withEmptyText, 2, textBuffer);
        assertEquals("", GlassesTypedSnapshotCodec.decode(textBuffer).objects.get(0).text);
    }

    @Test
    void unknownSurfaceTypeOrdinalDecodesAsGlobal() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        ByteBuf buffer = Unpooled.buffer();
        GlassesTypedSnapshotCodec.encode(surface, 1, buffer);
        buffer.setByte(14, 7);
        assertEquals(GlassesSurfaceType.GLOBAL, GlassesTypedSnapshotCodec.decode(buffer).surfaceType);
    }

    @Test
    void typedSnapshotCopiesObjectsAndDefaultsNullTypeToGlobal() {
        List<GlassesObjectEntry> objects = new ArrayList<>();
        objects.add(entry(GlassesObjectEntry.TEXT, 1, "hello"));
        GlassesTypedSnapshot snapshot = new GlassesTypedSnapshot(5L, null, 3, objects);
        objects.clear();

        assertEquals(GlassesSurfaceType.GLOBAL, snapshot.surfaceType);
        assertEquals(1, snapshot.objects.size());
        assertEquals("hello", snapshot.objects.get(0).text);
        assertThrows(UnsupportedOperationException.class, () -> snapshot.objects.add(entry(2, 2, "x")));
    }

    @Test
    void rejectsBadMagic() {
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(Unpooled.buffer()));

        ByteBuf badMagic = Unpooled.buffer();
        badMagic.writeInt(0);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(badMagic));
    }

    @Test
    void rejectsTruncatedHeaders() {
        ByteBuf magicOnly = Unpooled.buffer();
        magicOnly.writeInt(GlassesTypedSnapshotCodec.MAGIC);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(magicOnly));

        ByteBuf noHeader = Unpooled.buffer();
        noHeader.writeInt(GlassesTypedSnapshotCodec.MAGIC);
        noHeader.writeShort(GlassesTypedSnapshotCodec.VERSION);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(noHeader));

        ByteBuf partialHeader = Unpooled.buffer();
        partialHeader.writeInt(GlassesTypedSnapshotCodec.MAGIC);
        partialHeader.writeShort(GlassesTypedSnapshotCodec.VERSION);
        partialHeader.writeLong(1L);
        partialHeader.writeByte(GlassesSurfaceType.GLOBAL.ordinal());
        partialHeader.writeInt(1);
        // 13 of the 25 bytes required after the version field.
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(partialHeader));
    }

    @Test
    void rejectsUnsupportedVersion() {
        ByteBuf buffer = Unpooled.buffer();
        buffer.writeInt(GlassesTypedSnapshotCodec.MAGIC);
        buffer.writeShort(GlassesTypedSnapshotCodec.VERSION + 1);
        buffer.writeLong(1L);
        buffer.writeByte(GlassesSurfaceType.GLOBAL.ordinal());
        buffer.writeInt(1);
        buffer.writeInt(0);
        buffer.writeInt(0);
        buffer.writeInt(0);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(buffer));
    }

    @Test
    void rejectsBadObjectCounts() {
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(header(-1)));
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(header(1)));
    }

    @Test
    void rejectsObjectCountAboveCap() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        surface.addText(0, 0, "one", null);
        surface.addText(1, 1, "two", null);
        ByteBuf buffer = Unpooled.buffer();
        GlassesTypedSnapshotCodec.encode(surface, 1, buffer);

        Config.glassesMaxObjects = 1;
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(buffer));
    }

    @Test
    void rejectsTruncatedObjectHeader() {
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(header(1)));
    }

    @Test
    void rejectsTruncatedObjectBodies() throws Exception {
        assertTruncatedBody(surfaceWithText("abcd"));
        assertTruncatedBody(surfaceWithBox());
        assertTruncatedBody(surfaceWithLine());
        assertTruncatedBody(surfaceWithIcon());
    }

    @Test
    void rejectsUnknownObjectType() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        surface.addText(0, 0, "x", null);
        ByteBuf buffer = Unpooled.buffer();
        GlassesTypedSnapshotCodec.encode(surface, 1, buffer);
        buffer.setByte(OBJECT_START, 99);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(buffer));
    }

    @Test
    void rejectsBadStringLengths() throws Exception {
        ByteBuf negative = encoded(surfaceWithText("x"), 1);
        negative.setInt(TEXT_STRING_LENGTH_OFFSET, -1);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(negative));

        ByteBuf huge = encoded(surfaceWithText("x"), 1);
        huge.setInt(TEXT_STRING_LENGTH_OFFSET, Integer.MAX_VALUE);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(huge));

        ByteBuf iconNegative = encoded(surfaceWithIcon(), 1);
        iconNegative.setInt(TEXT_STRING_LENGTH_OFFSET, -1);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(iconNegative));
    }

    @Test
    void rejectsTextOverCap() throws Exception {
        ByteBuf buffer = encoded(surfaceWithText("abcdef"), 1);
        Config.glassesMaxTextLength = 3;
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(buffer));
    }

    @Test
    void rejectsLineOverCap() throws Exception {
        ByteBuf buffer = encoded(surfaceWithLine(), 1);
        Config.glassesMaxLines = 0;
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(buffer));
    }

    @Test
    void rejectsItemIconOverCap() throws Exception {
        ByteBuf buffer = encoded(surfaceWithIcon(), 1);
        Config.glassesMaxItemIcons = 0;
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(buffer));
    }

    @Test
    void rejectsOversizedItemId() throws Exception {
        StringBuilder id = new StringBuilder("minecraft:");
        while (id.length() <= 300) {
            id.append('a');
        }
        GlassesSurface surface = new GlassesSurface(1L);
        assertThrows(
            dan200.computercraft.api.lua.LuaException.class,
            () -> surface.addItemIcon(0, 0, id.toString(), null, null));
    }

    @Test
    void roundTripsEveryW2DrawableFamily() throws Exception {
        GlassesSurface surface = new GlassesSurface(77L);
        surface.addGradientBox(1, 2, 3, 4, 0x112233, 0x445566, 0.5, 2);
        ShapeObject triangle = surface.addGradientTriangle(0, 0, 10, 0, 0, 10, 0xFF0000, 0x00FF00, 0.8);
        ShapeObject quad = surface.addGradientQuad(0, 20, 10, 20, 10, 30, 0, 30, 0x0000FF, 0x00FFFF, 0.7);
        ShapeObject polygon = surface.addGradientPolygon(points(3), 0xFF00FF, 0x00FFFF, 0.6);
        ShapeObject strip = surface.addGradientLineStrip(points(3), 0xFFFFFF, 0x000000, 0.5);
        surface.addFluidIcon(1, 2, 3, 4, "water", 0xAABBCC);

        GlassesTypedSnapshot snapshot = GlassesTypedSnapshotCodec.decode(encoded(surface, 4));
        assertEquals(6, snapshot.objects.size());
        assertEquals(GlassesObjectEntry.GRADIENT_BOX, snapshot.objects.get(0).type);
        assertEquals(GlassesObjectEntry.GRADIENT_TRIANGLE, snapshot.objects.get(1).type);
        assertEquals(GlassesObjectEntry.GRADIENT_QUAD, snapshot.objects.get(2).type);
        assertEquals(GlassesObjectEntry.GRADIENT_POLYGON, snapshot.objects.get(3).type);
        assertEquals(GlassesObjectEntry.GRADIENT_LINE_STRIP, snapshot.objects.get(4).type);
        assertEquals(GlassesObjectEntry.FLUID_ICON, snapshot.objects.get(5).type);

        assertArrayEquals(triangle.getPoints(), snapshot.objects.get(1).points, 0.0001F);
        assertArrayEquals(quad.getPoints(), snapshot.objects.get(2).points, 0.0001F);
        assertArrayEquals(polygon.getPoints(), snapshot.objects.get(3).points, 0.0001F);
        assertArrayEquals(strip.getPoints(), snapshot.objects.get(4).points, 0.0001F);
        assertEquals(0x00FF00, snapshot.objects.get(1).color2);
        assertEquals(0.8F, snapshot.objects.get(1).opacity2, 0.0001F);
        assertEquals(1, snapshot.objects.get(1).gradient);
        assertEquals("water", snapshot.objects.get(5).fluidId);
        assertEquals(3.0F, snapshot.objects.get(5).width, 0.0001F);
        assertEquals(4.0F, snapshot.objects.get(5).height, 0.0001F);
    }

    @Test
    void userdataIsNeverEncoded() throws Exception {
        GlassesSurface withUserdata = new GlassesSurface(1L);
        TextObject text = withUserdata.addText(1, 2, "same", 0xFFFFFF);
        text.setUserdata("secret-userdata");
        GlassesSurface withoutUserdata = new GlassesSurface(1L);
        withoutUserdata.addText(1, 2, "same", 0xFFFFFF);

        ByteBuf first = encoded(withUserdata, 1);
        ByteBuf second = encoded(withoutUserdata, 1);
        byte[] firstBytes = new byte[first.readableBytes()];
        byte[] secondBytes = new byte[second.readableBytes()];
        first.readBytes(firstBytes);
        second.readBytes(secondBytes);
        assertArrayEquals(secondBytes, firstBytes);
        assertFalse(new String(firstBytes, StandardCharsets.UTF_8).contains("secret-userdata"));
    }

    @Test
    void rejectsFluidIconOverCap() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        surface.addFluidIcon(0, 0, 1, 1, "water", null);
        surface.addFluidIcon(1, 1, 1, 1, "lava", null);
        ByteBuf buffer = encoded(surface, 1);
        Config.glassesMaxFluidIcons = 1;
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(buffer));
    }

    @Test
    void rejectsPolygonOverPointCap() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        surface.addPolygon(points(3), null);
        ByteBuf buffer = encoded(surface, 1);
        Config.glassesMaxPolygonPoints = 2;
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(buffer));
    }

    @Test
    void rejectsTrailingBytes() throws Exception {
        ByteBuf buffer = encoded(surfaceWithText("x"), 1);
        buffer.writeByte(1);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(buffer));
    }

    @Test
    void acceptsItemAndFluidIconsUpToTheirSeparateCaps() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        surface.addItemIcon(0, 0, "minecraft:stone", null, null);
        surface.addFluidIcon(0, 0, 8, 8, "water", null);
        ByteBuf buffer = encoded(surface, 1);
        Config.glassesMaxItemIcons = 1;
        Config.glassesMaxFluidIcons = 1;
        GlassesTypedSnapshot snapshot = GlassesTypedSnapshotCodec.decode(buffer);
        assertEquals(2, snapshot.objects.size());
        assertEquals(GlassesObjectEntry.ITEM_ICON, snapshot.objects.get(0).type);
        assertEquals(GlassesObjectEntry.FLUID_ICON, snapshot.objects.get(1).type);
    }

    @Test
    void rejectsHalfConfiguredRelativeCanvas() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        surface.setRelativeMode(200, 100);

        ByteBuf zeroHeight = encoded(surface, 1);
        zeroHeight.setInt(23, 0);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(zeroHeight));

        ByteBuf zeroWidth = encoded(surface, 1);
        zeroWidth.setInt(19, 0);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(zeroWidth));
    }

    @Test
    void rejectsOutOfRangeAnchors() throws Exception {
        ByteBuf badX = encoded(surfaceWithBox(), 1);
        badX.setByte(OBJECT_START + 18, 3);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(badX));

        ByteBuf badY = encoded(surfaceWithBox(), 1);
        badY.setByte(OBJECT_START + 19, 9);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(badY));
    }

    @Test
    void rejectsLineEndpointsOutsideTheComposedCoordinateBound() throws Exception {
        ByteBuf badX2 = encoded(surfaceWithLine(), 1);
        badX2.setFloat(OBJECT_START + 24 + 8, 40000.0F);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(badX2));

        ByteBuf badY2 = encoded(surfaceWithLine(), 1);
        badY2.setFloat(OBJECT_START + 24 + 12, -40000.0F);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(badY2));
    }

    @Test
    void rejectsClippedFrameUnderARotatedAncestor() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        GroupObject group = surface.addGroup(0, 0);
        group.addFrame(0, 0, 10, 10);
        ByteBuf buffer = encoded(surface, 1);
        // Group body is x/y/width/height/clip (17 bytes) after the 24-byte object header.
        buffer.setFloat(OBJECT_START + 24 + 17, 30.0F);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(buffer));
    }

    private static void assertTruncatedBody(GlassesSurface surface) {
        ByteBuf buffer = encoded(surface, 1);
        buffer.writerIndex(buffer.writerIndex() - 1);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(buffer));
    }

    private static ByteBuf header(int count) {
        ByteBuf buffer = Unpooled.buffer();
        buffer.writeInt(GlassesTypedSnapshotCodec.MAGIC);
        buffer.writeShort(GlassesTypedSnapshotCodec.VERSION);
        buffer.writeLong(1L);
        buffer.writeByte(GlassesSurfaceType.GLOBAL.ordinal());
        buffer.writeInt(1);
        buffer.writeInt(0);
        buffer.writeInt(0);
        buffer.writeInt(count);
        return buffer;
    }

    private static ByteBuf encoded(GlassesSurface surface, int revision) {
        ByteBuf buffer = Unpooled.buffer();
        GlassesTypedSnapshotCodec.encode(surface, revision, buffer);
        return buffer;
    }

    private static GlassesSurface surfaceWithText(String text) throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        surface.addText(0, 0, text, null);
        return surface;
    }

    private static GlassesSurface surfaceWithBox() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        surface.addBox(0, 0, 1, 1, null);
        return surface;
    }

    private static GlassesSurface surfaceWithLine() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        surface.addLine(0, 0, 1, 1, null);
        return surface;
    }

    private static GlassesSurface surfaceWithIcon() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        surface.addItemIcon(0, 0, "minecraft:stone", null, null);
        return surface;
    }

    private static java.util.Map<Object, Object> points(int count) {
        java.util.Map<Object, Object> table = new java.util.LinkedHashMap<>();
        for (int i = 1; i <= count; i++) {
            java.util.Map<Object, Object> point = new java.util.LinkedHashMap<>();
            point.put("x", i);
            point.put("y", i + 1);
            table.put(i, point);
        }
        return table;
    }

    private static GlassesObjectEntry entry(int type, int id, String text) {
        return new GlassesObjectEntry(type, id, 0, true, 0xFFFFFF, 1.0F, 0, 0, 0, 0, 0, 0, 0, 0, text, null, 0);
    }
}
