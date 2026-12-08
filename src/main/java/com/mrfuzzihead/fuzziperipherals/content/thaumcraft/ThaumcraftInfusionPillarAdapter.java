package com.mrfuzzihead.fuzziperipherals.content.thaumcraft;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import thaumcraft.common.tiles.TileInfusionPillar;

/** Infusion pillar orientation. */
@Asynchronous
@PeripheralTypeId("thaumcraft_infusion_pillar")
@FeatureGroup("fuzziperipherals-thaumcraft")
public final class ThaumcraftInfusionPillarAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileInfusionPillar.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_thaumcraft_infusion_pillar";
    }

    @ScriptCallable(name = "getOrientation", description = "Pillar orientation.", returnTypes = { ReturnType.NUMBER })
    public int getOrientation(TileInfusionPillar pillar) {
        return pillar.orientation;
    }
}
