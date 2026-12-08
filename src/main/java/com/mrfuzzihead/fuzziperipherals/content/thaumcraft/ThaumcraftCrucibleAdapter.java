package com.mrfuzzihead.fuzziperipherals.content.thaumcraft;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import thaumcraft.common.tiles.TileCrucible;

/** Crucible heat, water level and stored-aspect counts. */
@Asynchronous
@PeripheralTypeId("thaumcraft_crucible")
@FeatureGroup("fuzziperipherals-thaumcraft")
public final class ThaumcraftCrucibleAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileCrucible.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_thaumcraft_crucible";
    }

    @ScriptCallable(name = "getHeat", description = "Current crucible heat.", returnTypes = { ReturnType.NUMBER })
    public int getHeat(TileCrucible crucible) {
        return crucible.heat;
    }

    @ScriptCallable(name = "getFluidHeight", description = "Current water height.", returnTypes = { ReturnType.NUMBER })
    public float getFluidHeight(TileCrucible crucible) {
        return crucible.getFluidHeight();
    }

}
