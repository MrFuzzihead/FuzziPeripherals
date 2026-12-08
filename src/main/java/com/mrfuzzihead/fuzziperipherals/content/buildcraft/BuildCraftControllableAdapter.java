package com.mrfuzzihead.fuzziperipherals.content.buildcraft;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import buildcraft.api.tiles.IControllable;

/** Read-only BuildCraft control-mode state. */
@Asynchronous
@PeripheralTypeId("buildcraft_controllable")
@FeatureGroup("fuzziperipherals-buildcraft")
public final class BuildCraftControllableAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return IControllable.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_buildcraft_controllable";
    }

    @ScriptCallable(
        name = "getControlMode",
        description = "BuildCraft control mode.",
        returnTypes = { ReturnType.STRING })
    public String getControlMode(IControllable controllable) {
        return controllable.getControlMode() == null ? ""
            : controllable.getControlMode()
                .name();
    }
}
