package com.mrfuzzihead.fuzziperipherals.content.thaumcraft;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import thaumcraft.common.tiles.TileEssentiaCrystalizer;

/** Essentia crystalizer aspect and power state. */
@Asynchronous
@PeripheralTypeId("thaumcraft_crystalizer")
@FeatureGroup("fuzziperipherals-thaumcraft")
public final class ThaumcraftEssentiaCrystalizerAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileEssentiaCrystalizer.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_thaumcraft_crystalizer";
    }

    @ScriptCallable(
        name = "getAspect",
        description = "Crystallizing aspect tag, or empty.",
        returnTypes = { ReturnType.STRING })
    public String getAspect(TileEssentiaCrystalizer crystalizer) {
        return ThaumcraftAspectUtils.tag(crystalizer.aspect);
    }

    @ScriptCallable(
        name = "isPowered",
        description = "Whether the crystalizer has redstone power.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isPowered(TileEssentiaCrystalizer crystalizer) {
        return crystalizer.gettingPower();
    }
}
