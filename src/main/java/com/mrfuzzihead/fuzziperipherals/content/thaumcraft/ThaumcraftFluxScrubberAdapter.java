package com.mrfuzzihead.fuzziperipherals.content.thaumcraft;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import thaumcraft.common.tiles.TileFluxScrubber;

/** Flux scrubber charge and power state. */
@Asynchronous
@PeripheralTypeId("thaumcraft_flux_scrubber")
@FeatureGroup("fuzziperipherals-thaumcraft")
public final class ThaumcraftFluxScrubberAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileFluxScrubber.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_thaumcraft_flux_scrubber";
    }

    @ScriptCallable(name = "getEssentia", description = "Stored essentia.", returnTypes = { ReturnType.NUMBER })
    public int getEssentia(TileFluxScrubber scrubber) {
        return scrubber.essentia;
    }

    @ScriptCallable(
        name = "getCharges",
        description = "Remaining scrubber charges.",
        returnTypes = { ReturnType.NUMBER })
    public int getCharges(TileFluxScrubber scrubber) {
        return scrubber.charges;
    }

    @ScriptCallable(name = "getPower", description = "Current scrubber power.", returnTypes = { ReturnType.NUMBER })
    public int getPower(TileFluxScrubber scrubber) {
        return scrubber.power;
    }
}
