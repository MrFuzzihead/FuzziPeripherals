package com.mrfuzzihead.fuzziperipherals.content.ic2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;

import ic2.core.block.machine.tileentity.TileEntityBlastFurnace;
import ic2.core.block.machine.tileentity.TileEntityInduction;
import ic2.core.block.machine.tileentity.TileEntityMatter;

class IC2NonStandardMachineAdapterTest {

    @Test
    void inductionProgressAndHeatAreExposed() {
        TileEntityInduction machine = mock(TileEntityInduction.class);
        machine.progress = 50;
        machine.heat = 100;
        when(machine.gaugeProgressScaled(100)).thenReturn(25);

        IC2MachineAdapter adapter = new IC2MachineAdapter();
        assertTrue(adapter.isRunning(machine));
        assertEquals(25.0D, adapter.getProgress(machine));
        assertEquals(100, adapter.getHeat(machine));
        assertEquals(TileEntityInduction.maxHeat, adapter.getMaxHeat(machine));
    }

    @Test
    void blastFurnaceStateIsExposed() {
        TileEntityBlastFurnace furnace = mock(TileEntityBlastFurnace.class);
        furnace.progress = 10;
        furnace.heat = 200;
        when(furnace.getprogresspercent()).thenReturn(30);
        when(furnace.isHot()).thenReturn(true);

        IC2BlastFurnaceAdapter adapter = new IC2BlastFurnaceAdapter();
        assertTrue(adapter.isRunning(furnace));
        assertEquals(30, adapter.getProgress(furnace));
        assertEquals(200, adapter.getHeat(furnace));
        assertTrue(adapter.isHot(furnace));
    }

    @Test
    void massFabricatorProgressUsesStoredEnergy() {
        TileEntityMatter machine = mock(TileEntityMatter.class);
        machine.energy = 250.0D;
        machine.maxEnergy = 1000;

        assertTrue(new IC2MachineAdapter().isRunning(machine));
        assertEquals(25.0D, new IC2MachineAdapter().getProgress(machine));
    }

    @Test
    void idleBlastFurnaceIsNotRunning() {
        TileEntityBlastFurnace furnace = mock(TileEntityBlastFurnace.class);

        assertFalse(new IC2BlastFurnaceAdapter().isRunning(furnace));
    }
}
