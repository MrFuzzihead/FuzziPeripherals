package com.mrfuzzihead.fuzziperipherals.bootstrap.modules;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.bootstrap.IModule;
import com.mrfuzzihead.fuzziperipherals.content.tmechworks.TinkersDrawbridgeAdapter;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;

/** Optional Tinkers' Mechworks drawbridge integration. */
public final class TinkersMechworksModule implements IModule {

    @Override
    public String getId() {
        return "tmechworks";
    }

    @Override
    public boolean canLoad() {
        return Config.coreEnabled && Config.adaptersEnabled
            && Config.tinkersMechworksEnabled
            && (Loader.isModLoaded("TinkersMechworks") || Loader.isModLoaded("TMechworks")
                || Loader.isModLoaded("TConstruct"));
    }

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        AdapterRegistry.register(new TinkersDrawbridgeAdapter());
    }
}
