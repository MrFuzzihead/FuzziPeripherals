package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;

import dan200.computercraft.api.lua.LuaException;

/**
 * Group-scoped {@code add*} families: per-type caps, validation failures and parent wiring. Complements
 * {@link GlassesHierarchyTest#groupScopedAddsSetAFixedParent()}, which only checks parent ids.
 */
class GlassesGroupFamilyTest {

    private int maxLines;
    private int maxItemIcons;
    private int maxFluidIcons;
    private int maxTextureObjects;
    private int maxChildrenPerGroup;
    private int maxPolygonPoints;

    @BeforeEach
    void captureConfig() {
        maxLines = Config.glassesMaxLines;
        maxItemIcons = Config.glassesMaxItemIcons;
        maxFluidIcons = Config.glassesMaxFluidIcons;
        maxTextureObjects = Config.glassesMaxTextureObjects;
        maxChildrenPerGroup = Config.glassesMaxChildrenPerGroup;
        maxPolygonPoints = Config.glassesMaxPolygonPoints;
    }

    @AfterEach
    void restoreConfig() {
        Config.glassesMaxLines = maxLines;
        Config.glassesMaxItemIcons = maxItemIcons;
        Config.glassesMaxFluidIcons = maxFluidIcons;
        Config.glassesMaxTextureObjects = maxTextureObjects;
        Config.glassesMaxChildrenPerGroup = maxChildrenPerGroup;
        Config.glassesMaxPolygonPoints = maxPolygonPoints;
    }

    @Test
    void groupLineCapCountsSegmentsAndRejectsTheNextLine() throws Exception {
        Config.glassesMaxLines = 4;
        GlassesSurface surface = new GlassesSurface(1L);
        GroupObject group = surface.addGroup(0, 0);
        group.addLine(0, 0, 1, 1, null); // 1 segment
        group.addLineStrip(points(0, 0, 1, 1, 2, 2), null); // 3 segments, total 4
        assertEquals(
            2,
            group.getChildren()
                .size());
        assertThrows(LuaException.class, () -> group.addLine(0, 0, 1, 1, null));
        assertThrows(LuaException.class, () -> group.addLineStrip(points(0, 0, 1, 1), null));

        // A root-level line competes for the same surface-wide budget.
        assertThrows(LuaException.class, () -> surface.addLine(0, 0, 1, 1, null));
    }

    @Test
    void groupItemAndFluidIconCapsApplyToChildren() throws Exception {
        Config.glassesMaxItemIcons = 1;
        Config.glassesMaxFluidIcons = 1;
        GlassesSurface surface = new GlassesSurface(1L);
        GroupObject group = surface.addGroup(0, 0);
        group.addItemIcon(0, 0, "minecraft:stone", null, null);
        group.addFluidIcon(0, 0, 4, 4, "water", null);
        assertThrows(LuaException.class, () -> group.addItemIcon(0, 0, "minecraft:dirt", null, null));
        assertThrows(LuaException.class, () -> group.addFluidIcon(0, 0, 4, 4, "lava", null));
        assertEquals(
            2,
            group.getChildren()
                .size());
    }

    @Test
    void groupTextureCapAndTextureValidationApplyToChildren() throws Exception {
        Config.glassesMaxTextureObjects = 1;
        GlassesSurface surface = new GlassesSurface(1L);
        GroupObject group = surface.addGroup(0, 0);
        group.addTexture(0, 0, 8, 8, "fuzziperipherals:textures/gui/a.png");
        assertThrows(LuaException.class, () -> group.addTexture(0, 0, 8, 8, "fuzziperipherals:textures/gui/b.png"));
        assertThrows(LuaException.class, () -> group.addTexture(0, 0, 8, 8, "http://example.com/a.png"));
        assertThrows(LuaException.class, () -> group.addTexture(0, 0, -1, 8, "fuzziperipherals:textures/gui/a.png"));
        assertThrows(LuaException.class, () -> group.addTexture(0, 0, 0, 0, "not a texture"));
        assertEquals(
            1,
            group.getChildren()
                .size());
    }

    @Test
    void groupShapePointCapAndValidationApplyToChildren() throws Exception {
        Config.glassesMaxPolygonPoints = 2;
        GlassesSurface surface = new GlassesSurface(1L);
        GroupObject group = surface.addGroup(0, 0);
        group.addPolygon(points(0, 0, 1, 1), null);
        assertThrows(LuaException.class, () -> group.addPolygon(points(0, 0, 1, 1, 2, 2), null));
        assertThrows(LuaException.class, () -> group.addTriangle(Double.NaN, 0, 1, 1, 2, 2, null));
        assertThrows(LuaException.class, () -> group.addLineStrip(points(0, 0, 1, 1, 2, 2), null));
        assertEquals(
            1,
            group.getChildren()
                .size());
    }

    @Test
    void childCapIsSharedAcrossEveryDrawableFamily() throws Exception {
        Config.glassesMaxChildrenPerGroup = 3;
        GlassesSurface surface = new GlassesSurface(1L);
        GroupObject group = surface.addGroup(0, 0);
        group.addText(0, 0, "one", null);
        group.addTriangle(0, 0, 1, 0, 0, 1, null);
        group.addTexture(0, 0, 1, 1, "fuzziperipherals:textures/gui/a.png");
        assertThrows(LuaException.class, () -> group.addFluidIcon(0, 0, 1, 1, "water", null));
        assertThrows(LuaException.class, () -> group.addLine(0, 0, 1, 1, null));
        assertThrows(LuaException.class, () -> group.addGroup(0, 0));
        assertEquals(
            3,
            group.getChildren()
                .size());
    }

    @Test
    void rejectedGroupScopedAddsLeaveChildrenAndLaterCapacityUntouched() throws Exception {
        Config.glassesMaxChildrenPerGroup = 2;
        GlassesSurface surface = new GlassesSurface(1L);
        GroupObject group = surface.addGroup(0, 0);
        group.addBox(0, 0, 1, 1, null);
        for (int attempt = 0; attempt < 3; attempt++) {
            assertThrows(LuaException.class, () -> group.addTexture(0, 0, 0, 0, "bad id"));
            assertThrows(LuaException.class, () -> group.addBox(0, 0, -1, 0, null));
        }
        assertEquals(
            1,
            group.getChildren()
                .size());

        group.addBox(0, 0, 1, 1, null);
        assertEquals(
            Arrays.asList(2, 3),
            group.getChildren()
                .stream()
                .map(GlassesObject::getId)
                .collect(Collectors.toList()));
    }

    @Test
    void groupScopedAddsNeverWriteIntoAnotherGroupOrTheRoot() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        GroupObject first = surface.addGroup(0, 0);
        GroupObject second = surface.addGroup(0, 0);
        GroupObject nested = first.addGroup(0, 0);
        BoxObject nestedBox = nested.addBox(0, 0, 1, 1, null);
        BoxObject secondBox = second.addBox(0, 0, 1, 1, null);
        List<Integer> firstBefore = ids(first.getChildren());

        assertEquals(Arrays.asList(nested.getId()), firstBefore);
        assertEquals(Arrays.asList(nestedBox.getId()), ids(nested.getChildren()));
        assertEquals(Arrays.asList(secondBox.getId()), ids(second.getChildren()));
        assertEquals(second.getId(), secondBox.getParentId());
        assertEquals(nested.getId(), nestedBox.getParentId());
    }

    private static List<Integer> ids(List<GlassesObject> objects) {
        return objects.stream()
            .map(GlassesObject::getId)
            .collect(Collectors.toList());
    }

    private static java.util.Map<Object, Object> points(int... coordinates) {
        java.util.Map<Object, Object> table = new java.util.LinkedHashMap<>();
        int index = 1;
        for (int i = 0; i + 1 < coordinates.length; i += 2) {
            java.util.Map<Object, Object> point = new java.util.LinkedHashMap<>();
            point.put("x", coordinates[i]);
            point.put("y", coordinates[i + 1]);
            table.put(index++, point);
        }
        return table;
    }
}
