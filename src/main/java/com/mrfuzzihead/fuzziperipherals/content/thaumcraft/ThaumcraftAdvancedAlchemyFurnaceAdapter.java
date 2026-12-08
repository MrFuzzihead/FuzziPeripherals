package com.mrfuzzihead.fuzziperipherals.content.thaumcraft;

import java.util.List;
import java.util.Map;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import thaumcraft.common.tiles.TileAlchemyFurnaceAdvanced;

/** Advanced alchemy furnace vis, heat and power state. */
@Asynchronous
@PeripheralTypeId("thaumcraft_advanced_alchemy_furnace")
@FeatureGroup("fuzziperipherals-thaumcraft")
public final class ThaumcraftAdvancedAlchemyFurnaceAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileAlchemyFurnaceAdvanced.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_thaumcraft_advanced_alchemy_furnace";
    }

    @ScriptCallable(name = "getAspects", description = "Stored aspects.", returnTypes = { ReturnType.TABLE })
    public List<Map<Object, Object>> getAspects(TileAlchemyFurnaceAdvanced furnace) {
        return ThaumcraftAspectUtils.entries(furnace.aspects);
    }

    @ScriptCallable(name = "getVis", description = "Stored vis.", returnTypes = { ReturnType.NUMBER })
    public int getVis(TileAlchemyFurnaceAdvanced furnace) {
        return furnace.vis;
    }

    @ScriptCallable(name = "getMaxVis", description = "Maximum vis.", returnTypes = { ReturnType.NUMBER })
    public int getMaxVis(TileAlchemyFurnaceAdvanced furnace) {
        return furnace.maxVis;
    }

    @ScriptCallable(name = "getHeat", description = "Current heat.", returnTypes = { ReturnType.NUMBER })
    public int getHeat(TileAlchemyFurnaceAdvanced furnace) {
        return furnace.heat;
    }

    @ScriptCallable(name = "getPower1", description = "First power value.", returnTypes = { ReturnType.NUMBER })
    public int getPower1(TileAlchemyFurnaceAdvanced furnace) {
        return furnace.power1;
    }

    @ScriptCallable(name = "getPower2", description = "Second power value.", returnTypes = { ReturnType.NUMBER })
    public int getPower2(TileAlchemyFurnaceAdvanced furnace) {
        return furnace.power2;
    }

    @ScriptCallable(name = "getMaxPower", description = "Maximum power.", returnTypes = { ReturnType.NUMBER })
    public int getMaxPower(TileAlchemyFurnaceAdvanced furnace) {
        return furnace.maxPower;
    }

    @ScriptCallable(
        name = "isDestroy",
        description = "Whether the furnace is in destroy mode.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isDestroy(TileAlchemyFurnaceAdvanced furnace) {
        return furnace.destroy;
    }
}
