package com.mrfuzzihead.fuzziperipherals.content.thaumcraft;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import thaumcraft.common.tiles.TileNodeStabilizer;

/** Node-stabilizer lock and update state. */
@Asynchronous
@PeripheralTypeId("thaumcraft_node_stabilizer")
@FeatureGroup("fuzziperipherals-thaumcraft")
public final class ThaumcraftNodeStabilizerAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileNodeStabilizer.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_thaumcraft_node_stabilizer";
    }

    @ScriptCallable(name = "getLock", description = "Stabilizer lock value.", returnTypes = { ReturnType.NUMBER })
    public int getLock(TileNodeStabilizer stabilizer) {
        return stabilizer.lock;
    }

    @ScriptCallable(name = "getCount", description = "Stabilizer tick counter.", returnTypes = { ReturnType.NUMBER })
    public int getCount(TileNodeStabilizer stabilizer) {
        return stabilizer.count;
    }
}
