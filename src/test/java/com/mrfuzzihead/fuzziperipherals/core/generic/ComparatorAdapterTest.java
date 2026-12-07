package com.mrfuzzihead.fuzziperipherals.core.generic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.tileentity.TileEntityComparator;

import org.junit.jupiter.api.Test;

class ComparatorAdapterTest {

    private final ComparatorAdapter adapter = new ComparatorAdapter();

    @Test
    void clampsTheOutputSignal() {
        TileEntityComparator comparator = new TileEntityComparator();
        assertTrue(adapter.setOutputSignal(comparator, 20));
        assertEquals(15, adapter.getOutputSignal(comparator));
        adapter.setOutputSignal(comparator, -4);
        assertEquals(0, adapter.getOutputSignal(comparator));
    }
}
