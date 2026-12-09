package com.mrfuzzihead.fuzziperipherals.bootstrap.modules;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.bootstrap.IModule;
import com.mrfuzzihead.fuzziperipherals.content.enderstorage.EnderStorageFrequencyAdapter;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;

/** Optional EnderStorage frequency/colour integration. */
public final class EnderStorageModule implements IModule {

    @Override
    public String getId() {
        return "enderstorage";
    }

    @Override
    public boolean canLoad() {
        return Config.coreEnabled && Config.adaptersEnabled
            && Config.enderStorageEnabled
            && Loader.isModLoaded("EnderStorage");
    }

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        AdapterRegistry.register(new EnderStorageFrequencyAdapter());
    }
}
