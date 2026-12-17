package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class GlassesDrawOrderTest {

    @Test
    void objectOrderSortsByZAscendingThenIdAscending() {
        GlassesObjectEntry low = entry(2, 1.0F);
        GlassesObjectEntry high = entry(1, 1.0F);
        GlassesObjectEntry sameZHigherId = entry(3, 1.0F);

        List<GlassesObjectEntry> ordered = new java.util.ArrayList<>(Arrays.asList(high, low, sameZHigherId));
        ordered.sort(GlassesDrawOrder.OBJECT_ORDER);

        assertEquals(high.id, ordered.get(0).id);
        assertEquals(low.id, ordered.get(1).id);
        assertEquals(sameZHigherId.id, ordered.get(2).id);
    }

    @Test
    void surfacesSortGlobalFirstAndPrivateLast() {
        GlassesSurface privateSurface = new GlassesSurface(1L, GlassesSurfaceType.PRIVATE, UUID.randomUUID());
        GlassesSurface global = new GlassesSurface(1L, GlassesSurfaceType.GLOBAL, null);

        List<GlassesSurface> ordered = GlassesDrawOrder.surfacesInDrawOrder(Arrays.asList(privateSurface, global));

        assertEquals(
            GlassesSurfaceType.GLOBAL,
            ordered.get(0)
                .getType());
        assertEquals(
            GlassesSurfaceType.PRIVATE,
            ordered.get(1)
                .getType());
        assertTrue(
            GlassesDrawOrder.surfaceRank(GlassesSurfaceType.GLOBAL)
                < GlassesDrawOrder.surfaceRank(GlassesSurfaceType.PRIVATE));
    }

    @Test
    void paintComposesOpacityAndClampsIt() {
        assertEquals(0.125F, GlassesPaint.opacity(0.5F, 0.25F), 0.0001F);
        assertEquals(0.0F, GlassesPaint.opacity(-1.0F, 1.0F), 0.0001F);
        assertEquals(1.0F, GlassesPaint.opacity(2.0F, 2.0F), 0.0001F);
        assertEquals(0.0F, GlassesPaint.opacity(Float.NaN, 1.0F), 0.0001F);
        assertEquals(128, (GlassesPaint.argb(0x112233, 0.5F) >>> 24) & 0xFF);
        assertEquals(0x112233, GlassesPaint.argb(0x112233, 0.5F) & 0xFFFFFF);
    }

    @Test
    void geometryAnchorsAndPointBoundsMatchBoundingBoxes() {
        assertEquals(0.0F, GlassesGeometry.anchorOffsetX(0, 40.0F), 0.0001F);
        assertEquals(-20.0F, GlassesGeometry.anchorOffsetX(1, 40.0F), 0.0001F);
        assertEquals(-40.0F, GlassesGeometry.anchorOffsetX(2, 40.0F), 0.0001F);
        assertEquals(-5.0F, GlassesGeometry.anchorOffsetY(1, 10.0F), 0.0001F);

        float[] bounds = GlassesGeometry.pointBounds(new float[] { 10, 10, 40, 10, 40, 30 });
        assertEquals(10.0F, bounds[0], 0.0001F);
        assertEquals(10.0F, bounds[1], 0.0001F);
        assertEquals(30.0F, bounds[2], 0.0001F);
        assertEquals(20.0F, bounds[3], 0.0001F);
        assertEquals(0.0F, GlassesGeometry.pointBounds(null)[2], 0.0001F);
    }

    private static GlassesObjectEntry entry(int id, float z) {
        return new GlassesObjectEntry(
            GlassesObjectEntry.BOX,
            id,
            z,
            true,
            0xFFFFFF,
            1.0F,
            0,
            0,
            0,
            0,
            1,
            1,
            0,
            0,
            null,
            null,
            0);
    }
}
