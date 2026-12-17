package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;

import dan200.computercraft.api.lua.LuaException;

/**
 * W4a hierarchy ordering and lifecycle gaps that {@link GlassesHierarchyTest} does not already pin: multi-level DFS,
 * fixed parents, capacity reuse and the exact cap boundaries.
 */
class GlassesHierarchyOrderingTest {

    private int maxObjects;
    private int maxGroups;
    private int maxGroupDepth;
    private int maxChildrenPerGroup;

    @BeforeEach
    void captureConfig() {
        maxObjects = Config.glassesMaxObjects;
        maxGroups = Config.glassesMaxGroups;
        maxGroupDepth = Config.glassesMaxGroupDepth;
        maxChildrenPerGroup = Config.glassesMaxChildrenPerGroup;
    }

    @AfterEach
    void restoreConfig() {
        Config.glassesMaxObjects = maxObjects;
        Config.glassesMaxGroups = maxGroups;
        Config.glassesMaxGroupDepth = maxGroupDepth;
        Config.glassesMaxChildrenPerGroup = maxChildrenPerGroup;
    }

    @Test
    void dfsOrderIsPreOrderAndInterleavesASiblingRootAfterTheWholeSubtree() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        BoxObject firstRoot = surface.addBox(0, 0, 1, 1, null); // id 1, z 0
        GroupObject group = surface.addGroup(0, 0); // id 2, z 0
        BoxObject laterChild = group.addBox(0, 0, 1, 1, null); // id 3, z 5
        GroupObject frame = group.addFrame(0, 0, 10, 10); // id 4, z 1
        BoxObject frameChild = frame.addBox(0, 0, 1, 1, null); // id 5, z 0
        BoxObject earlyChild = group.addBox(0, 0, 1, 1, null); // id 6, z -1
        BoxObject secondRoot = surface.addBox(0, 0, 1, 1, null); // id 7, z 0
        laterChild.setZ(5);
        frame.setZ(1);
        earlyChild.setZ(-1);

        assertEquals(
            Arrays.asList(
                firstRoot.getId(),
                group.getId(),
                earlyChild.getId(),
                frame.getId(),
                frameChild.getId(),
                laterChild.getId(),
                secondRoot.getId()),
            ids(surface.orderedObjects()));
    }

    @Test
    void equalZSortsByAscendingIdRatherThanInsertionOrExplicitIdOrder() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        BoxObject highExplicitId = surface.addBoxWithId(90, 0, 0, 1, 1, null);
        BoxObject lowExplicitId = surface.addBoxWithId(3, 0, 0, 1, 1, null);
        GroupObject group = surface.addGroupWithId(50, 0, 0);
        GroupObject frame = surface.addFrameWithId(20, 0, 0, 1, 1);
        BoxObject firstChild = group.addBox(0, 0, 1, 1, null);
        BoxObject secondChild = group.addBox(0, 0, 1, 1, null);
        firstChild.setZ(-2);
        secondChild.setZ(-2);

        // Roots: ids 3, 20, 50, 90 all at z 0. Children follow the explicit 90 id, but tie-break on id.
        assertEquals(
            Arrays.asList(
                lowExplicitId.getId(),
                frame.getId(),
                group.getId(),
                firstChild.getId(),
                secondChild.getId(),
                highExplicitId.getId()),
            ids(surface.orderedObjects()));
    }

    @Test
    void visibilityInheritanceCoversThreeLevelsAndGroupVisibility() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        GroupObject outer = surface.addGroup(0, 0);
        GroupObject middle = outer.addGroup(0, 0);
        GroupObject inner = middle.addFrame(0, 0, 20, 20);
        BoxObject leaf = inner.addBox(0, 0, 10, 10, null);

        assertTrue(surface.isEffectivelyVisible(outer));
        assertTrue(surface.isEffectivelyVisible(middle));
        assertTrue(surface.isEffectivelyVisible(inner));
        assertTrue(surface.isEffectivelyVisible(leaf));

        middle.setVisible(false);
        assertFalse(surface.isEffectivelyVisible(middle));
        assertFalse(surface.isEffectivelyVisible(inner));
        assertFalse(surface.isEffectivelyVisible(leaf));
        assertTrue(surface.isEffectivelyVisible(outer));

        middle.setVisible(true);
        leaf.setVisible(false);
        assertTrue(surface.isEffectivelyVisible(inner));
        assertFalse(surface.isEffectivelyVisible(leaf));
    }

    @Test
    void effectiveOpacityMultipliesEveryAncestorAndTreatsZeroAsTransparent() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        GroupObject outer = surface.addGroup(0, 0);
        GroupObject middle = outer.addGroup(0, 0);
        GroupObject inner = middle.addGroup(0, 0);
        BoxObject leaf = inner.addBox(0, 0, 10, 10, null);
        outer.setOpacity(0.5);
        middle.setOpacity(0.5);
        inner.setOpacity(0.25);
        leaf.setOpacity(0.5);

        assertEquals(0.5F, surface.effectiveOpacity(outer), 0.0001F);
        assertEquals(0.25F, surface.effectiveOpacity(middle), 0.0001F);
        assertEquals(0.0625F, surface.effectiveOpacity(inner), 0.0001F);
        assertEquals(0.03125F, surface.effectiveOpacity(leaf), 0.0001F);

        outer.setOpacity(0.0);
        assertEquals(0.0F, surface.effectiveOpacity(leaf), 0.0001F);
        assertEquals(0, (GlassesPaint.argb(0xFFFFFF, surface.effectiveOpacity(leaf)) >>> 24) & 0xFF);
    }

    @Test
    void removingAMiddleGroupCascadesOnlyThroughItsSubtree() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        GroupObject root = surface.addGroup(0, 0);
        GroupObject middle = root.addGroup(0, 0);
        GroupObject deep = middle.addFrame(0, 0, 10, 10);
        BoxObject deepChild = deep.addBox(0, 0, 1, 1, null);
        BoxObject sibling = root.addBox(0, 0, 1, 1, null);
        GroupObject otherRoot = surface.addGroup(0, 0);
        BoxObject otherChild = otherRoot.addBox(0, 0, 1, 1, null);

        assertTrue(surface.remove(middle.getId()));
        assertNotNull(surface.getById(root.getId()));
        assertNull(surface.getById(middle.getId()));
        assertNull(surface.getById(deep.getId()));
        assertNull(surface.getById(deepChild.getId()));
        assertNotNull(surface.getById(sibling.getId()));
        assertNotNull(surface.getById(otherChild.getId()));

        // Removing a leaf must never touch its ancestors.
        assertTrue(surface.remove(sibling.getId()));
        assertNotNull(surface.getById(root.getId()));
        assertFalse(surface.remove(sibling.getId()));
    }

    @Test
    void groupClearRemovesOnlyItsOwnSubtreesAndIsIdempotent() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        GroupObject group = surface.addGroup(0, 0);
        BoxObject first = group.addBox(0, 0, 1, 1, null);
        GroupObject nested = group.addGroup(0, 0);
        BoxObject nestedChild = nested.addBox(0, 0, 1, 1, null);
        BoxObject outside = surface.addBox(0, 0, 1, 1, null);

        group.clear();
        group.clear();
        assertNotNull(surface.getById(group.getId()));
        assertNull(surface.getById(first.getId()));
        assertNull(surface.getById(nested.getId()));
        assertNull(surface.getById(nestedChild.getId()));
        assertNotNull(surface.getById(outside.getId()));
        assertTrue(
            group.getChildren()
                .isEmpty());

        // Cleared capacity is reusable and new children are still parented to the same group.
        BoxObject replacement = group.addBox(0, 0, 1, 1, null);
        assertEquals(group.getId(), replacement.getParentId());
        assertEquals(Arrays.asList(replacement.getId()), ids(group.getChildren()));
    }

    @Test
    void parentIsFixedAcrossSettersUpsertsAndClear() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        GroupObject group = surface.addGroup(0, 0);
        BoxObject child = group.addBox(1, 2, 3, 4, null);
        GroupObject nested = group.addGroup(0, 0);

        child.setZ(9);
        child.setPosition(5, 6);
        child.setAnchor(1, 1);
        child.setRotation(30);
        child.setOpacity(0.5);
        group.setPosition(7, 8);
        group.setRotation(15);
        surface.addBoxWithId(child.getId(), 20, 20, 5, 5, null);

        assertEquals(group.getId(), child.getParentId());
        assertEquals(20.0F, child.toEntry().x, 0.0001F, "in-place upsert keeps the child in its group");
        assertEquals(group.getId(), nested.getParentId());

        group.clear();
        assertEquals(0, group.getParentId(), "clearing does not re-root the group");
    }

    @Test
    void groupCapCountsPlainGroupsAndFramesTogether() throws Exception {
        Config.glassesMaxGroups = 2;
        GlassesSurface surface = new GlassesSurface(1L);
        GroupObject plain = surface.addGroup(0, 0);
        GroupObject frame = surface.addFrame(0, 0, 1, 1);
        assertThrows(LuaException.class, () -> surface.addGroup(0, 0));
        assertThrows(LuaException.class, () -> surface.addFrame(0, 0, 1, 1));
        assertThrows(LuaException.class, () -> plain.addGroup(0, 0));
        assertThrows(LuaException.class, () -> plain.addFrame(0, 0, 1, 1));
        assertEquals(
            2,
            surface.getObjects()
                .size());
        assertEquals(
            2,
            surface.getObjects()
                .stream()
                .filter(object -> object instanceof GroupObject)
                .count());
        assertEquals(1, plain.getId());
        assertEquals(2, frame.getId());
    }

    @Test
    void groupDepthAllowsExactlyTheConfiguredLevels() throws Exception {
        Config.glassesMaxGroupDepth = 3;
        GlassesSurface surface = new GlassesSurface(1L);
        GroupObject first = surface.addGroup(0, 0);
        GroupObject second = first.addGroup(0, 0);
        GroupObject third = second.addFrame(0, 0, 10, 10);
        assertThrows(LuaException.class, () -> third.addGroup(0, 0));
        assertThrows(LuaException.class, () -> third.addFrame(0, 0, 10, 10));

        // Depth capacity is reclaimed when a middle level is deleted.
        assertTrue(surface.remove(second.getId()));
        GroupObject replacement = first.addGroup(0, 0);
        GroupObject replacementChild = replacement.addGroup(0, 0);
        assertEquals(first.getId(), replacement.getParentId());
        assertEquals(replacement.getId(), replacementChild.getParentId());
    }

    @Test
    void childCapAllowsExactlyTheConfiguredChildrenAndReclaimsCapacity() throws Exception {
        Config.glassesMaxChildrenPerGroup = 2;
        GlassesSurface surface = new GlassesSurface(1L);
        GroupObject group = surface.addGroup(0, 0);
        BoxObject first = group.addBox(0, 0, 1, 1, null);
        group.addText(0, 0, "second", null);
        assertThrows(LuaException.class, () -> group.addBox(0, 0, 1, 1, null));
        assertThrows(LuaException.class, () -> group.addText(0, 0, "third", null));
        assertThrows(LuaException.class, () -> group.addFrame(0, 0, 1, 1));

        assertTrue(surface.remove(first.getId()));
        BoxObject replacement = group.addBox(0, 0, 1, 1, null);
        assertEquals(group.getId(), replacement.getParentId());
        assertEquals(
            2,
            group.getChildren()
                .size());
    }

    @Test
    void objectCapCountsGroupChildrenAsWellAsRoots() throws Exception {
        Config.glassesMaxObjects = 2;
        GlassesSurface surface = new GlassesSurface(1L);
        GroupObject group = surface.addGroup(0, 0);
        group.addBox(0, 0, 1, 1, null);
        assertThrows(LuaException.class, () -> group.addBox(0, 0, 1, 1, null));
        assertThrows(LuaException.class, () -> surface.addText(0, 0, "root", null));

        surface.clear();
        // clear() resets the object map (but not the id counter), so capacity is available again.
        BoxObject fresh = surface.addBox(0, 0, 1, 1, null);
        assertEquals(0, fresh.getParentId());
    }

    @Test
    void frameWithIdConvertsBetweenGroupAndFrameAndKeepsChildren() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        GroupObject group = surface.addGroupWithId(40, 10, 20);
        BoxObject child = group.addBox(1, 2, 3, 4, null);
        int childId = child.getId();

        GroupObject frame = surface.addFrameWithId(40, 11, 21, 30, 40);
        assertTrue(frame.isClip());
        assertEquals(30.0F, frame.getWidth(), 0.0001F);
        assertEquals(40.0F, frame.getHeight(), 0.0001F);
        assertEquals(11.0F, frame.getX(), 0.0001F);
        assertEquals(Arrays.asList(childId), ids(frame.getChildren()));

        GroupObject backToGroup = surface.addGroupWithId(40, 12, 22);
        assertFalse(backToGroup.isClip());
        assertEquals(0.0F, backToGroup.getWidth(), 0.0001F);
        assertEquals(0.0F, backToGroup.getHeight(), 0.0001F);
        assertEquals(Arrays.asList(childId), ids(backToGroup.getChildren()));
        assertEquals(group.getId(), child.getParentId());
        assertSame(group, backToGroup);
    }

    @Test
    void frameWithIdRejectsRotatedGroupsAndGroupsUnderRotatedAncestors() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        GroupObject rotated = surface.addGroupWithId(60, 0, 0);
        rotated.setRotation(45);
        assertThrows(LuaException.class, () -> surface.addFrameWithId(60, 0, 0, 10, 10));
        assertFalse(rotated.isClip());
        assertEquals(45.0F, rotated.getRotation(), 0.0001F);

        GroupObject outer = surface.addGroup(0, 0);
        outer.setRotation(30);
        GroupObject plainChild = outer.addGroup(0, 0);
        assertThrows(LuaException.class, () -> surface.addFrameWithId(plainChild.getId(), 0, 0, 10, 10));
        assertFalse(plainChild.isClip());

        // Rotating a group that already contains a clipped descendant stays rejected at every ancestor.
        GroupObject cleanOuter = surface.addGroup(0, 0);
        GroupObject cleanInner = cleanOuter.addGroup(0, 0);
        cleanInner.addFrame(0, 0, 5, 5);
        assertThrows(LuaException.class, () -> cleanOuter.setRotation(1));
        assertThrows(LuaException.class, () -> cleanInner.setRotation(1));
        assertEquals(0.0F, cleanOuter.getRotation(), 0.0001F);
        assertEquals(0.0F, cleanInner.getRotation(), 0.0001F);
    }

    @Test
    void nestedGroupScopedAddsChainThroughEveryLevel() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        GroupObject outer = surface.addGroup(10, 10);
        GroupObject inner = outer.addFrame(20, 20, 50, 50);
        TextObject text = inner.addText(1, 2, "deep", 0xFFFFFF);
        TextureObject texture = inner.addTexture(3, 4, 5, 6, "fuzziperipherals:textures/gui/test.png");

        assertEquals(inner.getId(), text.getParentId());
        assertEquals(inner.getId(), texture.getParentId());
        assertEquals(
            Arrays.asList(outer.getId(), inner.getId(), text.getId(), texture.getId()),
            ids(surface.orderedObjects()));
        assertEquals(Arrays.asList(text.getId(), texture.getId()), ids(inner.getChildren()));
    }

    private static List<Integer> ids(List<GlassesObject> objects) {
        return objects.stream()
            .map(GlassesObject::getId)
            .collect(Collectors.toList());
    }
}
