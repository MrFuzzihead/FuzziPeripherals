package com.mrfuzzihead.fuzziperipherals.core.generic;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.tileentity.TileEntityBeacon;

import org.junit.jupiter.api.Test;

class BeaconAdapterTest {

    private final BeaconAdapter adapter = new BeaconAdapter();

    @Test
    void readsBeaconEffectsAndLevels() {
        TileEntityBeacon beacon = new TileEntityBeacon();
        beacon.func_146005_c(4);
        beacon.setPrimaryEffect(1);
        beacon.setSecondaryEffect(3);
        assertEquals(1, adapter.getPrimaryEffect(beacon));
        assertEquals(3, adapter.getSecondaryEffect(beacon));
        assertEquals(4, adapter.getLevels(beacon));
    }
}
