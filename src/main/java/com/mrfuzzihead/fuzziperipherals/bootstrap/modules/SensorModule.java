package com.mrfuzzihead.fuzziperipherals.bootstrap.modules;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.ShapedOreRecipe;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.bootstrap.IModule;
import com.mrfuzzihead.fuzziperipherals.bootstrap.RecipeIngredients;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.content.sensor.SensorAdapter;
import com.mrfuzzihead.fuzziperipherals.content.sensor.TurtleUpgradeSensor;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;

import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.registry.GameRegistry;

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

    @Override
    public void init(FMLInitializationEvent event) {
        if (!Config.sensorCrafting || ContentRegistry.sensor == null) {
            return;
        }
        GameRegistry.addRecipe(
            new ShapedOreRecipe(
                new ItemStack(ContentRegistry.sensor),
                "OOO",
                " W ",
                "SSS",
                'O',
                RecipeIngredients.ore("obsidian", Blocks.obsidian),
                'W',
                RecipeIngredients.ore("stickWood", Items.stick),
                'S',
                Blocks.stone_slab));
    }
}
