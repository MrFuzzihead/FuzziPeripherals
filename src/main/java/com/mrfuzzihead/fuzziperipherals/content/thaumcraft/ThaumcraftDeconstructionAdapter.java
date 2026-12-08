package com.mrfuzzihead.fuzziperipherals.content.thaumcraft;

import net.minecraft.inventory.ISidedInventory;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import thaumcraft.common.tiles.TileDeconstructionTable;

/** Deconstruction-table item, aspect and progress state. */
@Asynchronous
@PeripheralTypeId("thaumcraft_deconstructor")
@FeatureGroup("fuzziperipherals-thaumcraft")
public final class ThaumcraftDeconstructionAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileDeconstructionTable.class;
    }

    @Override
    public String getSourceId() {
        return "thaumcraft_deconstructor";
    }

    @ScriptCallable(
        name = "hasAspect",
        description = "Whether an aspect has been extracted.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean hasAspect(TileDeconstructionTable table) {
        return table.aspect != null;
    }

    @ScriptCallable(
        name = "getAspect",
        description = "Extracted aspect tag, or an empty string.",
        returnTypes = { ReturnType.STRING })
    public String getAspect(TileDeconstructionTable table) {
        return ThaumcraftAspectUtils.tag(table.aspect);
    }

    @ScriptCallable(
        name = "hasItem",
        description = "Whether an item is in the input slot.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean hasItem(TileDeconstructionTable table) {
        return table instanceof ISidedInventory && ((ISidedInventory) table).getStackInSlot(0) != null;
    }

    @ScriptCallable(
        name = "getBreakTime",
        description = "Remaining deconstruction ticks.",
        returnTypes = { ReturnType.NUMBER })
    public int getBreakTime(TileDeconstructionTable table) {
        return table.breaktime;
    }

    @ScriptCallable(
        name = "getProgress",
        description = "Deconstruction progress as a percentage from 0 to 100.",
        returnTypes = { ReturnType.NUMBER })
    public int getProgress(TileDeconstructionTable table) {
        return Math.max(0, Math.min(100, (40 - table.breaktime) * 100 / 40));
    }
}
