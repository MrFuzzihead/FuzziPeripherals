package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;

import dan200.computercraft.api.lua.LuaException;

/** Exact Lua-visible error paths for surface caps and argument validation. */
class GlassesSurfaceErrorPathTest {

    private int maxObjects;
    private int maxTextLength;
    private int maxLines;
    private int maxItemIcons;
    private int maxFluidIcons;
    private int maxPolygonPoints;

    @BeforeEach
    void captureConfig() {
        maxObjects = Config.glassesMaxObjects;
        maxTextLength = Config.glassesMaxTextLength;
        maxLines = Config.glassesMaxLines;
        maxItemIcons = Config.glassesMaxItemIcons;
        maxFluidIcons = Config.glassesMaxFluidIcons;
        maxPolygonPoints = Config.glassesMaxPolygonPoints;
    }

    @AfterEach
    void restoreConfig() {
        Config.glassesMaxObjects = maxObjects;
        Config.glassesMaxTextLength = maxTextLength;
        Config.glassesMaxLines = maxLines;
        Config.glassesMaxItemIcons = maxItemIcons;
        Config.glassesMaxFluidIcons = maxFluidIcons;
        Config.glassesMaxPolygonPoints = maxPolygonPoints;
    }

    @Test
    void objectCapErrorTextMatchesAndIsBoundaryExact() throws Exception {
        Config.glassesMaxObjects = 2;
        GlassesSurface surface = new GlassesSurface(1L);

        surface.addText(0, 0, "one", null);
        surface.addText(0, 0, "two", null);
        assertEquals(
            2,
            surface.getAllIds()
                .size());

        LuaException error = assertThrows(LuaException.class, () -> surface.addText(0, 0, "three", null));
        assertEquals("Surface has reached its object limit", error.getMessage());
        assertEquals(
            2,
            surface.getAllIds()
                .size(),
            "a rejected add must not change the surface");
    }

    @Test
    void lineCapErrorTextMatchesAndIsBoundaryExact() throws Exception {
        Config.glassesMaxLines = 2;
        GlassesSurface surface = new GlassesSurface(1L);

        surface.addLine(0, 0, 1, 1, null);
        surface.addLine(2, 2, 3, 3, null);

        LuaException error = assertThrows(LuaException.class, () -> surface.addLine(4, 4, 5, 5, null));
        assertEquals("Surface has reached its line limit", error.getMessage());
        assertEquals(
            2,
            surface.getAllIds()
                .size());
    }

    @Test
    void itemIconCapErrorTextMatchesAndIsBoundaryExact() throws Exception {
        Config.glassesMaxItemIcons = 2;
        GlassesSurface surface = new GlassesSurface(1L);

        surface.addItemIcon(0, 0, "minecraft:stone", null, null);
        surface.addItemIcon(1, 1, "minecraft:dirt", null, null);

        LuaException error = assertThrows(
            LuaException.class,
            () -> surface.addItemIcon(2, 2, "minecraft:gold_ingot", null, null));
        assertEquals("Surface has reached its item-icon limit", error.getMessage());
        assertEquals(
            2,
            surface.getAllIds()
                .size());
    }

    @Test
    void removingAnObjectFreesCapacityForThatType() throws Exception {
        Config.glassesMaxLines = 1;
        GlassesSurface surface = new GlassesSurface(1L);
        LineObject line = surface.addLine(0, 0, 1, 1, null);

        assertThrows(LuaException.class, () -> surface.addLine(2, 2, 3, 3, null));
        assertTrue(surface.remove(line.getId()));
        assertNotNull(surface.addLine(4, 4, 5, 5, null));
    }

    @Test
    void textLengthErrorTextIsSharedByAddTextAndSetText() throws Exception {
        Config.glassesMaxTextLength = 3;
        GlassesSurface surface = new GlassesSurface(1L);

        LuaException addError = assertThrows(LuaException.class, () -> surface.addText(0, 0, "abcd", null));
        assertEquals("Text is longer than 3 characters", addError.getMessage());

        TextObject text = surface.addText(0, 0, "abc", null);
        LuaException setError = assertThrows(LuaException.class, () -> text.setText("abcd"));
        assertEquals("Text is longer than 3 characters", setError.getMessage());
        assertEquals("abc", text.getText());
    }

    @Test
    void positionAndSizeErrorTextsMatch() {
        GlassesSurface surface = new GlassesSurface(1L);

        assertEquals(
            "Position must be finite",
            assertThrows(LuaException.class, () -> surface.addText(Double.NaN, 0, "x", null)).getMessage());
        assertEquals(
            "Position must be finite",
            assertThrows(LuaException.class, () -> surface.addBox(Double.NaN, 0, 1, 1, null)).getMessage());
        assertEquals(
            "Box size must be finite and non-negative",
            assertThrows(LuaException.class, () -> surface.addBox(0, 0, -1, 1, null)).getMessage());
    }

    @Test
    void itemIdErrorTextsMatch() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);

        assertEquals(
            "Item id cannot be empty",
            assertThrows(LuaException.class, () -> surface.addItemIcon(0, 0, "   ", null, null)).getMessage());

        StringBuilder tooLong = new StringBuilder();
        while (tooLong.length() <= 256) {
            tooLong.append('a');
        }
        assertEquals(
            "Item id is too long",
            assertThrows(LuaException.class, () -> surface.addItemIcon(0, 0, tooLong.toString(), null, null))
                .getMessage());

        ItemIconObject icon = surface.addItemIcon(0, 0, "minecraft:stone", null, null);
        assertEquals(
            "Item id cannot be empty",
            assertThrows(LuaException.class, () -> icon.setItem(" ", null)).getMessage());
    }

    @Test
    void itemIdAtTheExactLengthLimitIsAccepted() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        StringBuilder maxLength = new StringBuilder();
        while (maxLength.length() < 256) {
            maxLength.append('a');
        }

        ItemIconObject icon = surface.addItemIcon(0, 0, maxLength.toString(), null, null);
        assertEquals(
            256,
            icon.getItemId()
                .length());
    }

    @Test
    void commonSetterErrorTextsMatch() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        TextObject text = surface.addText(0, 0, "x", null);

        assertEquals(
            "Z must be finite",
            assertThrows(LuaException.class, () -> text.setZ(Double.POSITIVE_INFINITY)).getMessage());
        assertEquals(
            "Opacity must be between 0 and 1",
            assertThrows(LuaException.class, () -> text.setOpacity(-1.0D)).getMessage());
        assertEquals(
            "Anchor must be between 0 and 2",
            assertThrows(LuaException.class, () -> text.setAnchor(0, 3)).getMessage());
    }

    @Test
    void fluidIconCapIsBoundaryExactAndFreesInternalCapacity() throws Exception {
        Config.glassesMaxFluidIcons = 2;
        GlassesSurface surface = new GlassesSurface(1L);
        FluidIconObject first = surface.addFluidIcon(0, 0, 4, 4, "water", null);
        surface.addFluidIcon(1, 1, 4, 4, "lava", null);

        LuaException error = assertThrows(LuaException.class, () -> surface.addFluidIcon(2, 2, 4, 4, "water", null));
        assertEquals("Surface has reached its fluid-icon limit", error.getMessage());

        assertTrue(surface.remove(first.getId()));
        assertNotNull(surface.addFluidIcon(2, 2, 4, 4, "water", null));
    }

    @Test
    void polygonPointCapIsBoundaryExact() throws Exception {
        Config.glassesMaxPolygonPoints = 3;
        GlassesSurface surface = new GlassesSurface(1L);
        assertNotNull(surface.addPolygon(points(3), null));
        assertEquals(
            "Shape has too many points",
            assertThrows(LuaException.class, () -> surface.addPolygon(points(4), null)).getMessage());
    }

    @Test
    void lineStripSegmentsCountTowardTheLineCap() throws Exception {
        Config.glassesMaxLines = 4;
        GlassesSurface surface = new GlassesSurface(1L);
        surface.addLineStrip(points(2), null);
        surface.addGradientLineStrip(points(2), 0xFFFFFF, 0x000000, 0.5);

        LuaException error = assertThrows(LuaException.class, () -> surface.addLineStrip(points(2), null));
        assertEquals("Surface has reached its line limit", error.getMessage());
        assertEquals(
            2,
            surface.getAllIds()
                .size());
    }

    @Test
    void fluidSizeAndIdValidationMatchOtherDrawables() {
        GlassesSurface surface = new GlassesSurface(1L);
        assertEquals(
            "Fluid icon size must be finite and non-negative",
            assertThrows(LuaException.class, () -> surface.addFluidIcon(0, 0, -1, 4, "water", null)).getMessage());
        assertEquals(
            "Fluid icon size must be finite and non-negative",
            assertThrows(LuaException.class, () -> surface.addFluidIcon(0, 0, 4, Double.NaN, "water", null))
                .getMessage());

        StringBuilder tooLong = new StringBuilder();
        while (tooLong.length() <= 256) {
            tooLong.append('a');
        }
        assertEquals(
            "Fluid id is too long",
            assertThrows(LuaException.class, () -> surface.addFluidIcon(0, 0, 4, 4, tooLong.toString(), null))
                .getMessage());
    }

    @Test
    void shapeCoordinatesMustBeFinite() {
        GlassesSurface surface = new GlassesSurface(1L);
        assertEquals(
            "Shape coordinates must be finite",
            assertThrows(LuaException.class, () -> surface.addTriangle(Double.NaN, 0, 2, 0, 0, 2, null)).getMessage());
        assertEquals(
            "Shape coordinates must be finite",
            assertThrows(LuaException.class, () -> surface.addQuad(0, 0, Double.POSITIVE_INFINITY, 0, 2, 2, 0, 2, null))
                .getMessage());
    }

    private static java.util.Map<Object, Object> points(int count) {
        java.util.Map<Object, Object> table = new java.util.LinkedHashMap<>();
        for (int i = 1; i <= count; i++) {
            java.util.Map<Object, Object> point = new java.util.LinkedHashMap<>();
            point.put("x", i);
            point.put("y", i + 1);
            table.put(i, point);
        }
        return table;
    }

}
