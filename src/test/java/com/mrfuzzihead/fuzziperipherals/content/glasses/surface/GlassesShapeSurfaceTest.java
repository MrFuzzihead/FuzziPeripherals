package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import dan200.computercraft.core.lua.lib.cobalt.CobaltConverter;
import dan200.computercraft.shadow.org.squiddev.cobalt.LuaDouble;
import dan200.computercraft.shadow.org.squiddev.cobalt.LuaTable;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

class GlassesShapeSurfaceTest {

    @Test
    void supportsAllW2ShapeFamiliesAndTypedRoundTrip() throws Exception {
        GlassesSurface surface = new GlassesSurface(42L);
        surface.addGradientBox(1, 2, 3, 4, 0x111111, 0x222222, 0.5, 1);
        surface.addTriangle(0, 0, 10, 0, 0, 10, 0xFFFFFF);
        surface.addGradientTriangle(0, 0, 10, 0, 0, 10, 0xFFFFFF, 0x000000, 0.5);
        surface.addQuad(0, 0, 1, 0, 1, 1, 0, 1, 0xFFFFFF);
        surface.addGradientQuad(0, 0, 1, 0, 1, 1, 0, 1, 0xFFFFFF, 0x000000, 0.5);
        surface.addPolygon(points(3), 0xFFFFFF);
        surface.addGradientPolygon(points(3), 0xFFFFFF, 0x000000, 0.5);
        surface.addLineStrip(points(3), 0xFFFFFF);
        surface.addGradientLineStrip(points(3), 0xFFFFFF, 0x000000, 0.5);
        surface.addFluidIcon(1, 2, 8, 8, "water", 0xFFFFFF);

        assertEquals(
            10,
            surface.getAllIds()
                .size());
        assertEquals(
            10,
            surface.snapshotObjects()
                .size());
        assertTrue(
            surface.snapshotObjects()
                .stream()
                .anyMatch(object -> object.type == GlassesObjectEntry.GRADIENT_BOX));
        assertTrue(
            surface.snapshotObjects()
                .stream()
                .anyMatch(object -> object.type == GlassesObjectEntry.FLUID_ICON));

        GlassesObject first = surface.getById(1);
        first.setRotation(45);
        first.setClickable(false);
        first.setUserdata("secret");
        assertEquals(45, first.getRotation());
        assertEquals(false, first.getClickable());
        assertEquals("secret", first.getUserdata());

        ByteBuf buffer = Unpooled.buffer();
        GlassesTypedSnapshotCodec.encode(surface, 3, buffer);
        GlassesTypedSnapshot snapshot = GlassesTypedSnapshotCodec.decode(buffer);
        assertEquals(10, snapshot.objects.size());
        assertNotNull(snapshot.objects.get(0));
        assertEquals(45, snapshot.objects.get(0).rotation);
        assertEquals(false, snapshot.objects.get(0).clickable);
    }

    @Test
    void acceptsCobaltConvertedPolygonPoints() throws Exception {
        GlassesSurface surface = new GlassesSurface(45L);
        LuaTable outer = new LuaTable();
        for (int i = 0; i < 3; i++) {
            LuaTable point = new LuaTable();
            point.rawset("x", LuaDouble.valueOf(10 + i));
            point.rawset("y", LuaDouble.valueOf(20 + i));
            outer.rawset(i + 1, point);
        }
        Object converted = CobaltConverter.toObject(outer, false);
        surface.addPolygon(converted, 0xFFFFFF);
        assertEquals(
            1,
            surface.getAllIds()
                .size());
    }

    @Test
    void acceptsDoubleKeyedMapsForPolygonPoints() throws Exception {
        GlassesSurface surface = new GlassesSurface(44L);
        Map<Object, Object> outer = new LinkedHashMap<>();
        for (int i = 0; i < 3; i++) {
            Map<Object, Object> point = new LinkedHashMap<>();
            point.put("x", (double) (10 + i));
            point.put("y", (double) (20 + i));
            outer.put((double) (i + 1), point);
        }
        surface.addPolygon(outer, 0xFFFFFF);
        assertEquals(
            1,
            surface.getAllIds()
                .size());
    }

    @Test
    void acceptsNestedLuaTablesForPolygonPoints() throws Exception {
        GlassesSurface surface = new GlassesSurface(43L);
        LuaTable outer = new LuaTable();
        for (int i = 0; i < 3; i++) {
            LuaTable point = new LuaTable();
            point.rawset("x", LuaDouble.valueOf(10 + i));
            point.rawset("y", LuaDouble.valueOf(20 + i));
            outer.rawset(i + 1, point);
        }
        surface.addPolygon(outer, 0xFFFFFF);
        assertEquals(
            1,
            surface.getAllIds()
                .size());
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
