package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class GlassesSurfaceHitTest {

    @Test
    void returnsTopmostClickableObjectAndHonoursVisibility() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        TextObject lower = surface.addText(10, 10, "one", 0xFFFFFF);
        lower.setZ(0);
        BoxObject upper = surface.addBox(10, 10, 40, 20, 0xFF0000);
        upper.setZ(2);

        assertEquals(
            upper.getId(),
            surface.findHit(20, 15)
                .getId());
        upper.setClickable(false);
        assertEquals(
            lower.getId(),
            surface.findHit(20, 15)
                .getId());
        lower.setVisible(false);
        assertNull(surface.findHit(20, 15));
    }

    @Test
    void rotationChangesHitArea() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        BoxObject box = surface.addBox(0, 0, 100, 10, 0xFFFFFF);
        assertNull(surface.findHit(50, 50));
        box.setRotation(90);
        assertEquals(
            box.getId(),
            surface.findHit(50, 50)
                .getId());
    }

    @Test
    void anchorsShiftTheHitArea() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        BoxObject box = surface.addBox(10, 10, 40, 20, 0xFFFFFF);
        box.setAnchor(2, 2);
        assertEquals(
            box.getId(),
            surface.findHit(0, 0)
                .getId());
        assertNull(surface.findHit(20, 15));
    }

    @Test
    void negativeRotationStillHitsTheRotatedBounds() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        BoxObject box = surface.addBox(0, 0, 100, 10, 0xFFFFFF);
        box.setRotation(-45);
        assertEquals(
            box.getId(),
            surface.findHit(50, 5)
                .getId());
        assertNull(surface.findHit(50, 50));
    }

    @Test
    void textLineItemAndShapeHitAreasAreStable() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        TextObject text = surface.addText(10, 10, "abcd", 0xFFFFFF);
        assertEquals(
            text.getId(),
            surface.findHit(28, 12)
                .getId());
        assertNull(surface.findHit(40, 12));

        LineObject line = surface.addLine(100, 100, 70, 70, 0xFFFFFF);
        assertEquals(
            line.getId(),
            surface.findHit(71, 71)
                .getId());
        assertNull(surface.findHit(60, 60));

        ItemIconObject icon = surface.addItemIcon(200, 200, "minecraft:stone", null, null);
        assertEquals(
            icon.getId(),
            surface.findHit(200, 200)
                .getId());
        assertNull(surface.findHit(220, 220));

        ShapeObject triangle = surface.addTriangle(300, 300, 400, 300, 300, 400, 0xFFFFFF);
        assertEquals(
            triangle.getId(),
            surface.findHit(390, 390)
                .getId(),
            "shape hit-testing intentionally uses the bounding box");
    }

    @Test
    void equalZDrawsTheHigherIdLastAndThatObjectWinsTheHit() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        surface.addBox(0, 0, 10, 10, 0xFFFFFF);
        BoxObject second = surface.addBox(0, 0, 10, 10, 0xFF0000);
        assertEquals(
            second.getId(),
            surface.findHit(5, 5)
                .getId(),
            "W4a tie-break: draw order uses (z, id), so the later equal-z object is painted last and wins");
    }

    @Test
    void childZAboveACompetingRootDoesNotOverrideTheRootSubtreeOrder() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        GroupObject group = surface.addGroup(0, 0);
        BoxObject deepChild = group.addBox(0, 0, 100, 100, 0x00FF00);
        deepChild.setZ(100);
        BoxObject competingRoot = surface.addBox(0, 0, 100, 100, 0xFF0000);
        competingRoot.setZ(10);

        // The whole group subtree paints at the group's order position, so the z=10 root paints over the z=100 child.
        assertEquals(
            competingRoot.getId(),
            surface.findHit(50, 50)
                .getId());
    }

    @Test
    void equalZSiblingSubtreesPaintInIdOrder() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        GroupObject firstGroup = surface.addGroup(0, 0);
        BoxObject firstChild = firstGroup.addBox(0, 0, 100, 100, 0x00FF00);
        firstChild.setZ(50);
        GroupObject secondGroup = surface.addGroup(0, 0);
        BoxObject secondChild = secondGroup.addBox(0, 0, 100, 100, 0xFF0000);
        firstGroup.setZ(3);
        secondGroup.setZ(3);

        assertEquals(
            secondChild.getId(),
            surface.findHit(50, 50)
                .getId(),
            "equal-z sibling groups paint by id, so the later subtree wins regardless of descendant z");
    }

    @Test
    void anchoredPolygonAndLineStripHitAreasFollowTheRenderedAnchor() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        ShapeObject polygon = surface.addPolygon(points(10, 10, 40, 10, 40, 30), 0xFFFFFF);
        polygon.setAnchor(2, 2);
        assertEquals(
            polygon.getId(),
            surface.findHit(-20, -10)
                .getId());
        assertNull(surface.findHit(20, 20));

        ShapeObject strip = surface.addLineStrip(points(100, 100, 140, 120), 0xFFFFFF);
        strip.setAnchor(1, 1);
        assertEquals(
            strip.getId(),
            surface.findHit(100, 90)
                .getId());
        assertNull(surface.findHit(140, 100));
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
