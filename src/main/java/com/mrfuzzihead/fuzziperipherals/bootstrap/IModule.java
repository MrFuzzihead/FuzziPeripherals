package com.mrfuzzihead.fuzziperipherals.bootstrap;

import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;

/**
 * One independently loadable part of the mod. Modules are called in registration order, once per phase.
 */
public interface IModule {

    String getId();

    /** Whether this module should load in the current environment. */
    default boolean canLoad() {
        return true;
    }

    default void preInit(FMLPreInitializationEvent event) {}

    default void init(FMLInitializationEvent event) {}

    default void postInit(FMLPostInitializationEvent event) {}

    default void serverStarting(FMLServerStartingEvent event) {}
}
