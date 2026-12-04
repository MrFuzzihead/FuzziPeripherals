package com.mrfuzzihead.fuzziperipherals.core.generic;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import ic2.api.tile.IEnergyStorage;

/**
 * EU storage methods for IC2 energy blocks such as batboxes, MFE and MFSU units.
 *
 * <p>
 * ComputerCraft has no native IC2 energy module, so this adapter supplies the OpenPeripheral-compatible
 * {@code getEUCapacity}/{@code getEUStored}/{@code getEUOutputPerTick} names directly. A tile that is also an
 * inventory is decorated by ComputerCraft, preserving its native {@code inventory} type and methods.
 * </p>
 */
@Asynchronous
@PeripheralTypeId("energy_storage")
@FeatureGroup("fuzziperipherals-generic-energy")
public final class IC2EnergyStorageAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return IEnergyStorage.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_generic_energy_ic2_storage";
    }

    @ScriptCallable(
        name = "getEUCapacity",
        description = "Maximum EU this block can store.",
        returnTypes = { ReturnType.NUMBER })
    public int getEUCapacity(IEnergyStorage storage) {
        return storage.getCapacity();
    }

    @ScriptCallable(
        name = "getEUStored",
        description = "EU currently stored in this block.",
        returnTypes = { ReturnType.NUMBER })
    public int getEUStored(IEnergyStorage storage) {
        return storage.getStored();
    }

    @ScriptCallable(
        name = "getEUOutputPerTick",
        description = "EU this storage block can output per tick.",
        returnTypes = { ReturnType.NUMBER })
    public double getEUOutputPerTick(IEnergyStorage storage) {
        return storage.getOutputEnergyUnitsPerTick();
    }
}
