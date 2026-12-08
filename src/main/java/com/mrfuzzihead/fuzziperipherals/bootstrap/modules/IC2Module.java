package com.mrfuzzihead.fuzziperipherals.bootstrap.modules;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.bootstrap.IModule;
import com.mrfuzzihead.fuzziperipherals.content.ic2.IC2BlastFurnaceAdapter;
import com.mrfuzzihead.fuzziperipherals.content.ic2.IC2CropAdapter;
import com.mrfuzzihead.fuzziperipherals.content.ic2.IC2ElectricItemMetadata;
import com.mrfuzzihead.fuzziperipherals.content.ic2.IC2HeatSourceAdapter;
import com.mrfuzzihead.fuzziperipherals.content.ic2.IC2KineticSourceAdapter;
import com.mrfuzzihead.fuzziperipherals.content.ic2.IC2MachineAdapter;
import com.mrfuzzihead.fuzziperipherals.content.ic2.IC2ReactorAdapter;
import com.mrfuzzihead.fuzziperipherals.content.ic2.IC2ReactorChamberAdapter;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;
import com.mrfuzzihead.fuzziperipherals.core.meta.ItemMetadata;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;

/** Optional IndustrialCraft 2 machine, reactor and crop integration. */
public final class IC2Module implements IModule {

    @Override
    public String getId() {
        return "ic2";
    }

    @Override
    public boolean canLoad() {
        return Config.coreEnabled && Config.adaptersEnabled && Config.ic2Enabled && Loader.isModLoaded("IC2");
    }

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        if (Config.ic2Machines) {
            AdapterRegistry.register(new IC2MachineAdapter());
            AdapterRegistry.register(new IC2BlastFurnaceAdapter());
        }
        if (Config.ic2Reactor) {
            AdapterRegistry.register(new IC2ReactorAdapter());
            AdapterRegistry.register(new IC2ReactorChamberAdapter());
        }
        if (Config.ic2Crops) {
            AdapterRegistry.register(new IC2CropAdapter());
        }
        if (Config.ic2HeatKinetic) {
            AdapterRegistry.register(new IC2HeatSourceAdapter());
            AdapterRegistry.register(new IC2KineticSourceAdapter());
        }
        if (Config.ic2ItemMetadata) {
            ItemMetadata.register(new IC2ElectricItemMetadata());
        }
    }
}
