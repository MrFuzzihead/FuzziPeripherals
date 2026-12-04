package com.mrfuzzihead.fuzziperipherals.core.generic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Map;

import net.minecraft.tileentity.TileEntityBrewingStand;

import org.junit.jupiter.api.Test;

class BrewingStandAdapterTest {

    private final BrewingStandAdapter adapter = new BrewingStandAdapter();

    @Test
    void reportsBrewingStateAndProgress() {
        TileEntityBrewingStand stand = mock(TileEntityBrewingStand.class);
        when(stand.getBrewTime()).thenReturn(200);
        assertTrue(adapter.isRunning(stand));
        assertEquals(50, adapter.getProgress(stand));
        assertEquals(200, adapter.getBrewTime(stand));

        Map<Object, Object> time = adapter.getProgressTime(stand);
        assertEquals(200, time.get("current"));
        assertEquals(400, time.get("total"));
        assertEquals(200, time.get("brewTime"));
    }

    @Test
    void progressIsClampedAndIdleIsNotRunning() {
        TileEntityBrewingStand stand = mock(TileEntityBrewingStand.class);
        when(stand.getBrewTime()).thenReturn(0);
        assertFalse(adapter.isRunning(stand));
        assertEquals(100, adapter.getProgress(stand));

        when(stand.getBrewTime()).thenReturn(400);
        assertEquals(0, adapter.getProgress(stand));

        when(stand.getBrewTime()).thenReturn(-1);
        assertEquals(100, adapter.getProgress(stand));
        assertEquals(0, adapter.getBrewTime(stand));
    }

    @Test
    void identifiesTheBrewingMachine() {
        TileEntityBrewingStand stand = mock(TileEntityBrewingStand.class);
        assertEquals("vanilla_brewing_stand", adapter.getMachineType(stand));
        assertEquals(TileEntityBrewingStand.class, adapter.getTargetClass());
        assertEquals("fuzziperipherals_generic_machine_brewing", adapter.getSourceId());
    }
}
