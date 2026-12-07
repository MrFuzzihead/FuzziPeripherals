package com.mrfuzzihead.fuzziperipherals.bootstrap.modules;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.bootstrap.IModule;
import com.mrfuzzihead.fuzziperipherals.content.turtle.TurtleUpgradeDispenser;
import com.mrfuzzihead.fuzziperipherals.content.turtle.TurtleUpgradeFeeder;
import com.mrfuzzihead.fuzziperipherals.content.turtle.TurtleUpgradeGardener;
import com.mrfuzzihead.fuzziperipherals.content.turtle.TurtleUpgradeShears;
import com.mrfuzzihead.fuzziperipherals.content.turtle.TurtleUpgradeXP;

import cpw.mods.fml.common.event.FMLPreInitializationEvent;

/** Standalone utility turtle upgrades: Shears, XP, Feeder, Gardener and Dispenser. */
public final class TurtleUtilityModule implements IModule {

    @Override
    public String getId() {
        return "turtle_utility";
    }

    @Override
    public boolean canLoad() {
        return Config.coreEnabled && (Config.turtleShearsEnabled || Config.turtleXpEnabled
            || Config.turtleFeederEnabled
            || Config.turtleGardenerEnabled
            || Config.turtleDispenserEnabled);
    }

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        if (Config.turtleShearsEnabled) {
            dan200.computercraft.api.ComputerCraftAPI.registerTurtleUpgrade(new TurtleUpgradeShears());
        }
        if (Config.turtleXpEnabled) {
            dan200.computercraft.api.ComputerCraftAPI.registerTurtleUpgrade(new TurtleUpgradeXP());
        }
        if (Config.turtleFeederEnabled) {
            dan200.computercraft.api.ComputerCraftAPI.registerTurtleUpgrade(new TurtleUpgradeFeeder());
        }
        if (Config.turtleGardenerEnabled) {
            dan200.computercraft.api.ComputerCraftAPI.registerTurtleUpgrade(new TurtleUpgradeGardener());
        }
        if (Config.turtleDispenserEnabled) {
            dan200.computercraft.api.ComputerCraftAPI.registerTurtleUpgrade(new TurtleUpgradeDispenser());
        }
    }
}
