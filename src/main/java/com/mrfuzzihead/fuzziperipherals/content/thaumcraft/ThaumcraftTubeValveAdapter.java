package com.mrfuzzihead.fuzziperipherals.content.thaumcraft;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import thaumcraft.common.tiles.TileTubeValve;

/** Essentia valve flow and redstone state. */
@Asynchronous
@PeripheralTypeId("thaumcraft_tube_valve")
@FeatureGroup("fuzziperipherals-thaumcraft")
public final class ThaumcraftTubeValveAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileTubeValve.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_thaumcraft_tube_valve";
    }

    @ScriptCallable(
        name = "isOpen",
        description = "Whether the valve allows essentia flow.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isOpen(TileTubeValve valve) {
        return valve.allowFlow;
    }

    @ScriptCallable(
        name = "isPowered",
        description = "Whether the valve has redstone power.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isPowered(TileTubeValve valve) {
        return valve.gettingPower();
    }
}
