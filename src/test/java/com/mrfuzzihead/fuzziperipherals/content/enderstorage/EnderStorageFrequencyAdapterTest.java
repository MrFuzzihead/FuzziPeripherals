package com.mrfuzzihead.fuzziperipherals.content.enderstorage;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import codechicken.enderstorage.api.AbstractEnderStorage;
import codechicken.enderstorage.common.TileFrequencyOwner;
import dan200.computercraft.api.lua.LuaException;

class EnderStorageFrequencyAdapterTest {

    private final EnderStorageFrequencyAdapter adapter = new EnderStorageFrequencyAdapter();

    @Test
    void readsAndWritesFrequencyAndColors() throws Exception {
        TestOwner owner = new TestOwner();
        owner.freq = 0x123;
        assertEquals(0x123, adapter.getFrequency(owner));
        assertArrayEquals(new int[] { 2, 4, 8 }, adapter.getColors(owner));
        assertArrayEquals(new String[] { "orange", "magenta", "light_blue" }, adapter.getColorNames(owner));

        assertTrue(adapter.setFrequency(owner, 0xABC));
        assertEquals(0xABC, owner.freq);
        assertTrue(adapter.setColors(owner, 2, 4, 8));
        assertEquals(0x123, owner.freq);
        assertTrue(adapter.setColorNames(owner, "orange", "magenta", "light_blue"));
        assertEquals(0x123, owner.freq);
    }

    @Test
    void rejectsInvalidFrequenciesColorsAndNames() {
        TestOwner owner = new TestOwner();
        assertThrows(LuaException.class, () -> adapter.setFrequency(owner, -1));
        assertThrows(LuaException.class, () -> adapter.setFrequency(owner, 0x1000));
        assertThrows(LuaException.class, () -> adapter.setColors(owner, 3, 2, 1));
        assertThrows(LuaException.class, () -> adapter.setColorNames(owner, "not_a_color", "red", "blue"));
        assertThrows(LuaException.class, () -> EnderStorageFrequencyAdapter.colorIndex(0));
        assertThrows(LuaException.class, () -> EnderStorageFrequencyAdapter.colorIndex("unknown"));
    }

    private static final class TestOwner extends TileFrequencyOwner {

        @Override
        public void setFreq(int frequency) {
            this.freq = frequency;
        }

        @Override
        public void reloadStorage() {}

        @Override
        public AbstractEnderStorage getStorage() {
            return null;
        }
    }
}
