package com.mrfuzzihead.fuzziperipherals.content.thaumcraft;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import thaumcraft.common.tiles.TileArcaneFurnace;

/** Arcane furnace cooking progress. */
@Asynchronous
@PeripheralTypeId("thaumcraft_arcane_furnace")
@FeatureGroup("fuzziperipherals-thaumcraft")
public final class ThaumcraftArcaneFurnaceAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileArcaneFurnace.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_thaumcraft_arcane_furnace";
    }

    @ScriptCallable(name = "getCookTime", description = "Remaining cook ticks.", returnTypes = { ReturnType.NUMBER })
    public int getCookTime(TileArcaneFurnace furnace) {
        return furnace.furnaceCookTime;
    }

    @ScriptCallable(
        name = "getMaxCookTime",
        description = "Cook ticks for the current batch.",
        returnTypes = { ReturnType.NUMBER })
    public int getMaxCookTime(TileArcaneFurnace furnace) {
        return furnace.furnaceMaxCookTime;
    }

    @ScriptCallable(
        name = "getProgress",
        description = "Cooking progress as a percentage from 0 to 100.",
        returnTypes = { ReturnType.NUMBER })
    public int getProgress(TileArcaneFurnace furnace) {
        if (furnace.furnaceMaxCookTime <= 0) {
            return 0;
        }
        return Math.max(
            0,
            Math.min(100, (furnace.furnaceMaxCookTime - furnace.furnaceCookTime) * 100 / furnace.furnaceMaxCookTime));
    }

    @ScriptCallable(
        name = "getSpeedyTime",
        description = "Remaining vis-speed boost ticks.",
        returnTypes = { ReturnType.NUMBER })
    public int getSpeedyTime(TileArcaneFurnace furnace) {
        return furnace.speedyTime;
    }

    @ScriptCallable(
        name = "isCooking",
        description = "Whether the furnace is cooking.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isCooking(TileArcaneFurnace furnace) {
        return furnace.furnaceCookTime > 0;
    }
}
