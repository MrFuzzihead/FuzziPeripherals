package com.mrfuzzihead.fuzziperipherals.content.railcraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.Test;

import mods.railcraft.common.blocks.machine.alpha.TileSteamTurbine;
import mods.railcraft.common.blocks.machine.beta.TileBoilerFirebox;
import mods.railcraft.common.plugins.buildcraft.triggers.IHasCart;
import mods.railcraft.common.plugins.buildcraft.triggers.IHasWork;
import mods.railcraft.common.plugins.buildcraft.triggers.INeedsFuel;
import mods.railcraft.common.plugins.buildcraft.triggers.INeedsMaintenance;
import mods.railcraft.common.plugins.buildcraft.triggers.ITemperature;
import mods.railcraft.common.util.inventory.StandaloneInventory;

class RailcraftAdaptersTest {

    @Test
    void boilerStateUsesTheFirebox() {
        TileBoilerFirebox firebox = mock(TileBoilerFirebox.class);
        when(firebox.isBurning()).thenReturn(true);

        RailcraftBoilerAdapter adapter = new RailcraftBoilerAdapter();
        assertTrue(adapter.isBurning(firebox));
        assertFalse(adapter.isBurning(mock(TileBoilerFirebox.class)));
    }

    private static final class TestRotorItem extends Item {

        @Override
        public int getMaxDamage() {
            return 100;
        }
    }

    @Test
    void turbineRotorStatusUsesTheRotorDamage() {
        TileSteamTurbine turbine = mock(TileSteamTurbine.class);
        StandaloneInventory inventory = mock(StandaloneInventory.class);
        ItemStack rotor = new ItemStack(new TestRotorItem());
        rotor.setItemDamage(25);
        when(turbine.getInventory()).thenReturn(inventory);
        when(inventory.getSizeInventory()).thenReturn(1);
        when(inventory.getStackInSlot(0)).thenReturn(rotor);

        assertEquals(75, new RailcraftTurbineAdapter().getTurbineRotorStatus(turbine));
    }

    @Test
    void turbineOutputAndMaintenanceAreForwarded() {
        TileSteamTurbine turbine = mock(TileSteamTurbine.class);
        when(turbine.getOutput()).thenReturn(42.5F);
        when(turbine.getMainGauge()).thenReturn(0.75F);
        when(turbine.hasEnergy()).thenReturn(true);
        when(turbine.getEnergy()).thenReturn(120.0D);

        RailcraftTurbineAdapter adapter = new RailcraftTurbineAdapter();
        assertEquals(42.5F, adapter.getTurbineOutput(turbine));
        assertEquals(42.5F, adapter.getOutput(turbine));
        assertEquals(0.75F, adapter.getMainGauge(turbine));
        assertTrue(adapter.hasEnergy(turbine));
        assertEquals(120.0D, adapter.getEnergy(turbine));
    }

    @Test
    void triggerAdaptersForwardTheirInterfaceMethods() {
        IHasCart hasCart = mock(IHasCart.class);
        IHasWork hasWork = mock(IHasWork.class);
        INeedsFuel needsFuel = mock(INeedsFuel.class);
        INeedsMaintenance maintenance = mock(INeedsMaintenance.class);
        ITemperature temperature = mock(ITemperature.class);
        when(hasCart.hasMinecart()).thenReturn(true);
        when(hasWork.hasWork()).thenReturn(true);
        when(needsFuel.needsFuel()).thenReturn(true);
        when(maintenance.needsMaintenance()).thenReturn(true);
        when(temperature.getTemperature()).thenReturn(200.0F);

        assertTrue(new RailcraftHasCartAdapter().hasCart(hasCart));
        assertTrue(new RailcraftHasWorkAdapter().hasWork(hasWork));
        assertTrue(new RailcraftNeedsFuelAdapter().needsFuel(needsFuel));
        assertTrue(new RailcraftNeedsMaintenanceAdapter().needsMaintenance(maintenance));
        assertEquals(200.0F, new RailcraftTemperatureAdapter().getTemperature(temperature));
    }
}
