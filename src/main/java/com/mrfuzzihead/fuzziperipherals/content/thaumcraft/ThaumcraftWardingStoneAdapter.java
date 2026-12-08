package com.mrfuzzihead.fuzziperipherals.content.thaumcraft;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import thaumcraft.common.tiles.TileWardingStone;

/** Warding-stone power state. */
@Asynchronous
@PeripheralTypeId("thaumcraft_warding_stone")
@FeatureGroup("fuzziperipherals-thaumcraft")
public final class ThaumcraftWardingStoneAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileWardingStone.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_thaumcraft_warding_stone";
    }

    @ScriptCallable(
        name = "isPowered",
        description = "Whether the warding stone has redstone power.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isPowered(TileWardingStone stone) {
        return stone.gettingPower();
    }
}
