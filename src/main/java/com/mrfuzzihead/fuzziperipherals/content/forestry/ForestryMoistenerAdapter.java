package com.mrfuzzihead.fuzziperipherals.content.forestry;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import forestry.factory.tiles.TileMoistener;

/** Moistener production and consumption progress. */
@Asynchronous
@PeripheralTypeId("forestry_moistener")
@FeatureGroup("fuzziperipherals-forestry")
public final class ForestryMoistenerAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileMoistener.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_forestry_moistener";
    }

    @ScriptCallable(
        name = "isWorking",
        description = "Whether the moistener is working.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isWorking(TileMoistener moistener) {
        return moistener.isWorking();
    }

    @ScriptCallable(
        name = "isProducing",
        description = "Whether the moistener is producing.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isProducing(TileMoistener moistener) {
        return moistener.isProducing();
    }

    @ScriptCallable(
        name = "getProgress",
        description = "Production progress as a percentage from 0 to 100.",
        returnTypes = { ReturnType.NUMBER })
    public int getProgress(TileMoistener moistener) {
        return Math.max(0, Math.min(100, moistener.getProductionProgressScaled(100)));
    }

    @ScriptCallable(
        name = "getConsumptionProgress",
        description = "Consumption progress as a percentage from 0 to 100.",
        returnTypes = { ReturnType.NUMBER })
    public int getConsumptionProgress(TileMoistener moistener) {
        return Math.max(0, Math.min(100, moistener.getConsumptionProgressScaled(100)));
    }

    @ScriptCallable(
        name = "getResourceLevel",
        description = "Resource level as a percentage from 0 to 100.",
        returnTypes = { ReturnType.NUMBER })
    public int getResourceLevel(TileMoistener moistener) {
        return Math.max(0, Math.min(100, moistener.getResourceScaled(100)));
    }
}
