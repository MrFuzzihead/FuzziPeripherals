package com.mrfuzzihead.fuzziperipherals.bootstrap.modules;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.FuzziPeripherals;
import com.mrfuzzihead.fuzziperipherals.bootstrap.IModule;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.content.debug.DebugAdapter;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;
import com.mrfuzzihead.fuzziperipherals.core.command.CommandFuzziPeripherals;
import com.mrfuzzihead.fuzziperipherals.core.peripheral.CcCompat;
import com.mrfuzzihead.fuzziperipherals.core.peripheral.FuzziPeripheralDecorator;
import com.mrfuzzihead.fuzziperipherals.core.peripheral.FuzziPeripheralProvider;

import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;

/**
 * The core module: adapter registration, the two ComputerCraft entry points, the debug block and the command.
 */
public final class CoreModule implements IModule {

    private FuzziPeripheralProvider provider;

    @Override
    public String getId() {
        return "core";
    }

    @Override
    public boolean canLoad() {
        return Config.coreEnabled;
    }

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        CcCompat.hardenComputerRegistry();
        if (Config.adaptersEnabled) {
            if (Config.debugEnabled) {
                AdapterRegistry.register(new DebugAdapter());
                ContentRegistry.registerDebugPeripheral();
            }
        }

        // Register from preInit: on 3.3.1 this is ahead of CC's generic provider; on 3.4.0 the generic provider is a
        // second pass anyway, so our provider is asked before inventory/fluid_storage/energy_storage.
        provider = new FuzziPeripheralProvider();
        dan200.computercraft.api.ComputerCraftAPI.registerPeripheralProvider(provider);

        if (Config.adaptersEnabled) {
            CcCompat.registerDecorator(new FuzziPeripheralDecorator(provider));
        }

        FuzziPeripherals.LOG.info(
            "Core module pre-init: {} adapter(s), debug block {}",
            AdapterRegistry.getRegisteredAdapters()
                .size(),
            Config.debugEnabled ? "enabled" : "disabled");
    }

    @Override
    public void init(FMLInitializationEvent event) {
        FuzziPeripherals.LOG.info("Core module init");
    }

    @Override
    public void postInit(FMLPostInitializationEvent event) {
        if (Config.verboseAdapterLog) {
            for (Class<?> target : AdapterRegistry.getTargetClasses()) {
                FuzziPeripherals.LOG.info("Adapter target: {}", target.getName());
            }
        }
    }

    @Override
    public void serverStarting(FMLServerStartingEvent event) {
        event.registerServerCommand(new CommandFuzziPeripherals());
    }
}
