package com.mrfuzzihead.fuzziperipherals.bootstrap.modules;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.bootstrap.IModule;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.content.sensor.SensorAdapter;
import com.mrfuzzihead.fuzziperipherals.content.sensor.TurtleUpgradeSensor;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;

import cpw.mods.fml.common.event.FMLPreInitializationEvent;

/**
 * The sensor block and its shared entity/player/block adapter.
 */
public final class SensorModule implements IModule {

    @Override
    public String getId() {
        return "sensor";
    }

    @Override
    public boolean canLoad() {
        return Config.coreEnabled && Config.adaptersEnabled && Config.sensorEnabled;
    }

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        ContentRegistry.registerSensor();
        AdapterRegistry.register(new SensorAdapter());
        dan200.computercraft.api.ComputerCraftAPI.registerTurtleUpgrade(new TurtleUpgradeSensor());
    }
}
