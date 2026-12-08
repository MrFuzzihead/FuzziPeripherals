package com.mrfuzzihead.fuzziperipherals.content.thaumcraft;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import thaumcraft.common.tiles.TileWandPedestal;

/** Wand-pedestal vis drain state. */
@Asynchronous
@PeripheralTypeId("thaumcraft_wand_pedestal")
@FeatureGroup("fuzziperipherals-thaumcraft")
public final class ThaumcraftWandPedestalAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileWandPedestal.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_thaumcraft_wand_pedestal";
    }

    @ScriptCallable(
        name = "isDraining",
        description = "Whether the pedestal is draining vis.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isDraining(TileWandPedestal pedestal) {
        return pedestal.draining;
    }

    @ScriptCallable(name = "getDrainX", description = "Drain target x coordinate.", returnTypes = { ReturnType.NUMBER })
    public int getDrainX(TileWandPedestal pedestal) {
        return pedestal.drainX;
    }

    @ScriptCallable(name = "getDrainY", description = "Drain target y coordinate.", returnTypes = { ReturnType.NUMBER })
    public int getDrainY(TileWandPedestal pedestal) {
        return pedestal.drainY;
    }

    @ScriptCallable(name = "getDrainZ", description = "Drain target z coordinate.", returnTypes = { ReturnType.NUMBER })
    public int getDrainZ(TileWandPedestal pedestal) {
        return pedestal.drainZ;
    }

    @ScriptCallable(name = "getDrainColor", description = "Drain beam color.", returnTypes = { ReturnType.NUMBER })
    public int getDrainColor(TileWandPedestal pedestal) {
        return pedestal.drainColor;
    }
}
