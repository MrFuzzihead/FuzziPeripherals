package com.mrfuzzihead.fuzziperipherals.content.forestry;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import forestry.core.tiles.TileEngine;

/** Read-only Forestry engine output, heat and burn state. */
@Asynchronous
@PeripheralTypeId("forestry_engine")
@FeatureGroup("fuzziperipherals-forestry")
public final class ForestryEngineAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileEngine.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_forestry_engine";
    }

    @ScriptCallable(
        name = "isActive",
        description = "Whether the engine is active.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isActive(TileEngine engine) {
        return engine.isActive();
    }

    @ScriptCallable(
        name = "getCurrentOutput",
        description = "Current engine output.",
        returnTypes = { ReturnType.NUMBER })
    public int getCurrentOutput(TileEngine engine) {
        return engine.getCurrentOutput();
    }

    @ScriptCallable(name = "getHeat", description = "Current engine heat.", returnTypes = { ReturnType.NUMBER })
    public int getHeat(TileEngine engine) {
        return engine.getHeat();
    }

    @ScriptCallable(
        name = "getTemperatureState",
        description = "Engine temperature state name.",
        returnTypes = { ReturnType.STRING })
    public String getTemperatureState(TileEngine engine) {
        return engine.getTemperatureState() == null ? ""
            : engine.getTemperatureState()
                .name();
    }

    @ScriptCallable(
        name = "getProgress",
        description = "Engine piston progress from 0 to 1.",
        returnTypes = { ReturnType.NUMBER })
    public float getProgress(TileEngine engine) {
        return engine.progress;
    }

    @ScriptCallable(
        name = "getBurnTimeRemaining",
        description = "Remaining fuel burn time as a percentage from 0 to 100.",
        returnTypes = { ReturnType.NUMBER })
    public int getBurnTimeRemaining(TileEngine engine) {
        return Math.max(0, Math.min(100, engine.getBurnTimeRemainingScaled(100)));
    }

    @ScriptCallable(
        name = "getStoredEnergy",
        description = "Stored engine energy.",
        returnTypes = { ReturnType.NUMBER })
    public int getStoredEnergy(TileEngine engine) {
        return engine.getEnergyManager() == null ? 0
            : engine.getEnergyManager()
                .getTotalEnergyStored();
    }

    @ScriptCallable(
        name = "getMaxStoredEnergy",
        description = "Maximum engine energy.",
        returnTypes = { ReturnType.NUMBER })
    public int getMaxStoredEnergy(TileEngine engine) {
        return engine.getEnergyManager() == null ? 0
            : engine.getEnergyManager()
                .getMaxEnergyStored();
    }
}
