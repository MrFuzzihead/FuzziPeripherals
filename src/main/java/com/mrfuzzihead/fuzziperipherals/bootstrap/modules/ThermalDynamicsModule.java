package com.mrfuzzihead.fuzziperipherals.bootstrap.modules;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.bootstrap.IModule;
import com.mrfuzzihead.fuzziperipherals.content.cofh.ThermalDuctAdapter;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;

/** Optional Thermal Dynamics duct and attachment integration. */
public final class ThermalDynamicsModule implements IModule {

    @Override
    public String getId() {
        return "thermal_dynamics";
    }

    @Override
    public boolean canLoad() {
        return Config.coreEnabled && Config.adaptersEnabled
            && Config.thermalDynamicsEnabled
            && Loader.isModLoaded("CoFHCore")
            && Loader.isModLoaded("ThermalFoundation")
            && Loader.isModLoaded("ThermalDynamics");
    }

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        if (Config.thermalDynamicsDucts || Config.thermalDynamicsAttachments) {
            AdapterRegistry.register(new ThermalDuctAdapter());
        }
    }
}
