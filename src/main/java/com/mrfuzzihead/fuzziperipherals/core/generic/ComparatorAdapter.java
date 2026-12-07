package com.mrfuzzihead.fuzziperipherals.core.generic;

import net.minecraft.tileentity.TileEntityComparator;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

@Asynchronous
@PeripheralTypeId("comparator")
@FeatureGroup("fuzziperipherals-vanilla")
public final class ComparatorAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileEntityComparator.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_vanilla_comparator";
    }

    @ScriptCallable(
        name = "getOutputSignal",
        description = "Get the comparator output signal from 0 to 15.",
        returnTypes = { ReturnType.NUMBER })
    public int getOutputSignal(TileEntityComparator comparator) {
        return comparator.getOutputSignal();
    }

    @ScriptCallable(
        name = "setOutputSignal",
        description = "Set the comparator output signal from 0 to 15.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean setOutputSignal(TileEntityComparator comparator,
        @Arg(name = "signal", description = "Signal from 0 to 15.") int signal) {
        comparator.setOutputSignal(Math.max(0, Math.min(15, signal)));
        comparator.markDirty();
        return true;
    }
}
