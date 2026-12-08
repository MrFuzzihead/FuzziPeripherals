package com.mrfuzzihead.fuzziperipherals.content.thaumcraft;

import java.util.List;
import java.util.Map;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import thaumcraft.common.tiles.TileAlchemyFurnace;

/** Alchemy furnace progress, burn and vis state. */
@Asynchronous
@PeripheralTypeId("thaumcraft_alchemy_furnace")
@FeatureGroup("fuzziperipherals-thaumcraft")
public final class ThaumcraftAlchemyFurnaceAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileAlchemyFurnace.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_thaumcraft_alchemy_furnace";
    }

    @ScriptCallable(name = "getAspects", description = "Stored aspects.", returnTypes = { ReturnType.TABLE })
    public List<Map<Object, Object>> getAspects(TileAlchemyFurnace furnace) {
        return ThaumcraftAspectUtils.entries(furnace.aspects);
    }

    @ScriptCallable(name = "getVis", description = "Stored vis.", returnTypes = { ReturnType.NUMBER })
    public int getVis(TileAlchemyFurnace furnace) {
        return furnace.vis;
    }

    @ScriptCallable(
        name = "getProgress",
        description = "Cooking progress as a percentage from 0 to 100.",
        returnTypes = { ReturnType.NUMBER })
    public int getProgress(TileAlchemyFurnace furnace) {
        return Math.max(0, Math.min(100, furnace.getCookProgressScaled(100)));
    }

    @ScriptCallable(
        name = "getBurnProgress",
        description = "Fuel burn progress as a percentage from 0 to 100.",
        returnTypes = { ReturnType.NUMBER })
    public int getBurnProgress(TileAlchemyFurnace furnace) {
        return Math.max(0, Math.min(100, furnace.getBurnTimeRemainingScaled(100)));
    }

    @ScriptCallable(
        name = "isBurning",
        description = "Whether the furnace is burning fuel.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isBurning(TileAlchemyFurnace furnace) {
        return furnace.isBurning();
    }

    @ScriptCallable(name = "getSmeltTime", description = "Accumulated smelt time.", returnTypes = { ReturnType.NUMBER })
    public int getSmeltTime(TileAlchemyFurnace furnace) {
        return furnace.smeltTime;
    }
}
