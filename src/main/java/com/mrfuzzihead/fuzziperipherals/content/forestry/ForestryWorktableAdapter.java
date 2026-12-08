package com.mrfuzzihead.fuzziperipherals.content.forestry;

import net.minecraft.item.ItemStack;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import forestry.factory.tiles.TileWorktable;

/** Read-only Forestry worktable recipe state. */
@Asynchronous
@PeripheralTypeId("forestry_worktable")
@FeatureGroup("fuzziperipherals-forestry")
public final class ForestryWorktableAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileWorktable.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_forestry_worktable";
    }

    @ScriptCallable(
        name = "hasRecipeConflict",
        description = "Whether multiple recipes share the current inputs.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean hasRecipeConflict(TileWorktable table) {
        return table.hasRecipeConflict();
    }

    @ScriptCallable(
        name = "getResult",
        description = "Current crafting result, or nil.",
        returnTypes = { ReturnType.TABLE })
    public ItemStack getResult(TileWorktable table) {
        return table.getResult();
    }

    @ScriptCallable(
        name = "getIngredientsStorage",
        description = "Current ingredients storage mode.",
        returnTypes = { ReturnType.STRING })
    public String getIngredientsStorage(TileWorktable table) {
        return table.getIngredientsStorage() == null ? ""
            : table.getIngredientsStorage()
                .name();
    }
}
