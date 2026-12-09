package com.mrfuzzihead.fuzziperipherals.bootstrap.modules;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.bootstrap.IModule;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;
import com.mrfuzzihead.fuzziperipherals.core.generic.BeaconAdapter;
import com.mrfuzzihead.fuzziperipherals.core.generic.ComparatorAdapter;
import com.mrfuzzihead.fuzziperipherals.core.generic.DaylightSensorAdapter;
import com.mrfuzzihead.fuzziperipherals.core.generic.FlowerPotAdapter;
import com.mrfuzzihead.fuzziperipherals.core.generic.JukeboxAdapter;
import com.mrfuzzihead.fuzziperipherals.core.generic.MobSpawnerAdapter;
import com.mrfuzzihead.fuzziperipherals.core.generic.SignAdapter;
import com.mrfuzzihead.fuzziperipherals.core.generic.SkullAdapter;
import com.mrfuzzihead.fuzziperipherals.core.meta.EntityMetadata;
import com.mrfuzzihead.fuzziperipherals.core.meta.ItemMetadata;
import com.mrfuzzihead.fuzziperipherals.core.meta.vanilla.VanillaEntityMetadata;
import com.mrfuzzihead.fuzziperipherals.core.meta.vanilla.VanillaItemMetadata;

import cpw.mods.fml.common.event.FMLPreInitializationEvent;

/** Decorator-only adapters for vanilla blocks. */
public final class VanillaModule implements IModule {

    @Override
    public String getId() {
        return "vanilla";
    }

    @Override
    public boolean canLoad() {
        return Config.coreEnabled && Config.adaptersEnabled && Config.vanillaEnabled;
    }

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        AdapterRegistry.register(new SignAdapter());
        AdapterRegistry.register(new ComparatorAdapter());
        AdapterRegistry.register(new BeaconAdapter());
        AdapterRegistry.register(new DaylightSensorAdapter());
        AdapterRegistry.register(new MobSpawnerAdapter());
        AdapterRegistry.register(new JukeboxAdapter());
        AdapterRegistry.register(new SkullAdapter());
        AdapterRegistry.register(new FlowerPotAdapter());
        ItemMetadata.register(new VanillaItemMetadata());
        EntityMetadata.register(new VanillaEntityMetadata());
    }
}
