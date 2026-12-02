package com.mrfuzzihead.fuzziperipherals.content.sensor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;

class TileSensorTest {

    private int oldRange;
    private int oldStormRange;

    @BeforeEach
    void rememberConfig() {
        oldRange = Config.sensorRange;
        oldStormRange = Config.sensorStormRange;
        Config.sensorRange = 5;
        Config.sensorStormRange = 3;
    }

    @AfterEach
    void restoreConfig() {
        Config.sensorRange = oldRange;
        Config.sensorStormRange = oldStormRange;
    }

    @Test
    void rangeIsClampedAndSameValueIsNotDirty() {
        TileSensor sensor = new TileSensor();
        assertEquals(5, sensor.getSensorRange());

        assertTrue(sensor.setSensorRange(2));
        assertEquals(2, sensor.getSensorRange());
        assertFalse(sensor.setSensorRange(2));

        assertTrue(sensor.setSensorRange(0));
        assertEquals(1, sensor.getSensorRange());
        assertTrue(sensor.setSensorRange(999));
        assertEquals(5, sensor.getSensorRange());
    }

    @Test
    void nbtRangeIsClampedOnRead() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("fuzziperipherals:sensor_range", 999);
        TileSensor sensor = new TileSensor();
        sensor.readFromNBT(tag);
        assertEquals(5, sensor.getSensorRange());
    }

    @Test
    void stormRangeOverridesTheStoredRange() throws Exception {
        TileSensor sensor = new TileSensor();
        World world = mock(World.class);
        when(world.isRaining()).thenReturn(true);
        when(world.isThundering()).thenReturn(true);
        setWorld(sensor, world);

        assertEquals(3, sensor.getSensorRange());
    }

    @Test
    void rainWithoutThunderDoesNotUseStormRange() throws Exception {
        TileSensor sensor = new TileSensor();
        sensor.setSensorRange(4);
        World world = mock(World.class);
        when(world.isRaining()).thenReturn(true);
        when(world.isThundering()).thenReturn(false);
        setWorld(sensor, world);

        assertEquals(4, sensor.getSensorRange());
    }

    @Test
    void placedSensorIsNotATurtle() {
        assertFalse(new TileSensor().isTurtle());
    }

    private static void setWorld(TileSensor sensor, World world) throws Exception {
        Field field = TileEntity.class.getDeclaredField("worldObj");
        field.setAccessible(true);
        field.set(sensor, world);
    }
}
