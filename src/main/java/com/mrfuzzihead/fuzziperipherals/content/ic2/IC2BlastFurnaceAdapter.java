package com.mrfuzzihead.fuzziperipherals.content.ic2;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import ic2.core.block.machine.tileentity.TileEntityBlastFurnace;

/** Progress and heat view for the IC2 blast furnace, which is not an electric machine. */
@Asynchronous
@PeripheralTypeId("machine")
@FeatureGroup("fuzziperipherals-ic2")
public final class IC2BlastFurnaceAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileEntityBlastFurnace.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_ic2_blast_furnace";
    }

    @ScriptCallable(
        name = "isRunning",
        description = "Whether the blast furnace is currently processing.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isRunning(TileEntityBlastFurnace furnace) {
        return furnace.progress > 0;
    }

    @ScriptCallable(
        name = "getProgress",
        description = "Blast-furnace progress as a percentage from 0 to 100.",
        returnTypes = { ReturnType.NUMBER })
    public int getProgress(TileEntityBlastFurnace furnace) {
        return Math.max(0, Math.min(100, furnace.getprogresspercent()));
    }

    @ScriptCallable(name = "getHeat", description = "Current blast-furnace heat.", returnTypes = { ReturnType.NUMBER })
    public int getHeat(TileEntityBlastFurnace furnace) {
        return furnace.heat;
    }

    @ScriptCallable(
        name = "getMaxHeat",
        description = "Maximum blast-furnace heat.",
        returnTypes = { ReturnType.NUMBER })
    public int getMaxHeat(TileEntityBlastFurnace furnace) {
        return TileEntityBlastFurnace.maxHeat;
    }

    @ScriptCallable(
        name = "isHot",
        description = "Whether the blast furnace is hot enough.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isHot(TileEntityBlastFurnace furnace) {
        return furnace.isHot();
    }
}
