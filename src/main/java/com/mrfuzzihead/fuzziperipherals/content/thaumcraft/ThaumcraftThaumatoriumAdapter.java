package com.mrfuzzihead.fuzziperipherals.content.thaumcraft;

import net.minecraft.item.ItemStack;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import thaumcraft.common.tiles.TileThaumatorium;

/** Thaumatorium recipe queue and active craft state. */
@Asynchronous
@PeripheralTypeId("thaumcraft_thaumatorium")
@FeatureGroup("fuzziperipherals-thaumcraft")
public final class ThaumcraftThaumatoriumAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileThaumatorium.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_thaumcraft_thaumatorium";
    }

    @ScriptCallable(
        name = "getCurrentCraft",
        description = "Current recipe index.",
        returnTypes = { ReturnType.NUMBER })
    public int getCurrentCraft(TileThaumatorium thaumatorium) {
        return thaumatorium.currentCraft;
    }

    @ScriptCallable(
        name = "getRecipeCount",
        description = "Number of queued recipes.",
        returnTypes = { ReturnType.NUMBER })
    public int getRecipeCount(TileThaumatorium thaumatorium) {
        return thaumatorium.recipeHash == null ? 0 : thaumatorium.recipeHash.size();
    }

    @ScriptCallable(
        name = "getMaxRecipes",
        description = "Maximum queued recipes.",
        returnTypes = { ReturnType.NUMBER })
    public int getMaxRecipes(TileThaumatorium thaumatorium) {
        return thaumatorium.maxRecipes;
    }

    @ScriptCallable(
        name = "getInput",
        description = "Current input item stack, or nil.",
        returnTypes = { ReturnType.TABLE })
    public ItemStack getInput(TileThaumatorium thaumatorium) {
        return thaumatorium.inputStack;
    }

    @ScriptCallable(
        name = "getCurrentOutput",
        description = "Current recipe output, or nil.",
        returnTypes = { ReturnType.TABLE })
    public ItemStack getCurrentOutput(TileThaumatorium thaumatorium) {
        return thaumatorium.getCurrentOutputRecipe();
    }

    @ScriptCallable(
        name = "getCurrentSuction",
        description = "Current suction aspect tag, or empty.",
        returnTypes = { ReturnType.STRING })
    public String getCurrentSuction(TileThaumatorium thaumatorium) {
        return ThaumcraftAspectUtils.tag(thaumatorium.currentSuction);
    }
}
