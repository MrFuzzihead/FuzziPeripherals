package com.mrfuzzihead.fuzziperipherals.bootstrap.modules;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.bootstrap.IModule;
import com.mrfuzzihead.fuzziperipherals.content.cofh.ThermalCacheAdapter;
import com.mrfuzzihead.fuzziperipherals.content.cofh.ThermalDynamoAdapter;
import com.mrfuzzihead.fuzziperipherals.content.cofh.ThermalLightAdapter;
import com.mrfuzzihead.fuzziperipherals.content.cofh.ThermalMachineAdapter;
import com.mrfuzzihead.fuzziperipherals.content.cofh.ThermalTankAdapter;
import com.mrfuzzihead.fuzziperipherals.content.cofh.ThermalTesseractAdapter;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;

/** Optional Thermal Expansion machine, tesseract, storage and light integration. */
public final class ThermalExpansionModule implements IModule {

    @Override
    public String getId() {
        return "thermal_expansion";
    }

    @Override
    public boolean canLoad() {
        return Config.coreEnabled && Config.adaptersEnabled
            && Config.thermalExpansionEnabled
            && Loader.isModLoaded("CoFHCore")
            && Loader.isModLoaded("ThermalExpansion");
    }

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        if (Config.thermalExpansionMachines) {
            AdapterRegistry.register(new ThermalMachineAdapter());
            AdapterRegistry.register(new ThermalDynamoAdapter());
        }
        if (Config.thermalExpansionTesseract) {
            AdapterRegistry.register(new ThermalTesseractAdapter());
        }
        if (Config.thermalExpansionStorage) {
            AdapterRegistry.register(new ThermalCacheAdapter());
            AdapterRegistry.register(new ThermalTankAdapter());
        }
        if (Config.thermalExpansionLight) {
            AdapterRegistry.register(new ThermalLightAdapter());
        }
    }
}
