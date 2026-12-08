package com.mrfuzzihead.fuzziperipherals.content.cofh;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import cofh.api.tileentity.IReconfigurableFacing;

/** Read-only CoFH facing state. */
@Asynchronous
@PeripheralTypeId("cofh_facing")
@FeatureGroup("fuzziperipherals-cofh")
public final class CoFHFacingAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return IReconfigurableFacing.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_cofh_facing";
    }

    @ScriptCallable(
        name = "getFacing",
        description = "Current machine facing side.",
        returnTypes = { ReturnType.NUMBER })
    public int getFacing(IReconfigurableFacing facing) {
        return facing.getFacing();
    }

    @ScriptCallable(
        name = "allowYAxisFacing",
        description = "Whether the machine can face vertically.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean allowYAxisFacing(IReconfigurableFacing facing) {
        return facing.allowYAxisFacing();
    }
}
