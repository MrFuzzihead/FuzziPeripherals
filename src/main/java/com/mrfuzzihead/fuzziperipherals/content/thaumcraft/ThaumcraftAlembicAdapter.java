package com.mrfuzzihead.fuzziperipherals.content.thaumcraft;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import thaumcraft.common.tiles.TileAlembic;

/** Alembic contents and placement state. */
@Asynchronous
@PeripheralTypeId("thaumcraft_alembic")
@FeatureGroup("fuzziperipherals-thaumcraft")
public final class ThaumcraftAlembicAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileAlembic.class;
    }

    @Override
    public String getSourceId() {
        return "thaumcraft_alembic";
    }

    @ScriptCallable(
        name = "getAspect",
        description = "Stored aspect tag, or an empty string.",
        returnTypes = { ReturnType.STRING })
    public String getAspect(TileAlembic alembic) {
        return ThaumcraftAspectUtils.tag(alembic.aspect);
    }

    @ScriptCallable(
        name = "getAspectFilter",
        description = "Filtered aspect display name.",
        returnTypes = { ReturnType.STRING })
    public String getAspectFilter(TileAlembic alembic) {
        return ThaumcraftAspectUtils.name(alembic.aspectFilter);
    }

    @ScriptCallable(name = "getAmount", description = "Stored essentia amount.", returnTypes = { ReturnType.NUMBER })
    public int getAmount(TileAlembic alembic) {
        return alembic.amount;
    }

    @ScriptCallable(name = "getMaxAmount", description = "Alembic capacity.", returnTypes = { ReturnType.NUMBER })
    public int getMaxAmount(TileAlembic alembic) {
        return alembic.maxAmount;
    }

    @ScriptCallable(
        name = "isAboveFurnace",
        description = "Whether the alembic sits above a furnace.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isAboveFurnace(TileAlembic alembic) {
        return alembic.aboveFurnace;
    }

    @ScriptCallable(
        name = "isAboveAlembic",
        description = "Whether the alembic sits above another alembic.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isAboveAlembic(TileAlembic alembic) {
        return alembic.aboveAlembic;
    }
}
