package com.mrfuzzihead.fuzziperipherals.bootstrap.modules;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.bootstrap.IModule;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.content.environment.EnvironmentAdapter;
import com.mrfuzzihead.fuzziperipherals.content.environment.TurtleUpgradeEnvironmentSensor;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;

import cpw.mods.fml.common.event.FMLPreInitializationEvent;

/**
 * The environment sensor block and turtle upgrade.
 */
public final class EnvironmentModule implements IModule {

    @Override
    public String getId() {
        return "environment_sensor";
    }

    @Override
    public boolean canLoad() {
        return Config.coreEnabled && Config.adaptersEnabled && Config.environmentSensorEnabled;
    }

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        ContentRegistry.registerEnvironmentSensor();
        AdapterRegistry.register(new EnvironmentAdapter());
        dan200.computercraft.api.ComputerCraftAPI.registerTurtleUpgrade(new TurtleUpgradeEnvironmentSensor());
    }
}
