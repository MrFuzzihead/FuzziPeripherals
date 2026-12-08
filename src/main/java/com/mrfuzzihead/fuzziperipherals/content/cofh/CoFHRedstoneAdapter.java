package com.mrfuzzihead.fuzziperipherals.content.cofh;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import cofh.api.tileentity.IRedstoneControl;

/** Read-only CoFH redstone-control state. */
@Asynchronous
@PeripheralTypeId("cofh_redstone")
@FeatureGroup("fuzziperipherals-cofh")
public final class CoFHRedstoneAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return IRedstoneControl.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_cofh_redstone";
    }

    @ScriptCallable(
        name = "getRedstoneControl",
        description = "Current CoFH redstone control mode.",
        returnTypes = { ReturnType.STRING })
    public String getRedstoneControl(IRedstoneControl control) {
        return control.getControl() == null ? ""
            : control.getControl()
                .name();
    }

    @ScriptCallable(
        name = "isPowered",
        description = "Whether the machine currently has redstone power.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isPowered(IRedstoneControl control) {
        return control.isPowered();
    }
}
