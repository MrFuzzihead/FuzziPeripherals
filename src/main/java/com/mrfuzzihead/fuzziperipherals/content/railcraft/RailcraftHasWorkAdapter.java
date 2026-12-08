package com.mrfuzzihead.fuzziperipherals.content.railcraft;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import mods.railcraft.common.plugins.buildcraft.triggers.IHasWork;

/** Railcraft BuildCraft work trigger. */
@Asynchronous
@PeripheralTypeId("railcraft_has_work")
@FeatureGroup("fuzziperipherals-railcraft")
public final class RailcraftHasWorkAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return IHasWork.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_railcraft_has_work";
    }

    @ScriptCallable(
        name = "hasWork",
        description = "Whether the block currently has work to do.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean hasWork(IHasWork target) {
        return target.hasWork();
    }
}
