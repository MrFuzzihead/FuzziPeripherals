package com.mrfuzzihead.fuzziperipherals.content.forestry;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import forestry.factory.tiles.TileRaintank;

/** Read-only raintank filling state. */
@Asynchronous
@PeripheralTypeId("forestry_raintank")
@FeatureGroup("fuzziperipherals-forestry")
public final class ForestryRaintankAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileRaintank.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_forestry_raintank";
    }

    @ScriptCallable(
        name = "isFilling",
        description = "Whether the raintank is collecting water.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isFilling(TileRaintank tank) {
        return tank.isFilling();
    }

    @ScriptCallable(
        name = "getProgress",
        description = "Filling progress as a percentage from 0 to 100.",
        returnTypes = { ReturnType.NUMBER })
    public int getProgress(TileRaintank tank) {
        return Math.max(0, Math.min(100, tank.getFillProgressScaled(100)));
    }
}
