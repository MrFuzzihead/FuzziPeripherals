package com.mrfuzzihead.fuzziperipherals.content.thaumcraft;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import thaumcraft.common.tiles.TileTubeBuffer;

/** Essentia buffer capacity and contents count. */
@Asynchronous
@PeripheralTypeId("thaumcraft_tube_buffer")
@FeatureGroup("fuzziperipherals-thaumcraft")
public final class ThaumcraftTubeBufferAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileTubeBuffer.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_thaumcraft_tube_buffer";
    }

    @ScriptCallable(name = "getMaxAmount", description = "Buffer capacity.", returnTypes = { ReturnType.NUMBER })
    public int getMaxAmount(TileTubeBuffer buffer) {
        return buffer.MAXAMOUNT;
    }

    @ScriptCallable(
        name = "getStoredAmount",
        description = "Total stored essentia.",
        returnTypes = { ReturnType.NUMBER })
    public int getStoredAmount(TileTubeBuffer buffer) {
        return buffer.aspects == null ? 0 : buffer.aspects.visSize();
    }
}
