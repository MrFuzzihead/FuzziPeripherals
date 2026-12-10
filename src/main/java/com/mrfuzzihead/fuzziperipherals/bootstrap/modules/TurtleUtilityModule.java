package com.mrfuzzihead.fuzziperipherals.bootstrap.modules;

import net.minecraft.item.ItemStack;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.bootstrap.IModule;
import com.mrfuzzihead.fuzziperipherals.content.turtle.RidableTurtleEntity;
import com.mrfuzzihead.fuzziperipherals.content.turtle.RidableTurtleEvents;
import com.mrfuzzihead.fuzziperipherals.content.turtle.RidableTurtleNetwork;
import com.mrfuzzihead.fuzziperipherals.content.turtle.TurtleUpgradeChunkLoader;
import com.mrfuzzihead.fuzziperipherals.content.turtle.TurtleUpgradeCompass;
import com.mrfuzzihead.fuzziperipherals.content.turtle.TurtleUpgradeDispenser;
import com.mrfuzzihead.fuzziperipherals.content.turtle.TurtleUpgradeFeeder;
import com.mrfuzzihead.fuzziperipherals.content.turtle.TurtleUpgradeGardener;
import com.mrfuzzihead.fuzziperipherals.content.turtle.TurtleUpgradeRidable;
import com.mrfuzzihead.fuzziperipherals.content.turtle.TurtleUpgradeShears;
import com.mrfuzzihead.fuzziperipherals.content.turtle.TurtleUpgradeSignReader;
import com.mrfuzzihead.fuzziperipherals.content.turtle.TurtleUpgradeXP;

import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.registry.GameRegistry;
import dan200.computercraft.ComputerCraft;
import dan200.computercraft.api.turtle.ITurtleUpgrade;
import dan200.computercraft.shared.computer.core.ComputerFamily;
import dan200.computercraft.shared.turtle.items.TurtleItemFactory;
import dan200.computercraft.shared.util.ImpostorRecipe;

/** Standalone turtle upgrades including tools, sensors, utilities and the ridable mount. */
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
            || Config.turtleDispenserEnabled
            || Config.turtleChunkLoaderEnabled
            || Config.turtleCompassEnabled
            || Config.turtleSignReaderEnabled
            || Config.turtleRidableEnabled);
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
        if (Config.turtleChunkLoaderEnabled) {
            dan200.computercraft.api.ComputerCraftAPI.registerTurtleUpgrade(new TurtleUpgradeChunkLoader());
        }
        if (Config.turtleCompassEnabled) {
            dan200.computercraft.api.ComputerCraftAPI.registerTurtleUpgrade(new TurtleUpgradeCompass());
        }
        if (Config.turtleSignReaderEnabled) {
            dan200.computercraft.api.ComputerCraftAPI.registerTurtleUpgrade(new TurtleUpgradeSignReader());
        }
        if (Config.turtleRidableEnabled) {
            RidableTurtleNetwork.init();
            RidableTurtleEvents.init();
            dan200.computercraft.api.ComputerCraftAPI.registerTurtleUpgrade(new TurtleUpgradeRidable());
        }
    }

    @Override
    public void init(cpw.mods.fml.common.event.FMLInitializationEvent event) {
        if (!Config.turtleRidableEnabled) {
            return;
        }
        cpw.mods.fml.common.registry.EntityRegistry.registerModEntity(
            RidableTurtleEntity.class,
            "ridable_turtle",
            0,
            com.mrfuzzihead.fuzziperipherals.FuzziPeripherals.instance,
            80,
            3,
            true);
        registerRidableRecipes();
    }

    /**
     * ComputerCraft's dynamic turtle-upgrade recipe is not visible to NEI. Add display-only
     * impostor recipes for the normal and advanced turtles so the saddle upgrade can be found.
     */
    private static void registerRidableRecipes() {
        ITurtleUpgrade upgrade = ComputerCraft.getTurtleUpgrade(TurtleUpgradeRidable.UPGRADE_ID);
        if (upgrade == null || upgrade.getCraftingItem() == null) {
            return;
        }
        registerRidableRecipe(upgrade, ComputerFamily.Normal);
        registerRidableRecipe(upgrade, ComputerFamily.Advanced);
    }

    private static void registerRidableRecipe(ITurtleUpgrade upgrade, ComputerFamily family) {
        ItemStack base = TurtleItemFactory.create(-1, null, null, family, null, null, 0, null, null);
        ItemStack result = TurtleItemFactory.create(-1, null, null, family, upgrade, null, 0, null, null);
        if (base != null && result != null) {
            GameRegistry
                .addRecipe(new ImpostorRecipe(2, 1, new ItemStack[] { base, upgrade.getCraftingItem() }, result));
        }
    }
}
