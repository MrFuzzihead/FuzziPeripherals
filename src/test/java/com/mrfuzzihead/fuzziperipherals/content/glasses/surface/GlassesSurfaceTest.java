package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;
import com.mrfuzzihead.fuzziperipherals.core.adapter.ScriptObjectWrapper;

import dan200.computercraft.api.lua.ILuaObject;
import dan200.computercraft.api.lua.LuaException;

class GlassesSurfaceTest {

    @Test
    void addsChangesAndRemovesText() throws Exception {
        GlassesSurface surface = new GlassesSurface(123L);
        TextObject text = surface.addText(10, 12, "hello", 0x112233);
        assertEquals(1, text.getId());
        assertEquals(123L, surface.getTerminalId());
        assertEquals(
            1,
            surface.snapshotTexts()
                .size());

        text.setText("changed");
        text.setPosition(20, 22);
        text.setColor(0xFFFFFF);
        assertEquals("changed", text.getText());
        assertEquals(20, text.getX());
        assertEquals(0xFFFFFF, text.getColor());

        assertTrue(surface.remove(text.getId()));
        assertTrue(
            surface.snapshotTexts()
                .isEmpty());
        assertFalse(surface.remove(text.getId()));
    }

    @Test
    void exposesReadOnlyPropertiesAndValidatedSettersToLua() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        TextObject text = surface.addText(1, 2, "before", 0xFFFFFF);
        ILuaObject wrapped = ScriptObjectWrapper.wrap(text);

        assertEquals("before", wrapped.callMethod(null, method(wrapped, "getText"), new Object[0])[0]);
        wrapped.callMethod(null, method(wrapped, "setText"), new Object[] { "after" });
        assertEquals("after", text.getText());
        wrapped.callMethod(null, method(wrapped, "setPosition"), new Object[] { 5, 6 });
        assertEquals(5, text.getX());
        wrapped.callMethod(null, method(wrapped, "setVisible"), new Object[] { false });
        assertFalse(text.getVisible());
    }

    @Test
    void enforcesObjectAndTextCaps() throws Exception {
        int oldObjects = Config.glassesMaxObjects;
        int oldText = Config.glassesMaxTextLength;
        try {
            Config.glassesMaxObjects = 1;
            Config.glassesMaxTextLength = 3;
            GlassesSurface surface = new GlassesSurface(1L);
            assertThrows(LuaException.class, () -> surface.addText(0, 0, "toolong", null));
            surface.addText(0, 0, "abc", null);
            assertThrows(LuaException.class, () -> surface.addText(1, 1, "x", null));
        } finally {
            Config.glassesMaxObjects = oldObjects;
            Config.glassesMaxTextLength = oldText;
        }
    }

    @Test
    void setTextEnforcesCapAndKeepsTheOldValue() throws Exception {
        int oldText = Config.glassesMaxTextLength;
        try {
            GlassesSurface surface = new GlassesSurface(1L);
            TextObject text = surface.addText(0, 0, "abc", null);
            Config.glassesMaxTextLength = 3;
            assertThrows(LuaException.class, () -> text.setText("abcd"));
            assertEquals("abc", text.getText());

            text.setText(null);
            assertEquals("", text.getText());
        } finally {
            Config.glassesMaxTextLength = oldText;
        }
    }

    @Test
    void setPositionRejectsNonFiniteValues() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        TextObject text = surface.addText(1, 2, "x", null);

        assertThrows(LuaException.class, () -> text.setPosition(Double.NaN, 0));
        assertThrows(LuaException.class, () -> text.setPosition(0, Double.NaN));
        assertThrows(LuaException.class, () -> text.setPosition(Double.POSITIVE_INFINITY, 0));
        assertThrows(LuaException.class, () -> text.setPosition(0, Double.NEGATIVE_INFINITY));
        assertEquals(1, text.getX());
        assertEquals(2, text.getY());
    }

    @Test
    void setColorMasksToRgb() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        TextObject text = surface.addText(0, 0, "x", null);

        text.setColor(0xFF123456);
        assertEquals(0x123456, text.getColor());
        text.setColor(-1);
        assertEquals(0xFFFFFF, text.getColor());
    }

    @Test
    void deleteRemovesTheObjectFromTheSurface() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        TextObject first = surface.addText(0, 0, "one", null);
        TextObject second = surface.addText(1, 1, "two", null);

        first.delete();
        assertEquals(
            1,
            surface.snapshotTexts()
                .size());
        assertEquals(
            second.getId(),
            surface.snapshotTexts()
                .get(0).id);
        assertFalse(surface.remove(first.getId()));
    }

    @Test
    void clearRemovesAllObjects() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        surface.addText(0, 0, "one", null);
        surface.addText(1, 1, "two", null);

        surface.clear();
        assertTrue(
            surface.snapshotTexts()
                .isEmpty());
    }

    @Test
    void mutationsMarkTheSurfaceDirty() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        TextObject text = surface.addText(0, 0, "one", null);
        assertTrue(surface.isDirty());

        surface.markClean();
        assertFalse(surface.isDirty());

        text.setVisible(false);
        assertTrue(surface.isDirty());

        surface.markClean();
        text.setColor(0x00FF00);
        assertTrue(surface.isDirty());

        surface.markClean();
        text.setPosition(3, 4);
        assertTrue(surface.isDirty());
    }

    @Test
    void wrapperExposesGettersAndColorSetter() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        TextObject text = surface.addText(1, 2, "before", 0x112233);
        ILuaObject wrapped = ScriptObjectWrapper.wrap(text);

        assertEquals(text.getId(), wrapped.callMethod(null, method(wrapped, "getId"), new Object[0])[0]);
        assertEquals(0x112233, wrapped.callMethod(null, method(wrapped, "getColor"), new Object[0])[0]);
        assertEquals(true, wrapped.callMethod(null, method(wrapped, "getVisible"), new Object[0])[0]);
        assertEquals(1.0F, wrapped.callMethod(null, method(wrapped, "getX"), new Object[0])[0]);
        assertEquals(2.0F, wrapped.callMethod(null, method(wrapped, "getY"), new Object[0])[0]);

        wrapped.callMethod(null, method(wrapped, "setColor"), new Object[] { 0xFF445566 });
        assertEquals(0x445566, text.getColor());
        assertThrows(
            LuaException.class,
            () -> wrapped.callMethod(null, method(wrapped, "setPosition"), new Object[] { Double.NaN, 0 }));
    }

    private static int method(ILuaObject object, String name) {
        String[] names = object.getMethodNames();
        for (int i = 0; i < names.length; i++) {
            if (name.equals(names[i])) {
                return i;
            }
        }
        throw new AssertionError("Missing method " + name);
    }

    @Test
    void terminalIdIsBase36Stable() {
        long id = TerminalId.random();
        assertTrue(id > 0L);
        assertEquals(TerminalId.format(id), TerminalId.format(id));
        assertNotNull(TerminalId.format(id));
    }
}
