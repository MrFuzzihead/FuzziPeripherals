package com.mrfuzzihead.fuzziperipherals.content.railcraft;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import mods.railcraft.common.plugins.buildcraft.triggers.ITemperature;

/** Railcraft BuildCraft temperature trigger. */
@Asynchronous
@PeripheralTypeId("railcraft_temperature")
@FeatureGroup("fuzziperipherals-railcraft")
public final class RailcraftTemperatureAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return ITemperature.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_railcraft_temperature";
    }

    @ScriptCallable(
        name = "getTemperature",
        description = "Current block temperature.",
        returnTypes = { ReturnType.NUMBER })
    public float getTemperature(ITemperature target) {
        return target.getTemperature();
    }
}
