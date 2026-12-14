package com.mrfuzzihead.fuzziperipherals.bootstrap.modules;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.bootstrap.IModule;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesCaptureEvents;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesComputerApiFactory;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesHostAdapter;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesPocketHostAdapter;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesResolutionEvents;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesServerEvents;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesNetwork;

import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import dan200.computercraft.core.lua.lib.LuaEnvironment;

/** Glasses module: item, fixed-Computer/Turtle host API, debug host, adapter and S2C channel. */
public final class GlassesModule implements IModule {

    @Override
    public String getId() {
        return "glasses";
    }

    @Override
    public boolean canLoad() {
        return Config.coreEnabled && Config.adaptersEnabled && Config.glassesEnabled;
    }

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        ContentRegistry.registerGlasses();
        AdapterRegistry.register(new GlassesPocketHostAdapter());
        AdapterRegistry.register(new GlassesHostAdapter());
        LuaEnvironment.instance.registerAPI(new GlassesComputerApiFactory());
        GlassesNetwork.init();
        GlassesServerEvents.init();
        GlassesCaptureEvents.init();
        GlassesResolutionEvents.init();
    }

    @Override
    public void serverStarting(FMLServerStartingEvent event) {
        GlassesServerEvents.init();
        GlassesCaptureEvents.init();
        GlassesResolutionEvents.init();
        GlassesServerEvents.reset();
    }
}
