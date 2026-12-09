package com.mrfuzzihead.fuzziperipherals.content.mfr;

import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import powercrystals.minefactoryreloaded.tile.machine.TileEntityChunkLoader;

@PeripheralTypeId("mfr_chunk_loader")
@FeatureGroup("fuzziperipherals-mfr")
public final class MfrChunkLoaderAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileEntityChunkLoader.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_mfr_chunk_loader";
    }

    @ScriptCallable(name = "getRadius", description = "Chunk-loader radius.", returnTypes = { ReturnType.NUMBER })
    public int getRadius(TileEntityChunkLoader loader) {
        return loader.getRadius();
    }

    @ScriptCallable(name = "setRadius", description = "Set chunk-loader radius.")
    public void setRadius(TileEntityChunkLoader loader,
        @Arg(name = "radius", description = "Radius in chunks.") int radius) {
        loader.setRadius((short) radius);
    }
}
