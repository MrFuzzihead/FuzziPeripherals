package com.mrfuzzihead.fuzziperipherals;

import com.mrfuzzihead.fuzziperipherals.bootstrap.ModulePhase;
import com.mrfuzzihead.fuzziperipherals.bootstrap.ModuleRegistry;

import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import cpw.mods.fml.common.event.FMLServerStoppingEvent;

public class CommonProxy {

    public void preInit(FMLPreInitializationEvent event) {
        Config.synchronizeConfiguration(event.getSuggestedConfigurationFile());
        ModuleRegistry.bootstrap();
        ModuleRegistry.load(ModulePhase.PRE_INIT, event);
    }

    public void init(FMLInitializationEvent event) {
        ModuleRegistry.load(ModulePhase.INIT, event);
    }

    public void postInit(FMLPostInitializationEvent event) {
        ModuleRegistry.load(ModulePhase.POST_INIT, event);
    }

    public void serverStarting(FMLServerStartingEvent event) {
        ModuleRegistry.load(ModulePhase.SERVER_STARTING, event);
    }

    public void serverStopping(FMLServerStoppingEvent event) {
        ModuleRegistry.load(ModulePhase.SERVER_STOPPING, event);
    }
}
