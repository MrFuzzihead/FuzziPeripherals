package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;

import dan200.computercraft.api.lua.LuaException;

class GlassesTypedSurfaceTest {

    private int maxObjects;
    private int maxTextLength;
    private int maxLines;
    private int maxItemIcons;

    @BeforeEach
    void captureConfig() {
        maxObjects = Config.glassesMaxObjects;
        maxTextLength = Config.glassesMaxTextLength;
        maxLines = Config.glassesMaxLines;
        maxItemIcons = Config.glassesMaxItemIcons;
    }

    @AfterEach
    void restoreConfig() {
        Config.glassesMaxObjects = maxObjects;
        Config.glassesMaxTextLength = maxTextLength;
        Config.glassesMaxLines = maxLines;
        Config.glassesMaxItemIcons = maxItemIcons;
    }

    @Test
    void addsEveryTypeWithStableIdsAndInsertionOrder() throws Exception {
        GlassesSurface surface = new GlassesSurface(11L);
        TextObject text = surface.addText(1, 2, "hello", 0x112233);
        BoxObject box = surface.addBox(3, 4, 5, 6, 0x445566);
        LineObject line = surface.addLine(7, 8, 9, 10, 0x778899);
        ItemIconObject icon = surface.addItemIcon(11, 12, "minecraft:stone", 3, 0xAABBCC);

        assertEquals(1, text.getId());
        assertEquals(2, box.getId());
        assertEquals(3, line.getId());
        assertEquals(4, icon.getId());
        assertEquals(Arrays.asList(1, 2, 3, 4), surface.getAllIds());
        assertSame(text, surface.getById(1));
        assertSame(box, surface.getById(2));
        assertSame(line, surface.getById(3));
        assertSame(icon, surface.getById(4));
        assertNull(surface.getById(99));
        assertEquals(
            4,
            surface.getObjects()
                .size());
        assertEquals(
            4,
            surface.snapshotObjects()
                .size());
    }

    @Test
    void commonPropertiesPopulateTypedEntries() throws Exception {
        GlassesSurface surface = new GlassesSurface(11L);
        BoxObject box = surface.addBox(1, 2, 3, 4, null);
        box.setZ(12.5D);
        box.setVisible(false);
        box.setColor(0xFF00FF11);
        box.setOpacity(0.25D);
        box.setAnchor(2, 0);

        GlassesObjectEntry entry = box.toEntry();
        assertEquals(GlassesObjectEntry.BOX, entry.type);
        assertEquals(box.getId(), entry.id);
        assertEquals(12.5F, entry.z, 0.0001F);
        assertFalse(entry.visible);
        assertEquals(0x00FF11, entry.color);
        assertEquals(0.25F, entry.opacity, 0.0001F);
        assertEquals(2, entry.anchorX);
        assertEquals(0, entry.anchorY);
        assertEquals(1.0F, entry.x, 0.0001F);
        assertEquals(2.0F, entry.y, 0.0001F);
        assertEquals(3.0F, entry.width, 0.0001F);
        assertEquals(4.0F, entry.height, 0.0001F);
        assertNull(entry.text);
        assertNull(entry.itemId);
        assertEquals(0, entry.damage);
    }

    @Test
    void defaultsMatchTheDocumentedDrawableDefaults() throws Exception {
        GlassesSurface surface = new GlassesSurface(11L);
        TextObject text = surface.addText(0, 0, "x", null);

        assertEquals(0.0F, text.getZ(), 0.0001F);
        assertTrue(text.getVisible());
        assertEquals(0xFFFFFF, text.getColor());
        assertEquals(1.0F, text.getOpacity(), 0.0001F);
        assertEquals(0, text.getAnchorX());
        assertEquals(0, text.getAnchorY());
        assertEquals(GlassesObjectEntry.TEXT, text.getType());
    }

    @Test
    void typeSpecificSettersUpdateTheirEntries() throws Exception {
        GlassesSurface surface = new GlassesSurface(11L);
        TextObject text = surface.addText(1, 2, "one", null);
        BoxObject box = surface.addBox(3, 4, 5, 6, null);
        LineObject line = surface.addLine(7, 8, 9, 10, null);
        ItemIconObject icon = surface.addItemIcon(11, 12, "minecraft:stone", 1, null);

        text.setText("two");
        text.setPosition(13, 14);
        box.setPosition(15, 16);
        box.setSize(17, 18);
        line.setStart(19, 20);
        line.setEnd(21, 22);
        icon.setPosition(23, 24);
        icon.setItem("minecraft:dirt", 7);

        GlassesObjectEntry textEntry = text.toEntry();
        assertEquals("two", textEntry.text);
        assertEquals(13.0F, textEntry.x, 0.0001F);
        assertEquals(14.0F, textEntry.y, 0.0001F);
        assertEquals(0.0F, textEntry.width, 0.0001F);

        GlassesObjectEntry boxEntry = box.toEntry();
        assertEquals(15.0F, boxEntry.x, 0.0001F);
        assertEquals(16.0F, boxEntry.y, 0.0001F);
        assertEquals(17.0F, boxEntry.width, 0.0001F);
        assertEquals(18.0F, boxEntry.height, 0.0001F);

        GlassesObjectEntry lineEntry = line.toEntry();
        assertEquals(19.0F, lineEntry.x, 0.0001F);
        assertEquals(20.0F, lineEntry.y, 0.0001F);
        assertEquals(21.0F, lineEntry.x2, 0.0001F);
        assertEquals(22.0F, lineEntry.y2, 0.0001F);

        GlassesObjectEntry iconEntry = icon.toEntry();
        assertEquals(23.0F, iconEntry.x, 0.0001F);
        assertEquals(24.0F, iconEntry.y, 0.0001F);
        assertEquals("minecraft:dirt", iconEntry.itemId);
        assertEquals(7, iconEntry.damage);
    }

    @Test
    void addTextRejectsNonFinitePositionsAndKeepsSurfaceEmpty() {
        GlassesSurface surface = new GlassesSurface(11L);

        assertThrows(LuaException.class, () -> surface.addText(Double.NaN, 0, "x", null));
        assertThrows(LuaException.class, () -> surface.addText(0, Double.NaN, "x", null));
        assertThrows(LuaException.class, () -> surface.addText(Double.POSITIVE_INFINITY, 0, "x", null));
        assertThrows(LuaException.class, () -> surface.addText(0, Double.NEGATIVE_INFINITY, "x", null));
        assertTrue(
            surface.getAllIds()
                .isEmpty());
    }

    @Test
    void addBoxRejectsInvalidSizesAndPositions() {
        GlassesSurface surface = new GlassesSurface(11L);

        assertThrows(LuaException.class, () -> surface.addBox(Double.NaN, 0, 1, 1, null));
        assertThrows(LuaException.class, () -> surface.addBox(0, 0, -1, 1, null));
        assertThrows(LuaException.class, () -> surface.addBox(0, 0, 1, -1, null));
        assertThrows(LuaException.class, () -> surface.addBox(0, 0, Double.NaN, 1, null));
        assertThrows(LuaException.class, () -> surface.addBox(0, 0, 1, Double.POSITIVE_INFINITY, null));
        assertTrue(
            surface.getAllIds()
                .isEmpty());
    }

    @Test
    void addLineRejectsNonFiniteEndpoints() {
        GlassesSurface surface = new GlassesSurface(11L);

        assertThrows(LuaException.class, () -> surface.addLine(Double.NaN, 0, 1, 1, null));
        assertThrows(LuaException.class, () -> surface.addLine(0, 0, 1, Double.NaN, null));
        assertThrows(LuaException.class, () -> surface.addLine(0, 0, Double.POSITIVE_INFINITY, 1, null));
        assertTrue(
            surface.getAllIds()
                .isEmpty());
    }

    @Test
    void addItemIconRejectsInvalidPositionAndEmptyId() {
        GlassesSurface surface = new GlassesSurface(11L);

        assertThrows(LuaException.class, () -> surface.addItemIcon(Double.NaN, 0, "minecraft:stone", null, null));
        assertThrows(LuaException.class, () -> surface.addItemIcon(0, 0, null, null, null));
        assertThrows(LuaException.class, () -> surface.addItemIcon(0, 0, "", null, null));
        assertThrows(LuaException.class, () -> surface.addItemIcon(0, 0, "   ", null, null));
        assertTrue(
            surface.getAllIds()
                .isEmpty());
    }

    @Test
    void itemIconNormalizesIdAndDamage() throws Exception {
        GlassesSurface surface = new GlassesSurface(11L);
        ItemIconObject icon = surface.addItemIcon(1, 2, "  minecraft:stone  ", -5, null);

        assertEquals("minecraft:stone", icon.getItemId());
        assertEquals(0, icon.getDamage());

        icon.setItem("minecraft:dirt", null);
        assertEquals(0, icon.getDamage());
        icon.setItem("minecraft:dirt", -9);
        assertEquals(0, icon.getDamage());
        icon.setItem(" minecraft:gold_ingot ", 4);
        assertEquals("minecraft:gold_ingot", icon.getItemId());
        assertEquals(4, icon.getDamage());
        assertThrows(LuaException.class, () -> icon.setItem("", null));
        assertThrows(LuaException.class, () -> icon.setItem(null, null));
        assertEquals("minecraft:gold_ingot", icon.getItemId(), "a rejected setItem must keep the old values");
    }

    @Test
    void setPositionAndSizeRejectNonFiniteValuesAndKeepOldValues() throws Exception {
        GlassesSurface surface = new GlassesSurface(11L);
        BoxObject box = surface.addBox(1, 2, 3, 4, null);
        LineObject line = surface.addLine(5, 6, 7, 8, null);
        ItemIconObject icon = surface.addItemIcon(9, 10, "minecraft:stone", null, null);

        assertThrows(LuaException.class, () -> box.setPosition(Double.NaN, 0));
        assertThrows(LuaException.class, () -> box.setSize(-1, 1));
        assertThrows(LuaException.class, () -> line.setStart(0, Double.NaN));
        assertThrows(LuaException.class, () -> line.setEnd(Double.POSITIVE_INFINITY, 0));
        assertThrows(LuaException.class, () -> icon.setPosition(0, Double.NEGATIVE_INFINITY));

        assertEquals(1.0F, box.getX(), 0.0001F);
        assertEquals(2.0F, box.getY(), 0.0001F);
        assertEquals(3.0F, box.getWidth(), 0.0001F);
        assertEquals(4.0F, box.getHeight(), 0.0001F);
        assertEquals(5.0F, line.getX(), 0.0001F);
        assertEquals(6.0F, line.getY(), 0.0001F);
        assertEquals(7.0F, line.getX2(), 0.0001F);
        assertEquals(8.0F, line.getY2(), 0.0001F);
        assertEquals(9.0F, icon.getX(), 0.0001F);
        assertEquals(10.0F, icon.getY(), 0.0001F);
    }

    @Test
    void setTextRejectsTextOverCapAndAcceptsNullAsEmpty() throws Exception {
        Config.glassesMaxTextLength = 3;
        GlassesSurface surface = new GlassesSurface(11L);
        TextObject text = surface.addText(0, 0, "abc", null);

        assertThrows(LuaException.class, () -> text.setText("abcd"));
        assertEquals("abc", text.getText());

        text.setText(null);
        assertEquals("", text.getText());
    }

    @Test
    void addTextRejectsTextOverCapAndKeepsSurfaceEmpty() throws Exception {
        Config.glassesMaxTextLength = 3;
        GlassesSurface surface = new GlassesSurface(11L);

        assertThrows(LuaException.class, () -> surface.addText(0, 0, "abcd", null));
        assertTrue(
            surface.getAllIds()
                .isEmpty());

        assertNotNull(surface.addText(0, 0, "abc", null));
        assertEquals(
            1,
            surface.getAllIds()
                .size());
    }

    @Test
    void setZClampsAndRejectsNonFiniteValues() throws Exception {
        GlassesSurface surface = new GlassesSurface(11L);
        TextObject text = surface.addText(0, 0, "x", null);

        text.setZ(99999.0D);
        assertEquals(32768.0F, text.getZ(), 0.0001F);
        text.setZ(-99999.0D);
        assertEquals(-32768.0F, text.getZ(), 0.0001F);
        text.setZ(12.25D);
        assertEquals(12.25F, text.getZ(), 0.0001F);

        assertThrows(LuaException.class, () -> text.setZ(Double.NaN));
        assertThrows(LuaException.class, () -> text.setZ(Double.POSITIVE_INFINITY));
        assertEquals(12.25F, text.getZ(), 0.0001F);
    }

    @Test
    void setOpacityRejectsOutOfRangeAndNonFiniteValues() throws Exception {
        GlassesSurface surface = new GlassesSurface(11L);
        TextObject text = surface.addText(0, 0, "x", null);

        text.setOpacity(0.0D);
        assertEquals(0.0F, text.getOpacity(), 0.0001F);
        text.setOpacity(1.0D);
        assertEquals(1.0F, text.getOpacity(), 0.0001F);

        assertThrows(LuaException.class, () -> text.setOpacity(-0.01D));
        assertThrows(LuaException.class, () -> text.setOpacity(1.01D));
        assertThrows(LuaException.class, () -> text.setOpacity(Double.NaN));
        assertThrows(LuaException.class, () -> text.setOpacity(Double.POSITIVE_INFINITY));
        assertEquals(1.0F, text.getOpacity(), 0.0001F);
    }

    @Test
    void setAnchorRejectsOutOfRangeValues() throws Exception {
        GlassesSurface surface = new GlassesSurface(11L);
        TextObject text = surface.addText(0, 0, "x", null);

        text.setAnchor(1, 2);
        assertEquals(1, text.getAnchorX());
        assertEquals(2, text.getAnchorY());

        assertThrows(LuaException.class, () -> text.setAnchor(-1, 0));
        assertThrows(LuaException.class, () -> text.setAnchor(3, 0));
        assertThrows(LuaException.class, () -> text.setAnchor(0, -1));
        assertThrows(LuaException.class, () -> text.setAnchor(0, 3));
        assertEquals(1, text.getAnchorX());
        assertEquals(2, text.getAnchorY());
    }

    @Test
    void objectCapAppliesToEveryAdder() {
        Config.glassesMaxObjects = 0;
        GlassesSurface surface = new GlassesSurface(11L);

        assertThrows(LuaException.class, () -> surface.addText(0, 0, "x", null));
        assertThrows(LuaException.class, () -> surface.addBox(0, 0, 1, 1, null));
        assertThrows(LuaException.class, () -> surface.addLine(0, 0, 1, 1, null));
        assertThrows(LuaException.class, () -> surface.addItemIcon(0, 0, "minecraft:stone", null, null));
        assertTrue(
            surface.getAllIds()
                .isEmpty());
    }

    @Test
    void lineCapOnlyLimitsLines() throws Exception {
        Config.glassesMaxLines = 1;
        GlassesSurface surface = new GlassesSurface(11L);

        surface.addLine(0, 0, 1, 1, null);
        assertThrows(LuaException.class, () -> surface.addLine(2, 2, 3, 3, null));
        assertNotNull(surface.addText(0, 0, "still allowed", null));
        assertNotNull(surface.addBox(0, 0, 1, 1, null));
        assertNotNull(surface.addItemIcon(0, 0, "minecraft:stone", null, null));
        assertEquals(
            4,
            surface.getAllIds()
                .size());
    }

    @Test
    void itemIconCapOnlyLimitsIcons() throws Exception {
        Config.glassesMaxItemIcons = 1;
        GlassesSurface surface = new GlassesSurface(11L);

        surface.addItemIcon(0, 0, "minecraft:stone", null, null);
        assertThrows(LuaException.class, () -> surface.addItemIcon(1, 1, "minecraft:dirt", null, null));
        assertNotNull(surface.addText(0, 0, "still allowed", null));
        assertNotNull(surface.addBox(0, 0, 1, 1, null));
        assertNotNull(surface.addLine(0, 0, 1, 1, null));
        assertEquals(
            4,
            surface.getAllIds()
                .size());
    }

    @Test
    void deleteAndRemoveDropObjects() throws Exception {
        GlassesSurface surface = new GlassesSurface(11L);
        TextObject first = surface.addText(0, 0, "one", null);
        BoxObject second = surface.addBox(1, 1, 2, 2, null);

        first.delete();
        assertEquals(Collections.singletonList(second.getId()), surface.getAllIds());
        assertEquals(
            1,
            surface.snapshotObjects()
                .size());
        assertFalse(surface.remove(first.getId()));
        assertTrue(surface.remove(second.getId()));
        assertTrue(
            surface.snapshotObjects()
                .isEmpty());
    }

    @Test
    void clearDropsAllObjectsAndNeverReusesIds() throws Exception {
        GlassesSurface surface = new GlassesSurface(11L);
        surface.addText(0, 0, "one", null);
        surface.addText(1, 1, "two", null);

        surface.clear();
        assertTrue(
            surface.getAllIds()
                .isEmpty());
        assertTrue(
            surface.getObjects()
                .isEmpty());
        assertTrue(
            surface.snapshotObjects()
                .isEmpty());

        TextObject next = surface.addText(2, 2, "three", null);
        assertEquals(3, next.getId());
    }

    @Test
    void privateSurfaceCarriesTypeOwnerAndTerminalId() {
        UUID owner = UUID.randomUUID();
        GlassesSurface surface = new GlassesSurface(99L, GlassesSurfaceType.PRIVATE, owner);

        assertEquals(99L, surface.getTerminalId());
        assertEquals(GlassesSurfaceType.PRIVATE, surface.getType());
        assertEquals(owner, surface.getOwner());
        assertEquals("private", surface.scriptGetType());
    }

    @Test
    void nullSurfaceTypeBecomesGlobalAndGlobalHasNoOwner() {
        GlassesSurface surface = new GlassesSurface(99L, null, null);

        assertEquals(GlassesSurfaceType.GLOBAL, surface.getType());
        assertNull(surface.getOwner());
        assertEquals("global", surface.scriptGetType());
    }

    @Test
    void snapshotTextsOnlyContainsTextObjects() throws Exception {
        GlassesSurface surface = new GlassesSurface(11L);
        TextObject first = surface.addText(1, 2, "one", 0x112233);
        surface.addBox(3, 4, 5, 6, null);
        TextObject second = surface.addText(7, 8, "two", 0x445566);

        List<GlassesTextEntry> texts = surface.snapshotTexts();
        assertEquals(2, texts.size());
        assertEquals(first.getId(), texts.get(0).id);
        assertEquals("one", texts.get(0).text);
        assertEquals(7.0F, texts.get(1).x, 0.0001F);
        assertEquals(8.0F, texts.get(1).y, 0.0001F);
        assertEquals(second.getId(), texts.get(1).id);
    }

    @Test
    void mutationsMarkTheSurfaceDirty() throws Exception {
        GlassesSurface surface = new GlassesSurface(11L);
        TextObject text = surface.addText(0, 0, "one", null);
        assertTrue(surface.isDirty());

        surface.markClean();
        text.setZ(1);
        assertTrue(surface.isDirty());

        surface.markClean();
        text.setOpacity(0.5D);
        assertTrue(surface.isDirty());

        surface.markClean();
        text.setAnchor(1, 1);
        assertTrue(surface.isDirty());

        surface.markClean();
        text.setText("two");
        assertTrue(surface.isDirty());

        surface.markClean();
        surface.remove(text.getId());
        assertTrue(surface.isDirty());
    }
}
