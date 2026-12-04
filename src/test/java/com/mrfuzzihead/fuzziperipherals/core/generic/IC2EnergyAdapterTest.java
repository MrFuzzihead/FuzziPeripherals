package com.mrfuzzihead.fuzziperipherals.core.generic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;

import ic2.api.energy.tile.IEnergyConductor;
import ic2.api.energy.tile.IEnergySink;
import ic2.api.energy.tile.IEnergySource;
import ic2.api.tile.IEnergyStorage;

class IC2EnergyAdapterTest {

    private final IC2EnergyStorageAdapter storageAdapter = new IC2EnergyStorageAdapter();
    private final IC2EnergySinkAdapter sinkAdapter = new IC2EnergySinkAdapter();
    private final IC2EnergySourceAdapter sourceAdapter = new IC2EnergySourceAdapter();
    private final IC2EnergyConductorAdapter conductorAdapter = new IC2EnergyConductorAdapter();

    @Test
    void readsStorage() {
        IEnergyStorage storage = mock(IEnergyStorage.class);
        when(storage.getCapacity()).thenReturn(400000);
        when(storage.getStored()).thenReturn(120000);
        when(storage.getOutputEnergyUnitsPerTick()).thenReturn(128.0);

        assertEquals(400000, storageAdapter.getEUCapacity(storage));
        assertEquals(120000, storageAdapter.getEUStored(storage));
        assertEquals(128.0, storageAdapter.getEUOutputPerTick(storage));
    }

    @Test
    void readsSink() {
        IEnergySink sink = mock(IEnergySink.class);
        when(sink.getDemandedEnergy()).thenReturn(32.0);
        when(sink.getSinkTier()).thenReturn(2);

        assertEquals(32.0, sinkAdapter.getDemandedEnergy(sink));
        assertEquals(2, sinkAdapter.getEUSinkTier(sink));
    }

    @Test
    void readsSource() {
        IEnergySource source = mock(IEnergySource.class);
        when(source.getOfferedEnergy()).thenReturn(20.0);
        when(source.getSourceTier()).thenReturn(1);

        assertEquals(20.0, sourceAdapter.getOfferedEnergy(source));
        assertEquals(1, sourceAdapter.getEUSourceTier(source));
    }

    @Test
    void readsConductor() {
        IEnergyConductor conductor = mock(IEnergyConductor.class);
        when(conductor.getConductionLoss()).thenReturn(0.2);
        when(conductor.getConductorBreakdownEnergy()).thenReturn(512.0);
        when(conductor.getInsulationBreakdownEnergy()).thenReturn(256.0);
        when(conductor.getInsulationEnergyAbsorption()).thenReturn(128.0);

        assertEquals(0.2, conductorAdapter.getEUConductionLoss(conductor));
        assertEquals(512.0, conductorAdapter.getEUConductorBreakdownEnergy(conductor));
        assertEquals(256.0, conductorAdapter.getEUInsulationBreakdownEnergy(conductor));
        assertEquals(128.0, conductorAdapter.getEUInsulationEnergyAbsorption(conductor));
    }

    @Test
    void exposesStableIdentity() {
        assertEquals(IEnergyStorage.class, storageAdapter.getTargetClass());
        assertEquals(IEnergySink.class, sinkAdapter.getTargetClass());
        assertEquals(IEnergySource.class, sourceAdapter.getTargetClass());
        assertEquals(IEnergyConductor.class, conductorAdapter.getTargetClass());

        assertEquals("fuzziperipherals_generic_energy_ic2_storage", storageAdapter.getSourceId());
        assertEquals("fuzziperipherals_generic_energy_ic2_sink", sinkAdapter.getSourceId());
        assertEquals("fuzziperipherals_generic_energy_ic2_source", sourceAdapter.getSourceId());
        assertEquals("fuzziperipherals_generic_energy_ic2_conductor", conductorAdapter.getSourceId());
    }
}
