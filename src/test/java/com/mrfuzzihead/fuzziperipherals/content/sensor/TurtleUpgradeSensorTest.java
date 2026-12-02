package com.mrfuzzihead.fuzziperipherals.content.sensor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Arrays;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;

import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.api.turtle.ITurtleAccess;
import dan200.computercraft.api.turtle.TurtleSide;
import dan200.computercraft.api.turtle.TurtleUpgradeType;
import dan200.computercraft.api.turtle.TurtleVerb;

class TurtleUpgradeSensorTest {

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
    void metadataIsStable() {
        TurtleUpgradeSensor upgrade = new TurtleUpgradeSensor();
        assertEquals(402, upgrade.getUpgradeID());
        assertEquals(TurtleUpgradeType.Peripheral, upgrade.getType());
        assertEquals("upgrade.fuzziperipherals.sensor.adjective", upgrade.getUnlocalisedAdjective());
        assertNull(upgrade.useTool(null, TurtleSide.Left, TurtleVerb.Dig, 0));
    }

    @Test
    void peripheralUsesTurtlePositionAndRangeNbt() throws Exception {
        ITurtleAccess turtle = mock(ITurtleAccess.class);
        World world = mock(World.class);
        NBTTagCompound nbt = new NBTTagCompound();
        when(turtle.getWorld()).thenReturn(world);
        when(turtle.getPosition()).thenReturn(new ChunkCoordinates(4, 5, 6));
        when(turtle.getDirection()).thenReturn(0);
        when(turtle.getUpgradeNBTData(TurtleSide.Left)).thenReturn(nbt);

        TurtleUpgradeSensor upgrade = new TurtleUpgradeSensor();
        IPeripheral peripheral = upgrade.createPeripheral(turtle, TurtleSide.Left);
        assertNotNull(peripheral);
        assertEquals("sensor", peripheral.getType());
        assertTrue(
            Arrays.asList(peripheral.getMethodNames())
                .contains("getEntityIds"));

        int range = Arrays.asList(peripheral.getMethodNames())
            .indexOf("getRange");
        assertEquals(5, peripheral.callMethod(null, null, range, new Object[0])[0]);

        int setRange = Arrays.asList(peripheral.getMethodNames())
            .indexOf("setRange");
        assertEquals(true, peripheral.callMethod(null, null, setRange, new Object[] { 3 })[0]);
        assertEquals(3, peripheral.callMethod(null, null, range, new Object[0])[0]);
        verify(turtle).updateUpgradeNBTData(TurtleSide.Left);
    }

    @Test
    void rangeIsClampedAndPersisted() {
        ITurtleAccess turtle = mock(ITurtleAccess.class);
        World world = mock(World.class);
        NBTTagCompound nbt = new NBTTagCompound();
        when(turtle.getWorld()).thenReturn(world);
        when(turtle.getPosition()).thenReturn(new ChunkCoordinates(4, 5, 6));
        when(turtle.getDirection()).thenReturn(0);
        when(turtle.getUpgradeNBTData(TurtleSide.Left)).thenReturn(nbt);
        TurtleSensorEnvironment environment = new TurtleSensorEnvironment(turtle, TurtleSide.Left);

        assertEquals(5, environment.getSensorRange());
        assertTrue(environment.setSensorRange(3));
        assertEquals(3, environment.getSensorRange());
        assertFalse(environment.setSensorRange(3));
        assertTrue(environment.setSensorRange(0));
        assertEquals(1, environment.getSensorRange());
        assertTrue(environment.setSensorRange(999));
        assertEquals(5, environment.getSensorRange());
        assertEquals(5, nbt.getInteger("fuzziperipherals:sensor_range"));
        verify(turtle, org.mockito.Mockito.atLeastOnce()).updateUpgradeNBTData(TurtleSide.Left);
    }

    @Test
    void stormRangeOverridesTheStoredRange() {
        ITurtleAccess turtle = mock(ITurtleAccess.class);
        World world = mock(World.class);
        when(world.isRaining()).thenReturn(true);
        when(world.isThundering()).thenReturn(true);
        when(turtle.getWorld()).thenReturn(world);
        when(turtle.getPosition()).thenReturn(new ChunkCoordinates(4, 5, 6));
        when(turtle.getUpgradeNBTData(TurtleSide.Left)).thenReturn(new NBTTagCompound());

        TurtleSensorEnvironment environment = new TurtleSensorEnvironment(turtle, TurtleSide.Left);
        assertEquals(3, environment.getSensorRange());
    }

    @Test
    void missingUpgradeNbtCannotPersistRange() {
        ITurtleAccess turtle = mock(ITurtleAccess.class);
        when(turtle.getUpgradeNBTData(TurtleSide.Left)).thenReturn(null);
        TurtleSensorEnvironment environment = new TurtleSensorEnvironment(turtle, TurtleSide.Left);
        assertFalse(environment.setSensorRange(3));
    }
}
