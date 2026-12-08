package com.mrfuzzihead.fuzziperipherals.content.ic2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import net.minecraftforge.common.util.ForgeDirection;

import org.junit.jupiter.api.Test;

import ic2.api.energy.tile.IHeatSource;
import ic2.api.energy.tile.IKineticSource;

class IC2SourceAdaptersTest {

    @Test
    void heatSourceExposesBothNames() {
        IHeatSource source = mock(IHeatSource.class);
        when(source.maxrequestHeatTick(ForgeDirection.NORTH)).thenReturn(12);

        assertEquals(12, new IC2HeatSourceAdapter().getMaxHeat(source, ForgeDirection.NORTH));
        assertEquals(12, new IC2HeatSourceAdapter().getMaxKineticEnergy(source, ForgeDirection.NORTH));
    }

    @Test
    void kineticSourceExposesItsLimit() {
        IKineticSource source = mock(IKineticSource.class);
        when(source.maxrequestkineticenergyTick(ForgeDirection.UP)).thenReturn(24);

        assertEquals(24, new IC2KineticSourceAdapter().getMaxKineticEnergy(source, ForgeDirection.UP));
    }
}
