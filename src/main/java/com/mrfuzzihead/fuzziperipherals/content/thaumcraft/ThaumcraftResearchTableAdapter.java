package com.mrfuzzihead.fuzziperipherals.content.thaumcraft;

import java.util.List;
import java.util.Map;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import thaumcraft.common.tiles.TileResearchTable;

/** Research-table bonus aspect state. */
@Asynchronous
@PeripheralTypeId("thaumcraft_research_table")
@FeatureGroup("fuzziperipherals-thaumcraft")
public final class ThaumcraftResearchTableAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileResearchTable.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_thaumcraft_research_table";
    }

    @ScriptCallable(
        name = "getBonusAspects",
        description = "Research bonus aspects.",
        returnTypes = { ReturnType.TABLE })
    public List<Map<Object, Object>> getBonusAspects(TileResearchTable table) {
        return ThaumcraftAspectUtils.entries(table.bonusAspects);
    }
}
