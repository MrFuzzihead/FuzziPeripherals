package com.mrfuzzihead.fuzziperipherals.content.railcraft;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import mods.railcraft.common.blocks.machine.beta.TileBoilerFirebox;

/** Boiler firebox state, heat and burn progress. */
@Asynchronous
@PeripheralTypeId("railcraft_boiler")
@FeatureGroup("fuzziperipherals-railcraft")
public final class RailcraftBoilerAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileBoilerFirebox.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_railcraft_boiler";
    }

    @ScriptCallable(
        name = "isBurning",
        description = "Whether the boiler firebox is currently burning fuel.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isBurning(TileBoilerFirebox firebox) {
        return firebox.isBurning();
    }

    @ScriptCallable(name = "getHeat", description = "Current boiler heat.", returnTypes = { ReturnType.NUMBER })
    public double getHeat(TileBoilerFirebox firebox) {
        return firebox.boiler.getHeat();
    }

    @ScriptCallable(name = "getMaxHeat", description = "Maximum boiler heat.", returnTypes = { ReturnType.NUMBER })
    public double getMaxHeat(TileBoilerFirebox firebox) {
        return firebox.boiler.getMaxHeat();
    }

    @ScriptCallable(
        name = "getHeatLevel",
        description = "Boiler heat as a normalized level.",
        returnTypes = { ReturnType.NUMBER })
    public double getHeatLevel(TileBoilerFirebox firebox) {
        return firebox.boiler.getHeatLevel();
    }

    @ScriptCallable(
        name = "isBoiling",
        description = "Whether the boiler is hot enough to produce steam.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isBoiling(TileBoilerFirebox firebox) {
        return firebox.boiler.isBoiling();
    }

    @ScriptCallable(
        name = "isSuperHeated",
        description = "Whether the boiler is super-heated.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isSuperHeated(TileBoilerFirebox firebox) {
        return firebox.boiler.isSuperHeated();
    }

    @ScriptCallable(
        name = "hasFuel",
        description = "Whether the boiler has usable fuel.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean hasFuel(TileBoilerFirebox firebox) {
        return firebox.boiler.hasFuel();
    }

    @ScriptCallable(
        name = "getBurnProgress",
        description = "Current fuel burn progress as a percentage from 0 to 100.",
        returnTypes = { ReturnType.NUMBER })
    public int getBurnProgress(TileBoilerFirebox firebox) {
        return Math.max(0, Math.min(100, firebox.boiler.getBurnProgressScaled(100)));
    }
}
