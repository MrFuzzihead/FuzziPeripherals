package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

/**
 * Geometry and paint helpers that the renderer and hit-testing share, including the anchor/rotation consistency that
 * W4a relies on when children compose inside groups.
 */
class GlassesGeometryConsistencyTest {

    @Test
    void anchorOffsetsFollowTheSameTableForEveryAnchorValue() {
        assertEquals(0.0F, GlassesGeometry.anchorOffsetX(0, 40.0F), 0.0001F);
        assertEquals(-20.0F, GlassesGeometry.anchorOffsetX(1, 40.0F), 0.0001F);
        assertEquals(-40.0F, GlassesGeometry.anchorOffsetX(2, 40.0F), 0.0001F);
        assertEquals(0.0F, GlassesGeometry.anchorOffsetX(3, 40.0F), 0.0001F, "unknown anchors fall back to left/top");

        assertEquals(0.0F, GlassesGeometry.anchorOffsetY(0, 10.0F), 0.0001F);
        assertEquals(-5.0F, GlassesGeometry.anchorOffsetY(1, 10.0F), 0.0001F);
        assertEquals(-10.0F, GlassesGeometry.anchorOffsetY(2, 10.0F), 0.0001F);
        assertEquals(0.0F, GlassesGeometry.anchorOffsetY(-1, 10.0F), 0.0001F);
    }

    @Test
    void anchorsDoNotChangeAuthoredCoordinatesOrGroupLocalComposition() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        GroupObject group = surface.addGroup(50, 60);
        BoxObject child = group.addBox(10, 20, 40, 10, 0xFFFFFF);
        child.setAnchor(2, 2);

        GlassesObjectEntry entry = child.toEntry();
        assertEquals(10.0F, entry.x, 0.0001F);
        assertEquals(20.0F, entry.y, 0.0001F);
        assertEquals(-40.0F, GlassesGeometry.anchorOffsetX(entry.anchorX, entry.width), 0.0001F);
        assertEquals(-10.0F, GlassesGeometry.anchorOffsetY(entry.anchorY, entry.height), 0.0001F);
        assertEquals(group.getId(), entry.parentId);

        // The anchored child paints from (50 + 10 - 40, 60 + 20 - 10) = (20, 70) to (60, 80).
        assertEquals(
            child.getId(),
            surface.findHit(25, 75)
                .getId());
    }

    @Test
    void rotationIsNormalizedWithoutTouchingAnchorOffsetsOrPointBounds() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        GroupObject group = surface.addGroup(0, 0);
        ShapeObject shape = group.addPolygon(points(10, 10, 40, 10, 40, 30), 0xFFFFFF);
        shape.setAnchor(1, 1);
        shape.setRotation(450);

        GlassesObjectEntry entry = shape.toEntry();
        assertEquals(90.0F, entry.rotation, 0.0001F);
        assertEquals(-15.0F, GlassesGeometry.anchorOffsetX(entry.anchorX, 30.0F), 0.0001F);
        assertEquals(-10.0F, GlassesGeometry.anchorOffsetY(entry.anchorY, 20.0F), 0.0001F);

        float[] bounds = GlassesGeometry.pointBounds(entry.points);
        assertEquals(10.0F, bounds[0], 0.0001F);
        assertEquals(10.0F, bounds[1], 0.0001F);
        assertEquals(30.0F, bounds[2], 0.0001F);
        assertEquals(20.0F, bounds[3], 0.0001F);
    }

    @Test
    void pointBoundsHandleNullEmptyAndIncompleteLists() {
        assertEquals(0.0F, GlassesGeometry.pointBounds(null)[0], 0.0001F);
        float[] empty = GlassesGeometry.pointBounds(new float[0]);
        assertEquals(0.0F, empty[2], 0.0001F);
        assertEquals(0.0F, empty[3], 0.0001F);

        float[] single = GlassesGeometry.pointBounds(new float[] { 5, 7 });
        assertEquals(5.0F, single[0], 0.0001F);
        assertEquals(7.0F, single[1], 0.0001F);
        assertEquals(0.0F, single[2], 0.0001F);
        assertEquals(0.0F, single[3], 0.0001F);

        float[] trailing = GlassesGeometry.pointBounds(new float[] { 1, 2, 9 });
        assertEquals(1.0F, trailing[0], 0.0001F);
        assertEquals(0.0F, trailing[2], 0.0001F, "an incomplete trailing point is ignored");

        float[] negative = GlassesGeometry.pointBounds(new float[] { -10, -20, 10, 20 });
        assertEquals(-10.0F, negative[0], 0.0001F);
        assertEquals(-20.0F, negative[1], 0.0001F);
        assertEquals(20.0F, negative[2], 0.0001F);
        assertEquals(40.0F, negative[3], 0.0001F);
    }

    @Test
    void argbRoundsAlphaAtTheHalfPointAndClampsEveryInput() {
        assertEquals(0, alpha(GlassesPaint.argb(0xFFFFFF, 0.0F)));
        assertEquals(0, alpha(GlassesPaint.argb(0xFFFFFF, -1.0F)));
        assertEquals(128, alpha(GlassesPaint.argb(0xFFFFFF, 0.5F)));
        assertEquals(255, alpha(GlassesPaint.argb(0xFFFFFF, 1.0F)));
        assertEquals(255, alpha(GlassesPaint.argb(0xFFFFFF, 2.0F)));
        assertEquals(0, alpha(GlassesPaint.argb(0xFFFFFF, Float.NaN)));
        assertEquals(0xABCDEF, GlassesPaint.argb(0xABCDEF, 1.0F) & 0xFFFFFF);
        assertEquals(0xFFFF00, GlassesPaint.argb(0xFFFFFF00, 0.5F) & 0xFFFFFF, "only the low RGB bits survive");
    }

    @Test
    void opacityCompositionAcceptsEntriesAndRejectsNull() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        BoxObject box = surface.addBox(0, 0, 1, 1, 0xFFFFFF);
        box.setOpacity(0.4F);

        assertEquals(0.4F, GlassesPaint.opacity(box.toEntry(), 1.0F), 0.0001F);
        assertEquals(0.2F, GlassesPaint.opacity(box.toEntry(), 0.5F), 0.0001F);
        assertEquals(0.0F, GlassesPaint.opacity((GlassesObjectEntry) null, 1.0F), 0.0001F);
        assertEquals(0.0F, GlassesPaint.opacity(Float.NaN, 0.5F), 0.0001F);
        assertEquals(0.0F, GlassesPaint.opacity(0.5F, -1.0F), 0.0001F);
        assertEquals(1.0F, GlassesPaint.opacity(2.0F, 2.0F), 0.0001F);
    }

    @Test
    void groupEffectiveOpacityIncludesTheGroupItselfAndEveryAncestor() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        GroupObject outer = surface.addGroup(0, 0);
        GroupObject inner = outer.addFrame(0, 0, 10, 10);
        BoxObject leaf = inner.addBox(0, 0, 10, 10, 0xFFFFFF);
        outer.setOpacity(0.8F);
        inner.setOpacity(0.5F);
        leaf.setOpacity(0.5F);

        assertEquals(0.8F, surface.effectiveOpacity(outer), 0.0001F);
        assertEquals(0.4F, surface.effectiveOpacity(inner), 0.0001F);
        assertEquals(0.2F, surface.effectiveOpacity(leaf), 0.0001F);
        assertEquals(51, alpha(GlassesPaint.argb(0xFFFFFF, surface.effectiveOpacity(leaf))));
    }

    @Test
    void drawnOrderComparatorMatchesFloatAndIdTieBreaks() {
        assertEquals(0, GlassesDrawOrder.compareDrawn(1.0F, 5, 1.0F, 5));
        assertEquals(-1, GlassesDrawOrder.compareDrawn(-2.0F, 9, 0.0F, 1));
        assertEquals(1, GlassesDrawOrder.compareDrawn(3.0F, 1, 2.0F, 99));
        assertEquals(-1, GlassesDrawOrder.compareDrawn(1.0F, 2, 1.0F, 8));
        assertEquals(1, GlassesDrawOrder.compareDrawn(1.0F, 8, 1.0F, 2));
    }

    private static int alpha(int argb) {
        return (argb >>> 24) & 0xFF;
    }

    private static Map<Object, Object> points(int... coordinates) {
        Map<Object, Object> table = new LinkedHashMap<>();
        int index = 1;
        for (int i = 0; i + 1 < coordinates.length; i += 2) {
            Map<Object, Object> point = new LinkedHashMap<>();
            point.put("x", coordinates[i]);
            point.put("y", coordinates[i + 1]);
            table.put(index++, point);
        }
        return table;
    }
}
