package com.mrfuzzihead.fuzziperipherals.content.ic2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;

import ic2.api.reactor.IReactor;
import ic2.api.reactor.IReactorChamber;

class IC2ReactorAdapterTest {

    private final IC2ReactorAdapter adapter = new IC2ReactorAdapter();
    private final IC2ReactorChamberAdapter chamberAdapter = new IC2ReactorChamberAdapter();

    @Test
    void reactorStateIsReadOnlyAndStable() {
        IReactor reactor = mock(IReactor.class);
        when(reactor.getHeat()).thenReturn(1200);
        when(reactor.getMaxHeat()).thenReturn(10000);
        when(reactor.getReactorEUEnergyOutput()).thenReturn(20.0D);
        when(reactor.getHeatEffectModifier()).thenReturn(1.5F);
        when(reactor.isFluidCooled()).thenReturn(true);
        when(reactor.getTickRate()).thenReturn(1);

        assertEquals(1200, adapter.getHeat(reactor));
        assertEquals(10000, adapter.getMaxHeat(reactor));
        assertEquals(20.0D, adapter.getEUOutput(reactor));
        assertTrue(adapter.isActive(reactor));
        assertEquals(1.5F, adapter.getHeatEffectModifier(reactor));
        assertTrue(adapter.isFluidCooled(reactor));
        assertEquals(1, adapter.getTickRate(reactor));
    }

    @Test
    void reactorChamberDelegatesToItsReactor() {
        IReactor reactor = mock(IReactor.class);
        IReactorChamber chamber = mock(IReactorChamber.class);
        when(chamber.getReactor()).thenReturn(reactor);
        when(reactor.getHeat()).thenReturn(50);
        when(reactor.getReactorEUEnergyOutput()).thenReturn(3.0D);

        assertTrue(chamberAdapter.isValid(chamber));
        assertEquals(50, chamberAdapter.getHeat(chamber));
        assertEquals(3.0D, chamberAdapter.getEUOutput(chamber));
        assertTrue(chamberAdapter.isActive(chamber));
    }

    @Test
    void disconnectedChamberIsSafe() {
        IReactorChamber chamber = mock(IReactorChamber.class);

        assertFalse(chamberAdapter.isValid(chamber));
        assertEquals(0, chamberAdapter.getHeat(chamber));
        assertEquals(0, chamberAdapter.getMaxHeat(chamber));
        assertEquals(0.0D, chamberAdapter.getEUOutput(chamber));
        assertFalse(chamberAdapter.isActive(chamber));
    }
}
