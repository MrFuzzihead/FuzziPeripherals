package com.mrfuzzihead.fuzziperipherals.core.generic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import net.minecraft.tileentity.TileEntityFurnace;

import org.junit.jupiter.api.Test;

class FurnaceAdapterTest {

    private final FurnaceAdapter adapter = new FurnaceAdapter();

    @Test
    void reportsVanillaFurnaceState() {
        TileEntityFurnace furnace = new TileEntityFurnace();
        furnace.furnaceBurnTime = 40;
        furnace.furnaceCookTime = 100;

        assertTrue(adapter.isRunning(furnace));
        assertEquals(50, adapter.getProgress(furnace));
        Map<Object, Object> progress = adapter.getProgressTime(furnace);
        assertEquals(100, progress.get("current"));
        assertEquals(200, progress.get("total"));
        assertEquals("vanilla_furnace", adapter.getMachineType(furnace));
    }

    @Test
    void progressIsClampedAtBothEnds() {
        TileEntityFurnace furnace = new TileEntityFurnace();
        furnace.furnaceCookTime = -10;
        assertEquals(0, adapter.getProgress(furnace));
        assertFalse(adapter.isRunning(furnace));

        furnace.furnaceCookTime = 1000;
        assertEquals(100, adapter.getProgress(furnace));
    }
}
