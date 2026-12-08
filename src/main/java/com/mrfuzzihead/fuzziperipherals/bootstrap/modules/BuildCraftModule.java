package com.mrfuzzihead.fuzziperipherals.bootstrap.modules;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.bootstrap.IModule;
import com.mrfuzzihead.fuzziperipherals.content.buildcraft.BuildCraftControllableAdapter;
import com.mrfuzzihead.fuzziperipherals.content.buildcraft.BuildCraftFacadeMetadata;
import com.mrfuzzihead.fuzziperipherals.content.buildcraft.BuildCraftMachineAdapter;
import com.mrfuzzihead.fuzziperipherals.content.buildcraft.BuildCraftPipeAdapter;
import com.mrfuzzihead.fuzziperipherals.content.buildcraft.BuildCraftRobotMetadata;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;
import com.mrfuzzihead.fuzziperipherals.core.meta.EntityMetadata;
import com.mrfuzzihead.fuzziperipherals.core.meta.ItemMetadata;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;

/** Optional BuildCraft pipe, machine, facade and robot integration. */
public final class BuildCraftModule implements IModule {

    @Override
    public String getId() {
        return "buildcraft";
    }

    @Override
    public boolean canLoad() {
        return Config.coreEnabled && Config.adaptersEnabled
            && Config.buildcraftEnabled
            && (Loader.isModLoaded("BuildCraft|Core") || Loader.isModLoaded("BuildCraft"));
    }

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        if (Config.buildcraftPipes) {
            AdapterRegistry.register(new BuildCraftPipeAdapter());
        }
        if (Config.buildcraftMachines) {
            AdapterRegistry.register(new BuildCraftMachineAdapter());
            AdapterRegistry.register(new BuildCraftControllableAdapter());
        }
        if (Config.buildcraftFacades) {
            ItemMetadata.register(new BuildCraftFacadeMetadata());
        }
        if (Config.buildcraftRobots) {
            EntityMetadata.register(new BuildCraftRobotMetadata());
        }
    }
}
