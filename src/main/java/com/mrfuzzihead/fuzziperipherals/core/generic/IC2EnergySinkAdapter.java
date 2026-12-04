package com.mrfuzzihead.fuzziperipherals.core.generic;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import ic2.api.energy.tile.IEnergySink;

/**
 * EU input information for IC2 machines and other energy sinks.
 */
@Asynchronous
@PeripheralTypeId("energy_storage")
@FeatureGroup("fuzziperipherals-generic-energy")
public final class IC2EnergySinkAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return IEnergySink.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_generic_energy_ic2_sink";
    }

    @ScriptCallable(
        name = "getDemandedEnergy",
        description = "EU this sink can accept on the next tick.",
        returnTypes = { ReturnType.NUMBER })
    public double getDemandedEnergy(IEnergySink sink) {
        return sink.getDemandedEnergy();
    }

    @ScriptCallable(
        name = "getEUSinkTier",
        description = "IC2 energy tier of this sink (1 = LV, 2 = MV, 3 = HV, 4 = EV).",
        returnTypes = { ReturnType.NUMBER })
    public int getEUSinkTier(IEnergySink sink) {
        return sink.getSinkTier();
    }
}
