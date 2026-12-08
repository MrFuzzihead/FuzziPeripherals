package com.mrfuzzihead.fuzziperipherals.content.forestry;

import java.util.ArrayList;
import java.util.List;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import forestry.api.farming.FarmDirection;
import forestry.api.farming.IFarmHousing;
import forestry.api.farming.IFarmLogic;
import forestry.api.multiblock.IFarmController;
import forestry.farming.multiblock.MultiblockLogicFarm;
import forestry.farming.tiles.TileFarmControl;

/** Read-only Forestry farm layout, fertilizer and logic names. */
@Asynchronous
@PeripheralTypeId("forestry_farm")
@FeatureGroup("fuzziperipherals-forestry")
public final class ForestryFarmAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileFarmControl.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_forestry_farm";
    }

    @ScriptCallable(
        name = "getCoords",
        description = "Farm controller coordinates as {x, y, z}.",
        returnTypes = { ReturnType.TABLE })
    public int[] getCoords(TileFarmControl farm) {
        IFarmHousing housing = housing(farm);
        return housing == null ? new int[0] : housing.getCoords();
    }

    @ScriptCallable(name = "getArea", description = "Farm area dimensions.", returnTypes = { ReturnType.TABLE })
    public int[] getArea(TileFarmControl farm) {
        IFarmHousing housing = housing(farm);
        return housing == null ? new int[0] : housing.getArea();
    }

    @ScriptCallable(name = "getOffset", description = "Farm offset dimensions.", returnTypes = { ReturnType.TABLE })
    public int[] getOffset(TileFarmControl farm) {
        IFarmHousing housing = housing(farm);
        return housing == null ? new int[0] : housing.getOffset();
    }

    @ScriptCallable(
        name = "getStoredFertilizer",
        description = "Stored fertilizer as a percentage from 0 to 100.",
        returnTypes = { ReturnType.NUMBER })
    public int getStoredFertilizer(TileFarmControl farm) {
        IFarmHousing housing = housing(farm);
        return housing == null ? 0 : Math.max(0, Math.min(100, housing.getStoredFertilizerScaled(100)));
    }

    @ScriptCallable(
        name = "getFarmLogicName",
        description = "Name of the logic installed on one side.",
        returnTypes = { ReturnType.STRING })
    public String getFarmLogicName(TileFarmControl farm,
        @Arg(name = "direction", description = "Farm direction: north, east, south or west.") FarmDirection direction) {
        IFarmHousing housing = housing(farm);
        IFarmLogic logic = housing == null ? null : housing.getFarmLogic(direction);
        return logic == null ? "" : logic.getName();
    }

    @ScriptCallable(
        name = "getFarmLogicNames",
        description = "Names of all installed farm logics.",
        returnTypes = { ReturnType.TABLE })
    public List<String> getFarmLogicNames(TileFarmControl farm) {
        List<String> result = new ArrayList<>();
        IFarmHousing housing = housing(farm);
        if (housing == null) {
            return result;
        }
        for (FarmDirection direction : FarmDirection.values()) {
            IFarmLogic logic = housing.getFarmLogic(direction);
            if (logic != null && logic.getName() != null) {
                result.add(logic.getName());
            }
        }
        return result;
    }

    private static IFarmHousing housing(TileFarmControl farm) {
        MultiblockLogicFarm logic = farm.getMultiblockLogic();
        if (logic == null) {
            return null;
        }
        IFarmController controller = logic.getController();
        return controller;
    }
}
