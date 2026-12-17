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

/** Edge cases for texture resource-location validation and the texture drawable contract. */
class TextureObjectValidationTest {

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
    void rejectsNullAndMalformedResourceLocations() {
        String[] invalid = {
            // Empty or whitespace-only.
            "", "   ", "\t\n",
            // Uppercase namespace, path or extension.
            "Minecraft:textures/gui/a.png", "minecraft:textures/Gui/a.png", "minecraft:textures/gui/A.PNG",
            "minecraft:Textures/gui/a.png",
            // Missing or empty namespace and path.
            ":textures/gui/a.png", "minecraft:textures/.png", "minecraft:textures/",
            // Missing mandatory textures/ prefix or .png suffix.
            "minecraft:gui/a.png", "minecraft:textures/gui/a", "minecraft:textures/gui/a.jpg",
            "minecraft:textures/gui/a.png/extra",
            // Trailing slash and doubled separators at the end.
            "minecraft:textures/gui/", "minecraft:textures/gui//",
            // Query strings and fragments.
            "minecraft:textures/gui/a.png?x=1", "minecraft:textures/gui/a.png#frag", "minecraft:textures/gui/a.png&x=1",
            // Windows separators and absolute paths.
            "minecraft\\textures\\gui\\a.png", "C:\\textures\\a.png", "/textures/a.png",
            // Embedded whitespace and control characters.
            "minecraft:textures/gui/a b.png", "minecraft:textures/gui/a\tb.png", "minecraft:textures/gui/a\u0000b.png",
            "minecraft:textures/gui/a\u0001b.png", "minecraft:textures/gui/a\u007Fb.png",
            // Parent-directory traversal in any position.
            "minecraft:textures/../a.png", "minecraft:textures/gui/..png", "minecraft:textures/gui/..",
            "..:textures/a.png",
            // Non-ASCII characters.
            "minecraft:textures/gu\u00EF/a.png", "m\u00EFnecraft:textures/a.png",
            // URLs and schemes.
            "http://example.com/a.png", "https://example.com/a.png", "ftp://minecraft/textures/a.png",
            // Extra separators and disallowed namespaces.
            "minecraft::textures/a.png", "minecraft:gui:textures/a.png", "unknown:textures/gui/a.png",
            "minecraft extra:textures/a.png", "minecraftx:textures/gui/a.png", "MINECRAFT:textures/a.png" };

        for (String candidate : invalid) {
            assertThrows(LuaException.class, () -> TextureObject.validateTextureId(candidate), candidate);
        }
        assertThrows(LuaException.class, () -> TextureObject.validateTextureId(null));
    }

    @Test
    void rejectsMalformedIdsAtTheSurfaceEntryPointWithoutMutatingIt() {
        GlassesSurface surface = new GlassesSurface(1L);

        assertThrows(LuaException.class, () -> surface.addTexture(0, 0, 1, 1, "minecraft:textures/Gui/a.png"));
        assertThrows(LuaException.class, () -> surface.addTexture(0, 0, 1, 1, "minecraft:textures/gui/"));
        assertThrows(LuaException.class, () -> surface.addTexture(0, 0, 1, 1, "minecraft:textures/a.png?x=1"));
        assertThrows(LuaException.class, () -> surface.addTexture(0, 0, 1, 1, "minecraft:textures/a.png#frag"));
        assertThrows(LuaException.class, () -> surface.addTexture(0, 0, 1, 1, ":textures/a.png"));
        assertThrows(LuaException.class, () -> surface.addTexture(0, 0, 1, 1, "minecraft:textures/a.png\u007F"));

        assertTrue(
            surface.getAllIds()
                .isEmpty());
        assertFalse(surface.isDirty(), "a rejected texture must not dirty the surface");
    }

    @Test
    void acceptsValidBoundaryResourceLocations() throws Exception {
        assertEquals(VANILLA, TextureObject.validateTextureId(VANILLA));
        assertEquals(MODDED, TextureObject.validateTextureId(MODDED));
        assertEquals("minecraft:textures/a.png", TextureObject.validateTextureId("minecraft:textures/a.png"));
        assertEquals(
            "minecraft:textures/gui/deep/path_1.2-3.png",
            TextureObject.validateTextureId("minecraft:textures/gui/deep/path_1.2-3.png"));

        assertTrue(TextureObject.isNamespaceAllowed("minecraft"));
        assertTrue(TextureObject.isNamespaceAllowed("fuzziperipherals"));
        assertFalse(TextureObject.isNamespaceAllowed("Minecraft"));
        assertFalse(TextureObject.isNamespaceAllowed("minecraftx"));
        assertFalse(TextureObject.isNamespaceAllowed(null));

        Config.glassesTextureNamespaces = "a.b-c_1";
        assertEquals("a.b-c_1:textures/x.png", TextureObject.validateTextureId("a.b-c_1:textures/x.png"));
    }

    @Test
    void trimsOuterWhitespaceButNeverAllowsInnerWhitespace() throws Exception {
        assertEquals(VANILLA, TextureObject.validateTextureId("  " + VANILLA + "  "));
        assertEquals(VANILLA, TextureObject.validateTextureId("\t" + VANILLA + "\n"));
        assertThrows(LuaException.class, () -> TextureObject.validateTextureId("minecraft:textures/gui/a\u00A0b.png"));
        assertThrows(LuaException.class, () -> TextureObject.validateTextureId("minecraft:textures/gui/a b.png"));
    }

    @Test
    void pathLengthBoundaryIsInclusiveAfterTrimming() throws Exception {
        Config.glassesMaxTexturePathLength = 40;

        String atCap = textureIdOfLength(40);
        assertEquals(40, atCap.length());
        assertNotNull(
            new GlassesSurface(1L).addTexture(0, 0, 1, 1, atCap),
            "a path exactly at the character cap must be accepted");
        assertEquals(atCap, TextureObject.validateTextureId("  " + atCap + "  "));

        String overCap = textureIdOfLength(41);
        assertThrows(LuaException.class, () -> TextureObject.validateTextureId(overCap));
        assertThrows(LuaException.class, () -> new GlassesSurface(1L).addTexture(0, 0, 1, 1, overCap));
    }

    @Test
    void longNamespaceIsAcceptedOnlyWhenItFitsAndIsAllowlisted() throws Exception {
        Config.glassesMaxTexturePathLength = 64;
        String namespace = "abcdefghijklmnopqrstuvwxyzabc";
        Config.glassesTextureNamespaces = namespace;
        String textureId = namespace + ":textures/a.png";

        assertEquals(textureId, TextureObject.validateTextureId(textureId));
        assertNotNull(new GlassesSurface(1L).addTexture(0, 0, 1, 1, textureId));

        Config.glassesTextureNamespaces = "abcdefghijklmnopqrstuvwxyzab";
        assertThrows(LuaException.class, () -> TextureObject.validateTextureId(textureId));
    }

    @Test
    void namespaceAllowlistTrimsEntriesAndRejectsEmptyConfiguration() throws Exception {
        Config.glassesTextureNamespaces = " minecraft , , fuzziperipherals ,,extra ";
        GlassesSurface surface = new GlassesSurface(1L);

        assertNotNull(surface.addTexture(0, 0, 1, 1, VANILLA));
        assertNotNull(surface.addTexture(1, 1, 1, 1, MODDED));
        assertNotNull(surface.addTexture(2, 2, 1, 1, "extra:textures/a.png"));
        assertThrows(LuaException.class, () -> surface.addTexture(3, 3, 1, 1, "other:textures/a.png"));

        Config.glassesTextureNamespaces = ",,";
        assertThrows(LuaException.class, () -> TextureObject.validateTextureId(VANILLA));

        Config.glassesTextureNamespaces = null;
        assertThrows(LuaException.class, () -> TextureObject.validateTextureId(VANILLA));
        assertFalse(TextureObject.isNamespaceAllowed("minecraft"));
    }

    @Test
    void sizeBoundaryIsInclusiveAndBothAxesAreChecked() throws Exception {
        Config.glassesMaxTextureSize = 16;
        GlassesSurface surface = new GlassesSurface(1L);

        TextureObject atCap = surface.addTexture(0, 0, 16, 16, VANILLA);
        assertEquals(16.0F, atCap.getWidth(), 0.0001F);
        assertEquals(16.0F, atCap.getHeight(), 0.0001F);

        assertThrows(LuaException.class, () -> surface.addTexture(0, 0, 16.001, 16, VANILLA));
        assertThrows(LuaException.class, () -> surface.addTexture(0, 0, 16, 16.001, VANILLA));
        assertThrows(LuaException.class, () -> surface.addTexture(0, 0, 16.001, 1, VANILLA));
        assertThrows(LuaException.class, () -> surface.addTexture(0, 0, 1, 16.001, VANILLA));
        assertThrows(LuaException.class, () -> surface.addTexture(0, 0, Double.NEGATIVE_INFINITY, 1, VANILLA));
        assertThrows(LuaException.class, () -> surface.addTexture(0, 0, 1, Double.POSITIVE_INFINITY, VANILLA));

        surface.markClean();
        atCap.setSize(16, 16);
        assertTrue(surface.isDirty());
        assertThrows(LuaException.class, () -> atCap.setSize(16.001, 16));
        assertEquals(16.0F, atCap.getWidth(), 0.0001F, "a rejected size must keep the old width");
        assertEquals(16.0F, atCap.getHeight(), 0.0001F);
    }

    @Test
    void positionIsClampedWhileNonFiniteValuesAreRejected() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        TextureObject texture = surface.addTexture(1.0E9D, -1.0E9D, 1, 1, VANILLA);
        assertEquals(32768.0F, texture.getX(), 0.0001F);
        assertEquals(-32768.0F, texture.getY(), 0.0001F);

        texture.setPosition(-1.0E9D, 1.0E9D);
        assertEquals(-32768.0F, texture.getX(), 0.0001F);
        assertEquals(32768.0F, texture.getY(), 0.0001F);
        assertThrows(LuaException.class, () -> texture.setPosition(Double.NaN, 0));
        assertThrows(LuaException.class, () -> texture.setPosition(0, Double.NEGATIVE_INFINITY));
    }

    @Test
    void textureCapFreesCapacityOnRemoveAndClear() throws Exception {
        Config.glassesMaxTextureObjects = 2;
        GlassesSurface surface = new GlassesSurface(1L);

        TextureObject first = surface.addTexture(0, 0, 1, 1, VANILLA);
        surface.addTexture(1, 1, 1, 1, MODDED);
        assertThrows(LuaException.class, () -> surface.addTexture(2, 2, 1, 1, VANILLA));

        assertTrue(surface.remove(first.getId()));
        assertNotNull(surface.addTexture(3, 3, 1, 1, VANILLA), "removing a texture must free one slot");
        assertThrows(LuaException.class, () -> surface.addTexture(4, 4, 1, 1, VANILLA));
        assertFalse(surface.remove(first.getId()), "removing a missing id must report false");

        surface.clear();
        assertNotNull(surface.addTexture(5, 5, 1, 1, VANILLA));
        assertNotNull(surface.addTexture(6, 6, 1, 1, MODDED));
        assertThrows(LuaException.class, () -> surface.addTexture(7, 7, 1, 1, VANILLA));
    }

    @Test
    void sharedObjectCapInteractsWithTheTextureCap() throws Exception {
        Config.glassesMaxObjects = 2;
        Config.glassesMaxTextureObjects = 2;
        GlassesSurface surface = new GlassesSurface(1L);

        TextObject text = surface.addText(0, 0, "first", null);
        TextureObject texture = surface.addTexture(0, 0, 1, 1, VANILLA);
        assertEquals(2, texture.getId(), "ids stay contiguous after a successful add");

        assertThrows(LuaException.class, () -> surface.addTexture(0, 0, 1, 1, VANILLA));
        assertThrows(LuaException.class, () -> surface.addText(0, 0, "blocked", null));
        assertTrue(surface.remove(text.getId()));
        assertNotNull(surface.addTexture(0, 0, 1, 1, VANILLA), "the shared object cap frees one slot");
        assertEquals(
            3,
            surface.getAllIds()
                .get(1));
    }

    @Test
    void rejectedAddsDoNotConsumeIdsOrDirtyTheSurface() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        TextureObject first = surface.addTexture(0, 0, 1, 1, VANILLA);
        surface.markClean();

        assertThrows(LuaException.class, () -> surface.addTexture(0, 0, 1, 1, "minecraft:textures/a.png?x"));
        assertThrows(LuaException.class, () -> surface.addTexture(0, 0, -1, 1, VANILLA));
        assertThrows(LuaException.class, () -> surface.addTexture(Double.NaN, 0, 1, 1, VANILLA));
        assertFalse(surface.isDirty(), "validation failures must not mark the surface dirty");

        TextureObject second = surface.addTexture(0, 0, 1, 1, VANILLA);
        assertEquals(first.getId() + 1, second.getId(), "failed adds must not consume an id");
    }

    @Test
    void textureSettersFollowTheCommonDirtyContract() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        TextureObject texture = surface.addTexture(0, 0, 1, 1, VANILLA);
        assertTrue(surface.isDirty());

        surface.markClean();
        texture.setPosition(4, 5);
        assertTrue(surface.isDirty());
        assertEquals(4.0F, texture.getX(), 0.0001F);
        assertEquals(5.0F, texture.getY(), 0.0001F);

        surface.markClean();
        texture.setSize(6, 7);
        assertTrue(surface.isDirty());
        assertEquals(6.0F, texture.getWidth(), 0.0001F);
        assertEquals(7.0F, texture.getHeight(), 0.0001F);

        surface.markClean();
        texture.setTexture("  " + MODDED + "  ");
        assertTrue(surface.isDirty());
        assertEquals(MODDED, texture.getTextureId());

        surface.markClean();
        assertThrows(LuaException.class, () -> texture.setTexture("minecraft:textures/gui/"));
        assertFalse(surface.isDirty(), "a rejected setTexture must not mark the surface dirty");
        assertEquals(MODDED, texture.getTextureId());

        surface.markClean();
        texture.setVisible(false);
        assertTrue(surface.isDirty());
        surface.markClean();
        texture.setColor(0x010203);
        assertTrue(surface.isDirty());
        surface.markClean();
        texture.setOpacity(0.25D);
        assertTrue(surface.isDirty());
        surface.markClean();
        texture.setZ(3);
        assertTrue(surface.isDirty());
        surface.markClean();
        texture.setAnchor(1, 2);
        assertTrue(surface.isDirty());
        surface.markClean();
        texture.setRotation(370);
        assertTrue(surface.isDirty());
        surface.markClean();
        texture.setClickable(false);
        assertTrue(surface.isDirty());
    }

    @Test
    void commonPropertiesRoundTripThroughTheEntry() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        TextureObject texture = surface.addTexture(10, 20, 30, 40, "  " + MODDED + "  ");

        assertNull(texture.getUserdata());
        assertEquals(0xFFFFFF, texture.getColor());
        assertEquals(1.0F, texture.getOpacity(), 0.0001F);
        assertTrue(texture.getVisible());
        assertTrue(texture.getClickable());
        assertEquals(0.0F, texture.getRotation(), 0.0001F);

        texture.setZ(-3.5D);
        texture.setVisible(false);
        texture.setColor(0xFFAABBCC);
        texture.setOpacity(0.75D);
        texture.setAnchor(2, 1);
        texture.setRotation(-450);
        texture.setClickable(false);

        GlassesObjectEntry entry = texture.toEntry();
        assertEquals(GlassesObjectEntry.TEXTURE, entry.type);
        assertEquals(texture.getId(), entry.id);
        assertEquals(-3.5F, entry.z, 0.0001F);
        assertFalse(entry.visible);
        assertEquals(0xAABBCC, entry.color);
        assertEquals(0.75F, entry.opacity, 0.0001F);
        assertEquals(2, entry.anchorX);
        assertEquals(1, entry.anchorY);
        assertEquals(-90.0F, entry.rotation, 0.0001F);
        assertFalse(entry.clickable);
        assertEquals(MODDED, entry.textureId);
        assertEquals(10.0F, entry.x, 0.0001F);
        assertEquals(20.0F, entry.y, 0.0001F);
        assertEquals(30.0F, entry.width, 0.0001F);
        assertEquals(40.0F, entry.height, 0.0001F);
        assertNull(entry.text);
        assertNull(entry.itemId);
        assertNull(entry.fluidId);
        assertNull(entry.points);
    }

    @Test
    void userdataIsServerOnlyAndIndependentOfTextureData() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        TextureObject texture = surface.addTexture(0, 0, 1, 1, VANILLA);

        surface.markClean();
        texture.setUserdata("server-only");
        assertFalse(surface.isDirty(), "userdata is server-only and must not trigger a snapshot");
        assertEquals("server-only", texture.getUserdata());
        assertEquals(VANILLA, texture.getTextureId());

        texture.setTexture(MODDED);
        assertEquals("server-only", texture.getUserdata(), "setTexture must not disturb userdata");
        assertEquals(MODDED, texture.getTextureId());
        assertFalse(
            texture.toEntry().textureId.contains("server-only"),
            "userdata must never be folded into the texture resource location");
    }

    @Test
    void deleteRemovesTheTextureFromTheSurface() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        TextureObject texture = surface.addTexture(0, 0, 1, 1, VANILLA);
        assertEquals(
            1,
            surface.snapshotObjects()
                .size());

        surface.markClean();
        texture.delete();
        assertTrue(surface.isDirty());
        assertNull(surface.getById(texture.getId()));
        assertTrue(
            surface.snapshotObjects()
                .isEmpty());
        assertFalse(surface.remove(texture.getId()), "deleting twice must report false");
    }

    private static String textureIdOfLength(int length) {
        String prefix = "minecraft:textures/";
        String suffix = ".png";
        int pathLength = length - prefix.length() - suffix.length();
        assertTrue(pathLength > 0, "requested length is too short for a texture id");
        StringBuilder path = new StringBuilder(pathLength);
        for (int i = 0; i < pathLength; i++) {
            path.append('a');
        }
        return prefix + path + suffix;
    }
}
