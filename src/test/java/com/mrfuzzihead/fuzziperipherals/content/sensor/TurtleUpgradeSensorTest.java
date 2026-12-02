package com.mrfuzzihead.fuzziperipherals.content.sensor;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

import org.junit.jupiter.api.Test;

import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.api.turtle.ITurtleAccess;
import dan200.computercraft.api.turtle.TurtleSide;
import dan200.computercraft.api.turtle.TurtleUpgradeType;
import dan200.computercraft.api.turtle.TurtleVerb;

class TurtleUpgradeSensorTest {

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
}
