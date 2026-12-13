package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import dan200.computercraft.api.lua.LuaException;

/** W2 drawables inherit the common object contract and add gradient/rotation behavior. */
class GlassesW2ObjectPropertyTest {

    @Test
    void everyW2DrawableStartsWithTheDocumentedDefaults() throws Exception {
        for (GlassesObject object : allW2Types()) {
            assertEquals(0.0F, object.getZ(), 0.0001F);
            assertTrue(object.getVisible());
            if (object.getType() != GlassesObjectEntry.GRADIENT_BOX) {
                assertEquals(0xFFFFFF, object.getColor());
            }
            assertEquals(1.0F, object.getOpacity(), 0.0001F);
            assertEquals(0, object.getAnchorX());
            assertEquals(0, object.getAnchorY());
            assertEquals(0.0F, object.getRotation(), 0.0001F);
            assertTrue(object.getClickable());
            assertNull(object.getUserdata());
            assertTrue(object.toEntry().clickable);
            assertEquals(0.0F, object.toEntry().rotation, 0.0001F);
        }
    }

    @Test
    void rotationNormalizesAndRejectsNonFiniteValues() throws Exception {
        for (GlassesObject object : allW2Types()) {
            object.setRotation(370);
            assertEquals(10.0F, object.getRotation(), 0.0001F);
            object.setRotation(-90);
            assertEquals(-90.0F, object.getRotation(), 0.0001F);
            object.setRotation(720);
            assertEquals(0.0F, object.getRotation(), 0.0001F);
            assertThrows(LuaException.class, () -> object.setRotation(Double.NaN));
            assertEquals(0.0F, object.getRotation(), 0.0001F);
        }
    }

    @Test
    void rotationClickableAndUserdataKeepTheExpectedDirtyContract() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        GlassesObject object = surface.addGradientBox(1, 2, 3, 4, 0x112233, 0x445566, 0.5, 1);

        surface.markClean();
        object.setRotation(45);
        assertTrue(surface.isDirty());

        surface.markClean();
        object.setClickable(false);
        assertTrue(surface.isDirty());

        surface.markClean();
        object.setUserdata("server-only");
        assertFalse(surface.isDirty(), "userdata is server-only and must not trigger a client snapshot");
        assertEquals("server-only", object.getUserdata());
        assertEquals(45.0F, object.toEntry().rotation, 0.0001F);
        assertFalse(object.toEntry().clickable);
    }

    @Test
    void gradientAndFluidDefaultsAndSettersAreStable() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        GradientBoxObject box = surface.addGradientBox(1, 2, 3, 4, 0x112233, 0x445566, 0.5, 2);
        assertEquals(0x445566, box.getColor2());
        assertEquals(0.5F, box.getOpacity2(), 0.0001F);
        assertEquals(2, box.getGradient());

        ShapeObject triangle = surface.addGradientTriangle(0, 0, 2, 0, 0, 2, 0x112233, 0x445566, 0.25);
        assertEquals(0x445566, triangle.getColor2());
        assertEquals(0.25F, triangle.getOpacity2(), 0.0001F);
        assertEquals(1, triangle.getGradient());
        assertEquals(6, triangle.getPoints().length);

        FluidIconObject fluid = surface.addFluidIcon(1, 2, 3, 4, "water", 0xAABBCC);
        assertEquals("water", fluid.getFluidId());
        assertEquals(3.0F, fluid.getWidth(), 0.0001F);
        assertEquals(4.0F, fluid.getHeight(), 0.0001F);
        assertEquals(1.0F, fluid.getX(), 0.0001F);
        assertEquals(2.0F, fluid.getY(), 0.0001F);
    }

    private static List<GlassesObject> allW2Types() throws Exception {
        GlassesSurface surface = new GlassesSurface(11L);
        List<GlassesObject> objects = new ArrayList<>();
        objects.add(surface.addGradientBox(1, 2, 3, 4, 0x112233, 0x445566, 0.5, 1));
        objects.add(surface.addTriangle(0, 0, 2, 0, 0, 2, 0xFFFFFF));
        objects.add(surface.addGradientTriangle(0, 0, 2, 0, 0, 2, 0xFFFFFF, 0x000000, 0.5));
        objects.add(surface.addQuad(0, 0, 2, 0, 2, 2, 0, 2, 0xFFFFFF));
        objects.add(surface.addGradientQuad(0, 0, 2, 0, 2, 2, 0, 2, 0xFFFFFF, 0x000000, 0.5));
        objects.add(surface.addPolygon(points(3), 0xFFFFFF));
        objects.add(surface.addGradientPolygon(points(3), 0xFFFFFF, 0x000000, 0.5));
        objects.add(surface.addLineStrip(points(3), 0xFFFFFF));
        objects.add(surface.addGradientLineStrip(points(3), 0xFFFFFF, 0x000000, 0.5));
        objects.add(surface.addFluidIcon(1, 2, 3, 4, "water", 0xFFFFFF));
        return objects;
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
