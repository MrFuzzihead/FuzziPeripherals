package com.mrfuzzihead.fuzziperipherals.bootstrap.modules;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.bootstrap.IModule;
import com.mrfuzzihead.fuzziperipherals.content.turtle.TurtleUpgradeShears;
import com.mrfuzzihead.fuzziperipherals.content.turtle.TurtleUpgradeXP;

import cpw.mods.fml.common.event.FMLPreInitializationEvent;

/** Standalone Shears and XP turtle upgrades. */
public final class TurtleUtilityModule implements IModule {

    @Override
    public String getId() {
        return "turtle_utility";
    }

    @Override
    public boolean canLoad() {
        return Config.coreEnabled && (Config.turtleShearsEnabled || Config.turtleXpEnabled);
    }

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        if (Config.turtleShearsEnabled) {
            dan200.computercraft.api.ComputerCraftAPI.registerTurtleUpgrade(new TurtleUpgradeShears());
        }
        if (Config.turtleXpEnabled) {
            dan200.computercraft.api.ComputerCraftAPI.registerTurtleUpgrade(new TurtleUpgradeXP());
        }
    }
}
