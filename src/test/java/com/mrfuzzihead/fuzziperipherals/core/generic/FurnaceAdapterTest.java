package com.mrfuzzihead.fuzziperipherals.core.generic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.Map;

import net.minecraft.tileentity.TileEntityFurnace;

import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterPeripheral;
import com.mrfuzzihead.fuzziperipherals.core.adapter.ComposedAdapter;
import com.mrfuzzihead.fuzziperipherals.core.adapter.MethodComposer;

class FurnaceAdapterTest {

    private final FurnaceAdapter adapter = new FurnaceAdapter();

    @Test
    void reportsVanillaFurnaceState() {
        TileEntityFurnace furnace = new TileEntityFurnace();
        furnace.furnaceBurnTime = 40;
        furnace.furnaceCookTime = 100;

        assertTrue(adapter.isRunning(furnace));
        assertEquals(50, adapter.getProgress(furnace));
        Map<Object, Object> progress = adapter.getProgressTime(furnace);
        assertEquals(100, progress.get("current"));
        assertEquals(200, progress.get("total"));
        assertEquals(40, progress.get("burnTime"));
        assertEquals("vanilla_furnace", adapter.getMachineType(furnace));
        assertEquals("net.minecraft.tileentity.TileEntityFurnace", adapter.getMachineClass(furnace));
    }

    @Test
    void progressIsClampedAtBothEnds() {
        TileEntityFurnace furnace = new TileEntityFurnace();
        furnace.furnaceCookTime = -10;
        assertEquals(0, adapter.getProgress(furnace));
        assertFalse(adapter.isRunning(furnace));

        furnace.furnaceCookTime = 1000;
        assertEquals(100, adapter.getProgress(furnace));
    }

    @Test
    void composedPeripheralReadsLiveFurnaceState() throws Exception {
        TileEntityFurnace furnace = new TileEntityFurnace();
        furnace.furnaceBurnTime = 40;
        furnace.furnaceCookTime = 100;

        ComposedAdapter composed = MethodComposer.compose(new FurnaceAdapter());
        AdapterPeripheral peripheral = new AdapterPeripheral(Collections.singletonList(composed), furnace, 0);
        int running = Arrays.asList(peripheral.getMethodNames())
            .indexOf("isRunning");
        int progress = Arrays.asList(peripheral.getMethodNames())
            .indexOf("getProgress");

        assertEquals(Boolean.TRUE, peripheral.callMethod(null, null, running, new Object[0])[0]);
        assertEquals(50, peripheral.callMethod(null, null, progress, new Object[0])[0]);
    }

}
