package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/**
 * W4a hit-testing gaps beyond {@link GlassesSurfaceHitTest}: nested scissor intersection, rotated groups inside
 * frames, compound rotations, hidden groups and group clickability.
 */
class GlassesHierarchyHitTestTest {

    @Test
    void nestedFramesIntersectAndClipTheirGrandchildrenInclusively() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        GroupObject outer = surface.addFrame(0, 0, 100, 100);
        GroupObject inner = outer.addFrame(50, 50, 20, 20);
        BoxObject child = inner.addBox(0, 0, 100, 100, 0xFFFFFF);

        assertEquals(child.getId(), hit(surface, 55, 55));
        assertEquals(child.getId(), hit(surface, 50, 50), "the top-left scissor edge is inclusive");
        assertEquals(child.getId(), hit(surface, 70, 70), "the bottom-right scissor edge is inclusive");
        assertNull(surface.findHit(70.5F, 70.0F));
        assertNull(surface.findHit(10, 10), "inside the outer frame but outside the inner frame");
        assertNull(surface.findHit(90, 90), "inside the outer frame but outside the inner frame");
    }

    @Test
    void aRotatedGroupInsideAFrameStillClipsInFrameLocalSpace() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        GroupObject frame = surface.addFrame(10, 10, 60, 60);
        GroupObject rotated = frame.addGroup(30, 30);
        rotated.setRotation(90);
        BoxObject child = rotated.addBox(-20, -5, 40, 10, 0xFFFFFF);

        assertEquals(child.getId(), hit(surface, 40, 40));
        assertEquals(
            child.getId(),
            hit(surface, 40, 25),
            "the rotated group is still hit inside the frame's axis-aligned clip");
        assertNull(surface.findHit(75, 40), "rotated geometry outside the frame-local clip is rejected");
        assertNull(surface.findHit(5, 5), "outside the frame itself");
    }

    @Test
    void compoundGroupRotationComposesInTheParentFrame() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        GroupObject outer = surface.addGroup(100, 100);
        outer.setRotation(90);
        GroupObject inner = outer.addGroup(10, 0);
        BoxObject child = inner.addBox(0, 0, 10, 10, 0xFFFFFF);

        // outer-local (15, 5) maps back to screen (95, 115) after the 90 degree outer rotation.
        assertEquals(child.getId(), hit(surface, 95, 115));
        assertNull(surface.findHit(105, 115));
    }

    @Test
    void invisibleGroupsAndFramesHideTheirWholeSubtreeFromHits() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        GroupObject frame = surface.addFrame(0, 0, 50, 50);
        BoxObject child = frame.addBox(0, 0, 50, 50, 0xFFFFFF);

        assertEquals(child.getId(), hit(surface, 25, 25));
        frame.setVisible(false);
        assertNull(surface.findHit(25, 25));
        frame.setVisible(true);
        child.setVisible(false);
        assertNull(surface.findHit(25, 25));
        child.setVisible(true);
        assertEquals(child.getId(), hit(surface, 25, 25));
    }

    @Test
    void childZOrdersHitsInsideOneGroup() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        GroupObject group = surface.addGroup(0, 0);
        BoxObject lower = group.addBox(0, 0, 100, 100, 0x00FF00);
        BoxObject higher = group.addBox(0, 0, 100, 100, 0xFF0000);
        higher.setZ(5);

        assertEquals(higher.getId(), hit(surface, 50, 50));
        higher.setZ(-1);
        assertEquals(lower.getId(), hit(surface, 50, 50));
        higher.setZ(0);
        assertEquals(higher.getId(), hit(surface, 50, 50), "equal z falls back to the higher id");
    }

    @Test
    void groupSubtreeOrderWinsAgainstRootsOnBothSidesOfTheGroupZ() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        GroupObject group = surface.addGroup(0, 0);
        BoxObject child = group.addBox(0, 0, 100, 100, 0x00FF00);
        child.setZ(100);
        group.setZ(1);
        BoxObject above = surface.addBox(0, 0, 100, 100, 0xFF0000);
        above.setZ(2);

        assertEquals(above.getId(), hit(surface, 50, 50), "a later root paints over the whole subtree");

        above.setZ(0);
        assertEquals(
            child.getId(),
            hit(surface, 50, 50),
            "the group's own z places its subtree above an earlier root, regardless of the child z");
    }

    @Test
    void groupsAreNeverHitTargetsAndTheirClickableFlagDoesNotBlockChildren() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        GroupObject group = surface.addGroup(0, 0);
        assertNull(surface.findHit(1, 1), "an empty group is not a hit target");

        BoxObject clickableChild = group.addBox(0, 0, 10, 10, 0xFFFFFF);
        group.setClickable(false);
        assertEquals(clickableChild.getId(), hit(surface, 5, 5));

        clickableChild.setClickable(false);
        assertNull(surface.findHit(5, 5));
    }

    @Test
    void itemIconFluidIconAndShapeChildrenAreClippedByFrames() throws Exception {
        GlassesSurface icons = new GlassesSurface(1L);
        GroupObject iconFrame = icons.addFrame(0, 0, 8, 8);
        ItemIconObject icon = iconFrame.addItemIcon(0, 0, "minecraft:stone", null, null);
        assertEquals(icon.getId(), hit(icons, 7, 7));
        // The 16px item icon would extend to 16, but the frame clips at 8.
        assertNull(icons.findHit(12, 12));
        assertNull(icons.findHit(20, 4));

        GlassesSurface fluids = new GlassesSurface(2L);
        GroupObject fluidFrame = fluids.addFrame(0, 0, 8, 8);
        FluidIconObject fluid = fluidFrame.addFluidIcon(0, 0, 8, 8, "water", null);
        assertEquals(fluid.getId(), hit(fluids, 7, 7));
        assertNull(fluids.findHit(12, 12));

        GlassesSurface shapes = new GlassesSurface(3L);
        GroupObject shapeFrame = shapes.addFrame(0, 0, 8, 8);
        ShapeObject triangle = shapeFrame.addTriangle(0, 0, 8, 0, 0, 8, 0xFFFFFF);
        assertEquals(triangle.getId(), hit(shapes, 7, 7));
        assertNull(shapes.findHit(12, 12));
        assertNull(shapes.findHit(30, 4));
    }

    @Test
    void textChildHitAreaUsesTheServerSixPixelAdvance() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        GroupObject group = surface.addGroup(20, 30);
        TextObject text = group.addText(1, 2, "abcd", 0xFFFFFF);

        assertEquals(text.getId(), hit(surface, 44, 39));
        assertNull(surface.findHit(46, 39));
        assertNull(surface.findHit(44, 41));
    }

    @Test
    void hitResultsFollowCascadeDeletionAndGroupClear() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        GroupObject group = surface.addGroup(0, 0);
        GroupObject nested = group.addGroup(0, 0);
        BoxObject child = nested.addBox(0, 0, 20, 20, 0xFFFFFF);

        assertEquals(child.getId(), hit(surface, 10, 10));
        group.clear();
        assertNull(surface.findHit(10, 10));

        BoxObject replacement = group.addBox(0, 0, 20, 20, 0xFFFFFF);
        assertEquals(replacement.getId(), hit(surface, 10, 10));
    }

    @Test
    void aNegativelyAnchoredRootGroupStillKeepsChildCoordinatesLiteral() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        surface.setRelativeMode(100, 50);
        GroupObject group = surface.addGroup(-10, -10);
        BoxObject child = group.addBox(-5, -5, 20, 20, 0xFFFFFF);

        // The root group resolves to (90, 40); the child stays at parent-local (-5, -5).
        assertEquals(child.getId(), hit(surface, 88, 38));
        assertNull(surface.findHit(5, 5));
        assertEquals(-5.0F, child.toEntry().x, 0.0001F);
    }

    private static Integer hit(GlassesSurface surface, float x, float y) {
        GlassesObject best = surface.findHit(x, y);
        return best == null ? null : best.getId();
    }
}
