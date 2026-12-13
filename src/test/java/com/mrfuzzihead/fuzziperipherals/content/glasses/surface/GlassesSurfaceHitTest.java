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
    void equalZKeepsTheFirstInsertedObject() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        BoxObject first = surface.addBox(0, 0, 10, 10, 0xFFFFFF);
        surface.addBox(0, 0, 10, 10, 0xFF0000);
        assertEquals(
            first.getId(),
            surface.findHit(5, 5)
                .getId());
    }

}
