package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;

import dan200.computercraft.api.lua.LuaException;

/** W4a.3 explicit-id upserts and clearElement. */
class GlassesIdConvenienceTest {

    private int maxId;
    private int maxObjects;

    @BeforeEach
    void captureConfig() {
        maxId = Config.glassesMaxId;
        maxObjects = Config.glassesMaxObjects;
    }

    @AfterEach
    void restoreConfig() {
        Config.glassesMaxId = maxId;
        Config.glassesMaxObjects = maxObjects;
    }

    @Test
    void explicitIdUpsertPreservesIdentityUserdataAndChildren() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        GroupObject group = surface.addGroupWithId(9, 10, 20);
        group.setUserdata("marker");
        BoxObject child = group.addBox(1, 2, 3, 4, 0xFFFFFF);
        int childId = child.getId();

        GroupObject updated = surface.addGroupWithId(9, 30, 40);

        assertSame(group, updated);
        assertSame(group, surface.getById(9));
        assertEquals(30.0F, updated.getX(), 0.0001F);
        assertEquals(40.0F, updated.getY(), 0.0001F);
        assertEquals("marker", updated.getUserdata());
        assertEquals(
            1,
            updated.getChildren()
                .size());
        assertSame(child, surface.getById(childId));
        assertEquals(9, child.getParentId());
        assertEquals(Arrays.asList(9, childId), surface.getAllIds());
    }

    @Test
    void sameIdWithADifferentTypeIsRejectedWithoutMutation() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        BoxObject box = surface.addBoxWithId(4, 1, 2, 30, 40, 0x112233);
        List<Integer> before = surface.getAllIds();

        assertThrows(LuaException.class, () -> surface.addTextWithId(4, 0, 0, "text", null));
        assertThrows(LuaException.class, () -> surface.addLineWithId(4, 0, 0, 1, 1, null));
        assertThrows(LuaException.class, () -> surface.addGroupWithId(4, 0, 0));

        assertSame(box, surface.getById(4));
        assertEquals(GlassesObjectEntry.BOX, box.getType());
        assertEquals(1.0F, box.getX(), 0.0001F);
        assertEquals(30.0F, box.getWidth(), 0.0001F);
        assertEquals(0x112233, box.getColor());
        assertEquals(before, surface.getAllIds());
    }

    @Test
    void invalidIdsAreRejectedAndDoNotConsumeCapacity() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);

        assertThrows(LuaException.class, () -> surface.addBoxWithId(0, 0, 0, 1, 1, null));
        assertThrows(LuaException.class, () -> surface.addBoxWithId(-3, 0, 0, 1, 1, null));
        assertThrows(LuaException.class, () -> surface.addBoxWithId(Config.glassesMaxId + 1, 0, 0, 1, 1, null));
        assertTrue(
            surface.getAllIds()
                .isEmpty());

        assertEquals(
            1,
            surface.addBox(0, 0, 1, 1, null)
                .getId(),
            "a rejected explicit id must not advance the automatic id");
        assertEquals(
            2,
            surface.addBox(0, 0, 1, 1, null)
                .getId());
    }

    @Test
    void explicitIdsShareTheAutomaticIdNamespace() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        BoxObject explicit = surface.addBoxWithId(10, 0, 0, 1, 1, null);
        BoxObject automatic = surface.addBox(0, 0, 1, 1, null);

        assertEquals(10, explicit.getId());
        assertEquals(11, automatic.getId(), "the next automatic id continues after the explicit id");
        assertEquals(Arrays.asList(10, 11), surface.getAllIds());

        BoxObject lower = surface.addBoxWithId(2, 0, 0, 1, 1, null);
        assertEquals(2, lower.getId());
        assertEquals(
            12,
            surface.addBox(0, 0, 1, 1, null)
                .getId(),
            "a lower free explicit id must not rewind the automatic id");
        assertEquals(Arrays.asList(10, 11, 2, 12), surface.getAllIds());
    }

    @Test
    void idCapacityIsEnforced() throws Exception {
        Config.glassesMaxId = 5;
        GlassesSurface surface = new GlassesSurface(1L);
        surface.addBoxWithId(5, 0, 0, 1, 1, null);

        assertThrows(LuaException.class, () -> surface.addBox(0, 0, 1, 1, null));
        assertThrows(LuaException.class, () -> surface.addBoxWithId(6, 0, 0, 1, 1, null));

        GlassesSurface objects = new GlassesSurface(2L);
        Config.glassesMaxId = maxId;
        Config.glassesMaxObjects = 1;
        objects.addBoxWithId(3, 0, 0, 1, 1, null);
        assertThrows(LuaException.class, () -> objects.addBoxWithId(4, 0, 0, 1, 1, null));
        assertThrows(LuaException.class, () -> objects.addBox(0, 0, 1, 1, null));
    }

    @Test
    void clearElementRemovesGroupsAndDescendants() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        GroupObject group = surface.addGroupWithId(3, 0, 0);
        GroupObject nested = group.addGroup(0, 0);
        BoxObject child = nested.addBox(0, 0, 1, 1, null);

        assertTrue(surface.clearElement(3));
        assertNull(surface.getById(3));
        assertNull(surface.getById(nested.getId()));
        assertNull(surface.getById(child.getId()));
        assertFalse(surface.clearElement(3));
        assertTrue(
            surface.getAllIds()
                .isEmpty());
    }

    @Test
    void clearElementRemovesASingleLeaf() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        BoxObject box = surface.addBoxWithId(7, 0, 0, 1, 1, null);
        assertTrue(surface.clearElement(7));
        assertNull(surface.getById(7));
        assertFalse(surface.clearElement(7));
        assertTrue(
            surface.getAllIds()
                .isEmpty());
        assertEquals(GlassesObjectEntry.BOX, box.getType());
    }

    @Test
    void everyWithIdConstructorUpsertsInPlace() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);

        TextObject text = surface.addTextWithId(1, 1, 2, "one", 0xFFFFFF);
        assertSame(text, surface.addTextWithId(1, 3, 4, "two", 0x00FF00));
        assertEquals("two", text.getText());
        assertEquals(3.0F, text.getX(), 0.0001F);

        BoxObject box = surface.addBoxWithId(2, 1, 2, 3, 4, 0xFFFFFF);
        assertSame(box, surface.addBoxWithId(2, 5, 6, 7, 8, 0x0000FF));
        assertEquals(5.0F, box.getX(), 0.0001F);
        assertEquals(8.0F, box.getHeight(), 0.0001F);

        LineObject line = surface.addLineWithId(3, 0, 0, 1, 1, 0xFFFFFF);
        assertSame(line, surface.addLineWithId(3, 2, 2, 3, 3, 0xFF0000));
        assertEquals(2.0F, line.getX(), 0.0001F);
        assertEquals(3.0F, line.getX2(), 0.0001F);

        ItemIconObject icon = surface.addItemIconWithId(4, 0, 0, "minecraft:stone", null, null);
        assertSame(icon, surface.addItemIconWithId(4, 1, 1, "minecraft:dirt", 2, 0xFFFFFF));
        assertEquals("minecraft:dirt", icon.getItemId());
        assertEquals(2, icon.getDamage());

        GradientBoxObject gradient = surface.addGradientBoxWithId(5, 0, 0, 4, 4, 1, 2, 0.5, 1);
        assertSame(gradient, surface.addGradientBoxWithId(5, 1, 1, 5, 5, 3, 4, 0.25, 2));
        assertEquals(3, gradient.getColor());
        assertEquals(4, gradient.getColor2());
        assertEquals(0.25F, gradient.getOpacity2(), 0.0001F);
        assertEquals(2, gradient.getGradient());

        ShapeObject triangle = surface.addTriangleWithId(6, 0, 0, 4, 0, 0, 4, 0xFFFFFF);
        assertSame(triangle, surface.addTriangleWithId(6, 1, 1, 5, 1, 1, 5, 0xFF0000));
        assertEquals(1.0F, triangle.getPoints()[0], 0.0001F);
        assertEquals(0xFF0000, triangle.getColor());

        ShapeObject gradientTriangle = surface.addGradientTriangleWithId(7, 0, 0, 4, 0, 0, 4, 1, 2, 0.5);
        assertSame(gradientTriangle, surface.addGradientTriangleWithId(7, 1, 1, 5, 1, 1, 5, 3, 4, 0.25));
        assertEquals(3, gradientTriangle.getColor());

        ShapeObject quad = surface.addQuadWithId(8, 0, 0, 4, 0, 4, 4, 0, 4, 0xFFFFFF);
        assertSame(quad, surface.addQuadWithId(8, 1, 1, 5, 1, 5, 5, 1, 5, 0xFF0000));
        assertEquals(1.0F, quad.getPoints()[0], 0.0001F);

        ShapeObject gradientQuad = surface.addGradientQuadWithId(9, 0, 0, 4, 0, 4, 4, 0, 4, 1, 2, 0.5);
        assertSame(gradientQuad, surface.addGradientQuadWithId(9, 1, 1, 5, 1, 5, 5, 1, 5, 3, 4, 0.25));
        assertEquals(4, gradientQuad.getColor2());

        ShapeObject polygon = surface.addPolygonWithId(10, points(3), 0xFFFFFF);
        assertSame(polygon, surface.addPolygonWithId(10, points(4), 0xFF0000));
        assertEquals(8, polygon.getPoints().length);

        ShapeObject gradientPolygon = surface.addGradientPolygonWithId(11, points(3), 1, 2, 0.5);
        assertSame(gradientPolygon, surface.addGradientPolygonWithId(11, points(4), 3, 4, 0.25));
        assertEquals(3, gradientPolygon.getColor());

        ShapeObject strip = surface.addLineStripWithId(12, points(3), 0xFFFFFF);
        assertSame(strip, surface.addLineStripWithId(12, points(4), 0xFF0000));
        assertEquals(8, strip.getPoints().length);

        ShapeObject gradientStrip = surface.addGradientLineStripWithId(13, points(3), 1, 2, 0.5);
        assertSame(gradientStrip, surface.addGradientLineStripWithId(13, points(4), 3, 4, 0.25));
        assertEquals(3, gradientStrip.getColor());

        FluidIconObject fluid = surface.addFluidIconWithId(14, 0, 0, 4, 4, "water", 0xFFFFFF);
        assertSame(fluid, surface.addFluidIconWithId(14, 1, 1, 5, 5, "lava", 0xFF0000));
        assertEquals("lava", fluid.getFluidId());
        assertEquals(5.0F, fluid.getWidth(), 0.0001F);

        TextureObject texture = surface.addTextureWithId(15, 0, 0, 8, 8, "fuzziperipherals:textures/gui/test.png");
        assertSame(texture, surface.addTextureWithId(15, 1, 1, 4, 4, "minecraft:textures/gui/widgets.png"));
        assertEquals("minecraft:textures/gui/widgets.png", texture.getTextureId());

        GroupObject frame = surface.addFrameWithId(16, 0, 0, 10, 10);
        assertTrue(frame.isClip());
        assertSame(frame, surface.addFrameWithId(16, 2, 2, 20, 20));
        assertEquals(20.0F, frame.getWidth(), 0.0001F);
        assertSame(frame, surface.addGroupWithId(16, 3, 3));
        assertFalse(frame.isClip());
        assertEquals(0.0F, frame.getWidth(), 0.0F);

        assertEquals(
            16,
            surface.getAllIds()
                .size());
    }

    @Test
    void rejectedUpdatesLeaveTheSurfaceUnchanged() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        BoxObject box = surface.addBoxWithId(2, 1, 2, 3, 4, 0xFFFFFF);
        GroupObject group = surface.addGroupWithId(3, 0, 0);
        group.setRotation(45);

        assertThrows(LuaException.class, () -> surface.addTextureWithId(2, 0, 0, 0, 0, "not-a-texture"));
        assertThrows(LuaException.class, () -> surface.addFrameWithId(3, 0, 0, 10, 10));
        assertThrows(LuaException.class, () -> surface.addBoxWithId(2, 0, 0, -1, 4, null));

        assertEquals(
            GlassesObjectEntry.BOX,
            surface.getById(2)
                .getType());
        assertEquals(3.0F, box.getWidth(), 0.0001F);
        assertFalse(group.isClip());
        assertEquals(45.0F, group.getRotation(), 0.0001F);
        assertEquals(Arrays.asList(2, 3), surface.getAllIds());
    }

    private static Map<Object, Object> points(int count) {
        Map<Object, Object> table = new LinkedHashMap<>();
        for (int i = 1; i <= count; i++) {
            Map<Object, Object> point = new LinkedHashMap<>();
            point.put("x", i);
            point.put("y", i + 1);
            table.put(i, point);
        }
        return table;
    }
}
