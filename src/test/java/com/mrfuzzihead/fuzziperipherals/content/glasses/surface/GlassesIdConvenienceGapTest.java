package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;

import dan200.computercraft.api.lua.LuaException;

/** W4a.3 coverage gaps: upsert identity for every family, parent retention, sibling-safe clears and id monotonicity. */
class GlassesIdConvenienceGapTest {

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
    void surfaceUpsertOfAGroupChildKeepsItsParentAndSiblingOrder() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        GroupObject group = surface.addGroupWithId(1, 10, 10);
        BoxObject first = group.addBox(1, 2, 3, 4, 0xFFFFFF);
        TextObject second = group.addText(5, 6, "child", 0xFFFFFF);

        BoxObject updated = surface.addBoxWithId(first.getId(), 7, 8, 9, 10, 0xFF0000);

        assertSame(first, updated);
        assertEquals(group.getId(), updated.getParentId(), "a surface upsert never reparents an object");
        assertEquals(Arrays.asList(first.getId(), second.getId()), ids(group.getChildren()));
        assertEquals(
            2,
            group.getChildren()
                .size());
        assertEquals(7.0F, updated.getX(), 0.0001F);
        assertEquals(10.0F, updated.getHeight(), 0.0001F);
        assertEquals(0xFF0000, updated.getColor());
        assertEquals(Arrays.asList(1, first.getId(), second.getId()), surface.getAllIds());
    }

    @Test
    void everyWithIdConstructorPreservesIdentityAndUserdata() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        List<GlassesObject> objects = new ArrayList<>();
        List<ThrowingRunnable> updates = new ArrayList<>();

        TextObject text = surface.addTextWithId(1, 0, 0, "one", 0xFFFFFF);
        objects.add(text);
        updates.add(() -> surface.addTextWithId(1, 1, 1, "two", 0x00FF00));
        objects.add(surface.addBoxWithId(2, 0, 0, 4, 4, 0xFFFFFF));
        updates.add(() -> surface.addBoxWithId(2, 1, 1, 5, 5, 0x0000FF));
        objects.add(surface.addLineWithId(3, 0, 0, 1, 1, 0xFFFFFF));
        updates.add(() -> surface.addLineWithId(3, 2, 2, 3, 3, 0xFF0000));
        objects.add(surface.addItemIconWithId(4, 0, 0, "minecraft:stone", null, null));
        updates.add(() -> surface.addItemIconWithId(4, 1, 1, "minecraft:dirt", 2, 0xFFFFFF));
        objects.add(surface.addGradientBoxWithId(5, 0, 0, 4, 4, 1, 2, 0.5, 1));
        updates.add(() -> surface.addGradientBoxWithId(5, 1, 1, 5, 5, 3, 4, 0.25, 2));
        objects.add(surface.addTriangleWithId(6, 0, 0, 4, 0, 0, 4, 0xFFFFFF));
        updates.add(() -> surface.addTriangleWithId(6, 1, 1, 5, 1, 1, 5, 0xFF0000));
        objects.add(surface.addGradientTriangleWithId(7, 0, 0, 4, 0, 0, 4, 1, 2, 0.5));
        updates.add(() -> surface.addGradientTriangleWithId(7, 1, 1, 5, 1, 1, 5, 3, 4, 0.25));
        objects.add(surface.addQuadWithId(8, 0, 0, 4, 0, 4, 4, 0, 4, 0xFFFFFF));
        updates.add(() -> surface.addQuadWithId(8, 1, 1, 5, 1, 5, 5, 1, 5, 0xFF0000));
        objects.add(surface.addGradientQuadWithId(9, 0, 0, 4, 0, 4, 4, 0, 4, 1, 2, 0.5));
        updates.add(() -> surface.addGradientQuadWithId(9, 1, 1, 5, 1, 5, 5, 1, 5, 3, 4, 0.25));
        objects.add(surface.addPolygonWithId(10, points(3), 0xFFFFFF));
        updates.add(() -> surface.addPolygonWithId(10, points(4), 0xFF0000));
        objects.add(surface.addGradientPolygonWithId(11, points(3), 1, 2, 0.5));
        updates.add(() -> surface.addGradientPolygonWithId(11, points(4), 3, 4, 0.25));
        objects.add(surface.addLineStripWithId(12, points(3), 0xFFFFFF));
        updates.add(() -> surface.addLineStripWithId(12, points(4), 0xFF0000));
        objects.add(surface.addGradientLineStripWithId(13, points(3), 1, 2, 0.5));
        updates.add(() -> surface.addGradientLineStripWithId(13, points(4), 3, 4, 0.25));
        objects.add(surface.addFluidIconWithId(14, 0, 0, 4, 4, "water", 0xFFFFFF));
        updates.add(() -> surface.addFluidIconWithId(14, 1, 1, 5, 5, "lava", 0xFF0000));
        objects.add(surface.addTextureWithId(15, 0, 0, 8, 8, "fuzziperipherals:textures/gui/test.png"));
        updates.add(() -> surface.addTextureWithId(15, 1, 1, 4, 4, "minecraft:textures/gui/widgets.png"));
        objects.add(surface.addFrameWithId(16, 0, 0, 10, 10));
        updates.add(() -> surface.addFrameWithId(16, 2, 2, 20, 20));
        objects.add(surface.addGroupWithId(17, 0, 0));
        updates.add(() -> surface.addGroupWithId(17, 3, 3));

        for (int i = 0; i < objects.size(); i++) {
            objects.get(i)
                .setUserdata("mark-" + i);
        }
        for (int i = 0; i < objects.size(); i++) {
            GlassesObject before = objects.get(i);
            int id = before.getId();
            updates.get(i)
                .run();
            assertSame(before, surface.getById(id), "upsert must reuse the instance for id " + id);
            assertEquals("mark-" + i, before.getUserdata(), "upsert must preserve userdata for id " + id);
        }
        assertEquals(
            17,
            surface.getAllIds()
                .size());
    }

    @Test
    void typeMismatchWithinShapeFamiliesIsRejectedWithoutMutation() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        ShapeObject triangle = surface.addTriangleWithId(2, 0, 0, 4, 0, 0, 4, 0xFFFFFF);
        float[] points = triangle.getPoints()
            .clone();

        assertThrows(
            LuaException.class,
            () -> surface.addQuadWithId(2, 0, 0, 4, 0, 4, 4, 0, 4, 0xFFFFFF),
            "a solid quad is a different object type than a solid triangle");
        assertThrows(
            LuaException.class,
            () -> surface.addGradientTriangleWithId(2, 0, 0, 4, 0, 0, 4, 1, 2, 0.5),
            "a gradient triangle is a different object type than a solid triangle");
        assertThrows(
            LuaException.class,
            () -> surface.addPolygonWithId(2, points(3), 0xFFFFFF),
            "a polygon is a different object type than a triangle");

        assertSame(triangle, surface.getById(2));
        assertEquals(GlassesObjectEntry.TRIANGLE, triangle.getType());
        assertArrayEquals(points, triangle.getPoints(), 0.0F);
        assertEquals(
            1,
            surface.getAllIds()
                .size());
    }

    @Test
    void typeMismatchOnAGroupWithChildrenKeepsTheSubtreeAndUserdata() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        GroupObject group = surface.addGroupWithId(1, 2, 3);
        group.setUserdata("group-data");
        BoxObject child = group.addBox(1, 1, 2, 2, 0xFFFFFF);

        assertThrows(LuaException.class, () -> surface.addBoxWithId(1, 0, 0, 1, 1, null));

        assertSame(group, surface.getById(1));
        assertEquals("group-data", group.getUserdata());
        assertEquals(
            1,
            group.getChildren()
                .size());
        assertSame(child, surface.getById(child.getId()));
        assertEquals(1, child.getParentId());
        assertEquals(Arrays.asList(1, child.getId()), surface.getAllIds());
    }

    @Test
    void invalidIdsAreRejectedByGroupTextureAndShapeUpserts() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);

        assertThrows(LuaException.class, () -> surface.addGroupWithId(0, 0, 0));
        assertThrows(
            LuaException.class,
            () -> surface.addTextureWithId(-1, 0, 0, 8, 8, "fuzziperipherals:textures/gui/test.png"));
        assertThrows(LuaException.class, () -> surface.addPolygonWithId(Config.glassesMaxId + 1, points(3), 0xFFFFFF));
        assertTrue(
            surface.getAllIds()
                .isEmpty());
        assertFalse(surface.isDirty());

        assertEquals(
            1,
            surface.addBox(0, 0, 1, 1, null)
                .getId(),
            "rejected explicit ids must not consume the automatic sequence");
    }

    @Test
    void automaticIdsStayMonotonicAcrossClearAndExplicitIds() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        assertEquals(
            1,
            surface.addBox(0, 0, 1, 1, null)
                .getId());
        assertTrue(surface.clearElement(1));
        assertEquals(
            2,
            surface.addBox(0, 0, 1, 1, null)
                .getId(),
            "clearing does not rewind the automatic id");

        surface.addBoxWithId(5, 0, 0, 1, 1, null);
        assertEquals(
            6,
            surface.addBox(0, 0, 1, 1, null)
                .getId());

        surface.clear();
        assertEquals(
            7,
            surface.addBox(0, 0, 1, 1, null)
                .getId(),
            "clear() keeps the id sequence monotonic");
    }

    @Test
    void clearElementLeavesSiblingsAndTheirSubtreesIntact() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        BoxObject root = surface.addBoxWithId(1, 0, 0, 1, 1, 0xFFFFFF);
        GroupObject first = surface.addGroupWithId(2, 0, 0);
        BoxObject firstChild = first.addBox(0, 0, 1, 1, 0xFFFFFF);
        GroupObject second = surface.addGroupWithId(10, 0, 0);
        GroupObject nested = second.addGroup(0, 0);
        BoxObject leaf = nested.addBox(0, 0, 1, 1, 0xFFFFFF);

        assertTrue(surface.clearElement(2));
        assertNull(surface.getById(2));
        assertNull(surface.getById(firstChild.getId()));
        assertSame(root, surface.getById(1));
        assertSame(second, surface.getById(10));
        assertSame(nested, surface.getById(nested.getId()));
        assertSame(leaf, surface.getById(leaf.getId()));
        assertEquals(Arrays.asList(1, 10, nested.getId(), leaf.getId()), surface.getAllIds());

        assertTrue(surface.clearElement(nested.getId()));
        assertSame(second, surface.getById(10));
        assertNull(surface.getById(nested.getId()));
        assertNull(surface.getById(leaf.getId()));
        assertEquals(
            0,
            second.getChildren()
                .size());
        assertSame(root, surface.getById(1));
    }

    @Test
    void clearElementWithUnknownOrNonPositiveIdsIsANoOp() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        BoxObject box = surface.addBoxWithId(1, 0, 0, 1, 1, null);
        surface.markClean();

        assertFalse(surface.clearElement(2));
        assertFalse(surface.clearElement(0));
        assertFalse(surface.clearElement(-5));
        assertFalse(surface.isDirty(), "a miss must not schedule a snapshot");
        assertSame(box, surface.getById(1));

        assertTrue(surface.clearElement(1));
        assertTrue(surface.isDirty());
        assertNull(surface.getById(1));
    }

    private static List<Integer> ids(List<GlassesObject> objects) {
        List<Integer> ids = new ArrayList<>(objects.size());
        for (GlassesObject object : objects) {
            ids.add(object.getId());
        }
        return ids;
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

    private interface ThrowingRunnable {

        void run() throws Exception;
    }
}
