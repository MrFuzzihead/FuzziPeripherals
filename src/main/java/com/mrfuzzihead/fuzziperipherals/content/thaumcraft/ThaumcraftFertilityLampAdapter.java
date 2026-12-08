package com.mrfuzzihead.fuzziperipherals.content.thaumcraft;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import thaumcraft.common.tiles.TileArcaneLampFertility;

/** Arcane fertility lamp charge state. */
@Asynchronous
@PeripheralTypeId("thaumcraft_fertility_lamp")
@FeatureGroup("fuzziperipherals-thaumcraft")
public final class ThaumcraftFertilityLampAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileArcaneLampFertility.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_thaumcraft_fertility_lamp";
    }

    @ScriptCallable(
        name = "getCharges",
        description = "Remaining fertility charges.",
        returnTypes = { ReturnType.NUMBER })
    public int getCharges(TileArcaneLampFertility lamp) {
        return lamp.charges;
    }
}
