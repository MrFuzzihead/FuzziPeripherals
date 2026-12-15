package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

/** Boundary and adversarial coverage for texture objects on the typed snapshot codec. */
class GlassesTextureCodecTest {

    private static final int OBJECT_START = 31;
    private static final int OBJECT_HEADER = 24;
    private static final int TEXTURE_BODY_START = OBJECT_START + OBJECT_HEADER;
    private static final int TEXTURE_WIDTH_OFFSET = TEXTURE_BODY_START + 8;
    private static final int TEXTURE_HEIGHT_OFFSET = TEXTURE_BODY_START + 12;
    private static final int TEXTURE_STRING_LENGTH_OFFSET = TEXTURE_BODY_START + 16;

    private static final String VANILLA = "minecraft:textures/gui/widgets.png";
    private static final String MODDED = "fuzziperipherals:textures/gui/hud.png";

    private int maxObjects;
    private int maxTextureObjects;
    private int maxTexturePathLength;
    private int maxTextureSize;
    private int maxLines;
    private int maxItemIcons;
    private int maxFluidIcons;
    private int maxPolygonPoints;
    private String textureNamespaces;

    @BeforeEach
    void captureConfig() {
        maxObjects = Config.glassesMaxObjects;
        maxTextureObjects = Config.glassesMaxTextureObjects;
        maxTexturePathLength = Config.glassesMaxTexturePathLength;
        maxTextureSize = Config.glassesMaxTextureSize;
        maxLines = Config.glassesMaxLines;
        maxItemIcons = Config.glassesMaxItemIcons;
        maxFluidIcons = Config.glassesMaxFluidIcons;
        maxPolygonPoints = Config.glassesMaxPolygonPoints;
        textureNamespaces = Config.glassesTextureNamespaces;
    }

    @AfterEach
    void restoreConfig() {
        Config.glassesMaxObjects = maxObjects;
        Config.glassesMaxTextureObjects = maxTextureObjects;
        Config.glassesMaxTexturePathLength = maxTexturePathLength;
        Config.glassesMaxTextureSize = maxTextureSize;
        Config.glassesMaxLines = maxLines;
        Config.glassesMaxItemIcons = maxItemIcons;
        Config.glassesMaxFluidIcons = maxFluidIcons;
        Config.glassesMaxPolygonPoints = maxPolygonPoints;
        Config.glassesTextureNamespaces = textureNamespaces;
    }

    @Test
    void roundTripsEveryTextureAndCommonProperty() throws Exception {
        GlassesSurface surface = new GlassesSurface(424242L, GlassesSurfaceType.PRIVATE, null);
        TextureObject texture = surface.addTexture(1.5, -2.5, 32, 64, MODDED);
        texture.setZ(-8.25D);
        texture.setVisible(false);
        texture.setColor(0x123456);
        texture.setOpacity(0.25D);
        texture.setAnchor(2, 1);
        texture.setRotation(135);
        texture.setClickable(false);

        GlassesTypedSnapshot snapshot = GlassesTypedSnapshotCodec.decode(encoded(surface, 17));
        assertEquals(424242L, snapshot.terminalId);
        assertEquals(GlassesSurfaceType.PRIVATE, snapshot.surfaceType);
        assertEquals(17, snapshot.revision);

        GlassesObjectEntry entry = snapshot.objects.get(0);
        assertEquals(GlassesObjectEntry.TEXTURE, entry.type);
        assertEquals(texture.getId(), entry.id);
        assertEquals(-8.25F, entry.z, 0.0001F);
        assertFalse(entry.visible);
        assertEquals(0x123456, entry.color);
        assertEquals(0.25F, entry.opacity, 0.0001F);
        assertEquals(2, entry.anchorX);
        assertEquals(1, entry.anchorY);
        assertEquals(1.5F, entry.x, 0.0001F);
        assertEquals(-2.5F, entry.y, 0.0001F);
        assertEquals(32.0F, entry.width, 0.0001F);
        assertEquals(64.0F, entry.height, 0.0001F);
        assertEquals(MODDED, entry.textureId);
        assertEquals(135.0F, entry.rotation, 0.0001F);
        assertFalse(entry.clickable);
        assertNull(entry.text);
        assertNull(entry.itemId);
        assertNull(entry.fluidId);
        assertNull(entry.points);
    }

    @Test
    void roundTripsZeroSizeAndMaximumSizeTextures() throws Exception {
        Config.glassesMaxTextureSize = 512;
        GlassesSurface surface = new GlassesSurface(1L);
        surface.addTexture(0, 0, 0, 0, VANILLA);
        surface.addTexture(1, 1, 512, 512, VANILLA);

        GlassesTypedSnapshot snapshot = GlassesTypedSnapshotCodec.decode(encoded(surface, 1));
        assertEquals(0.0F, snapshot.objects.get(0).width, 0.0001F);
        assertEquals(0.0F, snapshot.objects.get(0).height, 0.0001F);
        assertEquals(512.0F, snapshot.objects.get(1).width, 0.0001F);
        assertEquals(512.0F, snapshot.objects.get(1).height, 0.0001F);
    }

    @Test
    void rejectsTextureBodiesTruncatedAtEveryTailBoundary() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        surface.addTexture(0, 0, 1, 1, VANILLA);
        int fullLength = encoded(surface, 1).readableBytes();
        assertTrue(fullLength > TEXTURE_STRING_LENGTH_OFFSET);

        for (int removed = 1; removed <= 8; removed++) {
            ByteBuf buffer = encoded(surface, 1);
            buffer.writerIndex(fullLength - removed);
            assertThrows(
                IllegalArgumentException.class,
                () -> GlassesTypedSnapshotCodec.decode(buffer),
                "truncating " + removed + " trailing bytes must be rejected");
        }

        ByteBuf bodyOnly = encoded(surface, 1);
        bodyOnly.writerIndex(TEXTURE_BODY_START + 12);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(bodyOnly));

        ByteBuf withoutString = encoded(surface, 1);
        withoutString.writerIndex(TEXTURE_BODY_START + 16);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(withoutString));
    }

    @Test
    void rejectsOversizedOrNegativeTextureStringLengths() throws Exception {
        ByteBuf tooLarge = encoded(textureSurface(VANILLA), 1);
        tooLarge.setInt(TEXTURE_STRING_LENGTH_OFFSET, Config.glassesMaxTexturePathLength * 4 + 17);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(tooLarge));

        ByteBuf maxInt = encoded(textureSurface(VANILLA), 1);
        maxInt.setInt(TEXTURE_STRING_LENGTH_OFFSET, Integer.MAX_VALUE);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(maxInt));

        ByteBuf negative = encoded(textureSurface(VANILLA), 1);
        negative.setInt(TEXTURE_STRING_LENGTH_OFFSET, -1);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(negative));
    }

    @Test
    void rejectsTextureStringThatDecodesAboveTheConfiguredCharacterCap() throws Exception {
        String shortId = "a:textures/x.png";
        assertEquals(16, shortId.length());
        Config.glassesMaxTexturePathLength = 16;
        Config.glassesTextureNamespaces = "a";
        GlassesSurface surface = new GlassesSurface(1L);
        surface.addTexture(0, 0, 1, 1, shortId);
        ByteBuf buffer = encoded(surface, 1);

        buffer.setInt(TEXTURE_STRING_LENGTH_OFFSET, 17);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(buffer));
    }

    @Test
    void rejectsNegativeAndInfiniteTextureDimensions() throws Exception {
        assertThrows(IllegalArgumentException.class, () -> decodeWithWidth(-1.0F));
        assertThrows(IllegalArgumentException.class, () -> decodeWithHeight(-1.0F));
        assertThrows(IllegalArgumentException.class, () -> decodeWithWidth(Config.glassesMaxTextureSize + 1.0F));
        assertThrows(IllegalArgumentException.class, () -> decodeWithHeight(Config.glassesMaxTextureSize + 1.0F));
        assertThrows(IllegalArgumentException.class, () -> decodeWithWidth(Float.POSITIVE_INFINITY));
        assertThrows(IllegalArgumentException.class, () -> decodeWithHeight(Float.POSITIVE_INFINITY));
        assertThrows(IllegalArgumentException.class, () -> decodeWithWidth(Float.NEGATIVE_INFINITY));
        assertThrows(IllegalArgumentException.class, () -> decodeWithHeight(Float.NEGATIVE_INFINITY));
        assertThrows(IllegalArgumentException.class, () -> decodeWithWidth(Float.NaN));
        assertThrows(IllegalArgumentException.class, () -> decodeWithHeight(Float.NaN));
    }

    @Test
    void decodeRejectsMalformedTextureResourceLocations() {
        String[] invalid = { "Minecraft:textures/a.png", "minecraft:textures/../a.png", "minecraft:textures/a.png?x",
            "minecraft:textures/a.png#frag", "minecraft\\textures\\a.png", ":textures/a.png", "minecraft:textures/",
            "minecraft:textures/.png", "unknown:textures/a.png" };

        for (String textureId : invalid) {
            assertThrows(
                IllegalArgumentException.class,
                () -> GlassesTypedSnapshotCodec.decode(textureFrame(textureId, 1.0F, 1.0F)),
                textureId);
        }
    }

    @Test
    void decodeRejectsTextureIdLongerThanTheConfiguredPathCap() throws Exception {
        ByteBuf buffer = encoded(textureSurface(VANILLA), 1);
        Config.glassesMaxTexturePathLength = 8;
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(buffer));
    }

    @Test
    void textureCapBoundaryCountsEveryTextureAndIsRejectedAtDecode() throws Exception {
        Config.glassesMaxTextureObjects = 2;
        GlassesSurface surface = new GlassesSurface(1L);
        surface.addTexture(0, 0, 1, 1, VANILLA);
        surface.addTexture(1, 1, 1, 1, VANILLA);

        ByteBuf atCap = encoded(surface, 1);
        assertEquals(2, GlassesTypedSnapshotCodec.decode(atCap).objects.size());

        Config.glassesMaxTextureObjects = 1;
        ByteBuf overCap = encoded(surface, 1);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(overCap));
    }

    @Test
    void textureObjectsDoNotConsumeLineOrIconCaps() throws Exception {
        Config.glassesMaxLines = 0;
        Config.glassesMaxItemIcons = 0;
        Config.glassesMaxFluidIcons = 0;
        Config.glassesMaxPolygonPoints = 2;

        GlassesTypedSnapshot snapshot = GlassesTypedSnapshotCodec.decode(textureFrame(VANILLA, 1.0F, 1.0F));
        assertEquals(1, snapshot.objects.size());
        assertEquals(GlassesObjectEntry.TEXTURE, snapshot.objects.get(0).type);
    }

    @Test
    void rejectsTrailingBytesAfterATextureObject() throws Exception {
        ByteBuf buffer = encoded(textureSurface(VANILLA), 1);
        buffer.writeByte(0);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(buffer));
    }

    @Test
    void userdataAndTexturePayloadsStayOutOfTheSnapshot() throws Exception {
        GlassesSurface withUserdata = new GlassesSurface(1L);
        TextureObject texture = withUserdata.addTexture(1, 2, 3, 4, MODDED);
        texture.setUserdata("secret-userdata-" + MODDED);

        GlassesSurface clean = new GlassesSurface(1L);
        clean.addTexture(1, 2, 3, 4, MODDED);

        byte[] withUserdataBytes = bytes(encoded(withUserdata, 1));
        byte[] cleanBytes = bytes(encoded(clean, 1));
        assertArrayEquals(cleanBytes, withUserdataBytes, "userdata must not change the wire payload");

        String wire = new String(withUserdataBytes, StandardCharsets.UTF_8);
        assertTrue(wire.contains(MODDED), "the resource location is the only texture data on the wire");
        assertFalse(wire.contains("secret-userdata"));

        GlassesTypedSnapshot snapshot = GlassesTypedSnapshotCodec.decode(Unpooled.wrappedBuffer(withUserdataBytes));
        assertEquals(MODDED, snapshot.objects.get(0).textureId);
        assertEquals("secret-userdata-" + MODDED, texture.getUserdata(), "server-side userdata is preserved");
    }

    @Test
    void textureDataDoesNotPopulateOtherEntryFields() throws Exception {
        String textureId = "minecraft:textures/gui/widgets.png";
        GlassesObjectEntry entry = GlassesTypedSnapshotCodec.decode(textureFrame(textureId, 2, 3)).objects.get(0);

        assertEquals(textureId, entry.textureId);
        assertNull(entry.text);
        assertNull(entry.itemId);
        assertNull(entry.fluidId);
        assertNull(entry.points);
        assertEquals(GlassesObjectEntry.TEXTURE, entry.type);
    }

    private static GlassesSurface textureSurface(String textureId) throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        surface.addTexture(0, 0, 1, 1, textureId);
        return surface;
    }

    private static ByteBuf encoded(GlassesSurface surface, int revision) {
        ByteBuf buffer = Unpooled.buffer();
        GlassesTypedSnapshotCodec.encode(surface, revision, buffer);
        return buffer;
    }

    private static byte[] bytes(ByteBuf buffer) {
        byte[] bytes = new byte[buffer.readableBytes()];
        buffer.readBytes(bytes);
        return bytes;
    }

    private static void decodeWithWidth(float width) {
        GlassesTypedSnapshotCodec.decode(textureFrameWithSize(VANILLA, width, 1.0F));
    }

    private static void decodeWithHeight(float height) {
        GlassesTypedSnapshotCodec.decode(textureFrameWithSize(VANILLA, 1.0F, height));
    }

    private static ByteBuf textureFrameWithSize(String textureId, float width, float height) {
        ByteBuf buffer = textureFrame(textureId, width, height);
        assertEquals(width, buffer.getFloat(TEXTURE_WIDTH_OFFSET));
        assertEquals(height, buffer.getFloat(TEXTURE_HEIGHT_OFFSET));
        return buffer;
    }

    private static ByteBuf textureFrame(String textureId, float width, float height) {
        byte[] idBytes = textureId.getBytes(StandardCharsets.UTF_8);
        ByteBuf buffer = Unpooled.buffer();
        buffer.writeInt(GlassesTypedSnapshotCodec.MAGIC);
        buffer.writeShort(GlassesTypedSnapshotCodec.VERSION_2);
        buffer.writeLong(1L);
        buffer.writeByte(GlassesSurfaceType.GLOBAL.ordinal());
        buffer.writeInt(1);
        buffer.writeInt(0);
        buffer.writeInt(0);
        buffer.writeInt(1);
        buffer.writeByte(GlassesObjectEntry.TEXTURE);
        buffer.writeInt(1);
        buffer.writeFloat(0.0F);
        buffer.writeBoolean(true);
        buffer.writeInt(0xFFFFFF);
        buffer.writeFloat(1.0F);
        buffer.writeByte(0);
        buffer.writeByte(0);
        buffer.writeInt(0);
        buffer.writeFloat(0.0F);
        buffer.writeFloat(0.0F);
        buffer.writeFloat(width);
        buffer.writeFloat(height);
        buffer.writeInt(idBytes.length);
        buffer.writeBytes(idBytes);
        buffer.writeFloat(0.0F);
        buffer.writeBoolean(true);
        return buffer;
    }
}
