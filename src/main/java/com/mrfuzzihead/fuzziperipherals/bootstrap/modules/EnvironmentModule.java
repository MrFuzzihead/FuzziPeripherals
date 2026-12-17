package com.mrfuzzihead.fuzziperipherals.bootstrap.modules;

import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.ShapedOreRecipe;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.bootstrap.IModule;
import com.mrfuzzihead.fuzziperipherals.bootstrap.RecipeIngredients;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.content.environment.EnvironmentAdapter;
import com.mrfuzzihead.fuzziperipherals.content.environment.TurtleUpgradeEnvironmentSensor;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;

import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.registry.GameRegistry;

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

    @Override
    public void init(FMLInitializationEvent event) {
        if (!Config.environmentSensorCrafting || ContentRegistry.environmentSensor == null) {
            return;
        }
        GameRegistry.addRecipe(
            new ShapedOreRecipe(
                new ItemStack(ContentRegistry.environmentSensor),
                "IEI",
                "RMR",
                "IRI",
                'I',
                RecipeIngredients.ore("ingotIron", Items.iron_ingot),
                'E',
                Items.ender_eye,
                'R',
                RecipeIngredients.ore("dustRedstone", Items.redstone),
                'M',
                Items.map));
    }
}
