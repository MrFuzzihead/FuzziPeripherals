package com.mrfuzzihead.fuzziperipherals.content.railcraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;

import mods.railcraft.common.blocks.machine.TileMultiBlockOven;
import mods.railcraft.common.blocks.machine.alpha.TileAnchorWorld;
import mods.railcraft.common.blocks.machine.alpha.TileRockCrusher;
import mods.railcraft.common.blocks.machine.alpha.TileRollingMachine;
import mods.railcraft.common.blocks.machine.alpha.TileSteamOven;
import mods.railcraft.common.blocks.machine.beta.TileEngine;

class RailcraftMachineAdaptersTest {

    @Test
    void ovenProgressAndBurnStateAreForwarded() {
        TileMultiBlockOven oven = mock(TileMultiBlockOven.class);
        when(oven.isCooking()).thenReturn(true);
        when(oven.isBurning()).thenReturn(true);
        when(oven.getCookTime()).thenReturn(120);
        when(oven.getTotalCookTime()).thenReturn(3600);
        when(oven.getCookProgressScaled(100)).thenReturn(25);
        when(oven.getBurnProgressScaled(100)).thenReturn(50);

        RailcraftOvenAdapter adapter = new RailcraftOvenAdapter();
        assertTrue(adapter.isCooking(oven));
        assertTrue(adapter.isBurning(oven));
        assertEquals(120, adapter.getCookTime(oven));
        assertEquals(3600, adapter.getTotalCookTime(oven));
        assertEquals(25, adapter.getProgress(oven));
        assertEquals(50, adapter.getBurnProgress(oven));
    }

    @Test
    void steamOvenProgressIsForwarded() {
        TileSteamOven oven = mock(TileSteamOven.class);
        when(oven.getCookTime()).thenReturn(40);
        when(oven.getCookProgressScaled(100)).thenReturn(75);
        when(oven.hasFinishedCycle()).thenReturn(true);

        RailcraftSteamOvenAdapter adapter = new RailcraftSteamOvenAdapter();
        assertEquals(40, adapter.getCookTime(oven));
        assertEquals(75, adapter.getProgress(oven));
        assertTrue(adapter.hasFinishedCycle(oven));
    }

    @Test
    void rollingMachineModeAndProgressAreForwarded() {
        TileRollingMachine machine = mock(TileRollingMachine.class);
        machine.useLast = true;
        when(machine.getProgressScaled(100)).thenReturn(30);
        when(machine.getProgress()).thenReturn(12);
        when(machine.canMakeMore()).thenReturn(true);

        RailcraftRollingMachineAdapter adapter = new RailcraftRollingMachineAdapter();
        assertEquals(30, adapter.getProgress(machine));
        assertEquals(12, adapter.getProgressTime(machine));
        assertTrue(adapter.canMakeMore(machine));
        assertTrue(adapter.getUseLast(machine));
        assertFalse(adapter.setUseLast(machine, false));
        assertFalse(machine.useLast);
    }

    @Test
    void rockCrusherProgressIsForwarded() {
        TileRockCrusher crusher = mock(TileRockCrusher.class);
        when(crusher.getProgressScaled(100)).thenReturn(60);
        when(crusher.getProcessTime()).thenReturn(8);

        RailcraftRockCrusherAdapter adapter = new RailcraftRockCrusherAdapter();
        assertEquals(60, adapter.getProgress(crusher));
        assertEquals(8, adapter.getProcessTime(crusher));
        assertTrue(adapter.isCrushing(crusher));
    }

    @Test
    void engineStateIsForwarded() {
        TileEngine engine = mock(TileEngine.class);
        when(engine.getEnergy()).thenReturn(100);
        when(engine.maxEnergy()).thenReturn(1000);
        when(engine.getEnergyLevel()).thenReturn(0.5D);
        when(engine.getCurrentOutput()).thenReturn(20.0F);
        when(engine.getPistonSpeed()).thenReturn(1.5D);
        when(engine.getProgress()).thenReturn(0.25F);
        when(engine.isActive()).thenReturn(true);
        when(engine.isPowered()).thenReturn(false);

        RailcraftEngineAdapter adapter = new RailcraftEngineAdapter();
        assertEquals(100, adapter.getEnergy(engine));
        assertEquals(1000, adapter.getMaxEnergy(engine));
        assertEquals(0.5D, adapter.getEnergyLevel(engine));
        assertEquals(20.0F, adapter.getCurrentOutput(engine));
        assertEquals(1.5D, adapter.getPistonSpeed(engine));
        assertEquals(0.25F, adapter.getProgress(engine));
        assertTrue(adapter.isActive(engine));
        assertFalse(adapter.isPowered(engine));
    }

    @Test
    void anchorStateIsForwarded() {
        TileAnchorWorld anchor = mock(TileAnchorWorld.class);
        when(anchor.getAnchorFuel()).thenReturn(72000L);
        when(anchor.hasFuel()).thenReturn(true);
        when(anchor.hasActiveTicket()).thenReturn(true);
        when(anchor.hasSentinel()).thenReturn(true);
        when(anchor.getMaxSentinelChunks()).thenReturn(9);
        when(anchor.isPowered()).thenReturn(true);

        RailcraftAnchorAdapter adapter = new RailcraftAnchorAdapter();
        assertEquals(72000L, adapter.getAnchorFuel(anchor));
        assertTrue(adapter.hasFuel(anchor));
        assertTrue(adapter.hasActiveTicket(anchor));
        assertTrue(adapter.hasSentinel(anchor));
        assertEquals(9, adapter.getMaxSentinelChunks(anchor));
        assertTrue(adapter.isPowered(anchor));
    }
}
