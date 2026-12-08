package com.mrfuzzihead.fuzziperipherals.content.railcraft;

import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import mods.railcraft.common.blocks.machine.alpha.TileSteamTurbine;

/** Steam turbine rotor condition, output and charge state. */
@Asynchronous
@PeripheralTypeId("railcraft_turbine")
@FeatureGroup("fuzziperipherals-railcraft")
public final class RailcraftTurbineAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileSteamTurbine.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_railcraft_turbine";
    }

    @ScriptCallable(
        name = "getTurbineRotorStatus",
        description = "Rotor condition from 0 (dead) to 100 (new), or nil when no rotor is installed.",
        returnTypes = { ReturnType.NUMBER })
    public Integer getTurbineRotorStatus(TileSteamTurbine turbine) {
        IInventory inventory = turbine.getInventory();
        if (inventory == null || inventory.getSizeInventory() < 1) {
            return null;
        }
        ItemStack stack = inventory.getStackInSlot(0);
        if (stack == null) {
            return null;
        }
        Item item = stack.getItem();
        if (item == null) {
            return null;
        }
        int maxDamage = item.getMaxDamage();
        if (maxDamage <= 0) {
            return 100;
        }
        double wear = Math.min(1.0D, (double) stack.getItemDamage() / maxDamage);
        return 100 - (int) (wear * 100.0D);
    }

    @ScriptCallable(
        name = "getTurbineOutput",
        description = "Current turbine output percentage.",
        returnTypes = { ReturnType.NUMBER })
    public float getTurbineOutput(TileSteamTurbine turbine) {
        return turbine.getOutput();
    }

    @ScriptCallable(
        name = "getOutput",
        description = "OpenPeripheral-compatible alias for getTurbineOutput().",
        returnTypes = { ReturnType.NUMBER })
    public float getOutput(TileSteamTurbine turbine) {
        return getTurbineOutput(turbine);
    }

    @ScriptCallable(
        name = "getMainGauge",
        description = "Main turbine gauge value.",
        returnTypes = { ReturnType.NUMBER })
    public float getMainGauge(TileSteamTurbine turbine) {
        return turbine.getMainGauge();
    }

    @ScriptCallable(
        name = "hasEnergy",
        description = "Whether the turbine has stored energy.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean hasEnergy(TileSteamTurbine turbine) {
        return turbine.hasEnergy();
    }

    @ScriptCallable(name = "getEnergy", description = "Stored turbine energy.", returnTypes = { ReturnType.NUMBER })
    public double getEnergy(TileSteamTurbine turbine) {
        return turbine.getEnergy();
    }

}
