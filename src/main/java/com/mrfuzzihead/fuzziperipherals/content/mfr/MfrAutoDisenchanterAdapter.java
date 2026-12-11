package com.mrfuzzihead.fuzziperipherals.content.mfr;

import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import powercrystals.minefactoryreloaded.tile.machine.TileEntityAutoDisenchanter;

@PeripheralTypeId("mfr_auto_disenchanter")
@FeatureGroup("fuzziperipherals-mfr")
public final class MfrAutoDisenchanterAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileEntityAutoDisenchanter.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_mfr_auto_disenchanter";
    }

    @ScriptCallable(
        name = "getRepeat",
        description = "Whether disenchanting repeats.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean getRepeat(TileEntityAutoDisenchanter disenchanter) {
        return disenchanter.getRepeatDisenchant();
    }

    @ScriptCallable(name = "setRepeat", description = "Set repeating disenchant mode.")
    public void setRepeat(TileEntityAutoDisenchanter disenchanter,
        @Arg(name = "repeat", description = "Repeat disenchanting.") boolean repeat) {
        disenchanter.setRepeatDisenchant(repeat);
    }
}
