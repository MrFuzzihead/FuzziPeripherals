package com.mrfuzzihead.fuzziperipherals.content.forestry;

import java.util.Map;

import net.minecraft.item.ItemStack;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import forestry.core.tiles.TileAnalyzer;

/** Read-only analyzer display specimen. */
@Asynchronous
@PeripheralTypeId("forestry_analyzer")
@FeatureGroup("fuzziperipherals-forestry")
public final class ForestryAnalyzerAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileAnalyzer.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_forestry_analyzer";
    }

    @ScriptCallable(
        name = "getDisplayedStack",
        description = "Item stack currently shown by the analyzer.",
        returnTypes = { ReturnType.TABLE })
    public ItemStack getDisplayedStack(TileAnalyzer analyzer) {
        return analyzer.getIndividualOnDisplay();
    }

    @ScriptCallable(
        name = "getDisplayedIndividual",
        description = "Individual shown by the analyzer, or nil.",
        returnTypes = { ReturnType.TABLE })
    public Map<Object, Object> getDisplayedIndividual(TileAnalyzer analyzer) {
        forestry.api.genetics.IIndividual individual = ForestryIndividualUtils
            .getIndividual(analyzer.getIndividualOnDisplay());
        return individual == null ? null : ForestryIndividualUtils.describe(individual);
    }
}
