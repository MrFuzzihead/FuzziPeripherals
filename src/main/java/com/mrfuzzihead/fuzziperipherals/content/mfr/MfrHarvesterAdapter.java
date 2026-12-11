package com.mrfuzzihead.fuzziperipherals.content.mfr;

import java.util.Map;

import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import powercrystals.minefactoryreloaded.tile.machine.TileEntityHarvester;

@PeripheralTypeId("mfr_harvester")
@FeatureGroup("fuzziperipherals-mfr")
public final class MfrHarvesterAdapter implements IPeripheralAdapter {

    private static final String SHEAR_LEAVES = "silkTouch";
    private static final String HARVEST_SHROOMS = "harvestSmallMushrooms";

    @Override
    public Class<?> getTargetClass() {
        return TileEntityHarvester.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_mfr_harvester";
    }

    @ScriptCallable(
        name = "getShearLeaves",
        description = "Whether the harvester shears leaves.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean getShearLeaves(TileEntityHarvester harvester) {
        return setting(harvester, SHEAR_LEAVES);
    }

    @ScriptCallable(name = "setShearLeaves", description = "Set leaf shearing.")
    public void setShearLeaves(TileEntityHarvester harvester,
        @Arg(name = "shearLeaves", description = "Shear leaves.") boolean shearLeaves) {
        set(harvester, SHEAR_LEAVES, shearLeaves);
    }

    @ScriptCallable(
        name = "getHarvestShrooms",
        description = "Whether the harvester harvests small mushrooms.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean getHarvestShrooms(TileEntityHarvester harvester) {
        return setting(harvester, HARVEST_SHROOMS);
    }

    @ScriptCallable(name = "setHarvestShrooms", description = "Set small-mushroom harvesting.")
    public void setHarvestShrooms(TileEntityHarvester harvester,
        @Arg(name = "harvestShrooms", description = "Harvest small mushrooms.") boolean harvestShrooms) {
        set(harvester, HARVEST_SHROOMS, harvestShrooms);
    }

    private static boolean setting(TileEntityHarvester harvester, String key) {
        Map<String, Boolean> settings = harvester.getSettings();
        return settings != null && Boolean.TRUE.equals(settings.get(key));
    }

    private static void set(TileEntityHarvester harvester, String key, boolean value) {
        Map<String, Boolean> settings = harvester.getSettings();
        if (settings != null) {
            settings.put(key, value);
            harvester.markDirty();
        }
    }
}
