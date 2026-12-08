package com.mrfuzzihead.fuzziperipherals.content.railcraft;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import mods.railcraft.common.blocks.machine.beta.TileEngine;

/** Steam-engine energy, piston and heat-stage state. */
@Asynchronous
@PeripheralTypeId("railcraft_steam_engine")
@FeatureGroup("fuzziperipherals-railcraft")
public final class RailcraftEngineAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileEngine.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_railcraft_steam_engine";
    }

    @ScriptCallable(name = "getEnergy", description = "Stored engine energy.", returnTypes = { ReturnType.NUMBER })
    public int getEnergy(TileEngine engine) {
        return engine.getEnergy();
    }

    @ScriptCallable(name = "getMaxEnergy", description = "Maximum engine energy.", returnTypes = { ReturnType.NUMBER })
    public int getMaxEnergy(TileEngine engine) {
        return engine.maxEnergy();
    }

    @ScriptCallable(
        name = "getEnergyLevel",
        description = "Normalized engine energy level from 0 to 1.",
        returnTypes = { ReturnType.NUMBER })
    public double getEnergyLevel(TileEngine engine) {
        return engine.getEnergyLevel();
    }

    @ScriptCallable(
        name = "getEnergyStage",
        description = "Current engine heat stage name.",
        returnTypes = { ReturnType.STRING })
    public String getEnergyStage(TileEngine engine) {
        return engine.getEnergyStage()
            .name();
    }

    @ScriptCallable(
        name = "getCurrentOutput",
        description = "Current engine output.",
        returnTypes = { ReturnType.NUMBER })
    public float getCurrentOutput(TileEngine engine) {
        return engine.getCurrentOutput();
    }

    @ScriptCallable(name = "getPistonSpeed", description = "Current piston speed.", returnTypes = { ReturnType.NUMBER })
    public double getPistonSpeed(TileEngine engine) {
        return engine.getPistonSpeed();
    }

    @ScriptCallable(
        name = "getProgress",
        description = "Current piston progress from 0 to 1.",
        returnTypes = { ReturnType.NUMBER })
    public float getProgress(TileEngine engine) {
        return engine.getProgress();
    }

    @ScriptCallable(
        name = "isActive",
        description = "Whether the engine is currently active.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isActive(TileEngine engine) {
        return engine.isActive();
    }

    @ScriptCallable(
        name = "isPowered",
        description = "Whether the engine has a redstone signal.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isPowered(TileEngine engine) {
        return engine.isPowered();
    }
}
