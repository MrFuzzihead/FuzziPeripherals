package com.mrfuzzihead.fuzziperipherals.content.mfr;

import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import powercrystals.minefactoryreloaded.tile.machine.TileEntityChronotyper;

@PeripheralTypeId("mfr_chronotyper")
@FeatureGroup("fuzziperipherals-mfr")
public final class MfrChronotyperAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileEntityChronotyper.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_mfr_chronotyper";
    }

    @ScriptCallable(
        name = "getMoveAdults",
        description = "Whether adults are moved.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean getMoveAdults(TileEntityChronotyper chronotyper) {
        return chronotyper.getMoveOld();
    }

    @ScriptCallable(name = "setMoveAdults", description = "Set whether adults are moved.")
    public void setMoveAdults(TileEntityChronotyper chronotyper,
        @Arg(name = "adults", description = "Move adults.") boolean adults) {
        chronotyper.setMoveOld(adults);
    }
}
