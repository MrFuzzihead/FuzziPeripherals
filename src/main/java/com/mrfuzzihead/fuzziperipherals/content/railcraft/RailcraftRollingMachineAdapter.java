package com.mrfuzzihead.fuzziperipherals.content.railcraft;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import mods.railcraft.common.blocks.machine.alpha.TileRollingMachine;

/** Rolling-machine progress and keep-last mode. */
@Asynchronous
@PeripheralTypeId("railcraft_rolling_machine")
@FeatureGroup("fuzziperipherals-railcraft")
public final class RailcraftRollingMachineAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileRollingMachine.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_railcraft_rolling_machine";
    }

    @ScriptCallable(
        name = "getProgress",
        description = "Rolling progress as a percentage from 0 to 100.",
        returnTypes = { ReturnType.NUMBER })
    public int getProgress(TileRollingMachine machine) {
        return Math.max(0, Math.min(100, machine.getProgressScaled(100)));
    }

    @ScriptCallable(
        name = "getProgressTime",
        description = "Ticks already spent on the current rolling operation.",
        returnTypes = { ReturnType.NUMBER })
    public int getProgressTime(TileRollingMachine machine) {
        return machine.getProgress();
    }

    @ScriptCallable(
        name = "canMakeMore",
        description = "Whether the machine can make another item with the current recipe.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean canMakeMore(TileRollingMachine machine) {
        return machine.canMakeMore();
    }

    @ScriptCallable(
        name = "getUseLast",
        description = "Whether the rolling machine keeps the last recipe.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean getUseLast(TileRollingMachine machine) {
        return machine.useLast;
    }

    @ScriptCallable(
        name = "setUseLast",
        description = "Set whether the rolling machine keeps the last recipe.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean setUseLast(TileRollingMachine machine,
        @Arg(name = "useLast", description = "Whether to keep the last recipe.") boolean useLast) {
        machine.useLast = useLast;
        return machine.useLast;
    }
}
