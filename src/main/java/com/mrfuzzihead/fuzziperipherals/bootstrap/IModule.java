package com.mrfuzzihead.fuzziperipherals.bootstrap;

import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import cpw.mods.fml.common.event.FMLServerStoppingEvent;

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

    /** Called once when the integrated/dedicated server is stopping. */
    default void serverStopping(FMLServerStoppingEvent event) {}

    /** Optional short diagnostic suffix shown by {@code /fuzziperipherals modules}. */
    default String getStatusDetail() {
        return null;
    }
}
