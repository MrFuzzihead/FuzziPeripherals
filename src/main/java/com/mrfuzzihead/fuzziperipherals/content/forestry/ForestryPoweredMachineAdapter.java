package com.mrfuzzihead.fuzziperipherals.content.forestry;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import forestry.core.tiles.TilePowered;

/** Shared progress and energy state for Forestry powered machines. */
@Asynchronous
@PeripheralTypeId("forestry_machine")
@FeatureGroup("fuzziperipherals-forestry")
public final class ForestryPoweredMachineAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TilePowered.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_forestry_machine";
    }

    @ScriptCallable(
        name = "getProgress",
        description = "Current work progress as a percentage from 0 to 100.",
        returnTypes = { ReturnType.NUMBER })
    public int getProgress(TilePowered machine) {
        return Math.max(0, Math.min(100, machine.getProgressScaled(100)));
    }

    @ScriptCallable(name = "getWorkCounter", description = "Current work counter.", returnTypes = { ReturnType.NUMBER })
    public int getWorkCounter(TilePowered machine) {
        return machine.getWorkCounter();
    }

    @ScriptCallable(
        name = "getWorkCycleTicks",
        description = "Ticks in one work cycle.",
        returnTypes = { ReturnType.NUMBER })
    public int getWorkCycleTicks(TilePowered machine) {
        return machine.getTicksPerWorkCycle();
    }

    @ScriptCallable(
        name = "getEnergyPerWorkCycle",
        description = "Energy required for one work cycle.",
        returnTypes = { ReturnType.NUMBER })
    public int getEnergyPerWorkCycle(TilePowered machine) {
        return machine.getEnergyPerWorkCycle();
    }

    @ScriptCallable(name = "getStoredEnergy", description = "Stored RF energy.", returnTypes = { ReturnType.NUMBER })
    public int getStoredEnergy(TilePowered machine) {
        return machine.getEnergyManager() == null ? 0
            : machine.getEnergyManager()
                .getTotalEnergyStored();
    }

    @ScriptCallable(
        name = "getMaxStoredEnergy",
        description = "Maximum RF energy.",
        returnTypes = { ReturnType.NUMBER })
    public int getMaxStoredEnergy(TilePowered machine) {
        return machine.getEnergyManager() == null ? 0
            : machine.getEnergyManager()
                .getMaxEnergyStored();
    }

    @ScriptCallable(
        name = "isWorking",
        description = "Whether the machine has active work progress.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isWorking(TilePowered machine) {
        return machine.getProgressScaled(100) > 0;
    }
}
