package com.mrfuzzihead.fuzziperipherals.content.railcraft;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import mods.railcraft.common.blocks.machine.TileMultiBlockOven;

/** Shared cooking state for Railcraft coke ovens and blast furnaces. */
@Asynchronous
@PeripheralTypeId("railcraft_oven")
@FeatureGroup("fuzziperipherals-railcraft")
public final class RailcraftOvenAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileMultiBlockOven.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_railcraft_oven";
    }

    @ScriptCallable(
        name = "isCooking",
        description = "Whether the oven is currently cooking.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isCooking(TileMultiBlockOven oven) {
        return oven.isCooking();
    }

    @ScriptCallable(
        name = "isBurning",
        description = "Whether the oven is currently burning fuel.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isBurning(TileMultiBlockOven oven) {
        return oven.isBurning();
    }

    @ScriptCallable(
        name = "getCookTime",
        description = "Ticks already spent on the current cooking cycle.",
        returnTypes = { ReturnType.NUMBER })
    public int getCookTime(TileMultiBlockOven oven) {
        return oven.getCookTime();
    }

    @ScriptCallable(
        name = "getTotalCookTime",
        description = "Ticks required for one complete cooking cycle.",
        returnTypes = { ReturnType.NUMBER })
    public int getTotalCookTime(TileMultiBlockOven oven) {
        return oven.getTotalCookTime();
    }

    @ScriptCallable(
        name = "getProgress",
        description = "Cooking progress as a percentage from 0 to 100.",
        returnTypes = { ReturnType.NUMBER })
    public int getProgress(TileMultiBlockOven oven) {
        return Math.max(0, Math.min(100, oven.getCookProgressScaled(100)));
    }

    @ScriptCallable(
        name = "getBurnProgress",
        description = "Fuel burn progress as a percentage from 0 to 100.",
        returnTypes = { ReturnType.NUMBER })
    public int getBurnProgress(TileMultiBlockOven oven) {
        return Math.max(0, Math.min(100, oven.getBurnProgressScaled(100)));
    }
}
