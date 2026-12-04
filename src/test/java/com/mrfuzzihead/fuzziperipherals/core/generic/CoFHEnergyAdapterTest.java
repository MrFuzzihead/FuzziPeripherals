package com.mrfuzzihead.fuzziperipherals.core.generic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import net.minecraftforge.common.util.ForgeDirection;

import org.junit.jupiter.api.Test;

import cofh.api.energy.IEnergyHandler;
import cofh.api.tileentity.IEnergyInfo;

class CoFHEnergyAdapterTest {

    private final CoFHEnergyAdapter adapter = new CoFHEnergyAdapter();

    @Test
    void readsSideAwareStorage() {
        IEnergyHandler handler = mock(IEnergyHandler.class);
        when(handler.getEnergyStored(ForgeDirection.UNKNOWN)).thenReturn(100);
        when(handler.getMaxEnergyStored(ForgeDirection.UNKNOWN)).thenReturn(400);
        when(handler.getEnergyStored(ForgeDirection.VALID_DIRECTIONS[2])).thenReturn(200);
        when(handler.getMaxEnergyStored(ForgeDirection.VALID_DIRECTIONS[2])).thenReturn(500);

        assertEquals(100, adapter.getEnergyStored(handler, null));
        assertEquals(400, adapter.getMaxEnergyStored(handler, null));
        assertEquals(200, adapter.getEnergyStored(handler, 2));
        assertEquals(500, adapter.getMaxEnergyStored(handler, 2));
        assertEquals(100, adapter.getEnergyStored(handler, 99));
    }

    private interface EnergyInfoHandler extends IEnergyHandler, IEnergyInfo {
    }

    @Test
    void readsPerTickInfoWhenAvailable() {
        EnergyInfoHandler info = mock(EnergyInfoHandler.class);
        when(info.getInfoEnergyPerTick()).thenReturn(20);
        when(info.getInfoMaxEnergyPerTick()).thenReturn(80);
        assertEquals(20, adapter.getEnergyPerTick(info));
        assertEquals(80, adapter.getMaxEnergyPerTick(info));

        IEnergyHandler plain = mock(IEnergyHandler.class);
        assertEquals(0, adapter.getEnergyPerTick(plain));
        assertEquals(0, adapter.getMaxEnergyPerTick(plain));
    }

    @Test
    void exposesStableIdentity() {
        assertEquals(IEnergyHandler.class, adapter.getTargetClass());
        assertEquals("fuzziperipherals_generic_energy_cofh", adapter.getSourceId());
    }
}
