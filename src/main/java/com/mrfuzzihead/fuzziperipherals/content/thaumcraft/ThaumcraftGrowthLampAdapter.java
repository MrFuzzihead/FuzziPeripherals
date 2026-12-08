package com.mrfuzzihead.fuzziperipherals.content.thaumcraft;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import thaumcraft.common.tiles.TileArcaneLampGrowth;

/** Arcane growth lamp charge state. */
@Asynchronous
@PeripheralTypeId("thaumcraft_growth_lamp")
@FeatureGroup("fuzziperipherals-thaumcraft")
public final class ThaumcraftGrowthLampAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileArcaneLampGrowth.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_thaumcraft_growth_lamp";
    }

    @ScriptCallable(name = "getCharges", description = "Remaining growth charges.", returnTypes = { ReturnType.NUMBER })
    public int getCharges(TileArcaneLampGrowth lamp) {
        return lamp.charges;
    }
}
