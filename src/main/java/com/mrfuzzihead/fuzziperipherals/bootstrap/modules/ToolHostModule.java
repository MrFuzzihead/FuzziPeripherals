package com.mrfuzzihead.fuzziperipherals.bootstrap.modules;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.oredict.ShapedOreRecipe;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.bootstrap.IModule;
import com.mrfuzzihead.fuzziperipherals.bootstrap.RecipeIngredients;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.content.tool.ToolHostEvents;
import com.mrfuzzihead.fuzziperipherals.content.tool.TurtleUpgradeToolHost;
import com.mrfuzzihead.fuzziperipherals.content.tool.TurtleUpgradeToolManipulator;

import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import cpw.mods.fml.common.registry.GameRegistry;

/** Tool Host and Tool Manipulator turtle upgrades, item and recipes. */
public final class ToolHostModule implements IModule {

    @Override
    public String getId() {
        return "tool_host";
    }

    @Override
    public boolean canLoad() {
        return Config.coreEnabled && (Config.toolHostEnabled || Config.toolManipulatorEnabled);
    }

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        ContentRegistry.registerToolHost();
        MinecraftForge.EVENT_BUS.register(ToolHostEvents.INSTANCE);
        if (Config.toolHostEnabled) {
            dan200.computercraft.api.ComputerCraftAPI.registerTurtleUpgrade(new TurtleUpgradeToolHost());
        }
        if (Config.toolManipulatorEnabled) {
            dan200.computercraft.api.ComputerCraftAPI.registerTurtleUpgrade(new TurtleUpgradeToolManipulator());
        }
    }

    @Override
    public void init(FMLInitializationEvent event) {
        if (!Config.toolHostCrafting) {
            return;
        }
        ItemStack host = new ItemStack(ContentRegistry.toolHost, 1, 0);
        GameRegistry.addRecipe(
            new ShapedOreRecipe(
                host,
                "GDG",
                "DOD",
                "GDG",
                'G',
                RecipeIngredients.ore("ingotGold", Items.gold_ingot),
                'D',
                RecipeIngredients.ore("gemDiamond", Items.diamond),
                'O',
                RecipeIngredients.ore("obsidian", Blocks.obsidian)));
        GameRegistry.addRecipe(
            new ShapedOreRecipe(
                new ItemStack(ContentRegistry.toolHost, 1, 1),
                "GDG",
                "DOD",
                "GDG",
                'G',
                RecipeIngredients.ore("ingotGold", Items.gold_ingot),
                'D',
                RecipeIngredients.ore("gemDiamond", Items.diamond),
                'O',
                host));
    }

    @Override
    public void serverStarting(FMLServerStartingEvent event) {
        ToolHostEvents.reset();
    }
}
