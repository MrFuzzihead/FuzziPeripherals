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
