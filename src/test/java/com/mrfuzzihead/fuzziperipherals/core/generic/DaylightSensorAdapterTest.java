package com.mrfuzzihead.fuzziperipherals.core.generic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import net.minecraft.tileentity.TileEntityDaylightDetector;
import net.minecraft.world.World;

import org.junit.jupiter.api.Test;

class DaylightSensorAdapterTest {

    private final DaylightSensorAdapter adapter = new DaylightSensorAdapter();

    @Test
    void readsSkyAndLightLevel() {
        TileEntityDaylightDetector sensor = new TileEntityDaylightDetector();
        World world = mock(World.class);
        when(world.getBlockMetadata(1, 2, 3)).thenReturn(7);
        sensor.setWorldObj(world);
        sensor.xCoord = 1;
        sensor.yCoord = 2;
        sensor.zCoord = 3;

        org.junit.jupiter.api.Assertions.assertFalse(adapter.hasSky(sensor));
        assertEquals(7, adapter.getBlockLight(sensor));
    }
}
