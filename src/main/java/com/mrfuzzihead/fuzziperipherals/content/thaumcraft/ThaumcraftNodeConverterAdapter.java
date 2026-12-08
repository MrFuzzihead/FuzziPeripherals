package com.mrfuzzihead.fuzziperipherals.content.thaumcraft;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import thaumcraft.common.tiles.TileNodeConverter;

/** Node-converter status. */
@Asynchronous
@PeripheralTypeId("thaumcraft_node_converter")
@FeatureGroup("fuzziperipherals-thaumcraft")
public final class ThaumcraftNodeConverterAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileNodeConverter.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_thaumcraft_node_converter";
    }

    @ScriptCallable(name = "getStatus", description = "Current converter status.", returnTypes = { ReturnType.NUMBER })
    public int getStatus(TileNodeConverter converter) {
        return converter.status;
    }

    @ScriptCallable(name = "getCount", description = "Converter tick counter.", returnTypes = { ReturnType.NUMBER })
    public int getCount(TileNodeConverter converter) {
        return converter.count;
    }
}
