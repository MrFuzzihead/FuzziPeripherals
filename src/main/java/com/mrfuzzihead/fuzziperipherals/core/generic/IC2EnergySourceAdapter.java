package com.mrfuzzihead.fuzziperipherals.core.generic;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import ic2.api.energy.tile.IEnergySource;

/**
 * EU output information for IC2 generators and other energy sources.
 */
@Asynchronous
@PeripheralTypeId("energy_storage")
@FeatureGroup("fuzziperipherals-generic-energy")
public final class IC2EnergySourceAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return IEnergySource.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_generic_energy_ic2_source";
    }

    @ScriptCallable(
        name = "getOfferedEnergy",
        description = "EU this source can offer on the next tick.",
        returnTypes = { ReturnType.NUMBER })
    public double getOfferedEnergy(IEnergySource source) {
        return source.getOfferedEnergy();
    }

    @ScriptCallable(
        name = "getEUSourceTier",
        description = "IC2 energy tier of this source (1 = LV, 2 = MV, 3 = HV, 4 = EV).",
        returnTypes = { ReturnType.NUMBER })
    public int getEUSourceTier(IEnergySource source) {
        return source.getSourceTier();
    }
}
