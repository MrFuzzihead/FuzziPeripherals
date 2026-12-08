package com.mrfuzzihead.fuzziperipherals.bootstrap.modules;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.bootstrap.IModule;
import com.mrfuzzihead.fuzziperipherals.content.forestry.ForestryAnalyzerAdapter;
import com.mrfuzzihead.fuzziperipherals.content.forestry.ForestryBeeHousingAdapter;
import com.mrfuzzihead.fuzziperipherals.content.forestry.ForestryEngineAdapter;
import com.mrfuzzihead.fuzziperipherals.content.forestry.ForestryEntityMetadata;
import com.mrfuzzihead.fuzziperipherals.content.forestry.ForestryFarmAdapter;
import com.mrfuzzihead.fuzziperipherals.content.forestry.ForestryIndividualMetadata;
import com.mrfuzzihead.fuzziperipherals.content.forestry.ForestryMoistenerAdapter;
import com.mrfuzzihead.fuzziperipherals.content.forestry.ForestryPoweredMachineAdapter;
import com.mrfuzzihead.fuzziperipherals.content.forestry.ForestryRaintankAdapter;
import com.mrfuzzihead.fuzziperipherals.content.forestry.ForestryWorktableAdapter;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;
import com.mrfuzzihead.fuzziperipherals.core.meta.EntityMetadata;
import com.mrfuzzihead.fuzziperipherals.core.meta.ItemMetadata;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;

/** Optional Forestry bee, machine, analyzer, farm, engine and metadata integration. */
public final class ForestryModule implements IModule {

    @Override
    public String getId() {
        return "forestry";
    }

    @Override
    public boolean canLoad() {
        return Config.coreEnabled && Config.adaptersEnabled && Config.forestryEnabled && Loader.isModLoaded("Forestry");
    }

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        if (Config.forestryBees) {
            AdapterRegistry.register(new ForestryBeeHousingAdapter());
        }
        if (Config.forestryMachines) {
            AdapterRegistry.register(new ForestryPoweredMachineAdapter());
            AdapterRegistry.register(new ForestryRaintankAdapter());
            AdapterRegistry.register(new ForestryWorktableAdapter());
            AdapterRegistry.register(new ForestryMoistenerAdapter());
        }
        if (Config.forestryAnalyzer) {
            AdapterRegistry.register(new ForestryAnalyzerAdapter());
        }
        if (Config.forestryFarming) {
            AdapterRegistry.register(new ForestryFarmAdapter());
        }
        if (Config.forestryEngines) {
            AdapterRegistry.register(new ForestryEngineAdapter());
        }
        if (Config.forestryItems) {
            ItemMetadata.register(new ForestryIndividualMetadata());
        }
        if (Config.forestryEntities) {
            EntityMetadata.register(new ForestryEntityMetadata());
        }
    }
}
