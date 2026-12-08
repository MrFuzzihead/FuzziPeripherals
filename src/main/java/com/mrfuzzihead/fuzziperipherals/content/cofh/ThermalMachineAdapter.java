package com.mrfuzzihead.fuzziperipherals.content.cofh;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import cofh.thermalexpansion.block.machine.TileMachineBase;

/** Thermal Expansion machine progress and speed. */
@Asynchronous
@PeripheralTypeId("thermal_machine")
@FeatureGroup("fuzziperipherals-cofh")
public final class ThermalMachineAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileMachineBase.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_thermal_machine";
    }

    @ScriptCallable(
        name = "getProgress",
        description = "Machine progress as a percentage from 0 to 100.",
        returnTypes = { ReturnType.NUMBER })
    public int getProgress(TileMachineBase machine) {
        return machine.getScaledProgress(100);
    }

    @ScriptCallable(
        name = "getSpeed",
        description = "Machine speed as a percentage from 0 to 100.",
        returnTypes = { ReturnType.NUMBER })
    public int getSpeed(TileMachineBase machine) {
        return machine.getScaledSpeed(100);
    }

    @ScriptCallable(
        name = "getMachineName",
        description = "Thermal Expansion machine name.",
        returnTypes = { ReturnType.STRING })
    public String getMachineName(TileMachineBase machine) {
        return machine.getName() == null ? "" : machine.getName();
    }

    @ScriptCallable(
        name = "getMachineType",
        description = "Thermal Expansion machine type id.",
        returnTypes = { ReturnType.NUMBER })
    public int getMachineType(TileMachineBase machine) {
        return machine.getType();
    }
}
