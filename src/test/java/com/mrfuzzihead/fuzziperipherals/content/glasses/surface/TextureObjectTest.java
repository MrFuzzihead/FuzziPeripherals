package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;

import dan200.computercraft.api.lua.LuaException;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

class TextureObjectTest {

    private static final String VANILLA = "minecraft:textures/gui/widgets.png";
    private static final String MODDED = "fuzziperipherals:textures/gui/hud.png";

    private int maxObjects;
    private int maxTextureObjects;
    private int maxTexturePathLength;
    private int maxTextureSize;
    private String textureNamespaces;

    @BeforeEach
    void captureConfig() {
        maxObjects = Config.glassesMaxObjects;
        maxTextureObjects = Config.glassesMaxTextureObjects;
        maxTexturePathLength = Config.glassesMaxTexturePathLength;
        maxTextureSize = Config.glassesMaxTextureSize;
        textureNamespaces = Config.glassesTextureNamespaces;
    }

    @AfterEach
    void restoreConfig() {
        Config.glassesMaxObjects = maxObjects;
        Config.glassesMaxTextureObjects = maxTextureObjects;
        Config.glassesMaxTexturePathLength = maxTexturePathLength;
        Config.glassesMaxTextureSize = maxTextureSize;
        Config.glassesTextureNamespaces = textureNamespaces;
    }

    @Test
    void addTextureStoresGeometryAndDefaults() throws Exception {
        GlassesSurface surface = new GlassesSurface(7L);
        TextureObject texture = surface.addTexture(1, 2, 3, 4, VANILLA);

        assertEquals(GlassesObjectEntry.TEXTURE, texture.getType());
        assertEquals(1, texture.getId());
        assertEquals(1.0F, texture.getX(), 0.0001F);
        assertEquals(2.0F, texture.getY(), 0.0001F);
        assertEquals(3.0F, texture.getWidth(), 0.0001F);
        assertEquals(4.0F, texture.getHeight(), 0.0001F);
        assertEquals(VANILLA, texture.getTextureId());
        assertEquals(0.0F, texture.getZ(), 0.0001F);
        assertEquals(0xFFFFFF, texture.getColor());
        assertEquals(1.0F, texture.getOpacity(), 0.0001F);
        assertEquals(0, texture.getAnchorX());
        assertEquals(0, texture.getAnchorY());
        assertEquals(0.0F, texture.getRotation(), 0.0001F);
        assertTrue(texture.getVisible());
        assertTrue(texture.getClickable());
    }

    @Test
    void entryCarriesRendererIndependentTextureData() throws Exception {
        GlassesSurface surface = new GlassesSurface(7L);
        TextureObject texture = surface.addTexture(10, 20, 30, 40, "  " + MODDED + "  ");
        texture.setZ(4.5D);
        texture.setAnchor(2, 1);
        texture.setRotation(90);
        texture.setColor(0xAABBCC);
        texture.setOpacity(0.5D);
        texture.setVisible(false);
        texture.setClickable(false);

        GlassesObjectEntry entry = texture.toEntry();
        assertEquals(GlassesObjectEntry.TEXTURE, entry.type);
        assertEquals(texture.getId(), entry.id);
        assertEquals(MODDED, entry.textureId);
        assertEquals(10.0F, entry.x, 0.0001F);
        assertEquals(20.0F, entry.y, 0.0001F);
        assertEquals(30.0F, entry.width, 0.0001F);
        assertEquals(40.0F, entry.height, 0.0001F);
        assertEquals(4.5F, entry.z, 0.0001F);
        assertEquals(2, entry.anchorX);
        assertEquals(1, entry.anchorY);
        assertEquals(90.0F, entry.rotation, 0.0001F);
        assertEquals(0xAABBCC, entry.color);
        assertEquals(0.5F, entry.opacity, 0.0001F);
        assertFalse(entry.visible);
        assertFalse(entry.clickable);
        assertNull(entry.text);
        assertNull(entry.itemId);
        assertNull(entry.fluidId);
    }

    @Test
    void settersUpdateStateAndRejectBadValues() throws Exception {
        GlassesSurface surface = new GlassesSurface(7L);
        TextureObject texture = surface.addTexture(1, 2, 3, 4, VANILLA);

        texture.setPosition(5, 6);
        texture.setSize(7, 8);
        texture.setTexture(MODDED);
        assertEquals(5.0F, texture.getX(), 0.0001F);
        assertEquals(6.0F, texture.getY(), 0.0001F);
        assertEquals(7.0F, texture.getWidth(), 0.0001F);
        assertEquals(8.0F, texture.getHeight(), 0.0001F);
        assertEquals(MODDED, texture.getTextureId());

        assertThrows(LuaException.class, () -> texture.setPosition(Double.NaN, 0));
        assertThrows(LuaException.class, () -> texture.setPosition(0, Double.POSITIVE_INFINITY));
        assertThrows(LuaException.class, () -> texture.setSize(-1, 1));
        assertThrows(LuaException.class, () -> texture.setSize(1, -1));
        assertThrows(LuaException.class, () -> texture.setSize(Double.NaN, 1));
        assertThrows(LuaException.class, () -> texture.setTexture(null));
        assertThrows(LuaException.class, () -> texture.setTexture("minecraft:not_a_texture"));

        assertEquals(5.0F, texture.getX(), 0.0001F);
        assertEquals(6.0F, texture.getY(), 0.0001F);
        assertEquals(7.0F, texture.getWidth(), 0.0001F);
        assertEquals(8.0F, texture.getHeight(), 0.0001F);
        assertEquals(MODDED, texture.getTextureId(), "a rejected setTexture must keep the old value");
    }

    @Test
    void rejectsInvalidTextureIds() {
        GlassesSurface surface = new GlassesSurface(7L);

        assertThrows(LuaException.class, () -> surface.addTexture(0, 0, 1, 1, null));
        assertThrows(LuaException.class, () -> surface.addTexture(0, 0, 1, 1, ""));
        assertThrows(LuaException.class, () -> surface.addTexture(0, 0, 1, 1, "   "));
        assertThrows(LuaException.class, () -> surface.addTexture(0, 0, 1, 1, "minecraft:stone"));
        assertThrows(LuaException.class, () -> surface.addTexture(0, 0, 1, 1, "minecraft:textures/.png"));
        assertThrows(LuaException.class, () -> surface.addTexture(0, 0, 1, 1, "minecraft:textures/gui"));
        assertThrows(LuaException.class, () -> surface.addTexture(0, 0, 1, 1, "minecraft:textures/gui.pngx"));
        assertThrows(LuaException.class, () -> surface.addTexture(0, 0, 1, 1, "minecraft:\\textures\\gui\\a.png"));
        assertThrows(LuaException.class, () -> surface.addTexture(0, 0, 1, 1, "minecraft:textures/../a.png"));
        assertThrows(LuaException.class, () -> surface.addTexture(0, 0, 1, 1, "http://example.com/a.png"));
        assertThrows(LuaException.class, () -> surface.addTexture(0, 0, 1, 1, "https://example.com/a.png"));
        assertThrows(LuaException.class, () -> surface.addTexture(0, 0, 1, 1, "/tmp/a.png"));
        assertThrows(LuaException.class, () -> surface.addTexture(0, 0, 1, 1, "C:/tmp/a.png"));
        assertThrows(LuaException.class, () -> surface.addTexture(0, 0, 1, 1, "minecraft:textures/a b.png"));
        assertThrows(LuaException.class, () -> surface.addTexture(0, 0, 1, 1, "minecraft:textures/a\nb.png"));
        assertThrows(LuaException.class, () -> surface.addTexture(0, 0, 1, 1, "Minecraft:textures/gui.png"));
        assertThrows(LuaException.class, () -> surface.addTexture(0, 0, 1, 1, "unknown:textures/gui.png"));
        assertTrue(
            surface.getAllIds()
                .isEmpty());
    }

    @Test
    void textureIdLengthIsCapped() throws Exception {
        Config.glassesMaxTexturePathLength = 40;
        GlassesSurface surface = new GlassesSurface(7L);

        String tooLong = "minecraft:textures/" + "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa.png";
        assertTrue(tooLong.length() > 40);
        assertThrows(LuaException.class, () -> surface.addTexture(0, 0, 1, 1, tooLong));

        String atCap = "minecraft:textures/gui/abcdefgh.png";
        assertTrue(atCap.length() <= 40);
        assertNotNull(surface.addTexture(0, 0, 1, 1, atCap));
    }

    @Test
    void namespaceAllowlistIsReadFromConfig() throws Exception {
        Config.glassesTextureNamespaces = "minecraft , fuzziperipherals";
        GlassesSurface surface = new GlassesSurface(7L);
        assertNotNull(surface.addTexture(0, 0, 1, 1, VANILLA));
        assertNotNull(surface.addTexture(0, 0, 1, 1, MODDED));

        Config.glassesTextureNamespaces = "fuzziperipherals";
        assertThrows(LuaException.class, () -> surface.addTexture(0, 0, 1, 1, VANILLA));
        assertNotNull(surface.addTexture(0, 0, 1, 1, MODDED));

        Config.glassesTextureNamespaces = "";
        assertThrows(LuaException.class, () -> surface.addTexture(0, 0, 1, 1, VANILLA));
        Config.glassesTextureNamespaces = null;
        assertThrows(LuaException.class, () -> surface.addTexture(0, 0, 1, 1, VANILLA));
    }

    @Test
    void sizeValidationCoversFinitenessNonNegativeAndCap() {
        Config.glassesMaxTextureSize = 16;
        GlassesSurface surface = new GlassesSurface(7L);

        assertThrows(LuaException.class, () -> surface.addTexture(0, 0, -1, 1, VANILLA));
        assertThrows(LuaException.class, () -> surface.addTexture(0, 0, 1, -1, VANILLA));
        assertThrows(LuaException.class, () -> surface.addTexture(0, 0, Double.NaN, 1, VANILLA));
        assertThrows(LuaException.class, () -> surface.addTexture(0, 0, 1, Double.POSITIVE_INFINITY, VANILLA));
        assertThrows(LuaException.class, () -> surface.addTexture(0, 0, 17, 1, VANILLA));
        assertThrows(LuaException.class, () -> surface.addTexture(0, 0, 1, 17, VANILLA));
        assertThrows(LuaException.class, () -> surface.addTexture(Double.NaN, 0, 1, 1, VANILLA));
        assertTrue(
            surface.getAllIds()
                .isEmpty());
    }

    @Test
    void textureCapOnlyLimitsTextures() throws Exception {
        Config.glassesMaxTextureObjects = 1;
        GlassesSurface surface = new GlassesSurface(7L);

        surface.addTexture(0, 0, 1, 1, VANILLA);
        assertThrows(LuaException.class, () -> surface.addTexture(1, 1, 1, 1, VANILLA));
        assertNotNull(surface.addText(0, 0, "still allowed", null));
        assertNotNull(surface.addBox(0, 0, 1, 1, null));
        assertNotNull(surface.addFluidIcon(0, 0, 1, 1, "water", null));
        assertEquals(
            4,
            surface.getAllIds()
                .size());
    }

    @Test
    void objectCapAlsoAppliesToTextures() {
        Config.glassesMaxObjects = 0;
        GlassesSurface surface = new GlassesSurface(7L);
        assertThrows(LuaException.class, () -> surface.addTexture(0, 0, 1, 1, VANILLA));
        assertTrue(
            surface.getAllIds()
                .isEmpty());
    }

    @Test
    void codecRoundTripsTextureObjects() throws Exception {
        GlassesSurface surface = new GlassesSurface(123L, GlassesSurfaceType.PRIVATE, null);
        TextureObject texture = surface.addTexture(1.5, 2.5, 32, 64, MODDED);
        texture.setAnchor(1, 2);
        texture.setRotation(45);
        surface.addText(0, 0, "keep", null);

        ByteBuf buffer = Unpooled.buffer();
        GlassesTypedSnapshotCodec.encode(surface, 9, buffer);
        GlassesTypedSnapshot snapshot = GlassesTypedSnapshotCodec.decode(buffer);

        assertEquals(2, snapshot.objects.size());
        GlassesObjectEntry entry = snapshot.objects.get(0);
        assertEquals(GlassesObjectEntry.TEXTURE, entry.type);
        assertEquals(texture.getId(), entry.id);
        assertEquals(1.5F, entry.x, 0.0001F);
        assertEquals(2.5F, entry.y, 0.0001F);
        assertEquals(32.0F, entry.width, 0.0001F);
        assertEquals(64.0F, entry.height, 0.0001F);
        assertEquals(MODDED, entry.textureId);
        assertEquals(1, entry.anchorX);
        assertEquals(2, entry.anchorY);
        assertEquals(45.0F, entry.rotation, 0.0001F);
        assertNull(entry.fluidId);
        assertNull(entry.text);
    }

    @Test
    void codecRejectsTextureObjectsAboveCap() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        surface.addTexture(0, 0, 1, 1, VANILLA);
        surface.addTexture(1, 1, 1, 1, VANILLA);
        ByteBuf buffer = Unpooled.buffer();
        GlassesTypedSnapshotCodec.encode(surface, 1, buffer);

        Config.glassesMaxTextureObjects = 1;
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(buffer));
    }

    @Test
    void codecRejectsDisallowedTextureNamespace() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        surface.addTexture(0, 0, 1, 1, MODDED);
        ByteBuf buffer = Unpooled.buffer();
        GlassesTypedSnapshotCodec.encode(surface, 1, buffer);

        Config.glassesTextureNamespaces = "minecraft";
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(buffer));
    }

    @Test
    void codecRejectsOversizedTextureSize() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        surface.addTexture(0, 0, 32, 32, VANILLA);
        ByteBuf buffer = Unpooled.buffer();
        GlassesTypedSnapshotCodec.encode(surface, 1, buffer);

        Config.glassesMaxTextureSize = 16;
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(buffer));
    }

    @Test
    void codecRejectsTextureIdAbovePathCap() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        surface.addTexture(0, 0, 1, 1, VANILLA);
        ByteBuf buffer = Unpooled.buffer();
        GlassesTypedSnapshotCodec.encode(surface, 1, buffer);

        Config.glassesMaxTexturePathLength = 8;
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(buffer));
    }
}
