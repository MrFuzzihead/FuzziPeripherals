package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import dan200.computercraft.api.lua.LuaException;

/** Common {@link GlassesObject} property behavior inherited by every concrete drawable. */
class GlassesObjectPropertyTest {

    private static final int[] TYPES = { GlassesObjectEntry.TEXT, GlassesObjectEntry.BOX, GlassesObjectEntry.LINE,
        GlassesObjectEntry.ITEM_ICON };

    @Test
    void everyConcreteTypeStartsWithTheDocumentedDefaults() throws Exception {
        for (GlassesObject object : allTypes()) {
            assertEquals(0.0F, object.getZ(), 0.0001F, typeName(object) + " z");
            assertTrue(object.getVisible(), typeName(object) + " visible");
            assertEquals(0xFFFFFF, object.getColor(), typeName(object) + " color");
            assertEquals(1.0F, object.getOpacity(), 0.0001F, typeName(object) + " opacity");
            assertEquals(0, object.getAnchorX(), typeName(object) + " anchorX");
            assertEquals(0, object.getAnchorY(), typeName(object) + " anchorY");

            GlassesObjectEntry entry = object.toEntry();
            assertEquals(object.getType(), entry.type);
            assertEquals(object.getId(), entry.id);
            assertEquals(0.0F, entry.z, 0.0001F);
            assertTrue(entry.visible);
            assertEquals(0xFFFFFF, entry.color);
            assertEquals(1.0F, entry.opacity, 0.0001F);
            assertEquals(0, entry.anchorX);
            assertEquals(0, entry.anchorY);
        }
    }

    @Test
    void commonSettersPropagateToEveryConcreteEntry() throws Exception {
        List<GlassesObject> objects = allTypes();
        for (GlassesObject object : objects) {
            object.setZ(-12.5D);
            object.setVisible(false);
            object.setColor(0xFF00FF00);
            object.setOpacity(0.25D);
            object.setAnchor(2, 1);

            GlassesObjectEntry entry = object.toEntry();
            assertEquals(-12.5F, entry.z, 0.0001F, typeName(object) + " z");
            assertFalse(entry.visible, typeName(object) + " visible");
            assertEquals(0x00FF00, entry.color, typeName(object) + " color");
            assertEquals(0.25F, entry.opacity, 0.0001F, typeName(object) + " opacity");
            assertEquals(2, entry.anchorX, typeName(object) + " anchorX");
            assertEquals(1, entry.anchorY, typeName(object) + " anchorY");
        }
    }

    @Test
    void zClampsToTheFeasibleCoordinateRangeForEveryType() throws Exception {
        for (GlassesObject object : allTypes()) {
            object.setZ(1.0E9D);
            assertEquals(32768.0F, object.getZ(), 0.0001F, typeName(object) + " upper clamp");
            object.setZ(-1.0E9D);
            assertEquals(-32768.0F, object.getZ(), 0.0001F, typeName(object) + " lower clamp");
        }
    }

    @Test
    void colorMasksToRgbForEveryType() throws Exception {
        for (GlassesObject object : allTypes()) {
            object.setColor(0xFF123456);
            assertEquals(0x123456, object.getColor(), typeName(object) + " high bits");
            object.setColor(-1);
            assertEquals(0xFFFFFF, object.getColor(), typeName(object) + " negative");
        }
    }

    @Test
    void anchorAcceptsBothInclusiveBoundsForEveryType() throws Exception {
        for (GlassesObject object : allTypes()) {
            object.setAnchor(0, 0);
            assertEquals(0, object.getAnchorX());
            assertEquals(0, object.getAnchorY());

            object.setAnchor(2, 2);
            assertEquals(2, object.getAnchorX());
            assertEquals(2, object.getAnchorY());
        }
    }

    @Test
    void rejectedCommonSettersKeepOldValuesForEveryType() throws Exception {
        for (GlassesObject object : allTypes()) {
            object.setZ(3);
            object.setOpacity(0.5D);
            object.setAnchor(1, 1);

            assertThrows(LuaException.class, () -> object.setZ(Double.NaN));
            assertThrows(LuaException.class, () -> object.setOpacity(1.5D));
            assertThrows(LuaException.class, () -> object.setAnchor(3, 0));

            assertEquals(3.0F, object.getZ(), 0.0001F, typeName(object) + " z");
            assertEquals(0.5F, object.getOpacity(), 0.0001F, typeName(object) + " opacity");
            assertEquals(1, object.getAnchorX(), typeName(object) + " anchorX");
            assertEquals(1, object.getAnchorY(), typeName(object) + " anchorY");
        }
    }

    @Test
    void everyCommonSetterMarksTheOwningSurfaceDirty() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        List<GlassesObject> objects = new ArrayList<>();
        objects.add(surface.addText(0, 0, "x", null));
        objects.add(surface.addBox(0, 0, 1, 1, null));
        objects.add(surface.addLine(0, 0, 1, 1, null));
        objects.add(surface.addItemIcon(0, 0, "minecraft:stone", null, null));

        for (GlassesObject object : objects) {
            surface.markClean();
            object.setZ(1);
            assertTrue(surface.isDirty(), typeName(object) + " setZ must mark dirty");

            surface.markClean();
            object.setVisible(false);
            assertTrue(surface.isDirty(), typeName(object) + " setVisible must mark dirty");

            surface.markClean();
            object.setColor(0x010203);
            assertTrue(surface.isDirty(), typeName(object) + " setColor must mark dirty");

            surface.markClean();
            object.setOpacity(0.5D);
            assertTrue(surface.isDirty(), typeName(object) + " setOpacity must mark dirty");

            surface.markClean();
            object.setAnchor(2, 2);
            assertTrue(surface.isDirty(), typeName(object) + " setAnchor must mark dirty");
        }
    }

    @Test
    void idsAreStableAndTypesMatchTheConcreteClass() throws Exception {
        for (GlassesObject object : allTypes()) {
            assertTrue(object.getId() > 0);
            assertEquals(object.getId(), object.scriptGetId());
            assertEquals(object.getId(), object.toEntry().id);
            assertEquals(object.getType(), object.toEntry().type);
            assertTrue(contains(TYPES, object.getType()), typeName(object) + " type must be one of the known types");
        }
    }

    private static List<GlassesObject> allTypes() throws Exception {
        GlassesSurface surface = new GlassesSurface(11L);
        List<GlassesObject> objects = new ArrayList<>();
        objects.add(surface.addText(1, 2, "text", null));
        objects.add(surface.addBox(1, 2, 3, 4, null));
        objects.add(surface.addLine(1, 2, 3, 4, null));
        objects.add(surface.addItemIcon(1, 2, "minecraft:stone", null, null));
        return objects;
    }

    private static String typeName(GlassesObject object) {
        return object.getClass()
            .getSimpleName();
    }

    private static boolean contains(int[] values, int value) {
        for (int candidate : values) {
            if (candidate == value) {
                return true;
            }
        }
        return false;
    }
}
