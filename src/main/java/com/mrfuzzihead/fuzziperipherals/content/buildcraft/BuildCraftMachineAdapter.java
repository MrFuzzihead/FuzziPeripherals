package com.mrfuzzihead.fuzziperipherals.content.buildcraft;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import buildcraft.api.tiles.IHasWork;

/** BuildCraft machine work-state adapter. */
@Asynchronous
@PeripheralTypeId("buildcraft_machine")
@FeatureGroup("fuzziperipherals-buildcraft")
public final class BuildCraftMachineAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return IHasWork.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_buildcraft_machine";
    }

    @ScriptCallable(
        name = "hasWork",
        description = "Whether the BuildCraft machine has work to do.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean hasWork(IHasWork machine) {
        return machine.hasWork();
    }
}
