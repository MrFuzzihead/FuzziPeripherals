package com.mrfuzzihead.fuzziperipherals.bootstrap.modules;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.bootstrap.IModule;
import com.mrfuzzihead.fuzziperipherals.content.mfr.MfrAutoAnvilAdapter;
import com.mrfuzzihead.fuzziperipherals.content.mfr.MfrAutoDisenchanterAdapter;
import com.mrfuzzihead.fuzziperipherals.content.mfr.MfrAutoEnchanterAdapter;
import com.mrfuzzihead.fuzziperipherals.content.mfr.MfrAutoJukeboxAdapter;
import com.mrfuzzihead.fuzziperipherals.content.mfr.MfrAutoSpawnerAdapter;
import com.mrfuzzihead.fuzziperipherals.content.mfr.MfrChronotyperAdapter;
import com.mrfuzzihead.fuzziperipherals.content.mfr.MfrChunkLoaderAdapter;
import com.mrfuzzihead.fuzziperipherals.content.mfr.MfrDeepStorageAdapter;
import com.mrfuzzihead.fuzziperipherals.content.mfr.MfrEjectorAdapter;
import com.mrfuzzihead.fuzziperipherals.content.mfr.MfrHarvesterAdapter;
import com.mrfuzzihead.fuzziperipherals.content.mfr.MfrSafariNetMetadata;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;
import com.mrfuzzihead.fuzziperipherals.core.meta.ItemMetadata;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;

/** Optional MineFactory Reloaded machine, storage and Safari Net integration. */
public final class MfrModule implements IModule {

    @Override
    public String getId() {
        return "mfr";
    }

    @Override
    public boolean canLoad() {
        return Config.coreEnabled && Config.adaptersEnabled
            && Config.mfrEnabled
            && Loader.isModLoaded("MineFactoryReloaded");
    }

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        AdapterRegistry.register(new MfrAutoAnvilAdapter());
        AdapterRegistry.register(new MfrAutoDisenchanterAdapter());
        AdapterRegistry.register(new MfrAutoEnchanterAdapter());
        AdapterRegistry.register(new MfrAutoJukeboxAdapter());
        AdapterRegistry.register(new MfrAutoSpawnerAdapter());
        AdapterRegistry.register(new MfrChronotyperAdapter());
        AdapterRegistry.register(new MfrChunkLoaderAdapter());
        AdapterRegistry.register(new MfrEjectorAdapter());
        AdapterRegistry.register(new MfrHarvesterAdapter());
        if (classExists("powercrystals.minefactoryreloaded.api.IDeepStorageUnit")) {
            AdapterRegistry.register(new MfrDeepStorageAdapter());
        }
        ItemMetadata.register(new MfrSafariNetMetadata());
    }

    private static boolean classExists(String name) {
        try {
            Class.forName(name, false, MfrModule.class.getClassLoader());
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }
}
