package com.mrfuzzihead.fuzziperipherals.content.thaumcraft;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import thaumcraft.common.tiles.TileEssentiaReservoir;

/** Essentia reservoir capacity and display aspect. */
@Asynchronous
@PeripheralTypeId("thaumcraft_reservoir")
@FeatureGroup("fuzziperipherals-thaumcraft")
public final class ThaumcraftEssentiaReservoirAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileEssentiaReservoir.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_thaumcraft_reservoir";
    }

    @ScriptCallable(
        name = "getMaxAmount",
        description = "Reservoir capacity per aspect.",
        returnTypes = { ReturnType.NUMBER })
    public int getMaxAmount(TileEssentiaReservoir reservoir) {
        return reservoir.maxAmount;
    }

    @ScriptCallable(
        name = "getStoredAmount",
        description = "Total stored essentia.",
        returnTypes = { ReturnType.NUMBER })
    public int getStoredAmount(TileEssentiaReservoir reservoir) {
        return reservoir.essentia == null ? 0 : reservoir.essentia.visSize();
    }

    @ScriptCallable(
        name = "getDisplayAspect",
        description = "Displayed aspect tag, or empty.",
        returnTypes = { ReturnType.STRING })
    public String getDisplayAspect(TileEssentiaReservoir reservoir) {
        return ThaumcraftAspectUtils.tag(reservoir.displayAspect);
    }
}
