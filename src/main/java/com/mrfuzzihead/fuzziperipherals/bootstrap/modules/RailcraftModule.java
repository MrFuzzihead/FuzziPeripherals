package com.mrfuzzihead.fuzziperipherals.bootstrap.modules;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.bootstrap.IModule;
import com.mrfuzzihead.fuzziperipherals.content.railcraft.RailcraftBoilerAdapter;
import com.mrfuzzihead.fuzziperipherals.content.railcraft.RailcraftCartMetadata;
import com.mrfuzzihead.fuzziperipherals.content.railcraft.RailcraftFuelMetadata;
import com.mrfuzzihead.fuzziperipherals.content.railcraft.RailcraftHasCartAdapter;
import com.mrfuzzihead.fuzziperipherals.content.railcraft.RailcraftHasWorkAdapter;
import com.mrfuzzihead.fuzziperipherals.content.railcraft.RailcraftNeedsFuelAdapter;
import com.mrfuzzihead.fuzziperipherals.content.railcraft.RailcraftNeedsMaintenanceAdapter;
import com.mrfuzzihead.fuzziperipherals.content.railcraft.RailcraftTemperatureAdapter;
import com.mrfuzzihead.fuzziperipherals.content.railcraft.RailcraftTicketMetadata;
import com.mrfuzzihead.fuzziperipherals.content.railcraft.RailcraftTurbineAdapter;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;
import com.mrfuzzihead.fuzziperipherals.core.meta.EntityMetadata;
import com.mrfuzzihead.fuzziperipherals.core.meta.ItemMetadata;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;

/** Optional Railcraft boiler, turbine, trigger, cart, fuel and ticket integration. */
public final class RailcraftModule implements IModule {

    @Override
    public String getId() {
        return "railcraft";
    }

    @Override
    public boolean canLoad() {
        return Config.coreEnabled && Config.adaptersEnabled
            && Config.railcraftEnabled
            && Loader.isModLoaded("Railcraft");
    }

    private static boolean buildCraftLoaded() {
        return Loader.isModLoaded("BuildCraft|Core") || Loader.isModLoaded("BuildCraft");
    }

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        if (Config.railcraftBoilers) {
            AdapterRegistry.register(new RailcraftBoilerAdapter());
        }
        if (Config.railcraftTurbines) {
            AdapterRegistry.register(new RailcraftTurbineAdapter());
        }
        if (Config.railcraftTriggers) {
            if (buildCraftLoaded()) {
                AdapterRegistry.register(new RailcraftHasCartAdapter());
                AdapterRegistry.register(new RailcraftHasWorkAdapter());
            }
            AdapterRegistry.register(new RailcraftNeedsFuelAdapter());
            AdapterRegistry.register(new RailcraftNeedsMaintenanceAdapter());
            AdapterRegistry.register(new RailcraftTemperatureAdapter());
        }
        if (Config.railcraftCarts) {
            EntityMetadata.register(new RailcraftCartMetadata());
        }
        if (Config.railcraftFuel) {
            ItemMetadata.register(new RailcraftFuelMetadata());
        }
        if (Config.railcraftTickets) {
            ItemMetadata.register(new RailcraftTicketMetadata());
        }
    }
}
