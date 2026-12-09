package com.mrfuzzihead.fuzziperipherals.content.mfr;

import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import powercrystals.minefactoryreloaded.tile.machine.TileEntityAutoAnvil;

/** MFR auto-anvil repair-only toggle. */
@PeripheralTypeId("mfr_auto_anvil")
@FeatureGroup("fuzziperipherals-mfr")
public final class MfrAutoAnvilAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileEntityAutoAnvil.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_mfr_auto_anvil";
    }

    @ScriptCallable(
        name = "getRepairOnly",
        description = "Whether the auto-anvil only repairs.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean getRepairOnly(TileEntityAutoAnvil anvil) {
        return anvil.getRepairOnly();
    }

    @ScriptCallable(name = "setRepairOnly", description = "Set auto-anvil repair-only mode.")
    public void setRepairOnly(TileEntityAutoAnvil anvil,
        @Arg(name = "repair", description = "Repair-only mode.") boolean repair) {
        anvil.setRepairOnly(repair);
    }
}
