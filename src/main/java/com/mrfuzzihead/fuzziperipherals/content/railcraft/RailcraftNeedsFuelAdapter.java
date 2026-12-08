package com.mrfuzzihead.fuzziperipherals.content.railcraft;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import mods.railcraft.common.plugins.buildcraft.triggers.INeedsFuel;

/** Railcraft BuildCraft fuel-needed trigger. */
@Asynchronous
@PeripheralTypeId("railcraft_needs_fuel")
@FeatureGroup("fuzziperipherals-railcraft")
public final class RailcraftNeedsFuelAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return INeedsFuel.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_railcraft_needs_fuel";
    }

    @ScriptCallable(
        name = "needsFuel",
        description = "Whether the block needs more fuel.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean needsFuel(INeedsFuel target) {
        return target.needsFuel();
    }
}
