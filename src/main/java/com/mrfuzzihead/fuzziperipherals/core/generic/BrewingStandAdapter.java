package com.mrfuzzihead.fuzziperipherals.core.generic;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.tileentity.TileEntityBrewingStand;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

/**
 * Generic machine state for the vanilla brewing stand. Brewing runs from 400 ticks down to zero, so the
 * percentage is reported as elapsed progress rather than exposing the countdown as if it were completion.
 */
@Asynchronous
@PeripheralTypeId("machine")
@FeatureGroup("fuzziperipherals-generic-machine")
public final class BrewingStandAdapter implements IPeripheralAdapter {

    private static final int BREW_TICKS = 400;

    @Override
    public Class<?> getTargetClass() {
        return TileEntityBrewingStand.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_generic_machine_brewing";
    }

    @ScriptCallable(
        name = "isRunning",
        description = "Whether the brewing stand is currently brewing.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isRunning(TileEntityBrewingStand stand) {
        return stand.getBrewTime() > 0;
    }

    @ScriptCallable(
        name = "getBrewTime",
        description = "Raw brewing countdown, from 400 down to 0.",
        returnTypes = { ReturnType.NUMBER })
    public int getBrewTime(TileEntityBrewingStand stand) {
        return Math.max(0, Math.min(BREW_TICKS, stand.getBrewTime()));
    }

    @ScriptCallable(
        name = "getProgress",
        description = "Brewing progress from 0 to 100.",
        returnTypes = { ReturnType.NUMBER })
    public int getProgress(TileEntityBrewingStand stand) {
        int remaining = Math.max(0, Math.min(BREW_TICKS, stand.getBrewTime()));
        return (BREW_TICKS - remaining) * 100 / BREW_TICKS;
    }

    @ScriptCallable(
        name = "getProgressTime",
        description = "Brewing progress as elapsed/total ticks, plus the raw countdown.",
        returnTypes = { ReturnType.TABLE })
    public Map<Object, Object> getProgressTime(TileEntityBrewingStand stand) {
        int remaining = Math.max(0, Math.min(BREW_TICKS, stand.getBrewTime()));
        Map<Object, Object> result = new LinkedHashMap<>();
        result.put("current", BREW_TICKS - remaining);
        result.put("total", BREW_TICKS);
        result.put("brewTime", remaining);
        return result;
    }

    @ScriptCallable(
        name = "getMachineClass",
        description = "The concrete tile class this adapter is reading, for diagnosing subclass shadowing.",
        returnTypes = { ReturnType.STRING })
    public String getMachineClass(TileEntityBrewingStand stand) {
        return stand.getClass()
            .getName();
    }

    @ScriptCallable(
        name = "getMachineType",
        description = "Identify the machine adapter that served this peripheral.",
        returnTypes = { ReturnType.STRING })
    public String getMachineType(TileEntityBrewingStand stand) {
        return "vanilla_brewing_stand";
    }
}
