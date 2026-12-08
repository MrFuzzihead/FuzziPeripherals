package com.mrfuzzihead.fuzziperipherals.content.railcraft;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import mods.railcraft.common.plugins.buildcraft.triggers.INeedsMaintenance;

/** Railcraft BuildCraft maintenance trigger. */
@Asynchronous
@PeripheralTypeId("railcraft_needs_maintenance")
@FeatureGroup("fuzziperipherals-railcraft")
public final class RailcraftNeedsMaintenanceAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return INeedsMaintenance.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_railcraft_needs_maintenance";
    }

    @ScriptCallable(
        name = "needsMaintenance",
        description = "Whether the block currently needs maintenance.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean needsMaintenance(INeedsMaintenance target) {
        return target.needsMaintenance();
    }
}
