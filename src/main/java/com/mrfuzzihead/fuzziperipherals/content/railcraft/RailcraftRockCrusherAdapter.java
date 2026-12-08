package com.mrfuzzihead.fuzziperipherals.content.railcraft;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import mods.railcraft.common.blocks.machine.alpha.TileRockCrusher;

/** Rock-crusher progress state. */
@Asynchronous
@PeripheralTypeId("railcraft_rock_crusher")
@FeatureGroup("fuzziperipherals-railcraft")
public final class RailcraftRockCrusherAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileRockCrusher.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_railcraft_rock_crusher";
    }

    @ScriptCallable(
        name = "getProgress",
        description = "Crushing progress as a percentage from 0 to 100.",
        returnTypes = { ReturnType.NUMBER })
    public int getProgress(TileRockCrusher crusher) {
        return Math.max(0, Math.min(100, crusher.getProgressScaled(100)));
    }

    @ScriptCallable(
        name = "getProcessTime",
        description = "Ticks already spent on the current crushing operation.",
        returnTypes = { ReturnType.NUMBER })
    public int getProcessTime(TileRockCrusher crusher) {
        return crusher.getProcessTime();
    }

    @ScriptCallable(
        name = "isCrushing",
        description = "Whether the rock crusher is currently processing.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isCrushing(TileRockCrusher crusher) {
        return crusher.getProcessTime() > 0;
    }
}
