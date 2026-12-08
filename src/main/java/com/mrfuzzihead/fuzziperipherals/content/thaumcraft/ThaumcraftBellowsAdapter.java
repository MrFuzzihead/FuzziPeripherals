package com.mrfuzzihead.fuzziperipherals.content.thaumcraft;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import thaumcraft.common.tiles.TileBellows;

/** Bellows inflation and orientation state. */
@Asynchronous
@PeripheralTypeId("thaumcraft_bellows")
@FeatureGroup("fuzziperipherals-thaumcraft")
public final class ThaumcraftBellowsAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileBellows.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_thaumcraft_bellows";
    }

    @ScriptCallable(
        name = "getInflation",
        description = "Current bellows inflation.",
        returnTypes = { ReturnType.NUMBER })
    public float getInflation(TileBellows bellows) {
        return bellows.inflation;
    }

    @ScriptCallable(name = "getOrientation", description = "Bellows orientation.", returnTypes = { ReturnType.NUMBER })
    public int getOrientation(TileBellows bellows) {
        return bellows.orientation;
    }

    @ScriptCallable(
        name = "isOnVanillaFurnace",
        description = "Whether the bellows feed a vanilla furnace.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isOnVanillaFurnace(TileBellows bellows) {
        return bellows.onVanillaFurnace;
    }

    @ScriptCallable(
        name = "isPowered",
        description = "Whether the bellows have redstone power.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isPowered(TileBellows bellows) {
        return bellows.gettingPower();
    }
}
