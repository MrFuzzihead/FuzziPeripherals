package com.mrfuzzihead.fuzziperipherals.core.generic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.tileentity.TileEntitySign;

import org.junit.jupiter.api.Test;

import dan200.computercraft.api.lua.LuaException;

class SignAdapterTest {

    private final SignAdapter adapter = new SignAdapter();

    @Test
    void readsAndWritesOneBasedLines() throws Exception {
        TileEntitySign sign = new TileEntitySign();
        adapter.setLine(sign, 1, "Hello");
        adapter.setLine(sign, 4, "World");
        assertEquals("Hello", adapter.getLine(sign, 1));
        assertEquals(
            "World",
            adapter.getLines(sign)
                .get(4));
        assertThrows(LuaException.class, () -> adapter.getLine(sign, 0));
        assertThrows(LuaException.class, () -> adapter.setLine(sign, 5, "x"));
    }

    @Test
    void truncatesLongLinesAndSplitsText() throws Exception {
        TileEntitySign sign = new TileEntitySign();
        adapter.setLine(sign, 1, "12345678901234567890");
        assertEquals("123456789012345", sign.signText[0]);

        Map<Integer, String> lines = new LinkedHashMap<>();
        lines.put(1, "A");
        lines.put(2, "B");
        adapter.setLines(sign, lines);
        assertEquals("A\nB\n\n", adapter.getText(sign));

        adapter.setText(sign, "one\ntwo\nthree\nfour\nignored");
        assertTrue(
            adapter.getText(sign)
                .startsWith("one\ntwo\nthree\nfour"));
    }
}
