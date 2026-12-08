package com.mrfuzzihead.fuzziperipherals.content.railcraft;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import mods.railcraft.common.blocks.machine.alpha.TileSteamOven;

/** Steam-oven cooking state. */
@Asynchronous
@PeripheralTypeId("railcraft_steam_oven")
@FeatureGroup("fuzziperipherals-railcraft")
public final class RailcraftSteamOvenAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileSteamOven.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_railcraft_steam_oven";
    }

    @ScriptCallable(
        name = "getCookTime",
        description = "Ticks already spent on the current steam-oven cycle.",
        returnTypes = { ReturnType.NUMBER })
    public int getCookTime(TileSteamOven oven) {
        return oven.getCookTime();
    }

    @ScriptCallable(
        name = "getProgress",
        description = "Cooking progress as a percentage from 0 to 100.",
        returnTypes = { ReturnType.NUMBER })
    public int getProgress(TileSteamOven oven) {
        return Math.max(0, Math.min(100, oven.getCookProgressScaled(100)));
    }

    @ScriptCallable(
        name = "hasFinishedCycle",
        description = "Whether the last steam-oven batch has finished.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean hasFinishedCycle(TileSteamOven oven) {
        return oven.hasFinishedCycle();
    }
}
